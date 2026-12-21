package com.klinik.ui.bilesen;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.Locale;

import javax.swing.JComponent;

import com.klinik.ui.tema.Tema;

/** Kullanıcının baş harflerini renkli bir daire içinde gösterir ("AY" gibi). */
public class Avatar extends JComponent {

    private static final long serialVersionUID = 1L;
    private static final Color[] RENKLER = {
            new Color(0x1D6FB8), new Color(0x0F766E), new Color(0x7C3AED), new Color(0xC2410C), new Color(0xBE185D) };

    private final String harfler;
    private final Color renk;
    private final int boyut;

    public Avatar(String ad, String soyad, int boyut) {
        Locale tr = Locale.of("tr", "TR");
        this.harfler = (ilkHarf(ad) + ilkHarf(soyad)).toUpperCase(tr);
        this.renk = RENKLER[Math.floorMod((ad + soyad).hashCode(), RENKLER.length)];
        this.boyut = boyut;
        Dimension d = new Dimension(boyut, boyut);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    private static String ilkHarf(String s) {
        return s == null || s.isBlank() ? "" : s.trim().substring(0, 1);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        g2.setColor(renk);
        g2.fillOval(0, 0, boyut, boyut);
        g2.setFont(Tema.font(Font.BOLD, Math.round(boyut * 0.38f)));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(Color.WHITE);
        g2.drawString(harfler, (boyut - fm.stringWidth(harfler)) / 2, (boyut + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
