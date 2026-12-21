package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.DefaultTableModel;

import com.klinik.dao.BransDao;
import com.klinik.dao.DoktorDao;
import com.klinik.dao.HastaneDao;
import com.klinik.dao.KonumDao;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Hastane;
import com.klinik.model.Il;
import com.klinik.model.Ilce;
import com.klinik.model.Randevu;
import com.klinik.model.RandevuDurumu;
import com.klinik.service.AramaKriteri;
import com.klinik.service.AramaSonucu;
import com.klinik.service.RandevuService;
import com.klinik.service.SikayetService;
import com.klinik.service.SikayetService.KlinikOnerisi;
import com.klinik.ui.bilesen.Avatar;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.IstatistikKarti;
import com.klinik.ui.bilesen.Kart;
import com.klinik.ui.bilesen.RandevuTabloModeli;
import com.klinik.ui.bilesen.RandevuTabloModeli.Sutun;
import com.klinik.ui.bilesen.SaatSecici;
import com.klinik.ui.bilesen.SecimKutusu;
import com.klinik.ui.bilesen.Tablo;
import com.klinik.ui.bilesen.TakvimPaneli;
import com.klinik.ui.tema.Tema;

/**
 * Hasta paneli. Randevu alma akışı:
 *   1) Arama: İl -> İlçe -> Klinik -> Hastane -> Hekim ("Farketmez" seçilebilir)
 *   2) Sonuçlar: uygun doktorlar, en erken boş randevuya göre sıralı
 *   3) Takvim ve saat: seçilen doktorun takviminden gün ve saat seçilir, randevu fişi verilir
 * Ayrıca "Randevularım" ve şikayetten klinik öneren "Neyim Var?" sayfaları vardır.
 */
public class HastaPenceresi extends AnaPencere<Hasta> {

    private static final long serialVersionUID = 1L;
    private static final String ARAMA = "ARAMA";
    private static final String TAKVIM = "TAKVIM";
    private static final int RANDEVU_AL_SAYFASI = 0;
    /** Takvimde günün "az yer kaldı" sayılacağı boş saat sayısı. */
    private static final int AZ_YER_SINIRI = 3;

    private final RandevuService randevuService = new RandevuService();
    private final SikayetService sikayetService = new SikayetService();
    private final KonumDao konumDao = new KonumDao();
    private final HastaneDao hastaneDao = new HastaneDao();
    private final DoktorDao doktorDao = new DoktorDao();
    private final BransDao bransDao = new BransDao();

    // ---- Randevu Al: arama
    private final CardLayout randevuAlDuzeni = new CardLayout();
    private final JPanel randevuAlKartlari = Tema.panel(randevuAlDuzeni);
    private final SecimKutusu<Il> ilKutusu = new SecimKutusu<>();
    private final SecimKutusu<Ilce> ilceKutusu = new SecimKutusu<>();
    private final SecimKutusu<Brans> klinikKutusu = new SecimKutusu<>();
    private final SecimKutusu<Hastane> hastaneKutusu = new SecimKutusu<>();
    private final SecimKutusu<Doktor> hekimKutusu = new SecimKutusu<>();
    private final DefaultTableModel sonucModeli = saltOkunurModel();
    private final Tablo sonucTablosu = new Tablo(sonucModeli);
    private final Kart sonucKarti = new Kart(Dil.t("arama.sonuclar"), Dil.t("arama.sonuclarAciklama"));
    private List<AramaSonucu> sonuclar = new ArrayList<>();

    // ---- Randevu Al: takvim ve saat
    private Doktor secilenDoktor;
    private final JPanel avatarYeri = Tema.panel(new BorderLayout());
    private final JLabel doktorAdi = Tema.etiket(" ", Tema.ALT_BASLIK, Tema.METIN);
    private final JLabel doktorDetay = Tema.etiket(" ", Tema.YAZI, Tema.METIN_SOLUK);
    private final JLabel doktorGunleri = Tema.etiket(" ", Tema.YAZI_KUCUK, Tema.METIN_SOLUK);
    private final TakvimPaneli takvim = new TakvimPaneli();
    private final Buton enYakinGunButonu = new Buton(" ", Buton.Tur.HAYALET);
    private final Kart saatKarti = new Kart(Dil.t("saat.kartBaslik"), Dil.t("saat.gunSecin"));
    private final SaatSecici saatSecici = new SaatSecici();
    private final JTextArea sikayetAlani = new JTextArea(3, 20);
    private final JLabel ozet = Tema.etiket(" ", Tema.YAZI, Tema.METIN_SOLUK);
    private final Buton onayButonu = new Buton(Dil.t("saat.onayla"), Buton.Tur.BIRINCIL);
    /** Takvimde gösterilen ayın her günü için boş saat sayısı. */
    private Map<LocalDate, Integer> musaitlik = new HashMap<>();
    private LocalDate enYakinGun;

    // ---- Randevularım
    private final IstatistikKarti yaklasanKarti = new IstatistikKarti(Dil.t("randevularim.yaklasan"), Tema.BIRINCIL);
    private final IstatistikKarti tamamlananKarti = new IstatistikKarti(Dil.t("randevularim.tamamlanan"), Tema.BASARI);
    private final IstatistikKarti iptalKarti = new IstatistikKarti(Dil.t("randevularim.iptal"), Tema.PASIF);
    private final IstatistikKarti gelinmeyenKarti = new IstatistikKarti(Dil.t("randevularim.gelinmeyen"), Tema.TEHLIKE);
    private final RandevuTabloModeli tabloModeli = new RandevuTabloModeli(
            Sutun.NO, Sutun.TARIH, Sutun.HASTANE, Sutun.BRANS, Sutun.DOKTOR, Sutun.DURUM);
    private final Tablo randevuTablosu = tabloModeli.tabloOlustur();
    private final JComboBox<String> filtreKutusu = new JComboBox<>(new String[] {
            Dil.t("filtre.tumu"), Dil.t("filtre.yaklasan"), Dil.t("filtre.gecmis"), Dil.t("filtre.iptal") });

    // ---- Neyim Var?
    private final JTextArea neyimVarMetni = new JTextArea(4, 30);
    private final JPanel oneriListesi = Tema.panel(null);

    public HastaPenceresi(Hasta hasta) {
        super(hasta);
    }

    @Override
    protected List<Sayfa> sayfalariOlustur() {
        return List.of(
                new Sayfa(Dil.t("sayfa.randevuAl"), Dil.t("sayfa.randevuAlAciklama"), randevuAlSayfasi(), null),
                new Sayfa(Dil.t("sayfa.randevularim"), Dil.t("sayfa.randevularimAciklama"),
                        randevularimSayfasi(), this::randevularimiYenile),
                new Sayfa(Dil.t("sayfa.neyimVar"), Dil.t("sayfa.neyimVarAciklama"), neyimVarSayfasi(), null));
    }

    @Override
    protected Map<String, String> profilBilgileri() {
        Map<String, String> bilgiler = super.profilBilgileri();   // ortak alanlar + hastaya özel alanlar
        bilgiler.put(Dil.t("profil.tc"), kullanici.getTcNo());
        bilgiler.put(Dil.t("profil.dogumTarihi"), kullanici.getDogumTarihi() == null ? "–"
                : kullanici.getDogumTarihi().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        + "  (" + Dil.t("profil.yas", kullanici.getYas()) + ")");
        return bilgiler;
    }

    // ================================================================= 1) Arama

    private JComponent randevuAlSayfasi() {
        randevuAlKartlari.add(aramaGorunumu(), ARAMA);
        randevuAlKartlari.add(takvimGorunumu(), TAKVIM);
        return randevuAlKartlari;
    }

    private JComponent aramaGorunumu() {
        Buton araButonu = new Buton(Dil.t("arama.ara"), Buton.Tur.BIRINCIL);
        JPanel butonHucresi = Tema.panel(new BorderLayout());
        butonHucresi.add(araButonu, BorderLayout.SOUTH);

        JPanel izgara = Tema.panel(new GridLayout(2, 3, 16, 14));
        izgara.add(Tema.etiketli(Dil.t("alan.il") + " *", ilKutusu));
        izgara.add(Tema.etiketli(Dil.t("alan.ilce"), ilceKutusu));
        izgara.add(Tema.etiketli(Dil.t("alan.klinik") + " *", klinikKutusu));
        izgara.add(Tema.etiketli(Dil.t("alan.hastane"), hastaneKutusu));
        izgara.add(Tema.etiketli(Dil.t("arama.hekim"), hekimKutusu));
        izgara.add(butonHucresi);

        Buton neyimVarBaglantisi = new Buton(Dil.t("arama.neyimVarBaglanti"), Buton.Tur.HAYALET);
        neyimVarBaglantisi.addActionListener(e -> sayfaAc(2));
        Kart kriterKarti = new Kart(Dil.t("arama.baslik"), Dil.t("arama.aciklama"))
                .arac(neyimVarBaglantisi).icerik(izgara);

        Buton secButonu = new Buton(Dil.t("arama.randevuSec"), Buton.Tur.BIRINCIL);
        secButonu.addActionListener(e -> sonucSec());
        sonucTablosu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    sonucSec();
                }
            }
        });
        sonucTablosu.setBosMesaj(Dil.t("arama.henuzAramaYok"));
        sonucTablosu.sutunGenislikleri(300, 150, 170, 210);
        sonucKarti.arac(secButonu).icerik(sonucTablosu.kaydirmali());

        JPanel gorunum = Tema.panel(new BorderLayout(0, 20));
        gorunum.add(kriterKarti, BorderLayout.NORTH);
        gorunum.add(sonucKarti, BorderLayout.CENTER);

        // Zincirleme seçim: il -> ilçe -> (klinik) -> hastane -> hekim
        UiYardimcisi.guvenliCalistir(this, () -> {
            ilKutusu.setSecenekler(null, konumDao.iller());
            klinikKutusu.setSecenekler(Dil.t("arama.klinikSeciniz"), bransDao.tumunuGetir());
        });
        ilKutusu.addActionListener(e -> ilDegisti());
        ilceKutusu.addActionListener(e -> hastaneleriYukle());
        klinikKutusu.addActionListener(e -> hastaneleriYukle());
        hastaneKutusu.addActionListener(e -> hekimleriYukle());
        araButonu.addActionListener(e -> ara());
        ilDegisti();
        return gorunum;
    }

    private DefaultTableModel saltOkunurModel() {
        return new DefaultTableModel(new String[] {
                Dil.t("alan.hastane"), Dil.t("sutun.KONUM"), Dil.t("fis.hekim"), Dil.t("arama.ilkBos") }, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
    }

    private void ilDegisti() {
        Il il = ilKutusu.getSecilen();
        UiYardimcisi.guvenliCalistir(this, () ->
                ilceKutusu.setSecenekler(Dil.t("genel.farketmez"), il == null ? List.of() : konumDao.ilceler(il)));
        hastaneleriYukle();
    }

    private void hastaneleriYukle() {
        Brans klinik = klinikKutusu.getSecilen();
        UiYardimcisi.guvenliCalistir(this, () -> hastaneKutusu.setSecenekler(Dil.t("genel.farketmez"),
                hastaneDao.ara(ilKutusu.getSecilen(), ilceKutusu.getSecilen(), klinik == null ? null : klinik.getId())));
        hekimleriYukle();
    }

    private void hekimleriYukle() {
        Brans klinik = klinikKutusu.getSecilen();
        hekimKutusu.setEnabled(klinik != null);
        UiYardimcisi.guvenliCalistir(this, () -> hekimKutusu.setSecenekler(Dil.t("genel.farketmez"),
                klinik == null ? List.of()
                        : doktorDao.ara(ilKutusu.getSecilen(), ilceKutusu.getSecilen(), hastaneKutusu.getSecilen(), klinik)));
    }

    private void ara() {
        sonucModeli.setRowCount(0);
        sonuclar = new ArrayList<>();
        AramaKriteri kriter = new AramaKriteri(ilKutusu.getSecilen(), ilceKutusu.getSecilen(),
                klinikKutusu.getSecilen(), hastaneKutusu.getSecilen(), hekimKutusu.getSecilen());
        UiYardimcisi.guvenliCalistir(this, () -> {
            sonuclar = randevuService.randevuAra(kullanici, kriter);
            DateTimeFormatter bicim = Dil.tarihBicimi("d MMMM EEEE, HH:mm");
            for (AramaSonucu s : sonuclar) {
                Doktor d = s.doktor();
                sonucModeli.addRow(new Object[] { d.getHastane().getAd(), d.getHastane().getKonum(), d.getGorunenAd(),
                        s.bosRandevuVarMi() ? s.ilkBosZaman().format(bicim) : Dil.t("arama.bosYok") });
            }
        });
        long bos = sonuclar.stream().filter(AramaSonucu::bosRandevuVarMi).count();
        sonucTablosu.setBosMesaj(Dil.t("arama.doktorBulunamadi"));
        sonucKarti.setAciklama(sonuclar.isEmpty() ? Dil.t("arama.sonuclarAciklama")
                : Dil.t("arama.sonucSayisi", sonuclar.size(), bos));
        if (!sonuclar.isEmpty()) {
            sonucTablosu.setRowSelectionInterval(0, 0);
        }
    }

    private void sonucSec() {
        int satir = sonucTablosu.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("arama.satirSecin"));
            return;
        }
        AramaSonucu sonuc = sonuclar.get(satir);
        if (!sonuc.bosRandevuVarMi()) {
            UiYardimcisi.uyari(this, Dil.t("arama.bosYokUyari"));
            return;
        }
        doktoruAc(sonuc.doktor());
    }

    // ================================================================= 2) Takvim ve saat

    private JComponent takvimGorunumu() {
        // Seçilen doktorun bilgi şeridi
        JPanel yazilar = Tema.panel(null);
        yazilar.setLayout(new BoxLayout(yazilar, BoxLayout.Y_AXIS));
        yazilar.add(doktorAdi);
        yazilar.add(Box.createVerticalStrut(3));
        yazilar.add(doktorDetay);
        yazilar.add(Box.createVerticalStrut(2));
        yazilar.add(doktorGunleri);
        Buton geri = new Buton("←  " + Dil.t("takvim.geri"), Buton.Tur.IKINCIL);
        geri.addActionListener(e -> randevuAlDuzeni.show(randevuAlKartlari, ARAMA));
        JPanel geriKutusu = Tema.panel(new BorderLayout());
        geriKutusu.add(geri, BorderLayout.CENTER);
        JPanel bilgi = Tema.panel(new BorderLayout(16, 0));
        bilgi.add(avatarYeri, BorderLayout.WEST);
        bilgi.add(yazilar, BorderLayout.CENTER);
        bilgi.add(geriKutusu, BorderLayout.EAST);
        Kart doktorKarti = new Kart().icerik(bilgi);

        // Takvim
        takvim.setSecilebilir(gun -> musaitlik.getOrDefault(gun, 0) > 0);
        takvim.setIsaretRengi(this::musaitlikRengi);
        takvim.lejantEkle(Tema.BASARI, Dil.t("takvim.musait"));
        takvim.lejantEkle(Tema.UYARI, Dil.t("takvim.azYer"));
        takvim.lejantEkle(Tema.TEHLIKE, Dil.t("takvim.dolu"));
        takvim.setAyDinleyici(this::musaitligiYukle);
        takvim.addSecimDinleyici(this::gunSecildi);
        enYakinGunButonu.setBorder(new EmptyBorder(8, 10, 8, 10));
        enYakinGunButonu.addActionListener(e -> {
            if (enYakinGun != null) {
                takvim.setSecili(enYakinGun);
            }
        });
        JPanel takvimIci = Tema.panel(new BorderLayout(0, 10));
        takvimIci.add(takvim, BorderLayout.CENTER);
        takvimIci.add(enYakinGunButonu, BorderLayout.SOUTH);
        Kart takvimKarti = new Kart(Dil.t("takvim.kartBaslik"),
                Dil.t("takvim.kartAciklama", RandevuService.RANDEVU_ACIK_AY)).icerik(takvimIci);

        // Saat, şikayet ve onay
        sikayetAlani.setLineWrap(true);
        sikayetAlani.setWrapStyleWord(true);
        sikayetAlani.setFont(Tema.YAZI);
        sikayetAlani.setBorder(new EmptyBorder(8, 10, 8, 10));
        JPanel onaySatiri = Tema.panel(new BorderLayout(16, 0));
        onaySatiri.add(ozet, BorderLayout.CENTER);
        onaySatiri.add(onayButonu, BorderLayout.EAST);
        JPanel alt = Tema.panel(new BorderLayout(0, 16));
        alt.add(Tema.etiketli(Dil.t("saat.sikayet"), new JScrollPane(sikayetAlani)), BorderLayout.CENTER);
        alt.add(onaySatiri, BorderLayout.SOUTH);
        JPanel saatIci = Tema.panel(new BorderLayout(0, 16));
        saatIci.add(saatSecici, BorderLayout.NORTH);
        saatIci.add(alt, BorderLayout.SOUTH);
        saatKarti.icerik(saatIci);
        saatSecici.addSecimDinleyici(this::ozetiGuncelle);
        onayButonu.addActionListener(e -> randevuAl());

        JPanel orta = Tema.panel(new BorderLayout(20, 0));
        orta.add(takvimKarti, BorderLayout.WEST);
        orta.add(saatKarti, BorderLayout.CENTER);
        JPanel gorunum = Tema.panel(new BorderLayout(0, 16));
        gorunum.add(doktorKarti, BorderLayout.NORTH);
        gorunum.add(orta, BorderLayout.CENTER);
        return gorunum;
    }

    /** Sonuç listesinden seçilen doktorun takvimini açar; en yakın boş gün otomatik seçilir. */
    private void doktoruAc(Doktor d) {
        secilenDoktor = d;
        avatarYeri.removeAll();
        avatarYeri.add(new Avatar(d.getAd(), d.getSoyad(), 48), BorderLayout.NORTH);
        doktorAdi.setText(d.getGorunenAd() + "  ·  " + d.getBrans().getAd());
        doktorDetay.setText(d.getHastane().getAd() + "  ·  " + d.getHastane().getKonum()
                + (d.getOdaNo() == null ? "" : "  ·  " + Dil.t("fis.oda") + " " + d.getOdaNo()));
        doktorGunleri.setText(Dil.t("takvim.calismaGunleri", d.getCalismaGunleriMetni()));
        takvim.setSinirlar(LocalDate.now(), randevuService.sonRandevuTarihi());
        saatSecici.mesajGoster(Dil.t("saat.gunSecin"));
        saatKarti.setAciklama(Dil.t("saat.gunSecin"));

        UiYardimcisi.guvenliCalistir(this, () -> {
            enYakinGun = randevuService.enYakinMusaitGun(d).orElse(null);
            if (enYakinGun == null) {
                enYakinGunButonu.setText(Dil.t("takvim.bosGunYok", RandevuService.RANDEVU_ACIK_AY));
                enYakinGunButonu.setEnabled(false);
                musaitligiYukle(takvim.getAy());
            } else {
                enYakinGunButonu.setText(Dil.t("takvim.enYakin",
                        enYakinGun.format(Dil.tarihBicimi("d MMMM EEEE"))) + "  →");
                enYakinGunButonu.setEnabled(true);
                musaitligiYukle(YearMonth.from(enYakinGun));
                takvim.setSecili(enYakinGun);
            }
        });
        randevuAlDuzeni.show(randevuAlKartlari, TAKVIM);
    }

    /** Takvimde gösterilen ay değişince o ayın doluluk bilgisi tek sorguyla yüklenir. */
    private void musaitligiYukle(YearMonth ay) {
        Doktor d = secilenDoktor;
        UiYardimcisi.guvenliCalistir(this, () -> {
            musaitlik = d == null ? new HashMap<>() : randevuService.aylikMusaitSaatSayilari(d, ay);
            takvim.yenile();
        });
    }

    private Color musaitlikRengi(LocalDate gun) {
        Integer bos = musaitlik.get(gun);
        if (bos == null) {
            return null;   // doktorun çalışmadığı veya randevu verilmeyen gün: nokta yok
        }
        return bos == 0 ? Tema.TEHLIKE : bos <= AZ_YER_SINIRI ? Tema.UYARI : Tema.BASARI;
    }

    private void gunSecildi(LocalDate gun) {
        Doktor d = secilenDoktor;
        if (d == null) {
            return;
        }
        saatKarti.setAciklama(gun.format(Dil.tarihBicimi("d MMMM yyyy, EEEE")));
        UiYardimcisi.guvenliCalistir(this, () -> saatSecici.setSaatler(randevuService.gunlukSaatDurumu(d, gun)));
        ozetiGuncelle();
    }

    private void ozetiGuncelle() {
        LocalDate gun = takvim.getSecili();
        LocalTime saat = saatSecici.getSecilenSaat();
        boolean hazir = secilenDoktor != null && gun != null && saat != null;
        onayButonu.setEnabled(hazir);
        ozet.setForeground(hazir ? Tema.METIN : Tema.METIN_SOLUK);
        ozet.setText(hazir
                ? secilenDoktor.getGorunenAd() + "  ·  " + gun.format(Dil.tarihBicimi("d MMMM EEEE")) + "  ·  " + saat
                : Dil.t("saat.ozetBos"));
    }

    private void randevuAl() {
        Doktor d = secilenDoktor;
        LocalDate gun = takvim.getSecili();
        LocalTime saat = saatSecici.getSecilenSaat();
        Randevu[] alinan = new Randevu[1];
        boolean basarili = UiYardimcisi.guvenliCalistir(this, () ->
                alinan[0] = randevuService.randevuAl(kullanici, d, LocalDateTime.of(gun, saat), sikayetAlani.getText()));
        if (basarili) {
            sikayetAlani.setText("");
            UiYardimcisi.basari(this, Dil.t("randevu.alindi", alinan[0].getRandevuNo()));
            new RandevuFisiDialog(this, alinan[0]).setVisible(true);
        }
        musaitligiYukle(takvim.getAy());
        gunSecildi(gun);
    }

    // ================================================================= Randevularım

    private JComponent randevularimSayfasi() {
        JPanel istatistikler = Tema.panel(new GridLayout(1, 4, 16, 0));
        istatistikler.add(yaklasanKarti);
        istatistikler.add(tamamlananKarti);
        istatistikler.add(iptalKarti);
        istatistikler.add(gelinmeyenKarti);

        Buton fisButonu = new Buton(Dil.t("randevularim.fis"), Buton.Tur.IKINCIL);
        Buton iptalButonu = new Buton(Dil.t("randevularim.iptalEt"), Buton.Tur.TEHLIKE);
        fisButonu.addActionListener(e -> {
            Randevu r = seciliRandevu();
            if (r != null) {
                new RandevuFisiDialog(this, r).setVisible(true);
            }
        });
        iptalButonu.addActionListener(e -> seciliRandevuyuIptalEt());
        filtreKutusu.addActionListener(e -> filtreUygula());
        randevuTablosu.sutunGenislikleri(125, 130, 250, 150, 140, 115);
        randevuTablosu.setBosMesaj(Dil.t("randevularim.bos"));

        Kart tabloKarti = new Kart(Dil.t("randevularim.kartBaslik"),
                Dil.t("randevularim.kartAciklama", Randevu.IPTAL_SINIRI_DK))
                .arac(filtreKutusu, fisButonu, iptalButonu)
                .icerik(randevuTablosu.kaydirmali());

        JPanel sayfa = Tema.panel(new BorderLayout(0, 20));
        sayfa.add(istatistikler, BorderLayout.NORTH);
        sayfa.add(tabloKarti, BorderLayout.CENTER);
        return sayfa;
    }

    private void randevularimiYenile() {
        UiYardimcisi.guvenliCalistir(this, () -> {
            List<Randevu> liste = randevuService.hastaninRandevulari(kullanici);
            tabloModeli.setRandevular(liste);
            yaklasanKarti.setDeger(liste.stream().filter(Randevu::yaklasanMi).count());
            tamamlananKarti.setDeger(say(liste, RandevuDurumu.TAMAMLANDI));
            iptalKarti.setDeger(say(liste, RandevuDurumu.IPTAL));
            gelinmeyenKarti.setDeger(say(liste, RandevuDurumu.GELMEDI));
            filtreUygula();
        });
    }

    private static long say(List<Randevu> liste, RandevuDurumu durum) {
        return liste.stream().filter(r -> r.getDurum() == durum).count();
    }

    private void filtreUygula() {
        int secim = filtreKutusu.getSelectedIndex();
        randevuTablosu.setSatirFiltresi(secim == 0 ? null : satir -> {
            Randevu r = tabloModeli.getRandevu(satir);
            return switch (secim) {
                case 1 -> r.yaklasanMi();
                case 2 -> r.getDurum() != RandevuDurumu.IPTAL && !r.yaklasanMi();
                default -> r.getDurum() == RandevuDurumu.IPTAL;
            };
        });
    }

    private Randevu seciliRandevu() {
        int satir = randevuTablosu.seciliModelSatiri();
        if (satir < 0) {
            UiYardimcisi.uyari(this, Dil.t("genel.tablodanSecin"));
            return null;
        }
        return tabloModeli.getRandevu(satir);
    }

    private void seciliRandevuyuIptalEt() {
        Randevu r = seciliRandevu();
        if (r == null || !UiYardimcisi.onayla(this, Dil.t("randevularim.iptalSoru",
                r.getTarihSaatMetni(), r.getDoktor().getGorunenAd()))) {
            return;
        }
        if (UiYardimcisi.guvenliCalistir(this, () -> randevuService.iptalEt(r))) {
            UiYardimcisi.basari(this, Dil.t("randevularim.iptalEdildi"));
        }
        randevularimiYenile();
        if (secilenDoktor != null) {
            musaitligiYukle(takvim.getAy());
        }
    }

    // ================================================================= Neyim Var?

    private JComponent neyimVarSayfasi() {
        neyimVarMetni.setLineWrap(true);
        neyimVarMetni.setWrapStyleWord(true);
        neyimVarMetni.setFont(Tema.YAZI);
        neyimVarMetni.setBorder(new EmptyBorder(8, 10, 8, 10));

        Buton oner = new Buton(Dil.t("neyimVar.oner"), Buton.Tur.BIRINCIL);
        oner.addActionListener(e -> klinikOner());
        JLabel uyari = Tema.etiket(Dil.t("neyimVar.uyari"), Tema.YAZI_KUCUK, Tema.TEHLIKE_KOYU);
        JPanel butonSatiri = Tema.panel(new BorderLayout(16, 0));
        butonSatiri.add(uyari, BorderLayout.CENTER);
        butonSatiri.add(oner, BorderLayout.EAST);

        JPanel giris = Tema.panel(new BorderLayout(0, 14));
        giris.add(Tema.etiketli(Dil.t("neyimVar.sikayetiniz"), new JScrollPane(neyimVarMetni)), BorderLayout.CENTER);
        giris.add(butonSatiri, BorderLayout.SOUTH);
        Kart girisKarti = new Kart(Dil.t("neyimVar.kartBaslik"), Dil.t("neyimVar.kartAciklama")).icerik(giris);

        oneriListesi.setLayout(new BoxLayout(oneriListesi, BoxLayout.Y_AXIS));
        oneriListesi.add(Tema.etiket(Dil.t("neyimVar.henuzYok"), Tema.YAZI, Tema.METIN_SOLUK));
        Kart oneriKarti = new Kart(Dil.t("neyimVar.onerilenler"), null).icerik(oneriListesi);

        JPanel ust = Tema.panel(new BorderLayout(0, 20));
        ust.add(girisKarti, BorderLayout.NORTH);
        ust.add(oneriKarti, BorderLayout.CENTER);
        JPanel sayfa = Tema.panel(new BorderLayout());
        sayfa.add(ust, BorderLayout.NORTH);
        return sayfa;
    }

    private void klinikOner() {
        String metin = neyimVarMetni.getText();
        UiYardimcisi.guvenliCalistir(this, () -> {
            List<KlinikOnerisi> oneriler = sikayetService.klinikOner(metin);
            oneriListesi.removeAll();
            if (oneriler.isEmpty()) {
                oneriListesi.add(Tema.etiket(Dil.t("neyimVar.bulunamadi"), Tema.YAZI, Tema.METIN_SOLUK));
            }
            for (int i = 0; i < oneriler.size(); i++) {
                oneriListesi.add(oneriSatiri(i + 1, oneriler.get(i), metin));
            }
            oneriListesi.revalidate();
            oneriListesi.repaint();
        });
    }

    private JComponent oneriSatiri(int sira, KlinikOnerisi oneri, String sikayet) {
        JPanel yazilar = Tema.panel(null);
        yazilar.setLayout(new BoxLayout(yazilar, BoxLayout.Y_AXIS));
        String baslik = sira + ".  " + oneri.brans().getAd() + (sira == 1 ? "   (" + Dil.t("neyimVar.enUygun") + ")" : "");
        yazilar.add(Tema.etiket(baslik, Tema.ALT_BASLIK, sira == 1 ? Tema.BIRINCIL_KOYU : Tema.METIN));
        yazilar.add(Box.createVerticalStrut(4));
        yazilar.add(Tema.etiket(Dil.t("neyimVar.eslesen", String.join(", ", oneri.eslesenKelimeler())),
                Tema.YAZI_KUCUK, Tema.METIN_SOLUK));

        Buton ara = new Buton(Dil.t("neyimVar.randevuAra"), sira == 1 ? Buton.Tur.BIRINCIL : Buton.Tur.IKINCIL);
        ara.addActionListener(e -> {
            klinikKutusu.setSecilen(oneri.brans());   // dinleyici hastane/hekim listelerini yeniler
            sikayetAlani.setText(sikayet);
            sayfaAc(RANDEVU_AL_SAYFASI);
            randevuAlDuzeni.show(randevuAlKartlari, ARAMA);
            ara();
        });
        JPanel butonKutusu = Tema.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        butonKutusu.add(ara);

        JPanel satir = Tema.panel(new BorderLayout(16, 0));
        satir.setBorder(new CompoundBorder(new MatteBorder(sira == 1 ? 0 : 1, 0, 0, 0, Tema.CIZGI),
                new EmptyBorder(12, 0, 12, 0)));
        satir.add(yazilar, BorderLayout.CENTER);
        satir.add(butonKutusu, BorderLayout.EAST);
        satir.setAlignmentX(Component.LEFT_ALIGNMENT);
        return satir;
    }
}
