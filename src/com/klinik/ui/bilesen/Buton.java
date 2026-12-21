package com.klinik.ui.bilesen;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;

import com.klinik.ui.tema.Tema;

/**
 * Yuvarlak köşeli, düz renkli buton. Türü, butonun önemini belirtir:
 * BIRINCIL (ana işlem), IKINCIL (yan işlem), TEHLIKE (silme/iptal), HAYALET (bağlantı gibi).
 */
public class Buton extends JButton {

    private static final long serialVersionUID = 1L;
    private static final int YARICAP = 10;

    public enum Tur { BIRINCIL, IKINCIL, TEHLIKE, HAYALET }

    private final Tur tur;

    public Buton(String metin) {
        this(metin, Tur.IKINCIL);
    }

    public Buton(String metin, Tur tur) {
        super(metin);
        this.tur = tur;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Tema.YAZI_KALIN);
        setForeground(switch (tur) {
            case BIRINCIL, TEHLIKE -> Color.WHITE;
            case IKINCIL -> Tema.METIN;
            case HAYALET -> Tema.BIRINCIL;
        });
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        ButtonModel m = getModel();
        boolean ustunde = m.isRollover();
        boolean basili = m.isPressed() && m.isArmed();

        Color dolgu = null;
        Color cerceve = null;
        if (!isEnabled()) {
            dolgu = tur == Tur.HAYALET ? null : Tema.PASIF_ACIK;
        } else {
            switch (tur) {
                case BIRINCIL -> dolgu = basili ? Tema.BIRINCIL_KOYU.darker() : ustunde ? Tema.BIRINCIL_KOYU : Tema.BIRINCIL;
                case TEHLIKE -> dolgu = basili ? Tema.TEHLIKE_KOYU.darker() : ustunde ? Tema.TEHLIKE_KOYU : Tema.TEHLIKE;
                case IKINCIL -> {
                    dolgu = basili ? Tema.PASIF_ACIK : ustunde ? Tema.YUZEY_IKINCIL : Tema.YUZEY;
                    cerceve = ustunde ? Tema.PASIF : Tema.CIZGI_KOYU;
                }
                case HAYALET -> dolgu = (ustunde || basili) ? Tema.BIRINCIL_ACIK : null;
            }
        }

        int w = getWidth(), h = getHeight();
        if (dolgu != null) {
            g2.setColor(dolgu);
            g2.fillRoundRect(0, 0, w - 1, h - 1, YARICAP, YARICAP);
        }
        if (cerceve != null) {
            g2.setColor(cerceve);
            g2.drawRoundRect(0, 0, w - 1, h - 1, YARICAP, YARICAP);
        }
        g2.dispose();
        super.paintComponent(g);   // yazıyı Swing çizer
    }
}
