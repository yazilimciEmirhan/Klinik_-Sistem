package com.klinik.ui.bilesen;

import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

import javax.swing.JTextField;

import com.klinik.ui.tema.Tema;

/** Boşken soluk bir ipucu yazısı gösteren metin kutusu ("Doktor ara..." gibi). */
public class IpucluMetinAlani extends JTextField {

    private static final long serialVersionUID = 1L;

    private final String ipucu;

    public IpucluMetinAlani(String ipucu, int sutun) {
        super(sutun);
        this.ipucu = ipucu;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getText().isEmpty() && !isFocusOwner()) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setFont(getFont());
            g2.setColor(Tema.PASIF);
            Insets i = getInsets();
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ipucu, i.left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }
}
