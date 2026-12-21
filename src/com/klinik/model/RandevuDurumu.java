package com.klinik.model;

import com.klinik.i18n.Dil;

/**
 * Bir randevunun yaşam döngüsü:
 *   AKTIF -> TAMAMLANDI   (doktor muayeneyi yaptı)
 *   AKTIF -> GELMEDI      (hasta gelmedi; 15 gün o klinikten randevu alamaz)
 *   AKTIF -> IPTAL        (hasta veya doktor iptal etti; saat boşa çıkar)
 */
public enum RandevuDurumu {
    AKTIF,
    TAMAMLANDI,
    IPTAL,
    GELMEDI;

    public String getAciklama() {
        return Dil.t("durum." + name());
    }

    @Override
    public String toString() {
        return getAciklama();
    }
}
