package com.klinik.ui;

import java.awt.Window;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;

import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.klinik.exception.IsKuraliException;
import com.klinik.i18n.Dil;
import com.klinik.model.Hasta;
import com.klinik.service.KayitService;

/** Yeni hastanın kendi hesabını oluşturduğu pencere. Hasta, TC kimlik numarasıyla giriş yapacaktır. */
public class KayitDialog extends FormDialog {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final KayitService kayitService = new KayitService();

    private final JTextField tcNo = new JTextField(16);
    private final JTextField dogumTarihi = new JTextField(16);
    private final JTextField ad = new JTextField(16);
    private final JTextField soyad = new JTextField(16);
    private final JTextField telefon = new JTextField(16);
    private final JTextField email = new JTextField(16);
    private final JPasswordField sifre = new JPasswordField(16);
    private final JPasswordField sifreTekrar = new JPasswordField(16);

    public KayitDialog(Window sahip) {
        super(sahip, Dil.t("kayit.baslik"), Dil.t("kayit.aciklama"), Dil.t("kayit.buton"));
        form.alanEkle(Dil.t("kayit.tc") + " *", tcNo, Dil.t("kayit.tcIpucu"))
            .alanEkle(Dil.t("kayit.dogumTarihi"), dogumTarihi, Dil.t("kayit.dogumIpucu"))
            .alanEkle(Dil.t("kayit.ad") + " *", ad)
            .alanEkle(Dil.t("kayit.soyad") + " *", soyad)
            .alanEkle(Dil.t("kayit.telefon"), telefon, "05XXXXXXXXX")
            .alanEkle(Dil.t("kayit.email"), email)
            .alanEkle(Dil.t("kayit.sifre") + " *", sifre, Dil.t("kayit.sifreIpucu", KayitService.MIN_SIFRE_UZUNLUGU))
            .alanEkle(Dil.t("kayit.sifreTekrar") + " *", sifreTekrar);
        hazirla();
    }

    @Override
    protected void kaydet() throws Exception {
        char[] s1 = sifre.getPassword();
        char[] s2 = sifreTekrar.getPassword();
        if (!Arrays.equals(s1, s2)) {
            throw new IsKuraliException(Dil.t("kayit.sifrelerFarkli"));
        }
        // Hasta'nın kurucusu ve setter'ları alanları doğrular (TC algoritması dahil);
        // hatalıysa IllegalArgumentException fırlatır, mesajı kullanıcıya gösterilir
        Hasta hasta = new Hasta(tcNo.getText().trim(), ad.getText(), soyad.getText(), tarihOku(dogumTarihi.getText()));
        hasta.setTelefon(telefon.getText());
        hasta.setEmail(email.getText());
        kayitService.hastaKaydet(hasta, new String(s1));
    }

    public String getTcNo() {
        return tcNo.getText().trim();
    }

    private static LocalDate tarihOku(String metin) {
        if (metin == null || metin.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(metin.trim(), TARIH);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(Dil.t("kayit.tarihHatali"));
        }
    }
}
