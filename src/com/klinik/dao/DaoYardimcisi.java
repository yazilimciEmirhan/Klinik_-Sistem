package com.klinik.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** DAO sınıflarının ortak kullandığı küçük yardımcı metotlar. */
final class DaoYardimcisi {

    private DaoYardimcisi() {
    }

    /**
     * Sorgudaki ? işaretlerini sırayla doldurur. java.time tiplerini JDBC tiplerine çevirir.
     * PreparedStatement kullandığımız için kullanıcı girdisi SQL'e karışamaz (SQL injection'a karşı koruma).
     */
    static void parametreleriAyarla(PreparedStatement ps, Object... parametreler) throws SQLException {
        for (int i = 0; i < parametreler.length; i++) {
            Object p = parametreler[i];
            if (p instanceof LocalDateTime zaman) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(zaman));
            } else if (p instanceof LocalDate tarih) {
                ps.setDate(i + 1, Date.valueOf(tarih));
            } else if (p instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }
}
