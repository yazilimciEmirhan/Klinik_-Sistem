package com.klinik.ui;

import java.awt.Component;

import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

import com.klinik.exception.IsKuraliException;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.ui.bilesen.Bildirim;

/** Tüm ekranlarda ortak kullanılan mesajlar ve hata yakalama. */
public final class UiYardimcisi {

    /** Hata fırlatabilen bir buton işlemi. Lambda ile yazılır: () -> servis.birSeyYap() */
    @FunctionalInterface
    public interface Islem {
        void calistir() throws Exception;
    }

    private UiYardimcisi() {
    }

    /**
     * Bir işlemi çalıştırır, hata olursa türüne uygun mesajı gösterir.
     * Böylece her butonda aynı try-catch bloklarını tekrar yazmayız.
     *
     * @return işlem hatasız bittiyse true
     */
    public static boolean guvenliCalistir(Component ebeveyn, Islem islem) {
        try {
            islem.calistir();
            return true;
        } catch (IsKuraliException | IllegalArgumentException | IllegalStateException e) {
            // Kullanıcının düzeltebileceği hatalar
            uyari(ebeveyn, e.getMessage());
        } catch (VeritabaniException e) {
            String ayrinti = e.getCause() == null ? "" : "\n\n" + Dil.t("genel.ayrinti") + ": " + e.getCause().getMessage();
            hata(ebeveyn, e.getMessage() + ayrinti);
        } catch (Exception e) {
            e.printStackTrace();
            hata(ebeveyn, Dil.t("hata.beklenmeyen", e));
        }
        return false;
    }

    /** Başarılı işlemler için kendiliğinden kaybolan bildirim. */
    public static void basari(Component ebeveyn, String mesaj) {
        Bildirim.basari(ebeveyn, mesaj);
    }

    public static void uyari(Component ebeveyn, String mesaj) {
        JOptionPane.showMessageDialog(ebeveyn, mesaj, Dil.t("genel.uyari"), JOptionPane.WARNING_MESSAGE);
    }

    public static void hata(Component ebeveyn, String mesaj) {
        JOptionPane.showMessageDialog(ebeveyn, mesaj, Dil.t("genel.hata"), JOptionPane.ERROR_MESSAGE);
    }

    public static boolean onayla(Component ebeveyn, String soru) {
        return JOptionPane.showConfirmDialog(ebeveyn, soru, Dil.t("genel.onay"),
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Metin kutusuna her harf yazıldığında/silindiğinde işlemi çalıştırır (canlı arama için). */
    public static void degisinceCalistir(JTextComponent alan, Runnable islem) {
        alan.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                islem.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                islem.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                islem.run();
            }
        });
    }
}
