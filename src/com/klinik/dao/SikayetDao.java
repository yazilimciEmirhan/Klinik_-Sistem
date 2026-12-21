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
import com.klinik.model.AnahtarKelime;
import com.klinik.model.Brans;

/** "Neyim Var?" özelliğinin kullandığı anahtar kelime - klinik eşleşmeleri. */
public class SikayetDao {

    public List<AnahtarKelime> tumAnahtarKelimeler() {
        String sql = "SELECT s.kelime, b.id AS brans_id, b.ad AS brans_ad "
                   + "FROM sikayet_anahtar_kelimeleri s JOIN branslar b ON b.id = s.brans_id";
        List<AnahtarKelime> liste = new ArrayList<>();
        try (Connection c = VeritabaniBaglantisi.baglantiAl();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new AnahtarKelime(rs.getString("kelime"),
                        new Brans(rs.getInt("brans_id"), rs.getString("brans_ad"))));
            }
            return liste;
        } catch (SQLException e) {
            throw new VeritabaniException(Dil.t("db.okunamadi", Dil.t("alan.anahtarKelime")), e);
        }
    }
}
