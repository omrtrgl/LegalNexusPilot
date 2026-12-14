import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;

// BuroEkrani: Personel ve İzin (11), Bordro (12), Büro Giderleri (15), Yetki Belgesi (19) ve Mazeret Dilekçesi (20).
// Yeni, Düzenle, Sil ve kaydetme işleri DosyaEkrani'ndan kalıtımla gelir; burada bu ekranların sütunları, özeti ve butonları yazar.
public class BuroEkrani extends DosyaEkrani {

    public BuroEkrani(AnaPencere ana, int modulNo) {
        super(ana, modulNo);
        PersonelKurallari.esitle();                                // Yeni kullanıcıların personel kartı hazır olsun
        if (modulNo == 11) {
            dugmeKaldir("Yeni");                                   // Personel elle eklenmez, kullanıcı hesabından gelir
            dugmeEkle("İzinler", false, "Seçili personelin izinleri: yeni izin ekleme, onaylama, silme").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    Kayit k = secili();
                    if (k != null) {
                        IzinPenceresi.ac(BuroEkrani.this, (DosyaKaydi) k);
                        doldur();
                        BuroEkrani.this.ana.rozetleriGuncelle();
                    }
                }
            });
            if (Veri.aktifKullanici.tamYetkiliMi()) {
                dugmeEkle("Kullanıcılar", false, "Yeni çalışan eklemek için Yetkiler ve Erişim ekranını açar").addActionListener(new ActionListener() {
                    public void actionPerformed(ActionEvent e) {
                        BuroEkrani.this.ana.ekranAc(21);
                    }
                });
            }
        }
        if (modulNo == 12 || modulNo == 19 || modulNo == 20) {
            pdfDugmeleri();
        }
        doldur();
    }

    // Personel ekranında herkes yalnızca kendi satırını, Kurucu Avukat bütün çalışanları görür
    protected ArrayList<Kayit> kayitlariSec(String aranan, String suzgec) {
        ArrayList<Kayit> sonuc = super.kayitlariSec(aranan, suzgec);
        for (int i = sonuc.size() - 1; modulNo == 11 && i >= 0; i--) {
            if (!PersonelKurallari.gorebilirMi((DosyaKaydi) sonuc.get(i))) {
                sonuc.remove(i);
            }
        }
        return sonuc;
    }

    // Her ekranın tablosundaki sütun başlıkları. Ekran numarasına göre seçilir.
    protected String[] sutunAdlari() {
        switch (modulNo) {
            case 11:
                return new String[] { "Ad Soyad", "Görevi", "Telefon", "E-posta", "İşe Giriş Tarihi", "Çalışma Süresi", "Hak Edilen Yıllık İzin",
                    "Kullanılan İzin", "Kalan İzin", "Onay Bekleyen İzin", "Sıradaki İzin", "Durum" };
            case 12:
                return new String[] { "Personel", "Dönem", "Brüt Aylık Ücret", "Brüt Kazanç", "SGK ve İşsizlik Primi", "Gelir Vergisi", "Damga Vergisi",
                    "Avans ve Diğer Kesinti", "Net Ödenecek", "İşveren Maliyeti", "Ödeme Tarihi", "Durum" };
            case 15:
                return new String[] { "Tarih", "Gider Adı", "Gider Türü", "Firma / Kişi", "KDV Hariç", "KDV", "Toplam", "Belge", "Ödeme Şekli", "Ödeme Durumu",
                    "Son Ödeme Tarihi", "Kalan Süre", "Ekleyen" };
            case 19:
                return new String[] { "Belge Tarihi", "Yetki Veren", "Yetki Verilen", "Yetki Verilenin Barosu", "Müvekkil", "Dosya", "Geçerlilik Bitişi",
                    "Kalan Süre", "Durum" };
            default:
                return new String[] { "Dilekçe Tarihi", "Dosya", "Duruşma Tarihi", "Mazeret Türü", "Mazeret Açıklaması", "Durum", "Yeni Duruşma Tarihi",
                    "Vekil", "Sorumlu" };
        }
    }

    // Açılır süzgeç kutusundaki seçenekler. Yazı | işaretinden bölünüp diziye çevrilir.
    protected String[] suzgecler() {
        switch (modulNo) {
            case 11:
                return ("Tüm personel|" + Alanlar.PERSONEL_DURUMLARI).split("\\|");
            case 12:
                return ("Tüm durumlar|" + Alanlar.BORDRO_DURUMLARI).split("\\|");
            case 15:
                return ("Tüm giderler|" + Alanlar.GIDER_TURLERI).split("\\|");
            case 19:
                return ("Tüm durumlar|" + Alanlar.YETKI_DURUMLARI).split("\\|");
            default:
                return ("Tüm durumlar|" + Alanlar.MAZERET_DURUMLARI).split("\\|");
        }
    }

    protected String suzgecDegeri(DosyaKaydi k) {
        if (modulNo == 11) {
            return PersonelKurallari.durum(k);
        }
        return k.oku(modulNo == 15 ? "Gider Türü" : "Durum");
    }

    // Bir kaydı tablonun satırına çevirir. Değerlerin sırası sutunAdlari ile aynı olmalıdır.
    protected Object[] satir(Kayit kayit) {
        DosyaKaydi k = (DosyaKaydi) kayit;
        String dosya = DosyaKurallari.dosyaYaz(k.oku("Dosya"));
        switch (modulNo) {
            case 11:
                int[] izin = DosyaKurallari.izinDurumu(k, null);
                boolean girisYok = k.oku("İşe Giriş Tarihi").isEmpty();
                return new Object[] { k.oku("Ad Soyad"), k.oku("Görevi"), k.oku("Telefon"), k.oku("E-posta"),
                    girisYok ? "Girilmedi" : tarih(k, "İşe Giriş Tarihi"), girisYok ? "" : DosyaKurallari.kidem(k),
                    girisYok ? "" : izin[0] + " gün", girisYok ? "" : izin[1] + " gün", girisYok ? "" : izin[2] + " gün",
                    bekleyenIzin(k) == 0 ? "" : bekleyenIzin(k) + " talep",
                    siradakiIzin(k), PersonelKurallari.durum(k) };
            case 12:
                BordroHesabi b = new BordroHesabi(k);
                return new Object[] { DosyaKurallari.personelAdi(k), (k.oku("Ay") + " " + k.oku("Yıl")).trim(), para(k, "Brüt Aylık Ücret"),
                    Veri.para(b.getKazanc()), Veri.para(Hesap.yuvarla(b.getSgk() + b.getIssizlik())), Veri.para(b.getKesilenVergi()),
                    Veri.para(b.getKesilenDamga()), Veri.para(b.getDigerKesinti()), Veri.para(b.getNet()), Veri.para(b.getMaliyet()),
                    Veri.tarihYazBos(BordroHesabi.odemeGunu(k)), k.oku("Durum") };
            case 15:
                boolean odenecek = k.oku("Ödeme Durumu").equals("Ödenecek");
                return new Object[] { tarih(k, "Tarih"), k.oku("Gider Adı"), k.oku("Gider Türü"), k.oku("Firma / Kişi"),
                    Veri.para(Hesap.yuvarla(k.sayi("Tutar") - DosyaKurallari.giderKdv(k))), Veri.para(DosyaKurallari.giderKdv(k)), para(k, "Tutar"), (k.oku("Belge Türü") + " " + k.oku("Belge No")).trim(), k.oku("Ödeme Şekli"), k.oku("Ödeme Durumu"),
                    tarih(k, "Son Ödeme Tarihi"), odenecek ? kalanYaz(k.oku("Son Ödeme Tarihi")) : "", Veri.kisiAdi(k.getEkleyen()) };
            case 19:
                Muvekkil m = DosyaKurallari.muvekkili(k);
                return new Object[] { tarih(k, "Belge Tarihi"), k.oku("Yetki Veren"), k.oku("Yetki Verilen"), k.oku("Yetki Verilenin Barosu"),
                    m == null ? "" : m.getAdSoyad(), dosya.isEmpty() ? "Müvekkilin bütün işleri" : dosya,
                    k.oku("Geçerlilik Bitişi").isEmpty() ? "Süresiz" : tarih(k, "Geçerlilik Bitişi"), kalanYaz(k.oku("Geçerlilik Bitişi")), k.oku("Durum") };
            default:
                return new Object[] { tarih(k, "Dilekçe Tarihi"), dosya, (tarih(k, "Duruşma Tarihi") + " " + k.oku("Duruşma Saati")).trim(),
                    k.oku("Mazeret Türü"), tekSatir(k.oku("Mazeret Açıklaması")), k.oku("Durum"),
                    (tarih(k, "Yeni Duruşma Tarihi") + " " + k.oku("Yeni Duruşma Saati")).trim(), k.oku("Vekil"),
                    k.oku("Sorumlu").isEmpty() ? "" : Veri.kisiAdi(k.oku("Sorumlu")) };
        }
    }

    // Personelin onay bekleyen izin sayısı
    private static int bekleyenIzin(DosyaKaydi personel) {
        int sayac = 0;
        for (DosyaKaydi i : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            sayac += i.oku("Personel").equals("#" + personel.getId()) && i.oku("Durum").equals("Talep edildi") ? 1 : 0;
        }
        return sayac;
    }

    // Personelin süren veya en yakın onaylı izni: "15.12.2026 - 18.12.2026"
    private static String siradakiIzin(DosyaKaydi personel) {
        DosyaKaydi yakin = null;
        for (DosyaKaydi i : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            boolean uygun = i.oku("Personel").equals("#" + personel.getId()) && i.oku("Durum").equals("Onaylandı")
                    && Veri.kalanGun(i.oku("Bitiş Tarihi")) >= 0;
            if (uygun && (yakin == null || i.oku("Başlangıç Tarihi").compareTo(yakin.oku("Başlangıç Tarihi")) < 0)) {
                yakin = i;
            }
        }
        return yakin == null ? "" : tarih(yakin, "Başlangıç Tarihi") + " - " + tarih(yakin, "Bitiş Tarihi");
    }

    // Tablodaki yazının rengini seçer: kırmızı sorun, turuncu bekleyen, yeşil biten iş.
    protected Color hucreRengi(String sutun, String metin) {
        if (sutun.equals("Kalan İzin") && metin.startsWith("-")) {
            return Tasarim.KIRMIZI;
        }
        if (metin.equals("Ödenecek") || metin.equals("Girilmedi") || (sutun.equals("Durum") && metin.equals("İzinli")) || sutun.equals("Onay Bekleyen İzin")) {
            return Tasarim.TURUNCU;
        }
        if (metin.equals("Ödendi") || metin.equals("İmzalandı")) {
            return Tasarim.YESIL;
        }
        if (metin.equals("Ayrıldı") || metin.equals("Pasif") || metin.equals("Kullanımdan kaldırıldı")) {
            return Tasarim.SOLUK_YAZI;
        }
        return super.hucreRengi(sutun, metin);
    }

    // Özet kartı: her ekranın kendi toplamları
    protected String[][] ozet() {
        switch (modulNo) {
            case 11:
                return personelOzeti();
            case 12:
                return bordroOzeti();
            case 15:
                return giderOzeti();
            case 19:
                int dolan = 0;
                for (Kayit kayit : tablodakiler) {
                    String bitis = ((DosyaKaydi) kayit).oku("Geçerlilik Bitişi");
                    dolan += !bitis.isEmpty() && Veri.kalanGun(bitis) < 0 ? 1 : 0;
                }
                return new String[][] { { "Yetki belgesi", "" + tablodakiler.size() }, { "İmzalandı", "" + durumSay("İmzalandı") },
                    { "Taslak", "" + durumSay("Taslak") }, { "Süresi dolan", "" + dolan, "uyarı" } };
            default:
                return new String[][] { { "Dilekçe", "" + tablodakiler.size() }, { "Taslak", "" + durumSay("Taslak") },
                    { "Sunuldu", "" + durumSay("Sunuldu") }, { "Kabul edildi", "" + durumSay("Kabul edildi") },
                    { "Reddedildi", "" + durumSay("Reddedildi"), "uyarı" } };
        }
    }

    // Büro Giderleri'nde ikinci kart: büronun bu ay ve bu yılki kâr/zararı. Yalnızca Kurucu Avukat ve tam yetkili görür.
    protected String[][] ekOzet() {
        return modulNo == 15 ? Rapor.karZararOzeti() : new String[0][];
    }

    private int durumSay(String durum) {
        int sayac = 0;
        for (Kayit k : tablodakiler) {
            sayac += ((DosyaKaydi) k).oku("Durum").equals(durum) ? 1 : 0;
        }
        return sayac;
    }

    private String[][] personelOzeti() {
        // Çalışan yalnızca kendisini gördüğü için büronun sayıları yerine kendi izin durumu yazar
        if (!Veri.aktifKullanici.tamYetkiliMi()) {
            DosyaKaydi p = PersonelKurallari.karti(Veri.aktifKullanici);
            if (p == null || p.oku("İşe Giriş Tarihi").isEmpty()) {
                return new String[][] { { "Yıllık izin", "İşe giriş tarihiniz girilmedi" } };
            }
            int[] izin = DosyaKurallari.izinDurumu(p, null);
            return new String[][] { { "Hak edilen yıllık izin", izin[0] + " gün" }, { "Kullanılan izin", izin[1] + " gün" },
                { "Kalan izin", izin[2] + " gün" }, { "Onay bekleyen talebim", "" + bekleyenIzin(p) } };
        }
        int calisan = 0;
        int bekleyen = 0;
        int izinde = 0;
        for (Kayit k : tablodakiler) {
            bekleyen += bekleyenIzin((DosyaKaydi) k);
            String durum = PersonelKurallari.durum((DosyaKaydi) k);
            izinde += durum.equals("İzinli") ? 1 : 0;
            calisan += durum.equals("İzinli") || durum.equals("Çalışıyor") ? 1 : 0;     // İzinli kişi de büronun çalışanıdır
        }
        return new String[][] { { "Çalışan personel", "" + calisan }, { "Bugün izinde", "" + izinde },
            { "Onay bekleyen izin", "" + bekleyen, "uyarı" } };
    }

    // Tablodaki bordroları tek tek toplar ve üstteki özet kartlarına yazılacak değerleri verir.
    private String[][] bordroOzeti() {
        double kazanc = 0;
        double net = 0;
        double maliyet = 0;
        for (Kayit k : tablodakiler) {
            BordroHesabi h = new BordroHesabi((DosyaKaydi) k);
            kazanc += h.getKazanc();
            net += h.getNet();
            maliyet += h.getMaliyet();
        }
        return new String[][] { { "Bordro", "" + tablodakiler.size() }, { "Henüz ödenmeyen", "" + (tablodakiler.size() - durumSay("Ödendi")) },
            { "Brüt kazanç", Veri.para(kazanc) }, { "Net ödenecek", Veri.para(net) }, { "İşveren maliyeti", Veri.para(maliyet) } };
    }

    private String[][] giderOzeti() {
        double toplam = 0;
        double kdv = 0;
        double odenecek = 0;
        double geciken = 0;
        for (Kayit kayit : tablodakiler) {
            DosyaKaydi k = (DosyaKaydi) kayit;
            toplam += k.sayi("Tutar");
            kdv += DosyaKurallari.giderKdv(k);
            if (k.oku("Ödeme Durumu").equals("Ödenecek")) {
                odenecek += k.sayi("Tutar");
                geciken += k.tarih("Son Ödeme Tarihi") != null && k.tarih("Son Ödeme Tarihi").isBefore(LocalDate.now()) ? k.sayi("Tutar") : 0;
            }
        }
        // İlk iki sayının toplamı üçüncüyü verir: KDV hariç gider + KDV = genel toplam
        return new String[][] { { "Toplam Gider (KDV hariç)", Veri.para(Hesap.yuvarla(toplam - kdv)) }, { "Toplam KDV", Veri.para(kdv) },
            { "Genel Toplam", Veri.para(toplam) }, { "Toplam Ödenecek", Veri.para(odenecek) },
            { "Gecikmiş Ödeme", Veri.para(geciken), "uyarı" } };
    }

    // Yeni Kayıt butonu. Önce gerekli kayıt var mı diye bakar, yoksa kullanıcıyı uyarır.
    protected void yeni() {
        if (modulNo == 12 && Veri.kullanicilar.size() < 2) {
            Tasarim.uyari(this, "Bordro bir çalışana bağlanır. Önce Yetkiler ve Erişim ekranından kullanıcı ekleyin.");
        } else if (modulNo == 19 && Veri.muvekkiller.isEmpty()) {
            Tasarim.uyari(this, "Yetki belgesi bir müvekkilin vekâletnamesine dayanır. Önce Müvekkiller ekranından müvekkil ekleyin.");
        } else if (modulNo == 20 && Veri.modulKayitlari(5).isEmpty()) {
            Tasarim.uyari(this, "Mazeret dilekçesi bir davaya bağlanır. Önce Dava Dosyaları ekranından dosya ekleyin.");
        } else {
            super.yeni();
            durusmayiAktar();
        }
    }

    // Sil butonu. Programa giriş yapabilen personel silinemez, diğer kayıtlar üst sınıftaki gibi silinir.
    protected void sil() {
        Kayit k = modulNo == 11 ? secili() : null;
        if (modulNo == 11 && k == null) {
            return;
        }
        if (modulNo == 11 && PersonelKurallari.kullanici((DosyaKaydi) k) != null) {
            Tasarim.uyari(this, "Bu kişi programın kullanıcısı olduğu için silinemez.\nİşten ayrıldıysa Yetkiler ve Erişim ekranında hesabını pasif yapın veya silin.");
            return;
        }
        super.sil();
    }

    protected void duzenle() {
        super.duzenle();
        durusmayiAktar();
    }

    // Kabul edilen mazeretteki yeni duruşma günü dava dosyasına (oradan da takvime) aktarılır
    private void durusmayiAktar() {
        if (modulNo != 20 || tablo.getSelectedRow() < 0) {
            return;
        }
        DosyaKaydi k = (DosyaKaydi) tablodakiler.get(tablo.getSelectedRow());
        DosyaKaydi dava = Veri.dosyaBul(k.oku("Dosya"));
        boolean ayniDurusma = dava != null && dava.oku("Sonraki Duruşma").equals(k.oku("Duruşma Tarihi"));      // Dosya bu arada değişmediyse
        if (!ayniDurusma || !k.oku("Durum").equals("Kabul edildi") || k.oku("Yeni Duruşma Tarihi").isEmpty()) {
            return;
        }
        if (Tasarim.onay(this, DosyaKurallari.dosyaAdi(dava) + "\n\nSonraki duruşma " + (tarih(k, "Yeni Duruşma Tarihi") + " "
                + k.oku("Yeni Duruşma Saati")).trim() + " olarak değiştirilsin mi? Takvim de güncellenir.")) {
            String sorun = durusmaYaz(k, dava);
            if (!sorun.isEmpty()) {
                Tasarim.uyari(this, sorun);
            }
        }
    }

    static String durusmaYaz(DosyaKaydi mazeret, DosyaKaydi dava) {
        DosyaKaydi eski = dava.kopya();
        dava.yaz("Sonraki Duruşma", mazeret.oku("Yeni Duruşma Tarihi"));
        if (!mazeret.oku("Yeni Duruşma Saati").isEmpty()) {
            dava.yaz("Duruşma Saati", mazeret.oku("Yeni Duruşma Saati"));
        }
        return kaydet(dava, eski, "duruşma tarihi mazeret dilekçesinden güncellendi");
    }
}
