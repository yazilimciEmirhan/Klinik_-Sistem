package com.klinik.model;

import com.klinik.i18n.Dil;

/**
 * Sistemdeki tüm kullanıcıların ortak atası.
 *
 * Soyut (abstract) bir sınıftır: "new Kullanici()" yazılamaz; nesne ancak
 * Doktor, Hasta veya Yonetici olarak oluşturulabilir. Ortak alanlar burada
 * bir kez tanımlanır (kalıtım), alanlar private tutulup yalnızca
 * getter/setter ile erişilir ve setter'lar geçersiz değeri reddeder (kapsülleme).
 */
public abstract class Kullanici {

    private int id;
    private String kullaniciAdi;
    private String sifreHash;
    private String ad;
    private String soyad;
    private String telefon;
    private String email;

    protected Kullanici() {
    }

    protected Kullanici(String kullaniciAdi, String ad, String soyad) {
        setKullaniciAdi(kullaniciAdi);
        setAd(ad);
        setSoyad(soyad);
    }

    /** Her alt sınıf kendi rolünü söyler. Hangi metodun çalışacağı nesnenin gerçek tipine göre belirlenir (çok biçimlilik). */
    public abstract Rol getRol();

    /** Ekranlarda gösterilecek ad; her rol kendine göre biçimlendirir ("Dr. Ayşe Demir" gibi). */
    public abstract String getGorunenAd();

    public String getTamAd() {
        return ad + " " + soyad;
    }

    // ---------------------------------------------------------------- getter / setter

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getKullaniciAdi() {
        return kullaniciAdi;
    }

    public void setKullaniciAdi(String kullaniciAdi) {
        String deger = bosOlamaz(kullaniciAdi, "alan.kullaniciAdi");
        if (deger.length() < 3 || deger.length() > 30) {
            throw new IllegalArgumentException(Dil.t("hata.kullaniciAdiUzunluk"));
        }
        this.kullaniciAdi = deger;
    }

    public String getSifreHash() {
        return sifreHash;
    }

    public void setSifreHash(String sifreHash) {
        this.sifreHash = sifreHash;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = bosOlamaz(ad, "alan.ad");
    }

    public String getSoyad() {
        return soyad;
    }

    public void setSoyad(String soyad) {
        this.soyad = bosOlamaz(soyad, "alan.soyad");
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        if (telefon == null || telefon.isBlank()) {
            this.telefon = null;
            return;
        }
        String deger = telefon.replaceAll("[\\s()-]", "");
        if (!deger.matches("0?5\\d{9}")) {
            throw new IllegalArgumentException(Dil.t("hata.telefon"));
        }
        this.telefon = deger.startsWith("0") ? deger : "0" + deger;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            this.email = null;
            return;
        }
        String deger = email.trim();
        if (!deger.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException(Dil.t("hata.email"));
        }
        this.email = deger;
    }

    // ---------------------------------------------------------------- yardımcılar

    /**
     * Alt sınıfların da kullanabilmesi için protected.
     * @param alanAnahtari alanın çeviri anahtarı (hata mesajı seçili dilde çıksın diye)
     */
    protected static String bosOlamaz(String deger, String alanAnahtari) {
        if (deger == null || deger.isBlank()) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t(alanAnahtari)));
        }
        return deger.trim();
    }

    /** İki kullanıcı aynı sınıftan ve aynı id'ye sahipse eşittir (JComboBox'ta seçim için gerekli). */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Kullanici diger = (Kullanici) o;
        return id != 0 && id == diger.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return getGorunenAd();
    }
}
