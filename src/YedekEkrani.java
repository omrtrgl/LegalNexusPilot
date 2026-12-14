import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JWindow;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

// YedekEkrani: Yedekleri listeler; yedek alma, geri yükleme, silme ve ikinci klasör seçimi buradan yapılır.
// Program kapatılırken alınan otomatik yedek de bu sınıftaki programiKapat() metodundadır.
public class YedekEkrani extends EsnekEkran {
    private AnaPencere ana;
    private YuvarlakPanel kart;
    private DefaultTableModel model;
    private JTable tablo;
    private JLabel lblIkinci;
    private JLabel lblSayi;
    private YuvarlakButon btnKaldir;
    private ArrayList<File> yedekler = new ArrayList<>();      // Tablodaki satırlarla aynı sırada

    public YedekEkrani(AnaPencere ana) {
        this.ana = ana;
        kart = Tasarim.kart(24, 20, 1160, 720);
        JLabel lblBaslik = Tasarim.etiket("Yedekler", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblBaslik.setBounds(20, 18, 300, 24);
        kart.add(lblBaslik);
        JLabel lblBilgi = Tasarim.etiket("Program kapanırken otomatik yedek alınır; son " + Yedek.EN_COK_OTOMATIK
                + " otomatik yedek saklanır.", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblBilgi.setBounds(20, 44, 700, 18);
        kart.add(lblBilgi);

        YuvarlakButon btnAl = dugme("Yedek Al", true, 20, 100);
        btnAl.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yedekAl();
            }
        });
        YuvarlakButon btnGeri = dugme("Geri Yükle", false, 128, 110);
        btnGeri.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (tablo.getSelectedRowCount() != 1) {
                    Tasarim.uyari(YedekEkrani.this, "Tablodan tek bir yedek seçin.");
                } else {
                    geriYukle(yedekler.get(tablo.getSelectedRow()));
                }
            }
        });
        YuvarlakButon btnDosya = dugme("Dosyadan Geri Yükle", false, 246, 170);
        btnDosya.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                dosyadanGeriYukle();
            }
        });
        YuvarlakButon btnKlasor = dugme("Klasörü Aç", false, 424, 110);
        btnKlasor.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                klasoruAc();
            }
        });

        if (Veri.aktifKullanici.kurucuMu()) {                  // Tam yetkili kişi yedek silemez, butonu da görmez
            YuvarlakButon btnSil = dugme("Sil", false, 542, 80);
            btnSil.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    sil();
                }
            });
        }

        lblIkinci = Tasarim.etiket("", Tasarim.YAZI_TIPI, Tasarim.YAZI);
        lblIkinci.setBounds(20, 124, 840, 34);
        kart.add(lblIkinci);
        YuvarlakButon btnIkinci = dugme("İkinci Klasör Seç", false, 990, 150);
        btnIkinci.setLocation(990, 124);
        btnIkinci.setToolTipText("Her yedeğin bir kopyası bu klasöre de yazılır. Başka bir disk veya USB bellek seçin.");
        btnIkinci.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ikinciKlasorSec();
            }
        });
        btnKaldir = dugme("Kaldır", false, 902, 80);
        btnKaldir.setLocation(902, 124);
        btnKaldir.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ikinciKlasorYaz("");
            }
        });

        model = new DefaultTableModel(new String[] { "Tarih", "Tür", "Boyut", "Dosya" }, 0) {
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
        tablo = new JTable(model);
        Tasarim.tabloyuSusle(tablo);
        tablo.getColumnModel().getColumn(0).setPreferredWidth(160);
        tablo.getColumnModel().getColumn(1).setPreferredWidth(180);
        tablo.getColumnModel().getColumn(2).setPreferredWidth(100);
        tablo.getColumnModel().getColumn(3).setPreferredWidth(560);
        JScrollPane kaydirma = Tasarim.kaydir(tablo);
        kaydirma.setBounds(20, 172, 1120, 506);
        kart.add(kaydirma);
        lblSayi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblSayi.setBounds(20, 686, 1120, 20);
        kart.add(lblSayi);

        kural(lblIkinci, "G");
        kural(btnIkinci, "S");
        kural(btnKaldir, "S");
        kural(kaydirma, "GU");
        kural(lblSayi, "GA");
        add(kart);
        doldur();
    }

    private YuvarlakButon dugme(String metin, boolean birincil, int x, int genislik) {
        YuvarlakButon b = Tasarim.buton(metin, birincil);
        b.setBounds(x, 76, genislik, 34);
        kart.add(b);
        return b;
    }

    // Tek kart bütün ekranı doldurur
    protected void yerlestir() {
        boyutla(kart, DIS_BOSLUK, 20, genislik() - 2 * DIS_BOSLUK, Math.max(480, getHeight() - 40));
        yukseklikAyarla(520);
    }

    // Yedekleri tabloya yazar; yedek sayısını ve ikinci klasörü gösterir.
    private void doldur() {
        yedekler = Yedek.liste(Yedek.klasor);
        model.setRowCount(0);
        for (File f : yedekler) {
            String tur = Yedek.turu(f);
            if (tur.equals(Yedek.GERI_YUKLEME_ONCESI)) {
                tur = "Geri yükleme öncesi";
            }
            model.addRow(new Object[] { Yedek.zamani(f), tur, boyut(f.length()), f.getName() });
        }
        lblSayi.setText(yedekler.size() + " yedek  ·  " + new File(Yedek.klasor).getAbsolutePath());
        String ikinci = Yedek.ikinciKlasor();
        btnKaldir.setVisible(!ikinci.isEmpty());
        if (ikinci.isEmpty()) {
            lblIkinci.setText("İkinci klasör: seçilmedi");
        } else {
            lblIkinci.setText("İkinci klasör: " + ikinci + (new File(ikinci).isDirectory() ? "" : "  (şu an bulunamıyor)"));
        }
        lblIkinci.setToolTipText(ikinci.isEmpty() ? null : ikinci);
    }

    private static String boyut(long bayt) {
        return bayt < 1024 * 1024 ? (bayt / 1024 + 1) + " KB" : String.format(Locale.forLanguageTag("tr"), "%.1f MB", bayt / 1024.0 / 1024.0);
    }

    // ---------------- İşlemler ----------------
    private void yedekAl() {
        Veri.denetimEkle("Yedek alındı", "");           // Önce yazılır ki bu satır da yedeğin içinde olsun
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        String sorun = Yedek.alVeKopyala(Yedek.ELLE);
        setCursor(Cursor.getDefaultCursor());
        doldur();
        if (sorun.isEmpty()) {
            Tasarim.bilgi(this, "Yedek alındı:\n" + yedekler.get(0).getName());
        } else {
            Tasarim.hata(this, sorun);
        }
    }

    // Seçilen yedekleri siler (Ctrl veya Shift ile birden çok satır seçilebilir)
    private void sil() {
        ArrayList<File> secilen = new ArrayList<>();
        for (int satir : tablo.getSelectedRows()) {
            secilen.add(yedekler.get(satir));
        }
        if (secilen.isEmpty()) {
            Tasarim.uyari(this, "Önce tablodan silinecek yedeği seçin.");
            return;
        }
        String ad = secilen.size() == 1 ? Yedek.zamani(secilen.get(0)) + " tarihli yedek" : secilen.size() + " yedek";
        if (!Tasarim.onay(this, ad + " silinsin mi? Bu işlem geri alınamaz."
                + (Yedek.ikinciKlasor().isEmpty() ? "" : "\nİkinci klasördeki kopyası silinmez."))) {
            return;
        }
        String sorunlar = "";
        for (File f : secilen) {
            String sorun = Yedek.sil(f);
            if (sorun.isEmpty()) {
                Veri.denetimEkle("Yedek silindi", f.getName());
            } else {
                sorunlar += sorun + "\n";
            }
        }
        doldur();
        if (!sorunlar.isEmpty()) {
            Tasarim.hata(this, sorunlar.trim());
        }
    }

    private void dosyadanGeriYukle() {
        String ikinci = Yedek.ikinciKlasor();
        JFileChooser secici = new JFileChooser(new File(ikinci).isDirectory() ? ikinci : Yedek.klasor);
        secici.setFileFilter(new FileNameExtensionFilter("Yedek dosyası (*.zip)", "zip"));
        if (secici.showOpenDialog(Tasarim.pencere(this)) == JFileChooser.APPROVE_OPTION) {
            geriYukle(secici.getSelectedFile());
        }
    }

    // Seçilen yedeği geri yükler. Önce onay ister; bitince yeniden giriş yapılır.
    private void geriYukle(File yedek) {
        if (!Tasarim.onay(this, yedek.getName() + " geri yüklensin mi?\n\n"
                + "Bütün kayıtlar, belgeler, kullanıcılar ve şifreler yedeğin alındığı andaki hâline döner.\n"
                + "Bugünkü kayıtlarınız silinmeden önce yedeklenir. Ardından yeniden giriş yaparsınız.")) {
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            Yedek.geriYukle(yedek);
        } catch (Exception e) {
            setCursor(Cursor.getDefaultCursor());
            doldur();
            Tasarim.hata(this, e.getMessage());
            return;
        }
        Veri.tumunuYukle();
        Veri.denetimEkle("Yedek geri yüklendi", yedek.getName());
        Tasarim.bilgi(this, "Yedek geri yüklendi. Yeniden giriş yapın.");
        ana.girisEkraninaDon();
    }

    // Yedeklerin bulunduğu klasörü Windows'ta açar.
    private void klasoruAc() {
        try {
            File yer = new File(Yedek.klasor);
            if (!yer.isDirectory()) {
                Tasarim.bilgi(this, "Henüz yedek alınmadı.");
                return;
            }
            Desktop.getDesktop().open(yer.getAbsoluteFile());
        } catch (Exception e) {
            Tasarim.hata(this, "Klasör açılamadı: " + e.getMessage());
        }
    }

    private void ikinciKlasorSec() {
        JFileChooser secici = new JFileChooser(Yedek.ikinciKlasor());
        secici.setDialogTitle("Yedeklerin kopyalanacağı klasörü seçin");
        secici.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (secici.showDialog(Tasarim.pencere(this), "Seç") == JFileChooser.APPROVE_OPTION) {
            ikinciKlasorYaz(secici.getSelectedFile().getAbsolutePath());
        }
    }

    private void ikinciKlasorYaz(String yol) {
        String sorun = Yedek.ikinciKlasorAyarla(yol);
        if (!sorun.isEmpty()) {
            Tasarim.hata(this, sorun);
            return;
        }
        Veri.denetimEkle("İkinci yedek klasörü " + (yol.isEmpty() ? "kaldırıldı" : "seçildi"), yol);
        doldur();
    }

    // ---------------- Program kapanırken ----------------
    // Son yedekten sonra değişiklik varsa yedek alır, sonra programı kapatır. Yedek alınamazsa kullanıcıya sorar.
    public static void programiKapat(JFrame pencere) {
        if (Yedek.degistiMi()) {
            JWindow bekle = new JWindow(pencere);
            JLabel lbl = Tasarim.etiket("Yedek alınıyor…", Tasarim.KART_BASLIK, Tasarim.YAZI);
            lbl.setOpaque(true);
            lbl.setBackground(Tasarim.KART);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setBorder(BorderFactory.createLineBorder(Tasarim.KENAR));
            bekle.add(lbl);
            bekle.setSize(280, 90);
            bekle.setLocationRelativeTo(pencere);
            bekle.setVisible(true);
            ((JComponent) bekle.getContentPane()).paintImmediately(0, 0, 280, 90);
            String sorun = Yedek.alVeKopyala(Yedek.OTOMATIK);
            bekle.dispose();
            if (!sorun.isEmpty() && !Tasarim.onay(pencere, sorun + "\n\nProgram yine de kapatılsın mı?")) {
                return;
            }
        }
        System.exit(0);
    }
}
