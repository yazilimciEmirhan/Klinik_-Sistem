package com.klinik.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.klinik.db.VeritabaniBaglantisi;
import com.klinik.exception.VeritabaniException;
import com.klinik.i18n.Dil;
import com.klinik.model.Il;
import com.klinik.model.Ilce;

/** İl ve ilçe listeleri (arama ekranındaki ilk iki açılır liste). Yalnızca okuma yapar. */
public class KonumDao {

    public List<Il> iller() {
        String sql = "SELECT id, ad FROM iller ORDER BY ad";
        List<Il> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Il(rs.getInt("id"), rs.getString("ad")));
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.il")), e);
        }
    }

    public List<Ilce> ilceler(Il il) {
        String sql = "SELECT id, ad FROM ilceler WHERE il_id = ? ORDER BY ad";
        List<Ilce> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, il.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Ilce(rs.getInt("id"), rs.getString("ad"), il));
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.ilce")), e);
        }
    }
}
