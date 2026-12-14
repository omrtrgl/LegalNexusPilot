import java.time.LocalDate;
import java.util.ArrayList;

// Rapor: Seçilen tarih aralığındaki kayıtlardan hesaplanan bir rapor: özet bilgiler, tablo ve grafik verisi.
// Sayılar hazır tutulmaz, her açılışta kayıtlardan yeniden hesaplanır. Ekranda RaporEkrani, kâğıtta PdfBelgeleri gösterir.
public class Rapor {
    public static final String TOPLAM = "TOPLAM";
    public static final String[] TURLER = { "Genel Özet", "Gelir ve Gider", "İcra Dosyaları", "Dava Dosyaları", "Müvekkiller", "Makbuz ve Vergi",
        "Personel ve İzin", "İş Yükü" };
    // Her rapor, kullandığı ekranların yetkisi varsa listelenir (TURLER ile aynı sırada)
    private static final int[][] GEREKEN_EKRANLAR = { {}, { 12, 13, 14, 15 }, { 4, 13 }, { 5 }, { 4, 5, 10, 13, 14 }, { 14 }, { 11, 12 }, { 3 } };
    private static final String[] AY_ADLARI = BordroHesabi.AYLAR.split("\\|");

    private String baslik;
    private String aciklama = "";
    private String[] sutunlar;
    private ArrayList<Object[]> satirlar = new ArrayList<>();       // Hücre: yazı (String), adet (Integer) veya tutar (Double)
    private ArrayList<String[]> ozet = new ArrayList<>();           // { ad, değer }
    private String grafikBasligi = "";
    private int[] grafikSutunlari = {};                             // Grafiğe çizilen sütunlar (en çok iki)
    private ArrayList<Object[]> grafikSatirlari = null;             // Grafik tablodan farklıysa kendi satırları
    private String[] grafikAdlari = null;                           // ve çubuklarının adları
    private LocalDate bas;
    private LocalDate bit;

    private Rapor(String baslik, LocalDate bas, LocalDate bit) {
        this.baslik = baslik;
        this.bas = bas;
        this.bit = bit;
    }

    public String getBaslik() { return baslik; }
    public String getAciklama() { return aciklama; }
    public String[] getSutunlar() { return sutunlar; }
    public ArrayList<Object[]> getSatirlar() { return satirlar; }
    public ArrayList<String[]> getOzet() { return ozet; }
    public String getGrafikBasligi() { return grafikBasligi; }
    public int[] getGrafikSutunlari() { return grafikSutunlari; }
    public ArrayList<Object[]> getGrafikSatirlari() { return grafikSatirlari == null ? satirlar : grafikSatirlari; }

    // Grafikteki çubukların adları; ayrıca verilmediyse sütun başlıklarıdır
    public String[] getGrafikAdlari() {
        if (grafikAdlari != null) {
            return grafikAdlari;
        }
        String[] adlar = new String[grafikSutunlari.length];
        for (int i = 0; i < adlar.length; i++) {
            adlar[i] = sutunlar[grafikSutunlari[i]];
        }
        return adlar;
    }

    // Bölüm başlığı satırı mı? ("DOSYALAR" gibi: ilk hücre dışında hepsi boştur)
    public static boolean baslikMi(Object[] satir) {
        for (int i = 1; i < satir.length; i++) {
            if (!satir[i].equals("")) {
                return false;
            }
        }
        return true;
    }

    // Giriş yapan kullanıcının görebileceği raporlar
    public static ArrayList<String> acikRaporlar() {
        ArrayList<String> sonuc = new ArrayList<>();
        for (int i = 0; i < TURLER.length; i++) {
            boolean yetki = true;
            for (int ekran : GEREKEN_EKRANLAR[i]) {
                yetki = yetki && Veri.aktifKullanici.yetkisiVarMi(ekran);
            }
            if (yetki) {
                sonuc.add(TURLER[i]);
            }
        }
        return sonuc;
    }

    // Seçilen türde ve tarih aralığında raporu hazırlar.
    public static Rapor olustur(String tur, LocalDate bas, LocalDate bit) {
        Rapor r = new Rapor(tur, bas, bit);
        switch (tur) {
            case "Gelir ve Gider":
                r.gelirGider();
                break;
            case "İcra Dosyaları":
                r.icra();
                break;
            case "Dava Dosyaları":
                r.dava();
                break;
            case "Müvekkiller":
                r.muvekkiller();
                break;
            case "Makbuz ve Vergi":
                r.makbuz();
                break;
            case "Personel ve İzin":
                r.personel();
                break;
            case "İş Yükü":
                r.isYuku();
                break;
            default:
                r.genel();
                break;
        }
        return r;
    }

    // Hücrenin ekranda ve kâğıtta görünen hâli
    public static String yaz(Object hucre) {
        return hucre instanceof Double ? Veri.para((Double) hucre) : "" + hucre;
    }

    // ===================== ORTAK İŞLER =====================

    // Kaydın rapora hangi tarihle gireceği
    private static LocalDate tarihi(DosyaKaydi k) {
        switch (k.getModulNo()) {
            case 4:
                return k.tarih("Takip Tarihi");
            case 5:
                return k.tarih("Dava Tarihi");
            case 7:
                return k.tarih("Haciz Tarihi") != null ? k.tarih("Haciz Tarihi") : k.tarih("Talep Tarihi");
            case 12:
                return BordroHesabi.donem(k);
            case 13:
            case 14:
            case 15:
                return k.tarih("Tarih");
            default:
                return null;
        }
    }

    // Tarih aralığına giren kayıtlar. Tarihi boş kayıt, girildiği günle sayılır ki raporda kaybolmasın.
    private ArrayList<DosyaKaydi> kayitlar(int modulNo) {
        ArrayList<DosyaKaydi> sonuc = new ArrayList<>();
        for (DosyaKaydi k : Veri.modulKayitlari(modulNo)) {
            LocalDate t = tarihi(k);
            if (t == null && k.getZaman().length() >= 10) {
                t = LocalDate.parse(k.getZaman().substring(0, 10));
            }
            if (t != null && !t.isBefore(bas) && !t.isAfter(bit)) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    private static double topla(ArrayList<DosyaKaydi> liste) {
        double toplam = 0;
        for (DosyaKaydi k : liste) {
            toplam += DosyaKurallari.raporTutari(k);
        }
        return Hesap.yuvarla(toplam);
    }

    // Kaydın ay sırası: aralığın ilk ayı 0
    private int aySirasi(DosyaKaydi k) {
        LocalDate t = tarihi(k);
        return (t.getYear() - bas.getYear()) * 12 + t.getMonthValue() - bas.getMonthValue();
    }

    // Aralıktaki aylar: "Ocak 2026", "Şubat 2026"...
    private ArrayList<String> aylar() {
        ArrayList<String> sonuc = new ArrayList<>();
        for (LocalDate t = bas.withDayOfMonth(1); !t.isAfter(bit); t = t.plusMonths(1)) {
            sonuc.add(AY_ADLARI[t.getMonthValue() - 1] + " " + t.getYear());
        }
        return sonuc;
    }

    // Tablonun sonuna TOPLAM satırı ekler; yazı olan sütunlar boş bırakılır
    private void toplamSatiri() {
        if (satirlar.isEmpty()) {
            return;
        }
        Object[] toplam = new Object[sutunlar.length];
        toplam[0] = TOPLAM;
        for (int s = 1; s < sutunlar.length; s++) {
            double t = 0;
            Object ilk = "";                                         // Sütundaki ilk sayı (adet mi, tutar mı?)
            for (Object[] satir : satirlar) {
                t += satir[s] instanceof Number ? ((Number) satir[s]).doubleValue() : 0;
                ilk = !(ilk instanceof Number) && satir[s] instanceof Number ? satir[s] : ilk;
            }
            toplam[s] = ilk instanceof Double ? (Object) Hesap.yuvarla(t) : (ilk instanceof Integer ? (Object) (int) t : "");
        }
        satirlar.add(toplam);
    }

    private void ozetEkle(String ad, Object deger) {
        ozet.add(new String[] { ad, yaz(deger) });
    }

    // ===================== RAPORLAR =====================

    // Büronun özeti: gelir ve gider, dosyalar, görevler. Kullanıcı yetkisi olmayan ekranın satırını görmez.
    private void genel() {
        sutunlar = new String[] { "Konu", "Adet", "Tutar", "Açıklama" };
        boolean para = acikMi(12) && acikMi(13) && acikMi(14) && acikMi(15);
        if (para) {
            double[] t = paraOzeti(bas, bit);
            int makbuz = 0;
            for (DosyaKaydi k : kayitlar(14)) {
                makbuz += k.oku("Durum").equals("Kesildi") ? 1 : 0;
            }
            int bordro = 0;
            for (DosyaKaydi k : kayitlar(12)) {
                bordro += k.oku("Durum").equals("Taslak") ? 0 : 1;
            }
            satirlar.add(new Object[] { "GELİR VE GİDER", "", "", "" });
            int ucret = 0;
            for (DosyaKaydi k : kayitlar(13)) {
                ucret += TahsilatKurallari.vekaletGeliri(k) > 0 ? 1 : 0;
            }
            satirlar.add(new Object[] { "Makbuz Geliri", makbuz, Hesap.yuvarla(t[0] - t[4]), "Kesilen makbuzların net ücreti (brüt - stopaj)" });
            satirlar.add(new Object[] { "Vekâlet Ücreti", ucret, t[4], "Dosyalardan alınan, makbuzu kesilmemiş ücret (KDV hariç)" });
            satirlar.add(new Object[] { "Net Tahsilat", "", t[0], "Makbuz geliri + vekâlet ücreti" });
            satirlar.add(new Object[] { "Büro Giderleri", kayitlar(15).size(), t[1], "KDV dahil" });
            satirlar.add(new Object[] { "Personel Giderleri", bordro, t[2], "Bordroların işverene maliyeti" });
            satirlar.add(new Object[] { "Kâr / Zarar", "", t[3], "Net tahsilat - giderler" });
            ozetEkle("Net Tahsilat", t[0]);
            ozetEkle("Toplam Gider", Hesap.yuvarla(t[1] + t[2]));
            ozetEkle("Kâr / Zarar", t[3]);
        }
        if (acikMi(4) || acikMi(5) || acikMi(7) || acikMi(13)) {
            satirlar.add(new Object[] { "DOSYALAR", "", "", "" });
        }
        if (acikMi(4)) {
            satirlar.add(new Object[] { "İcra Dosyası", kayitlar(4).size(), topla(kayitlar(4)), "Asıl alacak toplamı" });
        }
        if (acikMi(5)) {
            satirlar.add(new Object[] { "Dava Dosyası", kayitlar(5).size(), topla(kayitlar(5)), "Dava değeri toplamı" });
        }
        if (acikMi(7)) {
            satirlar.add(new Object[] { "Haciz", kayitlar(7).size(), topla(kayitlar(7)), "Haciz miktarı toplamı" });
        }
        if (acikMi(4) && acikMi(13)) {
            int adet = 0;
            double tutar = 0;
            for (DosyaKaydi k : kayitlar(13)) {
                boolean tahsilat = k.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT);
                adet += tahsilat ? 1 : 0;
                tutar += tahsilat ? k.sayi("Tutar") : 0;
            }
            satirlar.add(new Object[] { "Borçludan Tahsilat", adet, Hesap.yuvarla(tutar), "Vekâlet ücreti bunun içindedir" });
            int acik = 0;
            for (DosyaKaydi k : Veri.modulKayitlari(4)) {
                acik += TahsilatKurallari.kapaliMi(k) ? 0 : 1;
            }
            satirlar.add(new Object[] { "Açık İcra Dosyası", acik, TahsilatKurallari.acikBorc(Veri.modulKayitlari(4)), "Kalan borç, bugünkü durum" });
        }
        if (acikMi(13)) {
            int masraf = 0;
            for (DosyaKaydi k : kayitlar(13)) {
                masraf += k.oku("İşlem Türü").equals("Masraf") ? 1 : 0;
            }
            satirlar.add(new Object[] { "Dosya Masrafı", masraf, topla(kayitlar(13)), "Müvekkil adına yapılan masraflar" });
        }
        if (acikMi(3)) {
            int tamam = 0;
            int olmayan = 0;
            for (Gorev g : Veri.tumGorevler()) {
                LocalDate t = LocalDate.parse(g.getTarih());
                if (!t.isBefore(bas) && !t.isAfter(bit)) {
                    tamam += g.getDurum().equals("Tamamlandı") ? 1 : 0;
                    olmayan += g.getDurum().equals("Tamamlanmadı") ? 1 : 0;
                }
            }
            satirlar.add(new Object[] { "İŞLER", "", "", "" });
            satirlar.add(new Object[] { "Açık İş", Veri.acikIsSayisi(""), "", "Bugünkü durum" });
            satirlar.add(new Object[] { "Onay Bekleyen", Veri.gorevSayisi("Onay Bekliyor", ""), "", "Açık işlerin içindedir" });
            satirlar.add(new Object[] { "Geciken", Veri.gecikenSayisi(), "", "Açık işlerin içindedir" });
            satirlar.add(new Object[] { "Tamamlanan", tamam, "", "Son tarihi seçilen dönemde olanlar" });
            satirlar.add(new Object[] { "Tamamlanmayan", olmayan, "", "Son tarihi seçilen dönemde olanlar" });
            ozetEkle("Açık İş", Veri.acikIsSayisi(""));
        }
        if (acikMi(10)) {
            int aktif = 0;
            for (Muvekkil m : Veri.muvekkiller) {
                aktif += m.aktifMi() ? 1 : 0;
            }
            satirlar.add(new Object[] { "MÜVEKKİLLER", "", "", "" });
            satirlar.add(new Object[] { "Aktif Müvekkil", aktif, "", "Bugünkü durum" });
            if (!para) {
                ozetEkle("Aktif Müvekkil", aktif);
            }
        }
        if (para) {
            grafikBasligi = "Aylara göre net tahsilat ve gider";
            grafikSatirlari = new Rapor("", bas, bit).gelirGider();
            grafikSutunlari = new int[] { 3, 6 };
            grafikAdlari = new String[] { "Net Tahsilat", "Toplam Gider" };
        } else {
            grafikBasligi = "Konulara göre adet";
            grafikSatirlari = satirlar;
            grafikSutunlari = new int[] { 1 };
        }
        aciklama = "Dönem, kaydın kendi tarihine uygulanır (makbuz, gider, takip, dava veya haciz tarihi). Vergi hesabı değildir.";
    }

    private static boolean acikMi(int ekran) {
        return Veri.aktifKullanici.yetkisiVarMi(ekran);
    }

    // Aralığın parası: { net tahsilat, büro gideri, personel gideri, kâr/zarar, net tahsilatın içindeki vekâlet ücreti }.
    // Net tahsilat: "Kesildi" durumundaki makbuzların net ücreti (brüt - stopaj; KDV devlete ödeneceği için katılmaz)
    // + dosyalardan alınan vekâlet ücreti (KDV hariç). Aynı dosyanın makbuzu kesildiyse o ücret ikinci kez sayılmaz.
    // Gösterge Paneli, Genel Özet ve Gelir ve Gider raporu aynı hesabı kullanır; sayıları bu yüzden birbirini tutar.
    public static double[] paraOzeti(LocalDate bas, LocalDate bit) {
        Rapor r = new Rapor("", bas, bit);
        double tahsilat = 0;
        for (DosyaKaydi k : r.kayitlar(14)) {
            tahsilat += netTahsilat(k);
        }
        double vekalet = 0;
        for (DosyaKaydi k : r.kayitlar(13)) {
            vekalet += TahsilatKurallari.vekaletGeliri(k);
        }
        tahsilat += vekalet;
        double buro = topla(r.kayitlar(15));
        double personel = topla(r.kayitlar(12));
        return new double[] { Hesap.yuvarla(tahsilat), buro, personel, Hesap.yuvarla(tahsilat - buro - personel), Hesap.yuvarla(vekalet) };
    }

    // Bu ayın geliri, gideri ve kârı ile bu yılın kârı: { ad, tutar, zararsa "uyarı" }. Parayı göremeyecek kişiye boş döner.
    public static String[][] karZararOzeti() {
        if (!Veri.aktifKullanici.tamYetkiliMi()) {
            return new String[0][];
        }
        LocalDate bugun = LocalDate.now();
        double[] ay = paraOzeti(bugun.withDayOfMonth(1), bugun.withDayOfMonth(bugun.lengthOfMonth()));
        double[] yil = paraOzeti(bugun.withDayOfYear(1), bugun.withDayOfYear(bugun.lengthOfYear()));
        String ayAdi = Veri.AYLAR[bugun.getMonthValue() - 1];
        return new String[][] { { ayAdi + " Geliri (net tahsilat)", Veri.para(ay[0]) }, { ayAdi + " Gideri (maaşlar dahil)", Veri.para(Hesap.yuvarla(ay[1] + ay[2])) },
            karZararYaz(ayAdi, ay[3]), karZararYaz("" + bugun.getYear(), yil[3]) };
    }

    private static String[] karZararYaz(String donem, double tutar) {
        return tutar < 0 ? new String[] { donem + " Zararı", Veri.para(tutar), "uyarı" } : new String[] { donem + " Kârı", Veri.para(tutar) };
    }

    private static double netTahsilat(DosyaKaydi makbuz) {
        return makbuz.oku("Durum").equals("Kesildi") ? DosyaKurallari.makbuzHesabi(makbuz)[3] : 0;
    }

    // Ay ay net tahsilat, giderler ve kâr/zarar. Satırlar Genel Özet'in grafiğinde de kullanılır.
    private ArrayList<Object[]> gelirGider() {
        sutunlar = new String[] { "Ay", "Makbuz Geliri", "Vekâlet Ücreti", "Net Tahsilat", "Büro Gideri", "Personel Gideri", "Toplam Gider", "Kâr / Zarar" };
        LocalDate ay = bas;
        for (String ad : aylar()) {
            LocalDate aySonu = ay.withDayOfMonth(ay.lengthOfMonth());
            double[] t = paraOzeti(ay, aySonu.isAfter(bit) ? bit : aySonu);
            satirlar.add(new Object[] { ad, Hesap.yuvarla(t[0] - t[4]), t[4], t[0], t[1], t[2], Hesap.yuvarla(t[1] + t[2]), t[3] });
            ay = aySonu.plusDays(1);
        }
        toplamSatiri();
        Object[] son = satirlar.get(satirlar.size() - 1);
        ozetEkle("Net Tahsilat", son[3]);
        ozetEkle("Vekâlet Ücreti", son[2]);
        ozetEkle("Toplam Gider", son[6]);
        ozetEkle("Kâr / Zarar", son[7]);
        grafikBasligi = "Aylara göre net tahsilat ve gider";
        grafikSutunlari = new int[] { 3, 6 };
        aciklama = "Net tahsilat: durumu \"Kesildi\" olan makbuzların net ücreti (brüt - stopaj, KDV hariç) ve dosyalardan alınan, makbuzu kesilmemiş vekâlet ücreti (KDV hariç); "
                + "aynı dosyanın makbuzu kesildiyse ücret bir kez sayılır. Gider: KDV dahil büro gideri ve taslak olmayan "
                + "bordroların işverene maliyeti. Dosya masrafları müvekkile ait olduğu için katılmaz. Vergi hesabı değildir.";
        return satirlar;
    }

    // Takip durumuna göre dosya, alacak ve tahsilat
    private void icra() {
        sutunlar = new String[] { "Durum", "Dosya", "Asıl Alacak", "Tahsilat", "Vekâlet Ücreti", "Kalan Borç", "Masraf" };
        ArrayList<DosyaKaydi> dosyalar = kayitlar(4);
        double alacak = 0;
        double tahsilat = 0;
        double ucret = 0;
        for (String durum : Alanlar.ICRA_DURUMLARI.split("\\|")) {
            int adet = 0;
            double a = 0;
            double t = 0;
            double m = 0;
            double v = 0;
            ArrayList<DosyaKaydi> durumdakiler = new ArrayList<>();
            for (DosyaKaydi k : dosyalar) {
                if (k.oku("Durum").equals(durum)) {
                    adet++;
                    durumdakiler.add(k);
                    for (DosyaKaydi h : KapakHesabi.hareketler(k, null)) {
                        v += TahsilatKurallari.vekaletPayi(h);
                    }
                    a += k.sayi("Asıl Alacak");
                    t += hareketToplami("#" + k.getId(), "Borçludan tahsilat");
                    m += hareketToplami("#" + k.getId(), "Masraf");
                }
            }
            if (adet > 0) {
                satirlar.add(new Object[] { durum, adet, Hesap.yuvarla(a), Hesap.yuvarla(t), Hesap.yuvarla(v),
                    TahsilatKurallari.acikBorc(durumdakiler), Hesap.yuvarla(m) });
            }
            alacak += a;
            tahsilat += t;
            ucret += v;
        }
        toplamSatiri();
        ozetEkle("Asıl alacak", Hesap.yuvarla(alacak));
        ozetEkle("Borçludan tahsilat", Hesap.yuvarla(tahsilat));
        ozetEkle("Alınan vekâlet ücreti", Hesap.yuvarla(ucret));
        ozetEkle("Kalan borç", TahsilatKurallari.acikBorc(dosyalar));
        ozetEkle("Takip dosyası", dosyalar.size());        // Ekranda ilk dört bilgi görünür; hepsi PDF ve Excel'dedir
        ozetEkle("Tahsilat / asıl alacak", alacak == 0 ? "-" : "%" + Math.round(tahsilat * 100 / alacak));
        grafikBasligi = "Takip durumuna göre asıl alacak ve tahsilat";
        grafikSutunlari = new int[] { 2, 3 };
        aciklama = "Takip tarihi seçilen aralıkta olan dosyalar. Tahsilat ve masraf, bu dosyalar için Dosya Muhasebesi'ne yazılan bütün hareketlerdir. "
                + "Vekâlet ücreti tahsilatın içindedir. Kalan borç bugünkü hesaptır, kapanan dosyada sıfırdır.";
    }

    // Dosyaya yazılmış, verilen türdeki muhasebe hareketlerinin toplamı
    private static double hareketToplami(String dosya, String tur) {
        double toplam = 0;
        for (DosyaKaydi k : Veri.modulKayitlari(13)) {
            if (k.oku("Dosya").equals(dosya) && k.oku("İşlem Türü").equals(tur)) {
                toplam += k.sayi("Tutar");
            }
        }
        return toplam;
    }

    // Dava türüne göre dosya sayısı ve dava değeri
    private void dava() {
        sutunlar = new String[] { "Dava Türü", "Dosya", "Devam Eden", "Sonuçlanan", "Dava Değeri" };
        ArrayList<DosyaKaydi> davalar = kayitlar(5);
        int durusma = 0;
        for (DosyaKaydi k : davalar) {
            String tur = k.oku("Dava Türü");
            boolean bitti = DosyaKurallari.sonuclandiMi(k);
            Object[] satir = null;
            for (Object[] s : satirlar) {
                if (s[0].equals(tur)) {
                    satir = s;
                }
            }
            if (satir == null) {
                satir = new Object[] { tur, 0, 0, 0, 0.0 };
                satirlar.add(satir);
            }
            satir[1] = (Integer) satir[1] + 1;
            satir[bitti ? 3 : 2] = (Integer) satir[bitti ? 3 : 2] + 1;
            satir[4] = Hesap.yuvarla((Double) satir[4] + k.sayi("Dava Değeri"));
            durusma += k.tarih("Sonraki Duruşma") != null && !k.tarih("Sonraki Duruşma").isBefore(LocalDate.now()) ? 1 : 0;
        }
        toplamSatiri();
        ozetEkle("Dava dosyası", davalar.size());
        ozetEkle("Günü belli duruşma", durusma);
        ozetEkle("Dava değeri", topla(davalar));
        grafikBasligi = "Dava türüne göre devam eden ve sonuçlanan";
        grafikSutunlari = new int[] { 2, 3 };
        aciklama = "Dava tarihi seçilen aralıkta olan dosyalar. Sonuçlanan: durumu \"Kesinleşti\" veya \"Kapandı\" olanlar.";
    }

    // Müvekkil başına dosya sayısı ve para hareketi
    private void muvekkiller() {
        sutunlar = new String[] { "Müvekkil", "İcra Dosyası", "Dava Dosyası", "Kesilen Makbuz (brüt)", "Vekâlet Ücreti", "Dosya Masrafı", "Alınan Avans", "Avans Bakiyesi" };
        ArrayList<DosyaKaydi> icralar = kayitlar(4);
        ArrayList<DosyaKaydi> davalar = kayitlar(5);
        ArrayList<DosyaKaydi> makbuzlar = kayitlar(14);
        ArrayList<DosyaKaydi> hareketler = kayitlar(13);
        double makbuzToplami = 0;
        ArrayList<Muvekkil> liste = new ArrayList<>(Veri.muvekkiller);
        liste.add(null);                                             // Müvekkili seçilmemiş kayıtlar da toplama girsin
        for (Muvekkil m : liste) {
            double masraf = 0;
            double avans = 0;
            double ucret = 0;
            for (DosyaKaydi k : hareketler) {
                if (DosyaKurallari.muvekkili(k) == m) {
                    ucret += TahsilatKurallari.vekaletPayi(k);
                    masraf += k.oku("İşlem Türü").equals("Masraf") ? k.sayi("Tutar") : 0;
                    avans += k.oku("İşlem Türü").startsWith("Masraf avansı") ? k.sayi("Tutar") : 0;
                }
            }
            ArrayList<DosyaKaydi> kesilenler = muvekkilin(makbuzlar, m);
            makbuzToplami += topla(kesilenler);
            if (m == null && muvekkilin(icralar, m).isEmpty() && muvekkilin(davalar, m).isEmpty() && topla(kesilenler) == 0 && masraf == 0 && avans == 0 && ucret == 0) {
                continue;
            }
            satirlar.add(new Object[] { m == null ? "Müvekkil seçilmemiş" : m.getAdSoyad(), muvekkilin(icralar, m).size(), muvekkilin(davalar, m).size(), topla(kesilenler),
                Hesap.yuvarla(ucret), Hesap.yuvarla(masraf), Hesap.yuvarla(avans), Hesap.yuvarla(avans - masraf) });
        }
        toplamSatiri();
        ozetEkle("Müvekkil", Veri.muvekkiller.size());
        ozetEkle("Kesilen makbuz (brüt)", Hesap.yuvarla(makbuzToplami));
        grafikBasligi = "Müvekkillere göre dosya sayısı";
        grafikSutunlari = new int[] { 1, 2 };
        aciklama = "Avans bakiyesi: alınan masraf avansından dosya masrafları çıkınca kalan; eksiyse masraf bürodan karşılanmıştır.";
    }

    private static ArrayList<DosyaKaydi> muvekkilin(ArrayList<DosyaKaydi> liste, Muvekkil m) {
        ArrayList<DosyaKaydi> sonuc = new ArrayList<>();
        for (DosyaKaydi k : liste) {
            if (DosyaKurallari.muvekkili(k) == m) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    // Ay ay kesilen makbuzların brütü, stopajı ve KDV'si
    private void makbuz() {
        sutunlar = new String[] { "Ay", "Makbuz", "Brüt Ücret", "Stopaj", "Net Ücret", "KDV", "Toplam Tahsilat" };
        ArrayList<String> aylar = aylar();
        double[][] t = new double[aylar.size()][5];
        int[] adet = new int[aylar.size()];
        int diger = 0;
        for (DosyaKaydi k : kayitlar(14)) {
            if (!k.oku("Durum").equals("Kesildi")) {
                diger++;
                continue;
            }
            double[] h = DosyaKurallari.makbuzHesabi(k);              // brüt, stopaj, KDV, net, tahsil edilecek
            int sira = aySirasi(k);
            adet[sira]++;
            for (int i = 0; i < 5; i++) {
                t[sira][i] += h[i];
            }
        }
        for (int i = 0; i < t.length; i++) {
            satirlar.add(new Object[] { aylar.get(i), adet[i], Hesap.yuvarla(t[i][0]), Hesap.yuvarla(t[i][1]), Hesap.yuvarla(t[i][3]),
                Hesap.yuvarla(t[i][2]), Hesap.yuvarla(t[i][4]) });
        }
        toplamSatiri();
        Object[] son = satirlar.get(satirlar.size() - 1);
        ozetEkle("Kesilen makbuz", son[1]);
        ozetEkle("Brüt ücret", son[2]);
        ozetEkle("Stopaj", son[3]);
        ozetEkle("KDV", son[5]);
        grafikBasligi = "Aylara göre KDV ve stopaj";
        grafikSutunlari = new int[] { 5, 3 };
        aciklama = "Yalnızca durumu \"Kesildi\" olan makbuzlar sayılır; bu aralıkta " + diger + " taslak veya iptal makbuz daha var. Beyanname yerine geçmez.";
    }

    // Personel başına izin ve seçilen aralıktaki ücret maliyeti
    private void personel() {
        sutunlar = new String[] { "Personel", "Görevi", "Durum", "Çalışma Süresi", "Hak Edilen İzin", "Kullanılan İzin", "Kalan İzin", "Bordro", "İşverene Maliyeti" };
        ArrayList<DosyaKaydi> bordrolar = kayitlar(12);
        int calisan = 0;
        double maliyet = 0;
        for (DosyaKaydi p : Veri.modulKayitlari(11)) {
            if (!PersonelKurallari.gorebilirMi(p)) {
                continue;                       // Herkes yalnızca kendisini görür; Kurucu Avukat işveren olduğu için listede yoktur
            }
            int[] izin = DosyaKurallari.izinDurumu(p, null);
            boolean girisYok = p.oku("İşe Giriş Tarihi").isEmpty();     // İşe giriş tarihi yoksa izin hesaplanamaz
            int adet = 0;
            double tutar = 0;
            for (DosyaKaydi b : bordrolar) {
                if (b.oku("Personel").equals("#" + p.getId()) && !b.oku("Durum").equals("Taslak")) {
                    adet++;
                    tutar += DosyaKurallari.raporTutari(b);
                }
            }
            String durum = PersonelKurallari.durum(p);
            calisan += durum.equals("Çalışıyor") || durum.equals("İzinli") ? 1 : 0;
            maliyet += tutar;
            satirlar.add(new Object[] { p.oku("Ad Soyad"), p.oku("Görevi"), durum, girisYok ? "Girilmedi" : DosyaKurallari.kidem(p),
                girisYok ? (Object) "" : izin[0], girisYok ? (Object) "" : izin[1], girisYok ? (Object) "" : izin[2], adet, Hesap.yuvarla(tutar) });
        }
        toplamSatiri();
        ozetEkle("Çalışan Personel", calisan);
        ozetEkle("İşverene Maliyeti", Hesap.yuvarla(maliyet));
        grafikBasligi = "Personelin kullanılan ve kalan yıllık izni (gün)";
        grafikSutunlari = new int[] { 5, 6 };
        aciklama = "İzin, işe giriş tarihi girilen çalışanlar için hesaplanır ve bugünkü durumdur. Bordro sayısı ve maliyet seçilen aralıktaki, taslak olmayan bordrolardan gelir.";
    }

    // Kullanıcı başına görev ve dosya
    private void isYuku() {
        sutunlar = new String[] { "Kişi", "Açık İş", "Geciken", "Tamamlanan", "Tamamlanmayan", "Açık İcra Dosyası", "Açık Dava Dosyası" };
        int acik = 0;
        int geciken = 0;
        for (Kullanici k : Veri.kullanicilar) {
            int[] s = new int[6];
            for (Gorev g : Veri.tumGorevler()) {
                if (!g.getSorumlu().equals(k.getKullaniciAdi())) {
                    continue;
                }
                boolean sonuclandi = g.getDurum().equals("Tamamlandı") || g.getDurum().equals("Tamamlanmadı");
                LocalDate t = LocalDate.parse(g.getTarih());
                if (!sonuclandi) {
                    s[0]++;
                    s[1] += t.isBefore(LocalDate.now()) ? 1 : 0;
                } else if (!t.isBefore(bas) && !t.isAfter(bit)) {
                    s[g.getDurum().equals("Tamamlandı") ? 2 : 3]++;
                }
            }
            for (DosyaKaydi d : Veri.dosyalar) {
                if (d.oku("Sorumlu").equals(k.getKullaniciAdi()) && !DosyaKurallari.sonuclandiMi(d)) {
                    s[4] += d.getModulNo() == 4 ? 1 : 0;
                    s[5] += d.getModulNo() == 5 ? 1 : 0;
                }
            }
            acik += s[0];
            geciken += s[1];
            satirlar.add(new Object[] { k.getAdSoyad(), s[0], s[1], s[2], s[3], s[4], s[5] });
        }
        toplamSatiri();
        ozetEkle("Açık İş", acik);
        ozetEkle("Geciken", geciken);
        grafikBasligi = "Kişilere göre açık ve tamamlanan iş";
        grafikSutunlari = new int[] { 1, 3 };
        aciklama = "Görevler ve takvim kayıtları birlikte sayılır. Açık iş, geciken ve dosya sayıları bugünkü durumdur. Tamamlanan ve tamamlanmayanlar, son tarihi seçilen dönemde olan işlerdir.";
    }
}
