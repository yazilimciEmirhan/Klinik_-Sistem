package com.klinik.dao;

import java.util.List;
import java.util.Optional;

/**
 * Tüm DAO (Data Access Object) sınıflarının uyduğu ortak sözleşme.
 * Generic'tir: T yerine Brans, Doktor, Randevu ... gelir.
 * Arayüz katmanı SQL bilmez; yalnızca bu metotları çağırır.
 */
public interface Dao<T> {

    /** Nesneyi kaydeder, veritabanının verdiği id'yi nesneye yazar ve nesneyi döndürür. */
    T ekle(T nesne);

    void guncelle(T nesne);

    void sil(int id);

    /** Kayıt yoksa null yerine boş Optional döner; NullPointerException riskini azaltır. */
    Optional<T> idIleBul(int id);

    List<T> tumunuGetir();
}
