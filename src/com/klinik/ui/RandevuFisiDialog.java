package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import com.klinik.i18n.Dil;
import com.klinik.model.Randevu;
import com.klinik.service.RandevuService;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.Logo;
import com.klinik.ui.tema.Tema;

/**
 * Randevu bilgi fişi: randevu alındıktan sonra ve "Randevularım" sayfasından açılır.
 * "Yazdır" butonu fişi yazıcıya (veya Windows'un "PDF'ye yazdır" seçeneğine) gönderir.
 */
public class RandevuFisiDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final JPanel fis;

    public RandevuFisiDialog(Window sahip, Randevu r) {
        super(sahip, Dil.t("fis.pencereBaslik"), ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        fis = fisPaneli(r);

        Buton yazdir = new Buton(Dil.t("fis.yazdir"), Buton.Tur.IKINCIL);
        Buton kapat = new Buton(Dil.t("genel.kapat"), Buton.Tur.BIRINCIL);
        yazdir.addActionListener(e -> yazdir());
        kapat.addActionListener(e -> dispose());
        JPanel butonlar = Tema.panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        butonlar.setBorder(new EmptyBorder(0, 24, 20, 24));
        butonlar.add(yazdir);
        butonlar.add(kapat);

        JPanel icerik = new JPanel(new BorderLayout());
        icerik.setBackground(Tema.YUZEY);
        icerik.add(fis, BorderLayout.CENTER);
        icerik.add(butonlar, BorderLayout.SOUTH);
        setContentPane(icerik);
        getRootPane().setDefaultButton(kapat);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(sahip);
    }

    private JPanel fisPaneli(Randevu r) {
        // Başlık: logo, fiş adı ve randevu numarası
        JPanel ust = Tema.panel(new BorderLayout(14, 0));
        ust.add(new Logo(44, Tema.BIRINCIL, Color.WHITE), BorderLayout.WEST);
        JPanel basliklar = Tema.panel(null);
        basliklar.setLayout(new BoxLayout(basliklar, BoxLayout.Y_AXIS));
        basliklar.add(Tema.etiket(Dil.t("fis.baslik"), Tema.font(java.awt.Font.BOLD, 19), Tema.METIN));
        basliklar.add(Tema.etiket(Dil.t("uygulama.tamAd"), Tema.YAZI_KUCUK, Tema.METIN_SOLUK));
        ust.add(basliklar, BorderLayout.CENTER);
        JPanel noKutusu = Tema.panel(null);
        noKutusu.setLayout(new BoxLayout(noKutusu, BoxLayout.Y_AXIS));
        noKutusu.add(Tema.etiket(Dil.t("fis.randevuNo"), Tema.YAZI_KUCUK_KALIN, Tema.METIN_SOLUK));
        noKutusu.add(Tema.etiket(r.getRandevuNo(), Tema.font(java.awt.Font.BOLD, 16), Tema.BIRINCIL));
        ust.add(noKutusu, BorderLayout.EAST);
        ust.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Tema.CIZGI), new EmptyBorder(0, 0, 16, 0)));

        // Bilgi satırları
        JPanel satirlar = Tema.panel(new GridBagLayout());
        int s = 0;
        s = satir(satirlar, s, Dil.t("fis.hasta"), r.getHasta().getGorunenAd() + "   (TC: " + r.getHasta().getMaskeliTcNo() + ")");
        s = satir(satirlar, s, Dil.t("alan.hastane"), r.getDoktor().getHastane().getAd());
        s = satir(satirlar, s, Dil.t("fis.konum"), r.getDoktor().getHastane().getKonum());
        s = satir(satirlar, s, Dil.t("alan.klinik"), r.getDoktor().getBrans().getAd());
        s = satir(satirlar, s, Dil.t("fis.hekim"), r.getDoktor().getGorunenAd());
        s = satir(satirlar, s, Dil.t("fis.oda"), r.getDoktor().getOdaNo() == null ? "–" : r.getDoktor().getOdaNo());
        s = satir(satirlar, s, Dil.t("fis.tarih"), r.getTarihSaat().format(Dil.tarihBicimi("d MMMM yyyy, EEEE")));
        s = satir(satirlar, s, Dil.t("fis.saat"), r.getTarihSaat().toLocalTime().toString());
        satir(satirlar, s, Dil.t("fis.durum"), r.getDurum().getAciklama());

        // Hatırlatmalar
        JPanel notlar = new JPanel();
        notlar.setLayout(new BoxLayout(notlar, BoxLayout.Y_AXIS));
        notlar.setBackground(Tema.BIRINCIL_ACIK);
        notlar.setBorder(new EmptyBorder(12, 14, 12, 14));
        for (String not : new String[] {
                Dil.t("fis.not1"),
                Dil.t("fis.not2", Randevu.IPTAL_SINIRI_DK),
                Dil.t("fis.not3", RandevuService.GELMEME_KISITLAMASI_GUN) }) {
            JLabel l = Tema.etiket("<html><div style='width:420px'>•  " + not + "</div></html>",
                    Tema.YAZI_KUCUK, Tema.BIRINCIL_KOYU);
            l.setBorder(new EmptyBorder(2, 0, 2, 0));
            notlar.add(l);
        }

        JPanel panel = new JPanel(new BorderLayout(0, 16)) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Tema.YUZEY);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        panel.setBorder(new EmptyBorder(24, 28, 18, 28));
        panel.add(ust, BorderLayout.NORTH);
        panel.add(satirlar, BorderLayout.CENTER);
        panel.add(notlar, BorderLayout.SOUTH);
        return panel;
    }

    private static int satir(JPanel panel, int satir, String etiket, String deger) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = satir;
        g.anchor = GridBagConstraints.WEST;
        g.insets = new Insets(4, 0, 4, 24);
        panel.add(Tema.etiket(etiket, Tema.YAZI_KUCUK_KALIN, Tema.METIN_SOLUK), g);
        g.gridx = 1;
        g.weightx = 1;
        g.insets = new Insets(4, 0, 4, 0);
        panel.add(Tema.etiket(deger, Tema.YAZI_KALIN, Tema.METIN), g);
        return satir + 1;
    }

    /** Fiş panelini sayfaya sığacak şekilde ölçekleyip yazıcıya gönderir. */
    private void yazdir() {
        PrinterJob is = PrinterJob.getPrinterJob();
        is.setJobName(Dil.t("fis.baslik"));
        is.setPrintable((Graphics g, PageFormat sayfa, int no) -> {
            if (no > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(sayfa.getImageableX(), sayfa.getImageableY());
            double olcek = Math.min(1.0, sayfa.getImageableWidth() / fis.getWidth());
            g2.scale(olcek, olcek);
            fis.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (is.printDialog()) {
            try {
                is.print();
            } catch (PrinterException e) {
                UiYardimcisi.hata(this, Dil.t("fis.yazdirilamadi") + "\n" + e.getMessage());
            }
        }
    }
}
