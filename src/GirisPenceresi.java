import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

// GirisPenceresi: Kullanıcı girişi ekranı.
// Hiç kullanıcı yoksa (ilk çalıştırma) Kurucu Avukat hesabı oluşturma formu gösterilir.
public class GirisPenceresi extends JFrame {
    private JTextField txtAdSoyad;
    private JTextField txtKullaniciAdi;
    private JPasswordField txtSifre;
    private JPasswordField txtSifreTekrar;
    private YuvarlakButon btnGiris;
    private JLabel lblDurum;
    private boolean ilkKurulum;
    private JPanel marka;             // Soldaki mavi alan
    private JPanel markaIci;
    private JPanel form;
    private int formYuksekligi;
    private int hataliDeneme = 0;   // Art arda yanlış şifre sayısı

    public GirisPenceresi() {
        setTitle("LegalNexusPilot - Giriş");
        setSize(940, 580);
        setMinimumSize(new Dimension(780, 580));
        setLocationRelativeTo(null);
        // Pencere kapatılınca program hemen bitmez; önce otomatik yedek alınır
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                YedekEkrani.programiKapat(GirisPenceresi.this);
            }
        });
        if (Tasarim.logo(64) != null) {
            setIconImage(Tasarim.logo(64).getImage());
        }
        // Pencerenin içi yeniden yerleşirken (açılışta ve boyut değişince) yerlestir() çağrılır
        setContentPane(new JPanel(null) {
            public void doLayout() {
                if (form != null) {
                    yerlestir();
                }
            }
        });
        getContentPane().setBackground(Tasarim.KART);

        ilkKurulum = Veri.kullanicilar.isEmpty();

        // ---- Sol taraf: marka paneli (Java2D ile mavi-turkuaz renk geçişi) ----
        marka = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, new Color(12, 27, 61), getWidth(), getHeight(), new Color(28, 107, 184)));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        marka.setLayout(null);
        add(marka);
        markaIci = new JPanel(null);       // Logo ve yazılar; mavi alanın ortasında durur
        markaIci.setOpaque(false);
        marka.add(markaIci);

        if (Tasarim.logo(140) != null) {
            JLabel lblLogo = new JLabel(Tasarim.logo(140));
            lblLogo.setBounds(20, 0, 340, 150);
            markaIci.add(lblLogo);
        }
        JLabel lblMarka = Tasarim.etiket("LegalNexusPilot", new Font("Segoe UI", Font.BOLD, 30), Color.WHITE);
        lblMarka.setHorizontalAlignment(JLabel.CENTER);
        lblMarka.setBounds(0, 170, 380, 40);
        markaIci.add(lblMarka);
        JLabel lblSlogan = Tasarim.etiket("Hukuk + Bütünleşik Yönetim + Akıllı Rehberlik", Tasarim.KALIN, Tasarim.TURKUAZ);
        lblSlogan.setHorizontalAlignment(JLabel.CENTER);
        lblSlogan.setBounds(0, 215, 380, 24);
        markaIci.add(lblSlogan);
        JLabel lblMisyon = Tasarim.etiket("<html><div style='text-align:center'>Hukuki ve kurumsal süreçleri akıllı "
                + "teknolojilerle bütünleştirerek güvenli, verimli ve sürdürülebilir bir yönetim deneyimi sunmak."
                + "</div></html>", Tasarim.YAZI_TIPI, new Color(210, 225, 245));
        lblMisyon.setBounds(30, 250, 320, 110);
        markaIci.add(lblMisyon);

        // ---- Sağ taraf: form ----
        form = new JPanel(null);
        form.setOpaque(false);
        int x = 0;
        int y = 0;
        JLabel lblBaslik = Tasarim.etiket(ilkKurulum ? "İlk Kurulum" : "Giriş Yap", Tasarim.SAYFA_BASLIK, Tasarim.YAZI);
        lblBaslik.setBounds(x, y, 400, 36);
        form.add(lblBaslik);
        JLabel lblAlt = Tasarim.etiket(ilkKurulum ? "Kurucu Avukat (yönetici) hesabını oluşturun."
                : "Büro hesabınızla oturum açın.", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
        lblAlt.setBounds(x, y + 38, 400, 22);
        form.add(lblAlt);
        y += 80;

        if (ilkKurulum) {
            txtAdSoyad = Tasarim.metinKutusu();
            y = alanEkle("Ad Soyad", txtAdSoyad, x, y);
        }
        txtKullaniciAdi = Tasarim.metinKutusu();
        y = alanEkle("Kullanıcı adı", txtKullaniciAdi, x, y);
        txtSifre = Tasarim.sifreKutusu();
        y = alanEkle("Şifre", txtSifre, x, y);
        if (ilkKurulum) {
            txtSifreTekrar = Tasarim.sifreKutusu();
            y = alanEkle("Şifre (tekrar)", txtSifreTekrar, x, y);
        }

        btnGiris = Tasarim.buton(ilkKurulum ? "Kurucu Avukat Hesabını Oluştur" : "Giriş Yap", true);
        btnGiris.setBounds(x, y + 6, 400, 40);
        form.add(btnGiris);
        getRootPane().setDefaultButton(btnGiris);   // Enter tuşu butona basar

        lblDurum = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.KIRMIZI);
        lblDurum.setBounds(x, y + 52, 400, 40);
        form.add(lblDurum);

        formYuksekligi = y + 92;
        add(form);

        // Buton olayı: ilk kurulumda hesap oluştur, değilse giriş yap
        btnGiris.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (ilkKurulum) {
                    kurucuOlustur();
                } else {
                    girisYap();
                }
            }
        });

        // Kullanıcı dosyası bozuksa hiçbir işlem yaptırma (yeni kurulum eski verinin üzerine yazmasın)
        if (Veri.hataliDosyalar.contains("kullanicilar.dat")) {
            btnGiris.setEnabled(false);
            lblDurum.setText("<html>kullanicilar.dat okunamadı. Dosyayı kontrol edin; veri korunması için giriş kapatıldı.</html>");
        }
    }

    // Soldaki mavi alanı ve sağdaki formu pencerenin boyutuna göre yerleştirir, ikisini de kendi alanında ortalar
    private void yerlestir() {
        int w = getContentPane().getWidth();
        int h = getContentPane().getHeight();
        int markaGenislik = Math.max(340, Math.min(w * 45 / 100, w - 440));
        marka.setBounds(0, 0, markaGenislik, h);
        markaIci.setBounds((markaGenislik - 380) / 2, Math.max(0, (h - 360) / 2), 380, 360);
        form.setBounds(markaGenislik + (w - markaGenislik - 400) / 2, Math.max(0, (h - formYuksekligi) / 2), 400, formYuksekligi);
    }

    // Etiket + alanı alt alta ekler, bir sonraki satırın y değerini döndürür
    private int alanEkle(String etiketMetni, JTextField alan, int x, int y) {
        JLabel lbl = Tasarim.etiket(etiketMetni, Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        lbl.setBounds(x, y, 400, 18);
        form.add(lbl);
        alan.setBounds(x, y + 20, 400, 36);
        form.add(alan);
        return y + 66;
    }

    // Giriş kontrolü
    private void girisYap() {
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());
        if (kullaniciAdi.isEmpty() || sifre.isEmpty()) {
            lblDurum.setText("Kullanıcı adı ve şifre boş bırakılamaz.");
            return;
        }
        Kullanici k = Veri.girisYap(kullaniciAdi, sifre);
        if (k == null) {
            hataliDeneme++;
            Veri.denetimEkle("Hatalı giriş denemesi", kullaniciAdi);
            txtSifre.setText("");
            txtSifre.requestFocus();
            lblDurum.setText("Kullanıcı adı veya şifre hatalı ya da hesap pasif. (" + hataliDeneme + "/5)");
            // 5 hatalı denemeden sonra giriş 30 saniye kilitlenir (kaba kuvvet denemesine karşı)
            if (hataliDeneme >= 5) {
                kilitle();
            }
            return;
        }
        Veri.aktifKullanici = k;
        Veri.denetimEkle("Giriş", k.getRol());
        new AnaPencere().setVisible(true);
        dispose();
    }

    // Giriş butonunu 30 saniye devre dışı bırakır
    private void kilitle() {
        btnGiris.setEnabled(false);
        lblDurum.setText("Çok fazla hatalı deneme. 30 saniye bekleyin.");
        Timer zamanlayici = new Timer(30000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                hataliDeneme = 0;
                btnGiris.setEnabled(true);
                lblDurum.setText("");
            }
        });
        zamanlayici.setRepeats(false);   // Yalnızca bir kez çalışsın
        zamanlayici.start();
    }

    // İlk kurulumda Kurucu Avukat hesabını oluşturur
    private void kurucuOlustur() {
        String adSoyad = txtAdSoyad.getText().trim();
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());
        String tekrar = new String(txtSifreTekrar.getPassword());

        String hata = YetkiEkrani.kullaniciBilgisiKontrol(adSoyad, kullaniciAdi, sifre, true);
        if (hata.isEmpty() && !sifre.equals(tekrar)) {
            hata = "Şifreler aynı değil.";
        }
        if (!hata.isEmpty()) {
            lblDurum.setText(hata);
            return;
        }
        Kullanici k = new Kullanici(Veri.yeniId(), adSoyad, "", "", kullaniciAdi, "", "Kurucu Avukat", "", true);
        k.sifreBelirle(sifre);
        Veri.kullanicilar.add(k);
        if (!Veri.kullanicilariKaydet()) {
            Veri.kullanicilar.remove(k);
            return;
        }
        Veri.aktifKullanici = k;
        Veri.denetimEkle("İlk kurulum", "Kurucu Avukat hesabı oluşturuldu");
        new AnaPencere().setVisible(true);
        dispose();
    }
}
