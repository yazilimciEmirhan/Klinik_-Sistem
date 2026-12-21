package com.klinik.i18n;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import javax.swing.UIManager;

/**
 * Çoklu dil desteği. Ekrandaki tüm metinler kodun içine yazılmaz; anahtar ile
 * mesajlar.properties (Türkçe) ve mesajlar_en.properties (İngilizce) dosyalarından okunur.
 *
 * Kullanım: Dil.t("giris.baslik")  ->  "Hoş geldiniz" ya da "Welcome"
 *           Dil.t("kural.kisitlama", "21.12.2026")  ->  {0} yerine değer konur
 *
 * Yeni bir dil eklemek için yalnızca mesajlar_xx.properties dosyası ve aşağıdaki
 * enum'a bir satır eklemek yeterlidir; Java kodunda başka değişiklik gerekmez.
 */
public final class Dil {

    /** Uygulamanın desteklediği diller. */
    public enum Secenek {
        TURKCE("Türkçe", Locale.of("tr", "TR")),
        ENGLISH("English", Locale.of("en", "US"));

        private final String gorunenAd;
        private final Locale locale;

        Secenek(String gorunenAd, Locale locale) {
            this.gorunenAd = gorunenAd;
            this.locale = locale;
        }

        public Locale getLocale() {
            return locale;
        }

        /** Dil seçicide her dil kendi dilinde yazılır (Türkçe / English). */
        @Override
        public String toString() {
            return gorunenAd;
        }
    }

    private static final String PAKET = "com.klinik.i18n.mesajlar";

    private static Secenek secili = Secenek.TURKCE;
    private static ResourceBundle metinler = yukle(secili);

    private Dil() {
    }

    private static ResourceBundle yukle(Secenek dil) {
        // NoFallback: İngilizce seçiliyken bilgisayarın dili Türkçe olsa bile İngilizce dosya kullanılsın
        return ResourceBundle.getBundle(PAKET, dil.getLocale(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    public static void ayarla(Secenek dil) {
        secili = dil;
        metinler = yukle(dil);
        Locale.setDefault(dil.getLocale());
        // Swing'in hazır mesaj kutularındaki buton yazıları (Evet/Hayır/Tamam)
        UIManager.put("OptionPane.yesButtonText", t("genel.evet"));
        UIManager.put("OptionPane.noButtonText", t("genel.hayir"));
        UIManager.put("OptionPane.okButtonText", t("genel.tamam"));
        UIManager.put("OptionPane.cancelButtonText", t("genel.vazgec"));
    }

    public static Secenek secili() {
        return secili;
    }

    public static Locale locale() {
        return secili.getLocale();
    }

    /** Anahtarın seçili dildeki karşılığı. Çeviri eksikse program çökmez, anahtarın kendisi görünür. */
    public static String t(String anahtar) {
        try {
            return metinler.getString(anahtar);
        } catch (MissingResourceException e) {
            System.err.println("Eksik çeviri: " + anahtar + " (" + secili + ")");
            return anahtar;
        }
    }

    /** {0}, {1} ... yer tutucularını sırayla verilen değerlerle değiştirir. */
    public static String t(String anahtar, Object... degerler) {
        String metin = t(anahtar);
        for (int i = 0; i < degerler.length; i++) {
            metin = metin.replace("{" + i + "}", String.valueOf(degerler[i]));
        }
        return metin;
    }

    /** Seçili dile göre tarih biçimi (ay ve gün adları o dilde yazılır). */
    public static DateTimeFormatter tarihBicimi(String desen) {
        return DateTimeFormatter.ofPattern(desen, locale());
    }
}
