import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

// ListePaneli: Görevler ekranının tek menüsü. En üstte sabitlenen satırlar, sonra hazır bölümler, çizginin altında
// favoriler ile kişinin klasör ve listeleri vardır. Bir satıra tıklanınca ortada yalnızca o satırın görevleri görünür.
// Satıra sağ tıklayınca veya seçili satırdaki "..." butonuyla ad değiştirilir, satır sabitlenir, liste eklenir ya da silinir.
public class ListePaneli extends YuvarlakPanel {
    private static final Font SIMGE_YAZISI = new Font("Segoe MDL2 Assets", Font.PLAIN, 16);   // Windows 10 simge yazı tipi
    private static final Font OK_YAZISI = new Font("Segoe MDL2 Assets", Font.PLAIN, 10);
    private static final Color SECILI_GRI = Tasarim.renk("EEEFF3", "2B374A");
    private static final Color AYRAC = Tasarim.renk("C4CCD8", "46546A");
    private static final int SATIR_BOYU = 30;
    private static final int SATIR_ARASI = 32;
    // Hazır bölümlerin kısa kodları, paneldeki sırasıyla
    private static final String[] BOLUMLER = { "tum", "geciken", "onay", "bugun", "hafta", "bana", "atadigim",
        "tamamlanan", "tamamlanmayan" };

    private GorevlerEkrani ekran;
    private GorevListesi secili;
    private boolean kapali = false;             // true: panel daraltılmış, yalnızca açma butonu görünür
    private boolean klasorlerAcik = true;
    private JPanel satirlar = new JPanel(null);
    private JScrollPane kaydirma;
    private JLabel lblBaslik;
    private YuvarlakButon btnDaralt;

    public ListePaneli(final GorevlerEkrani ekran) {
        super(Tasarim.KART, Tasarim.KENAR, 16, true);
        this.ekran = ekran;
        secili = Veri.hazirBolum("tum");      // Açılışta bütün açık görevler görünsün

        lblBaslik = Tasarim.etiket("GÖREVLER", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        add(lblBaslik);
        btnDaralt = simgeButonu("\uE89F", "Paneli daralt veya aç");
        add(btnDaralt);
        btnDaralt.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kapali = !kapali;
                ekran.yerlestir();
            }
        });

        satirlar.setBackground(Tasarim.KART);
        kaydirma = new JScrollPane(satirlar);
        kaydirma.setBorder(null);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        add(kaydirma);
    }

    public GorevListesi getSecili() { return secili; }
    public boolean kapaliMi() { return kapali; }

    // Satırı seçer ve ortadaki listeyi ona göre açar
    void sec(GorevListesi l) {
        secili = l;
        ekran.listeSecildi(l);
    }

    // Panelin yerini ve boyutunu ayarlar, içindekileri buna göre yerleştirir
    public void boyutla(int x, int y, int genislik, int yukseklik) {
        setBounds(x, y, genislik, yukseklik);
        lblBaslik.setVisible(!kapali);
        kaydirma.setVisible(!kapali);
        btnDaralt.setText(kapali ? "\uE8A0" : "\uE89F");
        btnDaralt.setBounds(genislik - 46, 10, 36, 34);
        lblBaslik.setBounds(24, 10, genislik - 80, 34);      // Daraltma butonuyla aynı hizada
        kaydirma.setBounds(8, 48, genislik - 16, yukseklik - 62);
        kaydirma.validate();
    }

    // Panelin bütün satırlarını yeniden çizer
    public void ciz() {
        satirlar.removeAll();
        int y = 0;

        // Sabitlenen satırlar en üstte, kendi başlığı altında durur; aşağıdaki asıl yerlerinde tekrar gösterilmez
        ArrayList<GorevListesi> sabitler = Veri.sabitListeler();
        if (!sabitler.isEmpty()) {
            JLabel lblSabit = Tasarim.etiket("SABİTLENENLER", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
            lblSabit.setBounds(16, y, icGenislik() - 20, 24);
            satirlar.add(lblSabit);
            y += 26;
            for (GorevListesi l : sabitler) {
                satirEkle(l, 4, y);
                y += SATIR_ARASI;
                if (l.klasorMu()) {
                    y = klasorListeleriniEkle(l, y);
                }
            }
            y = ayracEkle(y);
        }

        for (String kod : BOLUMLER) {
            GorevListesi bolum = Veri.hazirBolum(kod);
            if (bolum != null && !bolum.isSabit()) {        // "Onay Bekleyenler" yalnız Kurucu Avukat'ta vardır
                satirEkle(bolum, 4, y);
                y += SATIR_ARASI;
            }
        }
        y = ayracEkle(y);            // Hazır bölümler ile kişinin kendi düzeni arasında

        if (!Veri.favorilerim().isSabit()) {
            satirEkle(Veri.favorilerim(), 4, y);
            y += SATIR_ARASI;
        }
        if (!Veri.hazirBolum("listeler").isSabit()) {
            satirEkle(Veri.hazirBolum("listeler"), 4, y);
            y += SATIR_ARASI;
        }
        y = klasorBasligiEkle(y + 4);
        if (klasorlerAcik) {
            for (GorevListesi klasor : Veri.listelerim("Klasör", 0)) {
                if (!klasor.isSabit()) {
                    satirEkle(klasor, 4, y);
                    y = klasorListeleriniEkle(klasor, y + SATIR_ARASI);
                }
            }
        }
        satirlar.setPreferredSize(new Dimension(icGenislik(), y + 4));
        satirlar.revalidate();
        satirlar.repaint();
    }

    // Klasörün içindeki (ayrıca sabitlenmemiş) listeleri girintili yazar; sonraki satırın yerini döndürür
    private int klasorListeleriniEkle(GorevListesi klasor, int y) {
        for (GorevListesi l : Veri.listelerim("Liste", klasor.getId())) {
            if (!l.isSabit()) {
                satirEkle(l, 24, y);
                y += SATIR_ARASI;
            }
        }
        return y;
    }

    // Bölümler arasındaki ayraç çizgi; sonraki satırın yerini döndürür
    private int ayracEkle(int y) {
        JPanel ayrac = new JPanel();
        ayrac.setBackground(AYRAC);
        ayrac.setBounds(4, y + 6, icGenislik() - 4, 2);
        satirlar.add(ayrac);
        return y + 16;
    }

    private int icGenislik() {
        return kaydirma.getWidth() - 18;        // Kaydırma çubuğunun yeri düşülür
    }

    // "KLASÖRLER" başlığı: tıklanınca klasörler gizlenir/açılır, sağ tıklanınca adı değiştirilir.
    // Sağında klasörleri gizleyen ok, yeni klasör ve yeni liste butonları vardır.
    private int klasorBasligiEkle(int y) {
        final GorevListesi baslik = Veri.klasorBasligi();
        final YuvarlakButon btnBaslik = new YuvarlakButon(baslik.getAd(), null, null, Tasarim.SOLUK_YAZI);
        btnBaslik.setFont(Tasarim.KUCUK_KALIN);
        btnBaslik.setHorizontalAlignment(SwingConstants.LEFT);
        btnBaslik.setMargin(new Insets(0, 12, 0, 0));
        btnBaslik.setToolTipText(baslik.getAd() + " (sağ tık: yeniden adlandır)");
        btnBaslik.setBounds(4, y, icGenislik() - 108, 32);
        btnBaslik.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                klasorlerAcik = !klasorlerAcik;
                ciz();
            }
        });
        btnBaslik.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {       // Sağ tık
                    JPopupMenu menu = new JPopupMenu();
                    menuOgesi(menu, "Yeniden Adlandır", new ActionListener() {
                        public void actionPerformed(ActionEvent e) {
                            yenidenAdlandir(baslik);
                        }
                    });
                    menu.show(btnBaslik, e.getX(), e.getY());
                }
            }
        });
        satirlar.add(btnBaslik);

        YuvarlakButon btnOk = simgeButonu(klasorlerAcik ? "\uE70D" : "\uE76C", "Klasörleri gizle veya göster");
        btnOk.setFont(OK_YAZISI);
        btnOk.setBounds(icGenislik() - 100, y, 30, 32);
        btnOk.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                klasorlerAcik = !klasorlerAcik;
                ciz();
            }
        });
        satirlar.add(btnOk);

        YuvarlakButon btnKlasor = simgeButonu("\uE8F4", "Yeni klasör");
        btnKlasor.setBounds(icGenislik() - 68, y, 32, 32);
        btnKlasor.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                klasorEkle();
            }
        });
        satirlar.add(btnKlasor);

        YuvarlakButon btnListe = simgeButonu("\uE710", "Yeni liste");
        btnListe.setBounds(icGenislik() - 34, y, 32, 32);
        btnListe.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                listeEkle(null);
            }
        });
        satirlar.add(btnListe);
        return y + 36;
    }

    // Tek satır: ad + görev sayısı. Seçili satırın sağında "..." butonu ve kırmızı çizgi vardır.
    private void satirEkle(final GorevListesi l, int girinti, int y) {
        boolean seciliMi = l == secili;
        int satirGenislik = icGenislik() - girinti - (seciliMi ? 40 : 0);

        final YuvarlakButon satir = new YuvarlakButon("", seciliMi ? SECILI_GRI : null, null, Tasarim.YAZI);
        satir.setLayout(null);
        satir.setBounds(girinti, y, satirGenislik, SATIR_BOYU);
        int sayi = Veri.bolumSayisi(l);
        satir.getAccessibleContext().setAccessibleName(l.getAd() + ", " + sayi + " görev");
        satir.setToolTipText(aciklama(l) + " (sağ tık: sabitle, yeniden adlandır" + (l.listeMi() || l.klasorMu() ? ", sil)" : ")"));

        satir.add(yazi(l.getAd(), seciliMi ? Tasarim.KALIN : Tasarim.YAZI_TIPI,
                l.klasorMu() ? Tasarim.SOLUK_YAZI : Tasarim.YAZI, 12, satirGenislik - 50));
        JLabel lblSayi = yazi(sayi == 0 ? "" : "" + sayi, Tasarim.KUCUK, Tasarim.SOLUK_YAZI, satirGenislik - 40, 32);
        lblSayi.setHorizontalAlignment(SwingConstants.RIGHT);
        satir.add(lblSayi);

        satir.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sec(l);
            }
        });
        satir.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {       // Sağ tık
                    menuOlustur(l).show(satir, e.getX(), e.getY());
                }
            }
        });
        satirlar.add(satir);

        if (seciliMi) {
            final YuvarlakButon btnMenu = simgeButonu("\uE712", "Sabitle, yeniden adlandır ve diğer işlemler");
            btnMenu.setBounds(girinti + satirGenislik + 2, y, 32, SATIR_BOYU);
            btnMenu.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    menuOlustur(l).show(btnMenu, 0, btnMenu.getHeight());
                }
            });
            satirlar.add(btnMenu);
            JPanel cizgi = new JPanel();
            cizgi.setBackground(Tasarim.KIRMIZI);
            cizgi.setBounds(icGenislik() - 3, y, 3, SATIR_BOYU);
            satirlar.add(cizgi);
        }
    }

    // Satırın menüsü: hazır bölümde yalnız sabitleme ve yeniden adlandırma, klasör ve listede ekleme/silme de vardır
    JPopupMenu menuOlustur(final GorevListesi l) {
        JPopupMenu menu = new JPopupMenu();
        menuOgesi(menu, l.isSabit() ? "Sabitlemeyi Kaldır" : "En Üste Sabitle", new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Veri.listeSabitDegistir(l);      // Yazılamazsa Veri sınıfı hatayı gösterir
                ciz();
                if (l.isSabit()) {
                    kaydirma.getVerticalScrollBar().setValue(0);      // Sabitlenen satır en üstte görünsün
                }
            }
        });
        menuOgesi(menu, "Yeniden Adlandır", new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                yenidenAdlandir(l);
            }
        });
        if (l.klasorMu()) {
            menuOgesi(menu, "Bu Klasöre Liste Ekle", new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    listeEkle(l);
                }
            });
        }
        if (l.klasorMu() || l.listeMi()) {
            menuOgesi(menu, l.klasorMu() ? "Klasörü Sil" : "Listeyi Sil", new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    sil(l);
                }
            });
        }
        return menu;
    }

    static void menuOgesi(JPopupMenu menu, String metin, ActionListener islem) {
        JMenuItem oge = new JMenuItem(metin);
        oge.setFont(Tasarim.YAZI_TIPI);
        oge.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 12));
        oge.addActionListener(islem);
        menu.add(oge);
    }

    private void yenidenAdlandir(GorevListesi l) {
        String yeniAd = (String) JOptionPane.showInputDialog(Tasarim.pencere(this), "Yeni ad (en çok 40 karakter):",
                "Yeniden Adlandır", JOptionPane.PLAIN_MESSAGE, null, null, l.getAd());
        if (yeniAd == null || yeniAd.trim().equals(l.getAd())) {
            return;                             // Vazgeçildi veya ad değişmedi
        }
        sonucuGoster(Veri.listeAdiDegistir(l, yeniAd.trim()));
    }

    // Adını sorup yeni klasör ekler. Eklenen klasörü, vazgeçilirse veya ad uygun değilse null döner.
    GorevListesi klasorEkle() {
        String ad = (String) JOptionPane.showInputDialog(Tasarim.pencere(this), "Klasör adı (en çok 40 karakter):",
                "Yeni Klasör", JOptionPane.PLAIN_MESSAGE, null, null, "");
        if (ad == null) {
            return null;
        }
        klasorlerAcik = true;
        String hata = Veri.listeEkle(ad.trim(), 0);
        sonucuGoster(hata);
        if (!hata.isEmpty()) {
            return null;
        }
        ArrayList<GorevListesi> klasorler = Veri.listelerim("Klasör", 0);
        return klasorler.get(klasorler.size() - 1);      // Yeni klasör sona eklenir
    }

    // Yeni liste: ad ve içine konacağı klasör sorulur. klasor verilmişse kutuda o seçili gelir.
    private void listeEkle(GorevListesi klasor) {
        ArrayList<GorevListesi> klasorler = Veri.listelerim("Klasör", 0);
        if (klasorler.isEmpty()) {
            Tasarim.uyari(this, "Liste bir klasörün içinde durur. Önce \"Yeni klasör\" butonuyla klasör ekleyin.");
            return;
        }
        JTextField txtAd = Tasarim.metinKutusu();
        JComboBox<String> cmbKlasor = Tasarim.secimKutusu(new String[0]);
        for (GorevListesi k : klasorler) {
            cmbKlasor.addItem(k.getAd());
        }
        if (klasor != null) {
            cmbKlasor.setSelectedIndex(klasorler.indexOf(klasor));
        }
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        panel.setPreferredSize(new Dimension(300, 140));
        panel.add(Tasarim.etiket("Liste adı (en çok 40 karakter)", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI));
        panel.add(txtAd);
        panel.add(Tasarim.etiket("Klasör", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI));
        panel.add(cmbKlasor);
        int cevap = JOptionPane.showConfirmDialog(Tasarim.pencere(this), panel, "Yeni Liste",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (cevap == JOptionPane.OK_OPTION) {
            klasorlerAcik = true;
            sonucuGoster(Veri.listeEkle(txtAd.getText().trim(), klasorler.get(cmbKlasor.getSelectedIndex()).getId()));
        }
    }

    private void sil(GorevListesi l) {
        String soru = l.klasorMu() ? "\"" + l.getAd() + "\" klasörü içindeki listelerle birlikte silinsin mi?"
                : "\"" + l.getAd() + "\" listesi silinsin mi?";
        if (!Tasarim.onay(this, soru + "\nİçindeki görevler silinmez, yalnızca listesiz kalır.")) {
            return;
        }
        String hata = Veri.listeSil(l);
        if (!Veri.listeler.contains(secili)) {
            sec(Veri.hazirBolum("tum"));      // Seçili satır silindi
        }
        sonucuGoster(hata);
    }

    // Hata varsa gösterir, yoksa ekranı yeni hâliyle çizer
    private void sonucuGoster(String hata) {
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        ekran.listelerDegisti();
    }

    // ---------------- Küçük çizim yardımcıları ----------------

    private static YuvarlakButon simgeButonu(String simge, String aciklama) {
        YuvarlakButon btn = new YuvarlakButon(simge, null, null, Tasarim.SOLUK_YAZI);
        btn.setFont(SIMGE_YAZISI);
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setToolTipText(aciklama);
        btn.getAccessibleContext().setAccessibleName(aciklama);
        return btn;
    }

    private static JLabel yazi(String metin, Font font, Color renk, int x, int genislik) {
        JLabel lbl = Tasarim.etiket(metin, font, renk);
        lbl.setBounds(x, 0, genislik, SATIR_BOYU);
        return lbl;
    }

    // Bölümün hangi görevleri gösterdiğini anlatan cümle (satırın ipucunda ve ortadaki başlığın altında görünür)
    static String aciklama(GorevListesi l) {
        if (l.klasorMu()) {
            return "Bu klasöre ve içindeki listelere koyduğunuz görevler";
        }
        if (l.favoriMi()) {
            return "Yıldızına tıkladığınız görevler";
        }
        if (l.listeMi()) {
            return "Bu listeye koyduğunuz görevler";
        }
        switch (l.getSimge()) {
            case "geciken":
                return "Bürodaki herkesin günü geçmiş, sonuçlanmamış görevleri";
            case "onay":
                return "Bürodaki herkesin onay bekleyen görevleri";
            case "bugun":
                return "Bürodaki herkesin günü bugün olan görevleri";
            case "hafta":
                return "Bürodaki herkesin bugünden 1 hafta sonrasına kadar olan görevleri";
            case "bana":
                return "Sorumlusu siz olan görevler (kendinize yazdıklarınız dahil)";
            case "atadigim":
                return "Sizin başkalarına verdiğiniz görevler";
            case "tamamlanan":
                return "Bürodaki herkesin tamamlanan görevleri";
            case "tamamlanmayan":
                return "Bürodaki herkesin \"tamamlanmadı\" olarak kapatılan görevleri";
            case "listeler":
                return "Klasör ve listelerinize koyduğunuz bütün görevler";
            default:
                return "Bürodaki herkesin açık görevleri (onay bekleyenler dahil)";
        }
    }
}
