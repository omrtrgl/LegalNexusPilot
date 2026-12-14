import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;

// BelgeIslemleri: Excel (Apache POI) ve PDF (Apache PDFBox) işlemlerini tek yerde toplar.
// Arayüz kodu içermez; ekranlar bu statik metotları çağırır, hataları try-catch ile yakalayıp kullanıcıya gösterir.
// UYAP ile hiçbir bağlantısı yoktur: yalnızca bilgisayardaki dosyaları okur ve yazar.
public class BelgeIslemleri {
    public static final int EN_COK_SATIR = 5000;       // Tek seferde alınabilecek en çok satır [varsayım]

    // Türkçe harfleri (ğ, ş, ı, İ...) içeren yazı tipleri; ilk bulunan kullanılır
    private static final String[] YAZI_TIPLERI = {
        "C:/Windows/Fonts/arial.ttf",
        "C:/Windows/Fonts/segoeui.ttf",
        "C:/Windows/Fonts/tahoma.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/Library/Fonts/Arial.ttf"
    };

    // ===================== EXCEL YAZMA =====================

    // Başlık satırı + veri satırlarını .xlsx dosyasına yazar.
    // Sayı (Number) olan değerler sayı hücresi, diğerleri metin hücresi olur.
    // Metin "=" ile başlasa bile setCellValue(String) ile yazıldığı için formül olarak çalışmaz.
    public static void excelYaz(String sayfaAdi, String[] basliklar, ArrayList<Object[]> satirlar, File dosya) throws Exception {
        Workbook kitap = new XSSFWorkbook();
        try {
            Sheet sayfa = kitap.createSheet(sayfaAdi);

            // Başlık satırı kalın yazılır
            CellStyle kalinStil = kitap.createCellStyle();
            Font kalin = kitap.createFont();
            kalin.setBold(true);
            kalinStil.setFont(kalin);
            Row baslikSatiri = sayfa.createRow(0);
            for (int i = 0; i < basliklar.length; i++) {
                Cell hucre = baslikSatiri.createCell(i);
                hucre.setCellValue(basliklar[i]);
                hucre.setCellStyle(kalinStil);
            }

            // Veri satırları
            for (int s = 0; s < satirlar.size(); s++) {
                Row satir = sayfa.createRow(s + 1);
                Object[] degerler = satirlar.get(s);
                for (int i = 0; i < degerler.length; i++) {
                    Cell hucre = satir.createCell(i);
                    if (degerler[i] instanceof Number) {
                        hucre.setCellValue(((Number) degerler[i]).doubleValue());
                    } else if (degerler[i] != null) {
                        hucre.setCellValue(degerler[i].toString());
                    }
                }
            }
            for (int i = 0; i < basliklar.length; i++) {
                sayfa.setColumnWidth(i, 22 * 256);   // Yaklaşık 22 karakter genişlik
            }
            FileOutputStream cikis = new FileOutputStream(dosya);
            try {
                kitap.write(cikis);
            } finally {
                cikis.close();
            }
        } finally {
            kitap.close();
        }
    }

    // ===================== EXCEL OKUMA =====================

    // Doldurulacak boş Excel dosyası: ilk sayfada sütun başlıkları, ikinci sayfada her sütunun nasıl doldurulacağı yazar
    public static void sablonYaz(File dosya, String sayfaAdi, String[][] alanlar) throws Exception {
        Workbook kitap = new XSSFWorkbook();
        try {
            Sheet sayfa = kitap.createSheet(sayfaAdi);
            Sheet yardim = kitap.createSheet("Nasıl doldurulur");
            CellStyle kalinStil = kitap.createCellStyle();
            Font kalin = kitap.createFont();
            kalin.setBold(true);
            kalinStil.setFont(kalin);
            CellStyle metinStili = kitap.createCellStyle();
            metinStili.setDataFormat(kitap.createDataFormat().getFormat("@"));   // Metin: "2026/15" tarihe dönüşmesin
            Row basliklar = sayfa.createRow(0);
            Row yardimBaslik = yardim.createRow(0);
            String[] yardimAdlari = { "Sütun", "Zorunlu mu?", "Yazılabilecekler" };
            for (int i = 0; i < yardimAdlari.length; i++) {
                yardimBaslik.createCell(i).setCellValue(yardimAdlari[i]);
                yardimBaslik.getCell(i).setCellStyle(kalinStil);
                yardim.setColumnWidth(i, (i == 2 ? 100 : 32) * 256);
            }
            int sutun = 0;
            for (String[] alan : alanlar) {
                String tur = alan[1].replace("*", "");
                if (tur.equals("bolum")) {
                    continue;
                }
                basliklar.createCell(sutun).setCellValue(alan[0]);
                basliklar.getCell(sutun).setCellStyle(kalinStil);
                sayfa.setColumnWidth(sutun, 24 * 256);
                if (!tur.equals("para") && !tur.equals("oran") && !tur.equals("tarih")) {
                    sayfa.setDefaultColumnStyle(sutun, metinStili);
                }
                String aciklama = alan[2];
                if (tur.equals("secim")) {
                    aciklama = alan[3].replace("|", "  /  ");
                } else if (tur.equals("tarih")) {
                    aciklama = "gg.aa.yyyy. " + aciklama;
                } else if (tur.equals("para")) {
                    aciklama = "Tutar, örnek 12.500,75";
                }
                sutun++;
                Row satir = yardim.createRow(sutun);
                satir.createCell(0).setCellValue(alan[0]);
                satir.createCell(1).setCellValue(alan[1].endsWith("*") ? "Zorunlu" : "İsteğe bağlı");
                satir.createCell(2).setCellValue(aciklama);
            }
            FileOutputStream cikis = new FileOutputStream(dosya);
            try {
                kitap.write(cikis);
            } finally {
                cikis.close();
            }
        } finally {
            kitap.close();
        }
    }

    // .xlsx / .xls dosyasının ilk sayfasını okur. İlk satır başlıktır; sütunlar, modülün alan adlarıyla (Alanlar) eşleşen
    // başlıklara göre bulunur, sıraları önemli değildir. Okunan satırlar "yeniler" listesine (henüz kaydedilmeden) eklenir.
    // Biçimi hatalı hücre boş bırakılır ve "hatalar" listesine yazılır; eksik alan ekranda "Eksik" olarak görünür.
    public static void excelOku(File dosya, int modulNo, String ekleyen, ArrayList<DosyaKaydi> yeniler,
                                ArrayList<String> hatalar) throws Exception {
        DataFormatter bicimci = new DataFormatter();
        Workbook kitap = WorkbookFactory.create(dosya, null, true);   // Salt okunur açılır
        try {
            if (kitap.getNumberOfSheets() == 0) {
                hatalar.add("Dosyada sayfa yok.");
                return;
            }
            Sheet sayfa = kitap.getSheetAt(0);
            int sonSatir = sayfa.getLastRowNum();
            if (sonSatir > EN_COK_SATIR) {
                hatalar.add("Dosyada " + sonSatir + " satır var; tek seferde en çok " + EN_COK_SATIR + " satır alınabilir.");
                return;
            }
            String[][] alanlar = Alanlar.liste(modulNo);
            int[] sutunlar = sutunlariBul(sayfa.getRow(0), alanlar, bicimci, hatalar);
            if (sutunlar == null) {
                return;
            }
            for (int s = 1; s <= sonSatir; s++) {
                Row satir = sayfa.getRow(s);
                if (satir == null) {
                    continue;
                }
                String yer = "Satır " + (s + 1);                      // Kullanıcının Excel'de gördüğü satır numarası
                DosyaKaydi k = new DosyaKaydi(Veri.yeniId(), modulNo, ekleyen, Veri.simdi());
                boolean dolu = false;
                for (int i = 0; i < alanlar.length; i++) {
                    String metin = sutunlar[i] < 0 ? "" : hucreOku(satir.getCell(sutunlar[i]), alanlar[i][1].replace("*", ""), bicimci);
                    if (metin.isEmpty()) {
                        continue;
                    }
                    dolu = true;
                    try {
                        String tur = alanlar[i][1].replace("*", "");      // Zorunlu alan boşsa satır yine alınır, ekranda "Eksik" yazar
                        k.yaz(alanlar[i][0], tur.equals("secim") ? secenekBul(alanlar[i], metin) : Alanlar.cevir(alanlar[i][0], tur, metin));
                    } catch (Exception e) {
                        hatalar.add(yer + ": " + e.getMessage() + " (yazılan: " + metin + ")");
                    }
                }
                if (!dolu) {
                    continue;                                         // Tamamen boş satırlar sessizce atlanır
                }
                if (mukerrerMi(k, yeniler)) {
                    hatalar.add(yer + ": aynı satır zaten listede, atlandı.");
                    continue;
                }
                yeniler.add(k);
            }
        } finally {
            kitap.close();
        }
    }

    // Her alanın hangi sütunda olduğunu başlık satırından bulur; olmayan alan için -1. Hiç başlık tanınmazsa null döner.
    private static int[] sutunlariBul(Row baslikSatiri, String[][] alanlar, DataFormatter bicimci, ArrayList<String> hatalar) {
        int[] sutunlar = new int[alanlar.length];
        int bulunan = 0;
        for (int i = 0; i < alanlar.length; i++) {
            sutunlar[i] = -1;
            for (int s = 0; baslikSatiri != null && s < baslikSatiri.getLastCellNum() && !alanlar[i][1].equals("bolum"); s++) {
                String baslik = Veri.kucuk(metinOku(baslikSatiri.getCell(s), bicimci)).replace("*", "").trim();
                if (baslik.equals(Veri.kucuk(alanlar[i][0]))) {
                    sutunlar[i] = s;
                    bulunan++;
                }
            }
            if (sutunlar[i] < 0 && alanlar[i][1].endsWith("*") && baslikSatiri != null) {
                hatalar.add("\"" + alanlar[i][0] + "\" sütunu bulunamadı.");
            }
        }
        if (bulunan == 0) {
            hatalar.clear();
            hatalar.add("İlk satırda tanınan sütun başlığı yok. \"Boş Şablon\" ile alınan dosyayı kullanın.");
            return null;
        }
        return sutunlar;
    }

    // Seçim alanına yazılan metni listedeki seçenekle eşleştirir: "ilamsız takip" -> "İlamsız takip (Örnek 7)"
    private static String secenekBul(String[] alan, String metin) throws Exception {
        String aranan = Veri.kucuk(metin);
        String baslayan = "";
        for (String secenek : alan[3].split("\\|")) {
            if (Veri.kucuk(secenek).equals(aranan)) {
                return secenek;
            }
            if (baslayan.isEmpty() && Veri.kucuk(secenek).startsWith(aranan)) {
                baslayan = secenek;
            }
        }
        if (baslayan.isEmpty()) {
            throw new Exception("\"" + alan[0] + "\" listedeki seçeneklerden biri olmalıdır.");
        }
        return baslayan;
    }

    // Hücreyi alanın türüne göre metne çevirir: Excel'in kendi tarih ve sayı hücreleri de okunur
    private static String hucreOku(Cell hucre, String tur, DataFormatter bicimci) {
        if (hucre != null && hucre.getCellType() == CellType.NUMERIC) {
            if (tur.equals("tarih") && DateUtil.isCellDateFormatted(hucre)) {
                return hucre.getLocalDateTimeCellValue().toLocalDate().format(Veri.TARIH_BICIMI);
            }
            if (tur.equals("para") || tur.equals("oran") || tur.equals("kimlik")) {
                return Veri.sayiYaz(hucre.getNumericCellValue()).replace(".", ",");
            }
        }
        return metinOku(hucre, bicimci);
    }

    // Hücreyi ekranda göründüğü gibi metne çevirir (boş hücre -> "")
    private static String metinOku(Cell hucre, DataFormatter bicimci) {
        if (hucre == null) {
            return "";
        }
        return bicimci.formatCellValue(hucre).trim();
    }

    // Bütün alanları aynı olan başka bir satır (kayıtlı veya bu dosyada daha önce okunmuş) var mı?
    private static boolean mukerrerMi(DosyaKaydi k, ArrayList<DosyaKaydi> yeniler) {
        ArrayList<DosyaKaydi> digerleri = Veri.modulKayitlari(k.getModulNo());
        digerleri.addAll(yeniler);
        for (DosyaKaydi d : digerleri) {
            if (d.degisenler(k).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ===================== PDF =====================

    // Sistemdeki ilk uygun yazı tipini PDF'e gömer; hiçbiri yoksa açıklayıcı hata verir
    // kalin: koyu yazı tipi istenir; bulunamazsa normal yazı tipi kullanılır
    static PDType0Font fontYukle(PDDocument belge, boolean kalin) throws Exception {
        File koyu = new File("C:/Windows/Fonts/arialbd.ttf");
        if (kalin && koyu.isFile()) {
            return PDType0Font.load(belge, koyu);
        }
        for (String yol : YAZI_TIPLERI) {
            File f = new File(yol);
            if (f.isFile()) {
                return PDType0Font.load(belge, f);
            }
        }
        throw new Exception("Türkçe karakter destekleyen yazı tipi bulunamadı (arial.ttf, segoeui.ttf veya tahoma.ttf).");
    }

    // Metni, verilen genişliğe sığacak satırlara böler. Metindeki "\n" yeni satır sayılır, TAB boşluğa çevrilir.
    public static ArrayList<String> satirBol(String metin, PDType0Font font, float boyut, float genislik) throws Exception {
        ArrayList<String> sonuc = new ArrayList<>();
        String[] paragraflar = metin.replace("\r", "").replace("\t", " ").split("\n", -1);
        for (String paragraf : paragraflar) {
            String[] kelimeler = paragraf.split(" ");
            String satir = "";
            for (String kelime : kelimeler) {
                String aday = satir.isEmpty() ? kelime : satir + " " + kelime;
                if (font.getStringWidth(aday) / 1000 * boyut <= genislik) {
                    satir = aday;
                } else {
                    if (!satir.isEmpty()) {
                        sonuc.add(satir);
                    }
                    satir = kelime;
                    // Tek kelime bile sığmıyorsa harf harf bölünür
                    while (font.getStringWidth(satir) / 1000 * boyut > genislik && satir.length() > 1) {
                        int kesim = satir.length() - 1;
                        while (kesim > 1 && font.getStringWidth(satir.substring(0, kesim)) / 1000 * boyut > genislik) {
                            kesim--;
                        }
                        sonuc.add(satir.substring(0, kesim));
                        satir = satir.substring(kesim);
                    }
                }
            }
            sonuc.add(satir);     // Boş paragraf boş satır olarak kalır
        }
        return sonuc;
    }
}
