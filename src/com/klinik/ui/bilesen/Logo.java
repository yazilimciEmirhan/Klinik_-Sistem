package com.klinik.ui.bilesen;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JComponent;

import com.klinik.ui.tema.Tema;

/** Uygulamanın logosu: yuvarlak köşeli kare içinde sağlık artısı. Resim dosyası gerektirmez, kodla çizilir. */
public class Logo extends JComponent {

    private static final long serialVersionUID = 1L;

    private final int boyut;
    private final Color zemin;
    private final Color arti;

    public Logo(int boyut, Color zemin, Color arti) {
        this.boyut = boyut;
        this.zemin = zemin;
        this.arti = arti;
        Dimension d = new Dimension(boyut, boyut);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        g2.setColor(zemin);
        g2.fillRoundRect(0, 0, boyut, boyut, boyut / 3, boyut / 3);

        int kalinlik = Math.round(boyut * 0.2f);
        int uzunluk = Math.round(boyut * 0.58f);
        int bas = (boyut - uzunluk) / 2;
        int orta = (boyut - kalinlik) / 2;
        g2.setColor(arti);
        g2.fillRoundRect(bas, orta, uzunluk, kalinlik, kalinlik / 2, kalinlik / 2);
        g2.fillRoundRect(orta, bas, kalinlik, uzunluk, kalinlik / 2, kalinlik / 2);
        g2.dispose();
    }
}
