import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// DosyaSecici: Aynı talebin uygulanacağı icra dosyalarının seçildiği pencere. Ctrl veya Shift ile birden çok dosya seçilir.
public class DosyaSecici extends JPanel {
    private ArrayList<DosyaKaydi> dosyalar;                          // Seçilebilecek bütün dosyalar
    private ArrayList<DosyaKaydi> gorunenler = new ArrayList<>();    // Aramaya uyanlar, listeyle aynı sırada
    private ArrayList<DosyaKaydi> secilenler = new ArrayList<>();    // "Devam" denince dolar
    private JTextField txtAra = Tasarim.metinKutusu("Dosya no, taraf veya icra dairesi ara...");
    private DefaultListModel<String> model = new DefaultListModel<>();
    private JList<String> liste = new JList<>(model);
    private JScrollPane kaydirma;
    private JLabel lblBilgi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private YuvarlakButon btnHepsi = Tasarim.buton("Hepsini Seç", false);
    private YuvarlakButon btnDevam = Tasarim.buton("Devam", true);

    // Yapıcı metot: arama kutusunu, dosya listesini ve butonları hazırlar.
    public DosyaSecici(ArrayList<DosyaKaydi> dosyalar) {
        this.dosyalar = dosyalar;
        setLayout(null);
        setBackground(Tasarim.KART);
        setPreferredSize(new Dimension(640, 480));
        liste.setFont(Tasarim.YAZI_TIPI);
        liste.setFixedCellHeight(32);
        liste.setBackground(Tasarim.KART);
        liste.setForeground(Tasarim.YAZI);
        liste.setSelectionBackground(Tasarim.SECILI_ARKA);
        liste.setSelectionForeground(Tasarim.YAZI);
        kaydirma = Tasarim.kaydir(liste);
        add(txtAra);
        add(kaydirma);
        add(lblBilgi);
        add(btnHepsi);
        add(btnDevam);
        // Arama kutusuna yazıldıkça liste yenilenir
        txtAra.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { doldur(); }
            public void removeUpdate(DocumentEvent e) { doldur(); }
            public void changedUpdate(DocumentEvent e) { doldur(); }
        });
        liste.addListSelectionListener(new ListSelectionListener() {
            public void valueChanged(ListSelectionEvent e) {
                sayiYaz();
            }
        });
        btnHepsi.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (!model.isEmpty()) {
                    liste.setSelectionInterval(0, model.size() - 1);
                }
            }
        });
        btnDevam.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                devam();
            }
        });
        doldur();
    }

    // Listeyi yeniden doldurur. Kapanan dosyaları ve aranan yazıyı içermeyenleri göstermez.
    private void doldur() {
        String aranan = Veri.kucuk(txtAra.getText().trim());
        model.clear();
        gorunenler.clear();
        for (DosyaKaydi d : dosyalar) {
            if (!d.oku("Durum").startsWith("İnfaz") && (aranan.isEmpty() || d.iceriyorMu(aranan))) {
                gorunenler.add(d);
                model.addElement("  " + DosyaKurallari.dosyaAdi(d) + (d.oku("Durum").isEmpty() ? "" : "   (" + d.oku("Durum") + ")"));
            }
        }
        sayiYaz();
    }

    private void sayiYaz() {
        int sayi = liste.getSelectedIndices().length;
        lblBilgi.setText(sayi == 0 ? "Ctrl tuşuyla birden çok dosya seçebilirsiniz" : sayi + " dosya seçildi");
        btnDevam.setEnabled(sayi > 0);
    }

    private void devam() {
        for (int sira : liste.getSelectedIndices()) {
            secilenler.add(gorunenler.get(sira));
        }
        Tasarim.pencere(this).dispose();
    }

    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        txtAra.setBounds(24, 20, w - 48 - 138, 36);
        btnHepsi.setBounds(w - 24 - 130, 20, 130, 36);
        kaydirma.setBounds(24, 68, w - 48, h - 68 - 76);
        lblBilgi.setBounds(24, h - 48, w - 200, 20);
        btnDevam.setBounds(w - 24 - 130, h - 58, 130, 40);
    }

    // Pencereyi açar ve seçilen dosyaları döndürür; vazgeçilirse liste boştur
    public static ArrayList<DosyaKaydi> ac(Component sahip, ArrayList<DosyaKaydi> dosyalar) {
        if (dosyalar.isEmpty()) {
            Tasarim.uyari(sahip, "Önce İcra Dosyaları ekranından dosya ekleyin.");
            return new ArrayList<>();
        }
        DosyaSecici secici = new DosyaSecici(dosyalar);
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), "Talep yapılacak dosyalar", Dialog.ModalityType.APPLICATION_MODAL);
        KayitFormu.pencereHazirla(pencere, secici);
        pencere.pack();
        pencere.setMinimumSize(new Dimension(480, 360));
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.setVisible(true);
        return secici.secilenler;
    }
}
