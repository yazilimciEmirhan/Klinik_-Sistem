package com.klinik.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.klinik.dao.DoktorDao;
import com.klinik.dao.RandevuDao;
import com.klinik.exception.IsKuraliException;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Randevu;

/**
 * Randevu ile ilgili tüm iş kuralları burada toplanır:
 * mesai saatleri, hekim çalışma günleri, çakışma kontrolü, iptal kuralları,
 * aynı klinikte tek aktif randevu ve randevuya gelmeme kısıtlaması.
 * Arayüz bu kuralları bilmez; yalnızca bu servisi çağırır.
 */
public class RandevuService {

    public static final LocalTime MESAI_BASLANGIC = LocalTime.of(9, 0);
    public static final LocalTime MESAI_BITIS = LocalTime.of(17, 0);
    public static final LocalTime OGLE_BASLANGIC = LocalTime.of(12, 0);
    public static final LocalTime OGLE_BITIS = LocalTime.of(13, 0);
    public static final int RANDEVU_SURESI_DK = 30;
    /** Hastalar bugünden itibaren en fazla kaç ay sonrasına randevu alabilir. */
    public static final int RANDEVU_ACIK_AY = 3;
    /** Randevusuna gelmeyen hasta, o klinikten bu kadar gün randevu alamaz. */
    public static final int GELMEME_KISITLAMASI_GUN = 15;

    private final RandevuDao randevuDao = new RandevuDao();
    private final DoktorDao doktorDao = new DoktorDao();

    // ================================================================ arama

    /**
     * MHRS tarzı arama: ölçütlere uyan her doktor için en erken boş randevuyu bulur ve
     * sonuçları en erken randevudan en geçe doğru sıralar. Boş saati olmayanlar sona kalır.
     * Arama başlamadan önce hastanın bu klinikte kısıtlaması olup olmadığına bakılır.
     */
    public List<AramaSonucu> randevuAra(Hasta hasta, AramaKriteri kriter) throws IsKuraliException {
        if (kriter.il() == null) {
            throw new IsKuraliException(Dil.t("arama.ilSecin"));
        }
        if (kriter.brans() == null) {
            throw new IsKuraliException(Dil.t("arama.klinikSecin"));
        }
        hastaKliniktenRandevuAlabilirMi(hasta, kriter.brans());

        List<Doktor> doktorlar = kriter.doktor() != null
                ? List.of(kriter.doktor())
                : doktorDao.ara(kriter.il(), kriter.ilce(), kriter.hastane(), kriter.brans());

        List<AramaSonucu> sonuclar = new ArrayList<>();
        for (Doktor d : doktorlar) {
            LocalDateTime ilkBos = enYakinMusaitGun(d)
                    .map(gun -> LocalDateTime.of(gun, musaitSaatler(d, gun).get(0)))
                    .orElse(null);
            sonuclar.add(new AramaSonucu(d, ilkBos));
        }
        sonuclar.sort(Comparator.comparing(AramaSonucu::ilkBosZaman,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return sonuclar;
    }

    // ================================================================ müsaitlik

    /** Bir iş günündeki tüm randevu saatleri (09:00, 09:30 ... 16:30; öğle arası hariç). */
    public static List<LocalTime> tumSaatler() {
        List<LocalTime> saatler = new ArrayList<>();
        for (LocalTime saat = MESAI_BASLANGIC; saat.isBefore(MESAI_BITIS); saat = saat.plusMinutes(RANDEVU_SURESI_DK)) {
            if (!ogleArasindaMi(saat)) {
                saatler.add(saat);
            }
        }
        return saatler;
    }

    /** Randevu alınabilecek son gün. */
    public LocalDate sonRandevuTarihi() {
        return LocalDate.now().plusMonths(RANDEVU_ACIK_AY);
    }

    /** Doktor o gün randevu verebilir mi? (iş günü, doktorun çalışma günü, bugün ile son gün arasında) */
    public boolean randevuVerilenGunMu(Doktor doktor, LocalDate gun) {
        return doktor != null && gun != null && isGunuMu(gun) && doktor.calisiyorMu(gun)
                && !gun.isBefore(LocalDate.now()) && !gun.isAfter(sonRandevuTarihi());
    }

    /** Seçilen gün için doktorun boş saatleri: dolu ve geçmiş saatler hariç. */
    public List<LocalTime> musaitSaatler(Doktor doktor, LocalDate gun) {
        List<LocalTime> musait = new ArrayList<>();
        if (!randevuVerilenGunMu(doktor, gun)) {
            return musait;
        }
        List<LocalTime> dolu = randevuDao.doluSaatler(doktor.getId(), gun);
        LocalDateTime simdi = LocalDateTime.now();
        for (LocalTime saat : tumSaatler()) {
            if (!dolu.contains(saat) && LocalDateTime.of(gun, saat).isAfter(simdi)) {
                musait.add(saat);
            }
        }
        return musait;
    }

    /** Saat seçim ekranı için günün TÜM saatleri: true = boş, false = dolu/geçmiş. Randevu verilmeyen günse boş harita. */
    public Map<LocalTime, Boolean> gunlukSaatDurumu(Doktor doktor, LocalDate gun) {
        Map<LocalTime, Boolean> durum = new LinkedHashMap<>();
        if (!randevuVerilenGunMu(doktor, gun)) {
            return durum;
        }
        Set<LocalTime> musait = new HashSet<>(musaitSaatler(doktor, gun));
        for (LocalTime saat : tumSaatler()) {
            durum.put(saat, musait.contains(saat));
        }
        return durum;
    }

    /**
     * Takvim için: ayın randevu verilebilen her günü ve o gündeki boş saat sayısı.
     * Tek bir SQL sorgusuyla tüm ayın doluluğu okunur; her gün için ayrı sorgu yapılmaz.
     */
    public Map<LocalDate, Integer> aylikMusaitSaatSayilari(Doktor doktor, YearMonth ay) {
        Map<LocalDate, Integer> sonuc = new LinkedHashMap<>();
        if (doktor == null) {
            return sonuc;
        }
        LocalDate bugun = LocalDate.now();
        Map<LocalDate, Integer> dolu = randevuDao.doluSaatSayilari(doktor.getId(), ay.atDay(1), ay.atEndOfMonth());
        int gunlukKapasite = tumSaatler().size();

        for (LocalDate gun = ay.atDay(1); !gun.isAfter(ay.atEndOfMonth()); gun = gun.plusDays(1)) {
            if (!randevuVerilenGunMu(doktor, gun)) {
                continue;
            }
            int musait = gun.equals(bugun)
                    ? musaitSaatler(doktor, gun).size()          // bugün geçmiş saatler de düşülmeli
                    : Math.max(0, gunlukKapasite - dolu.getOrDefault(gun, 0));
            sonuc.put(gun, musait);
        }
        return sonuc;
    }

    /** Bugünden başlayarak doktorun boş saati olan ilk gün. */
    public Optional<LocalDate> enYakinMusaitGun(Doktor doktor) {
        YearMonth sonAy = YearMonth.from(sonRandevuTarihi());
        for (YearMonth ay = YearMonth.now(); !ay.isAfter(sonAy); ay = ay.plusMonths(1)) {
            for (Map.Entry<LocalDate, Integer> gun : aylikMusaitSaatSayilari(doktor, ay).entrySet()) {
                if (gun.getValue() > 0) {
                    return Optional.of(gun.getKey());
                }
            }
        }
        return Optional.empty();
    }

    /** Doktor takvimi için: ayın her günündeki bekleyen (aktif) randevu sayısı. */
    public Map<LocalDate, Integer> aylikAktifRandevuSayilari(Doktor doktor, YearMonth ay) {
        return randevuDao.aktifRandevuSayilari(doktor.getId(), ay.atDay(1), ay.atEndOfMonth());
    }

    // ================================================================ listeler

    public List<Randevu> hastaninRandevulari(Hasta hasta) {
        return randevuDao.hastaninRandevulari(hasta.getId());
    }

    public List<Randevu> doktorunGunlukRandevulari(Doktor doktor, LocalDate gun) {
        return randevuDao.doktorunGunlukRandevulari(doktor.getId(), gun);
    }

    public List<Randevu> tumRandevular() {
        return randevuDao.tumunuGetir();
    }

    // ================================================================ hasta kısıtlamaları

    /**
     * Hastanın bu klinikten yeni randevu almasını engelleyen bir durum var mı?
     *  1) Son 15 gün içinde bu klinikteki bir randevusuna gelmediyse -> kısıtlama
     *  2) Bu klinikte zaten yaklaşan aktif bir randevusu varsa -> önce onu kullanmalı/iptal etmeli
     */
    public void hastaKliniktenRandevuAlabilirMi(Hasta hasta, Brans brans) throws IsKuraliException {
        Optional<LocalDate> gelmedigi = randevuDao.sonGelinmeyenRandevuTarihi(hasta.getId(), brans.getId());
        if (gelmedigi.isPresent()) {
            LocalDate bitis = gelmedigi.get().plusDays(GELMEME_KISITLAMASI_GUN);
            if (!LocalDate.now().isAfter(bitis)) {
                throw new IsKuraliException(Dil.t("kural.gelmemeKisitlamasi",
                        gelmedigi.get().format(Dil.tarihBicimi("dd.MM.yyyy")), brans.getAd(),
                        GELMEME_KISITLAMASI_GUN, bitis.plusDays(1).format(Dil.tarihBicimi("dd.MM.yyyy"))));
            }
        }
        Optional<Randevu> aktif = randevuDao.branstakiYaklasanRandevu(hasta.getId(), brans.getId());
        if (aktif.isPresent()) {
            Randevu r = aktif.get();
            throw new IsKuraliException(Dil.t("kural.ayniKlinikteAktifRandevu", brans.getAd(),
                    r.getTarihSaatMetni(), r.getDoktor().getGorunenAd()));
        }
    }

    // ================================================================ işlemler

    public Randevu randevuAl(Hasta hasta, Doktor doktor, LocalDateTime zaman, String sikayet)
            throws IsKuraliException {
        if (hasta == null || doktor == null || zaman == null) {
            throw new IsKuraliException(Dil.t("kural.eksikSecim"));
        }
        if (!zaman.isAfter(LocalDateTime.now())) {
            throw new IsKuraliException(Dil.t("kural.gecmisTarih"));
        }
        if (zaman.toLocalDate().isAfter(sonRandevuTarihi())) {
            throw new IsKuraliException(Dil.t("kural.cokIleri", RANDEVU_ACIK_AY));
        }
        if (!isGunuMu(zaman.toLocalDate())) {
            throw new IsKuraliException(Dil.t("kural.haftaSonu"));
        }
        if (!doktor.calisiyorMu(zaman.toLocalDate())) {
            throw new IsKuraliException(Dil.t("kural.doktorCalismiyor", doktor.getCalismaGunleriMetni()));
        }
        if (!gecerliSaatMi(zaman.toLocalTime())) {
            throw new IsKuraliException(Dil.t("kural.gecersizSaat", RANDEVU_SURESI_DK));
        }
        hastaKliniktenRandevuAlabilirMi(hasta, doktor.getBrans());
        if (randevuDao.doktorBuSaatteDoluMu(doktor.getId(), zaman)) {
            throw new IsKuraliException(Dil.t("kural.doktorDolu"));
        }
        if (randevuDao.hastaninBuSaatteRandevusuVarMi(hasta.getId(), zaman)) {
            throw new IsKuraliException(Dil.t("kural.hastaDolu"));
        }
        return randevuDao.ekle(new Randevu(hasta, doktor, zaman, sikayet));
    }

    public void iptalEt(Randevu randevu) throws IsKuraliException {
        durumDegistir(randevu, randevu::iptalEt);
    }

    public void tamamlandiIsaretle(Randevu randevu) throws IsKuraliException {
        durumDegistir(randevu, randevu::tamamla);
    }

    /** Hasta randevuya gelmedi: hasta bu klinikten 15 gün randevu alamaz. */
    public void gelmediIsaretle(Randevu randevu) throws IsKuraliException {
        durumDegistir(randevu, randevu::gelmediOlarakIsaretle);
    }

    /** Randevu nesnesi kuralına uymayan değişikliği reddeder; mesajı kullanıcıya gösterilecek hataya çevrilir. */
    private void durumDegistir(Randevu randevu, Runnable degisiklik) throws IsKuraliException {
        try {
            degisiklik.run();
        } catch (IllegalStateException e) {
            throw new IsKuraliException(e.getMessage());
        }
        randevuDao.guncelle(randevu);
    }

    // ================================================================ yardımcılar

    public static boolean isGunuMu(LocalDate gun) {
        DayOfWeek d = gun.getDayOfWeek();
        return d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY;
    }

    private static boolean ogleArasindaMi(LocalTime saat) {
        return !saat.isBefore(OGLE_BASLANGIC) && saat.isBefore(OGLE_BITIS);
    }

    private static boolean gecerliSaatMi(LocalTime saat) {
        return tumSaatler().contains(saat);
    }
}
