package com.klinik.ui.bilesen;

import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

import com.klinik.i18n.Dil;
import com.klinik.ui.tema.Tema;

/** Günün saatlerini "Sabah" ve "Öğleden Sonra" gruplarında, seçilebilir kutucuklar olarak gösterir. */
public class SaatSecici extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final LocalTime OGLE = LocalTime.NOON;

    private ButtonGroup grup = new ButtonGroup();
    private LocalTime secilen;
    private final List<Runnable> dinleyiciler = new ArrayList<>();

    public SaatSecici() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        mesajGoster(Dil.t("saat.gunSecin"));
    }

    public LocalTime getSecilenSaat() {
        return secilen;
    }

    public void addSecimDinleyici(Runnable dinleyici) {
        dinleyiciler.add(dinleyici);
    }

    public void mesajGoster(String mesaj) {
        removeAll();
        secilen = null;
        JLabel l = Tema.etiket(mesaj, Tema.YAZI, Tema.METIN_SOLUK);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(l);
        revalidate();
        repaint();
        bildir();
    }

    /** @param durumlar saat -> boş mu? (false olanlar soluk ve tıklanamaz görünür) */
    public void setSaatler(Map<LocalTime, Boolean> durumlar) {
        if (durumlar.isEmpty()) {
            mesajGoster(Dil.t("saat.randevuYok"));
            return;
        }
        removeAll();
        secilen = null;
        grup = new ButtonGroup();

        Map<LocalTime, Boolean> sabah = new LinkedHashMap<>();
        Map<LocalTime, Boolean> ogleden = new LinkedHashMap<>();
        durumlar.forEach((saat, bos) -> (saat.isBefore(OGLE) ? sabah : ogleden).put(saat, bos));
        bolumEkle(Dil.t("saat.sabah"), sabah);
        bolumEkle(Dil.t("saat.ogledenSonra"), ogleden);

        if (!durumlar.containsValue(Boolean.TRUE)) {
            JLabel l = Tema.etiket(Dil.t("saat.bosYok"), Tema.YAZI, Tema.TEHLIKE);
            l.setBorder(new EmptyBorder(14, 0, 0, 0));
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(l);
        }
        revalidate();
        repaint();
        bildir();
    }

    private void bolumEkle(String baslik, Map<LocalTime, Boolean> saatler) {
        if (saatler.isEmpty()) {
            return;
        }
        JLabel etiket = Tema.etiket(baslik, Tema.YAZI_KUCUK_KALIN, Tema.METIN_SOLUK);
        etiket.setBorder(new EmptyBorder(getComponentCount() == 0 ? 0 : 16, 0, 8, 0));
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(etiket);

        JPanel izgara = Tema.panel(new GridLayout(0, 5, 8, 8));
        izgara.setAlignmentX(Component.LEFT_ALIGNMENT);
        saatler.forEach((saat, bos) -> {
            SaatKutusu kutu = new SaatKutusu(saat, bos);
            kutu.addActionListener(e -> {
                secilen = saat;
                bildir();
            });
            grup.add(kutu);
            izgara.add(kutu);
        });
        izgara.setMaximumSize(new Dimension(Integer.MAX_VALUE, izgara.getPreferredSize().height));
        add(izgara);
    }

    private void bildir() {
        dinleyiciler.forEach(Runnable::run);
    }

    /** Tek bir saat kutucuğu: boş, üzerinde, seçili ve dolu hâlleri ayrı renkte çizilir. */
    private static class SaatKutusu extends JToggleButton {

        private static final long serialVersionUID = 1L;

        SaatKutusu(LocalTime saat, boolean bos) {
            super(saat.toString());
            setEnabled(bos);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(Tema.YAZI_KALIN);
            setPreferredSize(new Dimension(72, 36));
            setToolTipText(bos ? null : Dil.t("saat.uygunDegil"));
            setCursor(Cursor.getPredefinedCursor(bos ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            ButtonModel m = getModel();
            int w = getWidth() - 1, h = getHeight() - 1;

            java.awt.Color dolgu, cerceve, yazi;
            if (!isEnabled()) {
                dolgu = Tema.PASIF_ACIK; cerceve = Tema.PASIF_ACIK; yazi = Tema.PASIF;
            } else if (isSelected()) {
                dolgu = Tema.BIRINCIL; cerceve = Tema.BIRINCIL; yazi = java.awt.Color.WHITE;
            } else if (m.isRollover()) {
                dolgu = Tema.BIRINCIL_ACIK; cerceve = Tema.BIRINCIL; yazi = Tema.BIRINCIL_KOYU;
            } else {
                dolgu = Tema.YUZEY; cerceve = Tema.CIZGI_KOYU; yazi = Tema.METIN;
            }
            g2.setColor(dolgu);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            g2.setColor(cerceve);
            g2.drawRoundRect(0, 0, w, h, 10, 10);

            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.setColor(yazi);
            g2.drawString(getText(), x, y);
            if (!isEnabled()) {   // dolu saatlerin üstü çizili
                g2.drawLine(x - 2, getHeight() / 2, x + fm.stringWidth(getText()) + 2, getHeight() / 2);
            }
            g2.dispose();
        }
    }
}
