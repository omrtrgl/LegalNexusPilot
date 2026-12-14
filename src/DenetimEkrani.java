import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

// DenetimEkrani: Sistemde yapılan bütün işlemlerin geçmişini gösterir.
// Kurucu Avukat ve tam yetkili kişiler açabilir (bkz. Kullanici.yalnizKurucuMu).
// Bu ekranda bilerek SİLME veya DÜZENLEME butonu yoktur; kayıtlar yalnızca okunur.
public class DenetimEkrani extends EsnekEkran {
    private JTextField txtFiltre;
    private DefaultTableModel model;
    private JLabel lblSayi;
    private YuvarlakPanel kart;

    public DenetimEkrani() {

        kart = Tasarim.kart(24, 20, 1160, 720);
        JLabel lblBaslik = Tasarim.etiket("İşlem Geçmişi", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblBaslik.setBounds(20, 18, 300, 24);
        kart.add(lblBaslik);

        txtFiltre = Tasarim.metinKutusu();
        txtFiltre.setToolTipText("Kullanıcı, işlem veya ayrıntıda ara");
        txtFiltre.setBounds(820, 18, 210, 34);
        kart.add(txtFiltre);
        YuvarlakButon btnFiltre = Tasarim.buton("Filtrele", false);
        btnFiltre.setBounds(1038, 18, 102, 34);
        kart.add(btnFiltre);
        ActionListener dinleyici = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                doldur();
            }
        };
        btnFiltre.addActionListener(dinleyici);
        txtFiltre.addActionListener(dinleyici);

        String[] sutunlar = { "Sıra", "Zaman", "Kullanıcı", "İşlem", "Ayrıntı" };
        model = new DefaultTableModel(sutunlar, 0);
        JTable tablo = new JTable(model) {
            // Sütuna sığmayan uzun ayrıntının tamamı, fareyle üstüne gelince görünür
            public String getToolTipText(MouseEvent e) {
                int satir = rowAtPoint(e.getPoint());
                return satir < 0 ? null : getValueAt(satir, 4).toString();
            }
        };
        Tasarim.tabloyuSusle(tablo);
        tablo.getColumnModel().getColumn(0).setMaxWidth(60);
        tablo.getColumnModel().getColumn(1).setPreferredWidth(150);
        tablo.getColumnModel().getColumn(1).setMaxWidth(170);
        tablo.getColumnModel().getColumn(2).setPreferredWidth(90);
        tablo.getColumnModel().getColumn(2).setMaxWidth(130);
        tablo.getColumnModel().getColumn(3).setPreferredWidth(180);
        tablo.getColumnModel().getColumn(3).setMaxWidth(240);
        tablo.getColumnModel().getColumn(4).setPreferredWidth(560);
        JScrollPane kaydirma = Tasarim.kaydir(tablo);
        kaydirma.setBounds(20, 66, 1120, 612);
        kart.add(kaydirma);
        lblSayi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblSayi.setBounds(20, 686, 600, 20);
        kart.add(lblSayi);
        kural(txtFiltre, "S");
        kural(btnFiltre, "S");
        kural(kaydirma, "GU");
        kural(lblSayi, "A");
        add(kart);

        doldur();
    }

    // Tek kart bütün ekranı doldurur
    protected void yerlestir() {
        boyutla(kart, DIS_BOSLUK, 20, genislik() - 2 * DIS_BOSLUK, Math.max(480, getHeight() - 40));
        yukseklikAyarla(520);
    }

    // Tabloyu en yeni kayıt en üstte olacak şekilde doldurur
    private void doldur() {
        model.setRowCount(0);
        String aranan = Veri.kucuk(txtFiltre.getText().trim());
        ArrayList<String[]> satirlar = Veri.denetimOku();
        int gosterilen = 0;
        for (int i = satirlar.size() - 1; i >= 0; i--) {   // Sondan başa doğru dolaş
            String[] p = satirlar.get(i);
            if (p.length < 4) {
                continue;
            }
            String tumu = Veri.kucuk(p[1] + " " + p[2] + " " + p[3]);
            if (aranan.isEmpty() || tumu.contains(aranan)) {
                model.addRow(new Object[] { i + 1, p[0], p[1], p[2], p[3] });
                gosterilen++;
            }
        }
        lblSayi.setText("Toplam " + satirlar.size() + " kayıt, gösterilen " + gosterilen);
    }
}
