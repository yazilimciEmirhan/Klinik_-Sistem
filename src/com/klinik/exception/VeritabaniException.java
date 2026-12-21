package com.klinik.exception;

/**
 * Veritabanı katmanındaki teknik hatalar (bağlantı koptu, SQL hatası...).
 * SQLException'ı sarmalar; unchecked olduğu için her metoda "throws" yazmak gerekmez.
 */
public class VeritabaniException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public VeritabaniException(String mesaj, Throwable sebep) {
        super(mesaj, sebep);
    }
}
