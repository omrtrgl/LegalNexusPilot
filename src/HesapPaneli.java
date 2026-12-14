import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;

// HesapPaneli: Dosya Muhasebesi formunun yanındaki küçük bölüm. Seçilen dosyanın kapak hesabını ve hesap hareketlerini gösterir.
// Formda yazılan, henüz kaydedilmemiş işlem de hesaba katılır; böylece işlemin borca etkisi kaydetmeden görülür.
public class HesapPaneli extends JPanel {
    public static final int EN = 340;
    private int y;                                                         // Sıradaki satırın yeri

    public HesapPaneli() {
        setLayout(null);
        setBackground(Tasarim.GUN_ARKA);
    }

    // hareket: formdaki işlem. Dosyası seçilmemişse yalnızca açıklama görünür.
    public void goster(DosyaKaydi hareket) {
        removeAll();
        y = 16;
        DosyaKaydi dosya = Veri.dosyaBul(hareket.oku("Dosya"));
        boolean icra = TahsilatKurallari.icraDosyasi(hareket) != null;
        yazi(dosya == null || icra ? "Kapak Hesabı" : "Dosya Hesabı", Tasarim.KART_BASLIK, Tasarim.YAZI, 24);
        if (dosya == null) {
            yazi("<html>Soldan dosyayı seçince kapak hesabı ve dosyanın hesap hareketleri burada görünür.</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI, 40);
        } else {
            yazi("<html>" + DosyaKurallari.dosyaAdi(dosya).replace("<", "&lt;") + "</html>", Tasarim.KALIN, Tasarim.YAZI, 40);
            boolean kapali = DosyaKurallari.sonuclandiMi(dosya);
            yazi("Durum: " + dosya.oku("Durum") + (dosya.oku("Kapanış Tarihi").isEmpty() ? "" : " (" + Veri.tarihYaz(dosya.oku("Kapanış Tarihi")) + ")"),
                    Tasarim.KUCUK_KALIN, kapali ? Tasarim.YESIL : Tasarim.SOLUK_YAZI, 24);
            DosyaKaydi deneme = hareket.kopya();
            if (icra) {
                icraGoster(dosya, deneme);
            }
            y += 10;
            hareketler(dosya, deneme);
        }
        setPreferredSize(new Dimension(EN - 20, y + 12));
        revalidate();
        repaint();
    }

    // İcra dosyasının hesabını satır satır yazar: borç dökümü, fazla ödeme ve tahsilatın dağılımı.
    private void icraGoster(DosyaKaydi dosya, DosyaKaydi deneme) {
        TahsilatKurallari.fazlayiAyir(deneme);
        KapakHesabi h = TahsilatKurallari.hesap(dosya, deneme);
        for (String[] s : h.dokum()) {
            satir(s[0].replace("= ", ""), s[1], s[0].startsWith("= "));
        }
        double iade = deneme.sayi(TahsilatKurallari.IADE);
        if (iade > 0) {
            satir("Fazla ödeme, iade edilecek", Veri.para(iade), true);
        }
        if (h.getTahsilat() > 0 && h.getKalan() <= 0) {
            double[] d = TahsilatKurallari.dagilim(h);
            y += 10;
            yazi("Tahsilatın Dağılımı", Tasarim.KART_BASLIK, Tasarim.YAZI, 28);
            satir("Vekâlet ücreti (büro)", Veri.para(d[0]), false);
            satir("Tahsil harcı (devlet)", Veri.para(d[1]), false);
            if (d[3] > 0) {
                satir("Cezaevi harcı (devlet)", Veri.para(d[3]), false);
            }
            satir("Müvekkilin payı", Veri.para(d[2]), true);
        }
        if (deneme.oku("İşlem Türü").equals(TahsilatKurallari.TAHSILAT) && deneme.sayi("Tutar") > 0 && h.getKalan() <= 0
                && !TahsilatKurallari.kapaliMi(dosya)) {
            yazi("Kaydedince borç biter, dosya kapanır.", Tasarim.KUCUK_KALIN, Tasarim.YESIL, 24);
        }
    }

    // Dosyaya yazılan hareketlerin türlerine göre toplamı
    private void hareketler(DosyaKaydi dosya, DosyaKaydi deneme) {
        String[] turler = Alanlar.HAREKET_TURLERI.split("\\|");
        double[] toplam = new double[turler.length];
        for (DosyaKaydi k : KapakHesabi.hareketler(dosya, deneme)) {
            for (int i = 0; i < turler.length; i++) {
                toplam[i] += k.oku("İşlem Türü").equals(turler[i]) ? k.sayi("Tutar") : 0;
            }
        }
        yazi("Hesap Hareketleri", Tasarim.KART_BASLIK, Tasarim.YAZI, 28);
        satir("Alınan masraf avansı", Veri.para(toplam[1]), false);
        satir("Yapılan masraf", Veri.para(toplam[0]), false);
        satir("Avans bakiyesi", Veri.para(Hesap.yuvarla(toplam[1] - toplam[0])), true);
        satir("Borçludan tahsilat", Veri.para(toplam[2]), false);
        double vekalet = dosya.getModulNo() == 4 ? TahsilatKurallari.hesap(dosya, deneme).getVekaletTahsilati() : 0;
        satir("Alınan vekâlet ücreti", Veri.para(Hesap.yuvarla(toplam[3] + vekalet)), false);
        satir("Müvekkile ödenen", Veri.para(toplam[4]), false);
    }

    private void yazi(String metin, Font font, Color renk, int boy) {
        JLabel lbl = Tasarim.etiket(metin, font, renk);
        lbl.setBounds(18, y, EN - 52, boy);
        add(lbl);
        y += boy;
    }

    // Panele bir satır ekler: solda adı, sağda tutarı. Sonraki satır için y değeri artırılır.
    private void satir(String ad, String deger, boolean koyu) {
        JLabel lblAd = Tasarim.etiket(ad, koyu ? Tasarim.KUCUK_KALIN : Tasarim.KUCUK, koyu ? Tasarim.YAZI : Tasarim.SOLUK_YAZI);
        JLabel lblDeger = Tasarim.etiket(deger, koyu ? Tasarim.KALIN : Tasarim.YAZI_TIPI, Tasarim.YAZI);
        lblDeger.setHorizontalAlignment(SwingConstants.RIGHT);
        lblAd.setBounds(18, y, 170, 22);
        lblDeger.setBounds(168, y, EN - 34 - 168, 22);
        add(lblAd);
        add(lblDeger);
        y += 23;
    }
}
