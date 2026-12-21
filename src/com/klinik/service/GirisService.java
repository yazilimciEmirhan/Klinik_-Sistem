package com.klinik.service;

import com.klinik.dao.KullaniciDao;
import com.klinik.exception.IsKuraliException;
import com.klinik.i18n.Dil;
import com.klinik.model.Kullanici;
import com.klinik.util.SifreUtil;

public class GirisService {

    private final KullaniciDao kullaniciDao = new KullaniciDao();

    /**
     * Hastalar TC kimlik numarasıyla, doktor ve yöneticiler kullanıcı adıyla girer.
     * Hastanın kullanıcı adı zaten TC numarası olduğundan ikisi de aynı sorguyla bulunur.
     *
     * Başarılı girişte gerçek tipi Doktor, Hasta veya Yonetici olan bir nesne döner;
     * arayüz k.getRol() değerine bakarak hangi pencereyi açacağına karar verir.
     */
    public Kullanici girisYap(String kullaniciAdiVeyaTc, String sifre) throws IsKuraliException {
        if (kullaniciAdiVeyaTc == null || kullaniciAdiVeyaTc.isBlank() || sifre == null || sifre.isEmpty()) {
            throw new IsKuraliException(Dil.t("giris.bosAlan"));
        }
        // Güvenlik için "kullanıcı yok" ile "şifre yanlış" aynı mesajı verir
        Kullanici k = kullaniciDao.kullaniciAdiIleBul(kullaniciAdiVeyaTc.trim())
                .orElseThrow(() -> new IsKuraliException(Dil.t("giris.hatali")));
        if (!SifreUtil.dogrula(sifre, k.getSifreHash())) {
            throw new IsKuraliException(Dil.t("giris.hatali"));
        }
        return k;
    }
}
