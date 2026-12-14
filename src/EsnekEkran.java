import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;

// EsnekEkran: Pencere büyüyüp küçülünce içindeki kartları yeniden yerleştiren ekranların ortak üst sınıfı.
// Her ekran yerlestir() metodunu ezer (override) ve kartlarının yerini genislik() değerine göre hesaplar.
// Kartın içindeki bileşenler ise kural() ile verilen harflere göre kartla birlikte büyür veya kayar.
public class EsnekEkran extends JPanel {
    protected static final int EN_AZ_GENISLIK = 760;   // Bundan dar pencerede yatay kaydırma çubuğu çıkar
    protected static final int DIS_BOSLUK = 24;        // Ekranın kenarlarında bırakılan boşluk
    protected static final int ARA = 12;               // Kartların arasındaki boşluk

    private int sonGenislik = -1;
    private int sonYukseklik = -1;

    public EsnekEkran() {
        setLayout(null);
        setBackground(Tasarim.ARKA_PLAN);
        setPreferredSize(new Dimension(EN_AZ_GENISLIK, 400));   // Gerçek yüksekliği yerlestir() belirler
    }

    // Swing, panelin boyutu değişince bu metodu çağırır. Boyut aynıysa boşuna yeniden hesaplanmaz.
    public void doLayout() {
        if (getWidth() != sonGenislik || getHeight() != sonYukseklik) {
            sonGenislik = getWidth();
            sonYukseklik = getHeight();
            yerlestir();
        }
    }

    // Alt sınıflar kartlarını burada yerleştirir
    protected void yerlestir() {
    }

    // Yerleşimde kullanılacak genişlik
    protected int genislik() {
        return Math.max(getWidth(), EN_AZ_GENISLIK);
    }

    // İçeriğin ihtiyaç duyduğu yükseklik; pencere bundan kısaysa dikey kaydırma çubuğu çıkar
    protected void yukseklikAyarla(int yukseklik) {
        if (getPreferredSize().height != yukseklik) {
            setPreferredSize(new Dimension(EN_AZ_GENISLIK, yukseklik));
            revalidate();
        }
    }

    // Bileşenin, içinde bulunduğu kart büyüyüp küçülünce ne yapacağını belirler. Harfler birlikte yazılabilir ("GU"):
    // G: genişler, S: sağ kenara bağlı kalır, O: yeri ve genişliği kartla orantılı değişir,
    // U: boyu uzar, A: alt kenara bağlı kalır.
    // setBounds'tan SONRA çağrılmalıdır; bileşenin ilk yeri burada saklanır.
    public static void kural(JComponent bilesen, String harfler) {
        bilesen.putClientProperty("kural", harfler);
        bilesen.putClientProperty("ilkYer", bilesen.getBounds());
    }

    // Formlarda kısa yol: karttaki bütün bileşenler orantılı genişler
    public static void hepsiOrantili(JPanel kart) {
        for (Component c : kart.getComponents()) {
            kural((JComponent) c, "O");
        }
    }

    // Kartı yerleştirir ve içindeki kurallı bileşenleri yeni boyuta uydurur.
    // Fark, kartın Tasarim.kart() ile oluşturulduğu ilk boyuta göre hesaplanır.
    public static void boyutla(JPanel kart, int x, int y, int genislik, int yukseklik) {
        kart.setBounds(x, y, genislik, yukseklik);
        Dimension ilk = ilkBoyut(kart);
        int genislikFarki = genislik - ilk.width;
        int yukseklikFarki = yukseklik - ilk.height;
        double oran = (genislik - 40.0) / (ilk.width - 40.0);     // Kartın iki yanında 20'şer piksel boşluk vardır

        for (Component c : kart.getComponents()) {
            JComponent b = (JComponent) c;
            String harfler = (String) b.getClientProperty("kural");
            if (harfler == null) {
                continue;                                          // Kuralı olmayan bileşen yerinde kalır
            }
            Rectangle yer = new Rectangle((Rectangle) b.getClientProperty("ilkYer"));
            if (harfler.contains("G")) {
                yer.width += genislikFarki;
            }
            if (harfler.contains("S")) {
                yer.x += genislikFarki;
            }
            if (harfler.contains("O")) {
                yer.x = 20 + (int) ((yer.x - 20) * oran);
                yer.width = (int) (yer.width * oran);
            }
            if (harfler.contains("U")) {
                yer.height += yukseklikFarki;
            }
            if (harfler.contains("A")) {
                yer.y += yukseklikFarki;
            }
            b.setBounds(yer);
        }
    }

    protected static Dimension ilkBoyut(JPanel kart) {
        return (Dimension) kart.getClientProperty("ilkBoyut");
    }

    // Solda form, sağda tablo olan ekranların yerleşimi. Yer yetmezse tablo formun altına iner.
    // formEnAz ve listeEnAz: kartların yan yana durabilmesi için gereken en küçük genişlikler
    protected void formVeListe(JPanel form, JPanel liste, int y, int formEnAz, int listeEnAz) {
        int ic = genislik() - 2 * DIS_BOSLUK;
        int formBoyu = ilkBoyut(form).height;
        int listeBoyu = ilkBoyut(liste).height;
        if (ic - ARA >= formEnAz + listeEnAz) {
            int formGenislik = Math.min(ilkBoyut(form).width, ic - ARA - listeEnAz);
            int listeGenislik = ic - ARA - formGenislik;
            // Tablo, pencerede boş kalan yüksekliği de doldurur
            listeBoyu = Math.max(listeBoyu, getHeight() - y - 20);
            boyutla(form, DIS_BOSLUK, y, formGenislik, formBoyu);
            boyutla(liste, DIS_BOSLUK + formGenislik + ARA, y, listeGenislik, listeBoyu);
            yukseklikAyarla(y + Math.max(formBoyu, ilkBoyut(liste).height) + 20);
        } else {
            boyutla(form, DIS_BOSLUK, y, ic, formBoyu);
            boyutla(liste, DIS_BOSLUK, y + formBoyu + ARA, ic, listeBoyu);
            yukseklikAyarla(y + formBoyu + ARA + listeBoyu + 20);
        }
    }
}
