package com.klinik.dao;

import java.sql.Connection;
import java.sql.ResultSet;

import com.klinik.model.Rol;
import com.klinik.model.Yonetici;

/** Yöneticinin ayrı bir tablosu yok; alt tablo metotları bilerek boş bırakıldı. */
public class YoneticiDao extends AbstractKullaniciDao<Yonetici> {

    @Override
    protected Rol yonetilenRol() {
        return Rol.YONETICI;
    }

    @Override
    protected String temelSorgu() {
        return "SELECT k.* FROM kullanicilar k";
    }

    @Override
    protected Yonetici altAlanlarlaOlustur(ResultSet rs) {
        return new Yonetici();
    }

    @Override
    protected void altTabloyaEkle(Connection c, Yonetici y) {
        // ek tablo yok
    }

    @Override
    protected void altTabloyuGuncelle(Connection c, Yonetici y) {
        // ek tablo yok
    }
}
