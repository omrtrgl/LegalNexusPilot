import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

// DosyaKurallari: Alanlar sınıfındaki ekranların kayıt kuralları, hesaplanan tarihleri ve özetleri. Arayüz kodu içermez.
public class DosyaKurallari {

    // ===================== KAYDETMEDEN ÖNCEKİ DENETİM =====================

    // Boş bırakılan hesaplı alanlar doldurulur ve modülün kuralları denetlenir. Sorun yoksa "" döner.
    public static String kuralKontrol(DosyaKaydi k) {
        if (k.getModulNo() != 4 && k.getModulNo() != 5 && TahsilatKurallari.kapaliDosya(k) != null) {
            return TahsilatKurallari.KAPALI_UYARISI;                        // Kapanan dosyaya haciz, hareket, talep veya mazeret bağlanamaz
        }
        switch (k.getModulNo()) {
            case 4:
                return icraKontrol(k);
            case 5:
                String hata = dosyaNoKontrol(k, "Mahkeme", "Esas No");
                if (hata.isEmpty()) {
                    sonGunYaz(k);
                    TahsilatKurallari.kapanisiDuzelt(k);
                }
                return hata;
            case 7:
                sonGunYaz(k);
                return "";
            case 10:
                return MuvekkilEkrani.kuralKontrol(k);
            case 11:
                return PersonelKurallari.personelKontrol(k);
            case 12:
                return bordroKontrol(k);
            case 13:
                return TahsilatKurallari.kontrol(k);
            case 14:
                return makbuzKontrol(k);
            case 15:
                if (k.oku("Ödeme Durumu").equals("Ödenecek") && k.oku("Son Ödeme Tarihi").isEmpty()) {
                    return "Ödenecek giderde \"Son Ödeme Tarihi\" yazılmalıdır.";
                }
                return "";
            case 19:
                if (k.oku("Tevkil Yetkisi").equals("Yok")) {
                    return "Vekâletnamede başkasını tevkil yetkisi yoksa yetki belgesi verilemez (Avukatlık K. m.56).";
                }
                if (k.tarih("Geçerlilik Bitişi") != null && k.tarih("Geçerlilik Bitişi").isBefore(k.tarih("Belge Tarihi"))) {
                    return "Geçerlilik bitişi belge tarihinden önce olamaz.";
                }
                return "";
            case 20:
                return mazeretKontrol(k);
            case Veri.IZIN_KAYDI:
                return PersonelKurallari.izinKontrol(k);
            default:
                return "";
        }
    }

    // Hesaplanan son günün yazıldığı alan
    private static String sonGunAlani(DosyaKaydi k) {
        return k.getModulNo() == 5 ? "Kanun Yolu Son Günü" : "Satış İsteme Son Günü";
    }

    // Modülün bilgilerinden hesaplanan son gün ("2026-12-18"); hesaplanamıyorsa ""
    private static String hesaplananSonGun(DosyaKaydi k) {
        LocalDate tarih = null;
        switch (k.getModulNo()) {
            case 5:
                tarih = kanunYoluSonGunu(k);
                break;
            case 7:
                tarih = satisSonGunu(k);
                break;
            default:
                break;
        }
        return tarih == null ? "" : tarih.toString();
    }

    // Son gün boşsa hesaplanan tarih yazılır. Doluysa ve önceki kayıtta da hesaptan gelmişse yeniden hesaplanır:
    // tebliğ tarihi düzeltildiğinde son gün eski tarihte kalmamalıdır. Elle yazılan tarihe dokunulmaz.
    private static void sonGunYaz(DosyaKaydi k) {
        String alan = sonGunAlani(k);
        DosyaKaydi eski = Veri.dosyaBul("#" + k.getId());
        boolean hesaptanGelmis = eski != null && k.oku(alan).equals(eski.oku(alan)) && hesaplananSonGun(eski).equals(eski.oku(alan));
        if (k.oku(alan).isEmpty() || hesaptanGelmis) {
            k.yaz(alan, hesaplananSonGun(k));
        }
    }

    // Elle yazılan son gün hesaplanandan geç ise açıklaması; her kayıtta tekrarlanmasın diye yalnızca tarih veya hesap değişince sorulur
    private static String gecSonGun(DosyaKaydi k) {
        String yazilan = k.oku(sonGunAlani(k));
        String hesap = hesaplananSonGun(k);
        DosyaKaydi eski = Veri.dosyaBul("#" + k.getId());
        boolean ayni = eski != null && yazilan.equals(eski.oku(sonGunAlani(k))) && hesap.equals(hesaplananSonGun(eski));
        if (hesap.isEmpty() || yazilan.compareTo(hesap) <= 0 || ayni) {
            return "";
        }
        return "Yazılan son gün (" + Veri.tarihYaz(yazilan) + "), hesaplanan son günden (" + Veri.tarihYaz(hesap) + ") sonra.\n";
    }

    // İcra dosyası kaydedilmeden önceki kontroller. Hata varsa mesajını, yoksa boş yazı döndürür.
    private static String icraKontrol(DosyaKaydi k) {
        String hata = dosyaNoKontrol(k, "İcra Dairesi", "Dosya No");
        LocalDate takip = k.tarih("Takip Tarihi");
        if (!hata.isEmpty()) {
            return hata;
        }
        if (k.tarih("Faiz Başlangıç Tarihi") != null && k.tarih("Faiz Başlangıç Tarihi").isAfter(takip)) {
            return "Faiz başlangıç tarihi takip tarihinden sonra olamaz.";
        }
        if (k.tarih("Tebliğ Tarihi") != null && k.tarih("Tebliğ Tarihi").isBefore(takip)) {
            return "Tebliğ tarihi takip tarihinden önce olamaz.";
        }
        boolean onceEksik = k.oku("Takip Öncesi Faiz").startsWith("Sabit") && k.sayi("Takip Öncesi Sabit Oran (%)") == 0;
        boolean sonraEksik = k.oku("Takip Sonrası Faiz").startsWith("Sabit") && k.sayi("Takip Sonrası Sabit Oran (%)") == 0;
        if (onceEksik || sonraEksik) {
            return "\"Sabit oran\" seçildi; yıllık faiz oranını da yazın.";
        }
        hata = TahsilatKurallari.kapatmaEngeli(k);
        if (!hata.isEmpty()) {
            return hata;
        }
        TahsilatKurallari.kapanisiDuzelt(k);
        return "";
    }

    // Dosya numarası yıl/numara biçiminde olmalı ve aynı dairede ikinci kez kaydedilmemelidir
    private static String dosyaNoKontrol(DosyaKaydi k, String yerAdi, String noAdi) {
        if (!k.oku(noAdi).matches("\\d{4}/\\d+")) {
            return "\"" + noAdi + "\" yıl/numara biçiminde olmalıdır (örnek 2026/1254).";
        }
        for (DosyaKaydi d : Veri.modulKayitlari(k.getModulNo())) {
            if (d.getId() != k.getId() && d.oku(noAdi).equals(k.oku(noAdi)) && Veri.kucuk(d.oku(yerAdi)).equals(Veri.kucuk(k.oku(yerAdi)))) {
                return "Bu dosya zaten kayıtlı: " + dosyaAdi(d);
            }
        }
        return "";
    }

    // Makbuz kontrolü. Boş müşteri bilgilerini müvekkilden doldurur, aynı makbuz numarasına izin vermez.
    private static String makbuzKontrol(DosyaKaydi k) {
        Muvekkil m = Veri.muvekkilBul(k.oku("Müvekkil"));
        if (m != null) {
            bosuDoldur(k, "Müşteri Adı / Unvanı", m.getAdSoyad());
            bosuDoldur(k, "Müşteri TCKN / VKN", m.ekOku("TCKN / VKN"));
            bosuDoldur(k, "Müşteri Vergi Dairesi", m.ekOku("Vergi Dairesi"));
            bosuDoldur(k, "Müşteri Adresi", m.getAdres().replace("\n", " "));
        }
        if (k.oku("Müşteri Adı / Unvanı").isEmpty()) {
            return "Müvekkil seçin veya müşterinin adını yazın.";
        }
        for (DosyaKaydi d : Veri.modulKayitlari(14)) {
            if (d.getId() != k.getId() && Veri.kucuk(d.oku("Makbuz No")).equals(Veri.kucuk(k.oku("Makbuz No")))) {
                return "\"" + k.oku("Makbuz No") + "\" numaralı makbuz zaten kayıtlı.";
            }
        }
        return "";
    }

    // Bordro kontrolü. Ayın personelin çalıştığı döneme uyduğuna ve aynı ayın iki kez girilmediğine bakar.
    private static String bordroKontrol(DosyaKaydi k) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        if (p != null && PersonelKurallari.kurucuMu(p)) {
            return "Kurucu Avukat işverendir; bordro çalışanlar için düzenlenir.";
        }
        LocalDate ayBasi = BordroHesabi.donem(k);
        if (p != null && p.tarih("İşe Giriş Tarihi") != null && ayBasi.plusMonths(1).minusDays(1).isBefore(p.tarih("İşe Giriş Tarihi"))) {
            return "Bu ay, personelin işe giriş tarihinden (" + Veri.tarihYaz(p.oku("İşe Giriş Tarihi")) + ") önce.";
        }
        if (p != null && p.tarih("İşten Ayrılış Tarihi") != null && ayBasi.isAfter(p.tarih("İşten Ayrılış Tarihi"))) {
            return "Bu ay, personelin işten ayrıldığı tarihten (" + Veri.tarihYaz(p.oku("İşten Ayrılış Tarihi")) + ") sonra.";
        }
        // Personelin son bordrosu bulunur; ücret boşsa oradan alınır
        DosyaKaydi sonuncu = null;
        for (DosyaKaydi d : Veri.modulKayitlari(12)) {
            if (d.getId() == k.getId() || !d.oku("Personel").equals(k.oku("Personel"))) {
                continue;
            }
            if (BordroHesabi.donem(d).equals(BordroHesabi.donem(k))) {
                return "Bu personelin " + k.oku("Ay") + " " + k.oku("Yıl") + " bordrosu zaten var.";
            }
            if (sonuncu == null || BordroHesabi.donem(d).isAfter(BordroHesabi.donem(sonuncu))) {
                sonuncu = d;
            }
        }
        if (sonuncu != null) {
            bosuDoldur(k, "Brüt Aylık Ücret", sonuncu.oku("Brüt Aylık Ücret"));
        }
        if (k.sayi("Brüt Aylık Ücret") == 0) {
            return "\"Brüt Aylık Ücret\" yazılmalıdır; bu personelin ücreti alınacak önceki bordrosu yok.";
        }
        if (p != null && BordroHesabi.calisilanGun(p, ayBasi) == 0) {
            return "Bu ay personelin ücret alacağı gün yok; ayın tamamında ücretsiz izinli görünüyor.";
        }
        if (k.sayi("Çalışılan Gün") > 30) {
            return "Çalışılan gün en çok 30 olabilir; tam ay 30 gün sayılır.";
        }
        return "";
    }

    // Mazeret dilekçesi kontrolü. Duruşma tarihi boşsa dava dosyasından alınır.
    private static String mazeretKontrol(DosyaKaydi k) {
        DosyaKaydi dava = Veri.dosyaBul(k.oku("Dosya"));
        if (k.oku("Duruşma Tarihi").isEmpty() && dava != null) {
            k.yaz("Duruşma Tarihi", dava.oku("Sonraki Duruşma"));
            bosuDoldur(k, "Duruşma Saati", dava.oku("Duruşma Saati"));
        }
        if (k.oku("Duruşma Tarihi").isEmpty()) {
            return "\"Duruşma Tarihi\" yazılmalıdır; dava dosyasında sonraki duruşma tarihi yok.";
        }
        if (k.tarih("Yeni Duruşma Tarihi") != null && !k.tarih("Yeni Duruşma Tarihi").isAfter(k.tarih("Duruşma Tarihi"))) {
            return "Yeni duruşma tarihi, mazeret bildirilen duruşmadan sonra olmalıdır.";
        }
        return "";
    }

    // ===================== PERSONEL VE İZİN =====================

    // İzin kaydının gün sayısı; tarih eksikse 0
    public static int izinGunu(DosyaKaydi k) {
        LocalDate bas = k.tarih("Başlangıç Tarihi");
        LocalDate bit = k.tarih("Bitiş Tarihi");
        if (bas == null || bit == null || bit.isBefore(bas) || bit.isAfter(bas.plusYears(1))) {
            return 0;
        }
        String tur = k.oku("İzin Türü");
        if (tur.equals("Sağlık raporu") || tur.startsWith("Doğum izni") || tur.startsWith("Yol izni")) {
            return (int) ChronoUnit.DAYS.between(bas, bit) + 1;      // Raporda, doğum ve yol izninde her gün sayılır
        }
        return Math.max(0, Hesap.izinGunu(bas, bit, !k.oku("Cumartesi").equals("Sayılmaz")) - (int) k.sayi("Dinî Bayram Günü"));
    }

    // Personelin yıllık izin durumu: { hak edilen toplam gün, kullanılan, kalan }. haric: hesaba katılmayacak izin (düzenlenen kayıt) veya null
    public static int[] izinDurumu(DosyaKaydi personel, DosyaKaydi haric) {
        LocalDate son = personel.tarih("İşten Ayrılış Tarihi") != null ? personel.tarih("İşten Ayrılış Tarihi") : LocalDate.now();
        int hak = Hesap.izinHakki(personel.tarih("İşe Giriş Tarihi"), personel.tarih("Doğum Tarihi"), son);
        int kullanilan = (int) personel.sayi("Önceden Kullanılan İzin");
        for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            boolean yillik = d.oku("İzin Türü").startsWith("Yıllık") && d.oku("Durum").equals("Onaylandı");
            if (yillik && d.oku("Personel").equals("#" + personel.getId()) && (haric == null || d.getId() != haric.getId())) {
                kullanilan += izinGunu(d);
            }
        }
        return new int[] { hak, kullanilan, hak - kullanilan };
    }

    // Çalışma süresi: "3 yıl 2 ay"
    public static String kidem(DosyaKaydi personel) {
        LocalDate bas = personel.tarih("İşe Giriş Tarihi");
        LocalDate son = personel.tarih("İşten Ayrılış Tarihi") != null ? personel.tarih("İşten Ayrılış Tarihi") : LocalDate.now();
        if (bas == null || son.isBefore(bas)) {
            return "-";
        }
        long ay = ChronoUnit.MONTHS.between(bas, son);
        return ay / 12 == 0 ? ay % 12 + " ay" : ay / 12 + " yıl" + (ay % 12 == 0 ? "" : " " + ay % 12 + " ay");
    }

    // Kaydın bağlı olduğu personelin adı; bağ yoksa ""
    public static String personelAdi(DosyaKaydi k) {
        if (k.oku("Personel").isEmpty()) {
            return "";
        }
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        return p == null ? "(silinmiş personel)" : p.oku("Ad Soyad");
    }

    private static void bosuDoldur(DosyaKaydi k, String ad, String deger) {
        if (k.oku(ad).isEmpty()) {
            k.yaz(ad, deger);
        }
    }

    // Kaydı engellemeyen ama avukatın görmesi gereken durumlar (örnek: menfaat çatışması)
    public static String dikkatSorusu(DosyaKaydi k) {
        String soru = gecSonGun(k);
        String karsi = karsiTaraf(k);
        for (Muvekkil m : Veri.muvekkiller) {
            if (!karsi.isEmpty() && Veri.kucuk(m.getAdSoyad().trim()).equals(Veri.kucuk(karsi)) && !k.oku("Müvekkil").equals("#" + m.getId())) {
                soru += "Karşı taraf \"" + karsi + "\" büronun müvekkilleri arasında kayıtlı; menfaat çatışması olabilir (Avukatlık K. m.38).\n";
            }
        }
        if (k.getModulNo() == 12) {
            for (String u : new BordroHesabi(k).getUyarilar()) {
                soru += u + "\n";
            }
        }
        if (k.getModulNo() == 19) {
            Muvekkil m = Veri.muvekkilBul(k.oku("Müvekkil"));
            String bitis = m == null ? "" : m.ekOku("Vekâletname Bitiş Tarihi");
            if (!bitis.isEmpty() && bitis.compareTo(k.oku("Belge Tarihi")) < 0) {
                soru += "Müvekkilin vekâletnamesinin süresi " + Veri.tarihYaz(bitis) + " tarihinde dolmuş görünüyor.\n";
            }
        }
        if (k.getModulNo() == Veri.IZIN_KAYDI) {
            soru += PersonelKurallari.izinSorusu(k);
        }
        return soru.trim();
    }

    // Dosyada müvekkilin karşısında yer alan kişi; icra ve dava dışındaki kayıtlarda ""
    public static String karsiTaraf(DosyaKaydi k) {
        String sifat = k.oku("Müvekkil Sıfatı");
        if (k.getModulNo() == 4) {
            return k.oku(sifat.equals("Borçlu") ? "Alacaklı" : "Borçlu").trim();
        }
        if (k.getModulNo() == 5) {
            boolean davaliTarafi = sifat.equals("Davalı") || sifat.equals("Sanık") || sifat.equals("Şüpheli");
            return k.oku(davaliTarafi ? "Davacı" : "Davalı").trim();
        }
        return "";
    }

    // ===================== HESAPLANAN TARİHLER =====================

    // Adli tatilde de görülen davalarda süre uzamaz (HMK m.103-104): işçinin açtığı dava, nafaka ve velayet, ivedi işler
    // (icra mahkemesi, İİK m.18). Emin olunamayan durumda uzatılmamış, yani erken olan gün verilir.
    private static boolean tatildeGorulurMu(DosyaKaydi dava) {
        String tur = dava == null ? "" : dava.oku("Dava Türü");
        return tur.startsWith("İş (") || tur.startsWith("İşe iade") || tur.startsWith("Velayet") || tur.startsWith("İcra mahkemesi");
    }

    private static LocalDate kanunYoluSonGunu(DosyaKaydi k) {
        String[] sure = Hesap.sureBul(k.oku("Kanun Yolu"));
        LocalDate teblig = k.tarih("Gerekçeli Karar Tebliği");
        return (sure == null || teblig == null) ? null : Hesap.sonGun(teblig, Integer.parseInt(sure[1]), sure[2], sure[3],
                !tatildeGorulurMu(k));
    }

    // Hacizden itibaren bir yıl içinde satış istenmezse haciz kalkar (İİK m.106, m.110). Maaş haczinde satış yoktur.
    private static LocalDate satisSonGunu(DosyaKaydi k) {
        LocalDate haciz = k.tarih("Haciz Tarihi");
        return (haciz == null || k.oku("Haciz Türü").startsWith("Maaş")) ? null : Hesap.sonGun(haciz, 1, "Yıl", "İİK", false);
    }

    // İcra takibinde itiraz süresinin (ilamlıda ödeme süresinin) son günü; tebliğ tarihi yoksa null
    public static LocalDate itirazSonGunu(DosyaKaydi k) {
        LocalDate teblig = k.tarih("Tebliğ Tarihi");
        String tur = k.oku("Takip Türü");
        boolean kambiyo = tur.contains("Örnek 10") || tur.contains("Örnek 12");
        boolean yediGun = tur.contains("Örnek 7") || tur.contains("Örnek 4-5") || tur.contains("Örnek 8") || tur.contains("Örnek 9")
                || tur.contains("Örnek 13") || tur.contains("Örnek 14") || tur.contains("Örnek 11");
        if (teblig == null || (!kambiyo && !yediGun)) {
            return null;
        }
        return Hesap.sonGun(teblig, kambiyo ? 5 : 7, "Gün", "İİK", false);
    }

    // Haciz ihbarnamesinde itiraz süresinin (89/3'te 15 günlük sürenin) son günü; ihbarname yoksa null
    public static LocalDate ihbarnameSonGunu(DosyaKaydi k) {
        LocalDate teblig = k.tarih("İhbarname Tebliğ Tarihi");
        String tur = k.oku("İhbarname");
        if (teblig == null || !tur.startsWith("89/")) {
            return null;
        }
        return Hesap.sonGun(teblig, tur.equals("89/3") ? 15 : 7, "Gün", "İİK", false);
    }

    // ===================== EKRANDA GÖRÜNEN YAZILAR =====================

    // Dosyanın kısa adı: "İstanbul 5. İcra Dairesi 2026/1254 - Borçlu Adı"
    public static String dosyaAdi(DosyaKaydi d) {
        if (d.getModulNo() == 4) {
            return (d.oku("İcra Dairesi") + " " + d.oku("Dosya No") + (d.oku("Borçlu").isEmpty() ? "" : " - " + d.oku("Borçlu"))).trim();
        }
        return (d.oku("Mahkeme") + " " + d.oku("Esas No")
                + (d.oku("Davalı").isEmpty() ? "" : " - " + d.oku("Davacı") + " / " + d.oku("Davalı"))).trim();
    }

    // Kayıttaki dosya bağını ("#12") dosyanın adına çevirir
    public static String dosyaYaz(String bag) {
        if (bag.isEmpty()) {
            return "";
        }
        DosyaKaydi d = Veri.dosyaBul(bag);
        return d == null ? "(silinmiş dosya)" : dosyaAdi(d);
    }

    // Kaydın müvekkili: kayıtta seçilmemişse bağlı dosyanın müvekkili; yoksa null
    public static Muvekkil muvekkili(DosyaKaydi k) {
        Muvekkil m = Veri.muvekkilBul(k.oku("Müvekkil"));
        DosyaKaydi d = Veri.dosyaBul(k.oku("Dosya"));
        if (m == null && d != null) {
            m = Veri.muvekkilBul(d.oku("Müvekkil"));
        }
        return m;
    }

    private static String tarihGoster(LocalDate t) {
        return t == null ? "-" : Veri.tarihYaz(t.toString());
    }

    // "%20" yazısından 20, "5/10" yazısından 5 alır; "Yok" 0 sayılır
    private static double yuzde(String metin) {
        if (metin.contains("/")) {
            metin = metin.substring(0, metin.indexOf('/'));
        }
        double sayi = Veri.paraOku(metin.replace("%", ""));
        return Double.isNaN(sayi) ? 0 : sayi;
    }

    // Makbuz kaydının hesabı (sıra: brüt, stopaj, KDV, net, tahsil edilecek)
    public static double[] makbuzHesabi(DosyaKaydi k) {
        return Hesap.makbuz(k.sayi("Tutar"), k.oku("Tutar Türü"), yuzde(k.oku("Stopaj")), yuzde(k.oku("KDV Oranı")));
    }

    // KDV dahil yazılan giderin içindeki KDV
    public static double giderKdv(DosyaKaydi k) {
        double oran = yuzde(k.oku("KDV Oranı"));
        return Hesap.yuvarla(k.sayi("Tutar") * oran / (100 + oran));
    }

    // Formun altındaki özet: yazılan bilgilere göre anında hesaplanır. Hesap gerektirmeyen modülde liste boştur.
    public static ArrayList<String[]> formOzeti(DosyaKaydi k) {
        ArrayList<String[]> o = new ArrayList<>();
        switch (k.getModulNo()) {
            case 4:
                KapakHesabi h = new KapakHesabi(k, LocalDate.now());
                o.add(new String[] { "İşlemiş faiz", Veri.para(h.getIslemisFaiz()) });
                o.add(new String[] { "Takip çıkışı", Veri.para(h.getTakipCikisi()) });
                o.add(new String[] { "Takip sonrası faiz (bugün)", Veri.para(h.getSonrakiFaiz()) });
                o.add(new String[] { "Vekâlet ücreti", Veri.para(h.getVekaletUcreti()) });
                o.add(new String[] { "Tahsil harcı", Veri.para(h.getTahsilHarci()) });
                o.add(new String[] { "Toplam borç (bugün)", Veri.para(h.getToplam()) });
                o.add(new String[] { "Yapılan tahsilat", Veri.para(h.getTahsilat()) });
                o.add(new String[] { "Kalan borç (bugün)", Veri.para(h.getKalan()) });
                o.add(new String[] { "İtiraz / ödeme son günü", tarihGoster(itirazSonGunu(k)) });
                break;
            case 5:
                o.add(new String[] { "Kanun yolu son günü (hesaplanan)", tarihGoster(kanunYoluSonGunu(k)) });
                break;
            case 7:
                o.add(new String[] { "Satış isteme son günü (hesaplanan)", tarihGoster(satisSonGunu(k)) });
                o.add(new String[] { "İhbarnamede son gün", tarihGoster(ihbarnameSonGunu(k)) });
                break;
            case 14:
                double[] m = makbuzHesabi(k);
                String[] adlar = { "Brüt ücret", "Stopaj", "KDV", "Net ücret", "Tahsil edilecek" };
                for (int i = 0; i < adlar.length; i++) {
                    o.add(new String[] { adlar[i], Veri.para(m[i]) });
                }
                break;
            case 11:
                if (PersonelKurallari.kurucuMu(k)) {
                    o.add(new String[] { "Yıllık izin", "İşveren; hesaplanmaz" });
                    break;
                }
                int[] izin = izinDurumu(k, null);
                o.add(new String[] { "Çalışma süresi", kidem(k) });
                o.add(new String[] { "Hak edilen yıllık izin (toplam)", izin[0] + " gün" });
                o.add(new String[] { "Kullanılan", izin[1] + " gün" });
                o.add(new String[] { "Kalan", izin[2] + " gün" });
                break;
            case 12:
                BordroHesabi b = new BordroHesabi(k);
                String odeme = BordroHesabi.odemeGunu(k);
                o.add(new String[] { "Ödeme tarihi", odeme.isEmpty() ? "İşe giriş tarihi yok" : Veri.tarihYaz(odeme) });
                o.add(new String[] { "Brüt kazanç", Veri.para(b.getKazanc()) });
                o.add(new String[] { "SGK + işsizlik (işçi)", Veri.para(b.getSgk() + b.getIssizlik()) });
                o.add(new String[] { "Gelir vergisi", Veri.para(b.getKesilenVergi()) });
                o.add(new String[] { "Damga vergisi", Veri.para(b.getKesilenDamga()) });
                o.add(new String[] { "Önceki ayların matrahı", Veri.para(b.getOncekiMatrah()) });
                o.add(new String[] { "Net ödenecek", Veri.para(b.getNet()) });
                o.add(new String[] { "İşveren maliyeti", Veri.para(b.getMaliyet()) });
                break;
            case 15:
                double kdv = giderKdv(k);
                o.add(new String[] { "KDV hariç", Veri.para(Hesap.yuvarla(k.sayi("Tutar") - kdv)) });
                o.add(new String[] { "KDV", Veri.para(kdv) });
                break;
            case Veri.BURO_BILGISI:
                for (String[] satir : Rapor.karZararOzeti()) {       // Büronun kâr/zarar durumu; yetkisi olmayana boş gelir
                    o.add(satir);
                }
                break;
            case Veri.IZIN_KAYDI:
                DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
                o.add(new String[] { "İzin günü", izinGunu(k) + " gün" });
                o.add(new String[] { "Bu izinden önce kalan yıllık izin", p == null ? "-" : izinDurumu(p, k)[2] + " gün" });
                break;
            default:
                break;
        }
        return o;
    }

    // İcra, dava veya haciz işi sonuçlandı mı?
    public static boolean sonuclandiMi(DosyaKaydi k) {
        String durum = k.oku("Durum");
        switch (k.getModulNo()) {
            case 4:
                return durum.startsWith("İnfaz") || durum.equals("Kapandı");
            case 5:
                return durum.equals("Kesinleşti") || durum.equals("Kapandı");
            default:
                return durum.equals("Satıldı") || durum.startsWith("Kaldırıldı");
        }
    }

    // Raporlar ve Gösterge Paneli'nde toplanan tutar
    public static double raporTutari(DosyaKaydi k) {
        switch (k.getModulNo()) {
            case 4:
            case 17:
                return k.sayi("Asıl Alacak");
            case 5:
                return k.sayi("Dava Değeri");
            case 7:
                return k.sayi("Haciz Miktarı");
            case 13:
                return k.oku("İşlem Türü").equals("Masraf") ? k.sayi("Tutar") : 0;
            case 14:
                return k.oku("Durum").equals("Kesildi") ? makbuzHesabi(k)[0] : 0;
            case 12:
                return k.oku("Durum").equals("Taslak") ? 0 : new BordroHesabi(k).getMaliyet();      // İşverenin ödediği toplam
            case 15:
                return k.sayi("Tutar");
            default:
                return 0;
        }
    }

    // Toplu takip satırında eksik veya hatalı alanlar; satır takip açmaya uygunsa ""
    public static String eksikler(DosyaKaydi k) {
        String sonuc = "";
        for (String[] a : Alanlar.liste(k.getModulNo())) {
            if (a[1].endsWith("*") && k.oku(a[0]).isEmpty()) {
                sonuc += (sonuc.isEmpty() ? "" : ", ") + a[0];
            }
        }
        if (!sonuc.isEmpty()) {
            return "Eksik: " + sonuc;
        }
        return "";
    }
}
