import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

// Hesap: Faiz, icra vekâlet ücreti, serbest meslek makbuzu ve yasal süre hesapları. Arayüz kodu içermez.
// Oranlar koda gömülmez: Veri.oranlar listesinden, geçerlilik tarihine göre okunur ve "Oranlar" penceresinden değiştirilir.
// Aşağıdaki başlangıç değerleri 13.12.2026'da resmî metinlerden alınmıştır; her satırın kaynağı yanında yazar.
public class Hesap {
    // Oran türlerinin adları (Veri.oranlar satırlarının ilk sütunu)
    public static final String YASAL = "Yasal faiz (%)";
    public static final String TICARI = "Ticari temerrüt (avans) faizi (%)";
    public static final String BASVURMA = "İcraya başvurma harcı (TL)";
    public static final String SURET = "Vekâletname suret harcı (TL)";
    public static final String PESIN = "Peşin harç (%)";
    public static final String TAHSIL_ONCE = "Tahsil harcı: hacizden önce (%)";
    public static final String TAHSIL_HACIZ = "Tahsil harcı: hacizden sonra (%)";
    public static final String TAHSIL_SATIS = "Tahsil harcı: satışla tahsil (%)";
    public static final String TAHSIL_MAAS = "Tahsil harcı: maaş haczi (%)";
    public static final String CEZAEVI = "Cezaevi yapı harcı (%)";
    public static final String MAKTU = "İcra takibi maktu vekâlet ücreti (TL)";
    public static final String DILIMLER = "Vekâlet ücreti dilimleri (tutar=yüzde)";
    public static final String ASGARI_UCRET = "Brüt asgari ücret (TL / ay)";
    public static final String SGK_TAVAN = "SGK prim tavanı (TL / ay)";
    public static final String SGK_ISCI = "SGK primi: işçi payı (%)";
    public static final String ISSIZLIK_ISCI = "İşsizlik primi: işçi payı (%)";
    public static final String SGK_ISVEREN = "SGK primi: işveren payı (%)";
    public static final String ISSIZLIK_ISVEREN = "İşsizlik primi: işveren payı (%)";
    public static final String SGK_INDIRIM = "SGK işveren indirimi (puan)";
    public static final String DAMGA = "Damga vergisi: ücret (%)";
    public static final String GELIR_VERGISI = "Gelir vergisi dilimleri: ücret (tutar=yüzde)";
    public static final String[] ORAN_TURLERI = { YASAL, TICARI, BASVURMA, SURET, PESIN, TAHSIL_ONCE, TAHSIL_HACIZ, TAHSIL_SATIS,
        TAHSIL_MAAS, CEZAEVI, MAKTU, DILIMLER, ASGARI_UCRET, SGK_TAVAN, SGK_ISCI, ISSIZLIK_ISCI, SGK_ISVEREN, ISSIZLIK_ISVEREN,
        SGK_INDIRIM, DAMGA, GELIR_VERGISI };

    private static final String K3095 = "3095 s.K. m.1";
    private static final String K3095_2 = "3095 s.K. m.2, TCMB avans oranı";
    private static final String HARC = "Harçlar K. Genel Tebliği Seri 98 (RG 31.12.2025/33124)";
    private static final String SGK = "5510 s.K. m.81-82 (7566 s.K. ile değişik)";
    private static final String GVK = "GVK m.103, Gelir Vergisi Genel Tebliği Seri 332 (RG 31.12.2025)";
    private static final String AAUT = "Avukatlık Asgari Ücret Tarifesi (RG 03.11.2026/33419)";

    // Tür, geçerlilik başlangıcı, değer, kaynak. Yeni oran yayımlanınca satır silinmez, yeni tarihli satır eklenir.
    // Ticari faizde 3095 m.2'ye göre 31 Aralık oranı, 30 Haziran oranı en az 5 puan farklıysa ikinci yarıda o oran geçerlidir.
    public static final String[][] BASLANGIC_ORANLARI = {
        { YASAL, "2006-01-01", "9", K3095 }, { YASAL, "2024-06-01", "24", K3095 }, { YASAL, "2026-07-31", "31", K3095 + " (7589 s.K. ile değişik)" },
        { TICARI, "2022-01-01", "15.75", K3095_2 }, { TICARI, "2023-01-01", "10.75", K3095_2 }, { TICARI, "2023-07-01", "16.75", K3095_2 },
        { TICARI, "2024-01-01", "44.25", K3095_2 }, { TICARI, "2024-07-01", "51.75", K3095_2 }, { TICARI, "2025-01-01", "49.25", K3095_2 },
        { TICARI, "2025-07-01", "44.25", K3095_2 }, { TICARI, "2026-01-01", "39.75", K3095_2 },
        { BASVURMA, "2026-01-01", "732", HARC }, { SURET, "2026-01-01", "104", HARC }, { PESIN, "2026-01-01", "0.5", "Harçlar K. m.29" },
        { TAHSIL_ONCE, "2026-01-01", "4.55", HARC }, { TAHSIL_HACIZ, "2026-01-01", "9.10", HARC },
        { TAHSIL_SATIS, "2026-01-01", "11.38", HARC }, { TAHSIL_MAAS, "2026-01-01", "4.55", HARC },
        { CEZAEVI, "2026-01-01", "2", "2548 s.K. m.1" },
        { MAKTU, "2026-11-03", "12500", AAUT },
        { DILIMLER, "2026-11-03", "800000=16 800000=15 1600000=14 1600000=13 2400000=11 3200000=8 4000000=5 4800000=3 5600000=2 ustu=1", AAUT },
        { ASGARI_UCRET, "2026-01-01", "33030", "Asgari Ücret Tespit Komisyonu kararı, 2026" }, { SGK_TAVAN, "2026-01-01", "297270", SGK },
        { SGK_ISCI, "2026-01-01", "14", SGK }, { ISSIZLIK_ISCI, "2026-01-01", "1", "4447 s.K. m.49" },
        { SGK_ISVEREN, "2026-01-01", "21.75", SGK }, { ISSIZLIK_ISVEREN, "2026-01-01", "2", "4447 s.K. m.49" },
        { SGK_INDIRIM, "2026-01-01", "2", "5510 s.K. m.81/1-ı (imalat dışı)" }, { DAMGA, "2026-01-01", "0.759", "488 s.K. (1) sayılı tablo" },
        { GELIR_VERGISI, "2026-01-01", "190000=15 210000=20 1100000=27 3800000=35 ustu=40", GVK } };

    // Kanun yolu süreleri (dava dosyası): ad, süre, birim, kanun (adli tatil etkisi buna göre değişir), madde
    public static final String[][] SURELER = {
        { "İstinaf (hukuk)", "2", "Hafta", "HMK", "HMK m.345" },
        { "Temyiz (hukuk)", "2", "Hafta", "HMK", "HMK m.361" },
        { "İstinaf (ceza)", "2", "Hafta", "CMK", "CMK m.273" },
        { "Temyiz (ceza)", "2", "Hafta", "CMK", "CMK m.291" },
        { "İstinaf (idari yargı)", "30", "Gün", "İYUK", "İYUK m.45" },
        { "Temyiz (idari yargı)", "30", "Gün", "İYUK", "İYUK m.46" } };

    // Tarihi her yıl aynı olan resmî tatiller (ay-gün). Dinî bayramların tarihi değiştiği için burada yoktur.
    private static final String[] SABIT_TATILLER = { "01-01", "04-23", "05-01", "05-19", "07-15", "08-30", "10-29" };

    // Kuruşa yuvarlar: 0,005 ve üstü yukarı gider
    public static double yuvarla(double tutar) {
        return BigDecimal.valueOf(tutar).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    // ===================== ORANLAR =====================

    // Bu türün verilen tarihte geçerli satırı; o tarihte henüz oran yoksa null
    private static String[] oranSatiri(String tur, LocalDate tarih) {
        String[] bulunan = null;
        for (String[] o : Veri.oranlar) {
            if (o[0].equals(tur) && o[1].compareTo(tarih.toString()) <= 0
                    && (bulunan == null || o[1].compareTo(bulunan[1]) > 0)) {
                bulunan = o;
            }
        }
        return bulunan;
    }

    // Verilen tarihte geçerli değer. Harç ve tarifede ilk kayıttan önceki tarih için en eski kayıt kullanılır.
    public static double oran(String tur, LocalDate tarih) {
        String[] satir = enYakinSatir(tur, tarih);
        return satir == null ? 0 : Double.parseDouble(satir[2]);
    }

    // Verilen tarihteki oranı bulur. O tarihte oran yoksa aynı türün en eski oranını verir.
    private static String[] enYakinSatir(String tur, LocalDate tarih) {
        String[] satir = oranSatiri(tur, tarih);
        if (satir == null) {
            for (String[] o : Veri.oranlar) {
                if (o[0].equals(tur) && (satir == null || o[1].compareTo(satir[1]) < 0)) {
                    satir = o;
                }
            }
        }
        return satir;
    }

    // Tabloya girilmiş en yeni oranın yılı (yeni yılda oranların güncellenmediğini fark etmek için)
    public static int enYeniOranYili() {
        int yil = 0;
        for (String[] o : Veri.oranlar) {
            yil = Math.max(yil, Integer.parseInt(o[1].substring(0, 4)));
        }
        return yil;
    }

    // Bu türün, verilen tarihte kullanılan oranının yürürlük yılı (yeni yılın oranı girilmemişse fark edilsin diye)
    public static int oranYili(String tur, LocalDate tarih) {
        String[] satir = enYakinSatir(tur, tarih);
        return satir == null ? 0 : Integer.parseInt(satir[1].substring(0, 4));
    }

    // Değeri tek sayı değil "tutar=yüzde" dilimleri olan türler
    public static boolean dilimliMi(String tur) {
        return tur.equals(DILIMLER) || tur.equals(GELIR_VERGISI);
    }

    // Tutarın her dilime düşen parçasını o dilimin yüzdesiyle çarpıp toplar (vekâlet ücreti ve gelir vergisi)
    public static double dilimToplami(String tur, double tutar, LocalDate tarih) {
        String[] satir = enYakinSatir(tur, tarih);
        double toplam = 0;
        double kalan = tutar;
        if (satir != null) {
            for (String parca : satir[2].trim().split(" +")) {
                String[] d = parca.split("=");
                double dilim = d[0].equals("ustu") ? kalan : Math.min(kalan, Double.parseDouble(d[0]));
                toplam += dilim * Double.parseDouble(d[1]) / 100;
                kalan -= dilim;
            }
        }
        return toplam;
    }

    // "Oranlar" penceresinde yazılan değer uygun mu? Uygunsa "" döner.
    public static String oranKontrol(String tur, String deger) {
        if (!dilimliMi(tur)) {
            double sayi = Veri.paraOku(deger);
            return (Double.isNaN(sayi) || sayi < 0) ? "Değer 0 veya daha büyük bir sayı olmalıdır (örnek 31 veya 4,55)." : "";
        }
        String[] parcalar = deger.trim().split(" +");
        for (int i = 0; i < parcalar.length; i++) {
            boolean son = (i == parcalar.length - 1);
            if (!parcalar[i].matches(son ? "ustu=\\d+(\\.\\d+)?" : "\\d+=\\d+(\\.\\d+)?")) {
                return "Dilimler \"800000=16 800000=15 ... ustu=1\" biçiminde yazılmalıdır.";
            }
        }
        return "";
    }

    // ===================== FAİZ =====================

    // Basit faiz: anapara x yıllık oran x gün / 36.500. Oran dönem içinde değişirse dönem parçalara bölünür.
    // Faize faiz yürütülmez (3095 m.3). Tabloda oranı bulunmayan günler hesaba katılmaz ve uyarilar listesine yazılır.
    public static double faiz(double anapara, String faizTuru, double sabitOran, LocalDate bas, LocalDate bit, ArrayList<String> uyarilar) {
        if (bas == null || bit == null || !bit.isAfter(bas) || anapara <= 0) {
            return 0;
        }
        String tur = faizTuru.startsWith("Yasal") ? YASAL : (faizTuru.startsWith("Ticari") ? TICARI : "");
        if (tur.isEmpty()) {
            if (!faizTuru.startsWith("Sabit")) {
                return 0;                                     // "Faiz yok"
            }
            return yuvarla(anapara * sabitOran * ChronoUnit.DAYS.between(bas, bit) / 36500);
        }
        double toplam = 0;
        LocalDate gun = bas;
        while (gun.isBefore(bit)) {
            // Bu oranın geçerli olduğu son gün bulunur
            LocalDate donemSonu = bit;
            for (String[] o : Veri.oranlar) {
                LocalDate baslangic = LocalDate.parse(o[1]);
                if (o[0].equals(tur) && baslangic.isAfter(gun) && baslangic.isBefore(donemSonu)) {
                    donemSonu = baslangic;
                }
            }
            String[] satir = oranSatiri(tur, gun);
            if (satir == null) {
                String uyari = Veri.tarihYaz(donemSonu.toString()) + " öncesi için \"" + tur + "\" tabloda yok; bu günler hesaba katılmadı.";
                if (uyarilar != null && !uyarilar.contains(uyari)) {
                    uyarilar.add(uyari);
                }
            } else {
                toplam += anapara * Double.parseDouble(satir[2]) * ChronoUnit.DAYS.between(gun, donemSonu) / 36500;
            }
            gun = donemSonu;
        }
        return yuvarla(toplam);
    }

    // Tabloda ve formda görünen oran yazısı: "% 31" (takip tarihinde geçerli oran)
    public static String oranYaz(String faizTuru, double sabitOran, LocalDate tarih) {
        if (tarih == null) {
            tarih = LocalDate.now();
        }
        double oran = 0;
        if (faizTuru.startsWith("Yasal")) {
            oran = oranSatiri(YASAL, tarih) == null ? 0 : oran(YASAL, tarih);
        } else if (faizTuru.startsWith("Ticari")) {
            oran = oranSatiri(TICARI, tarih) == null ? 0 : oran(TICARI, tarih);
        } else if (faizTuru.startsWith("Sabit")) {
            oran = sabitOran;
        }
        return oran == 0 ? "" : "%" + Veri.sayiYaz(oran).replace(".", ",");
    }

    // ===================== VEKÂLET ÜCRETİ =====================

    // İcra takibinde tarifeye göre vekâlet ücreti: dilimlere göre nispi ücret, maktu ücretten az ve takip miktarından çok olamaz
    // (Avukatlık Asgari Ücret Tarifesi m.11 ve üçüncü kısım)
    public static double vekaletUcreti(double takipMiktari, LocalDate tarih) {
        if (takipMiktari <= 0) {
            return 0;
        }
        double ucret = Math.max(dilimToplami(DILIMLER, takipMiktari, tarih), oran(MAKTU, tarih));
        return yuvarla(Math.min(ucret, takipMiktari));
    }

    // ===================== SERBEST MESLEK MAKBUZU =====================

    // Sonuç sırası: brüt ücret, stopaj, KDV, net ücret (brüt - stopaj), müşteriden tahsil edilecek
    public static double[] makbuz(double tutar, String tutarTuru, double stopajOrani, double kdvOrani) {
        double brut = tutar;
        if (tutarTuru.startsWith("Net")) {
            brut = tutar / (1 - stopajOrani / 100);
        } else if (tutarTuru.startsWith("KDV")) {
            brut = tutar / (1 + kdvOrani / 100);
        }
        brut = yuvarla(brut);
        double stopaj = yuvarla(brut * stopajOrani / 100);
        // KDV dahil yazılan tutarda KDV kalan kısımdır; böylece brüt + KDV yazılan tutarı kuruşu kuruşuna verir
        double kdv = yuvarla(tutarTuru.startsWith("KDV") ? tutar - brut : brut * kdvOrani / 100);
        return new double[] { brut, stopaj, kdv, yuvarla(brut - stopaj), yuvarla(brut + kdv - stopaj) };
    }

    private static final String[] BIRLER = { "", "BİR", "İKİ", "ÜÇ", "DÖRT", "BEŞ", "ALTI", "YEDİ", "SEKİZ", "DOKUZ" };
    private static final String[] ONLAR = { "", "ON", "YİRMİ", "OTUZ", "KIRK", "ELLİ", "ALTMIŞ", "YETMİŞ", "SEKSEN", "DOKSAN" };
    private static final String[] BASAMAKLAR = { "", "BİN", "MİLYON", "MİLYAR" };

    // Tutarı yazıyla verir: 4900 -> "DÖRT BİN DOKUZ YÜZ TÜRK LİRASI SIFIR KURUŞ"
    public static String yaziyla(double tutar) {
        long kurus = BigDecimal.valueOf(tutar).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValue();
        return sayiYazi(kurus / 100) + " TÜRK LİRASI " + sayiYazi(kurus % 100) + " KURUŞ";
    }

    // Sayı sağdan üçer üçer ayrılır; her üçlü okunup yanına basamağının adı (bin, milyon...) yazılır
    private static String sayiYazi(long sayi) {
        if (sayi == 0) {
            return "SIFIR";
        }
        String sonuc = "";
        for (int b = 0; sayi > 0; b++) {
            int uclu = (int) (sayi % 1000);
            sayi = sayi / 1000;
            if (uclu == 0) {
                continue;
            }
            String yuz = uclu / 100 == 0 ? "" : (uclu / 100 == 1 ? "" : BIRLER[uclu / 100] + " ") + "YÜZ";
            String parca = (yuz + " " + ONLAR[uclu / 10 % 10] + " " + BIRLER[uclu % 10]).trim().replaceAll(" +", " ");
            if (b == 1 && uclu == 1) {
                parca = "";                         // "BİR BİN" denmez, "BİN" denir
            }
            sonuc = (parca + " " + BASAMAKLAR[b]).trim() + " " + sonuc;
        }
        return sonuc.trim();
    }

    // ===================== YILLIK İZİN (4857 s.K. m.53-56) =====================

    // İşe girişten verilen güne kadar doldurulan her hizmet yılı için hak edilen izin günlerinin toplamı. 5 yıla kadar (5 dahil)
    // 14, 5 yıldan çok 15 yıldan az 20, 15 yıl ve üstü 26 gün; 18 yaş ve altı ile 50 yaş ve üstünde en az 20 gün.
    public static int izinHakki(LocalDate giris, LocalDate dogum, LocalDate tarih) {
        int toplam = 0;
        for (int yil = 1; giris != null && !giris.plusYears(yil).isAfter(tarih); yil++) {
            LocalDate yilDonumu = giris.plusYears(yil);
            int gun = yil <= 5 ? 14 : (yil < 15 ? 20 : 26);
            if (dogum != null) {
                long yas = ChronoUnit.YEARS.between(dogum, yilDonumu);
                if (yas <= 18 || yas >= 50) {
                    gun = Math.max(gun, 20);
                }
            }
            toplam += gun;
        }
        return toplam;
    }

    // İzinde geçen gün sayısı (ilk ve son gün dahil). Hafta tatili (pazar) ve resmî tatiller sayılmaz (m.56).
    // Cumartesi, büroda çalışılmıyorsa ve bu kararlaştırılmışsa sayılmayabilir.
    public static int izinGunu(LocalDate bas, LocalDate bit, boolean cumartesiSayilir) {
        int sayac = 0;
        for (LocalDate g = bas; !g.isAfter(bit); g = g.plusDays(1)) {
            boolean tatil = g.getDayOfWeek() == DayOfWeek.SUNDAY || (g.getDayOfWeek() == DayOfWeek.SATURDAY && !cumartesiSayilir)
                    || resmiTatilMi(g);
            sayac += tatil ? 0 : 1;
        }
        return sayac;
    }

    // ===================== SÜRELER =====================

    // Süre türünün satırı (ad, süre, birim, kanun, madde); bulunamazsa null
    public static String[] sureBul(String ad) {
        for (String[] s : SURELER) {
            if (s[0].equals(ad)) {
                return s;
            }
        }
        return null;
    }

    // Hafta sonu veya tarihi sabit resmî tatil mi?
    public static boolean tatilMi(LocalDate gun) {
        if (gun.getDayOfWeek() == DayOfWeek.SATURDAY || gun.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return true;
        }
        return resmiTatilMi(gun);
    }

    private static boolean resmiTatilMi(LocalDate gun) {
        for (String t : SABIT_TATILLER) {
            if (gun.toString().endsWith("-" + t)) {
                return true;
            }
        }
        return false;
    }

    // Sürenin son günü. Tebliğ günü sayılmaz; hafta, ay ve yıl karşılık gelen günde biter (HMK m.92, İİK m.19).
    // Son gün adli tatile rastlarsa kanuna göre uzar, resmî tatile rastlarsa izleyen ilk iş gününe kayar.
    public static LocalDate sonGun(LocalDate teblig, int sure, String birim, String kanun, boolean adliTatilUygula) {
        LocalDate son;
        if (birim.equals("Hafta")) {
            son = teblig.plusWeeks(sure);
        } else if (birim.equals("Ay")) {
            son = teblig.plusMonths(sure);          // Ayda karşılık gelen gün yoksa Java ayın son gününü verir
        } else if (birim.equals("Yıl")) {
            son = teblig.plusYears(sure);
        } else {
            son = teblig.plusDays(sure);
        }
        LocalDate tatilBasi = LocalDate.of(son.getYear(), 7, 20);
        LocalDate tatilSonu = LocalDate.of(son.getYear(), 8, 31);
        if (adliTatilUygula && !son.isBefore(tatilBasi) && !son.isAfter(tatilSonu)) {
            if (kanun.equals("HMK") || kanun.equals("İYUK")) {
                son = tatilSonu.plusDays(7);        // HMK m.104: bir hafta, İYUK m.8: yedi gün
            } else if (kanun.equals("CMK")) {
                son = tatilSonu.plusDays(3);        // CMK m.331: üç gün
            }
        }
        while (tatilMi(son)) {
            son = son.plusDays(1);
        }
        return son;
    }
}
