import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.Component;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// DosyaSorgu: Formda dosyayı icra dairesi (veya mahkeme, taraf adı) ve dosya numarasıyla bulduran alan.
// Yazdıkça liste daralır; "Sorgula" veya Enter tek sonucu seçer. Değer olarak dosyanın bağı ("#12") tutulur.
public class DosyaSorgu extends JPanel {
    public static final int BOY = 188;
    private JTextField txtDaire = Tasarim.metinKutusu("İcra dairesi, mahkeme veya taraf adı");
    private JTextField txtNo = Tasarim.metinKutusu("Dosya no, örnek 2026/1254");
    private YuvarlakButon btnSorgula = Tasarim.buton("Sorgula", true);
    private YuvarlakButon btnTemizle = Tasarim.buton("Temizle", false);
    private DefaultListModel<String> model = new DefaultListModel<>();
    private JList<String> liste = new JList<>(model);
    private JScrollPane kaydirma;
    private JLabel lblSonuc = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private ArrayList<DosyaKaydi> bulunanlar = new ArrayList<>();          // Listeyle aynı sırada
    private String deger;                                                  // Seçili dosyanın bağı; seçilmediyse ""
    private ActionListener degisti;                                        // Seçim değişince form haberdar edilir
    private boolean dolduruluyor = false;

    public DosyaSorgu(String deger, ActionListener degisti) {
        this.deger = deger;
        this.degisti = degisti;
        setLayout(null);
        setOpaque(false);
        liste.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        liste.setFont(Tasarim.YAZI_TIPI);
        liste.setFixedCellHeight(30);
        liste.setBackground(Tasarim.KART);
        liste.setForeground(Tasarim.YAZI);
        liste.setSelectionBackground(Tasarim.SECILI_ARKA);
        liste.setSelectionForeground(Tasarim.YAZI);
        liste.setCellRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> l, Object deger, int sira, boolean secili, boolean odakta) {
                super.getListCellRendererComponent(l, deger, sira, secili, false);
                setEnabled(true);                                          // Kilitli formda yazı gölgeli çizilmesin
                setForeground(!l.isEnabled() || TahsilatKurallari.kapaliMi(bulunanlar.get(sira)) ? Tasarim.SOLUK_YAZI : Tasarim.YAZI);
                return this;
            }
        });
        liste.getAccessibleContext().setAccessibleName("Bulunan dosyalar");
        txtDaire.getAccessibleContext().setAccessibleName("İcra dairesi, mahkeme veya taraf adı");
        txtNo.getAccessibleContext().setAccessibleName("Dosya no");
        kaydirma = Tasarim.kaydir(liste);
        add(txtDaire);
        add(txtNo);
        add(btnSorgula);
        add(btnTemizle);
        add(kaydirma);
        add(lblSonuc);
        DocumentListener yazildi = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { ara(); }
            public void removeUpdate(DocumentEvent e) { ara(); }
            public void changedUpdate(DocumentEvent e) { ara(); }
        };
        txtDaire.getDocument().addDocumentListener(yazildi);
        txtNo.getDocument().addDocumentListener(yazildi);
        ActionListener sorgula = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sorgula();
            }
        };
        txtDaire.addActionListener(sorgula);                                // Enter ile de sorgular
        txtNo.addActionListener(sorgula);
        btnSorgula.addActionListener(sorgula);
        btnTemizle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                txtDaire.setText("");
                txtNo.setText("");
                liste.clearSelection();
                degerYaz("");
            }
        });
        liste.addListSelectionListener(new ListSelectionListener() {
            public void valueChanged(ListSelectionEvent e) {
                if (!dolduruluyor && !e.getValueIsAdjusting()) {
                    degerYaz(liste.getSelectedIndex() < 0 ? "" : "#" + bulunanlar.get(liste.getSelectedIndex()).getId());
                }
            }
        });
        ara();
    }

    public String getDeger() { return deger; }

    private void degerYaz(String yeni) {
        if (!yeni.equals(deger)) {
            deger = yeni;
            sonucYaz();
            degisti.actionPerformed(new ActionEvent(this, 0, "dosya"));
        }
    }

    // Yazılan her kelime dosyanın dairesinde veya taraflarında, numara da dosya numarasında geçmelidir. Son açılan dosya üsttedir.
    private void ara() {
        String[] kelimeler = Veri.kucuk(txtDaire.getText().trim()).split("\\s+");
        String no = txtNo.getText().trim();
        dolduruluyor = true;
        model.clear();
        bulunanlar.clear();
        int secili = -1;
        for (int i = Veri.dosyalar.size() - 1; i >= 0; i--) {
            DosyaKaydi d = Veri.dosyalar.get(i);
            if (d.getModulNo() != 4 && d.getModulNo() != 5) {
                continue;
            }
            String yazi = Veri.kucuk(d.oku("İcra Dairesi") + " " + d.oku("Mahkeme") + " " + d.oku("Alacaklı") + " " + d.oku("Borçlu") + " "
                    + d.oku("Davacı") + " " + d.oku("Davalı"));
            boolean uyar = (d.oku("Dosya No") + d.oku("Esas No")).contains(no);
            for (String kelime : kelimeler) {
                uyar = uyar && yazi.contains(kelime);
            }
            if (uyar) {
                if (deger.equals("#" + d.getId())) {
                    secili = bulunanlar.size();
                }
                bulunanlar.add(d);
                model.addElement("  " + (d.getModulNo() == 4 ? "İcra" : "Dava") + "  •  " + DosyaKurallari.dosyaAdi(d)
                        + (d.oku("Durum").isEmpty() ? "" : "  (" + d.oku("Durum") + ")"));
            }
        }
        if (secili >= 0) {
            liste.setSelectedIndex(secili);
            liste.ensureIndexIsVisible(secili);
        }
        dolduruluyor = false;
        boolean aramaVar = !no.isEmpty() || !kelimeler[0].isEmpty();
        if (secili < 0 && aramaVar) {
            degerYaz("");                                                  // Listede görünmeyen dosya seçili kalmasın
        }
        sonucYaz();
    }

    // Yazılan bilgilerle dosya arar. Tek sonuç varsa onu kendisi seçer, hiç yoksa uyarır.
    private void sorgula() {
        ara();
        if (bulunanlar.isEmpty()) {
            Tasarim.uyari(this, "Bu bilgilerle kayıtlı dosya bulunamadı.");
        } else if (bulunanlar.size() == 1) {
            liste.setSelectedIndex(0);
        } else {
            liste.requestFocusInWindow();
        }
    }

    private void sonucYaz() {
        lblSonuc.setText(bulunanlar.size() + " dosya bulundu; " + (deger.isEmpty() ? "işlem yapılacak dosyaya tıklayın."
                : "seçilen: " + DosyaKurallari.dosyaYaz(deger)));
    }

    // Form kilitliyken arama kutuları ve liste de kullanılamaz
    public void setEnabled(boolean acik) {
        super.setEnabled(acik);
        for (Component c : getComponents()) {
            c.setEnabled(acik || c == lblSonuc);
        }
        liste.setEnabled(acik);
    }

    // Testler ve sürücüler için
    public void sorgula(String daire, String no) {
        txtDaire.setText(daire);
        txtNo.setText(no);
        sorgula();
    }

    public void doLayout() {
        int w = getWidth();
        txtDaire.setBounds(0, 0, w - 200 - 100 - 100 - 24, 34);
        txtNo.setBounds(w - 200 - 100 - 100 - 16, 0, 200, 34);
        btnSorgula.setBounds(w - 200 - 8, 0, 100, 34);
        btnTemizle.setBounds(w - 100, 0, 100, 34);
        kaydirma.setBounds(0, 42, w, 122);
        lblSonuc.setBounds(2, 168, w - 4, 18);
    }
}
