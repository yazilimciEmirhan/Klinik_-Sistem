package com.klinik.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * MySQL bağlantılarını üreten yardımcı sınıf.
 *
 * Bağlantı bilgileri proje kök klasöründeki db.properties dosyasından okunur;
 * böylece şifre kodun içine gömülmez. Her işlem kendi bağlantısını açar ve
 * try-with-resources ile kapatır; küçük bir masaüstü uygulaması için yeterlidir.
 */
public final class VeritabaniBaglantisi {

    private static final String AYAR_DOSYASI = "db.properties";

    private static final String URL;
    private static final String KULLANICI;
    private static final String SIFRE;

    static {
        Properties ayarlar = new Properties();
        Path dosya = Path.of(AYAR_DOSYASI);
        if (Files.exists(dosya)) {
            try (InputStream girdi = Files.newInputStream(dosya)) {
                ayarlar.load(girdi);
            } catch (IOException e) {
                System.err.println(AYAR_DOSYASI + " okunamadı, varsayılan ayarlar kullanılacak: " + e.getMessage());
            }
        } else {
            System.err.println(dosya.toAbsolutePath() + " bulunamadı, varsayılan ayarlar kullanılacak.");
        }
        URL = ayarlar.getProperty("db.url",
                "jdbc:mysql://localhost:3306/klinik_db?serverTimezone=Europe/Istanbul&allowPublicKeyRetrieval=true&useSSL=false");
        KULLANICI = ayarlar.getProperty("db.kullanici", "root");
        SIFRE = ayarlar.getProperty("db.sifre", "");
    }

    /** Nesne oluşturulmasın: tüm metotlar static. */
    private VeritabaniBaglantisi() {
    }

    public static Connection baglantiAl() throws SQLException {
        return DriverManager.getConnection(URL, KULLANICI, SIFRE);
    }
}
