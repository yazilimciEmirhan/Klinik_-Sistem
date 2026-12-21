package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

import com.klinik.exception.IsKuraliException;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Kullanici;
import com.klinik.service.GirisService;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.DilSecici;
import com.klinik.ui.bilesen.FormPaneli;
import com.klinik.ui.bilesen.Logo;
import com.klinik.ui.tema.Tema;

/** Uygulamanın ilk ekranı: solda tanıtım alanı, sağda dil seçimi ve giriş formu. */
public class GirisEkrani extends JFrame {

    private static final long serialVersionUID = 1L;

    private final GirisService girisService = new GirisService();

    private final JTextField kullaniciAdiAlani = new JTextField(20);
    private final JPasswordField sifreAlani = new JPasswordField(20);
    private final JLabel hataEtiketi = Tema.etiket(" ", Tema.YAZI_KUCUK, Tema.TEHLIKE);

    public GirisEkrani() {
        super(Dil.t("giris.pencereBaslik"));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        JPanel kok = new JPanel(new GridLayout(1, 2));
        kok.add(new TanitimPaneli());
        kok.add(sagPanel());
        setContentPane(kok);

        setSize(940, 600);
        setLocationRelativeTo(null);
    }

    private JComponent sagPanel() {
        // Sağ üst köşede dil seçimi; değişince ekran yeni dilde baştan kurulur
        JPanel dilSatiri = Tema.panel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        dilSatiri.add(new DilSecici(yeniDil -> {
            GirisEkrani yeni = new GirisEkrani();
            yeni.setLocation(getLocation());
            yeni.kullaniciAdiAlani.setText(kullaniciAdiAlani.getText());
            dispose();
            yeni.setVisible(true);
        }));

        JPanel sag = new JPanel(new BorderLayout());
        sag.setBackground(Tema.YUZEY);
        sag.setBorder(new EmptyBorder(16, 16, 16, 20));
        sag.add(dilSatiri, BorderLayout.NORTH);
        JPanel orta = Tema.panel(new GridBagLayout());   // formu dikey ve yatay ortalar
        orta.add(formKutusu());
        sag.add(orta, BorderLayout.CENTER);
        return sag;
    }

    private JComponent formKutusu() {
        Buton girisButonu = new Buton(Dil.t("giris.buton"), Buton.Tur.BIRINCIL);
        Buton kayitButonu = new Buton(Dil.t("giris.kayitOl"), Buton.Tur.HAYALET);
        kayitButonu.setBorder(new EmptyBorder(6, 8, 6, 8));

        JPanel kutu = Tema.panel(null);
        kutu.setLayout(new BoxLayout(kutu, BoxLayout.Y_AXIS));
        kutu.setPreferredSize(new Dimension(330, 400));

        ekle(kutu, Tema.etiket(Dil.t("giris.baslik"), Tema.BASLIK, Tema.METIN));
        kutu.add(Box.createVerticalStrut(6));
        ekle(kutu, Tema.etiket(Dil.t("giris.aciklama"), Tema.YAZI, Tema.METIN_SOLUK));
        kutu.add(Box.createVerticalStrut(26));
        ekle(kutu, new FormPaneli(1)
                .alanEkle(Dil.t("giris.kullaniciAdiVeyaTc"), kullaniciAdiAlani, Dil.t("giris.kullaniciAdiIpucu"))
                .alanEkle(Dil.t("giris.sifre"), sifreAlani));
        ekle(kutu, hataEtiketi);
        kutu.add(Box.createVerticalStrut(10));
        ekle(kutu, girisButonu);
        kutu.add(Box.createVerticalStrut(18));

        JPanel kayitSatiri = Tema.panel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        kayitSatiri.add(Tema.etiket(Dil.t("giris.hesapYok") + " ", Tema.YAZI, Tema.METIN_SOLUK));
        kayitSatiri.add(kayitButonu);
        ekle(kutu, kayitSatiri);

        girisButonu.addActionListener(e -> girisYap());
        sifreAlani.addActionListener(e -> girisYap());
        kullaniciAdiAlani.addActionListener(e -> sifreAlani.requestFocusInWindow());
        kayitButonu.addActionListener(e -> kayitAc());
        getRootPane().setDefaultButton(girisButonu);
        return kutu;
    }

    private static void ekle(JPanel kutu, JComponent bilesen) {
        bilesen.setAlignmentX(Component.LEFT_ALIGNMENT);
        bilesen.setMaximumSize(new Dimension(Integer.MAX_VALUE, bilesen.getPreferredSize().height));
        kutu.add(bilesen);
    }

    private void kayitAc() {
        KayitDialog dialog = new KayitDialog(this);
        dialog.setVisible(true);
        if (dialog.kaydedildiMi()) {
            kullaniciAdiAlani.setText(dialog.getTcNo());
            sifreAlani.setText("");
            sifreAlani.requestFocusInWindow();
            UiYardimcisi.basari(this, Dil.t("giris.kayitBasarili"));
        }
    }

    private void girisYap() {
        hataEtiketi.setText(" ");
        try {
            Kullanici k = girisService.girisYap(kullaniciAdiAlani.getText(), new String(sifreAlani.getPassword()));
            PencereFabrikasi.olustur(k).goster();
            dispose();
        } catch (IsKuraliException e) {
            hataEtiketi.setText(e.getMessage());
            sifreAlani.setText("");
            sifreAlani.requestFocusInWindow();
        } catch (VeritabaniException e) {
            UiYardimcisi.hata(this, Dil.t("giris.baglantiYok") + "\n\n" + Dil.t("genel.ayrinti") + ": "
                    + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage()));
        }
    }

    /** Sol taraftaki renkli tanıtım alanı. */
    private static class TanitimPaneli extends JPanel {

        private static final long serialVersionUID = 1L;

        TanitimPaneli() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(60, 52, 48, 40));

            add(new Logo(56, Color.WHITE, Tema.BIRINCIL));
            add(Box.createVerticalStrut(30));
            add(Tema.etiket(Dil.t("tanitim.baslik1"), Tema.font(Font.BOLD, 30), Color.WHITE));
            add(Tema.etiket(Dil.t("tanitim.baslik2"), Tema.font(Font.BOLD, 30), Color.WHITE));
            add(Box.createVerticalStrut(14));
            add(Tema.etiket(Dil.t("tanitim.slogan"), Tema.font(Font.PLAIN, 15), new Color(0xD6E4F5)));
            add(Box.createVerticalStrut(36));
            for (String anahtar : new String[] { "tanitim.ozellik1", "tanitim.ozellik2", "tanitim.ozellik3",
                    "tanitim.ozellik4" }) {
                JLabel satir = Tema.etiket("•   " + Dil.t(anahtar), Tema.font(Font.PLAIN, 14), Color.WHITE);
                satir.setBorder(new EmptyBorder(0, 0, 12, 0));
                add(satir);
            }
            add(Box.createVerticalGlue());
            add(Tema.etiket(Dil.t("tanitim.alt"), Tema.YAZI_KUCUK, new Color(0xA9C1DE)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.yumusat(g2);
            g2.setPaint(new GradientPaint(0, 0, Tema.BIRINCIL, getWidth(), getHeight(), Tema.KENAR_CUBUGU));
            g2.fillRect(0, 0, getWidth(), getHeight());
            // dekoratif yarı saydam daireler
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(getWidth() - 220, -120, 360, 360);
            g2.fillOval(-140, getHeight() - 200, 300, 300);
            g2.dispose();
        }
    }
}
