import javax.swing.SwingUtilities;

// LegalNexusPilot: Programın başlangıç noktası (main metodu burada).
// Hukuk bürosu yönetimi otomasyonu - Nesne Tabanlı Programlama dersi projesi.
public class LegalNexusPilot {
    public static void main(String[] args) {
        // Apache POI, Log4j API ile kayıt tutar; ayrı bir Log4j kurulumu olmadığı için basit kaydedici seçilir.
        // Böylece konsolda "logging provider bulunamadı" uyarısı çıkmaz; yalnızca gerçek hatalar yazılır.
        System.setProperty("log4j2.loggerContextFactory", "org.apache.logging.log4j.simple.SimpleLoggerContextFactory");
        // Arayüz, Swing'in olay işleme iş parçacığında (EDT) başlatılır
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                Tema.kur();                         // Hazır Swing parçalarını programın renklerine uydur
                String engel = Veri.programiKilitle();
                if (!engel.isEmpty()) {             // Program zaten açıksa ikinci pencere açılmaz
                    Tasarim.uyari(null, engel);
                    System.exit(0);
                }
                Veri.tumunuYukle();                 // .dat dosyalarındaki kayıtları belleğe al
                Tema.koyu = Veri.temaOku(0);        // Giriş ekranı, en son kullanılan temayla açılır
                // Önceki oturum yedek alınmadan bittiyse (elektrik kesildi, bilgisayar kapandı) yedek şimdi alınır
                if (Yedek.degistiMi()) {
                    String sorun = Yedek.alVeKopyala(Yedek.OTOMATIK);
                    if (!sorun.isEmpty()) {
                        Tasarim.uyari(null, sorun);
                    }
                }
                new GirisPenceresi().setVisible(true);
            }
        });
    }
}
