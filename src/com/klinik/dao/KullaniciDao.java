package com.klinik.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import com.klinik.db.VeritabaniBaglantisi;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Kullanici;
import com.klinik.model.Rol;

/**
 * Giriş ekranı için: kullanıcı adının kime ait olduğunu bilmeden sorgular,
 * role göre doğru DAO'ya yönlendirir ve sonucu üst tip (Kullanici) olarak döndürür.
 * Çağıran taraf gelen nesnenin Doktor mu Hasta mı olduğunu getRol() ile öğrenir.
 */
public class KullaniciDao {

    private final DoktorDao doktorDao = new DoktorDao();
    private final HastaDao hastaDao = new HastaDao();
    private final YoneticiDao yoneticiDao = new YoneticiDao();

    public Optional<Kullanici> kullaniciAdiIleBul(String kullaniciAdi) {
        int id;
        Rol rol;
        String sql = "SELECT id, rol FROM kullanicilar WHERE kullanici_adi = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kullaniciAdi);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                id = rs.getInt("id");
                rol = Rol.valueOf(rs.getString("rol"));
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.kullanici")), e);
        }

        AbstractKullaniciDao<? extends Kullanici> dao = switch (rol) {
            case DOKTOR -> doktorDao;
            case HASTA -> hastaDao;
            case YONETICI -> yoneticiDao;
        };
        return dao.idIleBul(id).map(Kullanici.class::cast);
    }

    public boolean kullaniciAdiKullanimdaMi(String kullaniciAdi) {
        String sql = "SELECT 1 FROM kullanicilar WHERE kullanici_adi = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kullaniciAdi);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.kullanici")), e);
        }
    }
}
