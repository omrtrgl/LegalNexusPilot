import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.util.Matrix;

import java.awt.Color;
import java.io.File;
import java.util.ArrayList;

// PdfCizici: A4 sayfaya yazı, çizgi, kutu, tablo ve resim çizen yardımcı sınıf. PDF'te y ekseni aşağıdan yukarı gider;
// buradaki bütün y değerleri ekrandaki gibi sayfanın ÜSTÜNDEN ölçülür, çevirme işi bu sınıfta yapılır.
public class PdfCizici {
    public static final float EN = PDRectangle.A4.getWidth();          // 595 nokta
    public static final float BOY = PDRectangle.A4.getHeight();        // 842 nokta
    public static final Color GRI = new Color(0xE3E6EB);               // Tablo başlığı zemini
    public static final Color CIZGI = new Color(0x9AA3AF);
    public static final Color SOLUK = new Color(0x555E6B);

    private PDDocument belge = new PDDocument();
    private PDPageContentStream yazici;
    private PDType0Font normal;
    private PDType0Font kalin;

    public PdfCizici() throws Exception {
        normal = BelgeIslemleri.fontYukle(belge, false);
        kalin = BelgeIslemleri.fontYukle(belge, true);
        yeniSayfa();
    }

    public void yeniSayfa() throws Exception {
        if (yazici != null) {
            yazici.close();
        }
        PDPage sayfa = new PDPage(PDRectangle.A4);
        belge.addPage(sayfa);
        yazici = new PDPageContentStream(belge, sayfa);
    }

    public void kaydet(File dosya) throws Exception {
        yazici.close();                         // Kapatılmazsa sayfa boş görünür
        yazici = null;
        belge.save(dosya);
    }

    // Her durumda (hata olsa bile) çağrılmalıdır
    public void kapat() throws Exception {
        if (yazici != null) {
            yazici.close();
        }
        belge.close();
    }

    // Yazı tipinde bulunmayan işaretler (örnek: emoji) belgeyi bozmasın diye "?" yapılır
    private static String temizle(String metin, PDType0Font font) {
        String sonuc = "";
        for (int i = 0; i < metin.length(); i++) {
            String harf = metin.substring(i, i + 1);
            try {
                font.encode(harf);
                sonuc += harf;
            } catch (Exception e) {
                sonuc += harf.equals("\n") ? "\n" : (harf.equals("\t") ? " " : "?");
            }
        }
        return sonuc;
    }

    public float genislik(String metin, float boyut, boolean kalinMi) throws Exception {
        PDType0Font font = kalinMi ? kalin : normal;
        return font.getStringWidth(temizle(metin, font)) / 1000 * boyut;
    }

    // Tek satır yazı. yaslama: 0 sol (x sol kenar), 1 orta (x orta nokta), 2 sağ (x sağ kenar)
    public void yaz(String metin, float x, float y, float boyut, boolean kalinMi, Color renk, int yaslama) throws Exception {
        PDType0Font font = kalinMi ? kalin : normal;
        String temiz = temizle(metin, font).replace("\n", " ");
        float en = font.getStringWidth(temiz) / 1000 * boyut;
        yazici.beginText();
        yazici.setNonStrokingColor(renk);
        yazici.setFont(font, boyut);
        yazici.newLineAtOffset(yaslama == 0 ? x : (yaslama == 1 ? x - en / 2 : x - en), BOY - y);
        yazici.showText(temiz);
        yazici.endText();
    }

    // Uzun yazıyı genişliğe göre satırlara böler, alt alta yazar ve son satırın altındaki y değerini döndürür
    public float paragraf(String metin, float x, float y, float en, float boyut, boolean kalinMi) throws Exception {
        for (String satir : bol(metin, en, boyut, kalinMi)) {
            if (y > BOY - 50) {                 // Sayfa doldu
                yeniSayfa();
                y = 60;
            }
            yaz(satir, x, y, boyut, kalinMi, Color.BLACK, 0);
            y += boyut * 1.45f;
        }
        return y;
    }

    public ArrayList<String> bol(String metin, float en, float boyut, boolean kalinMi) throws Exception {
        PDType0Font font = kalinMi ? kalin : normal;
        return BelgeIslemleri.satirBol(temizle(metin, font), font, boyut, en);
    }

    public void cizgi(float x1, float y1, float x2, float y2, float kalinlik) throws Exception {
        yazici.setStrokingColor(CIZGI);
        yazici.setLineWidth(kalinlik);
        yazici.moveTo(x1, BOY - y1);
        yazici.lineTo(x2, BOY - y2);
        yazici.stroke();
    }

    // Kenarlıklı kutu; zemin null ise içi boyanmaz
    public void kutu(float x, float y, float en, float boy, Color zemin) throws Exception {
        if (zemin != null) {
            yazici.setNonStrokingColor(zemin);
            yazici.addRect(x, BOY - y - boy, en, boy);
            yazici.fill();
        }
        yazici.setStrokingColor(CIZGI);
        yazici.setLineWidth(0.6f);
        yazici.addRect(x, BOY - y - boy, en, boy);
        yazici.stroke();
    }

    // Kenarlıksız dolu kare (karekod görseli için)
    public void kare(float x, float y, float kenar) throws Exception {
        yazici.setNonStrokingColor(Color.BLACK);
        yazici.addRect(x, BOY - y - kenar, kenar, kenar);
        yazici.fill();
    }

    // Tablo satırı: her hücre kendi genişliğinde bölünür, satırın boyu en uzun hücreye göre bulunur. Satırın altındaki y'yi döndürür.
    public float satir(String[] hucreler, float[] genislikler, float x, float y, float boyut, boolean kalinMi, Color zemin, int[] yaslama)
            throws Exception {
        float boy = satirBoyu(hucreler, genislikler, boyut, kalinMi);
        for (int i = 0; i < hucreler.length; i++) {
            kutu(x, y, genislikler[i], boy, zemin);
            ArrayList<String> parcalar = bol(hucreler[i], genislikler[i] - 8, boyut, kalinMi);
            float satirY = y + (boy - parcalar.size() * boyut * 1.25f) / 2 + boyut;       // Dikeyde ortalanır
            for (String p : parcalar) {
                float yaziX = yaslama[i] == 0 ? x + 4 : (yaslama[i] == 1 ? x + genislikler[i] / 2 : x + genislikler[i] - 4);
                yaz(p, yaziX, satirY, boyut, kalinMi, Color.BLACK, yaslama[i]);
                satirY += boyut * 1.25f;
            }
            x += genislikler[i];
        }
        return y + boy;
    }

    public float satirBoyu(String[] hucreler, float[] genislikler, float boyut, boolean kalinMi) throws Exception {
        int enCok = 1;
        for (int i = 0; i < hucreler.length; i++) {
            enCok = Math.max(enCok, bol(hucreler[i], genislikler[i] - 8, boyut, kalinMi).size());
        }
        return enCok * boyut * 1.25f + 7;
    }

    // Resmi verilen yüksekliğe ölçekler, yatayda ortaX'e göre ortalar. Dosya yoksa hiçbir şey çizilmez.
    public void resim(File dosya, float ortaX, float y, float boy) throws Exception {
        if (!dosya.isFile()) {
            return;
        }
        PDImageXObject r = PDImageXObject.createFromFileByContent(dosya, belge);
        float en = boy * r.getWidth() / r.getHeight();
        yazici.drawImage(r, ortaX - en / 2, BOY - y - boy, en, boy);
    }

    // Sayfanın ortasına eğik, açık gri büyük yazı (TASLAK, İPTAL). Diğer yazılar üstüne gelsin diye önce çizilir.
    public void filigran(String metin) throws Exception {
        float en = genislik(metin, 110, true);
        double aci = Math.toRadians(35);
        yazici.beginText();
        yazici.setNonStrokingColor(new Color(0xEDEFF2));
        yazici.setFont(kalin, 110);
        yazici.setTextMatrix(Matrix.getRotateInstance(aci, (float) (EN / 2 - Math.cos(aci) * en / 2), (float) (BOY / 2 - Math.sin(aci) * en / 2)));
        yazici.showText(metin);
        yazici.endText();
    }
}
