import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Window;
import java.io.File;

// Tasarim: Renkleri, yazı tiplerini ve sık kullanılan bileşenleri tek yerde toplar.
// Her ekranda aynı renk kodlarını tekrar yazmamak için bu sınıfın static alan ve metotlarını kullanırız.
public class Tasarim {
    // Her renk iki değerlidir: ilki açık, ikincisi koyu temada kullanılır (bkz. Tema.Renk).
    // Yazı renkleri iki temada da zemin üstünde en az 4,5:1 kontrast verecek şekilde seçilmiştir (WCAG AA).

    // Marka renk paletinden (logo) alınan renkler
    public static final Color ANA_MAVI = renk("2862DD", "2F6BE4");     // Dolgu: birincil buton, seçili gün, rozet (üstünde beyaz yazı)
    public static final Color MAVI_YAZI = renk("2862DD", "8AB6FF");    // Yazı ve ince çizgi: bağlantı, seçili menü, odak halkası
    public static final Color ORTA_MAVI = renk("2884DD", "2884DD");    // Ana orta mavi: kenarlıklar
    public static final Color TURKUAZ = renk("2DC4E9", "2DC4E9");      // Giriş ekranındaki slogan
    public static final Color CELIK_MAVI = renk("1C6BB8", "9CC9F5");   // Görev numarası rozetleri

    // Çalışma alanı renkleri
    public static final Color ARKA_PLAN = renk("F6F8FB", "0F1621");
    public static final Color KART = renk("FFFFFF", "18212F");
    public static final Color KENAR = renk("E0E5ED", "323F54");
    public static final Color YAZI = renk("1F2937", "E6EBF2");
    public static final Color SOLUK_YAZI = renk("5B6472", "A3AFC0");
    public static final Color PASIF_YAZI = renk("8A93A1", "76839A");   // Basılamayan butonun yazısı
    public static final Color SECILI_ARKA = renk("EAF1FE", "1E3353");
    public static final Color GUN_ARKA = renk("F8F9FB", "1D2736");
    public static final Color UZERINDE = renk("F1F4F9", "263349");     // Fare üzerindeyken buton zemini
    public static final Color TUTAMAK = renk("C0C8D4", "4A5A74");      // Kaydırma çubuğunun tutamağı
    public static final Color ANAHTAR_KAPALI = renk("8792A3", "8792A3");

    // Durum renkleri (yalnızca anlamına uygun yerde kullanılır)
    public static final Color KIRMIZI = renk("C42B2B", "FF9C9C");
    public static final Color KIRMIZI_DOLGU = renk("C42B2B", "C42B2B"); // Üstünde beyaz sayı yazan rozetler
    public static final Color KIRMIZI_ACIK = renk("FDECEC", "432126");
    public static final Color YESIL = renk("198050", "63D69D");
    public static final Color YESIL_ACIK = renk("E6F6EE", "153527");
    public static final Color TURUNCU = renk("955A06", "F4B860");
    // Grafik renkleri logodan alındı (mavi ve turkuaz). İki temada ve renk körlüğünde ayırt edildiği ölçüldü.
    public static final Color GRAFIK_1 = renk("2862DD", "2F6BE4");
    public static final Color GRAFIK_2 = renk("17A9D6", "27ADD3");
    public static final Color GRAFIK_3 = renk("1E3F86", "BFD3FC");     // Logonun laciverti; koyu zeminde açığı
    public static final Color GRAFIK_4 = renk("B4BFCE", "66758C");     // "Diğerleri" dilimi
    public static final Color TURUNCU_ACIK = renk("FEF3E0", "3B2D14");

    // "2862DD" gibi iki renk kodundan temaya göre değişen renk üretir
    public static Color renk(String acik, String koyu) {
        return new Tema.Renk(new Color(Integer.parseInt(acik, 16)), new Color(Integer.parseInt(koyu, 16)));
    }

    // Yazı tipleri
    public static final Font YAZI_TIPI = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font KALIN = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font KUCUK = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font KUCUK_KALIN = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font KART_BASLIK = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font SAYFA_BASLIK = new Font("Georgia", Font.PLAIN, 24);
    public static final Font ORTA_SAYI = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font BUYUK_SAYI = new Font("Segoe UI", Font.BOLD, 28);

    // Etiket oluşturur
    public static JLabel etiket(String metin, Font font, Color renk) {
        JLabel lbl = new JLabel(metin);
        lbl.setFont(font);
        lbl.setForeground(renk);
        return lbl;
    }

    // Buton oluşturur. birincil = mavi dolgulu ana buton, değilse beyaz kenarlıklı buton
    public static YuvarlakButon buton(String metin, boolean birincil) {
        if (birincil) {
            return new YuvarlakButon(metin, ANA_MAVI, null, Color.WHITE);
        }
        return new YuvarlakButon(metin, KART, KENAR, YAZI);
    }

    // Beyaz kart (yuvarlak köşe + hafif gölge) oluşturup konumunu ayarlar
    public static YuvarlakPanel kart(int x, int y, int genislik, int yukseklik) {
        YuvarlakPanel kart = new YuvarlakPanel(KART, KENAR, 16, true);
        kart.setBounds(x, y, genislik, yukseklik);
        kart.putClientProperty("ilkBoyut", new Dimension(genislik, yukseklik));   // EsnekEkran.boyutla() farkı buna göre hesaplar
        return kart;
    }

    // Küçük renkli rozet (örnek: "Duruşma", "Alarm", "Onay Bekliyor"). Genişlik yazıya göre hesaplanır.
    public static YuvarlakPanel rozet(String metin, Color arka, Color yazi) {
        JLabel lbl = etiket(metin, KUCUK_KALIN, yazi);
        FontMetrics fm = lbl.getFontMetrics(KUCUK_KALIN);
        int genislik = fm.stringWidth(metin) + 16;
        YuvarlakPanel rozet = new YuvarlakPanel(arka, null, 10, false);
        rozet.setSize(genislik, 22);
        lbl.setBounds(8, 2, genislik - 16, 18);
        rozet.add(lbl);
        return rozet;
    }

    // Metin kutusu
    public static JTextField metinKutusu() {
        JTextField txt = new JTextField();
        alanSusle(txt);
        return txt;
    }

    // Boşken içinde soluk ipucu yazısı gösteren metin kutusu
    public static JTextField metinKutusu(final String ipucu) {
        JTextField txt = new JTextField() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                ipucuCiz(this, g, ipucu);
            }
        };
        alanSusle(txt);
        txt.getAccessibleContext().setAccessibleName(ipucu);
        return txt;
    }

    // Boşken içinde soluk ipucu yazısı gösteren çok satırlı alan
    public static JTextArea metinAlani(final String ipucu) {
        JTextArea txt = new JTextArea() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                ipucuCiz(this, g, ipucu);
            }
        };
        metinAlaniSusle(txt);
        txt.getAccessibleContext().setAccessibleName(ipucu);
        return txt;
    }

    // Alan boşsa ipucunu yazının başlayacağı yere çizer
    private static void ipucuCiz(JTextComponent alan, Graphics g, String ipucu) {
        if (alan.getDocument().getLength() > 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(alan.getFont());
        g2.setColor(SOLUK_YAZI);
        FontMetrics fm = g2.getFontMetrics();
        int y = (alan instanceof JTextField) ? (alan.getHeight() - fm.getHeight()) / 2 : alan.getInsets().top;
        g2.drawString(ipucu, alan.getInsets().left, y + fm.getAscent());
        g2.dispose();
    }

    // Şifre kutusu
    public static JPasswordField sifreKutusu() {
        JPasswordField txt = new JPasswordField();
        alanSusle(txt);
        return txt;
    }

    // Metin kutularına ortak yazı tipi ve kenarlık verir
    private static void alanSusle(JComponent alan) {
        alan.setFont(YAZI_TIPI);
        alan.setForeground(YAZI);
        alan.setBackground(KART);
        ((JTextComponent) alan).setCaretColor(YAZI);
        alan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(KENAR, 1, true), new EmptyBorder(4, 10, 4, 10)));
    }

    // Çok satırlı metin alanı
    public static JTextArea metinAlani() {
        JTextArea txt = new JTextArea();
        metinAlaniSusle(txt);
        return txt;
    }

    private static void metinAlaniSusle(JTextArea txt) {
        txt.setFont(YAZI_TIPI);
        txt.setForeground(YAZI);
        txt.setBackground(KART);
        txt.setCaretColor(YAZI);
        txt.setLineWrap(true);          // Satır sonunda kelimeyi alt satıra al
        txt.setWrapStyleWord(true);
        txt.setBorder(new EmptyBorder(6, 10, 6, 10));
    }

    // Açılır seçim kutusu
    public static JComboBox<String> secimKutusu(String[] secenekler) {
        JComboBox<String> cmb = new JComboBox<>(secenekler);
        cmb.setFont(YAZI_TIPI);
        cmb.setBackground(KART);
        return cmb;
    }

    // Bileşeni kaydırma paneline koyar
    public static JScrollPane kaydir(Component icerik) {
        JScrollPane kaydirma = new JScrollPane(icerik);
        kaydirma.setBorder(BorderFactory.createLineBorder(KENAR, 1, true));
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        kaydirma.getViewport().setBackground(KART);
        return kaydirma;
    }

    // Tabloyu kurumsal görünüme getirir ve hücrelerin elle düzenlenmesini kapatır
    public static void tabloyuSusle(JTable tablo) {
        tablo.setFont(YAZI_TIPI);
        tablo.setRowHeight(30);
        tablo.setGridColor(KENAR);
        tablo.setBackground(KART);
        tablo.setForeground(YAZI);
        tablo.setSelectionBackground(SECILI_ARKA);
        tablo.setSelectionForeground(YAZI);
        tablo.setFillsViewportHeight(true);
        tablo.setDefaultEditor(Object.class, null);   // Hücreye çift tıklayınca düzenleme açılmasın
        tablo.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object deger, boolean secili, boolean odakta, int satir, int sutun) {
                super.getTableCellRendererComponent(t, deger, secili, false, satir, sutun);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));      // Yazı hücre çizgisine yapışmasın
                return this;
            }
        });
        tablo.getTableHeader().setFont(KUCUK_KALIN);
        tablo.getTableHeader().setBackground(GUN_ARKA);
        tablo.getTableHeader().setForeground(SOLUK_YAZI);
        tablo.getTableHeader().setReorderingAllowed(false);
    }

    // Logoyu verilen yüksekliğe ölçekleyerek yükler. Dosya yoksa null döner (program çökmez).
    public static ImageIcon logo(int yukseklik) {
        File dosya = new File("icon.png");
        if (!dosya.exists()) {
            return null;
        }
        ImageIcon orijinal = new ImageIcon(dosya.getPath());
        int genislik = orijinal.getIconWidth() * yukseklik / orijinal.getIconHeight(); // En-boy oranını koru
        return new ImageIcon(orijinal.getImage().getScaledInstance(genislik, yukseklik, Image.SCALE_SMOOTH));
    }

    // Verilen bileşenin içinde bulunduğu program penceresini bulur. Mesaj ve seçim pencereleri buna göre ortalanır.
    // Ekran paneline göre ortalansaydı, uzun listelerde panel ekrandan taştığı için pencere dışarıda açılırdı.
    // Bileşen verilmezse (null) o an açık olan program penceresi kullanılır.
    public static Window pencere(Component bilesen) {
        if (bilesen instanceof Window) {
            return (Window) bilesen;
        }
        if (bilesen != null) {
            return SwingUtilities.getWindowAncestor(bilesen);
        }
        for (Window w : Window.getWindows()) {
            if (w instanceof JFrame && w.isShowing()) {
                return w;
            }
        }
        return null;
    }

    // Kısa yollar: hata, bilgi ve onay pencereleri
    public static void hata(Component sahip, String mesaj) {
        JOptionPane.showMessageDialog(pencere(sahip), mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }

    public static void uyari(Component sahip, String mesaj) {
        JOptionPane.showMessageDialog(pencere(sahip), mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    public static void bilgi(Component sahip, String mesaj) {
        JOptionPane.showMessageDialog(pencere(sahip), mesaj, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean onay(Component sahip, String mesaj) {
        int cevap = JOptionPane.showConfirmDialog(pencere(sahip), mesaj, "Onay", JOptionPane.YES_NO_OPTION);
        return cevap == JOptionPane.YES_OPTION;
    }
}
