import java.time.LocalDate;
import java.util.ArrayList;

// MakbuzKurallari: Borçludan tahsilat yapılıp kapanan icra dosyasının vekâlet ücreti makbuzunu kendiliğinden hazırlar. Arayüz kodu içermez.
// Dayanak: 311 Seri No'lu Gelir Vergisi Genel Tebliği (RG 27.05.2020/31137):
// m.26/2-3 makbuz borçlu adına düzenlenir; m.25/5 ücret KDV dahil sayılır, KDV iç yüzdeyle ayrılır;
// m.25/1-3 stopajı (%20) yalnızca tevkifat yapmakla yükümlü olan borçlu keser.
public class MakbuzKurallari {
    private static final String KESILDI = "_Makbuz Kesildi";               // İcra dosyasında: bu kapanış için makbuz hazırlandı
    private static final String OTOMATIK = "_Otomatik";                    // Makbuzda: programın kestiği makbuz
    private static final String KDV = "%20";

    // Kapanan dosyalara makbuz keser, yeniden açılan dosyanın otomatik makbuzunu iptal eder.
    // Eklenen ve iptal edilen makbuzları döndürür; dosyaya yazmaz. Yeniden çağrılınca aynı makbuzu ikinci kez kesmez.
    public static ArrayList<DosyaKaydi> esitle() {
        ArrayList<DosyaKaydi> degisenler = new ArrayList<>();
        ArrayList<DosyaKaydi> kapananlar = new ArrayList<>();              // Önce kapanan önce; numaralar tarih sırasıyla verilir
        for (DosyaKaydi d : Veri.modulKayitlari(4)) {
            boolean kesildi = d.oku(KESILDI).equals("Evet");
            if (TahsilatKurallari.kapaliMi(d) && !kesildi) {
                int sira = 0;
                while (sira < kapananlar.size() && kapanisGunu(kapananlar.get(sira)).compareTo(kapanisGunu(d)) <= 0) {
                    sira++;
                }
                kapananlar.add(sira, d);
            } else if (!TahsilatKurallari.kapaliMi(d) && kesildi) {
                d.yaz(KESILDI, "");
                for (DosyaKaydi k : Veri.modulKayitlari(14)) {
                    if (k.oku("Dosya").equals("#" + d.getId()) && k.oku(OTOMATIK).equals("Evet") && k.oku("Durum").equals("Kesildi")) {
                        k.yaz("Durum", "İptal");
                        degisenler.add(k);
                    }
                }
            }
        }
        for (DosyaKaydi d : kapananlar) {
            double tutar = kesilecekTutar(d);
            if (tutar > 0) {
                DosyaKaydi k = hazirla(d, tutar);
                Veri.dosyalar.add(k);
                d.yaz(KESILDI, "Evet");
                degisenler.add(k);
            }
        }
        return degisenler;
    }

    // Borçludan alınan vekâlet ücretinin henüz makbuzu kesilmemiş kısmı (KDV dahil)
    private static double kesilecekTutar(DosyaKaydi dosya) {
        if (!ucretBuronunMu(dosya)) {
            return 0;
        }
        double borcludan = 0;
        double hepsi = 0;                                                  // Elle yazılan "Vekâlet ücreti tahsilatı" ile birlikte
        for (DosyaKaydi h : KapakHesabi.hareketler(dosya, null)) {
            double pay = TahsilatKurallari.vekaletPayi(h);
            hepsi += pay;
            borcludan += h.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) ? pay : 0;
        }
        return Hesap.yuvarla(Math.max(0, Math.min(borcludan, hepsi - kesilenTutar("#" + dosya.getId()))));
    }

    // Büro borçlunun vekiliyse borçlunun ödediği vekâlet ücreti karşı tarafın avukatınındır
    public static boolean ucretBuronunMu(DosyaKaydi dosya) {
        return !dosya.oku("Müvekkil Sıfatı").equals("Borçlu");
    }

    // Dosyaya bağlı kesilmiş makbuzların KDV dahil ücreti
    public static double kesilenTutar(String dosyaBagi) {
        double toplam = 0;
        for (DosyaKaydi k : Veri.modulKayitlari(14)) {
            if (k.oku("Dosya").equals(dosyaBagi) && k.oku("Durum").equals("Kesildi")) {
                double[] h = DosyaKurallari.makbuzHesabi(k);               // brüt, stopaj, KDV, net, tahsil edilecek
                toplam += h[0] + h[2];
            }
        }
        return toplam;
    }

    // KDV dahil alınan ücretin KDV'siz tutarı
    public static double kdvsiz(double tutar) {
        return Hesap.makbuz(tutar, "KDV dahil ücret", 0, 20)[0];
    }

    // Dosya bilgilerinden yeni bir makbuz kaydı hazırlar. Kullanıcının elle yazmasına gerek kalmaz.
    private static DosyaKaydi hazirla(DosyaKaydi dosya, double tutar) {
        DosyaKaydi k = new DosyaKaydi(Veri.yeniId(), 14, Veri.aktifKullanici == null ? "" : Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi());
        String gun = kapanisGunu(dosya);
        String odeme = "";
        for (DosyaKaydi h : KapakHesabi.hareketler(dosya, null)) {
            odeme = h.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) ? h.oku("Ödeme Şekli") : odeme;
        }
        k.yaz("Makbuz No", yeniNo(gun.substring(0, 4)));
        k.yaz("Tarih", gun);
        k.yaz("Düzenleme Saati", gun.equals(LocalDate.now().toString()) ? Veri.simdi().substring(11, 16) : "");
        k.yaz("Durum", "Kesildi");
        k.yaz("Müşteri Adı / Unvanı", dosya.oku("Borçlu"));
        k.yaz("Müşteri TCKN / VKN", dosya.oku("Borçlu TCKN / VKN"));
        k.yaz("Müşteri Adresi", dosya.oku("Borçlu Adresi"));
        k.yaz("Dosya", "#" + dosya.getId());
        k.yaz("Hizmet Açıklaması", dosya.oku("Dosya No") + " E. icra vekâlet ücreti");
        k.yaz("Tutar", Veri.sayiYaz(tutar));
        k.yaz("Tutar Türü", "KDV dahil ücret");
        k.yaz("Stopaj", tuzelMi(dosya) ? "%20" : "Yok");
        k.yaz("KDV Oranı", KDV);
        k.yaz("Ödeme Şekli", odeme.startsWith("UYAP") ? "Diğer" : odeme);
        k.yaz(OTOMATIK, "Evet");
        return k;
    }

    // Dosyanın kapandığı gün; yazılmamışsa son tahsilatın günü
    static String kapanisGunu(DosyaKaydi dosya) {
        String gun = dosya.oku("Kapanış Tarihi");
        if (gun.isEmpty()) {
            for (DosyaKaydi h : KapakHesabi.hareketler(dosya, null)) {
                boolean sonraki = h.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) && h.oku("Tarih").compareTo(gun) > 0;
                gun = sonraki ? h.oku("Tarih") : gun;
            }
        }
        return gun.isEmpty() ? LocalDate.now().toString() : gun;
    }

    // Borçlu şirket veya kurum mu? Vergi numarası 10, T.C. kimlik numarası 11 hanelidir; numara yoksa unvana bakılır.
    private static boolean tuzelMi(DosyaKaydi dosya) {
        int hane = dosya.oku("Borçlu TCKN / VKN").length();
        if (hane == 10 || hane == 11) {
            return hane == 10;
        }
        String ad = Veri.kucuk(dosya.oku("Borçlu"));
        for (String ek : new String[] { "a.ş", "ltd", "şti", "limited", "anonim", "kooperatif", "bankası", "belediye", "bakanlı", "üniversite" }) {
            if (ad.contains(ek)) {
                return true;
            }
        }
        return false;
    }

    // Yılın sıradaki makbuz numarası: 2026-001, 2026-002 ...
    private static String yeniNo(String yil) {
        int enBuyuk = 0;
        for (DosyaKaydi k : Veri.modulKayitlari(14)) {
            if (k.oku("Makbuz No").matches(yil + "-\\d{1,6}")) {
                enBuyuk = Math.max(enBuyuk, Integer.parseInt(k.oku("Makbuz No").substring(5)));
            }
        }
        return yil + "-" + String.format("%03d", enBuyuk + 1);
    }
}
