import java.awt.Color;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Random;

// PdfBelgeleri: Programın A4 belgeleri: makbuz, kapak hesabı, ücret hesap pusulası, yetki belgesi, mazeret dilekçesi ve raporlar.
// Çizim işini PdfCizici yapar. Büro adı, adresi ve IBAN'lar "Büro Bilgileri"nden gelir; girilmemişse boş kalır.
public class PdfBelgeleri {
    private static final float KENAR = 34;                                // Sayfanın yan boşlukları
    private static final float IC = PdfCizici.EN - 2 * KENAR;             // Yazılabilen genişlik
    private static final Color SIYAH = Color.BLACK;

    // ===================== MAKBUZ =====================

    // Tek sayfalık makbuz: düzenleyen, alıcı, belge bilgileri, ücret tablosu, toplamlar, yazıyla tutar ve banka hesabı
    public static void makbuz(File dosya, DosyaKaydi k) throws Exception {
        DosyaKaydi buro = Veri.buroBilgisi();
        Muvekkil m = Veri.muvekkilBul(k.oku("Müvekkil"));
        double[] h = DosyaKurallari.makbuzHesabi(k);                      // brüt, stopaj, KDV, net, tahsil edilecek
        PdfCizici c = new PdfCizici();
        try {
            if (!k.oku("Durum").equals("Kesildi")) {
                c.filigran(k.oku("Durum").equals("İptal") ? "İPTAL" : "TASLAK");
            }

            // ---- Üst bölüm: düzenleyen, logo ve başlık, karekod görseli ----
            float y1 = tarafKutusu(c, "DÜZENLEYEN:", new String[] { buro.oku("Büro / Avukat Adı"), buro.oku("Adres"),
                satir("Tel", buro.oku("Telefon")), satir("E-posta", buro.oku("E-posta")), satir("Web", buro.oku("Web Sitesi")),
                satir("Vergi Dairesi", buro.oku("Vergi Dairesi")), satir("VKN / TCKN", buro.oku("VKN / TCKN")) }, 34);
            c.resim(new File("icon.png"), 330, 34, 66);
            c.yaz("Serbest Meslek Makbuzu", 330, 118, 12.5f, true, SIYAH, 1);
            karekod(c, PdfCizici.EN - KENAR - 92, 34, 92);

            // ---- İkinci bölüm: alıcı, imza yeri, belge bilgileri ----
            float y2 = Math.max(y1 + 10, 142);
            float y3 = tarafKutusu(c, "ALICI:", new String[] { k.oku("Müşteri Adı / Unvanı"), k.oku("Müşteri Adresi"),
                satir("Tel", m == null ? "" : m.getTelefon()), satir("E-posta", m == null ? "" : m.getEposta()),
                satir("Vergi Dairesi", k.oku("Müşteri Vergi Dairesi")), satir("VKN / TCKN", k.oku("Müşteri TCKN / VKN")) }, y2);
            c.yaz("Kaşe / İmza", 322, y2 + 14, 8, false, PdfCizici.SOLUK, 1);
            String[][] bilgiler = { { "Belge No", k.oku("Makbuz No") }, { "Düzenlenme Tarihi", Veri.tarihYazBos(k.oku("Tarih")) },
                { "Düzenlenme Zamanı", k.oku("Düzenleme Saati") }, { "Ödeme Şekli", k.oku("Ödeme Şekli") } };
            float y4 = y2;
            for (String[] b : bilgiler) {
                y4 = c.satir(b, new float[] { 84, 82 }, PdfCizici.EN - KENAR - 166, y4, 8, false, null, new int[] { 0, 0 });
            }
            float y = Math.max(Math.max(y3, y4), y2 + 74) + 16;

            // ---- Ücret tablosu ----
            float[] en = { 34, 161, 72, 56, 72, 50, 82 };
            int[] yasla = { 1, 0, 2, 1, 2, 1, 2 };
            y = c.satir(new String[] { "Sıra No", "Ücretin Ne İçin Alındığı", "Brüt Ücret", "G.V. Stopaj Oranı (%)", "Net Ücret", "KDV Oranı (%)",
                "Net Tahsilat" }, en, KENAR, y, 8, true, PdfCizici.GRI, new int[] { 1, 1, 1, 1, 1, 1, 1 });
            y = c.satir(new String[] { "1", k.oku("Hizmet Açıklaması"), Veri.para(h[0]), oran(k.oku("Stopaj")), Veri.para(h[3]),
                oran(k.oku("KDV Oranı")), Veri.para(h[4]) }, en, KENAR, y, 8.5f, false, null, yasla);

            // ---- Toplamlar: sağ altta ----
            y += 14;
            String[][] toplamlar = { { "Brüt Ücret", Veri.para(h[0]) }, { "G.V. Stopaj Tutarı", Veri.para(h[1]) },
                { "Net Ücret Tutarı", Veri.para(h[3]) }, { "KDV Tutarı", Veri.para(h[2]) }, { "Toplam Tahsilat", Veri.para(h[4]) } };
            for (int i = 0; i < toplamlar.length; i++) {
                boolean son = (i == toplamlar.length - 1);
                y = c.satir(toplamlar[i], new float[] { 130, 100 }, PdfCizici.EN - KENAR - 230, y, 9, son, son ? PdfCizici.GRI : null, new int[] { 0, 2 });
            }

            // ---- Not kutusu: tutarın yazıyla hâli, dosya ve açıklama ----
            y += 18;
            String not = "Not : " + Hesap.yaziyla(h[4]);
            if (!k.oku("Dosya").isEmpty()) {
                not += "\nDosya : " + DosyaKurallari.dosyaYaz(k.oku("Dosya"));
            }
            if (!k.oku("Açıklama").isEmpty()) {
                not += "\n" + k.oku("Açıklama");
            }
            ArrayList<String> notSatirlari = kirp(c.bol(not, IC - 16, 9, false), 14);        // Tek sayfaya sığsın diye en çok 14 satır
            float boy = Math.max(56, notSatirlari.size() * 13 + 14);
            c.kutu(KENAR, y, IC, boy, null);
            for (int i = 0; i < notSatirlari.size(); i++) {
                c.yaz(notSatirlari.get(i), KENAR + 8, y + 16 + i * 13, 9, i == 0, SIYAH, 0);
            }
            y += boy + 18;

            // ---- Banka hesabı (girildiyse) ----
            String ibanlar = buro.oku("TL IBAN") + buro.oku("EUR IBAN") + buro.oku("USD IBAN");
            if (!ibanlar.isEmpty() || !buro.oku("Banka Adı").isEmpty()) {
                float[] bankaEn = { 98, 143, 143, 143 };
                int[] orta = { 1, 1, 1, 1 };
                y = c.satir(new String[] { "Banka Adı", "TL Hesap IBAN", "EUR Hesap IBAN", "USD Hesap IBAN" }, bankaEn, KENAR, y, 8, true, PdfCizici.GRI, orta);
                c.satir(new String[] { buro.oku("Banka Adı"), iban(buro.oku("TL IBAN")), iban(buro.oku("EUR IBAN")), iban(buro.oku("USD IBAN")) }, bankaEn,
                        KENAR, y, 7.5f, false, null, orta);
            }
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // Sol taraftaki çizgili bilgi bölümü (düzenleyen veya alıcı). Boş satırlar atlanır. Bölümün bittiği y değerini döndürür.
    private static float tarafKutusu(PdfCizici c, String baslik, String[] satirlar, float y) throws Exception {
        float en = 205;
        c.cizgi(KENAR, y, KENAR + en, y, 1.6f);
        y += 13;
        c.yaz(baslik, KENAR + 2, y, 8.5f, true, SIYAH, 0);
        y += 12;
        for (int i = 0; i < satirlar.length; i++) {
            if (satirlar[i].isEmpty()) {
                continue;
            }
            for (String parca : kirp(c.bol(satirlar[i], en - 4, 8.5f, i == 0), 3)) {
                c.yaz(parca, KENAR + 2, y, 8.5f, i == 0, SIYAH, 0);
                y += 11.5f;
            }
        }
        c.cizgi(KENAR, y - 4, KENAR + en, y - 4, 1.6f);
        return y - 4;
    }

    // Satır sayısı sınırı aşarsa son satıra "..." konur
    private static ArrayList<String> kirp(ArrayList<String> satirlar, int enCok) {
        boolean uzun = satirlar.size() > enCok;
        while (satirlar.size() > enCok) {
            satirlar.remove(satirlar.size() - 1);
        }
        if (uzun) {
            satirlar.set(enCok - 1, satirlar.get(enCok - 1) + "...");
        }
        return satirlar;
    }

    private static String satir(String ad, String deger) {
        return deger.isEmpty() ? "" : ad + ": " + deger;
    }

    // "%20" -> "20,00", "Yok" -> "0,00"
    private static String oran(String metin) {
        return metin.startsWith("%") ? metin.substring(1) + ",00" : "0,00";
    }

    // IBAN dörderli gruplar hâlinde okunur
    private static String iban(String metin) {
        return metin.replaceAll("(.{4})", "$1 ").trim();
    }

    // Karekod GÖRÜNÜMLÜ süs: her makbuzda aynıdır, içinde bilgi yoktur ve telefonla okunmaz (istek böyledir).
    // Desen, başlangıç değeri sabit olan Random ile çizildiği için hiç değişmez.
    private static void karekod(PdfCizici c, float x, float y, float boy) throws Exception {
        int adet = 29;
        float kenar = boy / adet;
        Random desen = new Random(2026);
        for (int s = 0; s < adet; s++) {
            for (int t = 0; t < adet; t++) {
                boolean dolu = desen.nextBoolean();
                // Üç köşedeki iç içe kareler: dışı dolu, arası boş, ortası dolu
                int ks = s < 8 ? s : (s >= adet - 8 ? adet - 1 - s : -1);
                int kt = t < 8 ? t : (t >= adet - 8 ? adet - 1 - t : -1);
                if (ks >= 0 && kt >= 0 && !(s >= adet - 8 && t >= adet - 8)) {
                    int uzaklik = Math.max(Math.abs(ks - 3), Math.abs(kt - 3));
                    dolu = uzaklik <= 1 || uzaklik == 3;
                }
                if (dolu) {
                    c.kare(x + t * kenar, y + s * kenar, kenar + 0.15f);       // Küçük pay: kareler arasında çizgi görünmesin
                }
            }
        }
    }

    // ===================== KAPAK HESABI =====================

    // İcra dosyasının borç dökümü: logolu başlık, dosya bilgileri, hesap tablosu ve yazıyla kalan borç
    public static void kapakHesabi(File dosya, DosyaKaydi k, KapakHesabi h, LocalDate tarih, String harcAsamasi) throws Exception {
        PdfCizici c = new PdfCizici();
        try {
            float y = baslik(c, "Dosya Kapak Hesabı", "Hesap tarihi: " + tarih.format(Veri.TARIH_BICIMI)) + 6;
            y = c.satir(new String[] { "DOSYA BİLGİLERİ" }, new float[] { IC }, KENAR, y, 9.5f, true, PdfCizici.GRI, new int[] { 0 });
            String[][] bilgiler = { { "İcra Dairesi", k.oku("İcra Dairesi") }, { "Dosya No", k.oku("Dosya No") }, { "Takip Türü", k.oku("Takip Türü") },
                { "Takip Tarihi", Veri.tarihYazBos(k.oku("Takip Tarihi")) }, { "Alacaklı", k.oku("Alacaklı") }, { "Borçlu", k.oku("Borçlu") },
                { "Tahsil Harcı Aşaması", harcAsamasi } };
            for (String[] s : bilgiler) {
                y = c.satir(s, new float[] { 150, IC - 150 }, KENAR, y, 9.5f, false, null, new int[] { 0, 0 });
            }
            y += 18;

            // ---- Hesap tablosu: ara toplamlar ("= " ile başlayanlar) koyu ve gri zeminli ----
            float[] en = { 170, IC - 290, 120 };
            int[] yasla = { 0, 0, 2 };
            y = c.satir(new String[] { "HESAP KALEMİ", "AÇIKLAMA", "TUTAR" }, en, KENAR, y, 9.5f, true, PdfCizici.GRI, yasla);
            for (String[] s : h.dokum()) {
                boolean toplam = s[0].startsWith("= ");
                y = c.satir(new String[] { s[0].replace("= ", ""), s[2], s[1] }, en, KENAR, y, 9.5f, toplam, toplam ? PdfCizici.GRI : null, yasla);
            }
            y = c.paragraf("Kalan borç: " + Hesap.yaziyla(Math.max(0, h.getKalan())), KENAR, y + 22, IC, 9.5f, true);
            for (String u : h.getUyarilar()) {                             // Hesaba katılamayan bir kalem varsa belgede de yazar
                y = c.paragraf("Not: " + u, KENAR, y + 6, IC, 9, false);
            }
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // ===================== ÜCRET HESAP PUSULASI =====================

    // Personelin ücret hesabını PDF olarak yazar. Taslak bordroya "TASLAK" yazısı basılır.
    public static void bordro(File dosya, DosyaKaydi k) throws Exception {
        DosyaKaydi p = Veri.dosyaBul(k.oku("Personel"));
        BordroHesabi b = new BordroHesabi(k);
        PdfCizici c = new PdfCizici();
        try {
            if (k.oku("Durum").equals("Taslak")) {
                c.filigran("TASLAK");
            }
            float y = baslik(c, "Ücret Hesap Pusulası", k.oku("Ay") + " " + k.oku("Yıl"));
            String[][] bilgiler = { { "Personel", DosyaKurallari.personelAdi(k) }, { "T.C. Kimlik No", p == null ? "" : p.oku("T.C. Kimlik No") },
                { "Görevi", p == null ? "" : p.oku("Görevi") }, { "İşe Giriş Tarihi", p == null ? "" : Veri.tarihYazBos(p.oku("İşe Giriş Tarihi")) },
                { "Çalışılan Gün", k.oku("Çalışılan Gün").isEmpty() ? "30" : k.oku("Çalışılan Gün") },
                { "Ödeme Tarihi", Veri.tarihYazBos(BordroHesabi.odemeGunu(k)) } };
            for (String[] s : bilgiler) {
                y = c.satir(s, new float[] { 150, IC - 150 }, KENAR, y, 9.5f, false, null, new int[] { 0, 0 });
            }
            y += 16;
            y = c.satir(new String[] { "Kalem", "Tutar" }, new float[] { IC - 150, 150 }, KENAR, y, 9.5f, true, PdfCizici.GRI, new int[] { 0, 2 });
            for (String[] s : b.dokum()) {
                boolean toplam = s[0].startsWith("= ");
                y = c.satir(new String[] { s[0].replace("= ", ""), s[1] }, new float[] { IC - 150, 150 }, KENAR, y, 9.5f, toplam,
                        toplam ? PdfCizici.GRI : null, new int[] { 0, 2 });
            }
            y = c.paragraf("Net ödenecek: " + Hesap.yaziyla(Math.max(0, b.getNet())), KENAR, y + 22, IC, 9, true);
            c.yaz("İşveren", KENAR + 90, y + 40, 9.5f, true, SIYAH, 1);
            c.yaz("Personel", PdfCizici.EN - KENAR - 90, y + 40, 9.5f, true, SIYAH, 1);
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // ===================== YETKİ BELGESİ =====================

    // Yetki belgesini PDF olarak yazar: bilgiler, kapsam ve imza yeri.
    public static void yetkiBelgesi(File dosya, DosyaKaydi k) throws Exception {
        Muvekkil m = Veri.muvekkilBul(k.oku("Müvekkil"));
        PdfCizici c = new PdfCizici();
        try {
            c.yaz("YETKİ BELGESİ", PdfCizici.EN / 2, 76, 16, true, SIYAH, 1);
            String vekaletname = m == null ? "" : (m.ekOku("Vekâletname Noteri") + " " + Veri.tarihYazBos(m.ekOku("Vekâletname Tarihi"))
                    + (m.ekOku("Vekâletname Yevmiye No").isEmpty() ? "" : " tarih, " + m.ekOku("Vekâletname Yevmiye No") + " yevmiye no")).trim();
            String[][] bilgiler = { { "Yetki veren avukat", avukat(k, "Yetki Veren", "Yetki Verenin") },
                { "Yetkilendirilen avukat", avukat(k, "Yetki Verilen", "Yetki Verilenin") }, { "Müvekkil", m == null ? "" : m.getAdSoyad() },
                { "Vekâletname", vekaletname }, { "Dosya", k.oku("Dosya").isEmpty() ? "Müvekkilin bütün işleri" : DosyaKurallari.dosyaYaz(k.oku("Dosya")) },
                { "Geçerlilik", k.oku("Geçerlilik Bitişi").isEmpty() ? "Süresiz" : Veri.tarihYaz(k.oku("Geçerlilik Bitişi")) + " tarihine kadar" } };
            float y = 104;
            for (String[] s : bilgiler) {
                y = c.satir(s, new float[] { 140, IC - 140 }, KENAR, y, 10.5f, false, null, new int[] { 0, 0 });
            }
            y = c.paragraf("Yukarıda yazılı vekâletnamedeki başkasını tevkil yetkisine dayanarak, 1136 sayılı Avukatlık Kanunu'nun 56. maddesi "
                    + "uyarınca, yukarıda adı yazılı avukatı aşağıdaki kapsamda yetkilendiriyorum.", KENAR, y + 28, IC, 11, false);
            c.yaz("Yetkinin kapsamı", KENAR, y + 14, 11, true, SIYAH, 0);
            y = c.paragraf(k.oku("Kapsam"), KENAR, y + 32, IC, 11, false);
            imza(c, y + 30, k.oku("Belge Tarihi"), k.oku("Yetki Veren"));
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // "Av. Ad Soyad, İstanbul Barosu, sicil 12345"
    private static String avukat(DosyaKaydi k, String ad, String onEk) {
        return unvanli(k.oku(ad)) + (k.oku(onEk + " Barosu").isEmpty() ? "" : ", " + k.oku(onEk + " Barosu"))
                + (k.oku(onEk + " Sicil No").isEmpty() ? "" : ", sicil no " + k.oku(onEk + " Sicil No"));
    }

    private static String unvanli(String ad) {
        return ad.startsWith("Av.") || ad.isEmpty() ? ad : "Av. " + ad;
    }

    // ===================== MAZERET DİLEKÇESİ =====================

    public static void mazeret(File dosya, DosyaKaydi k) throws Exception {
        DosyaKaydi dava = Veri.dosyaBul(k.oku("Dosya"));
        Muvekkil m = DosyaKurallari.muvekkili(k);
        String mahkeme = dava == null ? "" : dava.oku("Mahkeme").toUpperCase(Veri.TURKCE);
        String sifat = dava == null ? "" : dava.oku("Müvekkil Sıfatı").toUpperCase(Veri.TURKCE);
        String durusma = Veri.tarihYazBos(k.oku("Duruşma Tarihi")) + " günü" + (k.oku("Duruşma Saati").isEmpty() ? "" : " saat " + k.oku("Duruşma Saati"));
        PdfCizici c = new PdfCizici();
        try {
            // "... MAHKEMESİ" -> "... MAHKEMESİNE"
            float y = 76;
            for (String s : c.bol(mahkeme.endsWith("Sİ") ? mahkeme + "NE" : mahkeme + " HÂKİMLİĞİNE", IC, 13, true)) {
                c.yaz(s, PdfCizici.EN / 2, y, 13, true, SIYAH, 1);
                y += 19;
            }
            y += 14;
            String[][] bilgiler = { { "DOSYA NO", ": " + (dava == null ? "" : dava.oku("Esas No") + " E.") },
                { "MAZERET BİLDİREN", ": " + (m == null ? "" : m.getAdSoyad()) + (sifat.isEmpty() ? "" : " (" + sifat + ")") },
                { "VEKİLİ", ": " + unvanli(k.oku("Vekil")) },
                { "KONU", ": " + durusma + " duruşması için mazeret bildirimi ve yeni duruşma günü verilmesi talebi" } };
            for (String[] s : bilgiler) {
                c.yaz(s[0], KENAR + 16, y, 11, true, SIYAH, 0);
                y = c.paragraf(s[1], KENAR + 150, y, IC - 166, 11, false) + 5;
            }
            c.yaz("AÇIKLAMALAR", KENAR + 16, y + 14, 11, true, SIYAH, 0);
            y = c.paragraf("Vekili olduğum yukarıda esas numarası yazılı dosyanın " + durusma + " yapılacak duruşmasına, aşağıda açıkladığım nedenle "
                    + "katılamayacağım.", KENAR + 16, y + 34, IC - 32, 11, false);
            y = c.paragraf(k.oku("Mazeret Açıklaması"), KENAR + 16, y + 8, IC - 32, 11, false);
            c.yaz("SONUÇ VE İSTEM", KENAR + 16, y + 14, 11, true, SIYAH, 0);
            y = c.paragraf("Açıklanan nedenle mazeretimin kabulüne, duruşmanın başka bir güne ertelenmesine ve yeni duruşma gününün tarafıma "
                    + "bildirilmesine karar verilmesini saygıyla talep ederim.", KENAR + 16, y + 34, IC - 32, 11, false);
            imza(c, y + 26, k.oku("Dilekçe Tarihi"), k.oku("Vekil"));
            if (!k.oku("Ekler").isEmpty()) {
                c.paragraf("EKLER: " + k.oku("Ekler"), KENAR + 16, y + 100, IC - 32, 10.5f, false);
            }
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // ===================== RAPOR =====================

    // Raporun özeti ve tablosu. Tablo sayfaya sığmazsa sütun başlıkları yeni sayfada tekrarlanır.
    public static void rapor(File dosya, Rapor r, LocalDate bas, LocalDate bit) throws Exception {
        PdfCizici c = new PdfCizici();
        try {
            float y = baslik(c, r.getBaslik(), Veri.tarihYaz(bas.toString()) + " - " + Veri.tarihYaz(bit.toString()));
            for (String[] o : r.getOzet()) {
                c.yaz(o[0] + ":", KENAR, y + 8, 9.5f, false, PdfCizici.SOLUK, 0);
                c.yaz(o[1], KENAR + 190, y + 8, 9.5f, true, SIYAH, 0);
                y += 15;
            }
            y += 12;
            int adet = r.getSutunlar().length;
            float[] en = new float[adet];
            int[] yasla = new int[adet];
            float toplamEn = 0;
            for (int i = 0; i < adet; i++) {
                // Sütun, içindeki en uzun yazıya göre genişler; başlık iki satıra bölünebildiği için yarısı yeter
                en[i] = c.genislik(r.getSutunlar()[i], 8, true) / 2 + 12;
                for (Object[] s : r.getSatirlar()) {
                    en[i] = Math.max(en[i], Math.min(170, c.genislik(Rapor.yaz(s[i]), 8, true) + 12));
                    yasla[i] = s[i] instanceof Number ? 2 : yasla[i];       // Sayılar sağa, yazılar sola yaslanır
                }
                toplamEn += en[i];
            }
            for (int i = 0; i < adet; i++) {
                en[i] = en[i] * IC / toplamEn;                             // Sayfayı tam doldursun
            }
            y = c.satir(r.getSutunlar(), en, KENAR, y, 8, true, PdfCizici.GRI, yasla);
            for (Object[] s : r.getSatirlar()) {
                String[] hucreler = new String[adet];
                for (int i = 0; i < adet; i++) {
                    hucreler[i] = Rapor.yaz(s[i]);
                }
                boolean toplam = hucreler[0].equals(Rapor.TOPLAM) || Rapor.baslikMi(s);
                if (y + c.satirBoyu(hucreler, en, 8, toplam) > PdfCizici.BOY - 50) {
                    c.yeniSayfa();
                    y = c.satir(r.getSutunlar(), en, KENAR, 40, 8, true, PdfCizici.GRI, yasla);
                }
                y = c.satir(hucreler, en, KENAR, y, 8, toplam, toplam ? PdfCizici.GRI : null, yasla);
            }
            c.paragraf(r.getAciklama(), KENAR, y + 18, IC, 8, false);
            dipnot(c, "Hazırlayan: " + Veri.aktifKullanici.getAdSoyad() + "    Oluşturma tarihi: " + LocalDate.now().format(Veri.TARIH_BICIMI));
            c.kaydet(dosya);
        } finally {
            c.kapat();
        }
    }

    // ===================== ORTAK PARÇALAR =====================

    // Sayfa başı: solda logo ve büro adı, sağda belge adı. Başlığın altındaki y değerini döndürür.
    private static float baslik(PdfCizici c, String ad, String altBaslik) throws Exception {
        c.resim(new File("icon.png"), KENAR + 24, 30, 40);
        c.yaz(Veri.buroBilgisi().oku("Büro / Avukat Adı"), KENAR + 60, 55, 10, true, SIYAH, 0);
        c.yaz(ad, PdfCizici.EN - KENAR, 48, 15, true, SIYAH, 2);
        c.yaz(altBaslik, PdfCizici.EN - KENAR, 64, 10, false, PdfCizici.SOLUK, 2);
        c.cizgi(KENAR, 80, PdfCizici.EN - KENAR, 80, 1.2f);
        return 94;
    }

    // Sayfanın sağ altına tarih, ad ve imza yeri yazar. Yer kalmadıysa yeni sayfa açar.
    private static void imza(PdfCizici c, float y, String tarih, String ad) throws Exception {
        float x = PdfCizici.EN - KENAR - 110;
        if (y > PdfCizici.BOY - 90) {
            c.yeniSayfa();
            y = 70;
        }
        c.yaz(Veri.tarihYazBos(tarih), x, y, 11, false, SIYAH, 1);
        c.yaz(unvanli(ad), x, y + 18, 11, true, SIYAH, 1);
        c.yaz("(imza)", x, y + 34, 9, false, PdfCizici.SOLUK, 1);
    }

    private static void dipnot(PdfCizici c, String metin) throws Exception {
        c.yaz(metin, PdfCizici.EN / 2, PdfCizici.BOY - 26, 7.5f, false, PdfCizici.SOLUK, 1);
    }
}
