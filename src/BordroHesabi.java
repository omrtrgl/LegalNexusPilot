import java.time.LocalDate;
import java.util.ArrayList;

// BordroHesabi: Bir personelin bir aylık ücret hesabı. Brütten nete sırasıyla gidilir:
// kazanç - SGK ve işsizlik primi (işçi payı) = gelir vergisi matrahı; matrahın yıl içindeki toplamına göre gelir vergisi,
// kazançtan damga vergisi kesilir. Asgari ücrete düşen gelir ve damga vergisi alınmaz (GVK m.23/18, DVK (2) sayılı tablo).
// Oranlar Veri.oranlar listesinden, bordronun ayına göre okunur. Yemek, yol, engellilik gibi istisna ve indirimler yoktur.
public class BordroHesabi {
    public static final String AYLAR = "Ocak|Şubat|Mart|Nisan|Mayıs|Haziran|Temmuz|Ağustos|Eylül|Ekim|Kasım|Aralık";

    private double ucret;
    private double mesai;
    private double ek;
    private double kazanc;
    private double sgk;
    private double issizlik;
    private double matrah;
    private double oncekiMatrah;
    private double gelirVergisi;
    private double vergiIstisnasi;
    private double damga;
    private double damgaIstisnasi;
    private double digerKesinti;
    private double net;
    private double isverenPrimi;
    private double maliyet;
    private ArrayList<String> uyarilar = new ArrayList<>();

    public BordroHesabi(DosyaKaydi k) {
        LocalDate ay = donem(k);
        double gun = k.oku("Çalışılan Gün").isEmpty() ? 30 : Math.min(30, k.sayi("Çalışılan Gün"));
        double brut = k.sayi("Brüt Aylık Ücret");

        // 1) Kazanç. Fazla çalışmanın saati %50 zamlıdır (İş K. m.41); aylık ücret 225 saate bölünür (30 gün x 7,5 saat).
        ucret = Hesap.yuvarla(brut * gun / 30);
        mesai = Hesap.yuvarla(brut / 225 * 1.5 * k.sayi("Fazla Çalışma (Saat)"));
        ek = k.sayi("Ek Ödeme");
        kazanc = Hesap.yuvarla(ucret + mesai + ek);

        // 2) SGK ve işsizlik primi: kazancın prim tavanını aşan kısmından prim alınmaz
        double primMatrahi = Math.min(kazanc, Hesap.oran(Hesap.SGK_TAVAN, ay) * gun / 30);
        sgk = Hesap.yuvarla(primMatrahi * Hesap.oran(Hesap.SGK_ISCI, ay) / 100);
        issizlik = Hesap.yuvarla(primMatrahi * Hesap.oran(Hesap.ISSIZLIK_ISCI, ay) / 100);
        matrah = Hesap.yuvarla(kazanc - sgk - issizlik);

        // 3) Gelir vergisi: yılbaşından beri biriken matraha göre. Asgari ücretin o ayki vergisi kadarı alınmaz.
        oncekiMatrah = k.oku("Önceki Ayların Matrahı").isEmpty() ? oncekiAylar(k) : k.sayi("Önceki Ayların Matrahı");
        gelirVergisi = vergi(oncekiMatrah + matrah, ay) - vergi(oncekiMatrah, ay);
        gelirVergisi = Hesap.yuvarla(gelirVergisi);
        vergiIstisnasi = Math.min(gelirVergisi, asgariUcretVergisi(ay));

        // 4) Damga vergisi
        double damgaOrani = Hesap.oran(Hesap.DAMGA, ay) / 100;
        damga = Hesap.yuvarla(kazanc * damgaOrani);
        damgaIstisnasi = Math.min(damga, Hesap.yuvarla(Hesap.oran(Hesap.ASGARI_UCRET, ay) * damgaOrani));

        // 5) Net ödenecek ve işverenin toplam maliyeti
        digerKesinti = k.sayi("Avans Kesintisi") + k.sayi("İcra ve Diğer Kesinti");
        net = Hesap.yuvarla(matrah - (gelirVergisi - vergiIstisnasi) - (damga - damgaIstisnasi) - digerKesinti);
        double indirim = k.oku("İşveren Prim İndirimi").startsWith("Uygulansın") ? Hesap.oran(Hesap.SGK_INDIRIM, ay) : 0;
        isverenPrimi = Hesap.yuvarla(primMatrahi * (Hesap.oran(Hesap.SGK_ISVEREN, ay) - indirim) / 100)
                + Hesap.yuvarla(primMatrahi * Hesap.oran(Hesap.ISSIZLIK_ISVEREN, ay) / 100);
        maliyet = Hesap.yuvarla(kazanc + isverenPrimi);

        if (Hesap.oranYili(Hesap.ASGARI_UCRET, ay) != ay.getYear() || Hesap.oranYili(Hesap.GELIR_VERGISI, ay) != ay.getYear()) {
            uyarilar.add(ay.getYear() + " yılının asgari ücret ve vergi dilimleri girilmemiş; İcra Dosyaları > Oranlar'dan ekleyin. Hesap başka yılın oranlarıyla yapıldı.");
        }
        if (brut > 0 && brut < Hesap.oran(Hesap.ASGARI_UCRET, ay)) {
            uyarilar.add("Brüt ücret asgari ücretin (" + Veri.para(Hesap.oran(Hesap.ASGARI_UCRET, ay)) + ") altında.");
        }
        if (oncekiMatrah == 0 && oncekiAylardaCalistiMi(k, ay)) {
            uyarilar.add("Bu yılın önceki aylarının bordrosu programda yok. \"Önceki Ayların Matrahı\" yazılmazsa gelir vergisi eksik çıkabilir.");
        }
        if (net < 0) {
            uyarilar.add("Kesintiler ücretten fazla; net ödenecek tutar eksi çıkıyor.");
        }
    }

    // Bordronun ayının ilk günü; ay veya yıl boşsa içinde bulunulan ay
    public static LocalDate donem(DosyaKaydi k) {
        String[] aylar = AYLAR.split("\\|");
        for (int i = 0; i < aylar.length; i++) {
            if (aylar[i].equals(k.oku("Ay")) && k.sayi("Yıl") >= 1900) {
                return LocalDate.of((int) k.sayi("Yıl"), i + 1, 1);
            }
        }
        return LocalDate.now().withDayOfMonth(1);
    }

    // Aynı personelin aynı yıldaki daha önceki aylarının gelir vergisi matrahı toplamı (programdaki bordrolardan).
    // İlk bordroda elle yazılmış önceki matrah da sayılır.
    private static double oncekiAylar(DosyaKaydi k) {
        DosyaKaydi sonuncu = null;
        for (DosyaKaydi d : Veri.modulKayitlari(12)) {
            boolean oncekiMi = d.getId() != k.getId() && !k.oku("Personel").isEmpty() && d.oku("Personel").equals(k.oku("Personel"))
                    && donem(d).getYear() == donem(k).getYear() && donem(d).isBefore(donem(k));
            if (oncekiMi && (sonuncu == null || donem(d).isAfter(donem(sonuncu)))) {
                sonuncu = d;
            }
        }
        if (sonuncu == null) {
            return 0;
        }
        BordroHesabi h = new BordroHesabi(sonuncu);              // Bir önceki ay da kendinden öncekileri aynı yolla toplar
        return Hesap.yuvarla(h.oncekiMatrah + h.matrah);
    }

    private static boolean oncekiAylardaCalistiMi(DosyaKaydi k, LocalDate ay) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        LocalDate giris = p == null ? null : p.tarih("İşe Giriş Tarihi");
        return giris != null && ay.getMonthValue() > 1 && giris.isBefore(ay);
    }

    // ===================== FORMUN DOLMASI =====================

    // Personelin o ay ücret alacağı gün sayısı. Tam çalışılan ay 30 gündür. İşe giriş, ayrılış veya ücretsiz izin yüzünden
    // eksik gün varsa ayın kendi gün sayısından düşülür (SGK'nın prim günü hesabı: 31 günlük ayda 5 eksik gün = 26 gün).
    public static int calisilanGun(DosyaKaydi p, LocalDate ayBasi) {
        LocalDate giris = p.tarih("İşe Giriş Tarihi");
        LocalDate ayrilis = p.tarih("İşten Ayrılış Tarihi");
        int eksik = 0;
        for (int i = 0; i < ayBasi.lengthOfMonth(); i++) {
            LocalDate gun = ayBasi.plusDays(i);
            boolean calismadi = (giris != null && gun.isBefore(giris)) || (ayrilis != null && gun.isAfter(ayrilis));
            for (DosyaKaydi izin : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
                boolean ucretsiz = izin.oku("Personel").equals("#" + p.getId()) && izin.oku("Durum").equals("Onaylandı")
                        && Veri.kucuk(izin.oku("İzin Türü")).contains("ücretsiz");
                if (ucretsiz && !gun.isBefore(izin.tarih("Başlangıç Tarihi")) && !gun.isAfter(izin.tarih("Bitiş Tarihi"))) {
                    calismadi = true;
                }
            }
            eksik += calismadi ? 1 : 0;
        }
        return eksik == 0 ? 30 : Math.min(30, ayBasi.lengthOfMonth() - eksik);
    }

    // Maaşın ödeneceği gün: personel işe girdiği günden başlayarak 30 günlük (bir aylık) çalışmasını doldurunca ödenir.
    // Örnek: ayın 13'ünde işe giren, kasım ayının maaşını 13 Aralık'ta alır. İşten ayrılırsa ayrıldığı gün ödenir (İş K. m.32).
    // Gün hafta sonuna veya sabit resmî tatile rastlarsa izleyen iş gününe geçer. İşe giriş tarihi yoksa "" döner.
    public static String odemeGunu(DosyaKaydi k) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        LocalDate giris = p == null ? null : p.tarih("İşe Giriş Tarihi");
        if (giris == null) {
            return "";
        }
        LocalDate gun = donem(k).plusMonths(1);
        gun = gun.withDayOfMonth(Math.min(giris.getDayOfMonth(), gun.lengthOfMonth()));      // 31'inde giren 30 günlük ayda 30'unda alır
        LocalDate ayrilis = p.tarih("İşten Ayrılış Tarihi");
        if (ayrilis != null && ayrilis.isBefore(gun)) {
            gun = ayrilis;
        }
        while (Hesap.tatilMi(gun)) {
            gun = gun.plusDays(1);
        }
        return gun.toString();
    }

    // Personel ve ay belli olunca ücreti ve çalışılan günü yazar. Ücret personel kartından,
    // orada yoksa son bordrodan alınır; ikisi de yoksa kullanıcı yazar.
    public static void doldur(DosyaKaydi k) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        if (p == null) {
            return;
        }
        LocalDate ay = donem(k);
        DosyaKaydi sonuncu = null;
        for (DosyaKaydi d : Veri.modulKayitlari(12)) {
            boolean uygun = d.getId() != k.getId() && d.oku("Personel").equals(k.oku("Personel")) && donem(d).isBefore(ay);
            if (uygun && (sonuncu == null || donem(d).isAfter(donem(sonuncu)))) {
                sonuncu = d;
            }
        }
        String ucret = p.oku("Brüt Aylık Ücret");
        if (ucret.isEmpty() && sonuncu != null) {
            ucret = sonuncu.oku("Brüt Aylık Ücret");
        }
        k.yaz("Brüt Aylık Ücret", ucret);
        int gun = calisilanGun(p, ay);
        k.yaz("Çalışılan Gün", gun == 0 ? "" : "" + gun);
        if (sonuncu != null) {
            k.yaz("İşveren Prim İndirimi", sonuncu.oku("İşveren Prim İndirimi"));
        }
    }

    private static double vergi(double toplamMatrah, LocalDate ay) {
        return Hesap.dilimToplami(Hesap.GELIR_VERGISI, toplamMatrah, ay);
    }

    // Asgari ücretlinin bu ayda ödeyeceği gelir vergisi (yılbaşından beri asgari ücretle çalıştığı varsayılarak)
    public static double asgariUcretVergisi(LocalDate ay) {
        double onceki = 0;
        double buAy = 0;
        for (int i = 1; i <= ay.getMonthValue(); i++) {
            LocalDate t = LocalDate.of(ay.getYear(), i, 1);
            double asgari = Hesap.oran(Hesap.ASGARI_UCRET, t);
            onceki += buAy;
            buAy = asgari - Hesap.yuvarla(asgari * (Hesap.oran(Hesap.SGK_ISCI, t) + Hesap.oran(Hesap.ISSIZLIK_ISCI, t)) / 100);
        }
        return Hesap.yuvarla(vergi(onceki + buAy, ay) - vergi(onceki, ay));
    }

    public double getKazanc() { return kazanc; }
    public double getSgk() { return sgk; }
    public double getIssizlik() { return issizlik; }
    public double getMatrah() { return matrah; }
    public double getOncekiMatrah() { return oncekiMatrah; }
    public double getKesilenVergi() { return Hesap.yuvarla(gelirVergisi - vergiIstisnasi); }
    public double getKesilenDamga() { return Hesap.yuvarla(damga - damgaIstisnasi); }
    public double getDigerKesinti() { return digerKesinti; }
    public double getNet() { return net; }
    public double getMaliyet() { return maliyet; }
    public ArrayList<String> getUyarilar() { return uyarilar; }

    // Ücret hesap pusulasının satırları: { kalem, tutar }. "= " ile başlayanlar toplamdır.
    public ArrayList<String[]> dokum() {
        ArrayList<String[]> s = new ArrayList<>();
        s.add(new String[] { "Aylık ücret", Veri.para(ucret) });
        s.add(new String[] { "Fazla çalışma ücreti", Veri.para(mesai) });
        s.add(new String[] { "Ek ödeme (prim, ikramiye)", Veri.para(ek) });
        s.add(new String[] { "= Brüt kazanç", Veri.para(kazanc) });
        s.add(new String[] { "SGK primi (işçi payı)", Veri.para(sgk) });
        s.add(new String[] { "İşsizlik sigortası primi (işçi payı)", Veri.para(issizlik) });
        s.add(new String[] { "Gelir vergisi matrahı (bu ay)", Veri.para(matrah) });
        s.add(new String[] { "Gelir vergisi matrahı (önceki aylar)", Veri.para(oncekiMatrah) });
        s.add(new String[] { "Hesaplanan gelir vergisi", Veri.para(gelirVergisi) });
        s.add(new String[] { "Asgari ücret gelir vergisi istisnası", Veri.para(vergiIstisnasi) });
        s.add(new String[] { "Kesilen gelir vergisi", Veri.para(getKesilenVergi()) });
        s.add(new String[] { "Hesaplanan damga vergisi", Veri.para(damga) });
        s.add(new String[] { "Asgari ücret damga vergisi istisnası", Veri.para(damgaIstisnasi) });
        s.add(new String[] { "Kesilen damga vergisi", Veri.para(getKesilenDamga()) });
        s.add(new String[] { "Avans, icra ve diğer kesintiler", Veri.para(digerKesinti) });
        s.add(new String[] { "= Net ödenecek", Veri.para(net) });
        return s;
    }
}
