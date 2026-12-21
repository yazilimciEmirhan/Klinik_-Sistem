package com.klinik.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import com.klinik.model.Hasta;
import com.klinik.model.Rol;

public class HastaDao extends AbstractKullaniciDao<Hasta> {

    @Override
    protected Rol yonetilenRol() {
        return Rol.HASTA;
    }

    @Override
    protected String temelSorgu() {
        return """
                SELECT k.*, h.tc_no, h.dogum_tarihi
                FROM kullanicilar k
                JOIN hastalar h ON h.kullanici_id = k.id
                """;
    }

    @Override
    protected Hasta altAlanlarlaOlustur(ResultSet rs) throws SQLException {
        Hasta h = new Hasta();
        h.setTcNo(rs.getString("tc_no"));
        Date dogum = rs.getDate("dogum_tarihi");
        h.setDogumTarihi(dogum == null ? null : dogum.toLocalDate());
        return h;
    }

    @Override
    protected void altTabloyaEkle(Connection c, Hasta h) throws SQLException {
        String sql = "INSERT INTO hastalar (kullanici_id, tc_no, dogum_tarihi) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, h.getId(), h.getTcNo(), h.getDogumTarihi());
            ps.executeUpdate();
        }
    }

    @Override
    protected void altTabloyuGuncelle(Connection c, Hasta h) throws SQLException {
        String sql = "UPDATE hastalar SET tc_no = ?, dogum_tarihi = ? WHERE kullanici_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            DaoYardimcisi.parametreleriAyarla(ps, h.getTcNo(), h.getDogumTarihi(), h.getId());
            ps.executeUpdate();
        }
    }

    public Optional<Hasta> tcIleBul(String tcNo) {
        List<Hasta> sonuc = kosullaListele("h.tc_no = ?", tcNo);
        return sonuc.isEmpty() ? Optional.empty() : Optional.of(sonuc.get(0));
    }

    /** Ad, soyad veya TC'nin bir kısmıyla arama (ör. doktor ekranındaki arama kutusu için). */
    public List<Hasta> ara(String metin) {
        String desen = "%" + metin.trim() + "%";
        return kosullaListele("(k.ad LIKE ? OR k.soyad LIKE ? OR h.tc_no LIKE ?)", desen, desen, desen);
    }
}
