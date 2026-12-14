import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

// OranPenceresi: Faiz oranları, icra harçları, vekâlet ücreti tarifesi ve bordro oranları. Her oran geçerlilik tarihiyle saklanır;
// yeni oran yayımlanınca eskisi değiştirilmez, yeni tarihli satır eklenir. Böylece eski dönemlerin hesabı bozulmaz.
public class OranPenceresi extends JPanel {
    private DefaultTableModel model = new DefaultTableModel(new String[] { "Tür", "Geçerlilik Başlangıcı", "Değer", "Kaynak" }, 0);
    private JTable tablo = new JTable(model);
    private ArrayList<String[]> satirlar = new ArrayList<>();     // Tabloyla aynı sırada
    private JScrollPane kaydirma;
    private JLabel lblNot = Tasarim.etiket("<html>Programla gelen oranlar 13.12.2026'da resmî kaynaklardan alınmıştır. Oran "
            + "değişince \"Yeni Oran\" ile ekleyin.</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private YuvarlakButon btnYeni = Tasarim.buton("Yeni Oran", true);
    private YuvarlakButon btnDuzenle = Tasarim.buton("Düzenle", false);
    private YuvarlakButon btnSil = Tasarim.buton("Sil", false);

    public OranPenceresi() {
        setLayout(null);
        setBackground(Tasarim.KART);
        setPreferredSize(new Dimension(900, 560));
        Tasarim.tabloyuSusle(tablo);
        tablo.getColumnModel().getColumn(0).setPreferredWidth(270);
        tablo.getColumnModel().getColumn(1).setPreferredWidth(130);
        tablo.getColumnModel().getColumn(2).setPreferredWidth(170);
        tablo.getColumnModel().getColumn(3).setPreferredWidth(300);
        kaydirma = Tasarim.kaydir(tablo);
        add(btnYeni);
        add(btnDuzenle);
        add(btnSil);
        add(kaydirma);
        add(lblNot);

        // Oran bütün dosyaların hesabını etkiler; yalnızca avukatlar değiştirebilir
        boolean avukat = Veri.aktifKullanici.avukatMi();
        btnYeni.setEnabled(avukat);
        btnDuzenle.setEnabled(avukat);
        btnSil.setEnabled(avukat);
        btnYeni.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formAc(null);
            }
        });
        btnDuzenle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (secili() != null) {
                    formAc(secili());
                }
            }
        });
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sil();
            }
        });
        doldur();
    }

    // Oranlar türüne göre, her türün içinde en yeni üstte listelenir
    private void doldur() {
        model.setRowCount(0);
        satirlar.clear();
        for (String tur : Hesap.ORAN_TURLERI) {
            int baslangic = satirlar.size();
            for (String[] o : Veri.oranlar) {
                if (o[0].equals(tur)) {
                    int sira = baslangic;
                    while (sira < satirlar.size() && satirlar.get(sira)[1].compareTo(o[1]) > 0) {
                        sira++;
                    }
                    satirlar.add(sira, o);
                }
            }
        }
        for (String[] o : satirlar) {
            String deger = Hesap.dilimliMi(o[0]) ? o[2] : o[2].replace(".", ",");
            model.addRow(new Object[] { o[0], Veri.tarihYaz(o[1]), deger, o[3] });
        }
    }

    private String[] secili() {
        if (tablo.getSelectedRow() < 0) {
            Tasarim.uyari(this, "Lütfen tablodan bir oran seçin.");
            return null;
        }
        return satirlar.get(tablo.getSelectedRow());
    }

    private void formAc(String[] eski) {
        String turler = "";
        for (String t : Hesap.ORAN_TURLERI) {
            turler += (turler.isEmpty() ? "" : "|") + t;
        }
        String[][] alanlar = { { "Oran veya Tutar", "bolum", "", "" }, { "Tür", "secim*", "", turler },
            { "Geçerlilik Başlangıcı", "tarih*", "Oranın yürürlüğe girdiği gün", "" }, { "Değer", "metin*", "Örnek: 31 veya 4,55", "" },
            { "Kaynak", "uzun*", "Kanun, tebliğ veya Resmî Gazete tarihi", "" } };
        DosyaKaydi k = new DosyaKaydi(0, 0, "", "");
        if (eski != null) {
            k.yaz("Tür", eski[0]);
            k.yaz("Geçerlilik Başlangıcı", eski[1]);
            k.yaz("Değer", Hesap.dilimliMi(eski[0]) ? eski[2] : eski[2].replace(".", ","));
            k.yaz("Kaynak", eski[3]);
        }
        // Yazım hatalıysa form, yazılanlarla yeniden açılır
        while (KayitFormu.ac(this, eski == null ? "Yeni Oran" : "Oranı Düzenle", alanlar, k)) {
            String hata = kaydet(eski, k);
            if (hata.isEmpty()) {
                doldur();
                return;
            }
            Tasarim.uyari(this, hata);
        }
    }

    // Oranı listeye ve dosyaya yazar. Başarılıysa "" döner. eski: değiştirilen satır (yeni oranda null)
    static String kaydet(String[] eski, DosyaKaydi k) {
        String hata = Hesap.oranKontrol(k.oku("Tür"), k.oku("Değer"));
        if (!hata.isEmpty()) {
            return hata;
        }
        for (String[] o : Veri.oranlar) {
            if (o != eski && o[0].equals(k.oku("Tür")) && o[1].equals(k.oku("Geçerlilik Başlangıcı"))) {
                return "Bu türün aynı tarihte başlayan oranı zaten var.";
            }
        }
        String deger = Hesap.dilimliMi(k.oku("Tür")) ? k.oku("Değer") : Veri.sayiYaz(Veri.paraOku(k.oku("Değer")));
        ArrayList<String[]> eskiListe = new ArrayList<>(Veri.oranlar);
        Veri.oranlar.remove(eski);
        Veri.oranlar.add(new String[] { k.oku("Tür"), k.oku("Geçerlilik Başlangıcı"), deger, k.oku("Kaynak") });
        if (!Veri.oranlariKaydet()) {
            Veri.oranlar = eskiListe;
            return "Oran dosyaya yazılamadı.";
        }
        Veri.denetimEkle(eski == null ? "Oran eklendi" : "Oran değiştirildi", k.oku("Tür") + ", "
                + Veri.tarihYaz(k.oku("Geçerlilik Başlangıcı")) + ": " + (eski == null ? "" : eski[2] + " -> ") + deger);
        return "";
    }

    // Seçilen oranı siler. Bir türün tek oranı silinemez, yoksa hesap yapılamaz.
    private void sil() {
        String[] o = secili();
        if (o == null) {
            return;
        }
        int sayi = 0;
        for (String[] diger : Veri.oranlar) {
            sayi += diger[0].equals(o[0]) ? 1 : 0;
        }
        if (sayi == 1) {
            Tasarim.uyari(this, "Bu türün tek oranı silinemez; hesaplar yapılamaz. Yerine yenisini ekleyin veya düzenleyin.");
            return;
        }
        if (!Tasarim.onay(this, o[0] + ", " + Veri.tarihYaz(o[1]) + " tarihli oran silinsin mi?")) {
            return;
        }
        Veri.oranlar.remove(o);
        if (Veri.oranlariKaydet()) {
            Veri.denetimEkle("Oran silindi", o[0] + ", " + Veri.tarihYaz(o[1]) + ": " + o[2]);
        } else {
            Veri.oranlar.add(o);
        }
        doldur();
    }

    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        btnYeni.setBounds(24, 18, 120, 36);
        btnDuzenle.setBounds(152, 18, 100, 36);
        btnSil.setBounds(260, 18, 70, 36);
        lblNot.setBounds(346, 8, w - 370, 56);
        kaydirma.setBounds(24, 68, w - 48, h - 68 - 24);
    }

    public static void ac(Component sahip) {
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), "Oranlar: Faiz, Harç, Tarife ve Bordro", Dialog.ModalityType.APPLICATION_MODAL);
        KayitFormu.pencereHazirla(pencere, new OranPenceresi());
        pencere.pack();
        pencere.setMinimumSize(new Dimension(700, 400));
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.setVisible(true);
    }
}
