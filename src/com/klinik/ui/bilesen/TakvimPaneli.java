package com.klinik.ui.bilesen;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.klinik.i18n.Dil;
import com.klinik.ui.tema.Tema;

/**
 * Aylık takvim bileşeni. Aylar arasında ileri-geri gezilebilir.
 *
 * Takvim veritabanını bilmez: hangi günün seçilebileceğini ve günün altındaki
 * renkli noktayı, onu kullanan ekran (hasta veya doktor penceresi) söyler.
 * Böylece aynı bileşen iki farklı ekranda farklı kurallarla kullanılır.
 */
public class TakvimPaneli extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int HUCRE_GENISLIK = 46;
    private static final int HUCRE_YUKSEKLIK = 40;
    private static final int GUN_ADI_YUKSEKLIK = 28;

    private YearMonth ay = YearMonth.now();
    private LocalDate secili;
    private LocalDate enKucuk;
    private LocalDate enBuyuk;
    private Predicate<LocalDate> secilebilir = gun -> true;
    private Function<LocalDate, Color> isaretRengi = gun -> null;
    private Consumer<YearMonth> ayDinleyici = yeniAy -> { };
    private final List<Consumer<LocalDate>> secimDinleyicileri = new ArrayList<>();

    private final JLabel ayEtiketi = Tema.etiket("", Tema.ALT_BASLIK, Tema.METIN);
    private final Buton oncekiAy = new Buton("‹", Buton.Tur.HAYALET);
    private final Buton sonrakiAy = new Buton("›", Buton.Tur.HAYALET);
    private final JPanel lejant = Tema.panel(new FlowLayout(FlowLayout.LEFT, 14, 0));

    public TakvimPaneli() {
        super(new BorderLayout(0, 10));
        setOpaque(false);

        for (Buton b : new Buton[] { oncekiAy, sonrakiAy }) {
            b.setFont(Tema.font(java.awt.Font.BOLD, 20));
            b.setBorder(new EmptyBorder(0, 14, 4, 14));
        }
        oncekiAy.setToolTipText(Dil.t("takvim.oncekiAy"));
        sonrakiAy.setToolTipText(Dil.t("takvim.sonrakiAy"));
        oncekiAy.addActionListener(e -> setAy(ay.minusMonths(1)));
        sonrakiAy.addActionListener(e -> setAy(ay.plusMonths(1)));
        ayEtiketi.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel ust = Tema.panel(new BorderLayout());
        ust.add(oncekiAy, BorderLayout.WEST);
        ust.add(ayEtiketi, BorderLayout.CENTER);
        ust.add(sonrakiAy, BorderLayout.EAST);

        add(ust, BorderLayout.NORTH);
        add(new Izgara(), BorderLayout.CENTER);
        add(lejant, BorderLayout.SOUTH);
        ayEtiketiniGuncelle();
    }

    // ---------------------------------------------------------------- ayarlar

    /** Gezilebilecek en erken ve en geç gün (null = sınır yok). */
    public void setSinirlar(LocalDate enKucuk, LocalDate enBuyuk) {
        this.enKucuk = enKucuk;
        this.enBuyuk = enBuyuk;
        ayEtiketiniGuncelle();
    }

    public void setSecilebilir(Predicate<LocalDate> secilebilir) {
        this.secilebilir = secilebilir;
    }

    /** Günün altına çizilecek noktanın rengi; null dönerse nokta çizilmez. */
    public void setIsaretRengi(Function<LocalDate, Color> isaretRengi) {
        this.isaretRengi = isaretRengi;
    }

    /** Ay değişince çağrılır; kullanan ekran o ayın verisini burada yükler. */
    public void setAyDinleyici(Consumer<YearMonth> ayDinleyici) {
        this.ayDinleyici = ayDinleyici;
    }

    public void addSecimDinleyici(Consumer<LocalDate> dinleyici) {
        secimDinleyicileri.add(dinleyici);
    }

    public void lejantEkle(Color renk, String metin) {
        JLabel l = Tema.etiket(metin, Tema.YAZI_KUCUK, Tema.METIN_SOLUK);
        l.setIcon(new NoktaIkonu(renk));
        l.setIconTextGap(6);
        lejant.add(l);
    }

    // ---------------------------------------------------------------- durum

    public YearMonth getAy() {
        return ay;
    }

    public LocalDate getSecili() {
        return secili;
    }

    public void setAy(YearMonth yeniAy) {
        if (enKucuk != null && yeniAy.isBefore(YearMonth.from(enKucuk))) {
            yeniAy = YearMonth.from(enKucuk);
        }
        if (enBuyuk != null && yeniAy.isAfter(YearMonth.from(enBuyuk))) {
            yeniAy = YearMonth.from(enBuyuk);
        }
        ay = yeniAy;
        ayEtiketiniGuncelle();
        ayDinleyici.accept(ay);
        repaint();
    }

    /** Günü seçer, gerekirse o aya geçer ve seçim dinleyicilerine haber verir. */
    public void setSecili(LocalDate gun) {
        secili = gun;
        if (gun != null && !YearMonth.from(gun).equals(ay)) {
            setAy(YearMonth.from(gun));
        } else {
            repaint();
        }
        if (gun != null) {
            secimDinleyicileri.forEach(d -> d.accept(gun));
        }
    }

    /** Veriler değişince (ör. yeni randevu alındı) noktaları yeniden çizer. */
    public void yenile() {
        repaint();
    }

    private void ayEtiketiniGuncelle() {
        String ad = ay.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, Dil.locale());
        ayEtiketi.setText(ad.substring(0, 1).toUpperCase(Dil.locale()) + ad.substring(1) + " " + ay.getYear());
        oncekiAy.setEnabled(enKucuk == null || ay.isAfter(YearMonth.from(enKucuk)));
        sonrakiAy.setEnabled(enBuyuk == null || ay.isBefore(YearMonth.from(enBuyuk)));
    }

    private boolean tiklanabilir(LocalDate gun) {
        return (enKucuk == null || !gun.isBefore(enKucuk))
                && (enBuyuk == null || !gun.isAfter(enBuyuk))
                && secilebilir.test(gun);
    }

    // ---------------------------------------------------------------- gün ızgarası

    /** 7 sütun x 6 satırlık gün ızgarası; tamamen elle çizilir. */
    private class Izgara extends JComponent {

        private static final long serialVersionUID = 1L;
        private LocalDate ustundeki;

        Izgara() {
            setPreferredSize(new Dimension(7 * HUCRE_GENISLIK, GUN_ADI_YUKSEKLIK + 6 * HUCRE_YUKSEKLIK));
            MouseAdapter fare = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    LocalDate gun = konumdakiGun(e.getPoint());
                    if (!Objects.equals(gun, ustundeki)) {
                        ustundeki = gun;
                        setCursor(Cursor.getPredefinedCursor(gun != null && tiklanabilir(gun)
                                ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    ustundeki = null;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    LocalDate gun = konumdakiGun(e.getPoint());
                    if (gun != null && tiklanabilir(gun)) {
                        setSecili(gun);
                    }
                }
            };
            addMouseListener(fare);
            addMouseMotionListener(fare);
        }

        private int solBosluk() {
            return Math.max(0, (getWidth() - 7 * HUCRE_GENISLIK) / 2);
        }

        /** Ayın 1'i haftanın hangi gününe denk geliyor? (Pazartesi = 0) */
        private int baslangicKaymasi() {
            return ay.atDay(1).getDayOfWeek().getValue() - 1;
        }

        private LocalDate konumdakiGun(Point p) {
            int x = p.x - solBosluk();
            int y = p.y - GUN_ADI_YUKSEKLIK;
            if (x < 0 || y < 0 || x >= 7 * HUCRE_GENISLIK) {
                return null;
            }
            int satir = y / HUCRE_YUKSEKLIK;
            int sutun = x / HUCRE_GENISLIK;
            int gunNo = satir * 7 + sutun - baslangicKaymasi() + 1;
            if (satir >= 6 || gunNo < 1 || gunNo > ay.lengthOfMonth()) {
                return null;
            }
            return ay.atDay(gunNo);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            int sol = solBosluk();

            // Gün adları
            g2.setFont(Tema.YAZI_KUCUK_KALIN);
            FontMetrics fm = g2.getFontMetrics();
            for (int i = 0; i < 7; i++) {
                g2.setColor(i >= 5 ? Tema.PASIF : Tema.METIN_SOLUK);
                String gunAdi = DayOfWeek.of(i + 1).getDisplayName(TextStyle.SHORT, Dil.locale());
                int x = sol + i * HUCRE_GENISLIK + (HUCRE_GENISLIK - fm.stringWidth(gunAdi)) / 2;
                g2.drawString(gunAdi, x, 18);
            }

            LocalDate bugun = LocalDate.now();
            int kayma = baslangicKaymasi();
            int cap = 34;
            for (int gunNo = 1; gunNo <= ay.lengthOfMonth(); gunNo++) {
                int indeks = kayma + gunNo - 1;
                int x = sol + (indeks % 7) * HUCRE_GENISLIK;
                int y = GUN_ADI_YUKSEKLIK + (indeks / 7) * HUCRE_YUKSEKLIK;
                int cx = x + (HUCRE_GENISLIK - cap) / 2;
                int cy = y + (HUCRE_YUKSEKLIK - cap) / 2;

                LocalDate gun = ay.atDay(gunNo);
                boolean aktif = tiklanabilir(gun);
                boolean secilmis = gun.equals(secili);
                boolean bugunMu = gun.equals(bugun);

                if (secilmis) {
                    g2.setColor(Tema.BIRINCIL);
                    g2.fillOval(cx, cy, cap, cap);
                } else if (aktif && gun.equals(ustundeki)) {
                    g2.setColor(Tema.BIRINCIL_ACIK);
                    g2.fillOval(cx, cy, cap, cap);
                }
                if (bugunMu && !secilmis) {
                    g2.setColor(Tema.BIRINCIL);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(cx, cy, cap, cap);
                }

                Color isaret = isaretRengi.apply(gun);
                g2.setFont(secilmis || bugunMu ? Tema.YAZI_KALIN : Tema.YAZI);
                fm = g2.getFontMetrics();
                String metin = String.valueOf(gunNo);
                int yaziY = y + (HUCRE_YUKSEKLIK + fm.getAscent() - fm.getDescent()) / 2 - (isaret != null ? 3 : 0);
                g2.setColor(secilmis ? Color.WHITE : aktif ? Tema.METIN : Tema.PASIF);
                g2.drawString(metin, x + (HUCRE_GENISLIK - fm.stringWidth(metin)) / 2, yaziY);

                if (isaret != null) {
                    g2.setColor(secilmis ? Color.WHITE : isaret);
                    g2.fillOval(x + HUCRE_GENISLIK / 2 - 2, cy + cap - 10, 5, 5);
                }
            }
            g2.dispose();
        }
    }

    /** Lejanttaki küçük renkli nokta. */
    private record NoktaIkonu(Color renk) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setColor(renk);
            g2.fillOval(x, y + 1, 8, 8);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 8;
        }

        @Override
        public int getIconHeight() {
            return 10;
        }
    }
}
