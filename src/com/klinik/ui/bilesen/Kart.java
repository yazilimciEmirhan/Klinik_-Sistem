package com.klinik.ui.bilesen;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import com.klinik.ui.tema.Tema;

/**
 * Beyaz, yuvarlak köşeli içerik kartı. İsteğe bağlı olarak üstünde başlık,
 * açıklama ve sağda araç butonları bulunur.
 *
 * Kullanım: new Kart("Başlık", "Açıklama").arac(buton1, buton2).icerik(tablo)
 */
public class Kart extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int YARICAP = 14;

    private JLabel baslikEtiketi;
    private JLabel aciklamaEtiketi;
    private JPanel araclar;
    private final JPanel govde = Tema.panel(new BorderLayout());

    public Kart() {
        this(null, null);
    }

    public Kart(String baslik, String aciklama) {
        super(new BorderLayout(0, 16));
        setOpaque(false);
        setBorder(new EmptyBorder(18, 20, 20, 20));

        if (baslik != null) {
            JPanel yazilar = Tema.panel(null);
            yazilar.setLayout(new BoxLayout(yazilar, BoxLayout.Y_AXIS));
            baslikEtiketi = Tema.etiket(baslik, Tema.ALT_BASLIK, Tema.METIN);
            aciklamaEtiketi = Tema.etiket(aciklama == null ? "" : aciklama, Tema.YAZI_KUCUK, Tema.METIN_SOLUK);
            aciklamaEtiketi.setBorder(new EmptyBorder(3, 0, 0, 0));
            yazilar.add(baslikEtiketi);
            yazilar.add(aciklamaEtiketi);

            araclar = Tema.panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            JPanel ust = Tema.panel(new BorderLayout(16, 0));
            ust.add(yazilar, BorderLayout.WEST);
            ust.add(araclar, BorderLayout.EAST);
            add(ust, BorderLayout.NORTH);
        }
        add(govde, BorderLayout.CENTER);
    }

    public Kart icerik(JComponent icerik) {
        govde.removeAll();
        govde.add(icerik, BorderLayout.CENTER);
        return this;
    }

    public Kart arac(JComponent... bilesenler) {
        if (araclar == null) {
            throw new IllegalStateException("Başlıksız karta araç eklenemez.");
        }
        for (JComponent b : bilesenler) {
            araclar.add(b);
        }
        return this;
    }

    public void setBaslik(String baslik) {
        baslikEtiketi.setText(baslik);
    }

    public void setAciklama(String aciklama) {
        aciklamaEtiketi.setText(aciklama);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        g2.setColor(Tema.YUZEY);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, YARICAP, YARICAP);
        g2.setColor(Tema.CIZGI);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, YARICAP, YARICAP);
        g2.dispose();
    }
}
