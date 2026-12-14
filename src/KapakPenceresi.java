import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// KapakPenceresi: İcra dosyasının kapak hesabını satır satır gösterir. Hesap tarihi ve tahsil harcı aşaması
// değiştirilerek "şu gün ödenirse ne kadar?" sorusuna bakılır; bu denemeler kaydı değiştirmez.
public class KapakPenceresi extends JPanel {
    private DosyaKaydi dosya;
    private LocalDate tarih = LocalDate.now();
    private KapakHesabi hesap;
    private JLabel lblDosya;
    private JLabel lblTarih = Tasarim.etiket("Hesap tarihi", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
    private JLabel lblAsama = Tasarim.etiket("Tahsil harcı aşaması", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
    private JTextField txtTarih = Tasarim.metinKutusu("gg.aa.yyyy");
    private JComboBox<String> cmbAsama = Tasarim.secimKutusu(KapakHesabi.HARC_ASAMALARI.split("\\|"));
    private YuvarlakButon btnHesapla = Tasarim.buton("Hesapla", true);
    private YuvarlakButon btnPdf = Tasarim.buton("PDF", false);
    private YuvarlakButon btnExcel = Tasarim.buton("Excel", false);
    private DefaultTableModel model = new DefaultTableModel(new String[] { "Kalem", "Tutar", "Açıklama" }, 0);
    private JTable tablo = new JTable(model);
    private JScrollPane kaydirma;
    private JLabel lblHareket = Tasarim.etiket("Hesap Hareketleri", Tasarim.KALIN, Tasarim.YAZI);
    private DefaultTableModel hareketModel = new DefaultTableModel(new String[] { "Tarih", "İşlem", "Kalem", "Tutar", "Fazla Ödeme" }, 0);
    private JTable hareketTablosu = new JTable(hareketModel);
    private JScrollPane hareketKaydirma;
    private JLabel lblUyari = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.TURUNCU);
    private JLabel lblNot = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);

    public KapakPenceresi(DosyaKaydi dosya) {
        this.dosya = dosya;
        setLayout(null);
        setBackground(Tasarim.KART);
        setPreferredSize(new Dimension(760, Math.min(840, Toolkit.getDefaultToolkit().getScreenSize().height - 100)));
        lblDosya = Tasarim.etiket(DosyaKurallari.dosyaAdi(dosya), Tasarim.KART_BASLIK, Tasarim.YAZI);
        if (TahsilatKurallari.kapaliMi(dosya) && dosya.tarih("Kapanış Tarihi") != null) {
            tarih = dosya.tarih("Kapanış Tarihi");                         // Kapanan dosyanın hesabı kapanış gününde durur
        }
        txtTarih.setText(tarih.format(Veri.TARIH_BICIMI));
        if (!dosya.oku("Tahsil Harcı Aşaması").isEmpty()) {
            cmbAsama.setSelectedItem(dosya.oku("Tahsil Harcı Aşaması"));
        }
        Tasarim.tabloyuSusle(tablo);
        tablo.setRowHeight(32);
        tablo.setRowSelectionAllowed(false);
        tablo.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object deger, boolean secili, boolean odakta, int satir, int sutun) {
                super.getTableCellRendererComponent(t, deger, false, false, satir, sutun);
                boolean araToplam = ((String) model.getValueAt(satir, 0)).startsWith("= ");
                setText(deger.toString().replace("= ", ""));
                setFont(araToplam && sutun < 2 ? Tasarim.KALIN : (sutun == 2 ? Tasarim.KUCUK : Tasarim.YAZI_TIPI));
                setForeground(sutun == 2 ? Tasarim.SOLUK_YAZI : Tasarim.YAZI);
                setBackground(araToplam ? Tasarim.GUN_ARKA : Tasarim.KART);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(sutun == 1 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return this;
            }
        });
        tablo.getColumnModel().getColumn(0).setPreferredWidth(220);
        tablo.getColumnModel().getColumn(1).setPreferredWidth(150);
        tablo.getColumnModel().getColumn(2).setPreferredWidth(340);
        kaydirma = Tasarim.kaydir(tablo);
        hareketleriYaz();
        add(lblHareket);
        add(hareketKaydirma);
        add(lblDosya);
        add(lblTarih);
        add(lblAsama);
        add(txtTarih);
        add(cmbAsama);
        add(btnHesapla);
        add(kaydirma);
        add(lblUyari);
        add(lblNot);
        add(btnPdf);
        add(btnExcel);

        ActionListener hesapla = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                hesapla();
            }
        };
        btnHesapla.addActionListener(hesapla);
        txtTarih.addActionListener(hesapla);            // Enter ile de hesaplar
        cmbAsama.addActionListener(hesapla);
        btnPdf.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yaz(true);
            }
        });
        btnExcel.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yaz(false);
            }
        });
        hesapla();
    }

    // Dosya Muhasebesi'nde bu dosyaya yazılan masraf, avans ve tahsilatlar; en yenisi üstte
    private void hareketleriYaz() {
        Tasarim.tabloyuSusle(hareketTablosu);
        hareketTablosu.setRowHeight(28);
        hareketTablosu.setDefaultEditor(Object.class, null);
        ArrayList<DosyaKaydi> liste = KapakHesabi.hareketler(dosya, null);
        ArrayList<String> tarihler = new ArrayList<>();                    // Tablodaki satırların tarihleri ("2026-12-14"), sıralamak için
        for (DosyaKaydi k : liste) {
            int sira = 0;
            while (sira < tarihler.size() && tarihler.get(sira).compareTo(k.oku("Tarih")) > 0) {
                sira++;
            }
            tarihler.add(sira, k.oku("Tarih"));
            double iade = k.sayi(TahsilatKurallari.IADE);
            hareketModel.insertRow(sira, new Object[] { Veri.tarihYazBos(k.oku("Tarih")), k.oku("İşlem Türü"), k.oku("Kalem"), Veri.para(k.sayi("Tutar")),
                iade > 0 ? Veri.para(iade) + " iade edildi" : "" });
        }
        if (liste.isEmpty()) {
            hareketModel.addRow(new Object[] { "", "Kayıt yok", "", "", "" });
        }
        int[] en = { 90, 190, 170, 120, 150 };
        for (int i = 0; i < en.length; i++) {
            hareketTablosu.getColumnModel().getColumn(i).setPreferredWidth(en[i]);
        }
        hareketKaydirma = Tasarim.kaydir(hareketTablosu);
    }

    // Yazılan tarihe göre dosya hesabını yapar ve tabloya yazar. Tarih hatalıysa uyarır.
    private void hesapla() {
        LocalDate yeni;
        try {
            yeni = Veri.tarihOku(txtTarih.getText());
        } catch (Exception e) {
            Tasarim.uyari(this, "Hesap tarihi gg.aa.yyyy biçiminde geçerli bir tarih olmalıdır.");
            return;
        }
        if (dosya.tarih("Takip Tarihi") != null && yeni.isBefore(dosya.tarih("Takip Tarihi"))) {
            Tasarim.uyari(this, "Hesap tarihi takip tarihinden önce olamaz.");
            return;
        }
        tarih = yeni;
        hesap = new KapakHesabi(dosya, tarih, (String) cmbAsama.getSelectedItem());
        model.setRowCount(0);
        for (String[] satir : hesap.dokum()) {
            model.addRow(satir);
        }
        String uyari = "";
        for (String u : hesap.getUyarilar()) {
            uyari += (uyari.isEmpty() ? "" : "<br>") + u;
        }
        lblUyari.setText(uyari.isEmpty() ? "" : "<html>" + uyari + "</html>");
        lblNot.setText(hesap.getCezaeviHarci() == 0 ? "<html>Bu aşamada alacaklıdan cezaevi yapı harcı kesilmez.</html>"
                : "<html>Alacaklıya ödenecek paradan " + Veri.para(hesap.getCezaeviHarci()) + " (%"
                + Veri.sayiYaz(Hesap.oran(Hesap.CEZAEVI, tarih)).replace(".", ",") + ") cezaevi yapı harcı kesilir; borçluya eklenmez.</html>");
    }

    // Dökümü PDF veya Excel dosyasına yazar
    private void yaz(boolean pdf) {
        File f = ListeEkrani.kaydetmeDosyasiSec(this, "Kapak_Hesabi_" + dosya.oku("Dosya No"), pdf ? "pdf" : "xlsx",
                pdf ? "PDF dosyası (*.pdf)" : "Excel dosyası (*.xlsx)");
        if (f == null) {
            return;
        }
        try {
            if (pdf) {
                PdfBelgeleri.kapakHesabi(f, dosya, hesap, tarih, (String) cmbAsama.getSelectedItem());
            } else {
                ArrayList<Object[]> satirlar = new ArrayList<>();
                for (String[] s : hesap.dokum()) {
                    satirlar.add(new Object[] { s[0].replace("= ", ""), Veri.paraOku(s[1]), s[2] });
                }
                BelgeIslemleri.excelYaz("Kapak Hesabı", new String[] { "Kalem", "Tutar (TL)", "Açıklama" }, satirlar, f);
            }
            Veri.denetimEkle("İcra Dosyaları: kapak hesabı kaydedildi", "No " + dosya.getId() + " - " + f.getName());
            Tasarim.bilgi(this, "Kapak hesabı kaydedildi:\n" + f.getAbsolutePath());
        } catch (Exception e) {
            Tasarim.hata(this, "Dosya yazılamadı: " + e.getMessage());
        }
    }

    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        lblDosya.setBounds(24, 18, w - 48, 24);
        lblTarih.setBounds(24, 54, 130, 18);
        txtTarih.setBounds(24, 74, 130, 36);
        lblAsama.setBounds(166, 54, 200, 18);
        cmbAsama.setBounds(166, 74, w - 166 - 24 - 122, 36);
        btnHesapla.setBounds(w - 24 - 110, 74, 110, 36);
        int uyariBoy = lblUyari.getText().isEmpty() ? 0 : 18 * lblUyari.getText().split("<br>").length + 6;
        int hareketBoy = h >= 660 ? 176 : 0;                               // Küçük pencerede yalnızca hesap görünür
        lblHareket.setVisible(hareketBoy > 0);
        hareketKaydirma.setVisible(hareketBoy > 0);
        kaydirma.setBounds(24, 124, w - 48, h - 124 - 76 - uyariBoy - hareketBoy);
        lblHareket.setBounds(24, h - 76 - uyariBoy - hareketBoy + 8, w - 48, 22);
        hareketKaydirma.setBounds(24, h - 76 - uyariBoy - hareketBoy + 34, w - 48, hareketBoy - 38);
        lblUyari.setBounds(24, h - 72 - uyariBoy, w - 48, uyariBoy);
        lblNot.setBounds(24, h - 68, w - 48 - 200, 56);
        btnExcel.setBounds(w - 24 - 90, h - 58, 90, 38);
        btnPdf.setBounds(w - 24 - 90 - 98, h - 58, 90, 38);
    }

    public static void ac(Component sahip, DosyaKaydi dosya) {
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), "Kapak Hesabı", Dialog.ModalityType.APPLICATION_MODAL);
        KayitFormu.pencereHazirla(pencere, new KapakPenceresi(dosya));
        pencere.pack();
        pencere.setMinimumSize(new Dimension(620, 480));
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.setVisible(true);
    }
}
