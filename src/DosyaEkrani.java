import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// DosyaEkrani: İcra Dosyaları, Dava Dosyaları, Haciz Takibi, Dosya Muhasebesi, Makbuz, Toplu Takip ve
// Toplu Talep ekranları. Araç çubuğu ve tablo ListeEkrani'ndedir; burada ekrana göre değişen sütunlar, özet ve ek butonlar yazar.
public class DosyaEkrani extends ListeEkrani {
    public DosyaEkrani(AnaPencere ana, int modulNo) {
        super(ana, modulNo);
        TakvimBagi.takvimdenOku();

        // Ekrana özel butonlar
        if (modulNo == 4) {
            dugmeEkle("Kapak Hesabı", false, "Seçili dosyanın borç dökümü; istenen tarihe göre hesaplanır, PDF veya Excel olarak kaydedilir")
                    .addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    Kayit k = secili();
                    if (k != null) {
                        KapakPenceresi.ac(DosyaEkrani.this, (DosyaKaydi) k);
                    }
                }
            });
            dugmeEkle("Oranlar", false, "Faiz, harç ve vekâlet ücreti tarifesi").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    OranPenceresi.ac(DosyaEkrani.this);
                    doldur();
                }
            });
        }
        if (modulNo == 14) {
            pdfDugmeleri();
        }
        if (modulNo == 17) {
            dugmeEkle("Excel'den Al", false, "Excel'deki satırları listeye ekler; sütunlar başlık adına göre bulunur").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    excelOku();
                }
            });
            dugmeEkle("Boş Şablon", false, "Doldurulacak boş Excel dosyasını kaydeder").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    sablonYaz();
                }
            });
            dugmeEkle("Dosyaya Aktar", false, "Seçili satırlardan İcra Dosyaları ekranında dosya açar").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    dosyalaraAktar();
                }
            });
        }
        if (modulNo == 18) {
            dugmeEkle("Durum Değiştir", false, "Seçili bütün taleplerin durumunu birlikte değiştirir").addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    durumDegistir();
                }
            });
        }
        doldur();
    }

    // Belge üreten ekranların (Makbuz, Bordro, Yetki Belgesi, Mazeret Dilekçesi) ortak butonları
    protected void pdfDugmeleri() {
        dugmeEkle("PDF", false, "Seçili kaydı A4 belge olarak kaydeder").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                pdfKaydet();
            }
        });
        dugmeEkle("Büro Bilgileri", false, "Belgelerde yazan büro adı, adres, vergi dairesi ve IBAN").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                buroBilgileriAc();
            }
        });
    }

    // ===================== TABLO =====================

    // Her ekranın tablosundaki sütun başlıkları. Yazı | işaretinden bölünüp diziye çevrilir.
    protected String[] sutunAdlari() {
        String adlar;
        switch (modulNo) {
            case 4:
                adlar = "İcra Dairesi|Dosya No|Takip Türü|Takip Tarihi|Alacaklı|Borçlu|Asıl Alacak|Takip Öncesi İşlemiş Faiz ve Oranı|Masraflar"
                        + "|Takip Çıkışı|Takip Sonrası İşletilecek Faiz ve Oranı|Vekâlet Ücreti|Tebligat|Tebligat Barkodu|Tahsil Harcı|Toplam"
                        + "|Tahsilat|Kalan Borç|Durum|Kapanış Tarihi|Müvekkil|Sorumlu";
                break;
            case 5:
                adlar = "Mahkeme|Esas No|Dava Türü|Davacı|Davalı|Müvekkil|Karşı Taraf Vekili|Dava Konusu|Dava Tarihi|Dava Değeri|Sonraki Duruşma"
                        + "|Karar No|Karar Tarihi|Kanun Yolu|Kanun Yolu Son Günü|Kesinleşme Tarihi|Durum|Sorumlu";
                break;
            case 7:
                adlar = "Dosya|Haciz Türü|Muhatap Kurum / Kişi|Haczedilen Mal / Hak|Haciz Miktarı|Talep Tarihi|Haciz Tarihi|Satış İsteme Son Günü"
                        + "|Kalan Süre|İhbarname|İhbarname Son Günü|Cevap|Kıymet Takdiri|Satış Tarihi|Durum|Sorumlu";
                break;
            case 13:
                adlar = "Tarih|İşlem Türü|Kalem|Dosya|Müvekkil|Giriş|Çıkış|Vekâlet Ücretinden Düşen|Borçtan Düşen|Fazla Ödeme|Ödeme Şekli|Belge No|Kapak Hesabında|Ekleyen";
                break;
            case 14:
                adlar = "Makbuz No|Tarih|Müşteri|TCKN / VKN|Hizmet|Brüt Ücret|Stopaj|KDV|Net Ücret|Tahsil Edilecek|Ödeme Şekli|Durum";
                break;
            case 17:
                adlar = "Kontrol|İcra Dairesi|Dosya No|Takip Türü|Takip Tarihi|Alacaklı|Borçlu|Borçlu TCKN / VKN|Borçlu Adresi|Asıl Alacak"
                        + "|Faiz Başlangıç Tarihi|Takip Öncesi Faiz|Takip Sonrası Faiz|Alacağın Dayanağı";
                break;
            default:
                adlar = "Dosya|Talep Türü|Talep Tarihi|Durum|Gönderim Tarihi|Sonuç Tarihi|Sonuç|Talep Metni|Sorumlu";
                break;
        }
        return adlar.split("\\|");
    }

    // Açılır süzgeç kutusundaki seçenekler. İlk seçenek bütün kayıtları gösterir.
    protected String[] suzgecler() {
        String secenekler;
        switch (modulNo) {
            case 4:
                secenekler = "Tüm durumlar|" + Alanlar.ICRA_DURUMLARI;
                break;
            case 5:
                secenekler = "Tüm durumlar|" + Alanlar.DAVA_DURUMLARI;
                break;
            case 7:
                secenekler = "Tüm durumlar|" + Alanlar.HACIZ_DURUMLARI;
                break;
            case 13:
                secenekler = "Tüm işlemler|" + Alanlar.HAREKET_TURLERI;
                break;
            case 14:
                secenekler = "Tüm durumlar|" + Alanlar.MAKBUZ_DURUMLARI;
                break;
            case 17:
                secenekler = "Tüm satırlar|Eksik veya hatalı|Dosya no bekliyor|Aktarılabilir|Aktarıldı";
                break;
            default:
                secenekler = "Tüm durumlar|" + Alanlar.TALEP_DURUMLARI;
                break;
        }
        return secenekler.split("\\|");
    }

    // Arama ve süzgece uyan kayıtlar, en son eklenen üstte
    protected ArrayList<Kayit> kayitlariSec(String aranan, String suzgec) {
        ArrayList<Kayit> sonuc = new ArrayList<>();
        for (DosyaKaydi k : Veri.modulKayitlari(modulNo)) {
            boolean uyar = suzgec.isEmpty() || suzgecDegeri(k).equals(suzgec);
            if (uyar && (aranan.isEmpty() || aramayaUyar(k, aranan))) {
                int sira = 0;
                while (sira < sonuc.size() && siraTarihi((DosyaKaydi) sonuc.get(sira)).compareTo(siraTarihi(k)) > 0) {
                    sira++;
                }
                sonuc.add(sira, k);
            }
        }
        return sonuc;
    }

    // Para ekranlarında liste işlem tarihine göre, en yenisi üstte durur. Diğer ekranlarda "" döner: son eklenen üsttedir.
    private static String siraTarihi(DosyaKaydi k) {
        int no = k.getModulNo();
        if (no == 12) {
            return BordroHesabi.donem(k).toString();
        }
        return no == 13 || no == 14 || no == 15 ? k.oku("Tarih") : "";
    }

    protected String suzgecDegeri(DosyaKaydi k) {
        if (modulNo == 17) {
            String kontrol = kontrolYaz(k);
            return kontrol.startsWith("Eksik") || kontrol.contains("hatalı") ? "Eksik veya hatalı" : kontrol;
        }
        return k.oku(modulNo == 13 ? "İşlem Türü" : "Durum");
    }

    // Aranan metin kaydın alanlarında, bağlı dosyanın veya müvekkilin adında geçiyor mu?
    private boolean aramayaUyar(DosyaKaydi k, String aranan) {
        Muvekkil m = DosyaKurallari.muvekkili(k);
        return k.iceriyorMu(aranan) || Veri.kucuk(DosyaKurallari.dosyaYaz(k.oku("Dosya"))).contains(aranan)
                || Veri.kucuk(DosyaKurallari.personelAdi(k)).contains(aranan)
                || (m != null && Veri.kucuk(m.getAdSoyad()).contains(aranan));
    }

    // Bir kaydı tablonun satırına çevirir. Değerlerin sırası sutunAdlari ile aynı olmalıdır.
    protected Object[] satir(Kayit kayit) {
        DosyaKaydi k = (DosyaKaydi) kayit;
        String dosya = DosyaKurallari.dosyaYaz(k.oku("Dosya"));
        Muvekkil m = DosyaKurallari.muvekkili(k);
        String muvekkil = m == null ? "" : m.getAdSoyad();
        String sorumlu = k.oku("Sorumlu").isEmpty() ? "" : Veri.kisiAdi(k.oku("Sorumlu"));
        switch (modulNo) {
            case 4:
                return icraSatiri(k, muvekkil, sorumlu);
            case 5:
                String durusma = tarih(k, "Sonraki Duruşma") + (k.oku("Sonraki Duruşma").isEmpty() ? "" : " " + k.oku("Duruşma Saati"));
                return new Object[] { k.oku("Mahkeme"), k.oku("Esas No"), k.oku("Dava Türü"), k.oku("Davacı"), k.oku("Davalı"), muvekkil,
                    k.oku("Karşı Taraf Vekili"), k.oku("Dava Konusu"), tarih(k, "Dava Tarihi"), para(k, "Dava Değeri"), durusma.trim(), k.oku("Karar No"),
                    tarih(k, "Karar Tarihi"), k.oku("Kanun Yolu").equals("Yok") ? "" : k.oku("Kanun Yolu"), tarih(k, "Kanun Yolu Son Günü"),
                    tarih(k, "Kesinleşme Tarihi"), k.oku("Durum"), sorumlu };
            case 7:
                LocalDate ihbar = DosyaKurallari.ihbarnameSonGunu(k);
                return new Object[] { dosya, k.oku("Haciz Türü"), k.oku("Muhatap Kurum / Kişi"), k.oku("Haczedilen Mal / Hak"), para(k, "Haciz Miktarı"),
                    tarih(k, "Talep Tarihi"), tarih(k, "Haciz Tarihi"), tarih(k, "Satış İsteme Son Günü"),
                    satisBekliyorMu(k) ? kalanYaz(k.oku("Satış İsteme Son Günü")) : "", k.oku("İhbarname").equals("Yok") ? "" : k.oku("İhbarname"),
                    ihbar == null ? "" : Veri.tarihYaz(ihbar.toString()), k.oku("Cevap"), para(k, "Kıymet Takdiri Tutarı"), tarih(k, "Satış Tarihi"),
                    k.oku("Durum"), sorumlu };
            case 13:
                boolean masraf = k.oku("İşlem Türü").equals("Masraf");
                boolean tahsilat = k.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) && icraDosyasiMi(k);
                double vekalet = TahsilatKurallari.vekaletPayi(k);
                return new Object[] { tarih(k, "Tarih"), k.oku("İşlem Türü"), k.oku("Kalem"), dosya, muvekkil, girisMi(k) ? para(k, "Tutar") : "",
                    girisMi(k) ? "" : para(k, "Tutar"), vekalet > 0 ? Veri.para(vekalet) : "",
                    tahsilat ? Veri.para(Hesap.yuvarla(k.sayi("Tutar") - vekalet)) : "", k.sayi(TahsilatKurallari.IADE) > 0 ? para(k, TahsilatKurallari.IADE) + " iade edildi" : "",
                    k.oku("Ödeme Şekli"), k.oku("Belge No"),
                    masraf && icraDosyasiMi(k) ? k.oku("Kapak Hesabına Ekle") : "", Veri.kisiAdi(k.getEkleyen()) };
            case 14:
                double[] h = DosyaKurallari.makbuzHesabi(k);
                return new Object[] { k.oku("Makbuz No"), tarih(k, "Tarih"), k.oku("Müşteri Adı / Unvanı"), k.oku("Müşteri TCKN / VKN"),
                    k.oku("Hizmet Açıklaması"), Veri.para(h[0]), Veri.para(h[1]), Veri.para(h[2]), Veri.para(h[3]), Veri.para(h[4]),
                    k.oku("Ödeme Şekli"), k.oku("Durum") };
            case 17:
                return new Object[] { kontrolYaz(k), k.oku("İcra Dairesi"), k.oku("Dosya No"), k.oku("Takip Türü"), tarih(k, "Takip Tarihi"),
                    k.oku("Alacaklı"), k.oku("Borçlu"), k.oku("Borçlu TCKN / VKN"), k.oku("Borçlu Adresi"), para(k, "Asıl Alacak"),
                    tarih(k, "Faiz Başlangıç Tarihi"), k.oku("Takip Öncesi Faiz"), k.oku("Takip Sonrası Faiz"), k.oku("Alacağın Dayanağı") };
            default:
                return new Object[] { dosya, k.oku("Talep Türü"), tarih(k, "Talep Tarihi"), k.oku("Durum"), tarih(k, "Gönderim Tarihi"),
                    tarih(k, "Sonuç Tarihi"), tekSatir(k.oku("Sonuç")), tekSatir(k.oku("Talep Metni")), sorumlu };
        }
    }

    // İcra dosyasının satırı. Faiz, harç ve kalan borç bugünün tarihine göre hesaplanır.
    private Object[] icraSatiri(DosyaKaydi k, String muvekkil, String sorumlu) {
        KapakHesabi h = new KapakHesabi(k, LocalDate.now());
        LocalDate takip = k.tarih("Takip Tarihi");
        String onceki = Hesap.oranYaz(k.oku("Takip Öncesi Faiz"), k.sayi("Takip Öncesi Sabit Oran (%)"), takip);
        String sonraki = Hesap.oranYaz(k.oku("Takip Sonrası Faiz"), k.sayi("Takip Sonrası Sabit Oran (%)"), LocalDate.now());
        String tebligat = k.oku("Tebligat Durumu") + (k.oku("Tebliğ Tarihi").isEmpty() ? "" : " " + tarih(k, "Tebliğ Tarihi"));
        return new Object[] { k.oku("İcra Dairesi"), k.oku("Dosya No"), k.oku("Takip Türü"), tarih(k, "Takip Tarihi"), k.oku("Alacaklı"),
            k.oku("Borçlu"), Veri.para(h.getAsilAlacak()), (onceki + "  " + Veri.para(h.getIslemisFaiz())).trim(), Veri.para(h.getMasraf()),
            Veri.para(h.getTakipCikisi()), (sonraki + "  " + Veri.para(h.getSonrakiFaiz())).trim(), Veri.para(h.getVekaletUcreti()), tebligat,
            k.oku("Tebligat Barkodu"), Veri.para(h.getTahsilHarci()), Veri.para(h.getToplam()), Veri.para(h.getTahsilat()), Veri.para(h.getKalan()),
            k.oku("Durum"), tarih(k, "Kapanış Tarihi"), muvekkil, sorumlu };
    }

    static String tarih(DosyaKaydi k, String ad) {
        return Veri.tarihYazBos(k.oku(ad));
    }

    static String para(DosyaKaydi k, String ad) {
        return k.oku(ad).isEmpty() ? "" : Veri.para(k.sayi(ad));
    }

    static String tekSatir(String metin) {
        return metin.replace("\n", " ");
    }

    // "5 gün", "Bugün" veya "3 gün geçti"
    static String kalanYaz(String iso) {
        if (iso.isEmpty()) {
            return "";
        }
        int kalan = Veri.kalanGun(iso);
        if (kalan < 0) {
            return (-kalan) + " gün geçti";
        }
        return kalan == 0 ? "Bugün" : kalan + " gün";
    }

    // Hacizde satış henüz istenmedi ve haciz sürüyor
    private static boolean satisBekliyorMu(DosyaKaydi k) {
        return !k.oku("Satış İsteme Son Günü").isEmpty() && k.oku("Satış Talep Tarihi").isEmpty() && !k.oku("Durum").equals("Satıldı")
                && !k.oku("Durum").startsWith("Kaldırıldı");
    }

    // Para büroya mı giriyor? (avans, tahsilat ve vekâlet ücreti girer; masraf ve müvekkile ödeme çıkar)
    private static boolean girisMi(DosyaKaydi k) {
        return !k.oku("İşlem Türü").equals("Masraf") && !k.oku("İşlem Türü").equals("Müvekkile ödeme");
    }

    private static boolean icraDosyasiMi(DosyaKaydi k) {
        DosyaKaydi d = Veri.dosyaBul(k.oku("Dosya"));
        return d != null && d.getModulNo() == 4;
    }

    // Toplu takip satırının durumu
    private static String kontrolYaz(DosyaKaydi k) {
        if (Veri.dosyaBul(k.oku("_Aktarılan")) != null) {
            return "Aktarıldı";
        }
        String eksik = DosyaKurallari.eksikler(k);
        if (!eksik.isEmpty()) {
            return eksik;
        }
        return k.oku("Dosya No").isEmpty() ? "Dosya no bekliyor" : "Aktarılabilir";
    }

    // Kapanan dosya ve ona bağlı haciz, hareket, talep ve mazeretler soluk görünür
    protected boolean pasifMi(Kayit k) {
        return TahsilatKurallari.kapaliDosya((DosyaKaydi) k) != null;
    }

    // Tablodaki yazının rengini seçer: kırmızı sorun, turuncu yaklaşan süre, yeşil olumlu sonuç.
    protected Color hucreRengi(String sutun, String metin) {
        if (metin.endsWith("gün geçti") || metin.startsWith("Eksik") || metin.contains("hatalı") || metin.equals("İtiraz edildi")
                || metin.equals("Reddedildi") || metin.equals("Olumsuz cevap") || metin.equals("(silinmiş dosya)")) {
            return Tasarim.KIRMIZI;
        }
        if (metin.endsWith("iade edildi")) {
            return Tasarim.TURUNCU;
        }
        if (sutun.equals("Kalan Süre") && (metin.equals("Bugün") || metin.matches("[1-9] gün|[12]\\d gün"))) {
            return Tasarim.TURUNCU;
        }
        if (metin.equals("Yerine getirildi") || metin.equals("Kabul edildi") || metin.equals("Kesildi") || metin.equals("Aktarıldı")
                || metin.equals("İnfaz / kapandı") || metin.equals("Kesinleşti") || metin.equals("Satıldı")) {
            return Tasarim.YESIL;
        }
        if (sutun.equals("Dosya No") || sutun.equals("Esas No") || sutun.equals("Makbuz No")) {
            return Tasarim.MAVI_YAZI;
        }
        return Tasarim.YAZI;
    }

    protected String altNot() {
        switch (modulNo) {
            case 7:
                return "Hacizden itibaren 1 yıl içinde satış istenmezse haciz kalkar (İİK m.106, m.110).";
            default:
                return "";
        }
    }

    protected boolean cokluSecim() {
        return modulNo == 17 || modulNo == 18;
    }

    // ===================== ÖZET =====================

    // Özet, tabloda görünen kayıtlardan hesaplanır; arama veya süzgeç kullanılınca o kayıtların toplamını gösterir
    protected String[][] ozet() {
        ArrayList<DosyaKaydi> liste = new ArrayList<>();
        for (Kayit k : tablodakiler) {
            liste.add((DosyaKaydi) k);
        }
        switch (modulNo) {
            case 4:
                return icraOzeti(liste);
            case 5:
                return davaOzeti(liste);
            case 7:
                return hacizOzeti(liste);
            case 13:
                return muhasebeOzeti(liste);
            case 14:
                return makbuzOzeti(liste);
            case 17:
                double alacak = 0;
                int eksik = 0;
                int bekleyen = 0;
                int aktarilan = 0;
                for (DosyaKaydi k : liste) {
                    alacak += k.sayi("Asıl Alacak");
                    String durum = suzgecDegeri(k);
                    eksik += durum.startsWith("Eksik") ? 1 : 0;
                    bekleyen += durum.equals("Dosya no bekliyor") || durum.equals("Aktarılabilir") ? 1 : 0;
                    aktarilan += durum.equals("Aktarıldı") ? 1 : 0;
                }
                return new String[][] { { "Takip satırı", "" + liste.size() }, { "Eksik veya hatalı", "" + eksik, "uyarı" },
                    { "Açılmaya hazır", "" + bekleyen }, { "Dosyaya aktarılan", "" + aktarilan }, { "Toplam asıl alacak", Veri.para(alacak) } };
            default:
                return new String[][] { { "Talep", "" + liste.size() }, { "Hazırlandı", "" + say(liste, "Hazırlandı") },
                    { "Gönderildi", "" + say(liste, "Gönderildi") }, { "Kabul edildi", "" + say(liste, "Kabul edildi") },
                    { "Reddedildi", "" + say(liste, "Reddedildi"), "uyarı" } };
        }
    }

    private static int say(ArrayList<DosyaKaydi> liste, String durum) {
        int sayac = 0;
        for (DosyaKaydi k : liste) {
            if (k.oku("Durum").equals(durum)) {
                sayac++;
            }
        }
        return sayac;
    }

    private static String[][] icraOzeti(ArrayList<DosyaKaydi> liste) {
        int acik = 0;
        double cikis = 0;
        double toplam = 0;
        double tahsilat = 0;
        double kalan = 0;
        for (DosyaKaydi k : liste) {
            if (k.oku("Durum").startsWith("İnfaz")) {
                continue;                                   // Kapanan dosyalar alacak toplamına girmez
            }
            KapakHesabi h = new KapakHesabi(k, LocalDate.now());
            acik++;
            cikis += h.getTakipCikisi();
            toplam += h.getToplam();
            tahsilat += h.getTahsilat();
            kalan += h.getKalan();
        }
        return new String[][] { { "Açık dosya", "" + acik }, { "Takip çıkışı", Veri.para(cikis) }, { "Toplam borç (bugün)", Veri.para(toplam) },
            { "Tahsilat", Veri.para(tahsilat) }, { "Kalan borç", Veri.para(kalan) } };
    }

    // Dava ekranının özet kartları: süren dava, yaklaşan duruşma, kanun yolu süresi ve toplam dava değeri.
    private static String[][] davaOzeti(ArrayList<DosyaKaydi> liste) {
        int suren = 0;
        int durusma = 0;
        int kanunYolu = 0;
        double deger = 0;
        for (DosyaKaydi k : liste) {
            boolean bitti = k.oku("Durum").equals("Kapandı") || k.oku("Durum").equals("Kesinleşti");
            suren += bitti ? 0 : 1;
            deger += k.sayi("Dava Değeri");
            durusma += yakinMi(k.oku("Sonraki Duruşma"), 7) ? 1 : 0;
            kanunYolu += !bitti && yakinMi(k.oku("Kanun Yolu Son Günü"), 14) ? 1 : 0;
        }
        return new String[][] { { "Süren dava", "" + suren }, { "7 gün içinde duruşma", "" + durusma },
            { "14 gün içinde kanun yolu süresi", "" + kanunYolu, "uyarı" }, { "Toplam dava değeri", Veri.para(deger) } };
    }

    // Tarih bugünle verilen gün sayısı arasında mı?
    private static boolean yakinMi(String iso, int gun) {
        return !iso.isEmpty() && Veri.kalanGun(iso) >= 0 && Veri.kalanGun(iso) <= gun;
    }

    // Haciz ekranının özet kartları. Kaldırılan ve satılan hacizler sayılmaz.
    private static String[][] hacizOzeti(ArrayList<DosyaKaydi> liste) {
        int suren = 0;
        int yakin = 0;
        int gecen = 0;
        double miktar = 0;
        for (DosyaKaydi k : liste) {
            if (k.oku("Durum").startsWith("Kaldırıldı") || k.oku("Durum").equals("Satıldı")) {
                continue;
            }
            suren++;
            miktar += k.sayi("Haciz Miktarı");
            if (satisBekliyorMu(k)) {
                int kalan = Veri.kalanGun(k.oku("Satış İsteme Son Günü"));
                yakin += kalan >= 0 && kalan <= 30 ? 1 : 0;
                gecen += kalan < 0 ? 1 : 0;
            }
        }
        return new String[][] { { "Süren haciz", "" + suren }, { "Satış süresi 30 günden az", "" + yakin, "uyarı" },
            { "Satış süresi geçen", "" + gecen, "uyarı" }, { "Haciz miktarı", Veri.para(miktar) } };
    }

    // Kalan borç: süzgeç veya arama yokken bütün açık icra dosyaları, varken yalnızca görünen hareketlerin dosyaları
    private static String[][] muhasebeOzeti(ArrayList<DosyaKaydi> liste) {
        String[] turler = Alanlar.HAREKET_TURLERI.split("\\|");
        double[] toplam = new double[turler.length];
        double vekalet = 0;                                         // Tahsilatlardan vekâlet ücretine düşen + ayrıca alınan ücret
        for (DosyaKaydi k : liste) {
            vekalet += TahsilatKurallari.vekaletPayi(k);
            for (int i = 0; i < turler.length; i++) {
                if (k.oku("İşlem Türü").equals(turler[i])) {
                    toplam[i] += k.sayi("Tutar");
                }
            }
        }
        ArrayList<DosyaKaydi> dosyalar = new ArrayList<>();
        if (liste.size() == Veri.modulKayitlari(13).size()) {
            dosyalar = Veri.modulKayitlari(4);
        } else {
            for (DosyaKaydi k : liste) {
                DosyaKaydi d = TahsilatKurallari.icraDosyasi(k);
                if (d != null && !dosyalar.contains(d)) {
                    dosyalar.add(d);
                }
            }
        }
        return new String[][] { { "Alınan avans", Veri.para(toplam[1]) }, { "Yapılan masraf", Veri.para(toplam[0]) },
            { "Avans bakiyesi", Veri.para(toplam[1] - toplam[0]) }, { "Borçludan tahsilat", Veri.para(toplam[2]) },
            { "Müvekkile ödenen", Veri.para(toplam[4]) }, { "Alınan vekâlet ücreti", Veri.para(vekalet) },
            { "Kalan borç", Veri.para(TahsilatKurallari.acikBorc(dosyalar)) } };
    }

    // Makbuz ekranının özet kartları. Yalnızca durumu "Kesildi" olan makbuzlar toplanır.
    private static String[][] makbuzOzeti(ArrayList<DosyaKaydi> liste) {
        double[] toplam = new double[5];
        int kesilen = 0;
        for (DosyaKaydi k : liste) {
            if (k.oku("Durum").equals("Kesildi")) {
                kesilen++;
                double[] h = DosyaKurallari.makbuzHesabi(k);
                for (int i = 0; i < h.length; i++) {
                    toplam[i] += h[i];
                }
            }
        }
        return new String[][] { { "Kesilen makbuz", "" + kesilen }, { "Brüt ücret", Veri.para(toplam[0]) }, { "Stopaj", Veri.para(toplam[1]) },
            { "KDV", Veri.para(toplam[2]) }, { "Tahsil edilecek", Veri.para(toplam[4]) } };
    }

    // ===================== YENİ / DÜZENLE / SİL =====================

    // Yeni Kayıt butonu. Boş bir kayıt hazırlar, formu açar; kullanıcı kaydederse listeye ekler.
    protected void yeni() {
        if (modulNo == 18) {
            topluTalep();
            return;
        }
        if (modulNo == 7 && Veri.modulKayitlari(4).isEmpty()) {
            Tasarim.uyari(this, "Bu kayıt bir dosyaya bağlanır. Önce " + Veri.EKRANLAR[4] + " ekranından dosya ekleyin.");
            return;
        }
        DosyaKaydi k = new DosyaKaydi(0, modulNo, Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi());
        Alanlar.varsayilanlar(k);
        if (KayitFormu.ac(this, Veri.EKRANLAR[modulNo] + " - Yeni Kayıt", Alanlar.liste(modulNo), k)) {
            ekle(k);
        }
    }

    // Formdan veya Excel'den gelen yeni kaydı numara vererek ekler. Dosyaya yazılamazsa false döner.
    private boolean ekle(DosyaKaydi form) {
        DosyaKaydi k = new DosyaKaydi(Veri.yeniId(), form.getModulNo(), form.getEkleyen(), form.getZaman());
        k.alanlariAl(form);
        Veri.dosyalar.add(k);
        String sorun = kaydet(k, null, "kayıt eklendi");
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
        } else {
            tahsilatiYansit(this, k, null);
        }
        doldur();
        sec(k);
        return Veri.dosyalar.contains(k);
    }

    // Kaydı takvimle eşleştirip dosyaya yazar. eski: düzenlemeden önceki hâli (yeni kayıtta null). Sorun yoksa "" döner.
    static String kaydet(DosyaKaydi k, DosyaKaydi eski, String islem) {
        if (!Veri.dosyalariKaydet()) {
            if (eski == null) {
                Veri.dosyalar.remove(k);
            } else {
                k.alanlariAl(eski);
            }
            return "Kayıt dosyaya yazılamadı.";
        }
        String sorun = TakvimBagi.takvimeYaz(k, eski == null ? "" : eski.oku("Sorumlu"));
        Veri.dosyalariKaydet();                                    // Takvim numarası da kayıtta saklanır
        String ayrinti = "No " + k.getId() + " - " + kisaAd(k);
        if (eski != null) {
            ayrinti += " (değişen: " + k.degisenler(eski) + ")";
        }
        Veri.denetimEkle(Veri.modulAdi(k.getModulNo()) + ": " + islem, ayrinti);
        return sorun.isEmpty() ? "" : "Kayıt saklandı, ancak takvim güncellenemedi: " + sorun;
    }

    // Kaydı tanıtan kısa yazı (silme sorusunda ve denetim kaydında)
    static String kisaAd(DosyaKaydi k) {
        switch (k.getModulNo()) {
            case 4:
            case 5:
                return DosyaKurallari.dosyaAdi(k);
            case 7:
                return k.oku("Haciz Türü") + ", " + DosyaKurallari.dosyaYaz(k.oku("Dosya"));
            case 11:
                return k.oku("Ad Soyad");
            case 12:
                return DosyaKurallari.personelAdi(k) + " " + k.oku("Ay") + " " + k.oku("Yıl");
            case 15:
                return k.oku("Gider Adı") + " " + Veri.para(k.sayi("Tutar"));
            case 19:
                return "Yetki belgesi, " + k.oku("Yetki Verilen");
            case 20:
                return "Mazeret, " + DosyaKurallari.dosyaYaz(k.oku("Dosya"));
            case Veri.IZIN_KAYDI:
                return DosyaKurallari.personelAdi(k) + ", " + k.oku("İzin Türü") + " " + tarih(k, "Başlangıç Tarihi");
            case Veri.BURO_BILGISI:
                return k.oku("Büro / Avukat Adı");
            case 13:
                return k.oku("İşlem Türü") + " " + Veri.para(k.sayi("Tutar"));
            case 14:
                return "Makbuz " + k.oku("Makbuz No");
            case 17:
                return k.oku("Borçlu") + " " + Veri.para(k.sayi("Asıl Alacak"));
            default:
                return k.oku("Talep Türü") + ", " + DosyaKurallari.dosyaYaz(k.oku("Dosya"));
        }
    }

    protected void duzenle() {
        Kayit secilen = secili();
        if (secilen != null && duzenle(this, (DosyaKaydi) secilen)) {
            doldur();
            sec(secilen);
        }
    }

    // Kaydı formda açar. Değişiklik kaydedildiyse true döner.
    static boolean duzenle(EsnekEkran sahip, DosyaKaydi k) {
        TakvimBagi.takvimdenOku();                                 // Takvimde değiştirilen tarih formda da güncel görünsün
        DosyaKaydi eski = k.kopya();
        if (!KayitFormu.ac(sahip, Veri.EKRANLAR[k.getModulNo()] + " - " + kisaAd(k), Alanlar.liste(k.getModulNo()), k)) {
            return false;
        }
        if (k.degisenler(eski).isEmpty()) {
            return false;
        }
        String sorun = kaydet(k, eski, "kayıt güncellendi");
        if (!sorun.isEmpty()) {
            Tasarim.uyari(sahip, sorun);
        } else {
            tahsilatiYansit(sahip, k, eski);
        }
        return true;
    }

    // Borçludan tahsilat eklenince, değişince veya silinince icra dosyasının durumu borca göre düzelir ve sonuç söylenir.
    // yeni: kaydın son hâli (silindiyse null), eski: önceki hâli (yeni kayıtta null)
    private static void tahsilatiYansit(EsnekEkran sahip, DosyaKaydi yeni, DosyaKaydi eski) {
        String mesaj = "";
        ArrayList<DosyaKaydi> dosyalar = new ArrayList<>();               // Kayıt başka dosyaya taşındıysa ikisi de düzelir
        for (DosyaKaydi k : new DosyaKaydi[] { eski, yeni }) {
            DosyaKaydi dosya = TahsilatKurallari.icraDosyasi(k);
            if (dosya != null && k.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) && !dosyalar.contains(dosya)) {
                dosyalar.add(dosya);
            }
        }
        if (yeni != null && yeni.sayi(TahsilatKurallari.IADE) > 0) {
            mesaj = "Borç kadar olan " + Veri.para(yeni.sayi("Tutar")) + " alındı, fazla ödenen " + Veri.para(yeni.sayi(TahsilatKurallari.IADE))
                    + " iade edildi yazıldı.\n";
        }
        for (DosyaKaydi dosya : dosyalar) {
            DosyaKaydi onceki = dosya.kopya();
            if (TahsilatKurallari.durumuEsle(dosya)) {
                boolean kapandi = TahsilatKurallari.kapaliMi(dosya);
                String sorun = kaydet(dosya, onceki, kapandi ? "borç bitti, dosya kapandı" : "ödeme değişti, dosya yeniden açıldı");
                mesaj += sorun.isEmpty() ? DosyaKurallari.dosyaAdi(dosya) + (kapandi ? ": borç bitti, dosya kapandı." : ": borç kaldığı için dosya yeniden açıldı.")
                        : sorun;
            } else {
                mesaj += DosyaKurallari.dosyaAdi(dosya) + "\nKalan borç: "
                        + Veri.para(new KapakHesabi(dosya, LocalDate.now()).getKalan());
            }
            mesaj += "\n";
        }
        mesaj += kapanislariEsitle();
        if (!mesaj.isEmpty()) {
            Tasarim.bilgi(sahip, mesaj.trim());
        }
    }

    // Kapanan dosyanın makbuzunu keser ve müvekkilin payını ödendi yazar; yeniden açılan dosyada ikisini de geri alır.
    // Yapılanı yazı olarak döndürür; iş yoksa "".
    static String kapanislariEsitle() {
        ArrayList<DosyaKaydi> makbuzlar = MakbuzKurallari.esitle();
        ArrayList<DosyaKaydi> odemeler = TahsilatKurallari.muvekkilPayiniYaz();
        if (makbuzlar.isEmpty() && odemeler.isEmpty()) {
            return "";
        }
        if (!Veri.dosyalariKaydet()) {
            return "Makbuz ve müvekkil ödemesi dosyaya yazılamadı.";
        }
        String mesaj = "";
        for (DosyaKaydi k : odemeler) {
            boolean eklendi = Veri.dosyalar.contains(k);
            Veri.denetimEkle(Veri.modulAdi(13) + ": " + (eklendi ? "kapanan dosyada müvekkilin payı yazıldı" : "dosya açıldı, müvekkil ödemesi geri alındı"),
                    "No " + k.getId() + " - " + kisaAd(k));
            mesaj += "Müvekkile ödeme " + Veri.para(k.sayi("Tutar")) + (eklendi ? " yazıldı." : " geri alındı.") + "\n";
        }
        for (DosyaKaydi k : makbuzlar) {
            boolean iptal = k.oku("Durum").equals("İptal");
            Veri.denetimEkle(Veri.modulAdi(14) + ": " + (iptal ? "dosya açıldı, makbuz iptal edildi" : "kapanan dosyanın makbuzu kesildi"),
                    "No " + k.getId() + " - " + kisaAd(k));
            mesaj += kisaAd(k) + (iptal ? " iptal edildi." : " kesildi: " + Veri.para(k.sayi("Tutar")) + " (KDV dahil).") + "\n";
        }
        return mesaj;
    }

    // Seçilen kayıtları siler. Önce silmeye engel var mı diye bakar, sonra kullanıcıya sorar.
    protected void sil() {
        if (secili() == null) {
            return;
        }
        ArrayList<Kayit> silinecekler = secilenler();
        for (Kayit s : silinecekler) {
            if (!TahsilatKurallari.silinebilirMi((DosyaKaydi) s)) {
                Tasarim.uyari(this, TahsilatKurallari.KAPALI_UYARISI);
                return;
            }
            String bagli = bagliKayitlar((DosyaKaydi) s);
            if (!bagli.isEmpty()) {
                Tasarim.uyari(this, kisaAd((DosyaKaydi) s) + " silinemez; bağlı kayıtlar var:\n" + bagli
                        + "\n\nÖnce bu kayıtları silin" + (modulNo == 11 ? "."
                        : modulNo == 4 ? "." : " ya da durumunu \"Kapandı\" yapın."));
                return;
            }
        }
        String ad = silinecekler.size() == 1 ? "\"" + kisaAd((DosyaKaydi) silinecekler.get(0)) + "\"" : silinecekler.size() + " kayıt";
        if (!Tasarim.onay(this, ad + " silinsin mi? Bu işlem geri alınamaz.")) {
            return;
        }
        // Dosyaya yazılamazsa eski liste geri konur
        ArrayList<DosyaKaydi> eskiListe = new ArrayList<>(Veri.dosyalar);
        Veri.dosyalar.removeAll(silinecekler);
        if (!Veri.dosyalariKaydet()) {
            Veri.dosyalar = eskiListe;
            return;
        }
        for (Kayit s : silinecekler) {
            TakvimBagi.takvimdenSil((DosyaKaydi) s);
            Veri.denetimEkle(Veri.EKRANLAR[modulNo] + ": kayıt silindi", "No " + s.getId() + " - " + kisaAd((DosyaKaydi) s));
            tahsilatiYansit(this, null, (DosyaKaydi) s);
        }
        doldur();
    }

    // Bu dosyaya veya personele bağlı kayıtların ekran adları ve sayıları (örnek "Haciz Takibi: 2"); yoksa ""
    private static String bagliKayitlar(DosyaKaydi dosya) {
        String sonuc = "";
        for (int no = 6; no <= Veri.IZIN_KAYDI; no++) {
            int sayac = 0;
            for (DosyaKaydi k : Veri.modulKayitlari(no)) {
                if (k.oku("Dosya").equals("#" + dosya.getId()) || k.oku("Personel").equals("#" + dosya.getId())) {
                    sayac++;
                }
            }
            if (sayac > 0) {
                sonuc += (sonuc.isEmpty() ? "" : "\n") + "• " + Veri.modulAdi(no) + ": " + sayac;
            }
        }
        return sonuc;
    }

    // ===================== PDF BELGELERİ =====================

    // Seçili kaydın belgesini kaydeder ve istenirse hemen açar (yazdırma, açılan PDF programından yapılır)
    private void pdfKaydet() {
        DosyaKaydi k = (DosyaKaydi) secili();
        if (k == null) {
            return;
        }
        if (Veri.buroBilgisi().oku("Büro / Avukat Adı").isEmpty() && Tasarim.onay(this, "Büro adı, adresi ve vergi bilgileri henüz girilmemiş; "
                + "belgede boş kalır.\nŞimdi girmek ister misiniz?")) {
            buroBilgileriAc();
        }
        File f = kaydetmeDosyasiSec(this, kisaAd(k), "pdf", "PDF dosyası (*.pdf)");
        if (f == null) {
            return;
        }
        try {
            pdfYaz(k, f);
            Veri.denetimEkle(Veri.modulAdi(modulNo) + ": PDF oluşturuldu", "No " + k.getId() + " - " + kisaAd(k));
        } catch (Exception e) {
            Tasarim.hata(this, "PDF oluşturulamadı: " + e.getMessage() + "\nAynı adlı dosya başka bir programda açıksa kapatıp yeniden deneyin.");
            return;
        }
        if (Tasarim.onay(this, "PDF oluşturuldu:\n" + f.getAbsolutePath() + "\n\nYazdırmak veya bakmak için şimdi açılsın mı?")) {
            BelgeKutusu.ac(this, f.getAbsolutePath());
        }
    }

    // Kaydın ekranına göre doğru PDF belgesini oluşturur.
    static void pdfYaz(DosyaKaydi k, File f) throws Exception {
        switch (k.getModulNo()) {
            case 12:
                PdfBelgeleri.bordro(f, k);
                break;
            case 14:
                PdfBelgeleri.makbuz(f, k);
                break;
            case 19:
                PdfBelgeleri.yetkiBelgesi(f, k);
                break;
            default:
                PdfBelgeleri.mazeret(f, k);
                break;
        }
    }

    // Büro bilgileri tek kayıttır: ilk kaydedişte eklenir, sonra hep aynı kayıt düzenlenir
    private void buroBilgileriAc() {
        if (!Veri.aktifKullanici.avukatMi()) {
            Tasarim.uyari(this, "Büro bilgilerini yalnızca avukatlar değiştirebilir.");
            return;
        }
        DosyaKaydi k = Veri.buroBilgisi();
        DosyaKaydi eski = k.kopya();
        if (!KayitFormu.ac(this, "Büro Bilgileri", Alanlar.liste(Veri.BURO_BILGISI), k) || k.degisenler(eski).isEmpty()) {
            return;
        }
        String sorun;
        if (k.getId() == 0) {
            DosyaKaydi yeni = new DosyaKaydi(Veri.yeniId(), Veri.BURO_BILGISI, Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi());
            yeni.alanlariAl(k);
            Veri.dosyalar.add(yeni);
            sorun = kaydet(yeni, null, "kaydedildi");
        } else {
            sorun = kaydet(k, eski, "güncellendi");
        }
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
        }
    }

    // ===================== TOPLU TAKİP =====================

    // Boş şablon: formdaki alan adları başlık olur. Seçim kutularının kabul ettiği yazılar ikinci sayfadadır.
    private void sablonYaz() {
        File f = kaydetmeDosyasiSec(this, "Toplu_Takip_Sablonu", "xlsx", "Excel dosyası (*.xlsx)");
        if (f == null) {
            return;
        }
        try {
            BelgeIslemleri.sablonYaz(f, "Toplu Takip", Alanlar.liste(17));
            Tasarim.bilgi(this, "Şablon kaydedildi:\n" + f.getAbsolutePath() + "\n\nDoldurup \"Excel'den Al\" ile yükleyin. "
                    + "Nasıl doldurulacağı ikinci sayfada yazar.");
        } catch (Exception e) {
            Tasarim.hata(this, "Şablon yazılamadı: " + e.getMessage());
        }
    }

    // Excel'den toplu kayıt: satırlar okunur, sorunlar gösterilir, onayla listeye eklenir
    private void excelOku() {
        JFileChooser secici = new JFileChooser();
        secici.setFileFilter(new FileNameExtensionFilter("Excel dosyası (*.xlsx, *.xls)", "xlsx", "xls"));
        if (secici.showOpenDialog(Tasarim.pencere(this)) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = secici.getSelectedFile();
        String sorun = Veri.dosyaKontrol(f, new String[] { ".xlsx", ".xls" });
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
            return;
        }
        ArrayList<DosyaKaydi> yeniler = new ArrayList<>();
        ArrayList<String> hatalar = new ArrayList<>();
        try {
            BelgeIslemleri.excelOku(f, 17, Veri.aktifKullanici.getKullaniciAdi(), yeniler, hatalar);
        } catch (Exception e) {
            Tasarim.hata(this, "Excel dosyası okunamadı (bozuk, şifreli veya Excel olmayan dosya olabilir).\n" + e.getMessage());
            return;
        }
        String uyari = hatalar.isEmpty() ? "" : "\n\nDikkat edilecekler (" + hatalar.size() + "):";
        for (int i = 0; i < hatalar.size() && i < 10; i++) {
            uyari += "\n• " + hatalar.get(i);
        }
        if (hatalar.size() > 10) {
            uyari += "\n... ve " + (hatalar.size() - 10) + " satır daha.";
        }
        if (yeniler.isEmpty()) {
            Tasarim.uyari(this, "Eklenecek satır bulunamadı." + uyari);
            return;
        }
        if (!Tasarim.onay(this, yeniler.size() + " satır okundu. Listeye eklensin mi?" + uyari)) {
            return;
        }
        Veri.dosyalar.addAll(yeniler);
        if (!Veri.dosyalariKaydet()) {
            Veri.dosyalar.removeAll(yeniler);                      // Dosyaya yazılamadıysa bellekteki ekleme geri alınır
            return;
        }
        Veri.denetimEkle("Toplu Takip: Excel'den alındı", yeniler.size() + " satır (" + f.getName() + ")");
        doldur();
    }

    // Takibi açılıp dosya numarası girilen satırlardan İcra Dosyaları ekranında dosya oluşturur
    private void dosyalaraAktar() {
        if (secili() == null) {
            return;
        }
        ArrayList<String> sorunlar = new ArrayList<>();
        int aktarilan = aktar(secilenler(), sorunlar);
        doldur();
        String mesaj = aktarilan + " satır İcra Dosyaları ekranına aktarıldı.";
        for (int i = 0; i < sorunlar.size() && i < 10; i++) {
            mesaj += (i == 0 ? "\n\nAktarılmayanlar (" + sorunlar.size() + "):" : "") + "\n• " + sorunlar.get(i);
        }
        Tasarim.bilgi(this, mesaj);
    }

    // Aktarılan satır sayısını döndürür; aktarılamayanların nedeni sorunlar listesine eklenir
    static int aktar(ArrayList<Kayit> satirlar, ArrayList<String> sorunlar) {
        int aktarilan = 0;
        for (Kayit s : satirlar) {
            DosyaKaydi k = (DosyaKaydi) s;
            String kontrol = kontrolYaz(k);
            if (!kontrol.equals("Aktarılabilir")) {
                sorunlar.add(k.oku("Borçlu") + ": " + (kontrol.equals("Dosya no bekliyor")
                        ? "takip UYAP'ta açılınca verilen dosya numarasını satıra yazın" : kontrol.toLowerCase(Veri.TURKCE)));
                continue;
            }
            DosyaKaydi icra = new DosyaKaydi(Veri.yeniId(), 4, Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi());
            Alanlar.varsayilanlar(icra);
            for (String[] alan : Alanlar.liste(17)) {
                if (!k.oku(alan[0]).isEmpty()) {
                    icra.yaz(alan[0], k.oku(alan[0]));             // Alan adları iki ekranda aynıdır
                }
            }
            icra.yaz("Durum", "Takip açıldı");
            icra.yaz("Vekâlet Ücreti", "Tarifeye göre");
            icra.yaz("Tahsil Harcı Aşaması", KapakHesabi.HARC_ASAMALARI.substring(0, KapakHesabi.HARC_ASAMALARI.indexOf('|')));
            icra.yaz("Sorumlu", Veri.aktifKullanici.getKullaniciAdi());
            for (Muvekkil m : Veri.muvekkiller) {
                if (Veri.kucuk(m.getAdSoyad().trim()).equals(Veri.kucuk(k.oku("Alacaklı")))) {
                    icra.yaz("Müvekkil", "#" + m.getId());         // Alacaklı kayıtlı müvekkilse bağlanır
                    icra.yaz("Müvekkil Sıfatı", "Alacaklı");
                }
            }
            String hata = DosyaKurallari.kuralKontrol(icra);
            if (hata.isEmpty()) {
                Veri.dosyalar.add(icra);
                hata = kaydet(icra, null, "toplu takipten aktarıldı");
            }
            if (!Veri.dosyalar.contains(icra)) {
                sorunlar.add(k.oku("Borçlu") + ": " + hata);
                continue;
            }
            k.yaz("_Aktarılan", "#" + icra.getId());
            aktarilan++;
        }
        Veri.dosyalariKaydet();
        return aktarilan;
    }

    // ===================== TOPLU TALEP =====================

    // Önce icra dosyaları seçilir, sonra talep bir kez yazılır; her dosya için ayrı talep satırı oluşur
    private void topluTalep() {
        ArrayList<DosyaKaydi> dosyalar = DosyaSecici.ac(this, Veri.modulKayitlari(4));
        if (dosyalar.isEmpty()) {
            return;
        }
        ArrayList<String[]> alanlar = new ArrayList<>();
        for (String[] alan : Alanlar.liste(18)) {
            if (!alan[0].equals("Dosya")) {
                alanlar.add(alan);
            }
        }
        DosyaKaydi ortak = new DosyaKaydi(0, 18, Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi());
        Alanlar.varsayilanlar(ortak);
        if (!KayitFormu.ac(this, "Toplu Talep - " + dosyalar.size() + " dosya", alanlar.toArray(new String[0][]), ortak)) {
            return;
        }
        ArrayList<DosyaKaydi> yeniler = new ArrayList<>();
        for (DosyaKaydi d : dosyalar) {
            DosyaKaydi k = new DosyaKaydi(Veri.yeniId(), 18, ortak.getEkleyen(), ortak.getZaman());
            k.alanlariAl(ortak);
            k.yaz("Dosya", "#" + d.getId());
            yeniler.add(k);
        }
        Veri.dosyalar.addAll(yeniler);
        if (!Veri.dosyalariKaydet()) {
            Veri.dosyalar.removeAll(yeniler);
            return;
        }
        Veri.denetimEkle("Toplu Talep: talep eklendi", yeniler.size() + " dosya - " + ortak.oku("Talep Türü"));
        doldur();
    }

    // Seçilen taleplerin durumunu birlikte değiştirir. Yeni durum bir pencerede seçtirilir.
    private void durumDegistir() {
        if (secili() == null) {
            return;
        }
        ArrayList<Kayit> secilen = secilenler();
        for (Kayit k : secilen) {
            if (pasifMi(k)) {
                Tasarim.uyari(this, "Seçilenler arasında kapanan dosyanın talebi var; işlem yapılamaz.");
                return;
            }
        }
        Object durum = JOptionPane.showInputDialog(Tasarim.pencere(this), secilen.size() + " talebin yeni durumu:", "Durum Değiştir",
                JOptionPane.PLAIN_MESSAGE, null, Alanlar.TALEP_DURUMLARI.split("\\|"), null);
        if (durum != null) {
            durumYaz(secilen, (String) durum);
            doldur();
        }
    }

    // Durumu yazar; gönderim ve sonuç tarihi boşsa bugünün tarihi konur
    static void durumYaz(ArrayList<Kayit> talepler, String durum) {
        String bugun = LocalDate.now().toString();
        ArrayList<DosyaKaydi> eskiler = new ArrayList<>();
        for (Kayit s : talepler) {
            DosyaKaydi k = (DosyaKaydi) s;
            eskiler.add(k.kopya());
            k.yaz("Durum", durum);
            if (durum.equals("Gönderildi") && k.oku("Gönderim Tarihi").isEmpty()) {
                k.yaz("Gönderim Tarihi", bugun);
            }
            if ((durum.equals("Kabul edildi") || durum.equals("Reddedildi")) && k.oku("Sonuç Tarihi").isEmpty()) {
                k.yaz("Sonuç Tarihi", bugun);
            }
        }
        if (Veri.dosyalariKaydet()) {
            Veri.denetimEkle("Toplu Talep: durum değiştirildi", talepler.size() + " talep -> " + durum);
        } else {
            for (int i = 0; i < eskiler.size(); i++) {
                ((DosyaKaydi) talepler.get(i)).alanlariAl(eskiler.get(i));     // Yazılamadıysa ekranda da değişmiş görünmesin
            }
        }
    }
}
