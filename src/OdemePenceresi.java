import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// OdemePenceresi: "Kısmi Ödeme Gir" butonuyla açılan tutar ekranı. Yazdıkça ödemeden sonra kalacak borcu veya iade edilecek fazlayı gösterir.
public class OdemePenceresi extends JPanel {
    private double borc;
    private double tutar = 0;                                              // "Ödemeyi Kaydet" denince dolar
    private JLabel lblBaslik;
    private JLabel lblBorc;
    private JLabel lblTutar = Tasarim.etiket("Ödenen tutar (TL)", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
    private JLabel lblSonuc = Tasarim.etiket("", Tasarim.KALIN, Tasarim.YAZI);
    private JTextField txtTutar = Tasarim.metinKutusu("0,00");
    private YuvarlakButon btnKaydet = Tasarim.buton("Ödemeyi Kaydet", true);
    private YuvarlakButon btnVazgec = Tasarim.buton("Vazgeç", false);

    // Yapıcı metot: kalan borcu, tutar kutusunu ve butonları hazırlar.
    public OdemePenceresi(String dosyaAdi, double borc) {
        this.borc = borc;
        setLayout(null);
        setBackground(Tasarim.KART);
        setPreferredSize(new Dimension(460, 250));
        lblBaslik = Tasarim.etiket(dosyaAdi, Tasarim.KALIN, Tasarim.YAZI);
        lblBorc = Tasarim.etiket("Kalan borç: " + Veri.para(borc), Tasarim.ORTA_SAYI, Tasarim.YAZI);
        lblTutar.setLabelFor(txtTutar);
        add(lblBaslik);
        add(lblBorc);
        add(lblTutar);
        add(txtTutar);
        add(lblSonuc);
        add(btnVazgec);
        add(btnKaydet);
        // Tutar yazıldıkça sonuç yazısı yenilenir
        txtTutar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { sonucYaz(); }
            public void removeUpdate(DocumentEvent e) { sonucYaz(); }
            public void changedUpdate(DocumentEvent e) { sonucYaz(); }
        });
        btnVazgec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Tasarim.pencere(OdemePenceresi.this).dispose();
            }
        });
        btnKaydet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tutar = yazilan();
                Tasarim.pencere(OdemePenceresi.this).dispose();
            }
        });
        sonucYaz();
    }

    // Kutudaki tutar; boş, hatalı veya eksi ise 0
    private double yazilan() {
        double sayi = txtTutar.getText().trim().isEmpty() ? 0 : Veri.paraOku(txtTutar.getText());
        return Double.isNaN(sayi) || sayi < 0 ? 0 : Hesap.yuvarla(sayi);
    }

    // Tutar yazıldıkça kalan borcu gösterir. Borç bitiyorsa dosyanın kapanacağını yazar.
    private void sonucYaz() {
        double sayi = yazilan();
        btnKaydet.setEnabled(sayi > 0);
        if (sayi == 0) {
            lblSonuc.setText(txtTutar.getText().trim().isEmpty() ? "" : "Geçerli bir tutar yazın.");
        } else if (sayi < borc) {
            lblSonuc.setText("Ödemeden sonra kalan borç: " + Veri.para(Hesap.yuvarla(borc - sayi)));
        } else {
            lblSonuc.setText("Borç biter, dosya kapanır." + (sayi > borc ? " İade: " + Veri.para(Hesap.yuvarla(sayi - borc)) : ""));
        }
        lblSonuc.setForeground(sayi >= borc ? Tasarim.YESIL : Tasarim.YAZI);
    }

    // Pencerenin boyutuna göre yazıları, kutuyu ve butonları yerleştirir.
    public void doLayout() {
        int w = getWidth();
        lblBaslik.setBounds(24, 18, w - 48, 22);
        lblBorc.setBounds(24, 44, w - 48, 30);
        lblTutar.setBounds(24, 86, w - 48, 18);
        txtTutar.setBounds(24, 106, w - 48, 36);
        lblSonuc.setBounds(24, 150, w - 48, 22);
        btnKaydet.setBounds(w - 24 - 160, getHeight() - 58, 160, 40);
        btnVazgec.setBounds(w - 24 - 160 - 118, getHeight() - 58, 110, 40);
    }

    // Pencereyi açar, yazılan tutarı döndürür; vazgeçilirse 0
    public static double ac(Component sahip, DosyaKaydi dosya, double borc) {
        OdemePenceresi icerik = new OdemePenceresi(DosyaKurallari.dosyaAdi(dosya), borc);
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), "Kısmi Ödeme", Dialog.ModalityType.APPLICATION_MODAL);
        KayitFormu.pencereHazirla(pencere, icerik);
        pencere.pack();
        pencere.setResizable(false);
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.getRootPane().setDefaultButton(icerik.btnKaydet);
        pencere.setVisible(true);
        return icerik.tutar;
    }
}
