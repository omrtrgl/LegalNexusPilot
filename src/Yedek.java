import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

// Yedek: "veri" klasörünün tamamını (kayıtlar ve yüklenen belgeler) tek bir zip dosyasına yedekler ve geri yükler.
// Yedekler programın yanındaki "yedekler" klasöründe durur. İstenirse her yedeğin bir kopyası ikinci bir klasöre
// (başka disk, USB bellek) de yazılır; böylece bilgisayarın diski bozulsa da kayıtlar kaybolmaz.
public class Yedek {
    public static String klasor = "yedekler";
    public static final int EN_COK_OTOMATIK = 20;        // Otomatik yedeklerin yalnız son 20'si tutulur [varsayım]
    public static final String ELLE = "Elle";
    public static final String OTOMATIK = "Otomatik";
    public static final String GERI_YUKLEME_ONCESI = "GeriYuklemeOncesi";

    private static final String AYAR_DOSYASI = "yedek.dat";      // İkinci klasörün yolu bu dosyada saklanır
    private static final DateTimeFormatter AD_ZAMANI = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    // ======================================================================
    //  YEDEK ALMA
    // ======================================================================

    // Yedek alır ve dosyasını döndürür. Önce .tmp dosyasına yazılır, okunup kontrol edilir, sonra asıl adını alır.
    // Böylece yarım kalmış bir dosya hiçbir zaman yedek gibi görünmez.
    public static File al(String tur) throws Exception {
        Files.createDirectories(Paths.get(klasor));
        LocalDateTime zaman = LocalDateTime.now();
        File hedef = dosyaAdi(zaman, tur);
        while (hedef.exists()) {                          // Aynı saniyede ikinci yedek alınırsa öncekinin üzerine yazma
            zaman = zaman.plusSeconds(1);
            hedef = dosyaAdi(zaman, tur);
        }
        File gecici = new File(hedef.getPath() + ".tmp");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(gecici))) {
                File kok = new File(Veri.klasor);
                for (File f : dosyalar(kok)) {
                    zip.putNextEntry(new ZipEntry(goreliAd(kok, f)));
                    Files.copy(f.toPath(), zip);
                    zip.closeEntry();
                }
            }
            kontrolEt(gecici);
            Files.move(gecici.toPath(), hedef.toPath());
        } finally {
            Files.deleteIfExists(gecici.toPath());        // Hata olduysa yarım dosya kalmasın
        }
        return hedef;
    }

    private static File dosyaAdi(LocalDateTime zaman, String tur) {
        return new File(klasor, "yedek_" + zaman.format(AD_ZAMANI) + "_" + tur + ".zip");
    }

    // Yedeği alır, ikinci klasöre kopyalar, eski otomatik yedekleri siler. Sorun yoksa "", varsa açıklamasını döndürür.
    public static String alVeKopyala(String tur) {
        File yedek;
        try {
            yedek = al(tur);
        } catch (Exception e) {
            return "Yedek alınamadı: " + e.getMessage();
        }
        String sonuc = "";
        String ikinci = ikinciKlasor();
        if (!ikinci.isEmpty()) {
            try {
                if (!new File(ikinci).isDirectory()) {
                    throw new Exception("klasör bulunamadı");
                }
                Path gecici = Paths.get(ikinci, yedek.getName() + ".tmp");
                Files.copy(yedek.toPath(), gecici, StandardCopyOption.REPLACE_EXISTING);
                Files.move(gecici, Paths.get(ikinci, yedek.getName()), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                sonuc = "Yedek alındı ama ikinci klasöre kopyalanamadı:\n" + ikinci + " (" + e.getMessage() + ")";
            }
        }
        // Okunamayan kayıt dosyası varken eski yedekler silinmez: sağlam kayıt yalnızca onlarda olabilir
        if (Veri.hataliDosyalar.isEmpty()) {
            eskileriSil(klasor);
            if (!ikinci.isEmpty()) {
                eskileriSil(ikinci);
            }
        }
        return sonuc;
    }

    // Seçilen yedeği "yedekler" klasöründen siler; ikinci klasördeki kopyasına dokunmaz. Sorun yoksa "" döner.
    public static String sil(File yedek) {
        if (!liste(klasor).contains(yedek)) {
            return "Yedek bulunamadı: " + yedek.getName();
        }
        try {
            Files.delete(yedek.toPath());
            return "";
        } catch (Exception e) {
            return "Yedek silinemedi: " + yedek.getName();
        }
    }

    // Otomatik yedeklerin en yenileri kalır. Elle alınan ve geri yükleme öncesi alınan yedeklere dokunulmaz.
    private static void eskileriSil(String yer) {
        int sayac = 0;
        for (File f : liste(yer)) {
            if (turu(f).equals(OTOMATIK)) {
                sayac++;
                if (sayac > EN_COK_OTOMATIK && !f.delete()) {
                    System.err.println("Eski yedek silinemedi: " + f);
                }
            }
        }
    }

    // Son yedekten sonra herhangi bir kayıt veya belge değişti mi?
    public static boolean degistiMi() {
        if (!Files.exists(Veri.dosya("kullanicilar.dat"))) {
            return false;                                 // İlk kurulum yapılmadı, yedeklenecek kayıt yok
        }
        long sonYedek = 0;
        for (File f : liste(klasor)) {
            sonYedek = Math.max(sonYedek, f.lastModified());
        }
        for (File f : dosyalar(new File(Veri.klasor))) {
            if (f.lastModified() > sonYedek) {
                return true;
            }
        }
        return false;
    }

    // ======================================================================
    //  GERİ YÜKLEME
    // ======================================================================

    // Seçilen yedeği geri yükler. Önce bugünkü kayıtların yedeği alınır; yarıda hata olursa kayıtlar ondan geri getirilir.
    public static void geriYukle(File yedek) throws Exception {
        kontrolEt(yedek);
        File onceki = al(GERI_YUKLEME_ONCESI);
        try {
            yerlestir(yedek);
        } catch (Exception e) {
            try {
                yerlestir(onceki);
            } catch (Exception e2) {
                throw new Exception("Geri yükleme yarıda kaldı ve kayıtlar eski hâline getirilemedi (" + e2.getMessage()
                        + ").\nBugünkü kayıtlarınız şu yedekte duruyor: " + onceki.getAbsolutePath());
            }
            throw new Exception("Geri yükleme yapılamadı, kayıtlar eski hâline getirildi: " + e.getMessage());
        }
    }

    // Yedeği baştan sona okur. Bozuksa veya bu programın yedeği değilse hata verir.
    // (ZipInputStream her dosyanın sağlama toplamını kendisi karşılaştırır.)
    public static void kontrolEt(File yedek) throws Exception {
        boolean kullaniciVar = false;
        byte[] tampon = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(new FileInputStream(yedek)))) {
            ZipEntry girdi = zip.getNextEntry();
            while (girdi != null) {
                String ad = girdi.getName();
                // Dışarıdan seçilen bir zip, veri klasörünün dışına dosya yazamasın
                if (girdi.isDirectory() || ad.startsWith("../") || ad.contains("/../") || ad.contains(":") || ad.contains("\\") || ad.startsWith("/")) {
                    throw new Exception("Bu dosya bir LegalNexusPilot yedeği değil.");
                }
                while (zip.read(tampon) != -1) {
                    // Okunan bölüm kullanılmaz; amaç dosyanın sonuna kadar sağlam olduğunu görmek
                }
                kullaniciVar = kullaniciVar || ad.equals("kullanicilar.dat");
                girdi = zip.getNextEntry();
            }
        } catch (IOException e) {
            throw new Exception("Yedek dosyası bozuk veya okunamıyor: " + e.getMessage());
        }
        if (!kullaniciVar) {
            throw new Exception("Bu dosya bir LegalNexusPilot yedeği değil.");
        }
    }

    // Yedeği önce geçici klasöre açar (disk dolarsa kayıtlara hiç dokunulmamış olur), sonra veri klasörüne kopyalar.
    // Yedekte olmayan dosyalar silinir; böylece klasör, yedeğin alındığı andaki hâline döner.
    private static void yerlestir(File yedek) throws Exception {
        File gecici = new File(klasor, "gecici");
        klasoruSil(gecici);
        try {
            ac(yedek, gecici);
            ArrayList<String> yedektekiler = new ArrayList<>();
            for (File f : dosyalar(gecici)) {
                String ad = goreliAd(gecici, f);
                yedektekiler.add(ad);
                Path hedef = Paths.get(Veri.klasor, ad);
                Files.createDirectories(hedef.getParent());
                // Değişmemiş dosyaya dokunulmaz: o sırada başka programda açık olan bir belge işlemi durdurmasın
                if (!Files.exists(hedef) || Files.mismatch(f.toPath(), hedef) != -1) {
                    Files.copy(f.toPath(), hedef, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            File kok = new File(Veri.klasor);
            for (File f : dosyalar(kok)) {
                if (!yedektekiler.contains(goreliAd(kok, f))) {
                    Files.delete(f.toPath());
                }
            }
        } finally {
            klasoruSil(gecici);
        }
    }

    // Zip dosyasının içindekileri tek tek verilen klasöre çıkarır.
    private static void ac(File yedek, File yer) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(new FileInputStream(yedek)))) {
            ZipEntry girdi = zip.getNextEntry();
            while (girdi != null) {
                File hedef = new File(yer, girdi.getName());
                Files.createDirectories(hedef.getParentFile().toPath());
                Files.copy((InputStream) zip, hedef.toPath());
                girdi = zip.getNextEntry();
            }
        }
    }

    // ======================================================================
    //  İKİNCİ KLASÖR
    // ======================================================================

    // Yedeklerin kopyalandığı ikinci klasör. Seçilmediyse "" döner.
    public static String ikinciKlasor() {
        try {
            Path yol = Veri.dosya(AYAR_DOSYASI);
            return Files.exists(yol) ? new String(Files.readAllBytes(yol), StandardCharsets.UTF_8).trim() : "";
        } catch (Exception e) {
            System.err.println("yedek.dat okunamadı: " + e.getMessage());
            return "";
        }
    }

    // İkinci klasörü kaydeder; "" verilirse kaldırır. Başarılıysa "", değilse nedenini döndürür.
    public static String ikinciKlasorAyarla(String yol) {
        try {
            if (!yol.isEmpty()) {
                Path secilen = Paths.get(yol).toRealPath();
                if (secilen.startsWith(Paths.get(Veri.klasor).toRealPath())
                        || (Files.exists(Paths.get(klasor)) && secilen.equals(Paths.get(klasor).toRealPath()))) {
                    return "Programın kendi klasörü seçilemez. Başka bir disk veya USB bellek seçin.";
                }
            }
            Files.write(Veri.dosya(AYAR_DOSYASI), yol.getBytes(StandardCharsets.UTF_8));
            return "";
        } catch (Exception e) {
            return "İkinci klasör kaydedilemedi: " + e.getMessage();
        }
    }

    // ======================================================================
    //  DOSYA LİSTELERİ
    // ======================================================================

    // Klasördeki yedekler, en yenisi başta (ad tarihle başladığı için ada göre sıralama tarihe göre sıralamadır)
    public static ArrayList<File> liste(String yer) {
        ArrayList<File> sonuc = new ArrayList<>();
        File[] hepsi = new File(yer).listFiles();
        if (hepsi != null) {
            Arrays.sort(hepsi);
            for (int i = hepsi.length - 1; i >= 0; i--) {
                if (hepsi[i].getName().matches("yedek_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}_[A-Za-z]+\\.zip")) {
                    sonuc.add(hepsi[i]);
                }
            }
        }
        return sonuc;
    }

    // Yedeğin türü dosya adının sonunda yazar
    public static String turu(File yedek) {
        String ad = yedek.getName();
        return ad.substring(ad.lastIndexOf('_') + 1, ad.length() - 4);
    }

    // Yedeğin tarihi ve saati: 14.12.2026 11:40
    public static String zamani(File yedek) {
        String ad = yedek.getName();
        return Veri.tarihYaz(ad.substring(6, 16)) + " " + ad.substring(17, 22).replace('-', ':');
    }

    // Klasördeki ve alt klasörlerindeki bütün dosyalar. Kilit, yedek ayarı ve yarım kalmış kayıtlar yedeğe girmez.
    private static ArrayList<File> dosyalar(File kok) {
        ArrayList<File> sonuc = new ArrayList<>();
        for (File f : tumDosyalar(kok)) {
            String ad = goreliAd(kok, f);
            if (!ad.equals("program.kilit") && !ad.equals(AYAR_DOSYASI) && (ad.contains("/") || !ad.endsWith(".tmp"))) {
                sonuc.add(f);
            }
        }
        return sonuc;
    }

    // Klasördeki bütün dosyaları bulur. Alt klasör varsa metot kendini çağırır.
    private static ArrayList<File> tumDosyalar(File yer) {
        ArrayList<File> sonuc = new ArrayList<>();
        File[] hepsi = yer.listFiles();
        if (hepsi != null) {
            for (File f : hepsi) {
                if (f.isDirectory()) {
                    sonuc.addAll(tumDosyalar(f));
                } else {
                    sonuc.add(f);
                }
            }
        }
        return sonuc;
    }

    // Dosyanın kök klasöre göre yolu: belgeler/dilekce.pdf
    private static String goreliAd(File kok, File f) {
        return kok.toPath().relativize(f.toPath()).toString().replace('\\', '/');
    }

    // Klasörü içindekilerle siler. Dolu klasör silinemediği için önce içi boşaltılır.
    private static void klasoruSil(File yer) throws Exception {
        File[] hepsi = yer.listFiles();
        if (hepsi != null) {
            for (File f : hepsi) {
                if (f.isDirectory()) {
                    klasoruSil(f);
                } else {
                    Files.delete(f.toPath());
                }
            }
        }
        Files.deleteIfExists(yer.toPath());
    }
}
