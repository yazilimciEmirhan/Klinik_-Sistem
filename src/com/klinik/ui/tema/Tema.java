package com.klinik.ui.tema;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

/**
 * Uygulamanın tüm renkleri, yazı tipleri ve Swing varsayılanları tek bir yerde.
 * Bir rengi değiştirmek isterseniz yalnızca burayı düzenlemeniz yeterli.
 */
public final class Tema {

    // ---------------------------------------------------------------- renk paleti

    public static final Color BIRINCIL = new Color(0x1D6FB8);
    public static final Color BIRINCIL_KOYU = new Color(0x155A96);
    public static final Color BIRINCIL_ACIK = new Color(0xE6F0FA);

    public static final Color KENAR_CUBUGU = new Color(0x0F2540);
    public static final Color KENAR_CUBUGU_USTUNDE = new Color(0x173456);
    public static final Color KENAR_CUBUGU_SECILI = new Color(0x1E4470);
    public static final Color KENAR_CUBUGU_METIN = new Color(0xB8C4D4);

    public static final Color ARKA_PLAN = new Color(0xF3F5F8);
    public static final Color YUZEY = Color.WHITE;
    public static final Color YUZEY_IKINCIL = new Color(0xF8FAFC);
    public static final Color CIZGI = new Color(0xE2E8F0);
    public static final Color CIZGI_KOYU = new Color(0xCBD5E1);

    public static final Color METIN = new Color(0x1E293B);
    public static final Color METIN_SOLUK = new Color(0x64748B);
    public static final Color PASIF = new Color(0xA0AEC0);
    public static final Color PASIF_ACIK = new Color(0xF1F5F9);

    public static final Color BASARI = new Color(0x15803D);
    public static final Color BASARI_ACIK = new Color(0xDCFCE7);
    public static final Color UYARI = new Color(0xD97706);
    public static final Color UYARI_ACIK = new Color(0xFEF3C7);
    public static final Color TEHLIKE = new Color(0xDC2626);
    public static final Color TEHLIKE_KOYU = new Color(0xB91C1C);
    public static final Color TEHLIKE_ACIK = new Color(0xFEE2E2);

    // ---------------------------------------------------------------- yazı tipleri

    private static final String YAZI_AILESI = yaziAilesiSec();

    public static final Font YAZI = font(Font.PLAIN, 13);
    public static final Font YAZI_KALIN = font(Font.BOLD, 13);
    public static final Font YAZI_KUCUK = font(Font.PLAIN, 12);
    public static final Font YAZI_KUCUK_KALIN = font(Font.BOLD, 12);
    public static final Font ALT_BASLIK = font(Font.BOLD, 15);
    public static final Font BASLIK = font(Font.BOLD, 22);
    public static final Font BUYUK_SAYI = font(Font.BOLD, 26);

    private static final Border ALAN_KENARLIGI = alanKenarligi(CIZGI_KOYU);
    private static final Border ALAN_KENARLIGI_ODAK = alanKenarligi(BIRINCIL);

    private Tema() {
    }

    public static Font font(int stil, int boyut) {
        return new Font(YAZI_AILESI, stil, boyut);
    }

    private static String yaziAilesiSec() {
        Set<String> mevcut = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String aday : new String[] { "Segoe UI", "Noto Sans", "DejaVu Sans" }) {
            if (mevcut.contains(aday)) {
                return aday;
            }
        }
        return Font.SANS_SERIF;
    }

    // ---------------------------------------------------------------- Swing varsayılanları

    /** Uygulama açılırken bir kez çağrılır; tüm Swing bileşenlerinin görünümünü ayarlar. */
    public static void uygula() {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        try {
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException e) {
            return;
        }

        // Metal'in eski tip degrade (gradient) boyamalarını kapat: düz renkler kullanılsın
        for (String anahtar : new String[] { "Button.gradient", "ToggleButton.gradient", "ScrollBar.gradient",
                "CheckBox.gradient", "RadioButton.gradient", "MenuBar.gradient" }) {
            UIManager.getLookAndFeelDefaults().put(anahtar, null);
        }

        // Tüm bileşenlerin yazı tipi
        FontUIResource yazi = new FontUIResource(YAZI);
        for (Object anahtar : Collections.list(UIManager.getLookAndFeelDefaults().keys())) {
            if (anahtar.toString().endsWith(".font")) {
                UIManager.put(anahtar, yazi);
            }
        }

        renk("Panel.background", YUZEY);
        renk("OptionPane.background", YUZEY);
        renk("OptionPane.messageForeground", METIN);
        renk("Label.foreground", METIN);
        renk("Viewport.background", YUZEY);
        renk("ScrollPane.background", YUZEY);

        renk("Button.background", YUZEY);
        renk("Button.foreground", METIN);
        renk("Button.select", PASIF_ACIK);
        renk("Button.focus", BIRINCIL_ACIK);
        renk("Button.disabledText", PASIF);
        UIManager.put("Button.border", new BorderUIResource(new CompoundBorder(
                new LineBorder(CIZGI_KOYU, 1, true), new EmptyBorder(6, 16, 6, 16))));

        for (String alan : new String[] { "TextField", "PasswordField", "FormattedTextField" }) {
            UIManager.put(alan + ".border", ALAN_KENARLIGI);
            renk(alan + ".background", YUZEY);
            renk(alan + ".foreground", METIN);
            renk(alan + ".inactiveBackground", PASIF_ACIK);
            renk(alan + ".selectionBackground", BIRINCIL_ACIK);
            renk(alan + ".selectionForeground", METIN);
            renk(alan + ".caretForeground", METIN);
        }
        renk("TextArea.selectionBackground", BIRINCIL_ACIK);
        renk("TextArea.selectionForeground", METIN);
        UIManager.put("ScrollPane.border", new BorderUIResource(new LineBorder(CIZGI_KOYU, 1, true)));

        UIManager.put("ComboBoxUI", DuzComboBoxUI.class.getName());
        renk("ComboBox.background", YUZEY);
        renk("ComboBox.foreground", METIN);
        renk("ComboBox.selectionBackground", BIRINCIL_ACIK);
        renk("ComboBox.selectionForeground", METIN);
        renk("ComboBox.disabledBackground", PASIF_ACIK);
        UIManager.put("PopupMenu.border", new BorderUIResource(new LineBorder(CIZGI_KOYU)));

        UIManager.put("ScrollBarUI", InceScrollBarUI.class.getName());
        UIManager.put("ScrollBar.width", 10);

        renk("List.selectionBackground", BIRINCIL_ACIK);
        renk("List.selectionForeground", METIN);
        renk("Table.selectionBackground", BIRINCIL_ACIK);
        renk("Table.selectionForeground", METIN);
        renk("Table.gridColor", CIZGI);

        renk("ToolTip.background", METIN);
        renk("ToolTip.foreground", YUZEY);
        UIManager.put("ToolTip.border", new BorderUIResource(new EmptyBorder(6, 10, 6, 10)));

        // Odaklanılan metin kutusunun çerçevesi mavi olsun
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("permanentFocusOwner", e -> {
            if (e.getOldValue() instanceof JTextField eski && eski.getBorder() == ALAN_KENARLIGI_ODAK) {
                eski.setBorder(ALAN_KENARLIGI);
            }
            if (e.getNewValue() instanceof JTextField yeni && yeni.getBorder() == ALAN_KENARLIGI) {
                yeni.setBorder(ALAN_KENARLIGI_ODAK);
            }
        });
    }

    private static void renk(String anahtar, Color renk) {
        UIManager.put(anahtar, new ColorUIResource(renk));
    }

    private static Border alanKenarligi(Color renk) {
        return new BorderUIResource(new CompoundBorder(new LineBorder(renk, 1, true), new EmptyBorder(7, 10, 7, 10)));
    }

    // ---------------------------------------------------------------- küçük yardımcılar

    /** Arka planı boyamayan (şeffaf) panel; kartların içinde düzen kurmak için. */
    public static JPanel panel(LayoutManager duzen) {
        JPanel p = new JPanel(duzen);
        p.setOpaque(false);
        return p;
    }

    public static JLabel etiket(String metin, Font font, Color renk) {
        JLabel l = new JLabel(metin);
        l.setFont(font);
        l.setForeground(renk);
        return l;
    }

    /** Üstte küçük kalın etiket, altında alan: "Branş / [combo]" gibi. */
    public static JPanel etiketli(String etiket, JComponent alan) {
        JPanel p = panel(new BorderLayout(0, 6));
        p.add(etiket(etiket, YAZI_KUCUK_KALIN, METIN), BorderLayout.NORTH);
        p.add(alan, BorderLayout.CENTER);
        return p;
    }

    /** Özel çizimlerde kenarları ve yazıları yumuşatır. */
    public static void yumusat(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Object masaustu = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (masaustu instanceof Map<?, ?> ipuclari) {
            g.addRenderingHints(ipuclari);
        } else {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
    }
}
