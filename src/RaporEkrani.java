import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// RaporEkrani: Üstteki sekmelerden rapor, altından tarih aralığı seçilir; özet, grafik ve tablo kayıtlardan hesaplanır. Excel ve PDF olarak kaydedilir.
public class RaporEkrani extends EsnekEkran {
    private static final String[] DONEMLER = { "Bu yıl", "Bu ay", "Geçen ay", "Son 12 ay", "Geçen yıl", "Elle tarih gireceğim" };
    private static final int OZET_SAYISI = 4;                       // Üst karttaki en çok bilgi sayısı

    private ArrayList<YuvarlakButon> sekmeler = new ArrayList<>();  // Her rapor için bir sekme
    private String tur;                                             // Seçili rapor
    private JComboBox<String> cmbDonem = Tasarim.secimKutusu(DONEMLER);
    private JTextField txtBas = Tasarim.metinKutusu();
    private JTextField txtBit = Tasarim.metinKutusu();
    private YuvarlakButon btnGoster = Tasarim.buton("Göster", true);
    private YuvarlakButon btnExcel = Tasarim.buton("Excel", false);
    private YuvarlakButon btnPdf = Tasarim.buton("PDF", false);
    private YuvarlakPanel[] ozetKartlari = new YuvarlakPanel[OZET_SAYISI];
    private YuvarlakPanel grafikKart = Tasarim.kart(0, 0, 500, 400);
    private YuvarlakPanel tabloKart = Tasarim.kart(0, 0, 500, 400);
    private JLabel[] lblAd = new JLabel[OZET_SAYISI];
    private JLabel[] lblDeger = new JLabel[OZET_SAYISI];
    private JLabel lblGrafik = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
    private JLabel lblTablo = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
    private JLabel lblAciklama = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private RaporGrafigi grafik = new RaporGrafigi();
    private JTable tablo = new JTable();
    private JScrollPane grafikKaydirma = Tasarim.kaydir(grafik);
    private JScrollPane tabloKaydirma = Tasarim.kaydir(tablo);

    private Rapor rapor;                                            // Ekranda görünen rapor
    private LocalDate bas;
    private LocalDate bit;
    private int tabloEni;                                           // Tablonun yazılar kesilmeden sığdığı genişlik

    // Yapıcı metot: rapor sekmelerini, tarih kutularını, özet kartlarını ve butonları hazırlar.
    public RaporEkrani(AnaPencere ana) {
        tur = Rapor.acikRaporlar().get(0);
        for (final String ad : Rapor.acikRaporlar()) {
            YuvarlakButon b = new YuvarlakButon(ad, null, null, Tasarim.SOLUK_YAZI);
            b.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    tur = ad;
                    goster();
                }
            });
            sekmeler.add(b);
            add(b);
        }
        add(cmbDonem);
        add(txtBas);
        add(txtBit);
        add(btnGoster);
        add(btnExcel);
        add(btnPdf);
        txtBas.setToolTipText("Başlangıç tarihi (gg.aa.yyyy)");
        txtBit.setToolTipText("Bitiş tarihi (gg.aa.yyyy)");

        // Üstteki özet kartları
        for (int i = 0; i < OZET_SAYISI; i++) {
            lblAd[i] = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            lblDeger[i] = Tasarim.etiket("", Tasarim.ORTA_SAYI, Tasarim.YAZI);
            ozetKartlari[i] = Tasarim.kart(0, 0, 200, 78);
            ozetKartlari[i].add(lblAd[i]);
            ozetKartlari[i].add(lblDeger[i]);
            add(ozetKartlari[i]);
        }
        // Grafik ve tablo kartları
        grafikKaydirma.setBorder(BorderFactory.createEmptyBorder());
        grafikKart.add(lblGrafik);
        grafikKart.add(grafikKaydirma);
        add(grafikKart);
        tabloKart.add(lblTablo);
        tabloKart.add(tabloKaydirma);
        lblAciklama.setVerticalAlignment(SwingConstants.TOP);
        tabloKart.add(lblAciklama);
        add(tabloKart);

        // Dönem seçilince ve butonlara basılınca yapılacaklar
        ActionListener secim = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                donemiYaz();
                goster();
            }
        };
        cmbDonem.addActionListener(secim);
        ActionListener goster = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                goster();
            }
        };
        btnGoster.addActionListener(goster);
        txtBas.addActionListener(goster);
        txtBit.addActionListener(goster);
        btnExcel.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kaydet(false);
            }
        });
        btnPdf.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kaydet(true);
            }
        });
        donemiYaz();
        goster();
    }

    // Hazır dönem seçilince tarih kutuları doldurulur ve kilitlenir
    private void donemiYaz() {
        LocalDate bugun = LocalDate.now();
        LocalDate ayBasi = bugun.withDayOfMonth(1);
        boolean elle = cmbDonem.getSelectedIndex() == DONEMLER.length - 1;
        txtBas.setEnabled(elle);
        txtBit.setEnabled(elle);
        btnGoster.setEnabled(elle);
        LocalDate b = bugun.withDayOfYear(1);
        LocalDate s = b.plusYears(1).minusDays(1);
        switch (cmbDonem.getSelectedIndex()) {
            case 1:
                b = ayBasi;
                s = ayBasi.plusMonths(1).minusDays(1);
                break;
            case 2:
                b = ayBasi.minusMonths(1);
                s = ayBasi.minusDays(1);
                break;
            case 3:
                b = ayBasi.minusMonths(11);
                s = ayBasi.plusMonths(1).minusDays(1);
                break;
            case 4:
                s = b.minusDays(1);
                b = b.minusYears(1);
                break;
            default:
                break;
        }
        if (!elle) {
            txtBas.setText(b.format(Veri.TARIH_BICIMI));
            txtBit.setText(s.format(Veri.TARIH_BICIMI));
        }
    }

    private void goster() {
        LocalDate yeniBas;
        LocalDate yeniBit;
        try {
            yeniBas = Veri.tarihOku(txtBas.getText());
            yeniBit = Veri.tarihOku(txtBit.getText());
        } catch (Exception e) {
            Tasarim.uyari(this, "Tarihler gg.aa.yyyy biçiminde ve geçerli olmalıdır (örnek 15.12.2026).");
            return;
        }
        if (yeniBit.isBefore(yeniBas) || yeniBit.isAfter(yeniBas.plusYears(5))) {
            Tasarim.uyari(this, yeniBit.isBefore(yeniBas) ? "Bitiş tarihi başlangıçtan önce olamaz." : "En çok 5 yıllık aralık seçilebilir.");
            return;
        }
        bas = yeniBas;
        bit = yeniBit;
        rapor = Rapor.olustur(tur, bas, bit);
        for (YuvarlakButon b : sekmeler) {
            boolean secili = b.getText().equals(tur);
            b.renkleriAyarla(secili ? Tasarim.SECILI_ARKA : null, null, secili ? Tasarim.MAVI_YAZI : Tasarim.SOLUK_YAZI);
        }

        for (int i = 0; i < OZET_SAYISI; i++) {
            String[] o = i < rapor.getOzet().size() ? rapor.getOzet().get(i) : new String[] { "", "" };
            lblAd[i].setText(o[0]);
            lblDeger[i].setText(o[1]);
            lblDeger[i].setForeground(o[1].startsWith("-") && o[1].length() > 1 ? Tasarim.KIRMIZI : Tasarim.YAZI);
            ozetKartlari[i].setVisible(!o[0].isEmpty());
            lblDeger[i].setToolTipText(o[1].isEmpty() ? null : o[0] + ": " + o[1]);
        }
        lblGrafik.setText(rapor.getGrafikBasligi());
        lblTablo.setText(rapor.getBaslik() + " (" + Veri.tarihYaz(bas.toString()) + " - " + Veri.tarihYaz(bit.toString()) + ")");
        lblAciklama.setText("<html>" + rapor.getAciklama() + "</html>");
        grafik.goster(rapor);
        tabloyuDoldur();
        if (getWidth() > 0) {                      // Ekran ilk kurulurken yerleşimi doLayout yapar
            yerlestir();
            repaint();
        }
    }

    private void tabloyuDoldur() {
        DefaultTableModel model = new DefaultTableModel(rapor.getSutunlar(), 0);
        for (Object[] s : rapor.getSatirlar()) {
            model.addRow(s);
        }
        tablo.setModel(model);
        Tasarim.tabloyuSusle(tablo);
        tablo.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object deger, boolean secili, boolean odakta, int satir, int sutun) {
                super.getTableCellRendererComponent(t, Rapor.yaz(deger), secili, false, satir, sutun);
                boolean toplam = t.getValueAt(satir, 0).equals(Rapor.TOPLAM) || Rapor.baslikMi(rapor.getSatirlar().get(satir));
                boolean karZarar = t.getValueAt(satir, 0).equals("Kâr / Zarar");
                boolean eksi = deger instanceof Double && (Double) deger < 0;
                setHorizontalAlignment(deger instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);     // Sayılar sağa yaslanır
                setFont(toplam || karZarar ? Tasarim.KALIN : Tasarim.YAZI_TIPI);
                setForeground(eksi ? Tasarim.KIRMIZI : Tasarim.YAZI);
                if (!secili) {
                    setBackground(toplam ? Tasarim.GUN_ARKA : Tasarim.KART);
                }
                setToolTipText(Rapor.yaz(deger));
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
        // Sütunların payı, içindeki en uzun yazıya göredir
        FontMetrics yazi = tablo.getFontMetrics(Tasarim.KALIN);
        tabloEni = 0;
        for (int s = 0; s < rapor.getSutunlar().length; s++) {
            int en = yazi.stringWidth(rapor.getSutunlar()[s]);
            for (Object[] satir : rapor.getSatirlar()) {
                en = Math.max(en, yazi.stringWidth(Rapor.yaz(satir[s])));
            }
            tablo.getColumnModel().getColumn(s).setPreferredWidth(en + 24);
            tabloEni += en + 24;
        }
    }

    protected void yerlestir() {
        int ic = genislik() - 2 * DIS_BOSLUK;
        int x = DIS_BOSLUK;
        int y = 14;
        for (YuvarlakButon b : sekmeler) {
            int en = b.getFontMetrics(b.getFont()).stringWidth(b.getText()) + 28;
            if (x + en > DIS_BOSLUK + ic) {                           // Sığmayan sekme alt satıra iner
                x = DIS_BOSLUK;
                y += 40;
            }
            b.setBounds(x, y, en, 34);
            x += en + 6;
        }
        y += 34 + 10;
        x = DIS_BOSLUK;
        int[] enler = { 190, 112, 112, 92, 78, 70 };
        Component[] ust = { cmbDonem, txtBas, txtBit, btnGoster, btnExcel, btnPdf };
        for (int i = 0; i < ust.length; i++) {
            if (x + enler[i] > DIS_BOSLUK + ic) {                     // Sığmayan buton alt satıra iner
                x = DIS_BOSLUK;
                y += 44;
            }
            ust[i].setBounds(x, y, enler[i], 36);
            x += enler[i] + 8;
        }
        y += 36 + ARA;

        int kartSayisi = Math.max(1, Math.min(OZET_SAYISI, rapor.getOzet().size()));
        int kartEni = (ic - (kartSayisi - 1) * ARA) / kartSayisi;
        for (int i = 0; i < kartSayisi; i++) {
            ozetKartlari[i].setBounds(DIS_BOSLUK + i * (kartEni + ARA), y, kartEni, 78);
            lblAd[i].setBounds(20, 12, kartEni - 32, 18);
            lblDeger[i].setBounds(20, 33, kartEni - 32, 30);
        }
        y += 78 + ARA;

        // Tablo ve grafik yan yana sığıyorsa tablo solda, grafik sağda; sığmıyorsa alt alta
        int kalan = Math.max(420, getHeight() - y - 20);
        int grafikEni = Math.min((int) (ic * 0.42), ic - ARA - tabloEni - 60);
        if (grafikEni >= 360) {
            kartYerlestir(tabloKart, DIS_BOSLUK, y, ic - grafikEni - ARA, kalan);
            kartYerlestir(grafikKart, DIS_BOSLUK + ic - grafikEni, y, grafikEni, kalan);
            yukseklikAyarla(y + 420 + 20);
        } else {
            int grafikBoyu = Math.min(700, 74 + grafik.getPreferredSize().height);
            kartYerlestir(grafikKart, DIS_BOSLUK, y, ic, grafikBoyu);
            y += grafikBoyu + ARA;
            kartYerlestir(tabloKart, DIS_BOSLUK, y, ic, 400);
            yukseklikAyarla(y + 420);
        }
    }

    private void kartYerlestir(YuvarlakPanel kart, int x, int y, int en, int boy) {
        kart.setBounds(x, y, en, boy);
        if (kart == tabloKart) {
            lblTablo.setBounds(20, 16, en - 40, 24);
            tabloKaydirma.setBounds(20, 52, en - 40, boy - 52 - 62);
            // Tablo yine de sığmıyorsa yazılar sıkışmaz, yatay kaydırılır
            tablo.setAutoResizeMode(tabloEni > en - 60 ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
            lblAciklama.setBounds(20, boy - 54, en - 40, 48);
        } else {
            lblGrafik.setBounds(20, 16, en - 40, 24);
            grafikKaydirma.setBounds(20, 48, en - 40, boy - 60);
        }
    }

    // Ekranda görünen raporu Excel'e veya PDF'e yazar
    private void kaydet(boolean pdf) {
        String uzanti = pdf ? "pdf" : "xlsx";
        File f = ListeEkrani.kaydetmeDosyasiSec(this, "Rapor_" + rapor.getBaslik() + "_" + bas + "_" + bit, uzanti,
                pdf ? "PDF dosyası (*.pdf)" : "Excel dosyası (*.xlsx)");
        if (f == null) {
            return;
        }
        try {
            if (pdf) {
                PdfBelgeleri.rapor(f, rapor, bas, bit);
            } else {
                BelgeIslemleri.excelYaz("Rapor", rapor.getSutunlar(), rapor.getSatirlar(), f);
            }
            Veri.denetimEkle("Raporlar: " + (pdf ? "PDF" : "Excel") + " oluşturuldu", rapor.getBaslik());
        } catch (Exception e) {
            Tasarim.hata(this, "Rapor kaydedilemedi: " + e.getMessage() + "\nAynı adlı dosya başka bir programda açıksa kapatıp yeniden deneyin.");
            return;
        }
        if (Tasarim.onay(this, "Rapor kaydedildi:\n" + f.getAbsolutePath() + "\n\nŞimdi açılsın mı?")) {
            BelgeKutusu.ac(this, f.getAbsolutePath());
        }
    }
}
