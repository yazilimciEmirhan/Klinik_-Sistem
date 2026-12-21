package com.klinik.ui.tema;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Okları olmayan, ince ve yuvarlak kaydırma çubuğu. Tema.uygula() tüm uygulamada bunu kullanır. */
public class InceScrollBarUI extends BasicScrollBarUI {

    private static final Color TUTAMAK = new Color(0xCBD5E1);
    private static final Color TUTAMAK_USTUNDE = new Color(0x94A3B8);

    public static ComponentUI createUI(JComponent c) {
        return new InceScrollBarUI();
    }

    @Override
    protected void configureScrollBarColors() {
        trackColor = Tema.YUZEY;
        thumbColor = TUTAMAK;
    }

    @Override
    protected JButton createDecreaseButton(int yon) {
        return gorunmezButon();
    }

    @Override
    protected JButton createIncreaseButton(int yon) {
        return gorunmezButon();
    }

    private static JButton gorunmezButon() {
        JButton b = new JButton();
        Dimension sifir = new Dimension(0, 0);
        b.setPreferredSize(sifir);
        b.setMinimumSize(sifir);
        b.setMaximumSize(sifir);
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle alan) {
        g.setColor(trackColor);
        g.fillRect(alan.x, alan.y, alan.width, alan.height);
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle alan) {
        if (alan.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.yumusat(g2);
        g2.setColor(isThumbRollover() ? TUTAMAK_USTUNDE : thumbColor);
        g2.fillRoundRect(alan.x + 2, alan.y + 2, alan.width - 4, alan.height - 4, 8, 8);
        g2.dispose();
    }

    @Override
    protected Dimension getMinimumThumbSize() {
        return new Dimension(30, 30);
    }
}
