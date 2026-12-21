package com.klinik.model;

import java.time.LocalDateTime;

import com.klinik.i18n.Dil;

/**
 * Bir hastanın bir doktordan belirli bir saate aldığı randevu.
 * Durum değişiklikleri (iptal, tamamlama, gelmedi) yalnızca bu sınıfın metotlarıyla yapılır;
 * böylece "randevuya 1 saatten az kala iptal edilemez" gibi kurallar tek bir yerde korunur.
 */
public class Randevu {

    /** Randevuya bu kadar dakikadan az kaldıysa iptal edilemez. */
    public static final int IPTAL_SINIRI_DK = 60;

    private int id;
    private Hasta hasta;
    private Doktor doktor;
    private LocalDateTime tarihSaat;
    private RandevuDurumu durum = RandevuDurumu.AKTIF;
    private String sikayet;

    public Randevu() {
    }

    public Randevu(Hasta hasta, Doktor doktor, LocalDateTime tarihSaat, String sikayet) {
        this.hasta = hasta;
        this.doktor = doktor;
        this.tarihSaat = tarihSaat;
        setSikayet(sikayet);
    }

    // ---------------------------------------------------------------- iş kuralları

    public boolean gecmisMi() {
        return tarihSaat.isBefore(LocalDateTime.now());
    }

    /** Muayene saati geldi mi? Doktor ancak bundan sonra "tamamlandı" veya "gelmedi" diyebilir. */
    public boolean saatiGeldiMi() {
        return !tarihSaat.isAfter(LocalDateTime.now());
    }

    public boolean iptalEdilebilirMi() {
        return durum == RandevuDurumu.AKTIF
                && tarihSaat.isAfter(LocalDateTime.now().plusMinutes(IPTAL_SINIRI_DK));
    }

    /** Gelecekte olan ve hâlâ geçerli bir randevu mu? */
    public boolean yaklasanMi() {
        return durum == RandevuDurumu.AKTIF && !gecmisMi();
    }

    public void iptalEt() {
        if (!iptalEdilebilirMi()) {
            throw new IllegalStateException(Dil.t("randevu.iptalEdilemez", IPTAL_SINIRI_DK));
        }
        durum = RandevuDurumu.IPTAL;
    }

    public void tamamla() {
        if (durum != RandevuDurumu.AKTIF || !saatiGeldiMi()) {
            throw new IllegalStateException(Dil.t("randevu.tamamlanamaz"));
        }
        durum = RandevuDurumu.TAMAMLANDI;
    }

    public void gelmediOlarakIsaretle() {
        if (durum != RandevuDurumu.AKTIF || !saatiGeldiMi()) {
            throw new IllegalStateException(Dil.t("randevu.gelmediIsaretlenemez"));
        }
        durum = RandevuDurumu.GELMEDI;
    }

    /** Hastaya verilen randevu numarası: RND-000042 */
    public String getRandevuNo() {
        return String.format("RND-%06d", id);
    }

    public String getTarihSaatMetni() {
        return tarihSaat == null ? "" : tarihSaat.format(Dil.tarihBicimi("dd.MM.yyyy HH:mm"));
    }

    // ---------------------------------------------------------------- getter / setter

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Hasta getHasta() {
        return hasta;
    }

    public void setHasta(Hasta hasta) {
        this.hasta = hasta;
    }

    public Doktor getDoktor() {
        return doktor;
    }

    public void setDoktor(Doktor doktor) {
        this.doktor = doktor;
    }

    public LocalDateTime getTarihSaat() {
        return tarihSaat;
    }

    public void setTarihSaat(LocalDateTime tarihSaat) {
        this.tarihSaat = tarihSaat;
    }

    public RandevuDurumu getDurum() {
        return durum;
    }

    /** Yalnızca veritabanından okurken kullanılır; ekranlarda iptalEt()/tamamla() kullanılmalı. */
    public void setDurum(RandevuDurumu durum) {
        this.durum = durum;
    }

    public String getSikayet() {
        return sikayet;
    }

    public void setSikayet(String sikayet) {
        if (sikayet != null && sikayet.length() > 255) {
            throw new IllegalArgumentException(Dil.t("hata.sikayetUzun"));
        }
        this.sikayet = (sikayet == null || sikayet.isBlank()) ? null : sikayet.trim();
    }

    @Override
    public String toString() {
        return getTarihSaatMetni() + " - " + doktor + " - " + hasta + " [" + durum + "]";
    }
}
