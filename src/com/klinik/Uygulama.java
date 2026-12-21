package com.klinik;


import javax.swing.SwingUtilities;

import com.klinik.i18n.Dil;
import com.klinik.ui.GirisEkrani;
import com.klinik.ui.tema.Tema;

/**
 * Uygulamanın başlangıç noktası.
 * Eclipse'te bu dosyaya sağ tık > Run As > Java Application.
 */
public class Uygulama {

    public static void main(String[] args) {

        // Swing bileşenleri yalnızca arayüz iş parçacığında (Event Dispatch Thread) oluşturulmalı
        SwingUtilities.invokeLater(() -> {
            Tema.uygula();
            Dil.ayarla(Dil.Secenek.TURKCE);   // varsayılan dil; giriş ekranından değiştirilebilir
            new GirisEkrani().setVisible(true);
        });
    }
}
