import java.time.LocalDate;
import java.util.ArrayList;

// TahsilatKurallari: Dosya Muhasebesi'ne yazılan "Borçludan tahsilat" hareketinin icra dosyasına etkisi. Arayüz kodu içermez.
// Borçtan fazla para alınmaz (fazlası "iade edildi" yazılır), borç bitince dosya kapanır,
// dosyayı kapatan ödeme silinir veya azaltılırsa dosya eski durumuna döner.
public class TahsilatKurallari {
    public static final String TAHSILAT = "Borçludan tahsilat";
    public static final String KAPANDI = "İnfaz / kapandı";
    public static final String IADE = "İade Edilen";                       // Formda sorulmaz, program yazar
    private static final String MUVEKKILE = "Müvekkile ödeme";
    private static final String OTOMATIK = "_Otomatik";                    // Programın yazdığı müvekkil ödemesi
    private static final String ONCEKI_DURUM = "_Önceki Durum";            // Dosya ödemeyle kapanmadan önceki durumu
    private static final String ELLE_KAPANAN = "_Elle Kapanan Durum";      // Dosya formda elle kapatılmadan önceki durumu
    public static final String KAPALI_UYARISI = "Bu dosya kapandı; işlem yapılamaz.";

    public static boolean kapaliMi(DosyaKaydi dosya) {
        return dosya.getModulNo() == 4 ? dosya.oku("Durum").startsWith("İnfaz") : dosya.getModulNo() == 5 && dosya.oku("Durum").equals("Kapandı");
    }

    // Kaydın kendisi veya bağlı olduğu dosya kapandıysa o dosya, değilse null.
    // Makbuz ve yetki belgesi dosyanın işlemi sayılmaz; tahsilatın makbuzu dosya kapandıktan sonra da kesilebilir.
    public static DosyaKaydi kapaliDosya(DosyaKaydi k) {
        int no = k.getModulNo();
        DosyaKaydi dosya = null;
        if (no == 4 || no == 5) {
            dosya = k;
        } else if (no == 7 || no == 13 || no == 18 || no == 20) {
            dosya = Veri.dosyaBul(k.oku("Dosya"));
        }
        return dosya != null && kapaliMi(dosya) ? dosya : null;
    }

    // Dosyayı ödeme mi kapattı? Öyleyse ancak o ödeme silinince açılır.
    public static boolean odemeyleKapandiMi(DosyaKaydi dosya) {
        return kapaliMi(dosya) && !dosya.oku(ONCEKI_DURUM).isEmpty();
    }

    // Kapanan dosyanın kayıtları silinemez. Tek istisna: dosyayı kapatan ödeme silinebilir, böylece yanlış kapanan dosya geri açılır.
    public static boolean silinebilirMi(DosyaKaydi k) {
        DosyaKaydi dosya = kapaliDosya(k);
        return dosya == null || (tahsilatMi(k) && odemeyleKapandiMi(dosya));
    }

    // Formda elle kapatılmış dosyayı önceki durumuna döndürür; kaydetmez
    public static void yenidenAc(DosyaKaydi dosya) {
        String onceki = dosya.oku(ELLE_KAPANAN);
        dosya.yaz("Durum", onceki.isEmpty() ? (dosya.getModulNo() == 4 ? "Takip açıldı" : "Derdest") : onceki);
        dosya.yaz(ELLE_KAPANAN, "");
        if (dosya.getModulNo() == 4) {
            dosya.yaz("Kapanış Tarihi", "");
        }
    }

    // Hareketin vekâlet ücretine giden kısmı: borçludan tahsilat önce vekâlet ücretinden düşer, "Vekâlet ücreti tahsilatı" bütünüyle ücrettir
    public static double vekaletPayi(DosyaKaydi hareket) {
        if (tahsilatMi(hareket)) {
            return new KapakHesabi(icraDosyasi(hareket), LocalDate.now()).vekaletPayi(hareket);
        }
        return hareket.oku("İşlem Türü").equals("Vekâlet ücreti tahsilatı") ? hareket.sayi("Tutar") : 0;
    }

    // Hareketin bağlı olduğu icra dosyası; icra dosyasına bağlı değilse null
    public static DosyaKaydi icraDosyasi(DosyaKaydi hareket) {
        DosyaKaydi d = hareket == null ? null : Veri.dosyaBul(hareket.oku("Dosya"));
        return d != null && d.getModulNo() == 4 ? d : null;
    }

    private static boolean tahsilatMi(DosyaKaydi hareket) {
        return hareket != null && hareket.oku("İşlem Türü").equals(TAHSILAT) && icraDosyasi(hareket) != null;
    }

    // Listedeki açık icra dosyalarının bugün kalan borcu; kapanan dosya katılmaz
    public static double acikBorc(ArrayList<DosyaKaydi> dosyalar) {
        double toplam = 0;
        for (DosyaKaydi d : dosyalar) {
            toplam += d.getModulNo() == 4 && !kapaliMi(d) ? new KapakHesabi(d, LocalDate.now()).getKalan() : 0;
        }
        return Hesap.yuvarla(toplam);
    }

    // Hareketin büro gelirine giren vekâlet ücreti, KDV hariç. Aynı dosya için makbuz kesildiyse o ücret zaten makbuzla gelire girmiştir;
    // makbuz kadarı (en eski tahsilattan başlayarak) düşülür ki aynı para iki kez sayılmasın.
    public static double vekaletGeliri(DosyaKaydi hareket) {
        double ucret = vekaletPayi(hareket);
        DosyaKaydi dosya = Veri.dosyaBul(hareket.oku("Dosya"));
        if (ucret == 0 || dosya == null) {
            return MakbuzKurallari.kdvsiz(ucret);
        }
        if (tahsilatMi(hareket) && !MakbuzKurallari.ucretBuronunMu(dosya)) {
            return 0;
        }
        double makbuz = MakbuzKurallari.kesilenTutar(hareket.oku("Dosya"));
        if (makbuz == 0) {
            return MakbuzKurallari.kdvsiz(ucret);
        }
        for (DosyaKaydi k : KapakHesabi.hareketler(dosya, null)) {
            int sira = k.oku("Tarih").compareTo(hareket.oku("Tarih"));
            if (sira < 0 || (sira == 0 && k.getId() < hareket.getId())) {
                makbuz -= vekaletPayi(k);                                   // Makbuzun bu kısmı daha eski tahsilatın karşılığıdır
            }
        }
        return MakbuzKurallari.kdvsiz(Hesap.yuvarla(Math.max(0, ucret - Math.max(0, makbuz))));
    }

    // Borcu biten dosyada paranın dağılımı: { vekâlet ücreti (büro), tahsil harcı (devlet), müvekkilin payı, cezaevi harcı (devlet) }.
    // Asıl alacak, takip öncesi ve sonrası faiz, diğer alacak kalemleri ve masraflar müvekkilindir; cezaevi harcı onun payından kesilir.
    public static double[] dagilim(KapakHesabi h) {
        double pay = Hesap.yuvarla(h.getTahsilat() - h.getVekaletTahsilati() - h.getTahsilHarci() - h.getCezaeviHarci());
        return new double[] { h.getVekaletTahsilati(), h.getTahsilHarci(), Math.max(0, pay), h.getCezaeviHarci() };
    }

    // Borcu ödenip kapanan dosyada müvekkilin henüz ödenmemiş payını "Müvekkile ödeme" olarak yazar, yeniden açılan dosyada geri alır.
    // Eklenen ve çıkarılan hareketleri döndürür; dosyaya yazmaz. Yeniden çağrılınca aynı ödemeyi ikinci kez yazmaz.
    public static ArrayList<DosyaKaydi> muvekkilPayiniYaz() {
        ArrayList<DosyaKaydi> degisenler = new ArrayList<>();
        for (DosyaKaydi dosya : Veri.modulKayitlari(4)) {
            double odenen = 0;
            DosyaKaydi otomatik = null;
            DosyaKaydi son = null;                                          // Son tahsilat; ödeme şekli ondan alınır
            for (DosyaKaydi k : KapakHesabi.hareketler(dosya, null)) {
                boolean programYazdi = k.oku(OTOMATIK).equals("Evet");
                otomatik = programYazdi ? k : otomatik;
                odenen += k.oku("İşlem Türü").equals(MUVEKKILE) && !programYazdi ? k.sayi("Tutar") : 0;
                son = tahsilatMi(k) ? k : son;
            }
            if (!kapaliMi(dosya)) {
                if (otomatik != null) {
                    Veri.dosyalar.remove(otomatik);
                    degisenler.add(otomatik);
                }
                continue;
            }
            KapakHesabi h = new KapakHesabi(dosya, LocalDate.now());
            double pay = Hesap.yuvarla(dagilim(h)[2] - odenen);               // Elle yazılan ödemeler düşülür
            if (son == null || h.getKalan() > 0 || pay <= 0 || !MakbuzKurallari.ucretBuronunMu(dosya)) {
                continue;                                                   // Borcu bitmeden elle kapatılan dosyada ödeme uydurulmaz
            }
            if (otomatik != null) {
                if (otomatik.sayi("Tutar") != pay) {                        // Önceden yazılan tutar hesaba uymuyorsa düzelir
                    otomatik.yaz("Tutar", Veri.sayiYaz(pay));
                    degisenler.add(otomatik);
                }
                continue;
            }
            DosyaKaydi k = new DosyaKaydi(Veri.yeniId(), 13, son.getEkleyen(), Veri.simdi());
            k.yaz("Dosya", "#" + dosya.getId());
            k.yaz("Tarih", MakbuzKurallari.kapanisGunu(dosya));
            k.yaz("İşlem Türü", MUVEKKILE);
            k.yaz("Tutar", Veri.sayiYaz(pay));
            k.yaz("Kalem", "Müvekkilin payı");
            k.yaz("Ödeme Şekli", son.oku("Ödeme Şekli"));
            k.yaz(OTOMATIK, "Evet");
            Veri.dosyalar.add(k);
            degisenler.add(k);
        }
        return degisenler;
    }

    // Borcun biteceği gün: dosyadaki son masraf veya tahsilatın tarihi (bugünden sonrakiler sayılmaz). hareket: kaydedilmemiş hareket veya null
    private static LocalDate sonHareketGunu(DosyaKaydi dosya, DosyaKaydi hareket) {
        LocalDate son = dosya.tarih("Takip Tarihi") == null ? LocalDate.now() : dosya.tarih("Takip Tarihi");
        for (DosyaKaydi h : KapakHesabi.hareketler(dosya, hareket)) {
            boolean sayilir = h.oku("İşlem Türü").equals(TAHSILAT)
                    || (h.oku("İşlem Türü").equals("Masraf") && !h.oku("Kapak Hesabına Ekle").equals("Hayır"));
            LocalDate tarih = h.tarih("Tarih");
            if (sayilir && tarih != null && tarih.isAfter(son) && !tarih.isAfter(LocalDate.now())) {
                son = tarih;
            }
        }
        return son;
    }

    // Kaydedilmemiş hareket de sayılırsa dosyada kalan borç (son hareketin günündeki hesap)
    public static double kalanBorc(DosyaKaydi dosya, DosyaKaydi hareket) {
        return new KapakHesabi(dosya, sonHareketGunu(dosya, hareket), dosya.oku("Tahsil Harcı Aşaması"), hareket).getKalan();
    }

    // Ödemenin yapıldığı günde dosyayı tamamen kapatacak tutar
    public static double kapatmaTutari(DosyaKaydi dosya, DosyaKaydi hareket) {
        DosyaKaydi bos = hareket.kopya();
        bos.yaz("İşlem Türü", TAHSILAT);
        bos.yaz("Tutar", "");
        return kalanBorc(dosya, bos);
    }

    // Yanda gösterilecek hesap: hareket borcu bitiriyorsa o günkü, bitirmiyorsa bugünkü hesap
    public static KapakHesabi hesap(DosyaKaydi dosya, DosyaKaydi hareket) {
        boolean biter = tahsilatMi(hareket) && hareket.sayi("Tutar") > 0 && kalanBorc(dosya, hareket) <= 0;
        return new KapakHesabi(dosya, biter ? sonHareketGunu(dosya, hareket) : LocalDate.now(), dosya.oku("Tahsil Harcı Aşaması"), hareket);
    }

    // Tutar borçtan fazlaysa borç kadarını tutarda bırakır, fazlasını "İade Edilen" alanına yazar
    public static void fazlayiAyir(DosyaKaydi hareket) {
        if (!tahsilatMi(hareket)) {
            hareket.yaz(IADE, "");
            return;
        }
        double gelen = hareket.sayi("Tutar");
        DosyaKaydi eski = Veri.dosyaBul("#" + hareket.getId());
        boolean ayniTutar = eski != null && tahsilatMi(eski) && eski.sayi("Tutar") == gelen;
        double iade = ayniTutar ? eski.sayi(IADE) : 0;                      // Tutarı değişmeyen kayıtta önceki iade korunur
        DosyaKaydi dosya = icraDosyasi(hareket);
        if (gelen > 0 && kalanBorc(dosya, hareket) < 0) {
            // Geçmiş tarihli ödemede tutar azalınca faiz de değişir. Bu yüzden borcu bitiren en küçük tutar,
            // aralık her adımda yarıya indirilerek kuruş kuruş bulunur.
            long az = 0;                                                    // Kuruş
            long cok = Math.round(gelen * 100);
            while (az < cok) {
                long orta = (az + cok) / 2;
                hareket.yaz("Tutar", Veri.sayiYaz(orta / 100.0));
                if (kalanBorc(dosya, hareket) <= 0) {
                    cok = orta;
                } else {
                    az = orta + 1;
                }
            }
            hareket.yaz("Tutar", Veri.sayiYaz(cok / 100.0));
            iade = Hesap.yuvarla(iade + gelen - cok / 100.0);
        }
        hareket.yaz(IADE, iade > 0 ? Veri.sayiYaz(iade) : "");
    }

    // Dosya Muhasebesi kaydının kuralları. Sorun yoksa "" döner; fazla ödeme bu sırada ayrılır.
    public static String kontrol(DosyaKaydi k) {
        if (k.oku("Dosya").isEmpty() && k.oku("Müvekkil").isEmpty()) {
            return "Hareketin hangi dosyaya veya müvekkile ait olduğunu seçin.";
        }
        DosyaKaydi dosya = icraDosyasi(k);
        if (!tahsilatMi(k)) {
            k.yaz(IADE, "");
            return "";
        }
        if (k.tarih("Tarih").isAfter(LocalDate.now())) {
            return "Tahsilat tarihi bugünden sonra olamaz.";
        }
        if (dosya.tarih("Takip Tarihi") != null && k.tarih("Tarih").isBefore(dosya.tarih("Takip Tarihi"))) {
            return "Tahsilat tarihi, takip tarihinden (" + Veri.tarihYaz(dosya.oku("Takip Tarihi")) + ") önce olamaz.";
        }
        double once = k.sayi("Tutar");
        fazlayiAyir(k);
        if (k.sayi("Tutar") == 0) {
            k.yaz("Tutar", Veri.sayiYaz(once));
            k.yaz(IADE, "");
            return "Bu dosyada ödenecek borç kalmamış.";
        }
        return "";
    }

    // Tahsilat eklenince, değişince veya silinince dosyanın durumunu borca göre düzeltir. Durum değiştiyse true döner; kaydetmez.
    public static boolean durumuEsle(DosyaKaydi dosya) {
        double kalan = kalanBorc(dosya, null);
        if (!kapaliMi(dosya) && kalan <= 0) {
            dosya.yaz(ONCEKI_DURUM, dosya.oku("Durum").isEmpty() ? "Takip açıldı" : dosya.oku("Durum"));
            dosya.yaz("Kapanış Tarihi", sonHareketGunu(dosya, null).toString());
            dosya.yaz("Durum", KAPANDI);
            return true;
        }
        if (kapaliMi(dosya) && kalan > 0 && !dosya.oku(ONCEKI_DURUM).isEmpty()) {
            dosya.yaz("Durum", dosya.oku(ONCEKI_DURUM));
            dosya.yaz("Kapanış Tarihi", "");
            dosya.yaz(ONCEKI_DURUM, "");
            return true;
        }
        return false;
    }

    // Borcu bitmeyen icra dosyası elle kapatılamaz. Engel varsa açıklaması, yoksa "" döner.
    public static String kapatmaEngeli(DosyaKaydi dosya) {
        double kalan = kapaliMi(dosya) ? kalanBorc(dosya, null) : 0;
        if (kalan <= 0) {
            return "";
        }
        return "Dosyada " + Veri.para(kalan) + " borç var; borç bitmeden dosya kapatılamaz.\n"
                + "Ödemeyi Dosya Muhasebesi'ne \"" + TAHSILAT + "\" olarak yazın; borç bitince dosya kendiliğinden kapanır.";
    }

    // Durum, dosyanın formunda elle değiştirildiyse kapanış tarihi de ona uyar
    public static void kapanisiDuzelt(DosyaKaydi dosya) {
        DosyaKaydi eski = Veri.dosyaBul("#" + dosya.getId());
        if (kapaliMi(dosya) && eski != null && !kapaliMi(eski)) {
            dosya.yaz(ELLE_KAPANAN, eski.oku("Durum"));
        }
        if (dosya.getModulNo() != 4) {
            return;                                                         // Dava dosyasında kapanış tarihi alanı yoktur
        }
        if (!kapaliMi(dosya)) {
            dosya.yaz("Kapanış Tarihi", "");
            dosya.yaz(ONCEKI_DURUM, "");
        } else if (dosya.oku("Kapanış Tarihi").isEmpty() && (eski == null || !kapaliMi(eski))) {
            dosya.yaz("Kapanış Tarihi", LocalDate.now().toString());
        }
    }
}
