package com.klinik.service;

import com.klinik.dao.AbstractKullaniciDao;
import com.klinik.dao.DoktorDao;
import com.klinik.dao.HastaDao;
import com.klinik.dao.KullaniciDao;
import com.klinik.exception.IsKuraliException;
import com.klinik.i18n.Dil;
import com.klinik.model.Doktor;
import com.klinik.model.Hasta;
import com.klinik.model.Kullanici;
import com.klinik.util.SifreUtil;

/** Yeni hasta (kendi kaydı) ve yeni doktor (yönetici ekler) kayıtları. */
public class KayitService {

    public static final int MIN_SIFRE_UZUNLUGU = 6;

    private final KullaniciDao kullaniciDao = new KullaniciDao();
    private final HastaDao hastaDao = new HastaDao();
    private final DoktorDao doktorDao = new DoktorDao();

    public Hasta hastaKaydet(Hasta hasta, String sifre) throws IsKuraliException {
        if (hastaDao.tcIleBul(hasta.getTcNo()).isPresent()) {
            throw new IsKuraliException(Dil.t("kayit.tcKayitli"));
        }
        return kaydet(hasta, sifre, hastaDao);
    }

    public Doktor doktorKaydet(Doktor doktor, String sifre) throws IsKuraliException {
        return kaydet(doktor, sifre, doktorDao);
    }

    /**
     * Ortak kayıt adımları tek bir generic metotta: T yerine Hasta da gelebilir Doktor da.
     * Derleyici, Hasta nesnesinin yanlışlıkla DoktorDao'ya gönderilmesine izin vermez.
     */
    private <T extends Kullanici> T kaydet(T kullanici, String sifre, AbstractKullaniciDao<T> dao)
            throws IsKuraliException {
        if (sifre == null || sifre.length() < MIN_SIFRE_UZUNLUGU) {
            throw new IsKuraliException(Dil.t("kayit.kisaSifre", MIN_SIFRE_UZUNLUGU));
        }
        if (kullaniciDao.kullaniciAdiKullanimdaMi(kullanici.getKullaniciAdi())) {
            throw new IsKuraliException(Dil.t("kayit.kullaniciAdiAlinmis"));
        }
        kullanici.setSifreHash(SifreUtil.hashle(sifre));
        return dao.ekle(kullanici);
    }
}
