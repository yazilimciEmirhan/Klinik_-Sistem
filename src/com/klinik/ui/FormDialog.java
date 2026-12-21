package com.klinik.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;

import com.klinik.i18n.Dil;
import com.klinik.ui.bilesen.Buton;
import com.klinik.ui.bilesen.FormPaneli;
import com.klinik.ui.tema.Tema;

/**
 * Kayıt formu pencerelerinin ortak atası (soyut sınıf).
 * Başlık, iki sütunlu form, "Vazgeç / Kaydet" butonları ve Esc ile kapatma burada;
 * alt sınıf yalnızca form alanlarını ekler ve kaydet() metodunu yazar.
 */
public abstract class FormDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    protected final FormPaneli form = new FormPaneli(2);
    private boolean kaydedildi = false;

    protected FormDialog(Window sahip, String baslik, String aciklama, String kaydetMetni) {
        super(sahip, baslik, ModalityType.APPLICATION_MODAL);   // kapanana kadar ana pencere kullanılamaz
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel ust = Tema.panel(null);
        ust.setLayout(new BoxLayout(ust, BoxLayout.Y_AXIS));
        ust.add(Tema.etiket(baslik, Tema.font(java.awt.Font.BOLD, 20), Tema.METIN));
        JLabel aciklamaEtiketi = Tema.etiket(aciklama, Tema.YAZI, Tema.METIN_SOLUK);
        aciklamaEtiketi.setBorder(new EmptyBorder(4, 0, 0, 0));
        ust.add(aciklamaEtiketi);

        Buton vazgec = new Buton(Dil.t("genel.vazgec"), Buton.Tur.IKINCIL);
        Buton kaydet = new Buton(kaydetMetni, Buton.Tur.BIRINCIL);
        JPanel butonlar = Tema.panel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        butonlar.add(vazgec);
        butonlar.add(kaydet);

        JPanel icerik = new JPanel(new BorderLayout(0, 22));
        icerik.setBackground(Tema.YUZEY);
        icerik.setBorder(new EmptyBorder(26, 30, 24, 30));
        icerik.add(ust, BorderLayout.NORTH);
        icerik.add(form, BorderLayout.CENTER);
        icerik.add(butonlar, BorderLayout.SOUTH);
        setContentPane(icerik);

        vazgec.addActionListener(e -> dispose());
        kaydet.addActionListener(e -> {
            if (UiYardimcisi.guvenliCalistir(this, this::kaydet)) {
                kaydedildi = true;
                dispose();
            }
        });
        getRootPane().setDefaultButton(kaydet);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Alt sınıf form alanlarını ekledikten sonra çağırır: boyutu ayarlar ve ortalar. */
    protected void hazirla() {
        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    /** Formdaki bilgileri doğrulayıp kaydeder; sorun varsa exception fırlatır (mesajı kullanıcıya gösterilir). */
    protected abstract void kaydet() throws Exception;

    /** Pencere kapandıktan sonra çağıran taraf, listeyi yenilemesi gerekip gerekmediğini buradan anlar. */
    public boolean kaydedildiMi() {
        return kaydedildi;
    }
}
