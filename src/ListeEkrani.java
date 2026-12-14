import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// ListeEkrani: Üstte araç çubuğu (Ara, Yeni, Düzenle, Sil, Excel), altında kısa özet, en altta geniş tablo bulunan
// ekranların ortak üst sınıfı. DosyaEkrani ve MuvekkilEkrani bundan kalıtım alır; yalnızca kendilerine özel olan
// işleri (satırlar, yeni kayıt, silme...) yazar.
public abstract class ListeEkrani extends EsnekEkran {
    private static final int SATIR_BOYU = 34;

    protected AnaPencere ana;
    protected int modulNo;
    protected JTextField txtAra;
    protected JComboBox<String> cmbSuzgec;                         // Sağdaki süzgeç (örnek: durum)
    protected JTable tablo;
    protected DefaultTableModel model;
    protected String[] sutunlar;
    protected ArrayList<Kayit> tablodakiler = new ArrayList<>();   // Tablo satırlarına karşılık gelen kayıtlar

    private ArrayList<YuvarlakButon> dugmeler = new ArrayList<>(); // Araç çubuğundaki butonlar, soldan sağa
    private YuvarlakPanel ozetKart;
    private ArrayList<JLabel> ozetAdlari = new ArrayList<>();
    private ArrayList<JLabel> ozetDegerleri = new ArrayList<>();
    private YuvarlakPanel ekKart = Tasarim.kart(0, 0, 712, 66);     // İkinci özet satırı; yalnızca ekOzet() bilgi verirse görünür
    private ArrayList<JLabel> ekAdlari = new ArrayList<>();
    private ArrayList<JLabel> ekDegerleri = new ArrayList<>();
    private YuvarlakPanel liste;
    private JScrollPane kaydirma;
    private JLabel lblBos;                                         // Tablo boşken görünen açıklama
    private JLabel lblSayi;
    private JLabel lblNot;
    private int[] sutunBoylari;

    public ListeEkrani(AnaPencere ana, int modulNo) {
        this.ana = ana;
        this.modulNo = modulNo;

        // ---- Araç çubuğu ----
        txtAra = Tasarim.metinKutusu("Ara...");
        txtAra.setToolTipText("Yazdıkça listeyi daraltır");
        add(txtAra);
        txtAra.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { doldur(); }
            public void removeUpdate(DocumentEvent e) { doldur(); }
            public void changedUpdate(DocumentEvent e) { doldur(); }
        });
        dugmeEkle("Yeni", true, "Yeni kayıt ekler").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yeni();
            }
        });
        dugmeEkle("Düzenle", false, "Seçili kaydı açar (satıra çift tıklamak da aynı işi yapar)").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                duzenle();
            }
        });
        YuvarlakButon btnSil = dugmeEkle("Sil", false, "Seçili kaydı siler (avukat yetkisi ister)");
        btnSil.setEnabled(Veri.aktifKullanici.avukatMi());
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sil();
            }
        });
        dugmeEkle("Excel", false, "Listede görünen kayıtları .xlsx dosyasına yazar").addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                excelYaz();
            }
        });

        cmbSuzgec = Tasarim.secimKutusu(suzgecler());
        cmbSuzgec.setToolTipText("Listeyi duruma göre süzer");
        cmbSuzgec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doldur();
            }
        });
        add(cmbSuzgec);

        // ---- Özet ----
        ozetKart = Tasarim.kart(0, 0, 712, 66);
        add(ozetKart);
        add(ekKart);

        // ---- Tablo ----
        liste = Tasarim.kart(0, 0, 712, 400);
        sutunlar = sutunAdlari();
        model = new DefaultTableModel(sutunlar, 0);
        tablo = new JTable(model);
        Tasarim.tabloyuSusle(tablo);
        tablo.setRowHeight(SATIR_BOYU);
        tablo.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);          // Sütun çoksa yatay kaydırılır, yazılar sıkışmaz
        tablo.setSelectionMode(cokluSecim() ? ListSelectionModel.MULTIPLE_INTERVAL_SELECTION : ListSelectionModel.SINGLE_SELECTION);
        tablo.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object deger, boolean secili, boolean odakta, int satir, int sutun) {
                super.getTableCellRendererComponent(t, deger, secili, false, satir, sutun);
                String metin = (deger == null) ? "" : deger.toString();
                setHorizontalAlignment(metin.endsWith(" TL") ? SwingConstants.RIGHT : SwingConstants.LEFT);   // Tutarlar sağa yaslanır
                boolean pasif = pasifMi(tablodakiler.get(satir));
                Color renk = pasif ? Tasarim.SOLUK_YAZI : hucreRengi(sutunlar[sutun], metin);
                if (!secili) {
                    setBackground(pasif ? Tasarim.GUN_ARKA : t.getBackground());
                }
                setForeground(renk);
                setFont(pasif || renk == Tasarim.YAZI ? Tasarim.YAZI_TIPI : Tasarim.KALIN);
                setToolTipText(metin.length() > 18 ? metin : null);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
        tablo.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablo.rowAtPoint(e.getPoint()) >= 0) {
                    duzenle();
                }
            }
        });
        // Uzun başlıklar iki satıra bölünür
        for (int i = 0; i < sutunlar.length; i++) {
            tablo.getColumnModel().getColumn(i).setHeaderValue(ikiSatir(sutunlar[i]));
        }
        kaydirma = Tasarim.kaydir(tablo);
        tablo.getTableHeader().setPreferredSize(new Dimension(100, 44));
        lblBos = Tasarim.etiket("", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
        lblBos.setHorizontalAlignment(SwingConstants.CENTER);
        liste.add(lblBos);                                         // Tablodan önce eklenir ki üstünde görünsün
        liste.add(kaydirma);
        lblSayi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        liste.add(lblSayi);
        lblNot = Tasarim.etiket(altNot(), Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblNot.setHorizontalAlignment(SwingConstants.RIGHT);
        lblNot.setToolTipText(altNot());
        liste.add(lblNot);
        add(liste);
    }

    // ---------------- Alt sınıfların yazdığı metotlar ----------------
    protected abstract String[] sutunAdlari();                     // Tablonun başlıkları
    protected abstract String[] suzgecler();                       // Süzgeç kutusu; ilk seçenek "hepsi" anlamına gelir
    protected abstract ArrayList<Kayit> kayitlariSec(String aranan, String suzgec);
    protected abstract Object[] satir(Kayit k);                    // Kaydın tablodaki hücreleri
    protected String[][] ekOzet() {                                // İkinci özet kartı; gerekmeyen ekranda boştur
        return new String[0][];
    }

    protected boolean pasifMi(Kayit k) {                           // Pasif kayıt tabloda soluk görünür (örnek: kapanan dosya)
        return false;
    }
    protected abstract String[][] ozet();                          // Özet kartı: { ad, değer } çiftleri
    protected abstract void yeni();
    protected abstract void duzenle();
    protected abstract void sil();

    // Aynı anda birden çok satır seçilebilir mi?
    protected boolean cokluSecim() {
        return false;
    }

    // Tablonun sağ altındaki kısa not
    protected String altNot() {
        return "";
    }

    // Hücrenin yazı rengi; durum bildiren hücreler anlamına göre renklenir
    protected Color hucreRengi(String sutun, String metin) {
        return Tasarim.YAZI;
    }

    // ---------------- Ortak işler ----------------

    // Araç çubuğuna buton ekler
    protected YuvarlakButon dugmeEkle(String metin, boolean birincil, String aciklama) {
        YuvarlakButon b = Tasarim.buton(metin, birincil);
        b.setToolTipText(aciklama);
        dugmeler.add(b);
        add(b);
        return b;
    }

    // Bu ekranda kullanılmayan butonu araç çubuğundan kaldırır
    protected void dugmeKaldir(String metin) {
        for (int i = dugmeler.size() - 1; i >= 0; i--) {
            if (dugmeler.get(i).getText().equals(metin)) {
                remove(dugmeler.remove(i));
            }
        }
    }

    // Arama metni ve süzgece göre tabloyu ve özeti yeniden yazar
    public void doldur() {
        if (kaydirma == null) {
            return;                                                // Ekran daha kurulurken çağrıldı
        }
        Kayit eskiSecili = tablo.getSelectedRow() >= 0 ? tablodakiler.get(tablo.getSelectedRow()) : null;
        String suzgec = cmbSuzgec.getSelectedIndex() <= 0 ? "" : (String) cmbSuzgec.getSelectedItem();
        tablodakiler = kayitlariSec(Veri.kucuk(txtAra.getText().trim()), suzgec);
        model.setRowCount(0);
        for (Kayit k : tablodakiler) {
            model.addRow(satir(k));
        }
        sutunlariBoyutla();
        if (eskiSecili != null && tablodakiler.contains(eskiSecili)) {
            int sira = tablodakiler.indexOf(eskiSecili);
            tablo.setRowSelectionInterval(sira, sira);
        }

        // Özet kartındaki yazılar
        ozetYaz(ozetKart, ozetAdlari, ozetDegerleri, ozet());
        ozetYaz(ekKart, ekAdlari, ekDegerleri, ekOzet());

        boolean aramaVar = !txtAra.getText().trim().isEmpty() || cmbSuzgec.getSelectedIndex() > 0;
        lblBos.setVisible(tablodakiler.isEmpty());
        lblBos.setText(aramaVar ? "Aramaya uyan kayıt yok." : "Henüz kayıt yok. Yukarıdaki \"Yeni\" butonuyla ekleyebilirsiniz.");
        lblSayi.setText(tablodakiler.size() + " kayıt");
        yerlestir();
    }

    // Özet kartındaki adları ve değerleri yazar; bilgi sayısı değiştiyse etiketleri yeniden oluşturur
    private static void ozetYaz(YuvarlakPanel kart, ArrayList<JLabel> adlar, ArrayList<JLabel> degerler, String[][] bilgiler) {
        if (adlar.size() != bilgiler.length) {
            kart.removeAll();
            adlar.clear();
            degerler.clear();
            for (int i = 0; i < bilgiler.length; i++) {
                JLabel lblAd = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
                JLabel lblDeger = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
                adlar.add(lblAd);
                degerler.add(lblDeger);
                kart.add(lblAd);
                kart.add(lblDeger);
            }
        }
        for (int i = 0; i < bilgiler.length; i++) {
            adlar.get(i).setText(bilgiler[i][0]);
            degerler.get(i).setText(bilgiler[i][1]);
            degerler.get(i).setToolTipText(bilgiler[i][0] + ": " + bilgiler[i][1]);
            boolean uyari = bilgiler[i].length > 2 && !bilgiler[i][1].equals("0") && !bilgiler[i][1].equals(Veri.para(0));      // Üçüncü değer varsa dikkat çekmelidir
            degerler.get(i).setForeground(uyari ? Tasarim.KIRMIZI : Tasarim.YAZI);
        }
    }

    private static void ozetDiz(YuvarlakPanel kart, ArrayList<JLabel> adlar, ArrayList<JLabel> degerler, int y, int ic) {
        kart.setBounds(DIS_BOSLUK, y, ic, 66);
        int en = (ic - 40) / Math.max(1, adlar.size());
        for (int i = 0; i < adlar.size(); i++) {
            adlar.get(i).setBounds(20 + i * en, 10, en - 10, 18);
            degerler.get(i).setBounds(20 + i * en, 28, en - 10, 26);
        }
    }

    // Sütun genişliği, başlığa ve içindeki en uzun yazıya göre bulunur
    private void sutunlariBoyutla() {
        FontMetrics yazi = tablo.getFontMetrics(Tasarim.KALIN);
        FontMetrics baslik = tablo.getFontMetrics(Tasarim.KUCUK_KALIN);
        sutunBoylari = new int[sutunlar.length];
        for (int s = 0; s < sutunlar.length; s++) {
            int en = 70;
            for (String parca : ikiSatir(sutunlar[s]).replace("<html><center>", "").replace("</center></html>", "").split("<br>")) {
                en = Math.max(en, baslik.stringWidth(parca) + 22);
            }
            for (int i = 0; i < model.getRowCount() && i < 300; i++) {
                en = Math.max(en, yazi.stringWidth("" + model.getValueAt(i, s)) + 24);
            }
            sutunBoylari[s] = Math.min(en, 290);
        }
    }

    // Uzun başlığı ortasına yakın bir boşluktan ikiye böler
    private static String ikiSatir(String metin) {
        if (metin.length() <= 16 || !metin.contains(" ")) {
            return metin;
        }
        int orta = metin.length() / 2;
        int kesim = -1;
        for (int i = 0; i < metin.length(); i++) {
            if (metin.charAt(i) == ' ' && (kesim < 0 || Math.abs(i - orta) < Math.abs(kesim - orta))) {
                kesim = i;
            }
        }
        return "<html><center>" + metin.substring(0, kesim) + "<br>" + metin.substring(kesim + 1) + "</center></html>";
    }

    // Seçili kayıt; seçim yoksa uyarır ve null döner
    protected Kayit secili() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            Tasarim.uyari(this, "Lütfen tablodan bir kayıt seçin.");
            return null;
        }
        return tablodakiler.get(satir);
    }

    // Seçili bütün kayıtlar (çoklu seçimli ekranlarda)
    protected ArrayList<Kayit> secilenler() {
        ArrayList<Kayit> sonuc = new ArrayList<>();
        for (int satir : tablo.getSelectedRows()) {
            sonuc.add(tablodakiler.get(satir));
        }
        return sonuc;
    }

    // Verilen kaydı tabloda seçer ve görünür hâle getirir
    protected void sec(Kayit k) {
        int sira = tablodakiler.indexOf(k);
        if (sira >= 0) {
            tablo.setRowSelectionInterval(sira, sira);
            tablo.scrollRectToVisible(tablo.getCellRect(sira, 0, true));
        }
    }

    // Kaydetme penceresi açar; uzantıyı tamamlar, dosya varsa üzerine yazmak için sorar. Vazgeçilirse null döner.
    public static File kaydetmeDosyasiSec(Component sahip, String onerilenAd, String uzanti, String aciklama) {
        String temizAd = onerilenAd.replaceAll("[\\\\/:*?\"<>|]", "-").trim();
        JFileChooser secici = new JFileChooser();
        secici.setFileFilter(new FileNameExtensionFilter(aciklama, uzanti));
        secici.setSelectedFile(new File((temizAd.isEmpty() ? "belge" : temizAd) + "." + uzanti));
        if (secici.showSaveDialog(Tasarim.pencere(sahip)) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = secici.getSelectedFile();
        if (!Veri.kucuk(f.getName()).endsWith("." + uzanti)) {
            f = new File(f.getParentFile(), f.getName() + "." + uzanti);
        }
        if (f.exists() && !Tasarim.onay(sahip, f.getName() + " zaten var. Üzerine yazılsın mı?")) {
            return null;
        }
        return f;
    }

    // Tablodaki satırları, ekranda görünen sütunlarla Excel'e yazar. Tutarlar Excel'de toplanabilsin diye sayı olur.
    protected ArrayList<Object[]> excelSatirlari() {
        ArrayList<Object[]> satirlar = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            Object[] hucreler = new Object[sutunlar.length];
            for (int s = 0; s < sutunlar.length; s++) {
                String metin = "" + model.getValueAt(i, s);
                double tutar = metin.endsWith(" TL") ? Veri.paraOku(metin) : Double.NaN;
                hucreler[s] = Double.isNaN(tutar) ? metin : (Object) tutar;
            }
            satirlar.add(hucreler);
        }
        return satirlar;
    }

    // Tablodaki kayıtları kullanıcının seçtiği Excel dosyasına yazar.
    private void excelYaz() {
        File f = kaydetmeDosyasiSec(this, Veri.EKRANLAR[modulNo] + "_" + LocalDate.now(), "xlsx", "Excel dosyası (*.xlsx)");
        if (f == null) {
            return;
        }
        try {
            BelgeIslemleri.excelYaz(Veri.EKRANLAR[modulNo], sutunlar, excelSatirlari(), f);
            Veri.denetimEkle(Veri.EKRANLAR[modulNo] + ": Excel'e aktarıldı", tablodakiler.size() + " kayıt");
            Tasarim.bilgi(this, tablodakiler.size() + " kayıt Excel'e yazıldı:\n" + f.getAbsolutePath());
        } catch (Exception e) {
            Tasarim.hata(this, "Excel dosyası yazılamadı: " + e.getMessage());
        }
    }

    // ---------------- Yerleşim ----------------
    protected void yerlestir() {
        int ic = genislik() - 2 * DIS_BOSLUK;
        int bosluk = 8;

        // Butonların genişliği yazılarına göredir
        int toplam = 0;
        for (YuvarlakButon b : dugmeler) {
            b.setSize(b.getFontMetrics(b.getFont()).stringWidth(b.getText()) + 30, 36);
            toplam += b.getWidth() + bosluk;
        }
        int suzgecEn = 190;
        int y = 16;
        int x;
        if (ic - toplam - suzgecEn - 2 * bosluk >= 200) {
            // Tek satır: Ara kutusu, butonlar, en sağda süzgeç
            int araEn = Math.min(372, ic - toplam - suzgecEn - 2 * bosluk);
            txtAra.setBounds(DIS_BOSLUK, y, araEn, 36);
            x = DIS_BOSLUK + araEn + bosluk + 4;
            cmbSuzgec.setBounds(DIS_BOSLUK + ic - suzgecEn, y, suzgecEn, 36);
        } else {
            // Dar pencere: üstte arama ve süzgeç, altta butonlar
            txtAra.setBounds(DIS_BOSLUK, y, ic - suzgecEn - bosluk, 36);
            cmbSuzgec.setBounds(DIS_BOSLUK + ic - suzgecEn, y, suzgecEn, 36);
            x = DIS_BOSLUK;
            y += 36 + bosluk;
        }
        for (YuvarlakButon b : dugmeler) {
            if (x + b.getWidth() > DIS_BOSLUK + ic) {
                x = DIS_BOSLUK;
                y += 36 + bosluk;
            }
            b.setLocation(x, y);
            x += b.getWidth() + bosluk;
        }
        y += 36 + ARA;

        // Özet: bilgiler kartı eşit böler
        ozetDiz(ozetKart, ozetAdlari, ozetDegerleri, y, ic);
        ekKart.setVisible(!ekAdlari.isEmpty());
        if (ekKart.isVisible()) {
            y += 66 + ARA;
            ozetDiz(ekKart, ekAdlari, ekDegerleri, y, ic);
        }
        y += 66 + ARA;

        // Tablo kalan yüksekliği doldurur
        int boy = Math.max(320, getHeight() - y - 20);
        liste.setBounds(DIS_BOSLUK, y, ic, boy);
        kaydirma.setBounds(16, 16, ic - 32, boy - 58);
        lblBos.setBounds(30, 16 + 44 + 40, ic - 60, 24);
        lblSayi.setBounds(20, boy - 34, 120, 20);
        lblNot.setBounds(150, boy - 34, ic - 170, 20);
        sutunlariYay(ic - 36);
        yukseklikAyarla(y + 340);
    }

    // Sütunların toplamı tablodan darsa kalan boşluk sütunlara eşit dağıtılır
    private void sutunlariYay(int alan) {
        if (sutunBoylari == null) {
            return;
        }
        int toplam = 0;
        for (int en : sutunBoylari) {
            toplam += en;
        }
        int pay = Math.max(0, (alan - 14 - toplam) / sutunBoylari.length);
        for (int i = 0; i < sutunBoylari.length; i++) {
            TableColumn sutun = tablo.getColumnModel().getColumn(i);
            sutun.setPreferredWidth(sutunBoylari[i] + pay);
        }
    }
}
