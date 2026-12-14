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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

// IzinPenceresi: Bir personelin izinleri. Onaylanan yıllık izinler kalan izinden düşülür ve izin takvimde görünür.
public class IzinPenceresi extends JPanel {
    private DosyaKaydi personel;
    private DefaultTableModel model = new DefaultTableModel(new String[] { "İzin Türü", "Başlangıç", "Bitiş", "Gün", "Durum", "Açıklama" }, 0);
    private JTable tablo = new JTable(model);
    private ArrayList<DosyaKaydi> satirlar = new ArrayList<>();        // Tabloyla aynı sırada
    private JScrollPane kaydirma;
    private JLabel lblOzet = Tasarim.etiket("", Tasarim.KALIN, Tasarim.YAZI);
    private YuvarlakButon btnYeni = Tasarim.buton("Yeni İzin", true);
    private YuvarlakButon btnDuzenle = Tasarim.buton("Düzenle", false);
    private YuvarlakButon btnSil = Tasarim.buton("Sil", false);
    private YuvarlakButon btnOnayla = Tasarim.buton("Onayla", false);
    private YuvarlakButon btnReddet = Tasarim.buton("Reddet", false);

    public IzinPenceresi(DosyaKaydi personel) {
        this.personel = personel;
        setLayout(null);
        setBackground(Tasarim.KART);
        setPreferredSize(new Dimension(820, 460));
        Tasarim.tabloyuSusle(tablo);
        int[] genislikler = { 170, 100, 100, 60, 120, 230 };
        for (int i = 0; i < genislikler.length; i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
        kaydirma = Tasarim.kaydir(tablo);
        add(btnYeni);
        add(btnDuzenle);
        add(btnSil);
        // Onay ve ret Kurucu Avukat'ındır; diğer kullanıcılar butonları görmez
        btnOnayla.setVisible(PersonelKurallari.izinOnaylayabilirMi(personel));
        btnReddet.setVisible(PersonelKurallari.izinOnaylayabilirMi(personel));
        add(btnOnayla);
        add(btnReddet);
        btnOnayla.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sonuclandir("Onaylandı");
            }
        });
        btnReddet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sonuclandir("Reddedildi");
            }
        });
        add(lblOzet);
        add(kaydirma);
        btnSil.setEnabled(Veri.aktifKullanici.avukatMi());
        btnSil.setToolTipText("Silme avukat yetkisi ister");
        btnYeni.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formAc(null);
            }
        });
        btnDuzenle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                DosyaKaydi k = secili();
                if (k != null) {
                    formAc(k);
                }
            }
        });
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sil();
            }
        });
        tablo.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablo.rowAtPoint(e.getPoint()) >= 0) {
                    formAc(secili());
                }
            }
        });
        doldur();
    }

    // İzinler başlangıç tarihine göre, en yenisi üstte
    private void doldur() {
        satirlar.clear();
        model.setRowCount(0);
        for (DosyaKaydi k : Veri.modulKayitlari(Veri.IZIN_KAYDI)) {
            if (k.oku("Personel").equals("#" + personel.getId())) {
                int sira = 0;
                while (sira < satirlar.size() && satirlar.get(sira).oku("Başlangıç Tarihi").compareTo(k.oku("Başlangıç Tarihi")) > 0) {
                    sira++;
                }
                satirlar.add(sira, k);
            }
        }
        for (DosyaKaydi k : satirlar) {
            model.addRow(new Object[] { k.oku("İzin Türü"), Veri.tarihYazBos(k.oku("Başlangıç Tarihi")), Veri.tarihYazBos(k.oku("Bitiş Tarihi")),
                DosyaKurallari.izinGunu(k), k.oku("Durum"), k.oku("Açıklama").replace("\n", " ") });
        }
        int[] d = DosyaKurallari.izinDurumu(personel, null);
        lblOzet.setText(personel.oku("İşe Giriş Tarihi").isEmpty() ? "Yıllık izin: işe giriş tarihi girilmediği için hesaplanamıyor" : "Yıllık izin: " + d[0] + " gün hak edildi, " + d[1] + " gün kullanıldı, " + d[2] + " gün kaldı");
    }

    private DosyaKaydi secili() {
        if (tablo.getSelectedRow() < 0) {
            Tasarim.uyari(this, "Lütfen tablodan bir izin seçin.");
            return null;
        }
        return satirlar.get(tablo.getSelectedRow());
    }

    // izin: düzenlenen kayıt (yeni izinde null)
    private void formAc(DosyaKaydi izin) {
        boolean yeni = (izin == null);
        DosyaKaydi k = yeni ? new DosyaKaydi(0, Veri.IZIN_KAYDI, Veri.aktifKullanici.getKullaniciAdi(), Veri.simdi()) : izin;
        if (yeni) {
            k.yaz("Personel", "#" + personel.getId());
        }
        DosyaKaydi eski = k.kopya();
        if (!KayitFormu.ac(this, "İzin - " + personel.oku("Ad Soyad"), Alanlar.liste(Veri.IZIN_KAYDI), k) || k.degisenler(eski).isEmpty()) {
            return;
        }
        if (yeni) {
            DosyaKaydi kayit = new DosyaKaydi(Veri.yeniId(), Veri.IZIN_KAYDI, k.getEkleyen(), k.getZaman());
            kayit.alanlariAl(k);
            Veri.dosyalar.add(kayit);
            k = kayit;
        }
        String sorun = DosyaEkrani.kaydet(k, yeni ? null : eski, yeni ? "izin eklendi" : "izin güncellendi");
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
        }
        doldur();
    }

    // Seçili izni onaylar veya reddeder. Onayda kurallar yeniden denetlenir: talepten sonra kalan izin değişmiş olabilir.
    private void sonuclandir(String durum) {
        DosyaKaydi k = secili();
        if (k == null) {
            return;
        }
        if (k.oku("Durum").equals(durum)) {
            Tasarim.uyari(this, "Bu izin zaten \"" + durum + "\".");
            return;
        }
        DosyaKaydi deneme = k.kopya();
        deneme.yaz("Durum", durum);
        String sorun = DosyaKurallari.kuralKontrol(deneme);
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
            return;
        }
        String soru = DosyaKurallari.dikkatSorusu(deneme);
        if (!soru.isEmpty() && !Tasarim.onay(this, soru + "\n\nYine de onaylansın mı?")) {
            return;
        }
        DosyaKaydi eski = k.kopya();
        k.alanlariAl(deneme);
        sorun = DosyaEkrani.kaydet(k, eski, durum.equals("Onaylandı") ? "izin onaylandı" : "izin reddedildi");
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
        }
        doldur();
    }

    // Seçilen izni siler. Onaylanmış izni yalnızca Kurucu Avukat silebilir.
    private void sil() {
        DosyaKaydi k = secili();
        if (k != null && k.oku("Durum").equals("Onaylandı") && !PersonelKurallari.izinOnaylayabilirMi(personel)) {
            Tasarim.uyari(this, "Onaylanmış izni yalnızca Kurucu Avukat silebilir.");
            return;
        }
        if (k == null || !Tasarim.onay(this, DosyaEkrani.kisaAd(k) + " silinsin mi? Bu işlem geri alınamaz.")) {
            return;
        }
        Veri.dosyalar.remove(k);
        if (!Veri.dosyalariKaydet()) {
            Veri.dosyalar.add(k);
            return;
        }
        TakvimBagi.takvimdenSil(k);
        Veri.denetimEkle("Personel İzni: kayıt silindi", "No " + k.getId() + " - " + DosyaEkrani.kisaAd(k));
        doldur();
    }

    // Pencerenin boyutu değişince butonları ve tabloyu yeniden yerleştirir.
    public void doLayout() {
        int w = getWidth();
        btnYeni.setBounds(24, 18, 110, 36);
        btnDuzenle.setBounds(142, 18, 100, 36);
        btnSil.setBounds(250, 18, 70, 36);
        btnOnayla.setBounds(w - 24 - 198, 18, 95, 36);
        btnReddet.setBounds(w - 24 - 95, 18, 95, 36);
        lblOzet.setBounds(24, 62, w - 48, 24);
        kaydirma.setBounds(24, 94, w - 48, getHeight() - 94 - 24);
    }

    public static void ac(Component sahip, DosyaKaydi personel) {
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), "İzinler - " + personel.oku("Ad Soyad"), Dialog.ModalityType.APPLICATION_MODAL);
        KayitFormu.pencereHazirla(pencere, new IzinPenceresi(personel));
        pencere.pack();
        pencere.setMinimumSize(new Dimension(760, 320));
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.setVisible(true);
    }
}
