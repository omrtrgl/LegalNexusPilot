import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;

// PersonelKurallari: Personel ve İzin ekranının kuralları. Personel elle eklenmez: Kurucu Avukat'ın "Yetkiler ve Erişim"
// ekranında kullanıcı adı verdiği herkes çalışandır. Her kullanıcının bir personel kartı olur; kart kullanıcıya gizli
// "_Kullanıcı" alanındaki numarayla bağlanır, böylece kullanıcı adı değişse de bağ kopmaz.
// İzin süreleri 4857 sayılı İş Kanunu m.53, m.56, m.74 ve Ek m.2'den alınmıştır (7578 sayılı Kanun değişikliği dahil).
public class PersonelKurallari {
    public static final String KURUCU_GOREVI = "Kurucu Avukat";
    public static final String BELIRSIZ = "Belirtilmedi";
    // 7578 sayılı Kanun: babalık izni 5 günden 10 güne, doğum izni 16 haftadan 24 haftaya çıktı
    private static final LocalDate YENI_SURELER = LocalDate.of(2026, 5, 1);

    // ===================== KULLANICI - PERSONEL BAĞI =====================

    // Kartın sahibi olan kullanıcı; hesabı silinmişse null
    public static Kullanici kullanici(DosyaKaydi personel) {
        for (Kullanici k : Veri.kullanicilar) {
            if (personel.oku("_Kullanıcı").equals("" + k.getId())) {
                return k;
            }
        }
        return null;
    }

    // Kullanıcının personel kartı; yoksa null
    public static DosyaKaydi karti(Kullanici k) {
        for (DosyaKaydi p : Veri.modulKayitlari(11)) {
            if (p.oku("_Kullanıcı").equals("" + k.getId())) {
                return p;
            }
        }
        return null;
    }

    public static boolean kurucuMu(DosyaKaydi personel) {
        return kullanici(personel) != null && kullanici(personel).kurucuMu();
    }

    // Giriş yapan kişi bu kartı görebilir mi? Herkes yalnızca kendi kartını, Kurucu Avukat (ve tam yetkili) herkesinkini görür.
    // Kurucu Avukat işveren olduğu için personel listesinde yer almaz.
    public static boolean gorebilirMi(DosyaKaydi personel) {
        return !kurucuMu(personel) && (Veri.aktifKullanici.tamYetkiliMi() || kullanici(personel) == Veri.aktifKullanici);
    }

    // İzni onaylama, reddetme ve onaylı izni değiştirme hakkı. Tam yetkili kişi de kendi iznini onaylayamaz.
    public static boolean izinOnaylayabilirMi(DosyaKaydi personel) {
        return Veri.aktifKullanici.kurucuMu() || (Veri.aktifKullanici.tamYetkiliMi() && kullanici(personel) != Veri.aktifKullanici);
    }

    // Her kullanıcının bir kartı olsun, adı ve görevi kullanıcı hesabıyla aynı kalsın. Bilinmeyen bilgiler
    // (işe giriş, telefon...) boş bırakılır; program bunları tahmin etmez. Değişiklik yoksa dosyaya yazılmaz.
    public static void esitle() {
        if (!Veri.hataliDosyalar.isEmpty()) {
            return;
        }
        boolean degisti = false;
        for (Kullanici k : Veri.kullanicilar) {
            DosyaKaydi p = karti(k);
            if (p == null) {
                p = new DosyaKaydi(Veri.yeniId(), 11, k.getKullaniciAdi(), Veri.simdi());
                p.yaz("_Kullanıcı", "" + k.getId());
                Veri.dosyalar.add(p);
                degisti = true;
            }
            if (!p.oku("Ad Soyad").equals(k.getAdSoyad())) {
                p.yaz("Ad Soyad", k.getAdSoyad());
                degisti = true;
            }
            if (!gorevUygunMu(p.oku("Görevi"), k)) {
                p.yaz("Görevi", k.kurucuMu() ? KURUCU_GOREVI : (k.getRol().equals("Avukat") ? "Avukat" : BELIRSIZ));
                degisti = true;
            }
            if (k.isAktif() && !p.oku("İşten Ayrılış Tarihi").isEmpty()) {
                p.yaz("İşten Ayrılış Tarihi", "");               // Hesabı yeniden açılan kişi yeniden çalışıyor
                degisti = true;
            }
        }
        if (degisti) {
            Veri.dosyalariKaydet();
        }
    }

    // Karttaki görev, kullanıcının programdaki rolüyle çelişmemeli
    private static boolean gorevUygunMu(String gorev, Kullanici k) {
        if (k.kurucuMu()) {
            return gorev.equals(KURUCU_GOREVI);
        }
        boolean avukatlik = gorev.equals("Avukat");
        return !gorev.isEmpty() && !gorev.equals(KURUCU_GOREVI) && (k.getRol().equals("Avukat") ? avukatlik || gorev.equals("Stajyer avukat") : !avukatlik);
    }

    // Kullanıcı silinince: izni, bordrosu veya işe giriş tarihi olan kart geçmiş kayıt olarak kalır, boş kart silinir
    public static void hesapSilindi(Kullanici k) {
        DosyaKaydi p = karti(k);
        if (p == null) {
            return;
        }
        boolean bosMu = p.oku("İşe Giriş Tarihi").isEmpty();
        for (DosyaKaydi d : Veri.dosyalar) {
            bosMu = bosMu && !d.oku("Personel").equals("#" + p.getId());
        }
        if (bosMu) {
            Veri.dosyalar.remove(p);
        } else if (p.oku("İşten Ayrılış Tarihi").isEmpty()) {
            p.yaz("İşten Ayrılış Tarihi", LocalDate.now().toString());
        }
        Veri.dosyalariKaydet();
    }

    // ===================== DURUM =====================

    // Durum elle seçilmez: hesaptan ve Kurucu Avukat'ın onayladığı izinlerden bulunur
    public static String durum(DosyaKaydi personel) {
        Kullanici k = kullanici(personel);
        LocalDate ayrilis = personel.tarih("İşten Ayrılış Tarihi");
        if (k == null || !k.isAktif()) {
            return k == null || (ayrilis != null && !ayrilis.isAfter(LocalDate.now())) ? "Ayrıldı" : "Pasif";
        }
        for (DosyaKaydi i : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            boolean onayli = i.oku("Personel").equals("#" + personel.getId()) && i.oku("Durum").equals("Onaylandı");
            if (onayli && Veri.kalanGun(i.oku("Başlangıç Tarihi")) <= 0 && Veri.kalanGun(i.oku("Bitiş Tarihi")) >= 0) {
                return "İzinli";
            }
        }
        return "Çalışıyor";
    }

    // Kurucu Avukat'ın onayını bekleyen izin sayısı (sol menüdeki kırmızı sayı)
    public static int onayBekleyenIzin() {
        int sayac = 0;
        for (DosyaKaydi i : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            sayac += i.oku("Durum").equals("Talep edildi") ? 1 : 0;
        }
        return sayac;
    }

    // ===================== PERSONEL KARTI DENETİMİ =====================

    public static String personelKontrol(DosyaKaydi p) {
        Kullanici k = kullanici(p);
        LocalDate bugun = LocalDate.now();
        LocalDate dogum = p.tarih("Doğum Tarihi");
        LocalDate giris = p.tarih("İşe Giriş Tarihi");
        LocalDate ayrilis = p.tarih("İşten Ayrılış Tarihi");
        if (k != null && !gorevUygunMu(p.oku("Görevi"), k)) {
            return "\"" + p.oku("Görevi") + "\" görevi bu kişinin programdaki rolüyle (" + k.getRol() + ") uyuşmuyor.\n"
                    + "Rol, Yetkiler ve Erişim ekranından değiştirilir.";
        }
        // İzin hakkını değiştiren bilgileri kişi kendisi yazamaz
        if (!Veri.aktifKullanici.tamYetkiliMi()) {
            DosyaKaydi eski = Veri.dosyaBul("#" + p.getId());
            for (String alan : new String[] { "Görevi", "İşe Giriş Tarihi", "Brüt Aylık Ücret", "Önceden Kullanılan İzin", "İşten Ayrılış Tarihi" }) {
                if (eski != null && !eski.oku(alan).equals(p.oku(alan))) {
                    return "\"" + alan + "\" bilgisini yalnızca Kurucu Avukat değiştirebilir.";
                }
            }
        }
        if (giris == null && !kurucuMu(p) && Veri.aktifKullanici.tamYetkiliMi()) {
            return "\"İşe Giriş Tarihi\" yazılmalıdır; kıdem ve yıllık izin bu tarihten hesaplanır.";
        }
        if (dogum != null && (!dogum.isBefore(bugun) || dogum.plusYears(100).isBefore(bugun))) {
            return "Doğum tarihi hatalı: " + Veri.tarihYaz(dogum.toString());
        }
        if (giris != null && (giris.isAfter(bugun) || giris.plusYears(70).isBefore(bugun))) {
            return giris.isAfter(bugun) ? "İşe giriş tarihi bugünden sonra olamaz." : "İşe giriş tarihi hatalı: " + Veri.tarihYaz(giris.toString());
        }
        if (dogum != null && giris != null && giris.isBefore(dogum.plusYears(15))) {
            return "Bu tarihlere göre işe girişte 15 yaşını doldurmamış görünüyor; çalıştırılması yasaktır (İş Kanunu m.71).\n"
                    + "Doğum ve işe giriş tarihlerini kontrol edin.";
        }
        if (ayrilis != null) {
            if (k != null && k.isAktif()) {
                return "Bu kişinin programdaki hesabı açık, yani çalışıyor.\nİşten ayrıldıysa önce Yetkiler ve Erişim ekranında hesabını pasif yapın.";
            }
            if (ayrilis.isAfter(bugun) || (giris != null && ayrilis.isBefore(giris))) {
                return "İşten ayrılış tarihi işe girişten önce veya bugünden sonra olamaz.";
            }
        }
        String no = p.oku("T.C. Kimlik No");
        for (DosyaKaydi d : Veri.modulKayitlari(11)) {
            if (d.getId() != p.getId() && !no.isEmpty() && d.oku("T.C. Kimlik No").equals(no)) {
                return "Bu kimlik numarası başka bir personelde kayıtlı: " + d.oku("Ad Soyad");
            }
        }
        if (!p.oku("Telefon").isEmpty() && !p.oku("Telefon").replaceAll("[ ()+-]", "").matches("\\d{10,15}")) {
            return "\"Telefon\" yalnızca rakamlardan oluşmalı ve en az 10 haneli olmalıdır (örnek 0532 000 00 00).";
        }
        if (!p.oku("E-posta").isEmpty() && !p.oku("E-posta").matches("[^@ ]+@[^@ ]+\\.[^@ .]{2,}")) {
            return "\"E-posta\" geçerli bir adres olmalıdır (örnek ad@buro.com).";
        }
        int onceki = (int) p.sayi("Önceden Kullanılan İzin");
        int hak = Hesap.izinHakki(giris, dogum, ayrilis == null ? bugun : ayrilis);
        if (onceki > hak) {
            return "Önceden kullanılan izin (" + onceki + " gün), bugüne kadar hak edilen yıllık izinden (" + hak + " gün) fazla olamaz.";
        }
        return "";
    }

    // ===================== İZİN DENETİMİ =====================

    public static String izinKontrol(DosyaKaydi k) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        if (p == null) {
            return "İznin sahibi olan personel bulunamadı.";
        }
        if (kurucuMu(p)) {
            return "Kurucu Avukat işverendir; İş Kanunu'ndaki izinler çalışanlar içindir.";
        }
        // Onaylamak, reddetmek ve onaylanmış izne dokunmak yalnızca Kurucu Avukat'ın işidir
        DosyaKaydi eski = Veri.dosyaBul("#" + k.getId());
        boolean onayliydi = eski != null && eski.oku("Durum").equals("Onaylandı");
        if (!izinOnaylayabilirMi(p) && (onayliydi || !k.oku("Durum").equals("Talep edildi"))) {
            return onayliydi ? "Onaylanmış izni yalnızca Kurucu Avukat değiştirebilir."
                    : "İzni yalnızca Kurucu Avukat veya tam yetkili kişi onaylayabilir; \"Talep edildi\" olarak kaydedin.";
        }
        LocalDate bas = k.tarih("Başlangıç Tarihi");
        LocalDate bit = k.tarih("Bitiş Tarihi");
        if (bit.isBefore(bas) || bit.isAfter(bas.plusYears(1))) {
            return bit.isBefore(bas) ? "İznin bitiş tarihi başlangıcından önce olamaz." : "İzin bir yıldan uzun olamaz; tarihleri kontrol edin.";
        }
        if (k.oku("Durum").equals("Reddedildi")) {
            return "";                                           // Kurala uymayan talep de reddedilebilmeli
        }
        if (bas.isAfter(LocalDate.now().plusYears(1))) {
            return "İzin en çok bir yıl sonrasına girilebilir; başlangıç tarihini kontrol edin.";
        }
        LocalDate giris = p.tarih("İşe Giriş Tarihi");
        if (giris != null && bas.isBefore(giris)) {
            return "İzin, işe giriş tarihinden (" + Veri.tarihYaz(giris.toString()) + ") önce başlayamaz.";
        }
        boolean calisiyor = kullanici(p) != null && kullanici(p).isAktif();
        LocalDate ayrilis = p.tarih("İşten Ayrılış Tarihi");
        if (!calisiyor && (ayrilis == null || bit.isAfter(ayrilis))) {
            return "Hesabı kapalı veya işten ayrılmış kişiye izin girilemez.";
        }
        if (k.sayi("Dinî Bayram Günü") > ChronoUnit.DAYS.between(bas, bit) + 1) {
            return "\"Dinî Bayram Günü\" izin süresinden uzun olamaz.";
        }
        if (DosyaKurallari.izinGunu(k) == 0) {
            return "Seçilen tarihlerde izinden sayılacak gün yok (hafta tatili ve resmî tatiller sayılmaz).";
        }
        for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            boolean cakisir = !bas.isAfter(d.tarih("Bitiş Tarihi")) && !bit.isBefore(d.tarih("Başlangıç Tarihi"));
            if (d.getId() != k.getId() && d.oku("Personel").equals(k.oku("Personel")) && cakisir && !d.oku("Durum").equals("Reddedildi")) {
                return "Bu tarihlerde başka bir izin var: " + Veri.tarihYaz(d.oku("Başlangıç Tarihi")) + " - " + Veri.tarihYaz(d.oku("Bitiş Tarihi"));
            }
        }
        return sureKontrol(k, p, bas, bit);
    }

    // İzin türünün kanundaki süresi aşılıyor mu?
    private static String sureKontrol(DosyaKaydi k, DosyaKaydi p, LocalDate bas, LocalDate bit) {
        int gun = DosyaKurallari.izinGunu(k);
        boolean yeniSure = !bas.isBefore(YENI_SURELER);
        switch (k.oku("İzin Türü")) {
            case "Yıllık ücretli izin":
                return yillikKontrol(k, p, bas, gun);
            case "Evlilik izni":
            case "Evlat edinme izni":
                return asti(k, gun, 3, "Ek m.2");
            case "Ölüm izni":
                if (k.oku("Yakınlık").isEmpty()) {
                    return "Ölüm izninde \"Yakınlık\" seçilmelidir. Kanun ana, baba, eş, kardeş ve çocuk için 3 gün verir (İş Kanunu Ek m.2).\n"
                            + "Diğer yakınlar için yıllık veya ücretsiz izin girin.";
                }
                return asti(k, gun, 3, "Ek m.2");
            case "Babalık izni":
                return asti(k, gun, yeniSure ? 10 : 5, "Ek m.2");
            case "Çocuğun tedavisi izni":
                // En az %70 engelli veya süreğen hasta çocuk için bir yılda toplam 10 gün; bölünerek kullanılabilir
                int toplam = gun;
                for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
                    boolean ayniTur = d.getId() != k.getId() && d.oku("Personel").equals(k.oku("Personel"))
                            && d.oku("İzin Türü").equals(k.oku("İzin Türü")) && !d.oku("Durum").equals("Reddedildi");
                    boolean birYilIcinde = d.tarih("Başlangıç Tarihi").isAfter(bas.minusYears(1)) && d.tarih("Başlangıç Tarihi").isBefore(bas.plusYears(1));
                    toplam += ayniTur && birYilIcinde ? DosyaKurallari.izinGunu(d) : 0;
                }
                return toplam > 10 ? "Engelli veya süreğen hasta çocuğun tedavisi için bir yılda en çok 10 gün izin verilir (İş Kanunu Ek m.2); bu izinle "
                        + toplam + " gün olur." : "";
            case "Doğum izni (anne)":
                return asti(k, gun, 7 * (yeniSure ? 26 : 18), "m.74");
            case "Yol izni (ücretsiz)":
                return asti(k, gun, 4, "m.56");
            case "Diğer":
                return k.oku("Açıklama").isEmpty() ? "\"Diğer\" izinde nedeni \"Açıklama\" alanına yazılmalıdır." : "";
            default:
                return "";                                       // Sağlık raporu ve ücretsiz izinde kanunda üst sınır yok
        }
    }

    private static String asti(DosyaKaydi k, int gun, int enCok, String madde) {
        return gun <= enCok ? "" : k.oku("İzin Türü") + " en çok " + enCok + " gündür (İş Kanunu " + madde + "); girilen süre " + gun
                + " gün.\nFazlası için ayrıca yıllık veya ücretsiz izin girin.";
    }

    // Yıllık izin: bir yıl dolmadan başlayamaz ve kalan günü aşamaz
    private static String yillikKontrol(DosyaKaydi k, DosyaKaydi p, LocalDate bas, int gun) {
        LocalDate giris = p.tarih("İşe Giriş Tarihi");
        if (giris == null) {
            return p.oku("Ad Soyad") + " için işe giriş tarihi girilmemiş; yıllık izin hesaplanamaz.\nÖnce Personel ve İzin ekranında \"Düzenle\" ile yazın.";
        }
        if (bas.isBefore(giris.plusYears(1))) {
            return "Yıllık izin hakkı bir yıl çalışınca doğar (İş Kanunu m.53).\n" + p.oku("Ad Soyad") + " " + Veri.tarihYaz(giris.plusYears(1).toString())
                    + " tarihinde hak kazanır.";
        }
        int kalan = yillikKalan(p, k, bas);
        // Daha sonrası için onaylanmış izinler de karşılıksız kalmamalı
        for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            LocalDate sonraki = d.tarih("Başlangıç Tarihi");
            if (d.getId() != k.getId() && yillikOnayliMi(d, p) && sonraki.isAfter(bas)) {
                kalan = Math.min(kalan, yillikKalan(p, k, sonraki));
            }
        }
        return gun <= kalan ? "" : "Kalan yıllık izin " + Math.max(0, kalan) + " gün; girilen izin " + gun + " gün.\nTarihleri kısaltın veya fazlası için ücretsiz izin girin.";
    }

    private static boolean yillikOnayliMi(DosyaKaydi izin, DosyaKaydi p) {
        return izin.oku("Personel").equals("#" + p.getId()) && izin.oku("İzin Türü").startsWith("Yıllık") && izin.oku("Durum").equals("Onaylandı");
    }

    // Verilen günde kalan yıllık izin: o güne kadar hak edilen - o güne kadar başlayan onaylı izinler. haric: düzenlenen kayıt
    private static int yillikKalan(DosyaKaydi p, DosyaKaydi haric, LocalDate gun) {
        int kalan = Hesap.izinHakki(p.tarih("İşe Giriş Tarihi"), p.tarih("Doğum Tarihi"), gun) - (int) p.sayi("Önceden Kullanılan İzin");
        for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            if (d.getId() != haric.getId() && yillikOnayliMi(d, p) && !d.tarih("Başlangıç Tarihi").isAfter(gun)) {
                kalan -= DosyaKurallari.izinGunu(d);
            }
        }
        return kalan;
    }

    // Kaydı engellemeyen, ama Kurucu Avukat'ın bilmesi gereken durumlar
    public static String izinSorusu(DosyaKaydi k) {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        LocalDate bas = k.tarih("Başlangıç Tarihi");
        if (p == null || bas == null || k.oku("Durum").equals("Reddedildi")) {
            return "";
        }
        int gun = DosyaKurallari.izinGunu(k);
        if (k.oku("İzin Türü").startsWith("Doğum izni") && gun > 7 * (bas.isBefore(YENI_SURELER) ? 16 : 24)) {
            return "Doğum izni " + (bas.isBefore(YENI_SURELER) ? 16 : 24) + " haftadır; 2 hafta fazlası yalnızca çoğul gebelikte verilir (İş Kanunu m.74).\n";
        }
        LocalDate giris = p.tarih("İşe Giriş Tarihi");
        if (!k.oku("İzin Türü").startsWith("Yıllık") || giris == null || gun >= 10) {
            return "";
        }
        // Yıllık izin bölünebilir, ama her yıl bir bölümü en az 10 gün olmalıdır (m.56)
        LocalDate yilBasi = giris.plusYears(Period.between(giris, bas).getYears());
        for (DosyaKaydi d : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            boolean buYil = !d.tarih("Başlangıç Tarihi").isBefore(yilBasi) && d.tarih("Başlangıç Tarihi").isBefore(yilBasi.plusYears(1));
            if (d.getId() != k.getId() && yillikOnayliMi(d, p) && buYil && DosyaKurallari.izinGunu(d) >= 10) {
                return "";
            }
        }
        int kalan = yillikKalan(p, k, bas) - gun;
        return kalan >= 10 ? "" : "Bu izinden sonra " + kalan + " gün kalır ve kesintisiz 10 günlük bölüm kullanılamaz.\n"
                + "Yıllık iznin bir bölümü en az 10 gün olmalıdır (İş Kanunu m.56).\n";
    }
}
