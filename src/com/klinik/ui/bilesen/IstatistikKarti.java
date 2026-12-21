package com.klinik.ui.bilesen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import com.klinik.ui.tema.Tema;

/** Panolarda kullanılan "etiket + büyük sayı" kartı. Kart sınıfından kalıtım alır, sol kenara renkli bir çizgi ekler. */
public class IstatistikKarti extends Kart {

    private static final long serialVersionUID = 1L;

    private final JLabel deger = Tema.etiket("–", Tema.BUYUK_SAYI, Tema.METIN);
    private final Color vurgu;

    public IstatistikKarti(String etiket, Color vurgu) {
        super();
        this.vurgu = vurgu;
        setBorder(new EmptyBorder(14, 24, 14, 20));
        JPanel ic = Tema.panel(new BorderLayout(0, 2));
        ic.add(Tema.etiket(etiket, Tema.YAZI_KUCUK_KALIN, Tema.METIN_SOLUK), BorderLayout.NORTH);
        ic.add(deger, BorderLayout.CENTER);
        icerik(ic);
    }

    public void setDeger(Object yeniDeger) {
        deger.setText(String.valueOf(yeniDeger));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        g2.setColor(vurgu);
        g2.fillRoundRect(0, 14, 4, getHeight() - 28, 4, 4);
        g2.dispose();
    }
}
