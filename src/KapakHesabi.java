import java.time.LocalDate;
import java.util.ArrayList;

// KapakHesabi: Bir icra dosyasının verilen tarihteki borç dökümü (dosya kapak hesabı).
// Sıra: asıl alacak + takip öncesi faiz + diğer alacak kalemleri = takip çıkışı; buna takip sonrası faiz, masraf,
// vekâlet ücreti ve tahsil harcı eklenir, yapılan tahsilatlar düşülür.
// Sonuç tahminîdir; icra dairesinin yapacağı hesap esastır.
public class KapakHesabi {
    // Tahsil harcı aşamaları. Haricen tahsil ve vazgeçmede harcın yarısı alınır (Harçlar K. m.23); haricen tahsilde uygulama tartışmalıdır.
    public static final String HARC_ASAMALARI = "Tebliğden sonra, hacizden önce|Hacizden sonra, satıştan önce|Satışla tahsil|Maaş haczi"
            + "|Haricen tahsil / vazgeçme (hacizden önce)|Haricen tahsil / vazgeçme (hacizden sonra)|Tebliğden önce ödeme (harç yok)|Harç yok";

    private double asilAlacak;
    private double islemisFaiz;
    private double digerKalemler;
    private double takipCikisi;
    private double sonrakiFaiz;
    private double masraf;
    private double vekaletUcreti;
    private double harcOrani;
    private double tahsilHarci;
    private double pesinHarc;
    private double toplam;
    private double tahsilat;
    private double vekaletTahsilati;                           // Tahsilatın vekâlet ücretinden düşen kısmı
    private ArrayList<Integer> odemeNolari = new ArrayList<>();      // Tahsilat kayıtlarının numaraları
    private ArrayList<Double> vekaletPaylari = new ArrayList<>();    // Aynı sırada: her tahsilatın vekâlet ücretine giden kısmı
    private double kalanAsil;
    private double kalan;
    private double cezaeviHarci;
    private ArrayList<String> uyarilar = new ArrayList<>();

    public KapakHesabi(DosyaKaydi k, LocalDate hesapTarihi) {
        this(k, hesapTarihi, k.oku("Tahsil Harcı Aşaması"));
    }

    // harcAsamasi ayrı verilebilir: kapak hesabı penceresinde "bugün hacizden sonra ödenirse" gibi denemeler yapılır
    public KapakHesabi(DosyaKaydi k, LocalDate hesapTarihi, String harcAsamasi) {
        this(k, hesapTarihi, harcAsamasi, null);
    }

    // Dosyanın Dosya Muhasebesi'ndeki hareketleri. yazilan: formda yazılan, henüz kaydedilmemiş hareket (yoksa null); kayıtlı hâlinin yerine geçer
    public static ArrayList<DosyaKaydi> hareketler(DosyaKaydi dosya, DosyaKaydi yazilan) {
        ArrayList<DosyaKaydi> liste = new ArrayList<>();
        for (DosyaKaydi m : Veri.modulKayitlari(13)) {
            if (m.oku("Dosya").equals("#" + dosya.getId()) && (yazilan == null || m.getId() != yazilan.getId())) {
                liste.add(m);
            }
        }
        if (yazilan != null && yazilan.oku("Dosya").equals("#" + dosya.getId())) {
            liste.add(yazilan);
        }
        return liste;
    }

    public KapakHesabi(DosyaKaydi k, LocalDate hesapTarihi, String harcAsamasi, DosyaKaydi yazilan) {
        // Kapanan dosyada hesap kapanış gününde durur: sonradan faiz işlemez, yeni tarife uygulanmaz
        LocalDate kapanis = TahsilatKurallari.kapaliMi(k) ? k.tarih("Kapanış Tarihi") : null;
        if (kapanis != null && hesapTarihi.isAfter(kapanis)) {
            hesapTarihi = kapanis;
        }
        LocalDate takipTarihi = k.tarih("Takip Tarihi");
        asilAlacak = k.sayi("Asıl Alacak");
        digerKalemler = k.sayi("Diğer Alacak Kalemleri");

        // 1) Takip öncesi işlemiş faiz: elle girildiyse o tutar, değilse faiz başlangıcından takip tarihine kadar hesap
        String oncekiTur = k.oku("Takip Öncesi Faiz");
        if (oncekiTur.startsWith("Elle")) {
            islemisFaiz = k.sayi("İşlemiş Faiz Tutarı");
        } else {
            islemisFaiz = Hesap.faiz(asilAlacak, oncekiTur, k.sayi("Takip Öncesi Sabit Oran (%)"), k.tarih("Faiz Başlangıç Tarihi"),
                    takipTarihi, uyarilar);
            if (oncekiTur.isEmpty()) {
                uyarilar.add("Takip öncesi faiz türü seçilmediği için takipten önceki faiz hesaplanmadı.");
            } else if (!oncekiTur.startsWith("Faiz yok") && k.tarih("Faiz Başlangıç Tarihi") == null) {
                uyarilar.add("Faiz başlangıç tarihi girilmediği için takip öncesi faiz hesaplanmadı.");
            }
        }
        takipCikisi = Hesap.yuvarla(asilAlacak + islemisFaiz + digerKalemler);

        // 2) Masraflar: formdakiler + Dosya Muhasebesi'nde bu dosyaya yazılan masraflar
        masraf = k.sayi("Başvurma Harcı") + k.sayi("Vekâlet Suret Harcı") + k.sayi("Tebligat Gideri") + k.sayi("Diğer Masraflar");
        double sonrakiMasraf = 0;
        ArrayList<DosyaKaydi> hareketler = new ArrayList<>();      // Masraf ve tahsilatlar, tarih sırasıyla
        for (DosyaKaydi m : hareketler(k, yazilan)) {
            LocalDate tarih = m.tarih("Tarih");
            if (tarih == null || tarih.isAfter(hesapTarihi)) {
                continue;
            }
            boolean masrafMi = m.oku("İşlem Türü").equals("Masraf") && !m.oku("Kapak Hesabına Ekle").equals("Hayır");
            if (masrafMi) {
                sonrakiMasraf += m.sayi("Tutar");
            }
            if (masrafMi || m.oku("İşlem Türü").equals("Borçludan tahsilat")) {
                // Aynı gün hem masraf hem ödeme varsa masraf öne geçer
                int sira = 0;
                while (sira < hareketler.size() && (hareketler.get(sira).tarih("Tarih").isBefore(tarih)
                        || (hareketler.get(sira).tarih("Tarih").equals(tarih) && !masrafMi))) {
                    sira++;
                }
                hareketler.add(sira, m);
            }
        }
        double acikGider = masraf;               // Baştan bilinen masraflar; muhasebedekiler aşağıda kendi gününde eklenir
        masraf = Hesap.yuvarla(masraf + sonrakiMasraf);

        // 3) Vekâlet ücreti (takip çıkışı üzerinden, tarife m.11)
        String ucretTuru = k.oku("Vekâlet Ücreti");
        if (ucretTuru.startsWith("Elle")) {
            vekaletUcreti = k.sayi("Vekâlet Ücreti Tutarı");
        } else if (!ucretTuru.startsWith("Yok")) {
            vekaletUcreti = Hesap.vekaletUcreti(takipCikisi, hesapTarihi);
            if (ucretTuru.startsWith("Ödeme süresinde")) {
                vekaletUcreti = Hesap.yuvarla(vekaletUcreti * 0.75);
            }
        }

        // 4) Takip sonrası faiz yalnızca asıl alacağa yürür. Her tahsilat önce vekâlet ücretinden, sonra masraftan, sonra faizden,
        //    kalanı asıl alacaktan düşer (TBK m.100, İİK m.138); faiz ödemeden sonra azalan asıl alacak üzerinden devam eder.
        String sonrakiTur = k.oku("Takip Sonrası Faiz");
        double sabit = k.sayi("Takip Sonrası Sabit Oran (%)");
        if (sonrakiTur.isEmpty()) {
            uyarilar.add("Takip sonrası faiz türü seçilmediği için takipten sonra faiz işletilmedi.");
        }
        double acikVekalet = vekaletUcreti;
        double acikFaiz = islemisFaiz + digerKalemler;
        kalanAsil = asilAlacak;
        LocalDate gun = takipTarihi;
        for (DosyaKaydi o : hareketler) {
            if (o.oku("İşlem Türü").equals("Masraf")) {
                acikGider += o.sayi("Tutar");    // Ödeme, kendisinden sonra yapılan masrafa sayılmaz
                continue;
            }
            double donemFaizi = Hesap.faiz(kalanAsil, sonrakiTur, sabit, gun, o.tarih("Tarih"), uyarilar);
            sonrakiFaiz += donemFaizi;
            acikFaiz += donemFaizi;
            if (gun != null && o.tarih("Tarih").isAfter(gun)) {
                gun = o.tarih("Tarih");
            }
            double para = o.sayi("Tutar");
            tahsilat += para;
            double vekalete = Hesap.yuvarla(Math.min(para, acikVekalet));
            acikVekalet -= vekalete;
            para -= vekalete;
            vekaletTahsilati += vekalete;
            odemeNolari.add(o.getId());
            vekaletPaylari.add(vekalete);
            double gidere = Math.min(para, acikGider);
            acikGider -= gidere;
            para -= gidere;
            double faize = Math.min(para, acikFaiz);
            acikFaiz -= faize;
            para -= faize;
            kalanAsil = Math.max(0, kalanAsil - para);
        }
        sonrakiFaiz = Hesap.yuvarla(sonrakiFaiz + Hesap.faiz(kalanAsil, sonrakiTur, sabit, gun, hesapTarihi, uyarilar));
        kalanAsil = Hesap.yuvarla(kalanAsil);
        tahsilat = Hesap.yuvarla(tahsilat);
        vekaletTahsilati = Hesap.yuvarla(vekaletTahsilati);

        // 5) Tahsil harcı takip çıkışı üzerinden alınır; takipten sonra işleyen faiz harca katılmaz (Harçlar K. m.20)
        harcOrani = harcOraniBul(harcAsamasi, hesapTarihi);
        tahsilHarci = Hesap.yuvarla(takipCikisi * harcOrani / 100);
        // İlama dayanmayan takipte baştan binde 5 peşin harç yatırılır ve sonunda tahsil harcından düşülür (m.29): toplamı artırmaz
        if (pesinHarcVarMi(k.oku("Takip Türü"))) {
            pesinHarc = Hesap.yuvarla(takipCikisi * Hesap.oran(Hesap.PESIN, takipTarihi == null ? hesapTarihi : takipTarihi) / 100);
        }
        // İcra dairesinin tahsil ettiği alacaktan alacaklı adına kesilir, borca eklenmez (2548 s.K. m.1).
        // Para icra dairesinden geçmediyse (haricen tahsil) kesilmez. Vekâlet ücreti ve masraf hesaba katılmaz.
        if (!harcAsamasi.startsWith("Haricen") && !harcAsamasi.equals("Harç yok")) {
            cezaeviHarci = Hesap.yuvarla((takipCikisi + sonrakiFaiz) * Hesap.oran(Hesap.CEZAEVI, hesapTarihi) / 100);
        }

        toplam = Hesap.yuvarla(takipCikisi + sonrakiFaiz + masraf + vekaletUcreti + tahsilHarci);
        kalan = Hesap.yuvarla(toplam - tahsilat);
        if (kalan < 0) {
            uyarilar.add("Tahsilat, hesaplanan borçtan fazla görünüyor.");
        }
        if (hesapTarihi.getYear() > 2026 && Hesap.enYeniOranYili() < hesapTarihi.getYear()) {
            uyarilar.add(hesapTarihi.getYear() + " yılının harç ve faiz oranları girilmemiş; \"Oranlar\" penceresinden ekleyin.");
        }
    }

    // Seçilen aşamadaki tahsil harcı yüzdesi
    public static double harcOraniBul(String asama, LocalDate tarih) {
        if (asama.startsWith("Hacizden sonra")) {
            return Hesap.oran(Hesap.TAHSIL_HACIZ, tarih);
        }
        if (asama.startsWith("Satışla")) {
            return Hesap.oran(Hesap.TAHSIL_SATIS, tarih);
        }
        if (asama.startsWith("Maaş")) {
            return Hesap.oran(Hesap.TAHSIL_MAAS, tarih);
        }
        if (asama.startsWith("Haricen")) {
            return Hesap.oran(asama.contains("önce") ? Hesap.TAHSIL_ONCE : Hesap.TAHSIL_HACIZ, tarih) / 2;
        }
        if (asama.contains("harç yok") || asama.equals("Harç yok")) {
            return 0;
        }
        return Hesap.oran(Hesap.TAHSIL_ONCE, tarih);
    }

    // Peşin harç yalnızca ilama dayanmayan para takiplerinde alınır
    public static boolean pesinHarcVarMi(String takipTuru) {
        return takipTuru.contains("Örnek 7") || takipTuru.contains("Örnek 8") || takipTuru.contains("Örnek 9")
                || takipTuru.contains("Örnek 10") || takipTuru.contains("Örnek 13");
    }

    public double getAsilAlacak() { return asilAlacak; }
    public double getIslemisFaiz() { return islemisFaiz; }
    public double getTakipCikisi() { return takipCikisi; }
    public double getSonrakiFaiz() { return sonrakiFaiz; }
    public double getMasraf() { return masraf; }
    public double getVekaletUcreti() { return vekaletUcreti; }
    public double getTahsilHarci() { return tahsilHarci; }
    public double getPesinHarc() { return pesinHarc; }
    public double getToplam() { return toplam; }
    public double getTahsilat() { return tahsilat; }
    public double getVekaletTahsilati() { return vekaletTahsilati; }

    // Verilen tahsilatın vekâlet ücretinden düşen kısmı; kalanı borçtan düşmüştür
    public double vekaletPayi(DosyaKaydi tahsilatKaydi) {
        int sira = odemeNolari.indexOf(tahsilatKaydi.getId());
        return sira < 0 ? 0 : vekaletPaylari.get(sira);
    }

    public double getKalanAsil() { return kalanAsil; }
    public double getKalan() { return kalan; }
    public double getCezaeviHarci() { return cezaeviHarci; }
    public ArrayList<String> getUyarilar() { return uyarilar; }

    // Hesabın dökümü: { kalem, tutar, açıklama }. Ara toplamların adı "=" ile başlar.
    public ArrayList<String[]> dokum() {
        ArrayList<String[]> d = new ArrayList<>();
        d.add(new String[] { "Asıl alacak", Veri.para(asilAlacak), "" });
        d.add(new String[] { "Takip öncesi işlemiş faiz", Veri.para(islemisFaiz), "" });
        if (digerKalemler > 0) {
            d.add(new String[] { "Diğer alacak kalemleri", Veri.para(digerKalemler), "Protesto, komisyon, BSMV gibi" });
        }
        d.add(new String[] { "= Takip çıkışı", Veri.para(takipCikisi), "" });
        d.add(new String[] { "Takip sonrası faiz", Veri.para(sonrakiFaiz), "Yalnızca asıl alacağa işler" });
        d.add(new String[] { "Masraflar", Veri.para(masraf), "Harç, tebligat ve dosya giderleri" });
        d.add(new String[] { "Vekâlet ücreti", Veri.para(vekaletUcreti), "Tarife m.11, takip çıkışı üzerinden" });
        d.add(new String[] { "Tahsil harcı (%" + Veri.sayiYaz(harcOrani).replace(".", ",") + ")", Veri.para(tahsilHarci),
            pesinHarc > 0 ? "Peşin yatırılan " + Veri.para(pesinHarc) + " bunun içindedir" : "" });
        d.add(new String[] { "= Toplam borç", Veri.para(toplam), "" });
        d.add(new String[] { "Yapılan tahsilat", Veri.para(tahsilat), "Borçludan alınan ödemeler" });
        if (tahsilat > 0) {
            d.add(new String[] { "Vekâlet ücretinden düşen", Veri.para(vekaletTahsilati), "Tahsilat önce vekâlet ücretinden düşer" });
            d.add(new String[] { "Borçtan düşen", Veri.para(Hesap.yuvarla(tahsilat - vekaletTahsilati)), "Tahsilatın kalanı" });
        }
        d.add(new String[] { "= Kalan borç", Veri.para(kalan), "Kalan asıl alacak: " + Veri.para(kalanAsil) });
        return d;
    }
}
