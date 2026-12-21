package com.klinik.service;

import java.time.LocalDateTime;

import com.klinik.model.Doktor;

/**
 * Arama sonuç listesindeki bir satır: doktor ve o doktordan alınabilecek en erken randevu.
 * ilkBosZaman null ise doktorun randevu açık dönemde hiç boş saati yoktur.
 */
public record AramaSonucu(Doktor doktor, LocalDateTime ilkBosZaman) {

    public boolean bosRandevuVarMi() {
        return ilkBosZaman != null;
    }
}
