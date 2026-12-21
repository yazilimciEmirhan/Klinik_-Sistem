package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;

import com.klinik.dao.BransDao;
import com.klinik.dao.DoktorDao;
import com.klinik.dao.HastaDao;
import com.klinik.dao.HastaneDao;
import com.klinik.dao.KonumDao;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hastane;
import com.klinik.model.Il;
import com.klinik.model.Randevu;
import com.klinik.model.RandevuDurumu;
import com.klinik.model.Yonetici;
import com.klinik.service.RandevuService;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.IpucluMetinAlani;
import com.klinik.ui.bilesen.IstatistikKarti;
import com.klinik.ui.bilesen.Kart;
import com.klinik.ui.bilesen.RandevuTabloModeli;
import com.klinik.ui.bilesen.RandevuTabloModeli.Sutun;
import com.klinik.ui.bilesen.SecimKutusu;
import com.klinik.ui.bilesen.Tablo;
import com.klinik.ui.tema.Tema;

/** Yönetici paneli: genel bakış, hastane, doktor ve klinik yönetimi, tüm randevular. */
public class YoneticiPenceresi extends AnaPencere<Yonetici> {

    private static final long serialVersionUID = 1L;

    private final DoktorDao doktorDao = new DoktorDao();
    private final BransDao bransDao = new BransDao();
    private final HastaDao hastaDao = new HastaDao();
    private final HastaneDao hastaneDao = new HastaneDao();
    private final KonumDao konumDao = new KonumDao();
    private final RandevuService randevuService = new RandevuService();

    // ---- Genel Bakış
    private final IstatistikKarti hastaneSayisi = new IstatistikKarti(Dil.t("yonetici.hastaneSayisi"), Tema.BIRINCIL);
    private final IstatistikKarti doktorSayisi = new IstatistikKarti(Dil.t("yonetici.doktorSayisi"), new java.awt.Color(0x0F766E));
    private final IstatistikKarti hastaSayisi = new IstatistikKarti(Dil.t("yonetici.hastaSayisi"), new java.awt.Color(0x7C3AED));
    private final IstatistikKarti bugunSayisi = new IstatistikKarti(Dil.t("yonetici.bugunSayisi"), Tema.UYARI);
    private final IstatistikKarti bekleyenSayisi = new IstatistikKarti(Dil.t("yonetici.bekleyenSayisi"), Tema.BASARI);
    private final RandevuTabloModeli bugunModeli = new RandevuTabloModeli(
            Sutun.SAAT, Sutun.HASTA, Sutun.DOKTOR, Sutun.BRANS, Sutun.HASTANE, Sutun.DURUM);
    private final Tablo bugunTablosu = bugunModeli.tabloOlustur();

    // ---- Hastaneler
    private final DefaultTableModel hastaneModeli = saltOkunurModel(Dil.t("alan.hastane"), Dil.t("alan.hastaneTuru"),
            Dil.t("alan.ilce"), Dil.t("alan.il"), Dil.t("yonetici.doktorSayisi"));
    private final Tablo hastaneTablosu = new Tablo(hastaneModeli);
    private final SecimKutusu<Il> hastaneIlFiltresi = new SecimKutusu<>();
    private List<Hastane> hastaneler = new ArrayList<>();

    // ---- Doktorlar
    private final DefaultTableModel doktorModeli = saltOkunurModel(Dil.t("profil.adSoyad"), Dil.t("alan.klinik"),
            Dil.t("alan.hastane"), Dil.t("alan.il"), Dil.t("doktorForm.calismaGunleri"), Dil.t("profil.kullaniciAdi"));
    private final Tablo doktorTablosu = new Tablo(doktorModeli);
    private final IpucluMetinAlani doktorArama = new IpucluMetinAlani(Dil.t("yonetici.doktorAra"), 16);
    private List<Doktor> doktorlar = new ArrayList<>();

    // ---- Klinikler
    private final DefaultTableModel klinikModeli = saltOkunurModel(Dil.t("alan.klinik"), Dil.t("yonetici.doktorSayisi"));
    private final Tablo klinikTablosu = new Tablo(klinikModeli);
    private final IpucluMetinAlani yeniKlinikAlani = new IpucluMetinAlani(Dil.t("yonetici.yeniKlinikAdi"), 18);
    private List<Brans> klinikler = new ArrayList<>();

    // ---- Randevular
    private final RandevuTabloModeli randevuModeli = new RandevuTabloModeli(
            Sutun.NO, Sutun.TARIH, Sutun.HASTA, Sutun.DOKTOR, Sutun.BRANS, Sutun.HASTANE, Sutun.DURUM);
    private final Tablo randevuTablosu = randevuModeli.tabloOlustur();
    private final IpucluMetinAlani randevuArama = new IpucluMetinAlani(Dil.t("yonetici.randevuAra"), 18);
    private final JComboBox<Object> durumFiltresi = new JComboBox<>();

    public YoneticiPenceresi(Yonetici yonetici) {
        super(yonetici);
    }

    @Override
    protected List<Sayfa> sayfalariOlustur() {
        return List.of(
                new Sayfa(Dil.t("sayfa.genelBakis"), Dil.t("sayfa.genelBakisAciklama"), genelBakisSayfasi(), this::genelBakisYenile),
                new Sayfa(Dil.t("sayfa.hastaneler"), Dil.t("sayfa.hastanelerAciklama"), hastanelerSayfasi(), this::hastaneleriYenile),
                new Sayfa(Dil.t("sayfa.doktorlar"), Dil.t("sayfa.doktorlarAciklama"), doktorlarSayfasi(), this::doktorlariYenile),
                new Sayfa(Dil.t("sayfa.klinikler"), Dil.t("sayfa.kliniklerAciklama"), kliniklerSayfasi(), this::klinikleriYenile),
                new Sayfa(Dil.t("sayfa.randevular"), Dil.t("sayfa.randevularAciklama"), randevularSayfasi(), this::randevulariYenile));
    }

    private static DefaultTableModel saltOkunurModel(String... sutunlar) {
        return new DefaultTableModel(sutunlar, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
    }

    // ================================================================= Genel Bakış

    private JComponent genelBakisSayfasi() {
        JPanel istatistikler = Tema.panel(new GridLayout(1, 5, 14, 0));
        istatistikler.add(hastaneSayisi);
        istatistikler.add(doktorSayisi);
        istatistikler.add(hastaSayisi);
        istatistikler.add(bugunSayisi);
        istatistikler.add(bekleyenSayisi);

        bugunTablosu.setBosMesaj(Dil.t("yonetici.bugunRandevuYok"));
        Kart bugunKarti = new Kart(Dil.t("yonetici.bugunKartBaslik"), Dil.t("yonetici.bugunKartAciklama"))
                .icerik(bugunTablosu.kaydirmali());

        JPanel sayfa = Tema.panel(new BorderLayout(0, 20));
        sayfa.add(istatistikler, BorderLayout.NORTH);
        sayfa.add(bugunKarti, BorderLayout.CENTER);
        return sayfa;
    }

    private void genelBakisYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            List<Randevu> tum = randevuService.tumRandevular();
            LocalDate bugun = LocalDate.now();
            List<Randevu> bugunku = tum.stream()
                    .filter(r -> r.getTarihSaat().toLocalDate().equals(bugun))
                    .sorted(Comparator.comparing(Randevu::getTarihSaat))
                    .toList();
            hastaneSayisi.setDeger(hastaneDao.tumunuGetir().size());
            doktorSayisi.setDeger(doktorDao.tumunuGetir().size());
            hastaSayisi.setDeger(hastaDao.tumunuGetir().size());
            bugunSayisi.setDeger(bugunku.stream().filter(r -> r.getDurum() != RandevuDurumu.IPTAL).count());
            bekleyenSayisi.setDeger(tum.stream().filter(Randevu::yaklasanMi).count());
            bugunModeli.setRandevular(bugunku);
        });
    }

    // ================================================================= Hastaneler

    private JComponent hastanelerSayfasi() {
        UiYardimcisi.guvenliCalistir(this, () ->
                hastaneIlFiltresi.setSecenekler(Dil.t("yonetici.tumIller"), konumDao.iller()));
        hastaneIlFiltresi.addActionListener(e -> hastaneFiltresiUygula());

        Buton ekle = new Buton("+  " + Dil.t("yonetici.yeniHastane"), Buton.Tur.BIRINCIL);
        Buton sil = new Buton(Dil.t("genel.sil"), Buton.Tur.IKINCIL);
        ekle.addActionListener(e -> hastaneEkle());
        sil.addActionListener(e -> hastaneSil());
        hastaneTablosu.sutunGenislikleri(320, 230, 110, 90, 70);

        return new Kart(Dil.t("yonetici.hastaneListesi"), Dil.t("yonetici.hastaneListesiAciklama"))
                .arac(hastaneIlFiltresi, sil, ekle).icerik(hastaneTablosu.kaydirmali());
    }

    private void hastaneleriYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            hastaneler = hastaneDao.tumunuGetir();
            Map<Integer, Long> doktorSayilari = doktorDao.tumunuGetir().stream()
                    .collect(Collectors.groupingBy(d -> d.getHastane().getId(), Collectors.counting()));
            hastaneModeli.setRowCount(0);
            for (Hastane h : hastaneler) {
                hastaneModeli.addRow(new Object[] { h.getAd(), h.getTur().getAciklama(), h.getIlce().ad(),
                        h.getIlce().il().ad(), doktorSayilari.getOrDefault(h.getId(), 0L) });
            }
            hastaneFiltresiUygula();
        });
    }

    private void hastaneFiltresiUygula() {
        Il il = hastaneIlFiltresi.getSecilen();
        hastaneTablosu.setSatirFiltresi(il == null ? null
                : satir -> hastaneler.get(satir).getIlce().il().id() == il.id());
    }

    private void hastaneEkle() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            HastaneFormDialog form = new HastaneFormDialog(this);
            form.setVisible(true);
            if (form.kaydedildiMi()) {
                hastaneleriYenile();
                UiYardimcisi.basari(this, Dil.t("yonetici.hastaneEklendi"));
            }
        });
    }

    private void hastaneSil() {
        int satir = hastaneTablosu.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("genel.tablodanSecin"));
            return;
        }
        Hastane h = hastaneler.get(satir);
        if (UiYardimcisi.onayla(this, Dil.t("yonetici.hastaneSilSoru", h.getAd()))
                && UiYardimcisi.guvenliCalistir(this, () -> hastaneDao.sil(h.getId()))) {
            UiYardimcisi.basari(this, Dil.t("genel.silindi", h.getAd()));
            hastaneleriYenile();
        }
    }

    // ================================================================= Doktorlar

    private JComponent doktorlarSayfasi() {
        Buton ekle = new Buton("+  " + Dil.t("yonetici.yeniDoktor"), Buton.Tur.BIRINCIL);
        Buton sil = new Buton(Dil.t("genel.sil"), Buton.Tur.IKINCIL);
        ekle.addActionListener(e -> doktorEkle());
        sil.addActionListener(e -> doktorSil());
        UiYardimcisi.degisinceCalistir(doktorArama, () ->
                doktorTablosu.setSatirFiltresi(satir -> doktorTablosu.satirMetniIceriyor(satir, doktorArama.getText())));
        doktorTablosu.setBosMesaj(Dil.t("yonetici.doktorBulunamadi"));
        doktorTablosu.sutunGenislikleri(150, 160, 290, 80, 150, 90);

        return new Kart(Dil.t("yonetici.doktorListesi"), null)
                .arac(doktorArama, sil, ekle).icerik(doktorTablosu.kaydirmali());
    }

    private void doktorlariYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            doktorlar = doktorDao.tumunuGetir();
            doktorModeli.setRowCount(0);
            for (Doktor d : doktorlar) {
                doktorModeli.addRow(new Object[] { d.getGorunenAd(), d.getBrans().getAd(), d.getHastane().getAd(),
                        d.getHastane().getIlce().il().ad(), d.getCalismaGunleriMetni(), d.getKullaniciAdi() });
            }
        });
    }

    private void doktorEkle() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            DoktorFormDialog form = new DoktorFormDialog(this, bransDao.tumunuGetir());
            form.setVisible(true);   // modal: pencere kapanana kadar burada bekler
            if (form.kaydedildiMi()) {
                doktorlariYenile();
                UiYardimcisi.basari(this, Dil.t("yonetici.doktorEklendi"));
            }
        });
    }

    private void doktorSil() {
        int satir = doktorTablosu.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("genel.tablodanSecin"));
            return;
        }
        Doktor d = doktorlar.get(satir);
        if (UiYardimcisi.onayla(this, Dil.t("yonetici.doktorSilSoru", d.getGorunenAd()))
                && UiYardimcisi.guvenliCalistir(this, () -> doktorDao.sil(d.getId()))) {
            UiYardimcisi.basari(this, Dil.t("genel.silindi", d.getGorunenAd()));
            doktorlariYenile();
        }
    }

    // ================================================================= Klinikler

    private JComponent kliniklerSayfasi() {
        Buton ekle = new Buton(Dil.t("genel.ekle"), Buton.Tur.BIRINCIL);
        Buton sil = new Buton(Dil.t("genel.sil"), Buton.Tur.IKINCIL);
        ekle.addActionListener(e -> klinikEkle());
        yeniKlinikAlani.addActionListener(e -> klinikEkle());
        sil.addActionListener(e -> klinikSil());

        return new Kart(Dil.t("yonetici.klinikListesi"), Dil.t("yonetici.klinikListesiAciklama"))
                .arac(yeniKlinikAlani, ekle, sil)
                .icerik(klinikTablosu.kaydirmali());
    }

    private void klinikleriYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            klinikler = bransDao.tumunuGetir();
            Map<Integer, Long> doktorSayilari = doktorDao.tumunuGetir().stream()
                    .collect(Collectors.groupingBy(d -> d.getBrans().getId(), Collectors.counting()));
            klinikModeli.setRowCount(0);
            for (Brans b : klinikler) {
                klinikModeli.addRow(new Object[] { b.getAd(), doktorSayilari.getOrDefault(b.getId(), 0L) });
            }
        });
    }

    private void klinikEkle() {
        String ad = yeniKlinikAlani.getText();
        if (UiYardimcisi.guvenliCalistir(this, () -> bransDao.ekle(new Brans(ad)))) {
            yeniKlinikAlani.setText("");
            UiYardimcisi.basari(this, Dil.t("yonetici.klinikEklendi", ad.trim()));
            klinikleriYenile();
        }
    }

    private void klinikSil() {
        int satir = klinikTablosu.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("genel.tablodanSecin"));
            return;
        }
        Brans b = klinikler.get(satir);
        if (UiYardimcisi.onayla(this, Dil.t("yonetici.klinikSilSoru", b.getAd()))
                && UiYardimcisi.guvenliCalistir(this, () -> bransDao.sil(b.getId()))) {
            UiYardimcisi.basari(this, Dil.t("genel.silindi", b.getAd()));
            klinikleriYenile();
        }
    }

    // ================================================================= Randevular

    private JComponent randevularSayfasi() {
        durumFiltresi.addItem(Dil.t("yonetici.tumDurumlar"));
        for (RandevuDurumu d : RandevuDurumu.values()) {
            durumFiltresi.addItem(d);
        }
        durumFiltresi.addActionListener(e -> randevuFiltresiUygula());
        UiYardimcisi.degisinceCalistir(randevuArama, this::randevuFiltresiUygula);
        randevuTablosu.setBosMesaj(Dil.t("yonetici.randevuBulunamadi"));
        randevuTablosu.sutunGenislikleri(115, 125, 120, 135, 135, 240, 110);

        return new Kart(Dil.t("yonetici.randevuListesi"), null)
                .arac(randevuArama, durumFiltresi)
                .icerik(randevuTablosu.kaydirmali());
    }

    private void randevulariYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            randevuModeli.setRandevular(randevuService.tumRandevular());
            randevuFiltresiUygula();
        });
    }

    private void randevuFiltresiUygula() {
        Object durum = durumFiltresi.getSelectedItem();
        String aranan = randevuArama.getText();
        IntPredicate durumUyuyor = satir ->
                !(durum instanceof RandevuDurumu d) || randevuModeli.getRandevu(satir).getDurum() == d;
        randevuTablosu.setSatirFiltresi(satir ->
                durumUyuyor.test(satir) && randevuTablosu.satirMetniIceriyor(satir, aranan));
    }
}
