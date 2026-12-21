package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JPanel;

import com.klinik.i18n.Dil;
import com.klinik.model.Doktor;
import com.klinik.model.Randevu;
import com.klinik.model.RandevuDurumu;
import com.klinik.service.RandevuService;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.IstatistikKarti;
import com.klinik.ui.bilesen.Kart;
import com.klinik.ui.bilesen.RandevuTabloModeli;
import com.klinik.ui.bilesen.RandevuTabloModeli.Sutun;
import com.klinik.ui.bilesen.Tablo;
import com.klinik.ui.bilesen.TakvimPaneli;
import com.klinik.ui.tema.Tema;

/**
 * Doktor paneli: takvimden gün seçip o günün randevularını yönetme.
 * Saati gelen randevu "Muayene Tamamlandı" ya da "Gelmedi" olarak işaretlenir.
 */
public class DoktorPenceresi extends AnaPencere<Doktor> {

    private static final long serialVersionUID = 1L;

    private final RandevuService randevuService = new RandevuService();

    private final TakvimPaneli takvim = new TakvimPaneli();
    /** Takvimde gösterilen ayın her günü için bekleyen randevu sayısı. */
    private Map<LocalDate, Integer> randevuSayilari = new HashMap<>();

    private final IstatistikKarti toplamKarti = new IstatistikKarti(Dil.t("doktor.toplam"), Tema.BIRINCIL);
    private final IstatistikKarti bekleyenKarti = new IstatistikKarti(Dil.t("doktor.bekleyen"), Tema.UYARI);
    private final IstatistikKarti tamamlananKarti = new IstatistikKarti(Dil.t("doktor.tamamlanan"), Tema.BASARI);
    private final IstatistikKarti gelmeyenKarti = new IstatistikKarti(Dil.t("doktor.gelmeyen"), Tema.TEHLIKE);
    private final RandevuTabloModeli tabloModeli = new RandevuTabloModeli(
            Sutun.SAAT, Sutun.HASTA, Sutun.TC, Sutun.DURUM, Sutun.SIKAYET);
    private final Tablo tablo = tabloModeli.tabloOlustur();
    private final Kart listeKarti = new Kart(" ", " ");

    public DoktorPenceresi(Doktor doktor) {
        super(doktor);
    }

    @Override
    protected List<Sayfa> sayfalariOlustur() {
        return List.of(new Sayfa(Dil.t("sayfa.gunlukProgram"), Dil.t("sayfa.gunlukProgramAciklama"),
                programSayfasi(), this::yenile));
    }

    @Override
    protected Map<String, String> profilBilgileri() {
        Map<String, String> bilgiler = super.profilBilgileri();
        bilgiler.put(Dil.t("alan.klinik"), kullanici.getBrans().getAd());
        bilgiler.put(Dil.t("alan.hastane"), kullanici.getHastane().getAd());
        bilgiler.put(Dil.t("fis.konum"), kullanici.getHastane().getKonum());
        bilgiler.put(Dil.t("fis.oda"), bosIseCizgi(kullanici.getOdaNo()));
        bilgiler.put(Dil.t("doktorForm.calismaGunleri"), kullanici.getCalismaGunleriMetni());
        return bilgiler;
    }

    private JComponent programSayfasi() {
        // Sol: takvim (geçmiş ve gelecek tüm günler seçilebilir)
        takvim.setIsaretRengi(gun -> randevuSayilari.getOrDefault(gun, 0) > 0 ? Tema.BIRINCIL : null);
        takvim.lejantEkle(Tema.BIRINCIL, Dil.t("doktor.bekleyenVar"));
        takvim.setAyDinleyici(this::ayVerisiniYukle);
        takvim.addSecimDinleyici(gun -> listele());

        Buton bugun = new Buton(Dil.t("doktor.bugun"), Buton.Tur.IKINCIL);
        bugun.addActionListener(e -> takvim.setSecili(LocalDate.now()));
        Kart takvimKarti = new Kart(Dil.t("takvim.kartBaslik"), kullanici.getHastane().getAd())
                .arac(bugun).icerik(takvim);
        // Sol sütun: takvim ve altında seçili günün özet kartları (2 x 2)
        JPanel istatistikler = Tema.panel(new GridLayout(2, 2, 14, 14));
        istatistikler.add(toplamKarti);
        istatistikler.add(bekleyenKarti);
        istatistikler.add(tamamlananKarti);
        istatistikler.add(gelmeyenKarti);
        JPanel solSutun = Tema.panel(new BorderLayout(0, 20));
        solSutun.add(takvimKarti, BorderLayout.NORTH);
        solSutun.add(istatistikler, BorderLayout.CENTER);
        JPanel solKutu = Tema.panel(new BorderLayout());
        solKutu.add(solSutun, BorderLayout.NORTH);

        // Sağ: randevu listesi, işlem butonları tablonun altında
        Buton iptal = new Buton(Dil.t("doktor.iptal"), Buton.Tur.IKINCIL);
        Buton gelmedi = new Buton(Dil.t("doktor.gelmedi"), Buton.Tur.IKINCIL);
        Buton tamamla = new Buton(Dil.t("doktor.tamamla"), Buton.Tur.BIRINCIL);
        iptal.addActionListener(e -> iptalEt());
        gelmedi.addActionListener(e -> gelmediIsaretle());
        tamamla.addActionListener(e -> tamamla());
        tablo.setBosMesaj(Dil.t("doktor.randevuYok"));
        tablo.sutunGenislikleri(80, 150, 125, 135, 210);
        JPanel butonlar = Tema.panel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        butonlar.add(iptal);
        butonlar.add(gelmedi);
        butonlar.add(tamamla);
        JPanel listeIci = Tema.panel(new BorderLayout(0, 14));
        listeIci.add(tablo.kaydirmali(), BorderLayout.CENTER);
        listeIci.add(butonlar, BorderLayout.SOUTH);
        listeKarti.icerik(listeIci);

        JPanel sayfa = Tema.panel(new BorderLayout(20, 0));
        sayfa.add(solKutu, BorderLayout.WEST);
        sayfa.add(listeKarti, BorderLayout.CENTER);

        takvim.setSecili(LocalDate.now());
        return sayfa;
    }

    private void yenile() {
        ayVerisiniYukle(takvim.getAy());
        listele();
    }

    private void ayVerisiniYukle(YearMonth ay) {
        UiYardimcisi.guvenliCalistir(this, () -> {
            randevuSayilari = randevuService.aylikAktifRandevuSayilari(kullanici, ay);
            takvim.yenile();
        });
    }

    private void listele() {
        LocalDate gun = takvim.getSecili();
        if (gun == null) {
            return;
        }
        listeKarti.setBaslik(gun.format(Dil.tarihBicimi("d MMMM yyyy, EEEE")));
        listeKarti.setAciklama(gun.equals(LocalDate.now()) ? Dil.t("doktor.bugununRandevulari")
                : kullanici.calisiyorMu(gun) ? Dil.t("doktor.secilenGun") : Dil.t("doktor.calismaGunuDegil"));
        UiYardimcisi.guvenliCalistir(this, () -> {
            List<Randevu> liste = randevuService.doktorunGunlukRandevulari(kullanici, gun);
            tabloModeli.setRandevular(liste);
            toplamKarti.setDeger(liste.stream().filter(r -> r.getDurum() != RandevuDurumu.IPTAL).count());
            bekleyenKarti.setDeger(say(liste, RandevuDurumu.AKTIF));
            tamamlananKarti.setDeger(say(liste, RandevuDurumu.TAMAMLANDI));
            gelmeyenKarti.setDeger(say(liste, RandevuDurumu.GELMEDI));
        });
    }

    private static long say(List<Randevu> liste, RandevuDurumu durum) {
        return liste.stream().filter(r -> r.getDurum() == durum).count();
    }

    private Randevu seciliRandevu() {
        int satir = tablo.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("genel.tablodanSecin"));
            return null;
        }
        return tabloModeli.getRandevu(satir);
    }

    private void tamamla() {
        Randevu r = seciliRandevu();
        if (r != null && UiYardimcisi.guvenliCalistir(this, () -> randevuService.tamamlandiIsaretle(r))) {
            UiYardimcisi.basari(this, Dil.t("doktor.tamamlandiMesaj", r.getHasta().getGorunenAd()));
            yenile();
        }
    }

    private void gelmediIsaretle() {
        Randevu r = seciliRandevu();
        if (r == null || !UiYardimcisi.onayla(this, Dil.t("doktor.gelmediSoru", r.getHasta().getGorunenAd(),
                r.getTarihSaatMetni(), RandevuService.GELMEME_KISITLAMASI_GUN))) {
            return;
        }
        if (UiYardimcisi.guvenliCalistir(this, () -> randevuService.gelmediIsaretle(r))) {
            UiYardimcisi.basari(this, Dil.t("doktor.gelmediMesaj", r.getHasta().getGorunenAd()));
            yenile();
        }
    }

    private void iptalEt() {
        Randevu r = seciliRandevu();
        if (r == null || !UiYardimcisi.onayla(this, Dil.t("doktor.iptalSoru", r.getHasta().getGorunenAd(),
                r.getTarihSaatMetni()))) {
            return;
        }
        if (UiYardimcisi.guvenliCalistir(this, () -> randevuService.iptalEt(r))) {
            UiYardimcisi.basari(this, Dil.t("randevularim.iptalEdildi"));
            yenile();
        }
    }
}
