package com.klinik.ui.bilesen;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import com.klinik.ui.tema.Tema;

/**
 * Etiketi alanın üstünde duran, bir veya iki sütunlu form düzeni.
 * Kullanım: new FormPaneli(2).alanEkle("Ad", adAlani).alanEkle("Soyad", soyadAlani)...
 */
public class FormPaneli extends JPanel {

    private static final long serialVersionUID = 1L;

    private final int sutunSayisi;
    private int sutun = 0;
    private int satir = 0;

    public FormPaneli(int sutunSayisi) {
        super(new GridBagLayout());
        this.sutunSayisi = sutunSayisi;
        setOpaque(false);
    }

    public FormPaneli alanEkle(String etiket, JComponent alan) {
        return ekle(etiket, alan, null, 1);
    }

    /** Altında soluk bir açıklama yazısı olan alan. */
    public FormPaneli alanEkle(String etiket, JComponent alan, String ipucu) {
        return ekle(etiket, alan, ipucu, 1);
    }

    /** Satırın tamamını kaplayan alan. */
    public FormPaneli genisAlanEkle(String etiket, JComponent alan) {
        if (sutun != 0) {
            sutun = 0;
            satir++;
        }
        return ekle(etiket, alan, null, sutunSayisi);
    }

    private FormPaneli ekle(String etiket, JComponent alan, String ipucu, int genislik) {
        JPanel kutu = Tema.panel(new BorderLayout(0, 6));
        if (etiket != null) {
            kutu.add(Tema.etiket(etiket, Tema.YAZI_KUCUK_KALIN, Tema.METIN), BorderLayout.NORTH);
        }
        kutu.add(alan, BorderLayout.CENTER);
        if (ipucu != null) {
            JLabel ipucuEtiketi = Tema.etiket(ipucu, Tema.YAZI_KUCUK, Tema.METIN_SOLUK);
            kutu.add(ipucuEtiketi, BorderLayout.SOUTH);
        }

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = sutun;
        g.gridy = satir;
        g.gridwidth = genislik;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = new Insets(0, sutun == 0 ? 0 : 8, 14, sutun + genislik >= sutunSayisi ? 0 : 8);
        add(kutu, g);

        sutun += genislik;
        if (sutun >= sutunSayisi) {
            sutun = 0;
            satir++;
        }
        return this;
    }
}
