package com.klinik.model;

/** İlçe; bağlı olduğu ili de bilir (il 1 - N ilçe). */
public record Ilce(int id, String ad, Il il) {

    @Override
    public String toString() {
        return ad;
    }
}
