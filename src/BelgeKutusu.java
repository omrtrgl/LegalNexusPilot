import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;

// BelgeKutusu: Kayıt formunda dosya eklenen alan (örnek: müvekkilin vekâletnamesi). Yan yana üç buton: yükle, aç, sil.
// Dosya türü sınırı yoktur. Seçilen dosya hemen kopyalanmaz; yalnızca yolu tutulur. Kopyalama ve eskisini silme işi,
// form "Kaydet" ile kapanınca yapılır. Böylece "Vazgeç" denirse hiçbir dosya değişmez.
public class BelgeKutusu extends JPanel {
    private String baslik;                   // Alanın adı, örnek "Vekâletname Dosyası"
    private JLabel lblAd;                    // Üstteki etiket; dosya seçilince yanında adı da yazar
    private String yol;                      // "belgeler/..." (kayıtlı dosya), tam dosya yolu (yeni seçilen) veya ""
    private YuvarlakButon btnYukle;
    private YuvarlakButon btnAc;
    private YuvarlakButon btnSil;

    // butonAdlari: "Vekâlet Yükle|Vekâleti Aç|Vekâleti Sil"
    public BelgeKutusu(String baslik, String butonAdlari, JLabel lblAd, String yol) {
        this.baslik = baslik;
        this.lblAd = lblAd;
        setLayout(null);
        setOpaque(false);
        String[] adlar = butonAdlari.split("\\|");
        btnYukle = Tasarim.buton(adlar[0], false);
        btnYukle.setToolTipText("PDF, TIF, Word, Excel, resim... her dosya türü eklenebilir (en çok 100 MB)");
        btnAc = Tasarim.buton(adlar[1], false);
        btnAc.setToolTipText("Dosyayı bilgisayarınızdaki programla açar");
        btnSil = new YuvarlakButon(adlar[2], Tasarim.KART, Tasarim.KENAR, Tasarim.KIRMIZI);
        btnSil.setToolTipText("Dosyayı kayıttan çıkarır; \"Kaydet\" deyince silinir");
        add(btnYukle);
        add(btnAc);
        add(btnSil);
        btnYukle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yukle();
            }
        });
        btnAc.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ac(BelgeKutusu.this, BelgeKutusu.this.yol);
            }
        });
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (Tasarim.onay(BelgeKutusu.this, dosyaAdi(BelgeKutusu.this.yol) + " kayıttan çıkarılsın mı?\n"
                        + "Dosya, formda \"Kaydet\" deyince silinir.")) {
                    setYol("");
                }
            }
        });
        setYol(yol);
    }

    public String getYol() { return yol; }

    // Yeni dosyayı gösterir; dosya yokken "Aç" ve "Sil" basılamaz
    public void setYol(String yol) {
        this.yol = yol;
        String ad = dosyaAdi(yol);
        lblAd.setText(baslik + ": " + (ad.isEmpty() ? "yüklenmedi" : ad));
        lblAd.setToolTipText(ad.isEmpty() ? null : ad);
        btnAc.setEnabled(!ad.isEmpty());
        btnSil.setEnabled(!ad.isEmpty());
    }

    private void yukle() {
        File f = dosyaSec(this);
        if (f != null) {
            setYol(f.getAbsolutePath());
        }
    }

    // Üç buton alanı eşit böler
    public void doLayout() {
        int en = (getWidth() - 16) / 3;
        btnYukle.setBounds(0, 0, en, getHeight());
        btnAc.setBounds(en + 8, 0, en, getHeight());
        btnSil.setBounds(2 * (en + 8), 0, en, getHeight());
    }

    // ---------------- Müvekkiller ekranının da kullandığı ortak işler ----------------

    // Her türden bir dosya seçtirir. Vazgeçilirse veya dosya uygun değilse null döner.
    public static File dosyaSec(Component sahip) {
        JFileChooser secici = new JFileChooser();
        if (secici.showOpenDialog(Tasarim.pencere(sahip)) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        String hata = Veri.ekKontrol(secici.getSelectedFile());
        if (!hata.isEmpty()) {
            Tasarim.uyari(sahip, hata);
            return null;
        }
        return secici.getSelectedFile();
    }

    // Yolun gösterdiği dosya: "belgeler/..." veri klasöründedir, diğerleri bilgisayardaki asıl yeridir
    public static File dosya(String yol) {
        return yol.startsWith("belgeler/") ? Veri.dosya(yol).toFile() : new File(yol);
    }

    public static String dosyaAdi(String yol) {
        return yol.startsWith("belgeler/") ? Veri.ekAdi(yol) : new File(yol).getName();
    }

    // Dosyayı bilgisayarın varsayılan programıyla açar. Program gibi çalışabilen türlerde önce uyarır.
    public static void ac(Component sahip, String yol) {
        String ad = dosyaAdi(yol);
        if (Veri.calistirilabilirMi(ad) && !Tasarim.onay(sahip, ad + " açılınca bilgisayarınızda program gibi çalışabilir.\n"
                + "Kaynağına güveniyorsanız açın. Açılsın mı?")) {
            return;
        }
        try {
            if (!dosya(yol).isFile()) {
                Tasarim.hata(sahip, "Dosya yerinde bulunamadı: " + ad);
                return;
            }
            Desktop.getDesktop().open(dosya(yol));
        } catch (Exception e) {
            Tasarim.hata(sahip, "Dosya açılamadı: " + e.getMessage() + "\nBu türü açan bir program kurulu olmayabilir.");
        }
    }
}
