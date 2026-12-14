import javax.swing.JOptionPane;
import java.io.File;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.text.Collator;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Locale;

// Veri: Programın bütün kayıtlarını bellekte (ArrayList) tutar ve yerel .dat dosyalarına kaydeder.
// VERİTABANI KULLANILMAZ. Her liste "veri" klasöründe ayrı bir .dat metin dosyasında saklanır.
// Dosya biçimi: her satır bir kayıt, alanlar TAB karakteriyle ayrılır.
public class Veri {

    // ---------------- Sabitler ----------------
    public static String klasor = "veri";                    // Kayıtların tutulduğu klasör
    public static boolean mesajGoster = true;                // Testlerde pencere açılmasın diye kapatılabilir
    public static final Locale TURKCE = Locale.forLanguageTag("tr");

    // Ekranların adları. Dizi 1'den başlasın diye 0. eleman boş bırakıldı.
    // Kullanıcı yetkileri bu numaralarla saklandığı için sıra değişmez; sonradan eklenen Mesajlar ve Yedekler en sondadır.
    public static final String[] EKRANLAR = { "",
            "Gösterge Paneli", "Takvim ve Ajanda", "Görevler",
            "İcra Dosyaları", "Dava Dosyaları", "", "Haciz Takibi", "", "",
            "Müvekkiller", "Personel ve İzin", "Bordro",
            "Dosya Muhasebesi", "Makbuz", "Büro Giderleri", "Raporlar",
            "Toplu Takip (Excel)", "Toplu Talep (Excel)", "Yetki Belgesi", "Mazeret Dilekçesi",
            "Yetkiler ve Erişim", "Denetim Kaydı", "", "Mesajlar", "Yedekler" };
    public static final int SON_YETKI_EKRANI = 22;           // Yetkisi kişi bazında verilen ekranlar 1..22'dir
    // Adı boş olan numaralar (6, 8, 9, 23) kaldırılan ekranlardır. Numaralar kaydırılmadı: kaydırılsaydı kayıtlı yetkiler
    // ve dosyalar başka ekrana geçerdi.
    // Kendi menüsü olmayan kayıtlar da dosyalar.dat'ta durur; ekran numaralarıyla karışmasın diye 30'dan başlar
    public static final int IZIN_KAYDI = 30;                 // Personel ve İzin ekranındaki izinler
    public static final int BURO_BILGISI = 31;               // Makbuz ve belgelerde yazan büro adı, adresi, IBAN'ı (tek kayıt)
    public static final int YEDEK_EKRANI = 25;               // Yalnız Kurucu Avukat ve tam yetkili kişiler açar
    public static final int MESAJ_EKRANI = 24;               // Herkese açıktır, menüde GENEL grubunda durur
    public static final String[] GRUPLAR = { "GENEL", "DOSYA İŞLEMLERİ", "BÜRO", "FİNANS", "SİSTEM" };
    // Her menü başlığının altındaki ekranların numaraları, menüdeki sırasıyla
    public static final int[][] GRUP_EKRANLARI = { { 1, 2, 3, MESAJ_EKRANI }, { 4, 5, 7, 17, 18, 19, 20 }, { 10, 11, 12 },
        { 13, 14, 15, 16 }, { 21, 22, YEDEK_EKRANI } };

    // Rol varsayılan yetkileri [varsayım: kullanıcı tarafından henüz belirlenmedi, Kurucu Avukat değiştirebilir]
    public static final String AVUKAT_VARSAYILAN = "1,2,3,4,5,7,10,11,12,13,14,15,16,17,18,19,20";
    public static final String PERSONEL_VARSAYILAN = "1,2,3,10,11,14,15";

    public static final long EN_BUYUK_DOSYA = 10L * 1024 * 1024; // Yüklenen belge en çok 10 MB
    public static final long EN_BUYUK_EK = 100L * 1024 * 1024;     // Görev eki en çok 100 MB [varsayım]
    // Açılınca program gibi çalışabilen dosya türleri: eklenebilir, ama açmadan önce kullanıcı uyarılır
    public static final String[] CALISTIRILABILIR = { ".exe", ".bat", ".cmd", ".com", ".msi", ".scr", ".pif", ".ps1",
        ".vbs", ".vbe", ".js", ".jse", ".wsf", ".hta", ".jar", ".lnk", ".reg", ".cpl", ".msc", ".url" };

    // Alarm seçenekleri. Son seçenekte ("Diğer") süreyi kullanıcı yazar, bu yüzden dakika karşılığı yoktur.
    public static final String[] ALARM_ADLARI = { "Alarm Kapalı", "Tam Saatinde", "15 Dakika Önce", "1 Saat Önce",
        "1 Gün Önce", "Diğer (kendim gireyim)" };
    public static final int[] ALARM_DAKIKALARI = { -1, 0, 15, 60, 1440 };
    public static final int ALARM_DIGER = 5;                       // "Diğer" seçeneğinin sırası
    public static final String[] ALARM_BIRIMLERI = { "Dakika", "Saat", "Gün" };
    public static final int[] BIRIM_DAKIKALARI = { 1, 60, 1440 };
    // Görev seçenekleri. Önem dereceleri en önemliden başlar; sıralama bu sıraya göredir.
    public static final String[] ONEM_DERECELERI = { "Acil", "Yüksek", "Normal", "Düşük" };
    public static final String[] YINELEME = { "Yinelenmez", "Her gün", "Hafta içi her gün", "Her hafta", "Her ay", "Her yıl" };
    // Görevler ekranındaki sıralama ölçütleri ve her ölçütün iki yönü (önce ilk yön kullanılır)
    public static final String[] SIRALAMA = { "Son tarih", "Önem derecesi", "Alfabetik", "Oluşturma tarihi", "Atayan kişi", "Sorumlu kişi",
        "En son yapılan" };
    public static final int EN_SON_YAPILAN = 6;                    // Yukarıdaki dizide "En son yapılan" ölçütünün sırası
    public static final String[][] SIRALAMA_YONLERI = { { "Yakın önce", "Uzak önce" }, { "Acil önce", "Düşük önce" },
        { "A - Z", "Z - A" }, { "Yeni önce", "Eski önce" }, { "A - Z", "Z - A" }, { "A - Z", "Z - A" }, { "Yeni önce", "Eski önce" } };
    public static final int EN_UZUN_MESAJ = 2000;                  // Bir mesaj en çok 2000 karakter [varsayım]
    private static final DateTimeFormatter MESAJ_ZAMANI = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss.SSS");
    public static final int EN_UZUN_ALARM = 365 * 1440;            // En çok 365 gün önce [varsayım]
    public static final String[] AYLAR = { "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz",
            "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık" };

    // Tarih biçimi: gg.aa.yyyy. STRICT: 31.02.2026 gibi olmayan tarihler hata verir.
    public static final DateTimeFormatter TARIH_BICIMI =
            DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter ZAMAN_BICIMI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");   // Dosyadaki zaman
    public static final DateTimeFormatter SAAT_BICIMI = DateTimeFormatter.ofPattern("HH:mm");

    // ---------------- Bellekteki listeler ----------------
    public static ArrayList<Kullanici> kullanicilar = new ArrayList<>();
    public static ArrayList<AjandaKaydi> ajanda = new ArrayList<>();
    public static ArrayList<Gorev> gorevler = new ArrayList<>();
    public static ArrayList<Muvekkil> muvekkiller = new ArrayList<>();
    public static ArrayList<GenelKayit> kayitlar = new ArrayList<>();
    public static ArrayList<DosyaKaydi> dosyalar = new ArrayList<>();    // İcra, dava, haciz, makbuz... alanları belirlenmiş modüllerin kayıtları
    public static ArrayList<String[]> oranlar = new ArrayList<>();       // Faiz, harç ve tarife: { tür, geçerlilik başlangıcı, değer, kaynak }
    public static ArrayList<GorevListesi> listeler = new ArrayList<>();  // Görevler ekranının sol paneli (her kullanıcının kendi satırları)
    public static ArrayList<Mesaj> mesajlar = new ArrayList<>();         // Bütün kullanıcıların mesajları, gönderilme sırasıyla
    public static Gorev sonrakiTekrar;                                   // Son görev işleminde oluşan yineleme (oluşmadıysa null)
    private static long mesajDosyaBoyu = 0;                              // Dosya büyüdüyse yeni mesaj var demektir
    public static ArrayList<String> hataliDosyalar = new ArrayList<>(); // Açılışta okunamayan dosyalar

    public static Kullanici aktifKullanici;   // Şu an giriş yapmış kullanıcı
    private static int sonId = 0;             // Verilen en büyük kayıt numarası
    private static String sonOzet = "BASLANGIC"; // Denetim zincirinin son halkasının özeti
    private static FileChannel kilitKanali;      // Program açık kaldığı sürece açık tutulur; kapanırsa kilit de kalkar

    // ======================================================================
    //  DOSYA OKUMA
    // ======================================================================

    // Programın aynı kayıtlarla ikinci kez açılmasını önler. Her pencere dosyanın tamamını yeniden yazdığı için
    // iki pencere birbirinin kaydını silerdi. Kilidi işletim sistemi tutar: program çökse veya elektrik kesilse de
    // kendiliğinden kalkar, program.kilit dosyasının klasörde durması sorun olmaz.
    // Program açılabilirse "" döner, açılamazsa nedenini döndürür.
    public static String programiKilitle() {
        FileChannel kanal = null;
        try {
            Files.createDirectories(Paths.get(klasor));
            kanal = FileChannel.open(dosya("program.kilit"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (kanal.tryLock() != null) {
                kilitKanali = kanal;
                return "";
            }
            kanal.close();               // tryLock null döndü: kilit başka bir pencerede
        } catch (OverlappingFileLockException e) {
            kanalKapat(kanal);           // Kilit zaten bu programda
        } catch (Exception e) {
            kanalKapat(kanal);
            return "Kayıt klasörü açılamadı: " + e.getMessage();
        }
        return "LegalNexusPilot zaten açık.\nAçık olan pencereyi görev çubuğundan seçin.";
    }

    // Kilidi bırakır (testler kullanır; program kapanınca zaten kendiliğinden bırakılır)
    public static void kilidiBirak() {
        kanalKapat(kilitKanali);
        kilitKanali = null;
    }

    private static void kanalKapat(FileChannel kanal) {
        try {
            if (kanal != null) {
                kanal.close();
            }
        } catch (Exception e) {
            System.err.println("Kilit dosyası kapatılamadı: " + e.getMessage());
        }
    }

    // Veri klasöründeki bir dosyanın yolunu verir
    public static Path dosya(String ad) {
        return Paths.get(klasor, ad);
    }

    // Bir .dat dosyasını okur, her satırı alanlara ayırır. Dosya yoksa boş liste döner.
    private static ArrayList<String[]> oku(String ad) throws Exception {
        ArrayList<String[]> sonuc = new ArrayList<>();
        Path yol = dosya(ad);
        if (!Files.exists(yol)) {
            return sonuc;                         // İlk çalıştırmada dosya yoktur, bu bir hata değildir
        }
        for (String satir : Files.readAllLines(yol, StandardCharsets.UTF_8)) {
            if (satir.trim().isEmpty()) {
                continue;                          // Boş satırları atla
            }
            String[] alanlar = satir.split("\t", -1);
            for (int i = 0; i < alanlar.length; i++) {
                alanlar[i] = coz(alanlar[i]);
            }
            sonuc.add(alanlar);
        }
        return sonuc;
    }

    // Program açılırken bütün dosyaları okur.
    // Bir dosya bozuksa program çökmez; dosya "hatalı" listesine eklenir ve üzerine YAZILMAZ
    // (böylece mevcut veriler sessizce sıfırlanmaz).
    public static void tumunuYukle() {
        hataliDosyalar.clear();
        kullanicilar.clear();
        ajanda.clear();
        gorevler.clear();
        muvekkiller.clear();
        kayitlar.clear();
        dosyalar.clear();
        listeler.clear();
        sonId = 0;
        sonOzet = "BASLANGIC";

        try {
            Files.createDirectories(dosya("belgeler"));
        } catch (Exception e) {
            hataliDosyalar.add("veri klasörü");
        }

        try {
            for (String[] p : oku("kullanicilar.dat")) {
                Kullanici k = new Kullanici(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], p[6], p[7],
                        p[8].equals("1"));
                if (p.length > 9) {
                    k.setSifreTuzu(p[9]);   // Eski satırlarda bu alan yoktur; o zaman tuz kullanıcı adının kendisidir
                }
                kullanicilar.add(k);
            }
        } catch (Exception e) {
            dosyaHatasi("kullanicilar.dat", e);
        }

        try {
            for (String[] p : oku("ajanda.dat")) {
                LocalDate.parse(p[1]);   // Tarih ve saat bozuksa burada hata verir, dosya "hatalı" sayılır
                LocalTime.parse(p[2]);
                AjandaKaydi a = new AjandaKaydi(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8],
                        Integer.parseInt(p[9]), p[10].equals("1"));
                if (p.length > 13) {     // Eski sürümde kaydedilen satırlarda bu üç alan yoktur
                    a.setOlusturan(p[11]);
                    a.setKontrolListesi(p[12]);
                    a.setEkler(p[13]);
                }
                if (p.length > 16) {     // Önem ve yineleme özelliğinden önceki satırlarda bu üç alan yoktur
                    a.setOnem(p[14]);
                    a.setOlusturma(p[15]);
                    a.setYinele(p[16]);
                } else {
                    a.setOlusturma("");  // Ne zaman oluşturulduğu bilinmiyor
                }
                if (p.length > 17) {     // "Yapan" bilgisinden önceki satırlarda bu alan yoktur
                    a.setYapan(p[17]);
                }
                a.setAtama("");
                if (p.length > 19) {     // Atama ve yapılma zamanından önceki satırlarda bu iki alan yoktur
                    zamanYaz(p[18]);     // Biçimi bozuksa burada hata verir, dosya "hatalı" sayılır
                    zamanYaz(p[19]);
                    a.setAtama(p[18]);
                    a.setYapilma(p[19]);
                }
                ajanda.add(a);
            }
        } catch (Exception e) {
            dosyaHatasi("ajanda.dat", e);
        }

        try {
            for (String[] p : oku("gorevler.dat")) {
                LocalDate.parse(p[6]);
                LocalTime.parse(p[7]);
                Gorev g = new Gorev(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9]);
                if (p.length > 10) {
                    g.setEkler(p[10]);   // Dosya eki özelliğinden önce kaydedilen satırlarda bu alan yoktur
                }
                if (p.length > 15) {     // Önem, anımsatma ve yineleme özelliğinden önceki satırlarda bu beş alan yoktur
                    g.setOnem(p[11]);
                    g.setOlusturma(p[12]);
                    g.setAlarmDakika(Integer.parseInt(p[13]));
                    g.setAlarmCaldi(p[14].equals("1"));
                    g.setYinele(p[15]);
                } else {
                    g.setOlusturma("");  // Ne zaman oluşturulduğu bilinmiyor
                }
                if (p.length > 16) {     // "Yapan" bilgisinden önceki satırlarda bu alan yoktur
                    g.setYapan(p[16]);
                }
                g.setAtama("");
                if (p.length > 18) {     // Atama ve yapılma zamanından önceki satırlarda bu iki alan yoktur
                    zamanYaz(p[17]);
                    zamanYaz(p[18]);
                    g.setAtama(p[17]);
                    g.setYapilma(p[18]);
                }
                gorevler.add(g);
            }
        } catch (Exception e) {
            dosyaHatasi("gorevler.dat", e);
        }

        try {
            for (String[] p : oku("muvekkiller.dat")) {
                Muvekkil m = new Muvekkil(Integer.parseInt(p[0]), p[1], p[2], p[3], p[4], p[5], p[6]);
                for (int i = 0; i < Muvekkil.EK_ALANLAR.length && 7 + i < p.length; i++) {
                    m.ekYaz(Muvekkil.EK_ALANLAR[i], p[7 + i]);      // Eski satırlarda bu alanlar yoktur
                }
                muvekkiller.add(m);
            }
        } catch (Exception e) {
            dosyaHatasi("muvekkiller.dat", e);
        }

        try {
            for (String[] p : oku("kayitlar.dat")) {
                kayitlar.add(new GenelKayit(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], p[3],
                        Double.parseDouble(p[4]), p[5], p[6]));
            }
        } catch (Exception e) {
            dosyaHatasi("kayitlar.dat", e);
        }

        try {
            for (String[] p : oku("dosyalar.dat")) {
                dosyalar.add(DosyaKaydi.satirdan(p));
            }
        } catch (Exception e) {
            dosyaHatasi("dosyalar.dat", e);
        }

        oranlar.clear();
        try {
            for (String[] p : oku("oranlar.dat")) {
                LocalDate.parse(p[1]);
                if (!Hesap.oranKontrol(p[0], p[2]).isEmpty()) {
                    throw new Exception("oran okunamadı");
                }
                oranlar.add(new String[] { p[0], p[1], p[2], p[3] });
            }
        } catch (Exception e) {
            oranlar.clear();
            dosyaHatasi("oranlar.dat", e);
        }
        // Dosyada hiç satırı olmayan türlerde (ilk açılış veya sonradan eklenen tür) programla gelen oranlar kullanılır
        String dosyadakiTurler = "|";
        for (String[] o : oranlar) {
            dosyadakiTurler += o[0] + "|";
        }
        for (String[] o : Hesap.BASLANGIC_ORANLARI) {
            if (!dosyadakiTurler.contains("|" + o[0] + "|")) {
                oranlar.add(o.clone());
            }
        }

        try {
            for (String[] p : oku("listeler.dat")) {
                GorevListesi l = new GorevListesi(Integer.parseInt(p[0]), p[1], p[2], Integer.parseInt(p[3]), p[4], p[5]);
                l.gorevleriOku(p[6]);
                l.setSabit(p.length > 7 && p[7].equals("1"));   // Eski satırlarda bu alan yoktur
                listeler.add(l);
            }
        } catch (Exception e) {
            dosyaHatasi("listeler.dat", e);
        }
        silinenGorevleriListedenCikar();

        mesajlar.clear();
        mesajDosyaBoyu = 0;
        try {
            mesajlariOku();
        } catch (Exception e) {
            dosyaHatasi("mesajlar.dat", e);
        }

        try {
            ArrayList<String[]> denetim = oku("denetim.dat");
            if (denetim.size() > 0) {
                sonOzet = denetim.get(denetim.size() - 1)[5]; // Zincire son satırdan devam edilir
            }
            eskiZamanlariBul(denetim);
        } catch (Exception e) {
            dosyaHatasi("denetim.dat", e);
        }

        // En büyük kayıt numarasını bul; yeni kayıtlar bundan sonra numaralansın
        for (Kullanici k : kullanicilar) { sonId = Math.max(sonId, k.getId()); }
        for (AjandaKaydi a : ajanda) { sonId = Math.max(sonId, a.getId()); }
        for (Gorev g : gorevler) { sonId = Math.max(sonId, g.getId()); }
        for (Muvekkil m : muvekkiller) { sonId = Math.max(sonId, m.getId()); }
        for (GenelKayit k : kayitlar) { sonId = Math.max(sonId, k.getId()); }
        for (DosyaKaydi k : dosyalar) { sonId = Math.max(sonId, k.enBuyukNumara()); }    // Silinmiş kayda verilen bağ da sayılır
        for (GorevListesi l : listeler) { sonId = Math.max(sonId, l.getId()); }
        eskiKayitlariTasi();
    }

    // Alanları sonradan belirlenen ekranlara (icra, dava, makbuz...) eski taslak formla girilmiş kayıtlar yeni düzene taşınır.
    // Önce yeni dosya yazılır, sonra eskisinden çıkarılır; arada program kapanırsa kayıt kaybolmaz.
    private static void eskiKayitlariTasi() {
        ArrayList<GenelKayit> tasinanlar = new ArrayList<>();
        for (GenelKayit g : kayitlar) {
            if (!Alanlar.varMi(g.getModulNo())) {
                continue;
            }
            tasinanlar.add(g);
            boolean zatenVar = false;
            for (DosyaKaydi d : dosyalar) {
                if (d.getId() == g.getId()) {
                    zatenVar = true;
                }
            }
            if (!zatenVar) {
                dosyalar.add(Alanlar.eskidenCevir(g));
            }
        }
        if (tasinanlar.isEmpty() || hataliDosyalar.contains("kayitlar.dat") || !dosyalariKaydet()) {
            return;
        }
        kayitlar.removeAll(tasinanlar);
        kayitlariKaydet();
    }

    // Okuma hatasını kaydeder ve kullanıcıya bildirir
    private static void dosyaHatasi(String ad, Exception e) {
        hataliDosyalar.add(ad);
        mesaj(ad + " dosyası okunamadı (" + e.getClass().getSimpleName() + ").\n"
                + "Veri kaybını önlemek için bu dosyanın üzerine yazılmayacak.\n"
                + "Veri klasöründeki .bak yedeğini kontrol edin.", true);
    }

    // ======================================================================
    //  DOSYAYA YAZMA
    // ======================================================================

    // Satırları dosyaya güvenli şekilde yazar:
    // 1) önce .tmp dosyasına yazılır, 2) eski dosya .bak olarak yedeklenir, 3) .tmp asıl dosyanın yerine taşınır.
    // Yazma yarıda kesilirse eski dosya bozulmamış olur.
    private static boolean dosyayaYaz(String ad, ArrayList<String> satirlar) {
        if (hataliDosyalar.contains(ad)) {
            mesaj(ad + " açılışta okunamadığı için üzerine yazılmadı.\nÖnce dosyayı kontrol edin.", true);
            return false;
        }
        try {
            Files.createDirectories(Paths.get(klasor));
            Path hedef = dosya(ad);
            Path gecici = dosya(ad + ".tmp");
            Files.write(gecici, satirlar, StandardCharsets.UTF_8);
            if (Files.exists(hedef)) {
                Files.copy(hedef, dosya(ad + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(gecici, hedef, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (Exception e) {
            mesaj("Kayıt dosyaya yazılamadı: " + e.getMessage(), true);
            return false;
        }
    }

    // Her liste için kaydetme metodu: nesneleri satıra çevirip dosyaya yazar
    public static boolean kullanicilariKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (Kullanici k : kullanicilar) { satirlar.add(k.satir()); }
        return dosyayaYaz("kullanicilar.dat", satirlar);
    }

    public static boolean ajandayiKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (AjandaKaydi a : ajanda) { satirlar.add(a.satir()); }
        return dosyayaYaz("ajanda.dat", satirlar);
    }

    public static boolean gorevleriKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (Gorev g : gorevler) { satirlar.add(g.satir()); }
        return dosyayaYaz("gorevler.dat", satirlar);
    }

    public static boolean muvekkilleriKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (Muvekkil m : muvekkiller) { satirlar.add(m.satir()); }
        return dosyayaYaz("muvekkiller.dat", satirlar);
    }

    public static boolean kayitlariKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (GenelKayit k : kayitlar) { satirlar.add(k.satir()); }
        return dosyayaYaz("kayitlar.dat", satirlar);
    }

    public static boolean dosyalariKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (DosyaKaydi k : dosyalar) { satirlar.add(k.satir()); }
        return dosyayaYaz("dosyalar.dat", satirlar);
    }

    public static boolean oranlariKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (String[] o : oranlar) { satirlar.add(birlestir(o)); }
        return dosyayaYaz("oranlar.dat", satirlar);
    }

    public static boolean listeleriKaydet() {
        ArrayList<String> satirlar = new ArrayList<>();
        for (GorevListesi l : listeler) { satirlar.add(l.satir()); }
        return dosyayaYaz("listeler.dat", satirlar);
    }

    // ---------------- Mesajlar ----------------
    // mesajlar.dat dosyasının yalnızca SONUNA satır eklenir. Böylece yazma sırasında
    // eski mesajlar silinmez. Satır türleri: "M" = mesaj, "O" = "okuyan, karşı tarafın şu ana kadarki mesajlarını okudu".

    // Dosyayı baştan okuyup listeyi yeniler
    private static void mesajlariOku() throws Exception {
        ArrayList<Mesaj> yeni = new ArrayList<>();
        long boy = Files.exists(dosya("mesajlar.dat")) ? Files.size(dosya("mesajlar.dat")) : 0;
        for (String[] p : oku("mesajlar.dat")) {
            if (p[0].equals("M")) {
                LocalDateTime.parse(p[3], MESAJ_ZAMANI);        // Zaman bozuksa burada hata verir
                yeni.add(new Mesaj(p[1], p[2], p[3], p[4], p[5].equals("1")));
            } else if (p[0].equals("O")) {
                for (Mesaj m : yeni) {
                    if (m.getAlici().equals(p[1]) && m.getGonderen().equals(p[2]) && m.getZaman().compareTo(p[3]) <= 0) {
                        m.setOkundu(true);
                    }
                }
            }
        }
        mesajlar = yeni;
        mesajDosyaBoyu = boy;
    }

    // Başka bir pencereden mesaj geldiyse listeyi yeniler. Değişiklik varsa true döner.
    public static boolean mesajlariYenile() {
        try {
            if (hataliDosyalar.contains("mesajlar.dat") || !Files.exists(dosya("mesajlar.dat"))
                    || Files.size(dosya("mesajlar.dat")) == mesajDosyaBoyu) {
                return false;
            }
            mesajlariOku();
            return true;
        } catch (Exception e) {
            return false;            // Diğer pencere tam o anda yazıyor olabilir; birazdan yeniden denenir
        }
    }

    // Satırları mesaj dosyasının sonuna ekler, sonra dosyayı yeniden okur
    private static boolean mesajSatiriEkle(ArrayList<String> satirlar) {
        if (hataliDosyalar.contains("mesajlar.dat")) {
            mesaj("mesajlar.dat açılışta okunamadığı için üzerine yazılmadı.\nÖnce dosyayı kontrol edin.", true);
            return false;
        }
        try {
            Files.createDirectories(Paths.get(klasor));
            Files.write(dosya("mesajlar.dat"), satirlar, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            mesajlariOku();
            return true;
        } catch (Exception e) {
            mesaj("Mesaj dosyaya yazılamadı: " + e.getMessage(), true);
            return false;
        }
    }

    // Aynı metni bir veya birden çok kişiye gönderir. Başarılıysa "" döner.
    public static String mesajGonder(ArrayList<String> alicilar, String metin, boolean toplu) {
        String yazi = metin.trim();
        if (yazi.isEmpty()) {
            return "Mesaj boş bırakılamaz.";
        }
        if (yazi.length() > EN_UZUN_MESAJ) {
            return "Mesaj en çok " + EN_UZUN_MESAJ + " karakter olabilir (yazdığınız: " + yazi.length() + ").";
        }
        if (alicilar.isEmpty()) {
            return "En az bir alıcı seçin.";
        }
        String ben = aktifKullanici.getKullaniciAdi();
        String zaman = LocalDateTime.now().format(MESAJ_ZAMANI);
        ArrayList<String> satirlar = new ArrayList<>();
        for (String alici : alicilar) {
            Kullanici k = kullaniciBul(alici);
            if (k == null || !k.isAktif() || alici.equals(ben)) {
                return kisiAdi(alici) + " adlı kişiye mesaj gönderilemez (hesap pasif veya silinmiş).";
            }
            satirlar.add(new Mesaj(ben, alici, zaman, yazi, toplu).satir());
        }
        return mesajSatiriEkle(satirlar) ? "" : "Mesaj gönderilemedi.";
    }

    // Giriş yapan kullanıcı ile karşı taraf arasındaki mesajlar, eskiden yeniye
    public static ArrayList<Mesaj> sohbet(String karsi) {
        String ben = aktifKullanici.getKullaniciAdi();
        ArrayList<Mesaj> sonuc = new ArrayList<>();
        for (Mesaj m : mesajlar) {
            if (m.getGonderen().equals(ben) && m.getAlici().equals(karsi)
                    || m.getGonderen().equals(karsi) && m.getAlici().equals(ben)) {
                sonuc.add(m);
            }
        }
        return sonuc;
    }

    // Bana gelen okunmamış mesaj sayısı. karsi "" ise herkesten gelenler.
    public static int okunmamisMesaj(String karsi) {
        int sayac = 0;
        for (Mesaj m : mesajlar) {
            if (!m.isOkundu() && m.getAlici().equals(aktifKullanici.getKullaniciAdi())
                    && (karsi.isEmpty() || m.getGonderen().equals(karsi))) {
                sayac++;
            }
        }
        return sayac;
    }

    // Karşı tarafın bana yazdığı, şu ana kadar listelenmiş mesajları okundu yapar
    public static void mesajlariOkunduYap(String karsi) {
        String sonZaman = "";
        for (Mesaj m : sohbet(karsi)) {
            if (m.getGonderen().equals(karsi) && !m.isOkundu()) {
                sonZaman = m.getZaman();
            }
        }
        if (!sonZaman.isEmpty()) {
            ArrayList<String> satirlar = new ArrayList<>();
            satirlar.add(birlestir(new String[] { "O", aktifKullanici.getKullaniciAdi(), karsi, sonZaman }));
            mesajSatiriEkle(satirlar);
        }
    }

    // Sol taraftaki kişi listesi: en son yazışılan en üstte; hiç yazışılmamış aktif kullanıcılar ada göre altta.
    // Pasif veya silinmiş kişiler yalnızca eski yazışma varsa görünür.
    public static ArrayList<String> sohbetKisileri() {
        String ben = aktifKullanici.getKullaniciAdi();
        ArrayList<String> kisiler = new ArrayList<>();
        for (int i = mesajlar.size() - 1; i >= 0; i--) {
            Mesaj m = mesajlar.get(i);
            String karsi = m.getGonderen().equals(ben) ? m.getAlici() : m.getGonderen();
            if ((m.getGonderen().equals(ben) || m.getAlici().equals(ben)) && !kisiler.contains(karsi)) {
                kisiler.add(karsi);
            }
        }
        for (String ad : mesajAlicilari()) {
            if (!kisiler.contains(ad)) {
                kisiler.add(ad);
            }
        }
        return kisiler;
    }

    // Mesaj gönderilebilecek kişiler: giriş yapan dışındaki aktif kullanıcılar, ad soyada göre sıralı
    public static ArrayList<String> mesajAlicilari() {
        Collator alfabe = Collator.getInstance(TURKCE);
        ArrayList<String> sonuc = new ArrayList<>();
        for (Kullanici k : kullanicilar) {
            if (k.isAktif() && k != aktifKullanici) {
                int yer = 0;
                while (yer < sonuc.size() && alfabe.compare(kisiAdi(sonuc.get(yer)), k.getAdSoyad()) <= 0) {
                    yer++;
                }
                sonuc.add(yer, k.getKullaniciAdi());
            }
        }
        return sonuc;
    }

    // Kullanıcı adı değişince veya kullanıcı silinince dosya yeni adlarla baştan yazılır
    private static boolean mesajlariKaydet() {
        if (mesajlar.isEmpty()) {
            return true;
        }
        ArrayList<String> satirlar = new ArrayList<>();
        for (Mesaj m : mesajlar) {
            satirlar.add(m.satir());
            if (m.isOkundu()) {
                satirlar.add(birlestir(new String[] { "O", m.getAlici(), m.getGonderen(), m.getZaman() }));
            }
        }
        if (!dosyayaYaz("mesajlar.dat", satirlar)) {
            return false;
        }
        try {
            mesajDosyaBoyu = Files.size(dosya("mesajlar.dat"));
        } catch (Exception e) {
            mesajDosyaBoyu = 0;       // Boy okunamadıysa liste bir sonraki denetimde yenilenir
        }
        return true;
    }

    // Alanları TAB ile birleştirip tek satır yapar
    public static String birlestir(String[] alanlar) {
        String sonuc = "";
        for (int i = 0; i < alanlar.length; i++) {
            if (i > 0) {
                sonuc += "\t";
            }
            sonuc += kodla(alanlar[i]);
        }
        return sonuc;
    }

    // Metindeki TAB, yeni satır ve ters eğik çizgiyi kaçış karakterine çevirir.
    // Böylece kullanıcı açıklamaya birden fazla satır yazsa da kayıt tek satırda kalır.
    public static String kodla(String metin) {
        if (metin == null) {
            return "";
        }
        return metin.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n");
    }

    // kodla() işleminin tersini yapar
    public static String coz(String metin) {
        String sonuc = "";
        for (int i = 0; i < metin.length(); i++) {
            char c = metin.charAt(i);
            if (c == '\\' && i + 1 < metin.length()) {
                i++;
                char sonraki = metin.charAt(i);
                if (sonraki == 'n') {
                    sonuc += "\n";
                } else if (sonraki == 't') {
                    sonuc += "\t";
                } else {
                    sonuc += sonraki;
                }
            } else {
                sonuc += c;
            }
        }
        return sonuc;
    }

    // ======================================================================
    //  DENETİM KAYDI (değiştirilemez işlem geçmişi)
    // ======================================================================

    // Her işlem denetim.dat dosyasının SONUNA eklenir; uygulamada silme/düzenleme yoktur.
    // Her satır, bir önceki satırın özetini (hash) içerir. Dosya dışarıdan değiştirilirse
    // zincir bozulur; denetimZinciriKontrol() bunu bulur. (Engellemez. Sonuç ekranda gösterilmez, testlerde kullanılır.)
    public static void denetimEkle(String islem, String ayrinti) {
        String zaman = LocalDateTime.now().withNano(0).toString().replace("T", " ");
        String kim = (aktifKullanici == null) ? "-" : aktifKullanici.getKullaniciAdi();
        String yeniOzet = ozet(sonOzet + "|" + zaman + "|" + kim + "|" + islem + "|" + ayrinti);
        ArrayList<String> satir = new ArrayList<>();
        satir.add(birlestir(new String[] { zaman, kim, islem, ayrinti, sonOzet, yeniOzet }));
        try {
            Files.createDirectories(Paths.get(klasor));
            Files.write(dosya("denetim.dat"), satir, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            sonOzet = yeniOzet;
        } catch (Exception e) {
            mesaj("Denetim kaydı yazılamadı: " + e.getMessage(), true);
        }
    }

    // ---------------- Tema tercihi ----------------
    // tema.dat: her satırda "kullanıcı no <TAB> 1 (koyu) veya 0 (açık)". 0 numaralı satır giriş ekranı içindir.
    // Yalnızca görünüm tercihidir; okunamaz veya yazılamazsa açık tema kullanılır, kullanıcıya hata gösterilmez.
    public static boolean temaOku(int kullaniciNo) {
        try {
            for (String[] p : oku("tema.dat")) {
                if (p.length > 1 && p[0].equals("" + kullaniciNo)) {
                    return p[1].equals("1");
                }
            }
        } catch (Exception e) {
            System.out.println("Tema tercihi okunamadı: " + e.getMessage());
        }
        return false;
    }

    // Kullanıcının tercihini ve giriş ekranının temasını yazar; diğer kullanıcıların satırları korunur
    public static void temaYaz(int kullaniciNo, boolean koyu) {
        ArrayList<String> satirlar = new ArrayList<>();
        try {
            for (String[] p : oku("tema.dat")) {
                if (p.length > 1 && !p[0].equals("" + kullaniciNo) && !p[0].equals("0")) {
                    satirlar.add(p[0] + "\t" + p[1]);
                }
            }
            satirlar.add(kullaniciNo + "\t" + (koyu ? "1" : "0"));
            satirlar.add("0\t" + (koyu ? "1" : "0"));
            Files.write(dosya("tema.dat"), satirlar, StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.out.println("Tema tercihi kaydedilemedi: " + e.getMessage());
        }
    }

    // Denetim kayıtlarını okur (Denetim Kaydı ekranı için)
    public static ArrayList<String[]> denetimOku() {
        try {
            return oku("denetim.dat");
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    // Zinciri baştan sona kontrol eder.
    // Dönüş: 0 = zincir sağlam, -1 = dosya okunamadı, diğer sayı = ilk bozuk satırın numarası
    public static int denetimZinciriKontrol() {
        ArrayList<String[]> satirlar;
        try {
            satirlar = oku("denetim.dat");
        } catch (Exception e) {
            return -1;
        }
        String onceki = "BASLANGIC";
        for (int i = 0; i < satirlar.size(); i++) {
            String[] p = satirlar.get(i);
            if (p.length < 6 || !p[4].equals(onceki)) {
                return i + 1;
            }
            String hesaplanan = ozet(onceki + "|" + p[0] + "|" + p[1] + "|" + p[2] + "|" + p[3]);
            if (!hesaplanan.equals(p[5])) {
                return i + 1;
            }
            onceki = p[5];
        }
        return 0;
    }

    // SHA-256 özeti üretir (şifreler ve denetim zinciri için). Sonuç 64 karakterlik onaltılık metindir.
    public static String ozet(String metin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] baytlar = md.digest(metin.getBytes(StandardCharsets.UTF_8));
            String sonuc = "";
            for (byte b : baytlar) {
                sonuc += String.format("%02x", b);
            }
            return sonuc;
        } catch (Exception e) {
            return "";
        }
    }

    // ======================================================================
    //  YARDIMCI METOTLAR
    // ======================================================================

    // Yeni kayıt için benzersiz numara üretir
    public static int yeniId() {
        sonId++;
        return sonId;
    }

    // Otomatik iş emri numarası: IE-YIL-SIRA (örnek IE-2026-0007) [biçim varsayımdır]
    // O yıl verilmiş en büyük sıra numarası bulunur ve 1 artırılır. Denetim kaydına da bakılır;
    // böylece silinen bir görevin numarası sonradan başka göreve verilmez.
    public static String yeniIsEmriNo() {
        int yil = LocalDate.now().getYear();
        String onEk = "IE-" + yil + "-";
        int enBuyuk = 0;
        ArrayList<String> numaralar = new ArrayList<>();
        for (Gorev g : gorevler) {
            numaralar.add(g.getIsEmriNo());
        }
        for (String[] d : denetimOku()) {
            if (d.length > 3) {
                numaralar.add(d[3].split(" ")[0]);      // Görev işlemlerinde ayrıntı iş emri numarasıyla başlar
            }
        }
        for (String no : numaralar) {
            if (no.startsWith(onEk)) {
                try {
                    int sira = Integer.parseInt(no.substring(onEk.length()));
                    enBuyuk = Math.max(enBuyuk, sira);
                } catch (NumberFormatException e) {
                    // Biçimi bozuk numara sayılmaz
                }
            }
        }
        return onEk + String.format("%04d", enBuyuk + 1);
    }

    // "12.12.2026" metnini tarihe çevirir; hatalıysa hata fırlatır (çağıran try-catch ile yakalar)
    public static LocalDate tarihOku(String metin) {
        return LocalDate.parse(metin.trim(), TARIH_BICIMI);
    }

    // "2026-12-12" -> "12.12.2026"
    public static String tarihYaz(String iso) {
        return LocalDate.parse(iso).format(TARIH_BICIMI);
    }

    // Boş tarihi de kabul eder: "" -> ""
    public static String tarihYazBos(String iso) {
        return iso.isEmpty() ? "" : tarihYaz(iso);
    }

    // Şu an, kayıtlara yazılan biçimde: "2026-12-13 14:05:30". Saniye, aynı dakikada yapılan işleri sıralamak içindir.
    public static String simdi() {
        return LocalDateTime.now().format(ZAMAN_BICIMI);
    }

    // "2026-12-13 14:05:30" -> "13.12.2026 14:05"; saniyesi kaydedilmemiş eski zamanı da okur, zaman bilinmiyorsa "" döner
    public static String zamanYaz(String zaman) {
        if (zaman.isEmpty()) {
            return "";
        }
        LocalDateTime z = LocalDateTime.parse(zaman.length() == 16 ? zaman + ":00" : zaman, ZAMAN_BICIMI);
        return z.format(TARIH_BICIMI) + " " + z.format(SAAT_BICIMI);
    }

    // Görevin sorumluya verildiği an. Saati kaydedilmemiş eski görevlerde yalnızca oluşturulduğu gün yazar.
    public static String atamaYaz(Gorev g) {
        if (g.getAtama().isEmpty() && !g.getOlusturma().isEmpty()) {
            return tarihYaz(g.getOlusturma());
        }
        return zamanYaz(g.getAtama());
    }

    // Atama ve yapılma zamanı saklanmaya başlamadan önceki görevlerin zamanını denetim kaydından bulur.
    // Orada da yoksa alan boş kalır; tahmini zaman yazılmaz.
    private static void eskiZamanlariBul(ArrayList<String[]> denetim) {
        for (Gorev g : tumGorevler()) {
            // Zaman hiç yoksa (0 karakter) aranır; saniyesiz yazılmışsa (16 karakter) aynı dakikadaki satırdan saniyesi alınır
            String atama = g.getAtama();
            String yapilma = g.getYapilma();
            boolean atamaEksik = atama.length() < 19;
            boolean yapilmaEksik = yapilma.length() < 19 && !g.getDurum().equals("Aktif");
            boolean yapilmadiMi = g.getDurum().equals("Tamamlanmadı");
            if (!atamaEksik && !yapilmaEksik) {
                continue;
            }
            for (String[] d : denetim) {          // Baştan sona gidildiği için en son yapılan işlemin zamanı kalır
                if (!d[3].startsWith(g.getIsEmriNo() + " ")) {
                    continue;
                }
                String zaman = d[0].length() == 16 ? d[0] + ":00" : d[0];     // Saniyesi 00 olan satır kısa yazılır
                if (atamaEksik && zaman.startsWith(atama) && (d[2].equals("Görev oluşturuldu") || d[2].equals("Ajanda kaydı eklendi")
                        || (d[2].equals("Görev güncellendi") && d[3].contains("sorumlu (")))) {
                    g.setAtama(zaman);
                }
                boolean yapildi = (d[2].equals("Görev: Yapıldı") || d[2].equals("Görev: Tamamlandı Bildir")) && d[3].contains("(Aktif -> ");
                yapildi = yapildi || d[2].equals("Ajanda: Yapıldı");
                if (yapilmadiMi) {
                    yapildi = d[3].contains("-> Tamamlanmadı)");
                }
                if (yapilmaEksik && zaman.startsWith(yapilma) && yapildi) {
                    g.setYapilma(zaman);
                }
            }
        }
    }

    // "9:30" veya "09:30" -> "09:30"; hatalıysa hata fırlatır
    public static String saatOku(String metin) {
        String s = metin.trim();
        if (s.length() == 4) {
            s = "0" + s;    // 9:30 yazıldıysa başına 0 ekle
        }
        return LocalTime.parse(s, SAAT_BICIMI).format(SAAT_BICIMI);
    }

    // Bugünden verilen tarihe kaç gün var? (geçmiş tarih için eksi sayı)
    public static int kalanGun(String iso) {
        return (int) ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso));
    }

    // Türkçe kurallarına göre küçük harfe çevirir (İ -> i, I -> ı)
    public static String kucuk(String metin) {
        return metin.toLowerCase(TURKCE);
    }

    // Tutarı "1.250,50 TL" biçiminde yazar
    public static String para(double tutar) {
        return String.format(TURKCE, "%,.2f TL", tutar);
    }

    // "1.250,50", "1250,5" veya "1.250,50 TL" yazısını sayıya çevirir. Okunamazsa NaN (sayı değil) döner.
    public static double paraOku(String metin) {
        String temiz = metin.replace("TL", "").replace(" ", "").replace("\u00a0", "");
        if (temiz.contains(",")) {
            if (!temiz.matches("-?(\\d+|\\d{1,3}(\\.\\d{3})+),\\d+")) {
                return Double.NaN;                    // "1,250.50" gibi karışık yazımlar yanlış okunmasın
            }
            temiz = temiz.replace(".", "").replace(",", ".");
        } else if (temiz.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            temiz = temiz.replace(".", "");           // "1.250" Türkçede bin iki yüz elli demektir
        }
        if (!temiz.matches("-?\\d+(\\.\\d+)?")) {
            return Double.NaN;
        }
        return Double.parseDouble(temiz);
    }

    // Sayıyı dosyada saklanacak biçime çevirir: 1250.5 -> "1250.5" (büyük sayılarda "1.0E8" yazılmaz)
    public static String sayiYaz(double sayi) {
        return BigDecimal.valueOf(sayi).stripTrailingZeros().toPlainString();
    }

    // Numarası verilen müvekkil ("#12"); yoksa null
    public static Muvekkil muvekkilBul(String bag) {
        for (Muvekkil m : muvekkiller) {
            if (bag.equals("#" + m.getId())) {
                return m;
            }
        }
        return null;
    }

    // Numarası verilen dosya kaydı ("#12"); yoksa null
    public static DosyaKaydi dosyaBul(String bag) {
        for (DosyaKaydi k : dosyalar) {
            if (bag.equals("#" + k.getId())) {
                return k;
            }
        }
        return null;
    }

    // Kaydın ait olduğu ekranın adı (denetim kaydı ve pencere başlığı için)
    public static String modulAdi(int no) {
        if (no == IZIN_KAYDI) {
            return "Personel İzni";
        }
        return no == BURO_BILGISI ? "Büro Bilgileri" : EKRANLAR[no];
    }

    // Büronun adı, adresi ve hesap bilgileri; henüz girilmediyse bütün alanları boş bir kayıt döner
    public static DosyaKaydi buroBilgisi() {
        ArrayList<DosyaKaydi> liste = modulKayitlari(BURO_BILGISI);
        return liste.isEmpty() ? new DosyaKaydi(0, BURO_BILGISI, "", "") : liste.get(0);
    }

    // Bir modülün kayıtları
    public static ArrayList<DosyaKaydi> modulKayitlari(int modulNo) {
        ArrayList<DosyaKaydi> sonuc = new ArrayList<>();
        for (DosyaKaydi k : dosyalar) {
            if (k.getModulNo() == modulNo) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    // Ekranın hangi gruba ait olduğunu bulur (üst bardaki küçük başlık için)
    public static String grupAdi(int ekranNo) {
        for (int i = 0; i < GRUPLAR.length; i++) {
            if (grupEkranlari(i).contains(ekranNo)) {
                return GRUPLAR[i];
            }
        }
        return "";
    }

    // Bir menü grubundaki ekranların numaraları, menüdeki sırasıyla
    public static ArrayList<Integer> grupEkranlari(int grup) {
        ArrayList<Integer> sonuc = new ArrayList<>();
        for (int no : GRUP_EKRANLARI[grup]) {
            sonuc.add(no);
        }
        return sonuc;
    }

    // Bu numarada kullanılan bir ekran var mı? (kaldırılan ekranların adı boştur)
    public static boolean ekranVarMi(int no) {
        return no > 0 && no < EKRANLAR.length && !EKRANLAR[no].isEmpty();
    }

    // Kullanıcı adına göre kullanıcıyı bulur (bulunamazsa null)
    public static Kullanici kullaniciBul(String kullaniciAdi) {
        for (Kullanici k : kullanicilar) {
            if (k.getKullaniciAdi().equals(kullaniciAdi)) {
                return k;
            }
        }
        return null;
    }

    // Kullanıcı adının yanında ad soyadı da gösterir
    public static String kisiAdi(String kullaniciAdi) {
        Kullanici k = kullaniciBul(kullaniciAdi);
        return (k == null) ? kullaniciAdi : k.getAdSoyad();
    }

    // Bu ad başka bir kullanıcıda var mı? Büyük/küçük harf farkı sayılmaz ("Ali" ile "ali" aynıdır).
    // haric: düzenlenen kullanıcının kendisi (yeni kullanıcıda null)
    public static boolean kullaniciAdiVarMi(String kullaniciAdi, Kullanici haric) {
        for (Kullanici k : kullanicilar) {
            if (k != haric && k.getKullaniciAdi().equalsIgnoreCase(kullaniciAdi)) {
                return true;
            }
        }
        return false;
    }

    // Görev, ajanda ve genel kayıtlarda geçen kullanıcı adını yenisiyle değiştirir (dosyaya yazmaz)
    private static void kayitlardaAdDegistir(String eski, String yeni) {
        for (Gorev g : gorevler) {
            gorevdeAdDegistir(g, eski, yeni);
        }
        for (AjandaKaydi a : ajanda) {
            gorevdeAdDegistir(a, eski, yeni);
        }
        for (GenelKayit k : kayitlar) {
            if (k.getEkleyen().equals(eski)) {
                k.setEkleyen(yeni);
            }
        }
        for (DosyaKaydi k : dosyalar) {
            if (k.getEkleyen().equals(eski)) {
                k.setEkleyen(yeni);
            }
            if (k.oku("Sorumlu").equals(eski)) {
                k.yaz("Sorumlu", yeni);
            }
        }
        for (GorevListesi l : listeler) {
            if (l.getSahip().equals(eski)) {
                l.setSahip(yeni);
            }
        }
        for (Mesaj m : mesajlar) {
            if (m.getGonderen().equals(eski)) {
                m.setGonderen(yeni);
            }
            if (m.getAlici().equals(eski)) {
                m.setAlici(yeni);
            }
        }
    }

    // Kullanıcı adı değişince görevdeki eski adı da yenisiyle değiştirir.
    private static void gorevdeAdDegistir(Gorev g, String eski, String yeni) {
        if (g.getSorumlu().equals(eski)) {
            g.setSorumlu(yeni);
        }
        if (g.getOlusturan().equals(eski)) {
            g.setOlusturan(yeni);
        }
        if (g.getYapan().equals(eski)) {
            g.setYapan(yeni);
        }
    }

    // Kullanıcı adının geçtiği bütün dosyaları yazar. Kullanıcı listesi en son yazılır.
    private static boolean kullaniciDosyalariniYaz() {
        return gorevleriKaydet() && ajandayiKaydet() && kayitlariKaydet() && dosyalariKaydet() && listeleriKaydet()
                && mesajlariKaydet() && kullanicilariKaydet();
    }

    // Kullanıcı adını değiştirir; kişinin görevleri ve kayıtları yeni ada taşınır, şifresi aynı kalır.
    // Başarılıysa "" döner. Denetim kaydı değiştirilemez olduğu için eski satırlarda eski ad görünmeye devam eder.
    public static String kullaniciAdiDegistir(Kullanici k, String yeniAd) {
        String eskiAd = k.getKullaniciAdi();
        if (kullaniciAdiVarMi(yeniAd, k)) {
            return "\"" + yeniAd + "\" kullanıcı adı başka bir kullanıcıda var. Kayıt yapılmadı, lütfen farklı bir ad yazın.";
        }
        if (!hataliDosyalar.isEmpty()) {
            return "Okunamayan veri dosyası varken kullanıcı adı değiştirilemez.";
        }
        kayitlardaAdDegistir(eskiAd, yeniAd);
        k.setKullaniciAdi(yeniAd);
        if (!kullaniciDosyalariniYaz()) {
            kayitlardaAdDegistir(yeniAd, eskiAd);     // Yarım kalmasın: her şeyi eski ada döndür
            k.setKullaniciAdi(eskiAd);
            kullaniciDosyalariniYaz();
            return "Değişiklik dosyaya yazılamadı.";
        }
        denetimEkle("Kullanıcı adı değiştirildi", eskiAd + " -> " + yeniAd);
        return "";
    }

    // Kişinin sorumlu olduğu, henüz sonuçlanmamış görev ve ajanda kaydı sayısı
    public static int acikKayitSayisi(String kullaniciAdi) {
        int sayac = 0;
        for (Gorev g : tumGorevler()) {
            if (g.getSorumlu().equals(kullaniciAdi) && g.takvimdeGorunurMu()) {
                sayac++;
            }
        }
        return sayac;
    }

    // Kullanıcıyı siler. Açık işleri sahipsiz kalmasın diye silen kişiye devredilir. Başarılıysa "" döner.
    // Eski kayıtlarda adı "Ad Soyad (abc, silindi)" olarak kalır; böylece aynı kullanıcı adıyla
    // sonradan açılan başka bir hesap bu kişinin kayıtlarına sahip çıkmaz.
    public static String kullaniciSil(Kullanici k) {
        if (!aktifKullanici.tamYetkiliMi()) {
            return "Kullanıcı silme yetkisi yalnızca Kurucu Avukat'tadır.";
        }
        if (k.kurucuMu() || k == aktifKullanici) {
            return k.kurucuMu() ? "Kurucu Avukat hesabı silinemez." : "Kendi hesabınızı silemezsiniz.";
        }
        if (k.tamYetkiliMi() && !aktifKullanici.kurucuMu()) {
            return "Tam yetkili kullanıcıyı yalnızca Kurucu Avukat silebilir.";
        }
        if (!hataliDosyalar.isEmpty()) {
            return "Okunamayan veri dosyası varken kullanıcı silinemez.";
        }
        String ad = k.getKullaniciAdi();
        String devralan = aktifKullanici.getKullaniciAdi();
        int acik = acikKayitSayisi(ad);

        String silinenAd = k.getAdSoyad() + " (" + ad + ", silindi)";
        // Dosyaya yazılamazsa geri verebilmek için devredilenler ve eski atama zamanları saklanır
        ArrayList<Gorev> devredilenler = new ArrayList<>();
        ArrayList<String> eskiAtamalar = new ArrayList<>();
        ArrayList<DosyaKaydi> devredilenDosyalar = new ArrayList<>();
        for (Gorev g : tumGorevler()) {
            if (g.getSorumlu().equals(ad) && g.takvimdeGorunurMu()) {
                devredilenler.add(g);
                eskiAtamalar.add(g.getAtama());
                g.sorumluDegistir(devralan);
            }
        }
        for (DosyaKaydi d : dosyalar) {
            if (d.oku("Sorumlu").equals(ad)) {
                d.yaz("Sorumlu", devralan);            // Dosyaları da sahipsiz kalmaz
                devredilenDosyalar.add(d);
            }
        }
        kayitlardaAdDegistir(ad, silinenAd);

        // Kişisel klasör ve listeleri de silinir (görevlerin kendisi silinmez)
        ArrayList<GorevListesi> eskiListeler = new ArrayList<>(listeler);
        for (GorevListesi l : eskiListeler) {
            if (l.getSahip().equals(silinenAd)) {
                listeler.remove(l);
            }
        }

        int sira = kullanicilar.indexOf(k);
        kullanicilar.remove(k);
        if (!kullaniciDosyalariniYaz()) {
            listeler = eskiListeler;
            kullanicilar.add(sira, k);             // Dosyaya yazılamadıysa kullanıcı listede ve işleri üzerinde kalır
            kayitlardaAdDegistir(silinenAd, ad);
            for (int i = 0; i < devredilenler.size(); i++) {
                devredilenler.get(i).setSorumlu(ad);
                devredilenler.get(i).setAtama(eskiAtamalar.get(i));
            }
            for (DosyaKaydi d : devredilenDosyalar) {
                d.yaz("Sorumlu", ad);
            }
            kullaniciDosyalariniYaz();
            return "Değişiklik dosyaya yazılamadı, kullanıcı silinmedi.";
        }
        PersonelKurallari.hesapSilindi(k);
        denetimEkle("Kullanıcı silindi", ad + " (" + k.getRol() + "), devredilen açık kayıt: " + acik + " -> " + devralan);
        return "";
    }

    // Giriş kontrolü: kullanıcı varsa, aktifse ve şifre doğruysa kullanıcıyı döndürür
    public static Kullanici girisYap(String kullaniciAdi, String sifre) {
        Kullanici k = kullaniciBul(kullaniciAdi);
        if (k != null && k.isAktif() && k.sifreDogruMu(sifre)) {
            return k;
        }
        return null;
    }

    // Takvim, Görevler ekranı ve sayaçlarda kullanılan ortak liste: iş emirleri + bütün ajanda kayıtları.
    // Büro içinde herkes herkesin kaydını görür. Kopya oluşmaz, aynı nesneler listelenir.
    public static ArrayList<Gorev> tumGorevler() {
        ArrayList<Gorev> liste = new ArrayList<>(gorevler);
        liste.addAll(ajanda);
        return liste;
    }

    // Görev gecikmiş mi? (günü geçmiş ama hâlâ sonuçlanmamış)
    public static boolean gecikmisMi(Gorev g) {
        return g.takvimdeGorunurMu() && kalanGun(g.getTarih()) < 0;
    }

    // Takvim ekranındaki filtre: kayıt bütün ölçütlere uyuyor mu? Boş ("") veya null bırakılan ölçüte bakılmaz.
    // aranan: yazılan her kelime başlıkta, açıklamada, numarada veya kişi adlarında geçmelidir.
    // durum: "Aktif", "Onay Bekliyor" veya "Gecikmiş" (günü geçmiş açık kayıt). ilk ve son gün aralığa dahildir.
    public static boolean filtreyeUyar(Gorev g, String aranan, String atayan, String sorumlu, String durum,
                                       LocalDate ilk, LocalDate son) {
        String metin = kucuk(g.getBaslik() + " " + g.getAciklama() + " " + g.getIsEmriNo() + " "
                + kisiAdi(g.getOlusturan()) + " " + kisiAdi(g.getSorumlu())).replace('ı', 'i');
        // "ı" ile "i" aynı sayılır: Türkçe küçük harfte "IE-2026" -> "ıe-2026" olur, "ie-2026" yazan da bulabilsin
        for (String kelime : kucuk(aranan).replace('ı', 'i').trim().split(" +")) {
            if (!metin.contains(kelime)) {
                return false;
            }
        }
        if (!atayan.isEmpty() && !g.getOlusturan().equals(atayan)) {
            return false;
        }
        if (!sorumlu.isEmpty() && !g.getSorumlu().equals(sorumlu)) {
            return false;
        }
        if (durum.equals("Gecikmiş")) {
            if (!gecikmisMi(g)) {
                return false;
            }
        } else if (!durum.isEmpty() && !g.getDurum().equals(durum)) {
            return false;
        }
        LocalDate gun = LocalDate.parse(g.getTarih());
        return (ilk == null || !gun.isBefore(ilk)) && (son == null || !gun.isAfter(son));
    }

    // Giriş yapan kullanıcıyla ilgili görevler ve ajanda kayıtları.
    // banaMi: true ise sorumlusu o olan işler (kendine yazdıkları dahil), false ise onun başkalarına verdiği işler.
    // Böylece kişinin her işi bu ikisinden tam birinde bulunur.
    // kisi: karşı taraf (işi veren veya yapacak kişi); "" ise herkes. durum: "" ise hepsi, "Açık" ise sonuçlanmayanlar, "Gecikmiş" ise günü geçen açık işler.
    // Önce açık işler, sonra bitenler gelir; ikisi de kendi içinde tarih sırasındadır.
    public static ArrayList<Gorev> atamalar(boolean banaMi, String kisi, String durum) {
        String ben = aktifKullanici.getKullaniciAdi();
        ArrayList<Gorev> acik = new ArrayList<>();
        ArrayList<Gorev> biten = new ArrayList<>();
        for (Gorev g : tumGorevler()) {
            String benimTaraf = banaMi ? g.getSorumlu() : g.getOlusturan();
            String karsiTaraf = banaMi ? g.getOlusturan() : g.getSorumlu();
            if (!benimTaraf.equals(ben) || (!banaMi && karsiTaraf.equals(ben))) {
                continue;       // Beni ilgilendirmeyen iş; kendime yazdığım iş yalnız "Bana Atananlar"da sayılır
            }
            if (!kisi.isEmpty() && !karsiTaraf.equals(kisi)) {
                continue;
            }
            boolean durumUygun = durum.isEmpty() || g.getDurum().equals(durum)
                    || (durum.equals("Açık") && g.takvimdeGorunurMu()) || (durum.equals("Gecikmiş") && gecikmisMi(g));
            if (durumUygun) {
                if (g.takvimdeGorunurMu()) {
                    acik.add(g);
                } else {
                    biten.add(g);
                }
            }
        }
        gorevSirala(acik);
        gorevSirala(biten);
        acik.addAll(biten);
        return acik;
    }

    // Kullanıcı bu görevi onaylayabilir, reddedebilir, tamamlanmadı diye kapatabilir ve geri alabilir mi?
    // Yalnızca görevi oluşturan kişi ve Kurucu Avukat (veya onun tam yetki verdiği kişi) yapabilir.
    public static boolean sonuclandirabilirMi(Gorev g) {
        return aktifKullanici.tamYetkiliMi() || g.getOlusturan().equals(aktifKullanici.getKullaniciAdi());
    }

    // Görevin bilgilerini değiştirir; her kullanıcı yapabilir (kimin yaptığı denetim kaydında durur). Başarılıysa "" döner; dosyaya yazılamazsa görev eski hâline döner.
    // kontrolMetni: her satırda bir madde (metni değişmeyen maddelerin işareti korunur).
    // yeniDosyalar: eklenecek dosyalar, cikarilanlar: görevden kaldırılacak eklerin yolları
    public static String gorevGuncelle(Gorev g, String baslik, String aciklama, String sorumlu, String tarih, String saat,
                                       String kontrolMetni, ArrayList<File> yeniDosyalar, ArrayList<String> cikarilanlar) {
        return gorevGuncelle(g, baslik, aciklama, sorumlu, tarih, saat, kontrolMetni, yeniDosyalar, cikarilanlar,
                g.getOnem(), g.getAlarmDakika(), g.getYinele());     // Önem, anımsatma ve yineleme aynı kalır
    }

    public static String gorevGuncelle(Gorev g, String baslik, String aciklama, String sorumlu, String tarih, String saat,
                                       String kontrolMetni, ArrayList<File> yeniDosyalar, ArrayList<String> cikarilanlar,
                                       String onem, int alarmDakika, String yinele) {
        if (!g.takvimdeGorunurMu()) {
            return "Sonuçlanmış görev güncellenemez. Önce \"Geri Al\" ile yeniden açın.";
        }
        String kontrol = Gorev.kontrolListesiYap(kontrolMetni, g.getKontrolListesi());
        boolean zamanDegisti = !g.getTarih().equals(tarih) || !g.getSaat().equals(saat);

        // Denetim kaydı için hangi bilgilerin değiştiğini bul
        String degisen = "";
        degisen += g.getBaslik().equals(baslik) ? "" : ", başlık";
        degisen += g.getSorumlu().equals(sorumlu) ? "" : ", sorumlu (" + g.getSorumlu() + " -> " + sorumlu + ")";
        degisen += zamanDegisti ? ", tarih/saat (" + tarihYaz(tarih) + " " + saat + ")" : "";
        degisen += g.getAciklama().equals(aciklama) ? "" : ", açıklama";
        degisen += g.getKontrolListesi().equals(kontrol) ? "" : ", kontrol listesi";
        degisen += yeniDosyalar.isEmpty() && cikarilanlar.isEmpty() ? "" : ", dosyalar";
        degisen += g.getOnem().equals(onem) ? "" : ", önem (" + onem + ")";
        degisen += g.getAlarmDakika() == alarmDakika ? "" : ", anımsatma (" + alarmAdi(alarmDakika) + ")";
        degisen += g.getYinele().equals(yinele) ? "" : ", yineleme (" + yinele + ")";
        if (degisen.isEmpty()) {
            return "";                  // Hiçbir şey değişmemiş
        }

        // Yazılamazsa geri dönebilmek için eski değerleri sakla
        String[] eski = { g.getBaslik(), g.getAciklama(), g.getSorumlu(), g.getTarih(), g.getSaat(), g.getKontrolListesi(), g.getDurum(),
            g.getOnem(), g.getYinele() };
        String eskiYapan = g.getYapan();
        String eskiYapilma = g.getYapilma();
        String eskiAtama = g.getAtama();
        String eskiEkler = g.getEkler();
        int eskiAlarm = g.getAlarmDakika();
        boolean eskiAlarmCaldi = g.isAlarmCaldi();

        String hata = gorevDosyalariKopyala(g, yeniDosyalar);
        if (!hata.isEmpty()) {
            return hata;
        }
        for (String yol : cikarilanlar) {
            g.ekCikar(yol);
        }
        g.setBaslik(baslik);
        g.setAciklama(aciklama);
        g.sorumluDegistir(sorumlu);
        g.setTarih(tarih);
        g.setSaat(saat);
        g.setKontrolListesi(kontrol);
        if (g.getDurum().equals("Onay Bekliyor") && g.tamamlananKontrol() < g.kontrolSayisi()) {
            g.setDurum("Aktif");        // Yeni madde eklendi: iş bitmediği için onay beklemekten çıkar
            degisen += ", durum (Onay Bekliyor -> Aktif)";
        }
        if (zamanDegisti || eskiAlarm != alarmDakika) {
            g.setAlarmCaldi(false);     // Yeni saatte alarm yeniden çalabilsin
        }
        g.setOnem(onem);
        g.setAlarmDakika(alarmDakika);
        g.setYinele(yinele);

        if (!goreviKaydet(g)) {
            g.setBaslik(eski[0]);
            g.setAciklama(eski[1]);
            g.setSorumlu(eski[2]);
            g.setTarih(eski[3]);
            g.setSaat(eski[4]);
            g.setKontrolListesi(eski[5]);
            g.setDurum(eski[6]);
            g.setYapan(eskiYapan);
            g.setYapilma(eskiYapilma);
            g.setAtama(eskiAtama);
            gorevEkleriniGeriAl(g, eskiEkler);
            g.setOnem(eski[7]);
            g.setYinele(eski[8]);
            g.setAlarmDakika(eskiAlarm);
            g.setAlarmCaldi(eskiAlarmCaldi);
            return "Değişiklik dosyaya yazılamadı.";
        }
        for (String yol : cikarilanlar) {
            belgeSil(yol);              // Önce kayıt güncellenir, sonra dosya silinir
        }
        denetimEkle("Görev güncellendi", g.getIsEmriNo() + " - " + degisen.substring(2));
        return "";
    }

    // Görevi (veya ajanda kaydını) dosyalarıyla birlikte siler; herkesin liste ve favorilerinden de çıkarır.
    // Her kullanıcı yapabilir; kimin sildiği denetim kaydında durur. Başarılıysa "" döner.
    public static String gorevSil(Gorev g) {
        if (g instanceof AjandaKaydi) {
            ajanda.remove(g);
        } else {
            gorevler.remove(g);
        }
        if (!goreviKaydet(g)) {         // Dosyaya yazılamadı: görev ekranda da kalsın
            if (g instanceof AjandaKaydi) {
                ajanda.add((AjandaKaydi) g);
            } else {
                gorevler.add(g);
            }
            return "Değişiklik dosyaya yazılamadı, görev silinmedi.";
        }
        for (String yol : g.ekYollari()) {
            belgeSil(yol);
        }
        Integer no = g.getId();         // Integer: remove() sıra numarasına göre değil, değere göre silsin
        boolean listedeydi = false;
        for (GorevListesi l : listeler) {
            if (l.getGorevler().remove(no)) {
                listedeydi = true;
            }
        }
        if (listedeydi) {
            listeleriKaydet();
        }
        denetimEkle("Görev silindi", g.getIsEmriNo() + " - " + g.getBaslik() + " (" + tarihYaz(g.getTarih())
                + ", sorumlu: " + g.getSorumlu() + ")");
        return "";
    }

    // Görevi ait olduğu dosyaya yazar (ajanda kaydıysa ajanda.dat, iş emriyse gorevler.dat)
    public static boolean goreviKaydet(Gorev g) {
        return (g instanceof AjandaKaydi) ? ajandayiKaydet() : gorevleriKaydet();
    }

    // ======================================================================
    //  GÖREV LİSTELERİ (Görevler ekranının sol paneli)
    // ======================================================================

    // Dosyadan okununca: artık var olmayan görevlerin numaralarını listelerden çıkarır.
    // Görev dosyalarından biri okunamadıysa dokunulmaz; yoksa bütün listeler boşalırdı.
    private static void silinenGorevleriListedenCikar() {
        if (hataliDosyalar.contains("gorevler.dat") || hataliDosyalar.contains("ajanda.dat")) {
            return;
        }
        ArrayList<Integer> varOlanlar = new ArrayList<>();
        for (Gorev g : tumGorevler()) {
            varOlanlar.add(g.getId());
        }
        for (GorevListesi l : listeler) {
            l.getGorevler().retainAll(varOlanlar);
        }
    }

    // Sol paneldeki hazır bölümler: kısa kod (kuralı belirler) ve ilk adı. Kullanıcı adı değiştirebilir, kod değişmez.
    private static final String[][] HAZIR_BOLUMLER = { { "tum", "Tüm Görevler" }, { "geciken", "Gecikenler" },
        { "onay", "Onay Bekleyenler" }, { "bugun", "Bugün" }, { "hafta", "Hafta" }, { "bana", "Bana Atananlar" }, { "atadigim", "Atadığım Görevler" },
        { "tamamlanan", "Tamamlananlar" }, { "tamamlanmayan", "Tamamlanmayanlar" }, { "listeler", "Tüm listeler" } };
    // Önceki sürümlerde olup kaldırılan bölümler; eski panellerden de silinir
    private static final String[] KALDIRILAN_BOLUMLER = { "gelen", "aktif", "guncel", "toplanti" };

    // Kullanıcının panelini ilk açılışta hazır bölümler ve örnek klasörlerle kurar.
    // Daha önce kurulmuş panelde yalnızca eksik bölümleri ekler; kullanıcının verdiği adlar ve listeler aynen kalır.
    public static void listeleriHazirla() {
        String ben = aktifKullanici.getKullaniciAdi();
        boolean yeniPanel = listelerim("Hazır", 0).isEmpty();
        boolean degisti = false;
        for (String kod : KALDIRILAN_BOLUMLER) {
            GorevListesi eski = hazirBolum(kod);
            if (eski != null) {
                listeler.remove(eski);      // Bölümler görevleri kuralla bulur; bölüm silinince görev kaybolmaz
                degisti = true;
            }
        }
        if (!aktifKullanici.tamYetkiliMi() && hazirBolum("onay") != null) {
            listeler.remove(hazirBolum("onay"));      // Kişinin artık tam yetkisi yok
            degisti = true;
        }
        for (String[] h : HAZIR_BOLUMLER) {
            if (h[0].equals("onay") && !aktifKullanici.tamYetkiliMi()) {
                continue;                   // "Onay Bekleyenler" yalnızca Kurucu Avukat'ın ve tam yetkilinin panelindedir
            }
            if (hazirBolum(h[0]) == null) {
                listeler.add(new GorevListesi(yeniId(), ben, "Hazır", 0, h[1], h[0]));
                degisti = true;
            }
        }
        GorevListesi tum = hazirBolum("tum");
        if (tum.getAd().equals("Tüm görevler")) {           // Kullanıcı değiştirmediyse adın yeni yazımı
            tum.setAd("Tüm Görevler");
            degisti = true;
        }
        if (klasorBasligi() == null) {
            listeler.add(new GorevListesi(yeniId(), ben, "Başlık", 0, "KLASÖRLER", "baslik"));
            degisti = true;
        }
        if (favorilerim() == null) {
            listeler.add(new GorevListesi(yeniId(), ben, "Favori", 0, "Favoriler", "favori"));
            degisti = true;
        }
        if (sabitlenenler() == null) {
            listeler.add(new GorevListesi(yeniId(), ben, "Sabit", 0, "Sabitlenen görevler", "sabit"));
            degisti = true;
        }
        if (yeniPanel) {
            // Klasör adı, içindeki listenin adı, listenin kısa kodu
            String[][] ornek = { { "Kişisel", "Kişisel", "kisisel" }, { "İş", "İş Öncelikleri", "is" },
                { "Ev", "Ev Bakımı", "ev" }, { "Aile", "Aile Planlaması", "aile" }, { "Okul", "Okul", "okul" },
                { "Yan Projeler", "Yan Projeler", "proje" } };
            for (String[] o : ornek) {
                GorevListesi klasorSatiri = new GorevListesi(yeniId(), ben, "Klasör", 0, o[0], "klasor");
                listeler.add(klasorSatiri);
                listeler.add(new GorevListesi(yeniId(), ben, "Liste", klasorSatiri.getId(), o[1], o[2]));
            }
        }
        if (degisti) {
            listeleriKaydet();
        }
    }

    // Giriş yapan kullanıcının verilen kodlu hazır bölümü ("tum", "bugun"...); yoksa null
    public static GorevListesi hazirBolum(String kod) {
        for (GorevListesi l : listelerim("Hazır", 0)) {
            if (l.getSimge().equals(kod)) {
                return l;
            }
        }
        return null;
    }

    // Giriş yapan kullanıcının belli türdeki satırları. klasorId 0 ise hepsi, değilse yalnız o klasördekiler.
    public static ArrayList<GorevListesi> listelerim(String tur, int klasorId) {
        ArrayList<GorevListesi> sonuc = new ArrayList<>();
        for (GorevListesi l : listeler) {
            if (l.getSahip().equals(aktifKullanici.getKullaniciAdi()) && l.getTur().equals(tur)
                    && (klasorId == 0 || l.getKlasorId() == klasorId)) {
                sonuc.add(l);
            }
        }
        return sonuc;
    }

    // Giriş yapan kullanıcının "Favoriler" satırı (henüz yoksa null)
    public static GorevListesi favorilerim() {
        ArrayList<GorevListesi> sonuc = listelerim("Favori", 0);
        return sonuc.isEmpty() ? null : sonuc.get(0);
    }

    // Klasörlerin üstündeki başlık satırı. Yalnızca kullanıcının verdiği adı saklar (henüz yoksa null)
    public static GorevListesi klasorBasligi() {
        ArrayList<GorevListesi> sonuc = listelerim("Başlık", 0);
        return sonuc.isEmpty() ? null : sonuc.get(0);
    }

    public static boolean favoriMi(Gorev g) {
        GorevListesi favoriler = favorilerim();
        return favoriler != null && favoriler.getGorevler().contains(g.getId());
    }

    // Görevi favorilere ekler, zaten favorideyse çıkarır. Görevin bulunduğu liste değişmez.
    public static boolean favoriDegistir(Gorev g) {
        Integer no = g.getId();      // Integer: remove() sıra numarasına göre değil, değere göre silsin
        ArrayList<Integer> favoriler = favorilerim().getGorevler();
        boolean vardi = favoriler.contains(no);
        if (vardi) {
            favoriler.remove(no);
        } else {
            favoriler.add(no);
        }
        if (listeleriKaydet()) {
            return true;
        }
        if (vardi) {                 // Dosyaya yazılamadı: eski hâline döndür
            favoriler.add(no);
        } else {
            favoriler.remove(no);
        }
        return false;
    }

    // Giriş yapan kullanıcının sabitlediği görevlerin numaralarını tutan gizli satır (henüz yoksa null)
    private static GorevListesi sabitlenenler() {
        ArrayList<GorevListesi> sonuc = listelerim("Sabit", 0);
        return sonuc.isEmpty() ? null : sonuc.get(0);
    }

    public static boolean sabitMi(Gorev g) {
        GorevListesi sabitler = sabitlenenler();
        return sabitler != null && sabitler.getGorevler().contains(g.getId());
    }

    // Görevi sabitler, zaten sabitse kaldırır. Sabitleme kişiseldir, başkalarının listesini değiştirmez.
    public static boolean sabitDegistir(Gorev g) {
        Integer no = g.getId();      // Integer: remove() sıra numarasına göre değil, değere göre silsin
        ArrayList<Integer> sabitler = sabitlenenler().getGorevler();
        boolean vardi = sabitler.remove(no);
        if (!vardi) {
            sabitler.add(no);
        }
        if (listeleriKaydet()) {
            return true;
        }
        if (vardi) {                 // Dosyaya yazılamadı: eski hâline döndür
            sabitler.add(no);
        } else {
            sabitler.remove(no);
        }
        return false;
    }

    // Sol paneldeki satırı (bölüm, klasör veya liste) en üste sabitler ya da sabitlemeyi kaldırır
    public static boolean listeSabitDegistir(GorevListesi l) {
        l.setSabit(!l.isSabit());
        if (listeleriKaydet()) {
            return true;
        }
        l.setSabit(!l.isSabit());    // Dosyaya yazılamadı
        return false;
    }

    // Giriş yapan kullanıcının sabitlediği satırlar (bölüm, favoriler, klasör ve listeler)
    public static ArrayList<GorevListesi> sabitListeler() {
        ArrayList<GorevListesi> sonuc = new ArrayList<>();
        for (GorevListesi l : listeler) {
            if (l.isSabit() && l.getSahip().equals(aktifKullanici.getKullaniciAdi())) {
                sonuc.add(l);
            }
        }
        return sonuc;
    }

    // Görevin, giriş yapan kullanıcının hangi klasöründe veya listesinde olduğu (hiçbirinde değilse null)
    public static GorevListesi gorevinListesi(Gorev g) {
        for (GorevListesi l : listeler) {
            if ((l.listeMi() || l.klasorMu()) && l.getSahip().equals(aktifKullanici.getKullaniciAdi())
                    && l.getGorevler().contains(g.getId())) {
                return l;
            }
        }
        return null;
    }

    // Görevi klasöre veya listeye koyar. Bir görev aynı anda tek yerde durur; hedef null ise oradan çıkarılır.
    public static boolean gorevListeyeKoy(Gorev g, GorevListesi hedef) {
        GorevListesi eski = gorevinListesi(g);
        if (eski == hedef) {
            return true;
        }
        Integer no = g.getId();      // Integer: remove() sıra numarasına göre değil, değere göre silsin
        if (eski != null) {
            eski.getGorevler().remove(no);
        }
        if (hedef != null) {
            hedef.getGorevler().add(no);
        }
        if (listeleriKaydet()) {
            return true;
        }
        if (hedef != null) {         // Dosyaya yazılamadı: eski hâline döndür
            hedef.getGorevler().remove(no);
        }
        if (eski != null) {
            eski.getGorevler().add(no);
        }
        return false;
    }

    // Görev, sol panelde seçili satırda gösterilmeli mi?
    public static boolean listedeMi(Gorev g, GorevListesi secim) {
        if (secim.listeMi() || secim.favoriMi()) {
            return secim.getGorevler().contains(g.getId());
        }
        GorevListesi bulundugu = gorevinListesi(g);
        if (secim.klasorMu()) {
            // Klasörün kendisine konanlar + içindeki listelere konanlar
            return bulundugu != null && (bulundugu == secim || bulundugu.getKlasorId() == secim.getId());
        }
        String ben = aktifKullanici.getKullaniciAdi();
        int kalan = kalanGun(g.getTarih());
        switch (secim.getSimge()) {
            // Ana bölümler: her görev, durumuna göre bu üçünden tam olarak birindedir (bkz. bolumsuzGorevler)
            case "tum":            // Onay bekleyenler dahil bütün açık işler
                return g.takvimdeGorunurMu();
            case "tamamlanan":
                return g.getDurum().equals("Tamamlandı");
            case "tamamlanmayan":
                return g.getDurum().equals("Tamamlanmadı");
            // Aşağıdakiler aynı görevleri başka açıdan gösterir; bir görev birden çoğunda olabilir
            case "geciken":        // Günü geçmiş, hâlâ sonuçlanmamış işler
                return gecikmisMi(g);
            case "onay":           // Bittiği bildirilmiş, onaylanmayı bekleyen işler
                return g.getDurum().equals("Onay Bekliyor");
            case "bugun":
                return kalan == 0;
            case "hafta":          // Bugünden 7 gün sonrasına kadar, ör. 12.12 - 19.12
                return kalan >= 0 && kalan <= 7;
            case "bana":           // Sorumlusu ben olan işler (kendime yazdıklarım dahil)
                return g.getSorumlu().equals(ben);
            case "atadigim":       // Benim başkasına verdiğim işler
                return g.getOlusturan().equals(ben) && !g.getSorumlu().equals(ben);
            case "listeler":       // Klasör veya listelerimden herhangi birinde olanlar
                return bulundugu != null;
            default:
                return false;
        }
    }

    // Bölüm açılınca hemen görünen görev sayısı. Soldaki sayı budur, ortada da tam bu kadar görev listelenir.
    public static int bolumSayisi(GorevListesi secim) {
        int sayac = 0;
        for (Gorev g : tumGorevler()) {
            if ((secim.bitenleriGosterirMi() || g.takvimdeGorunurMu()) && listedeMi(g, secim)) {
                sayac++;
            }
        }
        return sayac;
    }

    // Sağlama: Tüm Görevler, Tamamlananlar ve Tamamlanmayanlar bölümlerinden tam birinde OLMAYAN görevlerin numaraları.
    // Boş dönmelidir; doluysa bir görev hiçbir yerde görünmüyor veya iki kez sayılıyor demektir.
    public static ArrayList<String> bolumsuzGorevler() {
        String[] anaBolumler = { "tum", "tamamlanan", "tamamlanmayan" };
        ArrayList<String> sorunlu = new ArrayList<>();
        for (Gorev g : tumGorevler()) {
            int kacBolumde = 0;
            for (String kod : anaBolumler) {
                if (listedeMi(g, hazirBolum(kod))) {
                    kacBolumde++;
                }
            }
            if (kacBolumde != 1) {
                sorunlu.add(g.getIsEmriNo());
            }
        }
        return sorunlu;
    }

    // Sağlamanın toplamı, ör. "Toplam 229 = 132 açık + 90 tamamlanan + 7 tamamlanmayan"
    public static String gorevToplami() {
        return "Toplam " + tumGorevler().size() + " = " + bolumSayisi(hazirBolum("tum")) + " açık + "
                + bolumSayisi(hazirBolum("tamamlanan")) + " tamamlanan + "
                + bolumSayisi(hazirBolum("tamamlanmayan")) + " tamamlanmayan";
    }

    // Klasör, liste veya hazır bölüm adı uygun mu? Uygunsa "" döner. haric: adı değişen satır (yeni satırda null)
    public static String listeAdiKontrol(String ad, String tur, int klasorId, GorevListesi haric) {
        if (ad.isEmpty()) {
            return "Ad boş bırakılamaz.";
        }
        if (ad.length() > 40) {
            return "Ad en çok 40 karakter olabilir.";
        }
        for (GorevListesi l : listelerim(tur, klasorId)) {
            if (l != haric && kucuk(l.getAd()).equals(kucuk(ad))) {
                return "\"" + ad + "\" adı zaten var, lütfen farklı bir ad yazın.";
            }
        }
        return "";
    }

    // Satırın adını değiştirir. Başarılıysa "" döner.
    public static String listeAdiDegistir(GorevListesi l, String yeniAd) {
        String hata = listeAdiKontrol(yeniAd, l.getTur(), l.getKlasorId(), l);
        if (!hata.isEmpty()) {
            return hata;
        }
        String eskiAd = l.getAd();
        l.setAd(yeniAd);
        if (!listeleriKaydet()) {
            l.setAd(eskiAd);
            return "Değişiklik dosyaya yazılamadı.";
        }
        return "";
    }

    // Yeni klasör (klasorId 0) veya klasörün içine yeni liste ekler. Başarılıysa "" döner.
    public static String listeEkle(String ad, int klasorId) {
        String tur = (klasorId == 0) ? "Klasör" : "Liste";
        String hata = listeAdiKontrol(ad, tur, klasorId, null);
        if (!hata.isEmpty()) {
            return hata;
        }
        GorevListesi yeni = new GorevListesi(yeniId(), aktifKullanici.getKullaniciAdi(), tur, klasorId, ad,
                klasorId == 0 ? "klasor" : "liste");
        listeler.add(yeni);
        if (!listeleriKaydet()) {
            listeler.remove(yeni);
            return "Değişiklik dosyaya yazılamadı.";
        }
        return "";
    }

    // Listeyi veya klasörü (içindeki listelerle birlikte) siler. Görevler silinmez, yalnızca listesiz kalır.
    public static String listeSil(GorevListesi l) {
        if (!l.listeMi() && !l.klasorMu()) {
            return "Hazır bölümler silinemez, yalnızca yeniden adlandırılabilir.";
        }
        ArrayList<GorevListesi> eskiler = new ArrayList<>(listeler);
        if (l.klasorMu()) {
            listeler.removeAll(listelerim("Liste", l.getId()));
        }
        listeler.remove(l);
        if (!listeleriKaydet()) {
            listeler = eskiler;
            return "Değişiklik dosyaya yazılamadı.";
        }
        return "";
    }

    // Ajanda listesini tarih + saate göre sıralar (seçmeli sıralama algoritması)
    public static void ajandaSirala(ArrayList<AjandaKaydi> liste) {
        for (int i = 0; i < liste.size() - 1; i++) {
            int enKucuk = i;
            for (int j = i + 1; j < liste.size(); j++) {
                String a = liste.get(j).getTarih() + liste.get(j).getSaat();
                String b = liste.get(enKucuk).getTarih() + liste.get(enKucuk).getSaat();
                if (a.compareTo(b) < 0) {
                    enKucuk = j;
                }
            }
            AjandaKaydi gecici = liste.get(i);
            liste.set(i, liste.get(enKucuk));
            liste.set(enKucuk, gecici);
        }
    }

    // Görevler ekranındaki sıralama. Sabitlenen görevler ölçütten bağımsız olarak hep en üstte durur.
    // olcut: SIRALAMA dizisindeki sıra. ters: true ise ölçütün ikinci yönü kullanılır.
    public static void gorevSirala(ArrayList<Gorev> liste, int olcut, boolean ters) {
        Collator alfabe = Collator.getInstance(TURKCE);      // Türkçe harf sırası: c ç, g ğ, ı i, o ö, s ş, u ü
        ArrayList<Gorev> sabitler = new ArrayList<>();
        ArrayList<Gorev> digerleri = new ArrayList<>();
        for (Gorev g : liste) {
            ArrayList<Gorev> hedef = sabitMi(g) ? sabitler : digerleri;
            // Araya ekleme (insertion) sıralaması: görev, kendisinden önce gelmesi gerekenlerin arkasına konur
            int yer = hedef.size();
            while (yer > 0 && karsilastir(g, hedef.get(yer - 1), olcut, ters, alfabe) < 0) {
                yer--;
            }
            hedef.add(yer, g);
        }
        liste.clear();
        liste.addAll(sabitler);
        liste.addAll(digerleri);
    }

    // a önce gelmeliyse eksi, b önce gelmeliyse artı sayı döner. Ölçüt eşitse yakın tarihli olan önce gelir.
    private static int karsilastir(Gorev a, Gorev b, int olcut, boolean ters, Collator alfabe) {
        int sonuc;
        switch (SIRALAMA[olcut]) {
            case "Önem derecesi":
                sonuc = onemSirasi(a) - onemSirasi(b);
                break;
            case "Alfabetik":
                sonuc = alfabe.compare(a.getBaslik(), b.getBaslik());
                break;
            case "Oluşturma tarihi":       // Numaralar oluşturma sırasıyla verildiği için eski kayıtlarda da doğru çalışır
                sonuc = b.getId() - a.getId();
                break;
            case "Atayan kişi":
                sonuc = alfabe.compare(kisiAdi(a.getOlusturan()), kisiAdi(b.getOlusturan()));
                break;
            case "Sorumlu kişi":
                sonuc = alfabe.compare(kisiAdi(a.getSorumlu()), kisiAdi(b.getSorumlu()));
                break;
            case "En son yapılan":
                // Zamanı bilinmeyen eski görevler iki yönde de sonda durur; kendi aralarında son tarihi yeni olan öndedir
                if (a.getYapilma().isEmpty() && b.getYapilma().isEmpty()) {
                    return (b.getTarih() + b.getSaat()).compareTo(a.getTarih() + a.getSaat());
                }
                if (a.getYapilma().isEmpty() || b.getYapilma().isEmpty()) {
                    return a.getYapilma().isEmpty() ? 1 : -1;
                }
                sonuc = b.getYapilma().compareTo(a.getYapilma());
                break;
            default:
                sonuc = (a.getTarih() + a.getSaat()).compareTo(b.getTarih() + b.getSaat());
                break;
        }
        if (sonuc == 0) {
            return (a.getTarih() + a.getSaat()).compareTo(b.getTarih() + b.getSaat());
        }
        return ters ? -sonuc : sonuc;
    }

    // Önem derecesinin sırası: Acil 0, Yüksek 1, Normal 2, Düşük 3
    public static int onemSirasi(Gorev g) {
        for (int i = 0; i < ONEM_DERECELERI.length; i++) {
            if (ONEM_DERECELERI[i].equals(g.getOnem())) {
                return i;
            }
        }
        return 2;
    }

    // Görev listesini tarih + saate göre sıralar
    public static void gorevSirala(ArrayList<Gorev> liste) {
        for (int i = 0; i < liste.size() - 1; i++) {
            int enKucuk = i;
            for (int j = i + 1; j < liste.size(); j++) {
                String a = liste.get(j).getTarih() + liste.get(j).getSaat();
                String b = liste.get(enKucuk).getTarih() + liste.get(enKucuk).getSaat();
                if (a.compareTo(b) < 0) {
                    enKucuk = j;
                }
            }
            Gorev gecici = liste.get(i);
            liste.set(i, liste.get(enKucuk));
            liste.set(enKucuk, gecici);
        }
    }

    // Belirli durumdaki görevlerin sayısı (kullaniciAdi boşsa herkesinkini sayar)
    public static int gorevSayisi(String durum, String kullaniciAdi) {
        int sayac = 0;
        for (Gorev g : tumGorevler()) {
            if (g.getDurum().equals(durum) && (kullaniciAdi.isEmpty() || g.getSorumlu().equals(kullaniciAdi))) {
                sayac++;
            }
        }
        return sayac;
    }

    // Sonuçlanmamış (aktif + onay bekleyen) işlerin sayısı; kullaniciAdi boşsa herkesinkini sayar
    public static int acikIsSayisi(String kullaniciAdi) {
        return gorevSayisi("Aktif", kullaniciAdi) + gorevSayisi("Onay Bekliyor", kullaniciAdi);
    }

    // Günü geçmiş, hâlâ sonuçlanmamış işlerin sayısı
    public static int gecikenSayisi() {
        int sayac = 0;
        for (Gorev g : tumGorevler()) {
            if (gecikmisMi(g)) {
                sayac++;
            }
        }
        return sayac;
    }

    // Yapılmayı bekleyen işlerden tarihi en yakın olanlar; gecikenler en başta gelir
    public static ArrayList<Gorev> siradakiIsler(int enCok) {
        ArrayList<Gorev> liste = new ArrayList<>();
        for (Gorev g : tumGorevler()) {
            if (g.getDurum().equals("Aktif")) {
                liste.add(g);
            }
        }
        gorevSirala(liste);
        while (liste.size() > enCok) {
            liste.remove(liste.size() - 1);
        }
        return liste;
    }

    // Görev durumunu değiştiren ortak metot (Görevler ve Takvim ekranı aynı kuralı kullanır).
    // Başarılıysa "" döner ve değişiklik dosyaya + denetim kaydına yazılır.
    // "Yapıldı" diyen kişi işi yapan sayılır; adı göreve ve işlem geçmişine yazılır.
    public static String gorevIslemi(Gorev g, String islem) {
        sonrakiTekrar = null;
        String eskiDurum = g.getDurum();
        String eskiYapan = g.getYapan();
        String eskiYapilma = g.getYapilma();
        String eskiYinele = g.getYinele();
        String hata = g.islemYap(islem, sonuclandirabilirMi(g));
        if (!hata.isEmpty()) {
            return hata;
        }
        String ayrinti = g.getIsEmriNo() + " (" + eskiDurum + " -> " + g.getDurum() + ")";
        if (islem.equals("Yapıldı") && eskiDurum.equals("Aktif")) {
            g.setYapilma(simdi());
            g.setYapan(aktifKullanici.getKullaniciAdi());      // Onay beklerken "Yapıldı" denirse ilk yapan değişmez
            // Cümle görev numarasıyla başlamalıdır: yeniIsEmriNo() kullanılmış numaraları buradan okur
            ayrinti = g.getIsEmriNo() + " numaralı \"" + g.getBaslik() + "\" görevini " + aktifKullanici.getAdSoyad()
                    + " yapmıştır. (" + eskiDurum + " -> " + g.getDurum() + ")";
        }
        if (g.getDurum().equals("Tamamlanmadı")) {
            g.setYapilma(simdi());         // Tamamlanmayanlar bölümünde de en son işlem yapılan üstte dursun
        }
        if (!g.takvimdeGorunurMu() && g.yineleniyorMu()) {
            // Yinelenen görev sonuçlandı: sıradaki oluşturulur. Yineleme yeni göreve geçer;
            // böylece biten görev "Geri Al" ile açılıp yeniden bitirilirse ikinci bir kopya oluşmaz.
            sonrakiTekrar = tekrarOlustur(g);
            g.setYinele(YINELEME[0]);
        }
        if (!goreviKaydet(g)) {
            g.setDurum(eskiDurum);      // Dosyaya yazılamadıysa ekranda da değişmiş görünmesin
            g.setYapan(eskiYapan);
            g.setYapilma(eskiYapilma);
            g.setYinele(eskiYinele);
            gorevler.remove(sonrakiTekrar);
            ajanda.remove(sonrakiTekrar);
            sonrakiTekrar = null;
            return "Değişiklik dosyaya yazılamadı.";
        }
        denetimEkle("Görev: " + islem, ayrinti);
        if (sonrakiTekrar != null) {
            // Yeni görev, eskisinin bulunduğu klasör, liste, favori ve sabitlenenlerde de yer alır
            boolean listedeydi = false;
            for (GorevListesi l : listeler) {
                if (l.getGorevler().contains(g.getId())) {
                    l.getGorevler().add(sonrakiTekrar.getId());
                    listedeydi = true;
                }
            }
            if (listedeydi) {
                listeleriKaydet();
            }
            denetimEkle("Yinelenen görev oluşturuldu", sonrakiTekrar.getIsEmriNo() + " - " + g.getBaslik() + " ("
                    + eskiYinele + ", " + tarihYaz(sonrakiTekrar.getTarih()) + "), önceki: " + g.getIsEmriNo());
        }
        return "";
    }

    // Birden çok görevi aynı anda onaylar veya reddeder. Her görev tek tek işlenir: kuralı, kaydı ve denetim satırı ayrıdır.
    // Başarılı işlem sayısını döndürür; yapılamayanların numarası ve nedeni sorunlar listesine eklenir.
    public static int topluGorevIslemi(ArrayList<Gorev> secilenler, String islem, ArrayList<String> sorunlar) {
        int basarili = 0;
        for (Gorev g : secilenler) {
            String hata = gorevIslemi(g, islem);
            if (hata.isEmpty()) {
                basarili++;
            } else {
                sorunlar.add(g.getIsEmriNo() + ": " + hata);
            }
        }
        return basarili;
    }

    // Biten görevin sıradaki tekrarını oluşturup listeye ekler (dosyaya yazmaz). Dosya ekleri taşınmaz.
    private static Gorev tekrarOlustur(Gorev g) {
        String tarih = sonrakiTarih(LocalDate.parse(g.getTarih()), g.getYinele(), LocalDate.now()).toString();
        String maddeler = g.getKontrolListesi().replace("[x] ", "[ ] ");      // Maddeler işaretsiz başlar
        Gorev yeni;
        if (g instanceof AjandaKaydi) {
            AjandaKaydi a = new AjandaKaydi(yeniId(), tarih, g.getSaat(), ((AjandaKaydi) g).getTur(), g.getBaslik(), g.getAciklama(),
                    g.getSorumlu(), "Aktif", "", g.getAlarmDakika(), false);
            a.setOlusturan(g.getOlusturan());
            a.setKontrolListesi(maddeler);
            ajanda.add(a);
            yeni = a;
        } else {
            yeni = new Gorev(yeniId(), yeniIsEmriNo(), g.getBaslik(), g.getAciklama(), g.getSorumlu(), g.getOlusturan(),
                    tarih, g.getSaat(), "Aktif", maddeler);
            yeni.setAlarmDakika(g.getAlarmDakika());
            gorevler.add(yeni);
        }
        yeni.setOnem(g.getOnem());
        yeni.setYinele(g.getYinele());
        return yeni;
    }

    // Yinelenen görevin sıradaki son tarihi. Görev geç bitirildiyse geçmişte kalan tekrarlar atlanır.
    public static LocalDate sonrakiTarih(LocalDate tarih, String yinele, LocalDate bugun) {
        LocalDate sonraki = tarih;
        int kac = 0;
        do {
            kac++;
            switch (yinele) {
                case "Hafta içi her gün":
                    sonraki = sonraki.plusDays(1);
                    while (sonraki.getDayOfWeek() == DayOfWeek.SATURDAY || sonraki.getDayOfWeek() == DayOfWeek.SUNDAY) {
                        sonraki = sonraki.plusDays(1);
                    }
                    break;
                case "Her hafta":
                    sonraki = tarih.plusWeeks(kac);
                    break;
                case "Her ay":                          // 31 Ocak'tan sonraki 28 Şubat olur
                    sonraki = tarih.plusMonths(kac);
                    break;
                case "Her yıl":
                    sonraki = tarih.plusYears(kac);
                    break;
                default:                                // Her gün
                    sonraki = tarih.plusDays(kac);
                    break;
            }
        } while (sonraki.isBefore(bugun));
        return sonraki;
    }

    // Seçilen dosya uygun mu? (uzantı ve boyut kontrolü). Uygunsa "" döner.
    public static String dosyaKontrol(File f, String[] uzantilar) {
        if (f == null || !f.isFile()) {
            return "Dosya bulunamadı.";
        }
        boolean uygun = false;
        String ad = kucuk(f.getName());
        for (String u : uzantilar) {
            if (ad.endsWith(u)) {
                uygun = true;
            }
        }
        if (!uygun) {
            return "Bu dosya türü desteklenmiyor. İzin verilenler: " + String.join(", ", uzantilar);
        }
        if (f.length() > EN_BUYUK_DOSYA) {
            return "Dosya 10 MB'den büyük olamaz.";
        }
        return "";
    }

    // Seçilen belgeyi veri/belgeler klasörüne kopyalar, kayıtta saklanacak göreli yolu döndürür
    public static String belgeKopyala(File kaynak, String onEk) throws Exception {
        String yeniAd = onEk + "_" + kaynak.getName().replace(" ", "_");
        Files.createDirectories(dosya("belgeler"));
        Files.copy(kaynak.toPath(), dosya("belgeler/" + yeniAd), StandardCopyOption.REPLACE_EXISTING);
        return "belgeler/" + yeniAd;
    }

    // Kopyalanmış belgeyi siler (kayıt silinince veya belge değişince)
    public static void belgeSil(String yol) {
        if (yol == null || yol.isEmpty()) {
            return;
        }
        try {
            Files.deleteIfExists(dosya(yol));
        } catch (Exception e) {
            mesaj("Belge silinemedi: " + e.getMessage(), true);
        }
    }

    // ---------------- Alarm süresi ----------------

    // Dakikayı okunur yazar: -1 "Alarm Kapalı", 0 "Tam Saatinde", 120 "2 Saat Önce", 2880 "2 Gün Önce"
    public static String alarmAdi(int dakika) {
        for (int i = 0; i < ALARM_DAKIKALARI.length; i++) {
            if (ALARM_DAKIKALARI[i] == dakika) {
                return ALARM_ADLARI[i];
            }
        }
        int b = alarmBirimi(dakika);
        return (dakika / BIRIM_DAKIKALARI[b]) + " " + ALARM_BIRIMLERI[b] + " Önce";
    }

    // Dakikayı kalansız bölen en büyük birimin sırası: 120 -> 1 (Saat), 90 -> 0 (Dakika)
    public static int alarmBirimi(int dakika) {
        for (int i = BIRIM_DAKIKALARI.length - 1; i > 0; i--) {
            if (dakika % BIRIM_DAKIKALARI[i] == 0) {
                return i;
            }
        }
        return 0;
    }

    // "Diğer" seçeneğinde yazılan süreyi dakikaya çevirir: ("2", Saat) -> 120. Geçersizse -1 döner.
    public static int alarmHesapla(String miktar, int birim) {
        try {
            long dakika = Long.parseLong(miktar.trim()) * BIRIM_DAKIKALARI[birim];
            return (dakika >= 1 && dakika <= EN_UZUN_ALARM) ? (int) dakika : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------------- Görev ekleri (her dosya türü) ----------------

    // Görev eki uygun mu? Tür sınırı yoktur; yalnızca dosyanın varlığı ve boyutu kontrol edilir. Uygunsa "" döner.
    public static String ekKontrol(File f) {
        if (f == null || !f.isFile()) {
            return "Dosya bulunamadı" + (f == null ? "." : ": " + f.getName());
        }
        if (f.length() > EN_BUYUK_EK) {
            return f.getName() + " 100 MB'den büyük olamaz.";
        }
        return "";
    }

    // Dosyaları veri/belgeler klasörüne kopyalar ve göreve bağlar (görevi .dat dosyasına KAYDETMEZ).
    // Biri bile kopyalanamazsa hepsi geri alınır; başarılıysa "" döner.
    public static String gorevDosyalariKopyala(Gorev g, ArrayList<File> dosyalar) {
        for (File f : dosyalar) {
            String hata = ekKontrol(f);
            if (!hata.isEmpty()) {
                return hata;
            }
        }
        String eskiEkler = g.getEkler();
        try {
            for (File f : dosyalar) {
                // Aynı adlı iki dosya birbirinin üzerine yazılmasın diye adın başına boş bir sıra numarası konur
                int sira = 1;
                while (g.getEkler().contains("belgeler/gorev_" + g.getId() + "_" + sira + "_")) {
                    sira++;
                }
                g.ekEkle(belgeKopyala(f, "gorev_" + g.getId() + "_" + sira));
            }
            return "";
        } catch (Exception e) {
            gorevEkleriniGeriAl(g, eskiEkler);
            return "Dosya kopyalanamadı: " + e.getMessage();
        }
    }

    // Görevin ek listesini eski hâline döndürür ve sonradan kopyalanmış dosyaları siler
    public static void gorevEkleriniGeriAl(Gorev g, String eskiEkler) {
        String[] simdiki = g.ekYollari();
        g.setEkler(eskiEkler);
        for (String yol : simdiki) {
            if (!("\n" + eskiEkler + "\n").contains("\n" + yol + "\n")) {
                belgeSil(yol);
            }
        }
    }

    // Var olan göreve dosya ekler ve kaydeder. Başarılıysa "" döner.
    public static String gorevDosyaEkle(Gorev g, ArrayList<File> dosyalar) {
        if (!g.takvimdeGorunurMu()) {
            return "Sonuçlanmış göreve dosya eklenemez.";
        }
        String eskiEkler = g.getEkler();
        String hata = gorevDosyalariKopyala(g, dosyalar);
        if (!hata.isEmpty()) {
            return hata;
        }
        if (!goreviKaydet(g)) {
            gorevEkleriniGeriAl(g, eskiEkler);
            return "Değişiklik dosyaya yazılamadı.";
        }
        denetimEkle("Göreve dosya eklendi", g.getIsEmriNo() + " (" + dosyalar.size() + " dosya)");
        return "";
    }

    // Görevden bir dosyayı kaldırır. Görevi güncelleyebilen herkes yapabilir.
    public static String gorevDosyaKaldir(Gorev g, String yol) {
        if (!g.takvimdeGorunurMu()) {
            return "Sonuçlanmış görevin dosyası kaldırılamaz.";
        }
        String eskiEkler = g.getEkler();
        g.ekCikar(yol);
        if (!goreviKaydet(g)) {
            g.setEkler(eskiEkler);
            return "Değişiklik dosyaya yazılamadı.";
        }
        belgeSil(yol);      // Önce kayıt güncellenir, sonra dosya silinir
        denetimEkle("Görevden dosya kaldırıldı", g.getIsEmriNo());
        return "";
    }

    // "belgeler/gorev_12_1_sozlesme.pdf" -> "sozlesme.pdf" (baştaki üç alt çizgiye kadar olan kısım atılır)
    // Eski sürümün fotoğraf adlarında sıra numarası yoktur: "belgeler/ajanda_5_foto.png" -> "foto.png"
    public static String ekAdi(String yol) {
        // Eski sürümün vekâlet adlarında da sıra numarası yoktur: "belgeler/vekalet_5_belge.pdf" -> "belge.pdf"
        boolean sirasiz = yol.startsWith("belgeler/ajanda_") || (yol.startsWith("belgeler/vekalet_") && !yol.matches("belgeler/vekalet_\\d+_\\d+_.*"));
        int parcaSayisi = sirasiz ? 3 : 4;
        String[] parca = yol.split("_", parcaSayisi);
        return parca.length == parcaSayisi ? parca[parcaSayisi - 1] : yol;
    }

    // Görevin en son eklenen PNG/JPEG dosyasının yolu (yoksa ""). Takvimdeki görsel panelinde gösterilir.
    public static String sonGorsel(Gorev g) {
        String bulunan = "";
        for (String yol : g.ekYollari()) {
            String ad = yol.toLowerCase(Locale.ROOT);
            if (ad.endsWith(".png") || ad.endsWith(".jpg") || ad.endsWith(".jpeg")) {
                bulunan = yol;
            }
        }
        return bulunan;
    }

    // Dosya açılınca program gibi çalışabilecek türde mi?
    public static boolean calistirilabilirMi(String ad) {
        // Uzantılar İngilizce harfli olduğu için Türkçe kurallı kucuk() yerine Locale.ROOT kullanılır (".MSI" -> ".msi")
        String kucukAd = ad.toLowerCase(Locale.ROOT);
        for (String u : CALISTIRILABILIR) {
            if (kucukAd.endsWith(u)) {
                return true;
            }
        }
        return false;
    }

    // Dosya boyutunu okunur yazar: 850 B, 12 KB, 3,4 MB
    public static String boyutYaz(long bayt) {
        if (bayt < 1024) {
            return bayt + " B";
        }
        if (bayt < 1024 * 1024) {
            return (bayt / 1024) + " KB";
        }
        return String.format(TURKCE, "%.1f MB", bayt / (1024.0 * 1024.0));
    }

    // Hata/bilgi mesajı gösterir (testlerde pencere yerine konsola yazar)
    private static void mesaj(String metin, boolean hata) {
        if (mesajGoster) {
            JOptionPane.showMessageDialog(Tasarim.pencere(null), metin, hata ? "Hata" : "Bilgi",
                    hata ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
        } else {
            System.out.println("[Veri mesajı] " + metin);
        }
    }
}
