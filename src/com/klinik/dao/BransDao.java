package com.klinik.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.klinik.db.VeritabaniBaglantisi;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Brans;

public class BransDao implements Dao<Brans> {

    @Override
    public Brans ekle(Brans brans) {
        String sql = "INSERT INTO branslar (ad) VALUES (?)";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, brans.getAd());
            ps.executeUpdate();
            try (ResultSet anahtarlar = ps.getGeneratedKeys()) {
                if (anahtarlar.next()) {
                    brans.setId(anahtarlar.getInt(1));
                }
            }
            return brans;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.kaydedilemedi", Dil.t("alan.klinik")), e);
        }
    }

    @Override
    public void guncelle(Brans brans) {
        String sql = "UPDATE branslar SET ad = ? WHERE id = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, brans.getAd());
            ps.setInt(2, brans.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.guncellenemedi", Dil.t("alan.klinik")), e);
        }
    }

    @Override
    public void sil(int id) {
        String sql = "DELETE FROM branslar WHERE id = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Branşa bağlı doktor varsa yabancı anahtar (FOREIGN KEY) silmeye izin vermez
            throw new VeritabaniException(Dil.t("db.klinikSilinemedi"), e);
        }
    }

    @Override
    public Optional<Brans> idIleBul(int id) {
        String sql = "SELECT id, ad FROM branslar WHERE id = ?";
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(satirdanOlustur(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.klinik")), e);
        }
    }

    @Override
    public List<Brans> tumunuGetir() {
        String sql = "SELECT id, ad FROM branslar ORDER BY ad";
        List<Brans> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(satirdanOlustur(rs));
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.klinik")), e);
        }
    }

    private Brans satirdanOlustur(ResultSet rs) throws SQLException {
        return new Brans(rs.getInt("id"), rs.getString("ad"));
    }
}
