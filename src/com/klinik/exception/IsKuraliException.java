package com.klinik.exception;

/**
 * Kullanıcının bir kuralı ihlal ettiği durumlar: hatalı şifre, dolu saat,
 * geçmiş tarihe randevu vb. Checked exception'dır: çağıran kod (ör. arayüz)
 * bu hatayı yakalayıp kullanıcıya göstermek ZORUNDADIR.
 */
public class IsKuraliException extends Exception {

    private static final long serialVersionUID = 1L;

    public IsKuraliException(String mesaj) {
        super(mesaj);
    }
}
