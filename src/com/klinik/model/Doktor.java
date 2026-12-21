package com.klinik.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import com.klinik.i18n.Dil;

/**
 * Doktor bir Kullanici'dır (kalıtım). Ek olarak bir kliniği (branşı), çalıştığı
 * hastanesi, odası ve haftalık çalışma günleri (hekim çalışma cetveli) vardır.
 */
public class Doktor extends Kullanici {

    private Brans brans;
    private Hastane hastane;
    private String odaNo;
    private Set<DayOfWeek> calismaGunleri = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);

    public Doktor() {
    }

    public Doktor(String kullaniciAdi, String ad, String soyad, Brans brans, Hastane hastane, String odaNo) {
        super(kullaniciAdi, ad, soyad);
        setBrans(brans);
        setHastane(hastane);
        setOdaNo(odaNo);
    }

    @Override
    public Rol getRol() {
        return Rol.DOKTOR;
    }

    @Override
    public String getGorunenAd() {
        return "Dr. " + getTamAd();
    }

    /** Doktor o gün poliklinikte mi? (Hafta sonu hiçbir doktor çalışmaz.) */
    public boolean calisiyorMu(LocalDate gun) {
        return calismaGunleri.contains(gun.getDayOfWeek());
    }

    /** "Pzt, Çar, Cum" / "Mon, Wed, Fri" */
    public String getCalismaGunleriMetni() {
        return calismaGunleri.stream()
                .sorted()
                .map(g -> g.getDisplayName(TextStyle.SHORT, Dil.locale()))
                .collect(Collectors.joining(", "));
    }

    // ---------------------------------------------------------------- getter / setter

    public Brans getBrans() {
        return brans;
    }

    public void setBrans(Brans brans) {
        if (brans == null) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.klinik")));
        }
        this.brans = brans;
    }

    public Hastane getHastane() {
        return hastane;
    }

    public void setHastane(Hastane hastane) {
        if (hastane == null) {
            throw new IllegalArgumentException(Dil.t("hata.bosOlamaz", Dil.t("alan.hastane")));
        }
        this.hastane = hastane;
    }

    public String getOdaNo() {
        return odaNo;
    }

    public void setOdaNo(String odaNo) {
        this.odaNo = (odaNo == null || odaNo.isBlank()) ? null : odaNo.trim();
    }

    /** Dışarıya değiştirilemez bir kopya verilir; değiştirmek için setter kullanılmalı (kapsülleme). */
    public Set<DayOfWeek> getCalismaGunleri() {
        return Collections.unmodifiableSet(calismaGunleri);
    }

    public void setCalismaGunleri(Set<DayOfWeek> gunler) {
        if (gunler == null || gunler.isEmpty()) {
            throw new IllegalArgumentException(Dil.t("hata.calismaGunuYok"));
        }
        if (gunler.contains(DayOfWeek.SATURDAY) || gunler.contains(DayOfWeek.SUNDAY)) {
            throw new IllegalArgumentException(Dil.t("hata.haftaSonuCalisma"));
        }
        this.calismaGunleri = EnumSet.copyOf(gunler);
    }

    @Override
    public String toString() {
        return getGorunenAd();
    }
}
