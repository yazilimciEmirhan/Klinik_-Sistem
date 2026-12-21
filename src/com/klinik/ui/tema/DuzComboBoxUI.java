package com.klinik.ui.tema;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicComboBoxRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** Düz (flat) açılır liste: ince çerçeve ve sade bir ok işareti. */
public class DuzComboBoxUI extends BasicComboBoxUI {

    public static ComponentUI createUI(JComponent c) {
        return new DuzComboBoxUI();
    }

    @Override
    protected void installDefaults() {
        super.installDefaults();
        comboBox.setBorder(new CompoundBorder(new LineBorder(Tema.CIZGI_KOYU, 1, true), new EmptyBorder(2, 4, 2, 2)));
        comboBox.setBackground(Tema.YUZEY);
    }

    @Override
    protected JButton createArrowButton() {
        JButton ok = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.yumusat(g2);
                g2.setColor(isEnabled() ? Tema.METIN_SOLUK : Tema.PASIF);
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int x = getWidth() / 2, y = getHeight() / 2;
                g2.drawLine(x - 4, y - 2, x, y + 2);
                g2.drawLine(x, y + 2, x + 4, y - 2);
                g2.dispose();
            }
        };
        ok.setBorder(BorderFactory.createEmptyBorder());
        ok.setContentAreaFilled(false);
        ok.setFocusPainted(false);
        ok.setOpaque(false);
        ok.setPreferredSize(new Dimension(26, 26));
        return ok;
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle alan, boolean odakli) {
        g.setColor(comboBox.isEnabled() ? Tema.YUZEY : Tema.PASIF_ACIK);
        g.fillRect(alan.x, alan.y, alan.width, alan.height);
    }

    @Override
    protected ListCellRenderer<Object> createRenderer() {
        return new BasicComboBoxRenderer.UIResource() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object deger, int indeks,
                    boolean secili, boolean odakli) {
                super.getListCellRendererComponent(liste, deger, indeks, secili, odakli);
                setBorder(new EmptyBorder(6, 8, 6, 8));
                return this;
            }
        };
    }
}
