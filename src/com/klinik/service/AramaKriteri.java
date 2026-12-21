package com.klinik.service;

import com.klinik.model.Brans;
import com.klinik.model.Doktor;
import com.klinik.model.Hastane;
import com.klinik.model.Il;
import com.klinik.model.Ilce;

/**
 * Randevu arama ekranında seçilen ölçütler.
 * İl ve klinik zorunludur; ilçe, hastane ve hekim null ise "Farketmez" demektir.
 */
public record AramaKriteri(Il il, Ilce ilce, Brans brans, Hastane hastane, Doktor doktor) {
}
