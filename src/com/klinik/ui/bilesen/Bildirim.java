package com.klinik.ui.bilesen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import com.klinik.i18n.Dil;
import com.klinik.ui.tema.Tema;

/**
 * Pencerenin sağ alt köşesinde birkaç saniye görünüp kaybolan bilgi kutusu (toast).
 * Başarılı işlemlerden sonra kullanıcıyı "Tamam" butonuna bastırmadan bilgilendirir.
 */
public final class Bildirim {

    private static final String ANAHTAR = "klinik.bildirim";
    private static final int SURE_MS = 3500;

    private Bildirim() {
    }

    public static void basari(Component bilesen, String mesaj) {
        goster(bilesen, mesaj, Tema.BASARI);
    }

    public static void bilgi(Component bilesen, String mesaj) {
        goster(bilesen, mesaj, Tema.BIRINCIL);
    }

    private static void goster(Component bilesen, String mesaj, Color vurgu) {
        JRootPane kok = SwingUtilities.getRootPane(bilesen);
        if (kok == null || kok.getWidth() == 0) {
            JOptionPane.showMessageDialog(bilesen, mesaj);
            return;
        }
        if (kok.getClientProperty(ANAHTAR) instanceof Kutu eski) {
            eski.kapat();
        }
        JLayeredPane katman = kok.getLayeredPane();
        Kutu kutu = new Kutu(mesaj, vurgu);
        Dimension boyut = kutu.getPreferredSize();
        kutu.setBounds(katman.getWidth() - boyut.width - 24, katman.getHeight() - boyut.height - 24,
                boyut.width, boyut.height);
        katman.add(kutu, JLayeredPane.POPUP_LAYER);
        kok.putClientProperty(ANAHTAR, kutu);
        katman.repaint();

        Timer zamanlayici = new Timer(SURE_MS, e -> kutu.kapat());
        zamanlayici.setRepeats(false);
        zamanlayici.start();
    }

    private static class Kutu extends JPanel {

        private static final long serialVersionUID = 1L;
        private final Color vurgu;

        Kutu(String mesaj, Color vurgu) {
            super(new BorderLayout());
            this.vurgu = vurgu;
            setOpaque(false);
            setBorder(new EmptyBorder(14, 22, 14, 20));
            String html = mesaj.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
            JLabel etiket = new JLabel("<html><div style='width:280px'>" + html + "</div></html>");
            etiket.setFont(Tema.YAZI);
            etiket.setForeground(Color.WHITE);
            add(etiket);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(Dil.t("bildirim.kapat"));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    kapat();
                }
            });
        }

        void kapat() {
            Container ebeveyn = getParent();
            if (ebeveyn != null) {
                ebeveyn.remove(this);
                ebeveyn.repaint(getX(), getY(), getWidth(), getHeight());
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setColor(Tema.METIN);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(vurgu);
            g2.fillRoundRect(8, 10, 4, getHeight() - 20, 4, 4);
            g2.dispose();
        }
    }
}
