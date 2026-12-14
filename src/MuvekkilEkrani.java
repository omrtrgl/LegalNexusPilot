import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;

// MuvekkilEkrani (Müvekkil Portalı): Uygulama içinden müvekkil ekleme, güncelleme, silme ve vekâlet belgesi
// ilişkilendirme ekranı. Ayrı bir web sitesi değildir. Bilgiler ortak kayıt formunda (KayitFormu) düzenlenir.
public class MuvekkilEkrani extends ListeEkrani {
    static final String VEKALET = "Vekâletname Dosyası";           // Formdaki dosya alanının adı

    // Yapıcı metot: ortak liste ekranına üç vekâlet butonu ekler ve tabloyu doldurur.
    public MuvekkilEkrani(AnaPencere ana) {
        super(ana, 10);
        dugmeEkle("Vekâlet Yükle", false, "Seçili müvekkile vekâlet dosyası ekler veya dosyayı değiştirir (her dosya türü)")
                .addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                vekaletYukle();
            }
        });
        dugmeEkle("Vekâleti Aç", false, "Seçili müvekkilin vekâlet dosyasını açar").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                vekaletAc();
            }
        });
        dugmeEkle("Vekâleti Sil", false, "Seçili müvekkilin vekâlet dosyasını siler; müvekkil kaydı kalır").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                vekaletSil();
            }
        });
        doldur();
    }

    protected String[] sutunAdlari() {
        return new String[] { "Ad Soyad / Unvan", "Tür", "TCKN / VKN", "Telefon", "E-posta", "Yetkili Kişi", "Vekâletname", "Vekâletname Bitişi",
            "Vekâlet Belgesi", "Açık İcra", "Açık Dava", "Avans Bakiyesi", "Durum" };
    }

    protected String[] suzgecler() {
        return new String[] { "Aktif ve pasif", "Aktif", "Pasif" };
    }

    // Aranan yazıya ve seçilen duruma uyan müvekkilleri listeler.
    protected ArrayList<Kayit> kayitlariSec(String aranan, String suzgec) {
        ArrayList<Kayit> sonuc = new ArrayList<>();
        for (Muvekkil m : Veri.muvekkiller) {
            String metin = Veri.kucuk(m.getAdSoyad() + " " + m.getTelefon() + " " + m.getEposta() + " " + m.ekOku("TCKN / VKN") + " "
                    + m.ekOku("Yetkili Kişi") + " " + m.getNotlar());
            if (metin.contains(aranan) && (suzgec.isEmpty() || suzgec.equals("Aktif") == m.aktifMi())) {
                sonuc.add(m);
            }
        }
        return sonuc;
    }

    // Bir müvekkili tablonun satırına çevirir. Vekâletname bilgileri tek sütunda birleştirilir.
    protected Object[] satir(Kayit kayit) {
        Muvekkil m = (Muvekkil) kayit;
        String vekaletname = m.ekOku("Vekâletname Noteri");
        if (!m.ekOku("Vekâletname Tarihi").isEmpty()) {
            vekaletname = (vekaletname + " " + Veri.tarihYaz(m.ekOku("Vekâletname Tarihi"))).trim();
        }
        if (!m.ekOku("Vekâletname Yevmiye No").isEmpty()) {
            vekaletname = (vekaletname + " / " + m.ekOku("Vekâletname Yevmiye No")).trim();
        }
        return new Object[] { m.getAdSoyad(), m.ekOku("Müvekkil Türü").startsWith("Tüzel") ? "Tüzel kişi" : "Gerçek kişi", m.ekOku("TCKN / VKN"),
            m.getTelefon(), m.getEposta(), m.ekOku("Yetkili Kişi"), vekaletname, bitisYaz(m), m.vekaletVarMi() ? "Var" : "Yok",
            "" + acikDosya(m, 4), "" + acikDosya(m, 5), Veri.para(avansBakiyesi(m)), m.aktifMi() ? "Aktif" : "Pasif" };
    }

    private static String bitisYaz(Muvekkil m) {
        String bitis = m.ekOku("Vekâletname Bitiş Tarihi");
        if (bitis.isEmpty()) {
            return "";
        }
        return Veri.tarihYaz(bitis) + (Veri.kalanGun(bitis) < 0 ? " (süresi doldu)" : "");
    }

    // Müvekkilin sonuçlanmamış icra (4) veya dava (5) dosyası sayısı
    static int acikDosya(Muvekkil m, int modulNo) {
        int sayac = 0;
        for (DosyaKaydi d : Veri.modulKayitlari(modulNo)) {
            if (d.oku("Müvekkil").equals("#" + m.getId()) && !DosyaKurallari.sonuclandiMi(d)) {
                sayac++;
            }
        }
        return sayac;
    }

    // Alınan masraf avansı - yapılan masraf (Dosya Muhasebesi kayıtlarından). Eksi ise büro cebinden harcamıştır.
    static double avansBakiyesi(Muvekkil m) {
        double bakiye = 0;
        for (DosyaKaydi k : Veri.modulKayitlari(13)) {
            if (DosyaKurallari.muvekkili(k) != m) {
                continue;
            }
            if (k.oku("İşlem Türü").startsWith("Masraf avansı")) {
                bakiye += k.sayi("Tutar");
            } else if (k.oku("İşlem Türü").equals("Masraf")) {
                bakiye -= k.sayi("Tutar");
            }
        }
        return bakiye;
    }

    protected Color hucreRengi(String sutun, String metin) {
        if (metin.endsWith("(süresi doldu)") || (sutun.equals("Vekâlet Belgesi") && metin.equals("Yok"))
                || (sutun.equals("Avans Bakiyesi") && metin.startsWith("-"))) {
            return Tasarim.KIRMIZI;
        }
        return metin.equals("Pasif") ? Tasarim.SOLUK_YAZI : Tasarim.YAZI;
    }

    // Özet kartları: aktif müvekkil, açık dosya, vekâleti olmayanlar ve toplam avans.
    protected String[][] ozet() {
        int aktif = 0;
        int belgesiz = 0;
        int dosya = 0;
        double avans = 0;
        for (Kayit k : tablodakiler) {
            Muvekkil m = (Muvekkil) k;
            aktif += m.aktifMi() ? 1 : 0;
            belgesiz += m.aktifMi() && !m.vekaletVarMi() ? 1 : 0;
            dosya += acikDosya(m, 4) + acikDosya(m, 5);
            avans += avansBakiyesi(m);
        }
        return new String[][] { { "Aktif müvekkil", "" + aktif }, { "Açık dosya", "" + dosya }, { "Vekâlet belgesi olmayan", "" + belgesiz, "uyarı" },
            { "Toplam avans bakiyesi", Veri.para(avans) } };
    }

    // Formdaki bilgileri kontrol eder; hata yoksa "" döner
    public static String bilgiKontrol(String adSoyad, String telefon, String eposta) {
        if (adSoyad.isEmpty()) {
            return "Ad soyad / unvan boş bırakılamaz.";
        }
        if (adSoyad.length() > 100) {
            return "Ad soyad en fazla 100 karakter olabilir.";
        }
        if (!telefon.isEmpty()) {
            // Telefon yalnızca rakamlardan oluşmalı ve 10-11 haneli olmalı
            for (int i = 0; i < telefon.length(); i++) {
                if (!Character.isDigit(telefon.charAt(i))) {
                    return "Telefon yalnızca rakamlardan oluşmalıdır (boşluk kullanmayın).";
                }
            }
            if (telefon.length() < 10 || telefon.length() > 11) {
                return "Telefon 10 veya 11 haneli olmalıdır.";
            }
        }
        if (!eposta.isEmpty()) {
            int et = eposta.indexOf('@');
            if (et < 1 || eposta.indexOf('.', et) < et + 2 || eposta.endsWith(".") || eposta.contains(" ")) {
                return "E-posta adresi geçersiz (örnek: ad@alanadi.com).";
            }
        }
        return "";
    }

    // Bilgi denetimi + aynı müvekkilin ikinci kez kaydedilmemesi (form kaydedilirken DosyaKurallari çağırır)
    public static String kuralKontrol(DosyaKaydi k) {
        String hata = bilgiKontrol(k.oku("Ad Soyad / Unvan"), k.oku("Telefon"), k.oku("E-posta"));
        if (!hata.isEmpty()) {
            return hata;
        }
        boolean tuzel = k.oku("Müvekkil Türü").startsWith("Tüzel");
        if (!k.oku("TCKN / VKN").isEmpty() && k.oku("TCKN / VKN").length() != (tuzel ? 10 : 11)) {
            return tuzel ? "Tüzel kişinin vergi numarası 10 hanelidir." : "Gerçek kişinin T.C. kimlik numarası 11 hanelidir.";
        }
        for (Muvekkil m : Veri.muvekkiller) {
            if (m.getId() == k.getId()) {
                continue;
            }
            boolean ayniKisi = Veri.kucuk(m.getAdSoyad()).equals(Veri.kucuk(k.oku("Ad Soyad / Unvan"))) && m.getTelefon().equals(k.oku("Telefon"));
            boolean ayniNo = !k.oku("TCKN / VKN").isEmpty() && m.ekOku("TCKN / VKN").equals(k.oku("TCKN / VKN"));
            if (ayniKisi || ayniNo) {
                return "Bu " + (ayniNo ? "kimlik / vergi numarasıyla" : "ad ve telefonla") + " kayıtlı bir müvekkil zaten var: " + m.getAdSoyad();
            }
        }
        return "";
    }

    protected void yeni() {
        formAc(null);
    }

    protected void duzenle() {
        Muvekkil m = (Muvekkil) secili();
        if (m != null) {
            formAc(m);
        }
    }

    // Müvekkili formda açar, kaydedilirse listeye yazar. m: düzenlenen müvekkil (yeni kayıtta null)
    private void formAc(Muvekkil m) {
        DosyaKaydi k = formaCevir(m);
        DosyaKaydi eski = k.kopya();
        if (!KayitFormu.ac(this, m == null ? "Yeni Müvekkil" : "Müvekkil - " + m.getAdSoyad(), Alanlar.liste(10), k)) {
            return;
        }
        boolean yeni = (m == null);
        if (yeni) {
            m = new Muvekkil(Veri.yeniId(), "", "", "", "", "", "");
            Veri.muvekkiller.add(m);
        }
        String hata = kaydet(m, k, eski, yeni);
        if (!hata.isEmpty()) {
            Tasarim.hata(this, hata);
        }
        doldur();
        sec(m);
    }

    // Formdaki bilgileri müvekkile ve dosyaya yazar; yeni seçilen vekâlet dosyasını veri klasörüne kopyalar, eskisini siler.
    // Dosyaya yazılamazsa her şey eski hâline döner. Sorun yoksa "" döner.
    static String kaydet(Muvekkil m, DosyaKaydi k, DosyaKaydi eski, boolean yeni) {
        String sorun = "";
        String eskiYol = eski.oku(VEKALET);
        String yeniYol = k.oku(VEKALET);
        if (!yeniYol.isEmpty() && !yeniYol.equals(eskiYol)) {
            try {
                // Adın içindeki sıra numarası, aynı adlı yeni dosyanın eskisinin üzerine yazılmasını önler
                int sira = 1;
                while (eskiYol.startsWith("belgeler/vekalet_" + m.getId() + "_" + sira + "_")) {
                    sira++;
                }
                yeniYol = Veri.belgeKopyala(new File(yeniYol), "vekalet_" + m.getId() + "_" + sira);
            } catch (Exception e) {
                sorun = "Müvekkil kaydedildi, ancak vekâlet dosyası kopyalanamadı: " + e.getMessage();
                yeniYol = eskiYol;
            }
            k.yaz(VEKALET, yeniYol);
        }
        formdanYaz(m, k);
        if (!Veri.muvekkilleriKaydet()) {
            if (yeni) {
                Veri.muvekkiller.remove(m);
            } else {
                formdanYaz(m, eski);                  // Dosyaya yazılamadıysa ekranda da değişmiş görünmesin
            }
            if (!yeniYol.equals(eskiYol)) {
                Veri.belgeSil(yeniYol);
            }
            return "Müvekkil dosyaya yazılamadı.";
        }
        if (!yeniYol.equals(eskiYol)) {
            Veri.belgeSil(eskiYol);                   // Önce kayıt güncellenir, sonra eski dosya silinir
        }
        Veri.denetimEkle(yeni ? "Müvekkil eklendi" : "Müvekkil güncellendi", "No " + m.getId()
                + (yeni ? "" : " (değişen: " + k.degisenler(eski) + ")"));
        return sorun;
    }

    // Müvekkil nesnesi ile formun kullandığı "alan adı - değer" kaydı arasındaki dönüşüm
    static DosyaKaydi formaCevir(Muvekkil m) {
        DosyaKaydi k = new DosyaKaydi(m == null ? 0 : m.getId(), 10, "", "");
        if (m != null) {
            k.yaz("Ad Soyad / Unvan", m.getAdSoyad());
            k.yaz("Telefon", m.getTelefon());
            k.yaz("E-posta", m.getEposta());
            k.yaz("Adres", m.getAdres());
            k.yaz("Not", m.getNotlar());
            k.yaz(VEKALET, m.getVekaletDosyasi());
            for (String ad : Muvekkil.EK_ALANLAR) {
                k.yaz(ad, m.ekOku(ad));
            }
        }
        return k;
    }

    // Formda yazılan bilgileri müvekkil nesnesine aktarır.
    static void formdanYaz(Muvekkil m, DosyaKaydi k) {
        m.setAdSoyad(k.oku("Ad Soyad / Unvan"));
        m.setTelefon(k.oku("Telefon"));
        m.setEposta(k.oku("E-posta"));
        m.setAdres(k.oku("Adres"));
        m.setNotlar(k.oku("Not"));
        m.setVekaletDosyasi(k.oku(VEKALET));
        for (String ad : Muvekkil.EK_ALANLAR) {
            m.ekYaz(ad, k.oku(ad));
        }
    }

    // Araç çubuğundaki vekâlet butonları: formu açmadan dosyayı ekler, açar veya siler
    private void vekaletYukle() {
        Muvekkil m = (Muvekkil) secili();
        if (m == null) {
            return;
        }
        File f = BelgeKutusu.dosyaSec(this);
        if (f == null || (m.vekaletVarMi() && !Tasarim.onay(this, "Bu müvekkilin vekâlet dosyası var. Yenisiyle değiştirilsin mi?"))) {
            return;
        }
        vekaletDegistir(m, f.getAbsolutePath());
    }

    private void vekaletAc() {
        Muvekkil m = (Muvekkil) secili();
        if (m != null && vekaletiVarMi(m)) {
            BelgeKutusu.ac(this, m.getVekaletDosyasi());
            Veri.denetimEkle("Vekâlet belgesi açıldı", "Müvekkil No " + m.getId());
        }
    }

    private void vekaletSil() {
        Muvekkil m = (Muvekkil) secili();
        if (m != null && vekaletiVarMi(m) && Tasarim.onay(this, m.getAdSoyad() + " müvekkilinin vekâlet dosyası silinsin mi?\n"
                + BelgeKutusu.dosyaAdi(m.getVekaletDosyasi()) + "\nBu işlem geri alınamaz.")) {
            vekaletDegistir(m, "");
        }
    }

    private boolean vekaletiVarMi(Muvekkil m) {
        if (!m.vekaletVarMi()) {
            Tasarim.uyari(this, "Bu müvekkile vekâlet dosyası eklenmemiş.");
        }
        return m.vekaletVarMi();
    }

    // Müvekkilin vekâlet dosyasını değiştirip kaydeder. Hata olursa mesaj gösterir.
    private void vekaletDegistir(Muvekkil m, String yol) {
        DosyaKaydi eski = formaCevir(m);
        DosyaKaydi k = eski.kopya();
        k.yaz(VEKALET, yol);
        String hata = kaydet(m, k, eski, false);
        if (!hata.isEmpty()) {
            Tasarim.hata(this, hata);
        }
        doldur();
        sec(m);
    }

    // Seçili müvekkili onay alarak siler (vekâlet belgesi de silinir). Dosyası olan müvekkil silinmez.
    protected void sil() {
        Muvekkil m = (Muvekkil) secili();
        if (m == null) {
            return;
        }
        int bagli = 0;
        for (DosyaKaydi k : Veri.dosyalar) {
            if (k.oku("Müvekkil").equals("#" + m.getId())) {
                bagli++;
            }
        }
        if (bagli > 0) {
            Tasarim.uyari(this, m.getAdSoyad() + " silinemez; " + bagli + " dosya veya muhasebe kaydı bu müvekkile bağlı.\n"
                    + "Çalışmanız bittiyse durumunu \"Pasif\" yapabilirsiniz.");
            return;
        }
        if (!Tasarim.onay(this, m.getAdSoyad() + " ve vekâlet belgesi silinsin mi? Bu işlem geri alınamaz.")) {
            return;
        }
        Veri.muvekkiller.remove(m);
        if (Veri.muvekkilleriKaydet()) {
            Veri.belgeSil(m.getVekaletDosyasi());
            Veri.denetimEkle("Müvekkil silindi", "No " + m.getId());
        } else {
            Veri.muvekkiller.add(m);   // Dosyaya yazılamadıysa listeye geri koy
        }
        doldur();
    }
}
