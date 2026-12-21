package com.klinik.model;

import java.time.LocalDate;
import java.time.Period;

import com.klinik.i18n.Dil;

/**
 * Hasta bir Kullanici'dır (kalıtım) ve ek olarak TC kimlik no ile doğum tarihi tutar.
 * Hastalar sisteme TC kimlik numaralarıyla girer; bu yüzden kullanıcı adı = TC kimlik no.
 */
public class Hasta extends Kullanici {

    private String tcNo;
    private LocalDate dogumTarihi;

    public Hasta() {
    }

    public Hasta(String tcNo, String ad, String soyad, LocalDate dogumTarihi) {
        super(tcKontrolEt(tcNo), ad, soyad);
        setTcNo(tcNo);
        setDogumTarihi(dogumTarihi);
    }

    @Override
    public Rol getRol() {
        return Rol.HASTA;
    }

    @Override
    public String getGorunenAd() {
        return getTamAd();
    }

    /** Yaşı veritabanında tutmuyoruz; doğum tarihinden her seferinde hesaplıyoruz. */
    public int getYas() {
        if (dogumTarihi == null) {
            return 0;
        }
        return Period.between(dogumTarihi, LocalDate.now()).getYears();
    }

    /** Belgelerde TC'nin tamamı yazılmaz: 100******46 */
    public String getMaskeliTcNo() {
        return tcNo == null ? "" : tcNo.substring(0, 3) + "******" + tcNo.substring(9);
    }

    /**
     * TC kimlik numarası doğrulama algoritması:
     *  - 11 hane, ilk hane 0 olamaz
     *  - 10. hane = ((1,3,5,7,9. hanelerin toplamı) x 7 - (2,4,6,8. hanelerin toplamı)) mod 10
     *  - 11. hane = (ilk 10 hanenin toplamı) mod 10
     */
    public static boolean tcGecerliMi(String tc) {
        if (tc == null || !tc.matches("[1-9]\\d{10}")) {
            return false;
        }
        int[] h = new int[11];
        for (int i = 0; i < 11; i++) {
            h[i] = tc.charAt(i) - '0';
        }
        int tekler = h[0] + h[2] + h[4] + h[6] + h[8];
        int ciftler = h[1] + h[3] + h[5] + h[7];
        int onuncu = Math.floorMod(tekler * 7 - ciftler, 10);
        int ilkOnToplam = tekler + ciftler + h[9];
        return h[9] == onuncu && h[10] == ilkOnToplam % 10;
    }

    private static String tcKontrolEt(String tc) {
        String deger = bosOlamaz(tc, "alan.tcNo");
        if (!tcGecerliMi(deger)) {
            throw new IllegalArgumentException(Dil.t("hata.tcGecersiz"));
        }
        return deger;
    }

    public String getTcNo() {
        return tcNo;
    }

    public void setTcNo(String tcNo) {
        this.tcNo = tcKontrolEt(tcNo);
    }

    public LocalDate getDogumTarihi() {
        return dogumTarihi;
    }

    public void setDogumTarihi(LocalDate dogumTarihi) {
        if (dogumTarihi != null && dogumTarihi.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(Dil.t("hata.dogumGelecek"));
        }
        this.dogumTarihi = dogumTarihi;
    }
}
