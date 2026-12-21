package com.klinik.model;

/**
 * İl. Değişmeyen, yalnızca veri taşıyan küçük sınıflar için Java'nın "record" yapısını kullandık:
 * kurucu, getter'lar (id(), ad()), equals ve hashCode otomatik üretilir.
 */
public record Il(int id, String ad) {

    /** Açılır listelerde (JComboBox) görünecek metin. */
    @Override
    public String toString() {
        return ad;
    }
}
