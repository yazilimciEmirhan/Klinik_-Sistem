package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import com.klinik.i18n.Dil;
import com.klinik.model.Kullanici;
import com.klinik.ui.bilesen.Avatar;
import com.klinik.ui.bilesen.DilSecici;
import com.klinik.ui.bilesen.Kart;
import com.klinik.ui.bilesen.Logo;
import com.klinik.ui.tema.Tema;

/**
 * Giriş sonrası açılan tüm pencerelerin ortak atası (soyut sınıf).
 *
 * Solda koyu renkli bir kenar çubuğu (logo, kullanıcı bilgisi, menü, çıkış) ve sağda
 * seçili sayfa bulunur. Kenar çubuğu ve "Profilim" sayfası herkes için aynıdır; burada
 * bir kez yazıldı. Menüde hangi sayfaların olacağı ise role göre değiştiğinden
 * sayfalariOlustur() soyut bırakıldı: HastaPenceresi, DoktorPenceresi ve
 * YoneticiPenceresi bu metodu kendine göre yazar.
 *
 * Generic T sayesinde HastaPenceresi içinde "kullanici" alanı doğrudan Hasta tipindedir.
 */
public abstract class AnaPencere<T extends Kullanici> extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Menüdeki bir sayfa. gosterilince: sayfa her açıldığında çalışır (ör. verileri yenilemek için), null olabilir. */
    protected record Sayfa(String baslik, String aciklama, JComponent icerik, Runnable gosterilince) {
    }

    protected final T kullanici;

    private final CardLayout sayfaDuzeni = new CardLayout();
    private final JPanel sayfaAlani = new JPanel(sayfaDuzeni);
    private final List<MenuOgesi> menuOgeleri = new ArrayList<>();
    private final List<Sayfa> sayfalar = new ArrayList<>();
    private int aktifSayfa = 0;

    protected AnaPencere(T kullanici) {
        super(Dil.t("pencere.baslik", kullanici.getRol().getAciklama()));
        this.kullanici = kullanici;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    /** Alt sınıfın menüde göstereceği sayfalar (Profilim sayfası otomatik eklenir). */
    protected abstract List<Sayfa> sayfalariOlustur();

    /**
     * Profil sayfasında gösterilecek bilgiler. Alt sınıflar super'i çağırıp kendi
     * alanlarını ekler (ör. doktor branşını, hasta TC numarasını).
     */
    protected Map<String, String> profilBilgileri() {
        Map<String, String> bilgiler = new LinkedHashMap<>();
        bilgiler.put(Dil.t("profil.adSoyad"), kullanici.getTamAd());
        bilgiler.put(Dil.t("profil.kullaniciAdi"), kullanici.getKullaniciAdi());
        bilgiler.put(Dil.t("profil.rol"), kullanici.getRol().getAciklama());
        bilgiler.put(Dil.t("profil.telefon"), bosIseCizgi(kullanici.getTelefon()));
        bilgiler.put(Dil.t("profil.email"), bosIseCizgi(kullanici.getEmail()));
        return bilgiler;
    }

    protected static String bosIseCizgi(String deger) {
        return deger == null || deger.isBlank() ? "–" : deger;
    }

    /**
     * Pencereyi kurar ve gösterir. İçerik kurucuda değil burada oluşturulur; çünkü kurucu
     * içinden soyut metot çağırmak, alt sınıfın alanları henüz hazır değilken çalışır.
     */
    public void goster() {
        sayfalar.addAll(sayfalariOlustur());
        sayfalar.add(profilSayfasi());

        sayfaAlani.setBackground(Tema.ARKA_PLAN);
        for (int i = 0; i < sayfalar.size(); i++) {
            sayfaAlani.add(sayfaCercevesi(sayfalar.get(i)), String.valueOf(i));
        }

        JPanel kok = new JPanel(new BorderLayout());
        kok.add(kenarCubugu(), BorderLayout.WEST);
        kok.add(sayfaAlani, BorderLayout.CENTER);
        setContentPane(kok);

        setSize(1240, 790);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        setVisible(true);
        sayfaAc(0);
    }

    /** Menüdeki sayfayı açar (0'dan başlayan sıra numarasıyla). */
    public void sayfaAc(int indeks) {
        aktifSayfa = indeks;
        sayfaDuzeni.show(sayfaAlani, String.valueOf(indeks));
        for (int i = 0; i < menuOgeleri.size(); i++) {
            menuOgeleri.get(i).setSecili(i == indeks);
        }
        Runnable gosterilince = sayfalar.get(indeks).gosterilince();
        if (gosterilince != null) {
            gosterilince.run();
        }
    }

    /** Dil değişince pencere yeni dilde baştan kurulur; aynı boyutta ve aynı sayfada açılır. */
    private void dilDegisti() {
        java.awt.Rectangle konum = getBounds();
        int sayfa = aktifSayfa;
        dispose();
        AnaPencere<?> yeni = PencereFabrikasi.olustur(kullanici);
        yeni.goster();
        yeni.setBounds(konum);
        yeni.sayfaAc(sayfa);
    }

    // ---------------------------------------------------------------- sayfa düzeni

    private JComponent sayfaCercevesi(Sayfa sayfa) {
        JPanel baslik = Tema.panel(null);
        baslik.setLayout(new BoxLayout(baslik, BoxLayout.Y_AXIS));
        baslik.add(Tema.etiket(sayfa.baslik(), Tema.BASLIK, Tema.METIN));
        if (sayfa.aciklama() != null) {
            JLabel aciklama = Tema.etiket(sayfa.aciklama(), Tema.YAZI, Tema.METIN_SOLUK);
            aciklama.setBorder(new EmptyBorder(4, 0, 0, 0));
            baslik.add(aciklama);
        }

        JPanel cerceve = new JPanel(new BorderLayout(0, 22));
        cerceve.setBackground(Tema.ARKA_PLAN);
        cerceve.setBorder(new EmptyBorder(26, 32, 28, 32));
        cerceve.add(baslik, BorderLayout.NORTH);
        cerceve.add(sayfa.icerik(), BorderLayout.CENTER);
        return cerceve;
    }

    private Sayfa profilSayfasi() {
        JPanel kimlik = Tema.panel(null);
        kimlik.setLayout(new BoxLayout(kimlik, BoxLayout.Y_AXIS));
        Avatar avatar = new Avatar(kullanici.getAd(), kullanici.getSoyad(), 72);
        avatar.setAlignmentX(Component.LEFT_ALIGNMENT);
        kimlik.add(avatar);
        kimlik.add(Box.createVerticalStrut(14));
        kimlik.add(Tema.etiket(kullanici.getGorunenAd(), Tema.ALT_BASLIK, Tema.METIN));
        kimlik.add(Box.createVerticalStrut(4));
        kimlik.add(Tema.etiket(kullanici.getRol().getAciklama(), Tema.YAZI, Tema.METIN_SOLUK));
        kimlik.setBorder(new EmptyBorder(0, 0, 0, 32));

        JPanel alanlar = Tema.panel(new GridLayout(0, 2, 32, 18));
        profilBilgileri().forEach((ad, deger) -> {
            JPanel kutu = Tema.panel(new BorderLayout(0, 4));
            kutu.add(Tema.etiket(ad, Tema.YAZI_KUCUK_KALIN, Tema.METIN_SOLUK), BorderLayout.NORTH);
            kutu.add(Tema.etiket(deger, Tema.YAZI, Tema.METIN), BorderLayout.CENTER);
            alanlar.add(kutu);
        });

        JPanel ic = Tema.panel(new BorderLayout());
        ic.add(kimlik, BorderLayout.WEST);
        ic.add(alanlar, BorderLayout.CENTER);

        JPanel sayfa = Tema.panel(new BorderLayout());
        sayfa.add(new Kart(Dil.t("profil.kartBaslik"), Dil.t("profil.kartAciklama")).icerik(ic), BorderLayout.NORTH);
        return new Sayfa(Dil.t("profil.sayfa"), Dil.t("profil.sayfaAciklama"), sayfa, null);
    }

    // ---------------------------------------------------------------- kenar çubuğu

    private JComponent kenarCubugu() {
        JPanel cubuk = new JPanel();
        cubuk.setLayout(new BoxLayout(cubuk, BoxLayout.Y_AXIS));
        cubuk.setBackground(Tema.KENAR_CUBUGU);
        cubuk.setPreferredSize(new Dimension(250, 0));
        cubuk.setBorder(new EmptyBorder(22, 0, 18, 0));

        // Logo ve uygulama adı
        JPanel marka = Tema.panel(new BorderLayout(12, 0));
        marka.setBorder(new EmptyBorder(0, 22, 0, 22));
        marka.add(new Logo(36, Tema.BIRINCIL, java.awt.Color.WHITE), BorderLayout.WEST);
        JPanel markaYazi = Tema.panel(new GridLayout(2, 1));
        markaYazi.add(Tema.etiket(Dil.t("uygulama.kisaAd"), Tema.ALT_BASLIK, java.awt.Color.WHITE));
        markaYazi.add(Tema.etiket(Dil.t("uygulama.altAd"), Tema.YAZI_KUCUK, Tema.KENAR_CUBUGU_METIN));
        marka.add(markaYazi, BorderLayout.CENTER);
        sola(cubuk, marka);

        cubuk.add(Box.createVerticalStrut(26));

        // Giriş yapan kullanıcı
        JPanel kullaniciKutusu = Tema.panel(new BorderLayout(12, 0));
        kullaniciKutusu.setBorder(new javax.swing.border.CompoundBorder(
                new MatteBorder(1, 0, 1, 0, Tema.KENAR_CUBUGU_USTUNDE), new EmptyBorder(14, 22, 14, 22)));
        kullaniciKutusu.add(new Avatar(kullanici.getAd(), kullanici.getSoyad(), 38), BorderLayout.WEST);
        JPanel kullaniciYazi = Tema.panel(new GridLayout(2, 1));
        String ad = kullanici.getRol() == com.klinik.model.Rol.DOKTOR ? kullanici.getGorunenAd() : kullanici.getTamAd();
        kullaniciYazi.add(Tema.etiket(ad, Tema.YAZI_KALIN, java.awt.Color.WHITE));
        kullaniciYazi.add(Tema.etiket(kullanici.getRol().getAciklama(), Tema.YAZI_KUCUK, Tema.KENAR_CUBUGU_METIN));
        kullaniciKutusu.add(kullaniciYazi, BorderLayout.CENTER);
        sola(cubuk, kullaniciKutusu);

        cubuk.add(Box.createVerticalStrut(20));
        JLabel menuBasligi = Tema.etiket(Dil.t("menu.baslik"), Tema.YAZI_KUCUK_KALIN, new java.awt.Color(0x6B7F99));
        menuBasligi.setBorder(new EmptyBorder(0, 24, 8, 0));
        sola(cubuk, menuBasligi);

        for (int i = 0; i < sayfalar.size(); i++) {
            int indeks = i;
            MenuOgesi oge = new MenuOgesi(sayfalar.get(i).baslik(), () -> sayfaAc(indeks));
            menuOgeleri.add(oge);
            sola(cubuk, oge);
        }

        cubuk.add(Box.createVerticalGlue());
        JPanel dilKutusu = Tema.panel(new BorderLayout(0, 6));
        dilKutusu.setBorder(new EmptyBorder(0, 24, 12, 24));
        dilKutusu.add(Tema.etiket(Dil.t("dil.etiket"), Tema.YAZI_KUCUK_KALIN, new java.awt.Color(0x6B7F99)), BorderLayout.NORTH);
        dilKutusu.add(new DilSecici(yeniDil -> dilDegisti()), BorderLayout.CENTER);
        sola(cubuk, dilKutusu);
        sola(cubuk, new MenuOgesi(Dil.t("menu.cikis"), () -> {
            dispose();
            new GirisEkrani().setVisible(true);
        }));
        return cubuk;
    }

    private static void sola(JPanel kutu, JComponent bilesen) {
        bilesen.setAlignmentX(Component.LEFT_ALIGNMENT);
        bilesen.setMaximumSize(new Dimension(Integer.MAX_VALUE, bilesen.getPreferredSize().height));
        kutu.add(bilesen);
    }

    /** Kenar çubuğundaki tıklanabilir menü satırı; seçili olan sol kenarında mavi çizgiyle vurgulanır. */
    private static class MenuOgesi extends JComponent {

        private static final long serialVersionUID = 1L;

        private final String metin;
        private boolean secili;
        private boolean ustunde;

        MenuOgesi(String metin, Runnable tiklaninca) {
            this.metin = metin;
            setPreferredSize(new Dimension(250, 44));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    ustunde = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    ustunde = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    tiklaninca.run();
                }
            });
        }

        void setSecili(boolean secili) {
            this.secili = secili;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            int x = 12, w = getWidth() - 24, h = getHeight() - 6;
            if (secili || ustunde) {
                g2.setColor(secili ? Tema.KENAR_CUBUGU_SECILI : Tema.KENAR_CUBUGU_USTUNDE);
                g2.fillRoundRect(x, 3, w, h, 10, 10);
            }
            if (secili) {
                g2.setColor(Tema.BIRINCIL);
                g2.fillRoundRect(x, 12, 4, h - 18, 4, 4);
            }
            g2.setFont(secili ? Tema.font(java.awt.Font.BOLD, 14) : Tema.font(java.awt.Font.PLAIN, 14));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(secili || ustunde ? java.awt.Color.WHITE : Tema.KENAR_CUBUGU_METIN);
            g2.drawString(metin, x + 20, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
