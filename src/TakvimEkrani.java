import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

// TakvimEkrani: Aylık takvim, seçili güne hatırlatma ekleme, günlük ajanda listesi,
// açıklama paneli ve fotoğraf/belge görseli paneli. Geniş pencerede üstte takvim, form ve (alt alta) iki panel yan yana
// durur; dar pencerede takvim üstte, form ile iki panel altında kalır. Ajanda listesi hepsinin altındadır.
// Aktif görevler Görevler modülünden doğrudan okunur (otomatik senkronizasyon).
public class TakvimEkrani extends EsnekEkran {
    private AnaPencere ana;
    private LocalDate gosterilenAy;            // Takvimde gösterilen ayın 1. günü
    private LocalDate seciliGun;               // Kullanıcının tıkladığı gün
    private String filtre = "Tümü";
    private boolean tumGunler = false;         // true: sekmeye uyan bütün kayıtlar, false: yalnız seçili günün kayıtları
    private boolean listeTemizlendi = false;   // "Temizle"ye basıldı: bir gün, sekme veya filtre seçilene kadar liste boş kalır
    private Gorev seciliKayit;                 // Açıklama/fotoğraf panelinde gösterilen ajanda kaydı veya görev
    private AjandaKaydi duzenlenenKayit;       // "Güncelle" ile forma alınan kayıt (yeni kayıtta null)

    // Formdaki dosya listesi: önce kayıtta zaten duran dosyalar (yalnız güncellemede), sonra yeni seçilenler gelir
    private ArrayList<String> mevcutEkler = new ArrayList<>();
    private ArrayList<String> cikarilanEkler = new ArrayList<>();  // Güncellemede listeden çıkarılan kayıtlı dosyalar
    private ArrayList<File> yeniDosyalar = new ArrayList<>();
    private DefaultListModel<String> dosyaModeli = new DefaultListModel<>();
    private ArrayList<String> kullaniciAdlari = new ArrayList<>(); // Sorumlu kutusundaki sıraya karşılık gelen kullanıcı adları

    private static final String[] FILTRELER = { "Tümü", "Not & Alarm", "Duruşmalar", "Son Süreler", "İzinler", "Görevlerim" };
    private static final int KART_YUKSEKLIK = 660;               // Takvim ve form kartının yüksekliği
    private static final int SATIR_YUKSEKLIK = 108;               // Listedeki bir kaydın yüksekliği
    private static final int BUTON_GENISLIK = 336;                // Satırın sağındaki iki buton sütununun toplam genişliği
    private static final int LISTE_EN_COK = 5 * (SATIR_YUKSEKLIK + 10);   // Listede aynı anda görünen en büyük yükseklik; fazlası kaydırılır
    private static final int KART_Y = 130;                        // Takvim ve form kartının başladığı yer
    private static final int FORM_GENISLIK = 388;
    private static final int[] FILTRE_GENISLIK = { 186, 170, 170, 128, 128, 100, 100, 78 };   // Filtre kutularının geniş penceredeki ölçüleri
    private static final String[] DURUM_FILTRESI = { "Tüm durumlar", "Aktif", "Onay Bekliyor", "Gecikmiş" };
    private static final String[] TARIH_FILTRESI = { "Tüm tarihler", "Bugün", "Bu hafta", "Bu ay", "Elle yazılan" };
    private static final String[] GUN_ADLARI = { "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz" };

    // Bileşenler
    private JLabel lblAlarm;
    private YuvarlakButon[] filtreButonlari = new YuvarlakButon[FILTRELER.length];
    private JLabel lblAy;
    private TakvimGunu[] gunButonlari = new TakvimGunu[42];         // En çok 6 hafta x 7 gün
    private int haftaSayisi = 6;                // Gösterilen ayın takvimdeki satır sayısı
    private JLabel lblFormTarih;
    private JLabel lblFormBaslik;
    private JTextField txtBaslik;
    private JComboBox<String> cmbSorumlu;
    private JTextField txtSaat;
    private JComboBox<String> cmbAlarm;
    private JTextField txtAlarmMiktar;         // Yalnızca "Diğer (kendim gireyim)" seçiliyken görünür
    private JComboBox<String> cmbAlarmBirim;
    private JLabel lblAlarmOnce;
    private JScrollPane aciklamaKaydirma;
    private JTextArea txtAciklama;
    private JTextArea txtKontrol;
    private JList<String> lstDosyalar;
    private YuvarlakButon btnKaydet;
    private YuvarlakButon btnVazgec;
    private YuvarlakPanel takvimKart;
    private YuvarlakPanel formKart;
    private JLabel[] gunAdlari = new JLabel[7];
    private JLabel lblRenkler;
    private YuvarlakButon btnBugun;
    private YuvarlakButon btnOnceki;
    private YuvarlakButon btnSonraki;
    private ArrayList<JLabel> filtreEtiketleri = new ArrayList<>();      // Filtre satırındaki 8 etiket ve altlarındaki 8 kutu
    private ArrayList<JComponent> filtreKutulari = new ArrayList<>();
    private int listeY;                        // Ajanda listesi kartının başladığı yer
    private int satirY = 130;                  // Liste kartında satırların başladığı yer (filtre iki satıra inerse artar)
    private YuvarlakPanel listeKart;
    private JLabel lblListeBaslik;
    private JLabel lblBilgi;
    // Liste kartındaki filtre satırı
    private JTextField txtAra;
    private JComboBox<String> cmbAtayan;
    private JComboBox<String> cmbSorumluFiltre;
    private JComboBox<String> cmbDurum;
    private JComboBox<String> cmbTarih;
    private JTextField txtIlkTarih;
    private JTextField txtSonTarih;
    private JLabel lblIlkTarih;
    private JLabel lblSonTarih;
    private YuvarlakButon btnFiltreTemizle;
    private ArrayList<String> filtreKisileri = new ArrayList<>(); // Atayan ve Sorumlu kutularındaki sıraya karşılık gelen adlar; ilki "" (herkes)
    private LocalDate ilkTarih;                // Filtredeki tarih aralığı; boşsa veya hatalı yazıldıysa null
    private LocalDate sonTarih;
    private boolean filtreDegisiyor = false;   // Kutular program tarafından doldurulurken liste boşuna yenilenmesin
    private YuvarlakButon btnTumGunler;
    private JPanel satirPaneli;
    private JScrollPane listeKaydirma;         // Liste uzunsa satırlar bunun içinde kaydırılır
    private YuvarlakPanel aciklamaKart;
    private YuvarlakPanel gorselKart;
    private JLabel lblAciklamaTarih;
    private JLabel lblAtama;                 // Formda atama tarihi ve saati
    private JTextArea txtAciklamaGoster;
    private JLabel lblGorsel;

    public TakvimEkrani(AnaPencere ana) {
        this.ana = ana;
        seciliGun = LocalDate.now();
        gosterilenAy = seciliGun.withDayOfMonth(1);

        // ---- Üst kısım: aktif alarm rozeti, açıklama ve filtre butonları ----
        lblAlarm = Tasarim.etiket("", Tasarim.KUCUK_KALIN, Tasarim.KIRMIZI);
        lblAlarm.setOpaque(true);
        lblAlarm.setBackground(Tasarim.KIRMIZI_ACIK);
        lblAlarm.setHorizontalAlignment(SwingConstants.CENTER);
        lblAlarm.setBounds(24, 16, 130, 24);
        add(lblAlarm);
        lblBilgi = Tasarim.etiket("", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
        lblBilgi.setBounds(24, 46, 900, 22);
        add(lblBilgi);

        int x = 24;
        for (int i = 0; i < FILTRELER.length; i++) {
            final String secilen = FILTRELER[i];
            YuvarlakButon btn = Tasarim.buton(FILTRELER[i], false);
            btn.setFont(Tasarim.YAZI_TIPI);
            int genislik = btn.getPreferredSize().width + 6;
            btn.setBounds(x, 78, genislik, 36);
            x += genislik + 8;
            btn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    filtre = secilen;
                    listeTemizlendi = false;
                    tumGunler = true;       // Sekmeye tıklanınca bütün tarihlerdeki kayıtlar listelenir
                    listeyiBasaSar();
                    yenile();
                }
            });
            filtreButonlari[i] = btn;
            add(btn);
        }

        takvimKartiOlustur();
        formKartiOlustur();

        // ---- Ajanda listesi kartı (yüksekliği kayıt sayısına göre yenile() içinde ayarlanır) ----
        listeKart = Tasarim.kart(24, 810, 1160, 200);
        lblListeBaslik = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
        listeKart.add(lblListeBaslik);
        btnTumGunler = new YuvarlakButon("Tüm Günleri Listele", null, null, Tasarim.MAVI_YAZI);
        btnTumGunler.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tumGunler = listeTemizlendi || !tumGunler;
                listeTemizlendi = false;
                listeyiBasaSar();
                yenile();
            }
        });
        listeKart.add(btnTumGunler);
        filtreSatiriOlustur();
        satirPaneli = new JPanel(null);
        satirPaneli.setOpaque(false);
        listeKart.add(satirPaneli);
        listeKaydirma = new JScrollPane();
        listeKaydirma.setBorder(null);
        listeKaydirma.setOpaque(false);
        listeKaydirma.getViewport().setOpaque(false);
        listeKaydirma.getVerticalScrollBar().setUnitIncrement(32);
        listeKart.add(listeKaydirma);
        add(listeKart);

        aciklamaVeGorselKartlariOlustur();
        yenile();
    }

    // ======================================================================
    //  YERLEŞİM (pencere boyutu değişince yeniden hesaplanır)
    // ======================================================================
    protected void yerlestir() {
        int ic = genislik() - 2 * DIS_BOSLUK;
        lblBilgi.setBounds(DIS_BOSLUK, 46, ic, 22);

        int panelX;                  // Açıklama ve fotoğraf panellerinin yeri: her zaman formun sağında, alt alta
        int panelY;
        if (ic >= 1110) {
            // Geniş: takvim | form | paneller
            int kalan = ic - FORM_GENISLIK - 2 * ARA;
            int panelGenislik = Math.max(290, Math.min(620, kalan * 36 / 100));
            int takvimGenislik = kalan - panelGenislik;
            takvimiYerlestir(takvimGenislik, KART_YUKSEKLIK);
            formKart.setLocation(DIS_BOSLUK + takvimGenislik + ARA, KART_Y);
        } else {
            // Dar: takvim üstte tek başına, altında form | paneller
            takvimiYerlestir(ic, 560);
            formKart.setLocation(DIS_BOSLUK, KART_Y + 560 + ARA);
        }
        panelX = formKart.getX() + FORM_GENISLIK + ARA;
        panelY = formKart.getY();
        int panelGenislik = DIS_BOSLUK + ic - panelX;
        int panelBoyu = (KART_YUKSEKLIK - ARA) / 2;
        boyutla(aciklamaKart, panelX, panelY, panelGenislik, panelBoyu);
        boyutla(gorselKart, panelX, panelY + panelBoyu + ARA, panelGenislik, panelBoyu);

        listeY = formKart.getY() + KART_YUKSEKLIK + 20;
        lblListeBaslik.setBounds(22, 18, ic - 250, 24);
        btnTumGunler.setBounds(ic - 210, 14, 190, 32);
        filtreyiYerlestir(ic - 44);
        listeyiDoldur();             // Satırların genişliği değişti
        panelleriDoldur();           // Fotoğraf yeni boyuta göre ölçeklenir
    }

    // Ay takvimini verilen boyuta yayar: 7 sütun, 6 hafta
    private void takvimiYerlestir(int genislik, int yukseklik) {
        takvimKart.setBounds(DIS_BOSLUK, KART_Y, genislik, yukseklik);
        btnSonraki.setBounds(genislik - 60, 18, 40, 32);
        btnOnceki.setBounds(genislik - 106, 18, 40, 32);
        btnBugun.setBounds(genislik - 194, 18, 80, 32);
        double sutun = (genislik - 40) / 7.0;
        for (int i = 0; i < 7; i++) {
            gunAdlari[i].setBounds(20 + (int) (i * sutun), 62, (int) sutun, 18);
        }
        gunleriDiz();
        lblRenkler.setBounds(22, yukseklik - 38, genislik - 40, 20);
    }

    // Filtre kutularını yan yana dizer; sığmazsa dörderli iki satıra böler
    private void filtreyiYerlestir(int ic) {
        int adet = filtreKutulari.size();
        int satirdaki = (ic >= 1060) ? adet : adet / 2;
        for (int i = 0; i < adet; i++) {
            int satir = i / satirdaki;
            // Satırdaki ölçülerin toplamı, eldeki genişliğe orantılanır
            int toplam = 0;
            int onceki = 0;
            for (int j = satir * satirdaki; j < (satir + 1) * satirdaki; j++) {
                if (j < i) {
                    onceki += FILTRE_GENISLIK[j];
                }
                toplam += FILTRE_GENISLIK[j];
            }
            double oran = (ic - (satirdaki - 1) * 8) / (double) toplam;
            int x = 22 + (i % satirdaki) * 8 + (int) (onceki * oran);
            int genislik = (int) (FILTRE_GENISLIK[i] * oran);
            filtreEtiketleri.get(i).setBounds(x, 58 + satir * 60, genislik, 18);
            filtreKutulari.get(i).setBounds(x, 78 + satir * 60, genislik, 34);
        }
        satirY = (satirdaki == adet) ? 130 : 190;
    }

    // Ajanda satırının genişliği (kartın iki yanındaki boşluklar düşülür)
    private int satirGenisligi() {
        return genislik() - 2 * DIS_BOSLUK - 44;
    }

    // Satır dar mı? Öyleyse rozetler başlığın yanına değil altına yazılır.
    private boolean satirDarMi() {
        return satirGenisligi() < 1060;
    }

    // ---------------- Filtre satırı (ajanda listesinin üstünde) ----------------
    private void filtreSatiriOlustur() {
        txtAra = Tasarim.metinKutusu();
        filtreyeEkle(kucukEtiket("Ara (isim, başlık, numara)", 0, 0, 0), txtAra);

        // Kişiler: aktif kullanıcılar ve herhangi bir kayıtta adı geçen diğerleri (pasif veya silinmiş olabilir)
        filtreKisileri.add("");
        for (Kullanici k : Veri.kullanicilar) {
            if (k.isAktif()) {
                filtreKisileri.add(k.getKullaniciAdi());
            }
        }
        for (Gorev g : Veri.tumGorevler()) {
            if (!filtreKisileri.contains(g.getOlusturan())) {
                filtreKisileri.add(g.getOlusturan());
            }
            if (!filtreKisileri.contains(g.getSorumlu())) {
                filtreKisileri.add(g.getSorumlu());
            }
        }
        cmbAtayan = filtreKutusu("Atayan kişi", new String[0]);
        cmbSorumluFiltre = filtreKutusu("Sorumlu kişi", new String[0]);
        filtreDegisiyor = true;
        for (String ad : filtreKisileri) {
            cmbAtayan.addItem(ad.isEmpty() ? "Herkes" : Veri.kisiAdi(ad));
            cmbSorumluFiltre.addItem(ad.isEmpty() ? "Herkes" : Veri.kisiAdi(ad));
        }
        filtreDegisiyor = false;
        cmbDurum = filtreKutusu("Durum", DURUM_FILTRESI);
        cmbTarih = filtreKutusu("Tarih", TARIH_FILTRESI);

        lblIlkTarih = kucukEtiket("", 0, 0, 0);
        txtIlkTarih = Tasarim.metinKutusu();
        txtIlkTarih.setToolTipText("gg.aa.yyyy (örnek 15.01.2027). Boş bırakılabilir.");
        filtreyeEkle(lblIlkTarih, txtIlkTarih);
        lblSonTarih = kucukEtiket("", 0, 0, 0);
        txtSonTarih = Tasarim.metinKutusu();
        txtSonTarih.setToolTipText("gg.aa.yyyy (örnek 31.01.2027). Boş bırakılabilir.");
        filtreyeEkle(lblSonTarih, txtSonTarih);

        btnFiltreTemizle = Tasarim.buton("Temizle", false);
        btnFiltreTemizle.setFont(Tasarim.KUCUK_KALIN);
        btnFiltreTemizle.setMargin(new java.awt.Insets(0, 0, 0, 0));
        btnFiltreTemizle.setToolTipText("Filtreleri kaldırır ve listeyi boşaltır (kayıtlar silinmez)");
        filtreyeEkle(kucukEtiket("", 0, 0, 0), btnFiltreTemizle);
        btnFiltreTemizle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                filtreyiTemizle();
                filtre = "Tümü";
                tumGunler = false;
                listeTemizlendi = true;      // Ekrandaki kayıtlar da kalkar (kayıtlar silinmez, yalnızca liste boşalır)
                seciliKayit = null;
                yenile();
            }
        });

        // Yazarken liste hemen süzülür; tarih elle yazılınca Tarih kutusu da "Elle yazılan" olur
        yazincaFiltrele(txtAra, false);
        yazincaFiltrele(txtIlkTarih, true);
        yazincaFiltrele(txtSonTarih, true);
        tarihleriOku();
    }

    // Etiketi ve kutuyu filtre satırına ekler; yerlerini filtreyiYerlestir() belirler
    private void filtreyeEkle(JLabel etiket, JComponent kutu) {
        filtreEtiketleri.add(etiket);
        filtreKutulari.add(kutu);
        listeKart.add(etiket);
        listeKart.add(kutu);
    }

    // Filtre satırına etiketiyle birlikte bir seçim kutusu ekler
    private JComboBox<String> filtreKutusu(String ad, String[] secenekler) {
        final JComboBox<String> cmb = Tasarim.secimKutusu(secenekler);
        filtreyeEkle(kucukEtiket(ad, 0, 0, 0), cmb);
        cmb.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (filtreDegisiyor) {
                    return;
                }
                if (cmb == cmbTarih) {
                    tarihSecildi();
                }
                filtreDegisti();
            }
        });
        return cmb;
    }

    // Kutuya her harf yazıldığında veya silindiğinde listeyi süzer
    private void yazincaFiltrele(JTextField alan, final boolean tarihAlani) {
        alan.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                degisti();
            }

            public void removeUpdate(DocumentEvent e) {
                degisti();
            }

            public void changedUpdate(DocumentEvent e) {
                degisti();
            }

            private void degisti() {
                if (filtreDegisiyor) {
                    return;
                }
                if (tarihAlani) {
                    filtreDegisiyor = true;
                    boolean bos = txtIlkTarih.getText().trim().isEmpty() && txtSonTarih.getText().trim().isEmpty();
                    cmbTarih.setSelectedIndex(bos ? 0 : TARIH_FILTRESI.length - 1);
                    filtreDegisiyor = false;
                }
                filtreDegisti();
            }
        });
    }

    // "Bugün", "Bu hafta" ve "Bu ay" seçilince başlangıç ve bitiş tarihleri kendiliğinden yazılır
    private void tarihSecildi() {
        LocalDate bugun = LocalDate.now();
        LocalDate ilk = null;
        LocalDate son = null;
        switch (TARIH_FILTRESI[cmbTarih.getSelectedIndex()]) {
            case "Bugün":
                ilk = bugun;
                son = bugun;
                break;
            case "Bu hafta":
                ilk = bugun;
                son = bugun.plusDays(7);         // Bugünden 1 hafta sonrasına kadar (ör. 12.12 - 19.12)
                break;
            case "Bu ay":
                ilk = bugun;
                son = bugun.plusMonths(1);       // Bugünden 1 ay sonrasına kadar (ör. 12.12 - 12.01)
                break;
            case "Elle yazılan":
                txtIlkTarih.requestFocus();      // Yazılı tarihlere dokunulmaz, kullanıcı kendisi yazar
                return;
            default:
                break;                           // Tüm tarihler: iki kutu da boşalır
        }
        filtreDegisiyor = true;
        txtIlkTarih.setText(ilk == null ? "" : ilk.format(Veri.TARIH_BICIMI));
        txtSonTarih.setText(son == null ? "" : son.format(Veri.TARIH_BICIMI));
        filtreDegisiyor = false;
    }

    // Filtre değişince, sekmelerde olduğu gibi bütün günlerdeki uygun kayıtlar listelenir
    private void filtreDegisti() {
        tarihleriOku();
        listeTemizlendi = false;
        tumGunler = true;
        listeyiBasaSar();
        yenile();
    }

    // Başlangıç ve bitiş kutularını okur. Hatalı tarih süzmede kullanılmaz ve etiketi kırmızı uyarıya döner.
    private void tarihleriOku() {
        ilkTarih = tarihKutusuOku(txtIlkTarih, lblIlkTarih, "Başlangıç");
        sonTarih = tarihKutusuOku(txtSonTarih, lblSonTarih, "Bitiş");
        if (ilkTarih != null && sonTarih != null && sonTarih.isBefore(ilkTarih)) {
            lblSonTarih.setText("Başlangıçtan önce");
            lblSonTarih.setForeground(Tasarim.KIRMIZI);
        }
    }

    // Kutudaki tarihi okur. Boşsa null döner; hatalıysa etiketi kırmızı yapar ve null döner.
    private LocalDate tarihKutusuOku(JTextField alan, JLabel etiket, String ad) {
        etiket.setText(ad);
        etiket.setForeground(Tasarim.SOLUK_YAZI);
        if (alan.getText().trim().isEmpty()) {
            return null;
        }
        try {
            return Veri.tarihOku(alan.getText());
        } catch (Exception e) {
            etiket.setText("gg.aa.yyyy yazın");
            etiket.setForeground(Tasarim.KIRMIZI);
            return null;
        }
    }

    // Filtre satırında herhangi bir şey seçili veya yazılı mı?
    private boolean filtreAcikMi() {
        return !txtAra.getText().trim().isEmpty() || cmbAtayan.getSelectedIndex() > 0 || cmbSorumluFiltre.getSelectedIndex() > 0
                || cmbDurum.getSelectedIndex() > 0 || ilkTarih != null || sonTarih != null;
    }

    // Kayıt, filtre satırındaki bütün seçimlere uyuyor mu?
    private boolean filtreyeUyar(Gorev g) {
        return Veri.filtreyeUyar(g, txtAra.getText(), filtreKisileri.get(cmbAtayan.getSelectedIndex()),
                filtreKisileri.get(cmbSorumluFiltre.getSelectedIndex()),
                cmbDurum.getSelectedIndex() == 0 ? "" : DURUM_FILTRESI[cmbDurum.getSelectedIndex()], ilkTarih, sonTarih);
    }

    // Bütün süzgeçleri boşaltır. Her kutuda liste yeniden dolmasın diye önce filtreDegisiyor true yapılır.
    private void filtreyiTemizle() {
        filtreDegisiyor = true;
        txtAra.setText("");
        cmbAtayan.setSelectedIndex(0);
        cmbSorumluFiltre.setSelectedIndex(0);
        cmbDurum.setSelectedIndex(0);
        cmbTarih.setSelectedIndex(0);
        txtIlkTarih.setText("");
        txtSonTarih.setText("");
        filtreDegisiyor = false;
        tarihleriOku();
        listeyiBasaSar();
    }

    // ---------------- Takvim kartı ----------------
    private void takvimKartiOlustur() {
        takvimKart = Tasarim.kart(24, KART_Y, 760, KART_YUKSEKLIK);
        YuvarlakPanel kart = takvimKart;
        lblAy = Tasarim.etiket("", new java.awt.Font("Georgia", java.awt.Font.PLAIN, 20), Tasarim.YAZI);
        lblAy.setBounds(22, 18, 300, 30);
        kart.add(lblAy);

        btnBugun = Tasarim.buton("Bugün", false);
        kart.add(btnBugun);
        btnBugun.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seciliGun = LocalDate.now();
                gosterilenAy = seciliGun.withDayOfMonth(1);
                listeTemizlendi = false;
                yenile();
            }
        });
        btnOnceki = Tasarim.buton("<", false);
        btnOnceki.setToolTipText("Önceki ay");
        kart.add(btnOnceki);
        btnOnceki.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                gosterilenAy = gosterilenAy.minusMonths(1);
                yenile();
            }
        });
        btnSonraki = Tasarim.buton(">", false);
        btnSonraki.setToolTipText("Sonraki ay");
        kart.add(btnSonraki);
        btnSonraki.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                gosterilenAy = gosterilenAy.plusMonths(1);
                yenile();
            }
        });

        // Gün adları (Pzt ... Paz)
        for (int i = 0; i < 7; i++) {
            JLabel lbl = Tasarim.etiket(GUN_ADLARI[i], Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            gunAdlari[i] = lbl;
            kart.add(lbl);
        }

        // 42 gün butonu: 6 satır x 7 sütun. Her butona hangi hücre olduğunu bildiren "indeks" verilir.
        for (int i = 0; i < 42; i++) {
            final int indeks = i;
            TakvimGunu gun = new TakvimGunu();
            gun.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    gunTikla(indeks);
                }
            });
            gunButonlari[i] = gun;
            kart.add(gun);
        }

        // Renk açıklaması
        lblRenkler = new JLabel("<html><font color='#2884DD'>●</font> Not/Alarm &nbsp; <font color='#8B5CF6'>●</font> Duruşma &nbsp; "
                + "<font color='#DE4747'>●</font> Son Süre &nbsp; <font color='#1F9D61'>●</font> İzin &nbsp; "
                + "<font color='#2A78C5'>■</font> Görev</html>");
        lblRenkler.setFont(Tasarim.KUCUK);
        lblRenkler.setForeground(Tasarim.SOLUK_YAZI);
        kart.add(lblRenkler);
        add(kart);
    }

    // ---------------- Hatırlatma ekleme formu ----------------
    private void formKartiOlustur() {
        formKart = Tasarim.kart(796, KART_Y, FORM_GENISLIK, KART_YUKSEKLIK);
        YuvarlakPanel kart = formKart;
        lblFormBaslik = Tasarim.etiket("+ Seçili Güne Hatırlatma Ekle", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblFormBaslik.setBounds(20, 18, 260, 24);
        kart.add(lblFormBaslik);
        lblFormTarih = Tasarim.etiket("", Tasarim.KUCUK_KALIN, Tasarim.CELIK_MAVI);
        lblFormTarih.setOpaque(true);
        lblFormTarih.setBackground(Tasarim.SECILI_ARKA);
        lblFormTarih.setHorizontalAlignment(SwingConstants.CENTER);
        lblFormTarih.setBounds(282, 20, 86, 22);
        kart.add(lblFormTarih);

        txtBaslik = Tasarim.metinKutusu("Başlık (Örn: Süre kontrolü, Duruşma hazırlığı...)");
        txtBaslik.setBounds(20, 54, 348, 36);
        kart.add(txtBaslik);

        // Sorumlu: kaydı başka bir kullanıcıya görev olarak atamak için (başlangıçta kullanıcının kendisi seçilidir)
        kart.add(kucukEtiket("Sorumlu", 20, 98, 348));
        cmbSorumlu = Tasarim.secimKutusu(new String[0]);
        for (Kullanici k : Veri.kullanicilar) {
            if (k.isAktif()) {
                cmbSorumlu.addItem(k.getAdSoyad() + " (" + k.getRol() + ")");
                kullaniciAdlari.add(k.getKullaniciAdi());
            }
        }
        cmbSorumlu.setBounds(20, 116, 348, 34);
        kart.add(cmbSorumlu);
        sorumluSec(Veri.aktifKullanici.getKullaniciAdi());

        kart.add(kucukEtiket("Saat (SS:DD)", 20, 158, 140));
        txtSaat = Tasarim.metinKutusu();
        txtSaat.setText("09:30");
        txtSaat.setBounds(20, 176, 140, 34);
        kart.add(txtSaat);

        kart.add(kucukEtiket("Alarm / Uyarı", 172, 158, 196));
        cmbAlarm = Tasarim.secimKutusu(Veri.ALARM_ADLARI);     // İlk seçenek "Alarm Kapalı"
        cmbAlarm.setBounds(172, 176, 196, 34);
        kart.add(cmbAlarm);
        cmbAlarm.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                digerAlarmiGoster();
            }
        });

        // "Diğer (kendim gireyim)" seçilince görünen satır: [ 2 ] [ Saat ] önce
        txtAlarmMiktar = Tasarim.metinKutusu();
        txtAlarmMiktar.setText("30");
        txtAlarmMiktar.setToolTipText("Olaydan ne kadar önce uyarılsın?");
        txtAlarmMiktar.setBounds(172, 216, 56, 34);
        kart.add(txtAlarmMiktar);
        cmbAlarmBirim = Tasarim.secimKutusu(Veri.ALARM_BIRIMLERI);
        cmbAlarmBirim.setBounds(234, 216, 88, 34);
        kart.add(cmbAlarmBirim);
        lblAlarmOnce = Tasarim.etiket("önce", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
        lblAlarmOnce.setBounds(330, 216, 40, 34);
        kart.add(lblAlarmOnce);

        txtAciklama = Tasarim.metinAlani("Açıklama / Yapılacak detayları...");
        aciklamaKaydirma = Tasarim.kaydir(txtAciklama);
        kart.add(aciklamaKaydirma);
        digerAlarmiGoster();

        txtKontrol = Tasarim.metinAlani("Kontrol listesi (her satıra bir madde)");
        JScrollPane kontrolKaydirma = Tasarim.kaydir(txtKontrol);
        kontrolKaydirma.setBounds(20, 324, 348, 84);
        kart.add(kontrolKaydirma);

        // Dosyalar: fotoğraf, PDF, Word, Excel, ZIP... tür sınırı yoktur, birden çok dosya seçilebilir
        kart.add(kucukEtiket("Dosyalar (her tür, dosya başına en çok 100 MB)", 20, 416, 348));
        lstDosyalar = new JList<>(dosyaModeli);
        lstDosyalar.setFont(Tasarim.KUCUK);
        JScrollPane dosyaKaydirma = Tasarim.kaydir(lstDosyalar);
        dosyaKaydirma.setBounds(20, 434, 348, 64);
        kart.add(dosyaKaydirma);
        YuvarlakButon btnDosyaEkle = Tasarim.buton("+ Dosya Ekle", false);
        btnDosyaEkle.setBounds(20, 506, 169, 34);
        kart.add(btnDosyaEkle);
        btnDosyaEkle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formaDosyaEkle(GorevlerEkrani.dosyaSec(TakvimEkrani.this));
            }
        });
        YuvarlakButon btnDosyaCikar = Tasarim.buton("Seçiliyi Çıkar", false);
        btnDosyaCikar.setBounds(199, 506, 169, 34);
        kart.add(btnDosyaCikar);
        btnDosyaCikar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formdanDosyaCikar();
            }
        });

        JLabel lblNot = Tasarim.etiket("<html>Alarm, program açıkken sorumlu kişiye çalar. "
                + "Duruşma, son süre veya izin için önce yukarıdan o sekmeyi seçin.</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblNot.setVerticalAlignment(SwingConstants.TOP);
        lblNot.setBounds(20, 566, 348, 36);
        kart.add(lblNot);
        lblAtama = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblAtama.setBounds(20, 546, 348, 16);
        kart.add(lblAtama);

        btnVazgec = Tasarim.buton("Vazgeç", false);
        btnVazgec.setBounds(20, 606, 100, 38);
        btnVazgec.setVisible(false);    // Yalnızca güncelleme modunda görünür
        kart.add(btnVazgec);
        btnVazgec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formuTemizle();
            }
        });
        btnKaydet = Tasarim.buton("Takvime Kaydet", true);
        btnKaydet.setBounds(178, 606, 190, 38);
        kart.add(btnKaydet);
        btnKaydet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kaydet();
            }
        });
        add(kart);
    }

    // "Diğer" seçiliyse süre alanlarını gösterir ve açıklama alanını aşağı kaydırır
    private void digerAlarmiGoster() {
        boolean diger = cmbAlarm.getSelectedIndex() == Veri.ALARM_DIGER;
        txtAlarmMiktar.setVisible(diger);
        cmbAlarmBirim.setVisible(diger);
        lblAlarmOnce.setVisible(diger);
        if (diger) {
            aciklamaKaydirma.setBounds(20, 256, 348, 60);
        } else {
            aciklamaKaydirma.setBounds(20, 220, 348, 96);
        }
        aciklamaKaydirma.revalidate();
    }

    // Kayıtlı dakika değerini forma yansıtır; hazır seçeneklerde yoksa "Diğer" seçilip süre yazılır
    private void alarmiFormaYaz(int dakika) {
        for (int i = 0; i < Veri.ALARM_DAKIKALARI.length; i++) {
            if (Veri.ALARM_DAKIKALARI[i] == dakika) {
                cmbAlarm.setSelectedIndex(i);
                return;
            }
        }
        int birim = Veri.alarmBirimi(dakika);
        txtAlarmMiktar.setText("" + dakika / Veri.BIRIM_DAKIKALARI[birim]);
        cmbAlarmBirim.setSelectedIndex(birim);
        cmbAlarm.setSelectedIndex(Veri.ALARM_DIGER);
    }

    // Sorumlu kutusunda verilen kullanıcıyı seçer; kullanıcı pasifleştirilmişse listeye ekleyip seçer
    private void sorumluSec(String kullaniciAdi) {
        int sira = kullaniciAdlari.indexOf(kullaniciAdi);
        if (sira < 0) {
            kullaniciAdlari.add(kullaniciAdi);
            cmbSorumlu.addItem(Veri.kisiAdi(kullaniciAdi) + " (pasif)");
            sira = kullaniciAdlari.size() - 1;
        }
        cmbSorumlu.setSelectedIndex(sira);
    }

    // Seçilen dosyaları formdaki listeye ekler (kopyalama, kayıt kaydedilirken yapılır)
    void formaDosyaEkle(File[] dosyalar) {
        String sorunlar = "";
        for (File f : dosyalar) {
            String hata = Veri.ekKontrol(f);
            if (!hata.isEmpty()) {
                sorunlar += hata + "\n";
            } else if (!yeniDosyalar.contains(f)) {         // Aynı dosya iki kez eklenmez
                yeniDosyalar.add(f);
                dosyaModeli.addElement(f.getName() + "  (" + Veri.boyutYaz(f.length()) + ")");
            }
        }
        if (!sorunlar.isEmpty()) {
            Tasarim.uyari(this, "Eklenemeyen dosyalar:\n" + sorunlar);
        }
    }

    // Seçili dosyayı formdan çıkarır. Kayıtta duran dosya, ancak "Güncellemeyi Kaydet" denince silinir.
    private void formdanDosyaCikar() {
        int sira = lstDosyalar.getSelectedIndex();
        if (sira < 0) {
            Tasarim.uyari(this, "Lütfen listeden çıkarılacak dosyayı seçin.");
            return;
        }
        if (sira < mevcutEkler.size()) {
            cikarilanEkler.add(mevcutEkler.remove(sira));
        } else {
            yeniDosyalar.remove(sira - mevcutEkler.size());
        }
        dosyaModeli.remove(sira);
    }

    // Formda tür sorulmaz: yeni kaydın türü, üstte seçili olan sekmeden belirlenir
    private String yeniKayitTuru() {
        switch (filtre) {
            case "Duruşmalar":
                return "Duruşma";
            case "Son Süreler":
                return "Son Süre";
            case "İzinler":
                return "İzin";
            default:
                return "Not / Alarm";
        }
    }

    // ---------------- Açıklama ve fotoğraf panelleri ----------------
    private void aciklamaVeGorselKartlariOlustur() {
        aciklamaKart = Tasarim.kart(0, 0, 430, 324);
        JLabel lblAciklamaBaslik = Tasarim.etiket("Açıklama Paneli", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblAciklamaBaslik.setBounds(20, 14, 390, 24);
        kural(lblAciklamaBaslik, "G");
        aciklamaKart.add(lblAciklamaBaslik);
        lblAciklamaTarih = Tasarim.etiket("", Tasarim.KUCUK_KALIN, Tasarim.CELIK_MAVI);
        lblAciklamaTarih.setBounds(20, 38, 390, 18);
        kural(lblAciklamaTarih, "G");
        aciklamaKart.add(lblAciklamaTarih);
        txtAciklamaGoster = Tasarim.metinAlani();
        txtAciklamaGoster.setEditable(false);
        javax.swing.JScrollPane kaydirma = Tasarim.kaydir(txtAciklamaGoster);
        kaydirma.setBounds(20, 62, 390, 242);
        kural(kaydirma, "GU");
        aciklamaKart.add(kaydirma);
        add(aciklamaKart);

        gorselKart = Tasarim.kart(0, 0, 430, 324);
        JLabel lblGorselBaslik = Tasarim.etiket("Fotoğraf & Belge Görseli Paneli", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblGorselBaslik.setBounds(20, 14, 390, 24);
        kural(lblGorselBaslik, "G");
        gorselKart.add(lblGorselBaslik);
        YuvarlakButon btnYukle = Tasarim.buton("Fotoğraf Yükle", false);
        btnYukle.setBounds(20, 272, 390, 34);
        kural(btnYukle, "GA");
        gorselKart.add(btnYukle);
        btnYukle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seciliKayitaGorselYukle();
            }
        });
        lblGorsel = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblGorsel.setHorizontalAlignment(SwingConstants.CENTER);
        lblGorsel.setBounds(20, 48, 390, 214);
        kural(lblGorsel, "GU");
        gorselKart.add(lblGorsel);
        add(gorselKart);
    }

    // Formdaki küçük gri etiket
    private JLabel kucukEtiket(String metin, int x, int y, int genislik) {
        JLabel lbl = Tasarim.etiket(metin, Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        lbl.setBounds(x, y, genislik, 18);
        return lbl;
    }

    // ======================================================================
    //  EKRANI YENİLEME
    // ======================================================================
    public void yenile() {
        LocalDateTime simdi = LocalDateTime.now();

        // Bütün kullanıcıların aktif alarm sayısı
        int alarmSayisi = 0;
        for (Gorev a : Veri.tumGorevler()) {
            if (a.aktifAlarmMi(simdi)) {
                alarmSayisi++;
            }
        }
        lblAlarm.setText(alarmSayisi + " Aktif Alarm");

        // Seçili filtre butonunu vurgula
        for (int i = 0; i < FILTRELER.length; i++) {
            if (FILTRELER[i].equals(filtre)) {
                filtreButonlari[i].renkleriAyarla(Tasarim.SECILI_ARKA, Tasarim.ORTA_MAVI, Tasarim.MAVI_YAZI);
            } else {
                filtreButonlari[i].renkleriAyarla(Tasarim.KART, Tasarim.KENAR, Tasarim.YAZI);
            }
        }

        // Filtre açıkken takvimdeki noktalar da süzülür; kayıtlar kaybolmuş sanılmasın diye üstte yazar
        if (filtreAcikMi()) {
            lblBilgi.setText("Filtre açık: takvimde ve listede yalnızca filtreye uyan kayıtlar görünüyor. Listenin üstündeki \"Temizle\" filtreyi kaldırır.");
            lblBilgi.setForeground(Tasarim.KIRMIZI);
        } else {
            lblBilgi.setText("Takvimden bir güne tıklayın; o güne ait duruşma, süre, not, hatırlatma ve alarmları yönetin.");
            lblBilgi.setForeground(Tasarim.SOLUK_YAZI);
        }

        takvimiDoldur();
        atamaZamaniGoster();
        lblFormTarih.setText(seciliGun.format(Veri.TARIH_BICIMI));
        if (duzenlenenKayit == null) {
            // Başlık, eklenecek kaydın türünü gösterir: "Hatırlatma", "Duruşma", "Son Süre" veya "İzin"
            String tur = yeniKayitTuru();
            lblFormBaslik.setText("+ Seçili Güne " + (tur.equals("Not / Alarm") ? "Hatırlatma" : tur) + " Ekle");
        }
        listeyiDoldur();
        panelleriDoldur();
        ana.rozetleriGuncelle();
    }

    // Formdaki atama tarihi ve saati; AnaPencere de çağırır, böylece saat ilerler
    void atamaZamaniGoster() {
        lblAtama.setText(GorevlerEkrani.atamaYazisi(duzenlenenKayit));
    }

    // Takvimdeki günleri ve her günün renkli noktalarını doldurur
    private void takvimiDoldur() {
        lblAy.setText(Veri.AYLAR[gosterilenAy.getMonthValue() - 1] + " " + gosterilenAy.getYear());
        int bosluk = gosterilenAy.getDayOfWeek().getValue() - 1;  // Ayın 1'i hangi güne denk geliyor? (Pzt = 0)
        int gunSayisi = gosterilenAy.lengthOfMonth();

        haftaSayisi = (bosluk + gunSayisi + 6) / 7;               // 4, 5 veya 6 satır; boş satır çizilmez
        for (int i = 0; i < 42; i++) {
            int gunNo = i - bosluk + 1;
            boolean ayinGunu = gunNo >= 1 && gunNo <= gunSayisi;
            LocalDate gun = ayinGunu ? gosterilenAy.withDayOfMonth(gunNo) : null;
            gunButonlari[i].setVisible(i < haftaSayisi * 7);
            gunButonlari[i].goster(gun, ayinGunu ? kayitlariSec(gun) : new ArrayList<Gorev>(), ayinGunu && gun.equals(seciliGun));
        }
        gunleriDiz();
    }

    // Gün kutularını takvim kartına yayar. Komşu kutular bir piksel üst üste biner, aradaki çizgi tek görünür.
    private void gunleriDiz() {
        double sutun = (takvimKart.getWidth() - 40) / 7.0;
        int satir = (takvimKart.getHeight() - 132) / haftaSayisi;
        for (int i = 0; i < 42; i++) {
            int x = 20 + (int) (i % 7 * sutun);
            gunButonlari[i].setBounds(x, 86 + i / 7 * satir, 20 + (int) ((i % 7 + 1) * sutun) - x + 1, satir + 1);
        }
    }

    // Verilen günün ayını gösterip o günü seçer (Gösterge Paneli'nden açılınca)
    void gunAc(LocalDate gun) {
        gosterilenAy = gun.withDayOfMonth(1);
        gunTikla(gun.getDayOfMonth() - 1 + gosterilenAy.getDayOfWeek().getValue() - 1);
    }

    // Bir güne tıklanınca o gün seçilir
    private void gunTikla(int indeks) {
        int bosluk = gosterilenAy.getDayOfWeek().getValue() - 1;
        seciliGun = gosterilenAy.withDayOfMonth(indeks - bosluk + 1);
        tumGunler = false;
        listeTemizlendi = false;
        listeyiBasaSar();
        yenile();
    }

    // Uzun listede en üste döner (sekme veya gün değişince)
    private void listeyiBasaSar() {
        listeKaydirma.getVerticalScrollBar().setValue(0);
    }

    // Seçili günün veya sekmeye uyan bütün günlerin kayıtlarını satır satır listeler
    private void listeyiDoldur() {
        if (getWidth() == 0) {
            return;                  // Ekran henüz açılıyor; genişlik belli olunca yerlestir() çağırır
        }
        satirPaneli.removeAll();
        ArrayList<Gorev> liste = new ArrayList<>();
        if (!listeTemizlendi) {
            liste = kayitlariSec(tumGunler ? null : seciliGun);
        }
        if (listeTemizlendi) {
            lblListeBaslik.setText("Ajanda listesi");
            btnTumGunler.setText("Tüm Günleri Listele");
        } else if (tumGunler) {
            lblListeBaslik.setText(tumListeBasligi() + (filtreAcikMi() ? " - filtreye uyan" : "") + " (" + liste.size() + " kayıt)");
            btnTumGunler.setText("Yalnız Seçili Gün");
        } else {
            lblListeBaslik.setText(seciliGun.format(Veri.TARIH_BICIMI) + " tarihine ait ajanda" + (filtreAcikMi() ? " - filtreye uyan" : "") + " ("
                    + liste.size() + " kayıt)");
            btnTumGunler.setText("Tüm Günleri Listele");
        }

        int y = 0;
        for (Gorev g : liste) {
            satirPaneli.add(kayitSatiri(g, y));
            y += SATIR_YUKSEKLIK + 10;
        }
        if (liste.isEmpty()) {
            String bosYazi = tumGunler ? "Bu sekmede bekleyen kayıt yok."
                    : "Bu gün için kayıt yok. Yukarıdaki formdan hatırlatma ekleyebilirsiniz.";
            if (listeTemizlendi) {
                bosYazi = "Liste temizlendi. Takvimden bir gün seçin, filtre kullanın veya \"Tüm Günleri Listele\"ye tıklayın.";
            } else if (filtreAcikMi()) {
                bosYazi = "Filtreye uyan kayıt yok. Filtreyi değiştirin veya \"Temizle\" butonuna tıklayın.";
            }
            JLabel bos = Tasarim.etiket(bosYazi, Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            bos.setBounds(0, 6, satirGenisligi(), 24);
            satirPaneli.add(bos);
            y = 40;
        }

        // Uzun liste kendi içinde kayar; böylece ekran binlerce piksel uzamaz
        boolean uzun = y > LISTE_EN_COK;
        satirPaneli.setPreferredSize(new Dimension(satirGenisligi(), y));
        if (uzun && satirPaneli.getParent() != listeKaydirma.getViewport()) {
            listeKaydirma.setViewportView(satirPaneli);
        } else if (!uzun && satirPaneli.getParent() != listeKart) {
            listeKaydirma.setViewportView(null);
            listeKart.add(satirPaneli);
        }
        listeKaydirma.setVisible(uzun);
        if (uzun) {
            y = LISTE_EN_COK;
            listeKaydirma.setBounds(22, satirY, satirGenisligi() + 18, y);
            satirPaneli.revalidate();
        } else {
            satirPaneli.setBounds(22, satirY, satirGenisligi(), y);
        }
        int listeYukseklik = satirY + y + 20;
        listeKart.setBounds(DIS_BOSLUK, listeY, genislik() - 2 * DIS_BOSLUK, listeYukseklik);
        yukseklikAyarla(listeY + listeYukseklik + 20);
        revalidate();
        repaint();
    }

    // Listedeki bir kayıt için satır (kart) oluşturur. Ajanda kaydı da görev de aynı düzende görünür:
    // solda tarih ve bilgiler, sağda Görevler ekranındakiyle aynı sıra ve ölçüde butonlar.
    private JPanel kayitSatiri(final Gorev g, int y) {
        boolean secili = (g == seciliKayit);
        YuvarlakPanel satir = new YuvarlakPanel(Tasarim.KART, secili ? Tasarim.MAVI_YAZI : Tasarim.KENAR, 12, false);
        satir.setBounds(0, y, satirGenisligi(), SATIR_YUKSEKLIK);
        tarihKutusuEkle(satir, g.getTarih());

        // Başlık bir link gibi davranır: tıklanınca açıklama ve fotoğraf panelinde gösterilir
        int yaziGenislik = satirGenisligi() - BUTON_GENISLIK - 100;
        YuvarlakButon btnBaslik = new YuvarlakButon(g.getBaslik(), null, null, Tasarim.YAZI);
        btnBaslik.setHorizontalAlignment(SwingConstants.LEFT);
        btnBaslik.setMargin(new java.awt.Insets(0, 0, 0, 0));
        btnBaslik.setToolTipText(g.getBaslik());      // Dar pencerede kısalan başlık fareyle üstüne gelince okunur
        int baslikGenislik = Math.min(btnBaslik.getPreferredSize().width + 4, satirDarMi() ? yaziGenislik : yaziGenislik - 300);
        btnBaslik.setBounds(78, 8, baslikGenislik, 24);
        btnBaslik.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seciliKayit = g;
                yenile();
            }
        });
        satir.add(btnBaslik);

        // Rozetler: tür veya görev numarası, alarm, durum. Geniş satırda başlığın yanında, dar satırda altındadır.
        boolean ajandaMi = g instanceof AjandaKaydi;
        ArrayList<YuvarlakPanel> rozetler = new ArrayList<>();
        rozetler.add(Tasarim.rozet(ajandaMi ? ((AjandaKaydi) g).getTur() : "Görev " + g.getIsEmriNo(),
                Tasarim.SECILI_ARKA, Tasarim.CELIK_MAVI));
        if (g.getAlarmDakika() >= 0) {
            rozetler.add(Tasarim.rozet("Alarm", Tasarim.KIRMIZI_ACIK, Tasarim.KIRMIZI));
        }
        if (g.getDurum().equals("Onay Bekliyor")) {
            rozetler.add(Tasarim.rozet("Onay Bekliyor", Tasarim.TURUNCU_ACIK, Tasarim.TURUNCU));
        }
        int rx = satirDarMi() ? 80 : 84 + baslikGenislik;
        for (YuvarlakPanel rozet : rozetler) {
            rozet.setLocation(rx, satirDarMi() ? 34 : 9);
            satir.add(rozet);
            rx += rozet.getWidth() + 6;
        }

        String kaynak = (ajandaMi ? "Ajanda kaydı" : "Görevler ekranından")
                + (g.getAlarmDakika() >= 0 ? " | Alarm: " + Veri.alarmAdi(g.getAlarmDakika()) : "");
        String sorumlu = Veri.tarihYaz(g.getTarih()) + " - " + g.getSaat() + " | Sorumlu: " + Veri.kisiAdi(g.getSorumlu());
        String yapan = GorevlerEkrani.yapanYazisi(g).replace("  |  ", " | ");      // "Yapıldı" denmediyse boştur
        String atayan = "Atayan: " + Veri.kisiAdi(g.getOlusturan())
                + (Veri.atamaYaz(g).isEmpty() ? "" : " | Atama: " + Veri.atamaYaz(g));
        if (satirDarMi()) {
            satir.add(satirYazisi(sorumlu, 55, yaziGenislik));
            satir.add(satirYazisi(atayan + " | " + kaynak, 71, yaziGenislik));
            satir.add(satirYazisi(yapan, 87, yaziGenislik));
        } else {
            satir.add(satirYazisi(kaynak, 38, yaziGenislik));
            satir.add(satirYazisi(sorumlu + (yapan.isEmpty() ? "" : " | " + yapan), 58, yaziGenislik));
            satir.add(satirYazisi(atayan, 78, yaziGenislik));
        }

        // Butonlar: her satırda aynı butonlar aynı yerdedir
        int x1 = satirGenisligi() - BUTON_GENISLIK - 14;      // Sol sütun
        int x2 = satirGenisligi() - 168;                      // Sağ sütun
        satirButonu(satir, g, "Dosyalar", x1, 8, 174);
        satirButonu(satir, g, "Kontrol Listesi", x2, 8, 154);
        satirButonu(satir, g, "Görevlere Git", x1, 40, 102);
        satirButonu(satir, g, "Ertele", x1 + 106, 40, 68);
        satirButonu(satir, g, "Yapıldı", x2, 40, 154);
        satirButonu(satir, g, "Güncelle", x1, 72, 102);
        satirButonu(satir, g, "Sil", x1 + 106, 72, 68);
        satirButonu(satir, g, "Yapılmadı", x2, 72, 154);
        return satir;
    }

    // Satıra tek bir işlem butonu ekler
    private void satirButonu(JPanel satir, final Gorev g, final String islem, int x, int y, int genislik) {
        Color yaziRengi = Tasarim.YAZI;
        if (islem.equals("Sil")) {
            yaziRengi = Tasarim.KIRMIZI;
        } else if (islem.equals("Görevlere Git")) {
            yaziRengi = Tasarim.MAVI_YAZI;
        }
        YuvarlakButon btn = new YuvarlakButon(islem, Tasarim.KART, Tasarim.KENAR, yaziRengi);
        btn.setFont(Tasarim.KUCUK_KALIN);
        btn.setMargin(new java.awt.Insets(0, 0, 0, 0));
        btn.setBounds(x, y, genislik, 28);
        switch (islem) {
            case "Dosyalar":
                btn.setText("Dosyalar (" + g.ekYollari().length + ")");
                break;
            case "Kontrol Listesi":
                btn.setText("Kontrol Listesi (" + g.tamamlananKontrol() + "/" + g.kontrolSayisi() + ")");
                break;
            case "Yapıldı":
                btn.setEnabled(g.getDurum().equals("Aktif") || Veri.sonuclandirabilirMi(g));
                btn.setToolTipText(GorevlerEkrani.yapildiAciklamasi(g));
                break;
            case "Yapılmadı":
                if (!Veri.sonuclandirabilirMi(g)) {            // Yalnız oluşturan kişi veya Kurucu Avukat kapatabilir
                    btn.setEnabled(false);
                    btn.setToolTipText(GorevlerEkrani.YETKI_ACIKLAMASI);
                }
                break;
            case "Güncelle":
                btn.setToolTipText(g instanceof AjandaKaydi ? "Kaydı yukarıdaki formda açar" : "Görevi Görevler ekranındaki formda açar");
                break;
            default:
                break;
        }
        btn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                satirIslemi(g, islem);
            }
        });
        satir.add(btn);
    }

    // Satırın solundaki küçük tarih kutusu ("Ara / 12")
    private void tarihKutusuEkle(JPanel satir, String iso) {
        LocalDate tarih = LocalDate.parse(iso);
        YuvarlakPanel kutu = new YuvarlakPanel(Tasarim.GUN_ARKA, Tasarim.KENAR, 10, false);
        kutu.setBounds(16, (SATIR_YUKSEKLIK - 56) / 2, 48, 56);
        JLabel lblAy = Tasarim.etiket(Veri.AYLAR[tarih.getMonthValue() - 1].substring(0, 3), Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblAy.setHorizontalAlignment(SwingConstants.CENTER);
        lblAy.setBounds(0, 6, 48, 18);
        kutu.add(lblAy);
        JLabel lblGun = Tasarim.etiket("" + tarih.getDayOfMonth(), Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblGun.setHorizontalAlignment(SwingConstants.CENTER);
        lblGun.setBounds(0, 24, 48, 24);
        kutu.add(lblGun);
        satir.add(kutu);
    }

    private JLabel satirYazisi(String metin, int y, int genislik) {
        JLabel lbl = Tasarim.etiket(metin, Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lbl.setBounds(80, y, genislik, 18);
        lbl.setToolTipText(metin);               // Dar pencerede yazının sonu kesilirse
        return lbl;
    }

    // Açıklama ve fotoğraf panellerini seçili kayda göre doldurur
    private void panelleriDoldur() {
        lblGorsel.setIcon(null);
        // Sonuçlanan veya silinen kayıt listeden kalktığı için panelde de gösterilmez
        if (seciliKayit != null && seciliKayit.takvimdeGorunurMu() && Veri.tumGorevler().contains(seciliKayit)) {
            lblAciklamaTarih.setText(Veri.tarihYaz(seciliKayit.getTarih()) + " - " + seciliKayit.getSaat());
            String metin = seciliKayit.getBaslik() + "\n\n"
                    + (seciliKayit.getAciklama().isEmpty() ? "(Açıklama girilmemiş)" : seciliKayit.getAciklama());
            if (seciliKayit.kontrolSayisi() > 0) {
                metin += "\n\nKontrol listesi:\n" + seciliKayit.getKontrolListesi();
            }
            metin += "\n\nAtama: " + (Veri.atamaYaz(seciliKayit).isEmpty() ? "kayıtlı değil" : Veri.atamaYaz(seciliKayit));
            if (!GorevlerEkrani.yapanYazisi(seciliKayit).isEmpty()) {
                metin += "\n" + GorevlerEkrani.yapanYazisi(seciliKayit).replace("  |  ", "\n");
            }
            txtAciklamaGoster.setText(metin);
            gorseliGoster(Veri.sonGorsel(seciliKayit));
        } else {
            seciliKayit = null;
            lblAciklamaTarih.setText("");
            txtAciklamaGoster.setText("Ayrıntısını görmek için listeden bir kaydın başlığına tıklayın.");
            lblGorsel.setText("Seçili kayıt yok.");
        }
    }

    // Fotoğrafı orantılı küçülterek gösterir
    private void gorseliGoster(String yol) {
        if (yol.isEmpty()) {
            lblGorsel.setText("<html><center>Bu kayıtta fotoğraf yok.<br>Diğer dosyalar satırdaki \"Dosyalar\" butonunda.</center></html>");
            return;
        }
        File f = Veri.dosya(yol).toFile();
        if (!f.exists()) {
            lblGorsel.setText("Fotoğraf dosyası bulunamadı: " + yol);
            return;
        }
        ImageIcon ikon = new ImageIcon(f.getPath());
        if (ikon.getIconWidth() <= 0) {
            lblGorsel.setText("Fotoğraf açılamadı.");
            return;
        }
        double oran = Math.min(lblGorsel.getWidth() / (double) ikon.getIconWidth(), lblGorsel.getHeight() / (double) ikon.getIconHeight());
        oran = Math.min(oran, 1.0);   // Küçük resmi büyütme
        int w = Math.max(1, (int) (ikon.getIconWidth() * oran));
        int h = Math.max(1, (int) (ikon.getIconHeight() * oran));
        lblGorsel.setText("");
        lblGorsel.setIcon(new ImageIcon(ikon.getImage().getScaledInstance(w, h, Image.SCALE_SMOOTH)));
    }

    // ======================================================================
    //  FİLTRE VE YARDIMCI METOTLAR
    // ======================================================================

    // Seçili sekmeye ve filtre satırına uyan, sonuçlanmamış kayıtları tarih ve saat sırasıyla verir. gun null ise bütün tarihler alınır.
    // Kimin sorumlu olduğuna bakılmaz, herkesin kayıtları gelir; yalnızca "Görevlerim" kişiye özeldir.
    // "Yapıldı" veya "Yapılmadı" denen kayıt buradan kalkar, Görevler ekranında durmaya devam eder.
    private ArrayList<Gorev> kayitlariSec(LocalDate gun) {
        ArrayList<Gorev> liste = new ArrayList<>();
        for (Gorev g : Veri.tumGorevler()) {
            if (g.takvimdeGorunurMu() && sekmeyeUyar(g) && filtreyeUyar(g) && (gun == null || g.getTarih().equals(gun.toString()))) {
                liste.add(g);
            }
        }
        Veri.gorevSirala(liste);
        return liste;
    }

    // Kayıt, seçili sekmede gösterilsin mi?
    private boolean sekmeyeUyar(Gorev g) {
        if (filtre.equals("Tümü")) {
            return true;
        }
        if (filtre.equals("Görevlerim")) {
            return g.getSorumlu().equals(Veri.aktifKullanici.getKullaniciAdi());
        }
        // Not & Alarm, Duruşmalar, Son Süreler, İzinler: yalnızca o türdeki ajanda kayıtları
        return g instanceof AjandaKaydi && ((AjandaKaydi) g).getTur().equals(yeniKayitTuru());
    }

    // Bütün günler listelenirken görünen başlık
    private String tumListeBasligi() {
        switch (filtre) {
            case "Not & Alarm":
                return "Tüm not ve alarmlar";
            case "Duruşmalar":
                return "Tüm duruşmalar";
            case "Son Süreler":
                return "Tüm son süreler";
            case "İzinler":
                return "Tüm izinler";
            case "Görevlerim":
                return "Tüm görevlerim";
            default:
                return "Ajandadaki tüm kayıtlar";
        }
    }

    // Takvimdeki nokta rengi

    // PNG/JPEG seçtirir ve kontrol eder; uygun değilse null döner
    private File gorselSec() {
        JFileChooser secici = new JFileChooser();
        secici.setFileFilter(new FileNameExtensionFilter("PNG / JPEG görsel", "png", "jpg", "jpeg"));
        if (secici.showOpenDialog(Tasarim.pencere(this)) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = secici.getSelectedFile();
        String hata = Veri.dosyaKontrol(f, new String[] { ".png", ".jpg", ".jpeg" });
        if (!hata.isEmpty()) {
            Tasarim.hata(this, hata);
            return null;
        }
        return f;
    }

    // ======================================================================
    //  KAYIT İŞLEMLERİ
    // ======================================================================

    // Formdaki bilgileri doğrulayıp yeni kayıt ekler veya düzenlenen kaydı günceller
    private void kaydet() {
        String baslik = txtBaslik.getText().trim();
        if (baslik.isEmpty()) {
            Tasarim.uyari(this, "Başlık boş bırakılamaz.");
            txtBaslik.requestFocus();
            return;
        }
        if (baslik.length() > 100) {
            Tasarim.uyari(this, "Başlık en fazla 100 karakter olabilir.");
            return;
        }
        String saat;
        try {
            saat = Veri.saatOku(txtSaat.getText());
        } catch (Exception e) {
            Tasarim.uyari(this, "Saat SS:DD biçiminde olmalıdır (örnek 09:30).");
            txtSaat.requestFocus();
            return;
        }
        // Güncellemede kaydın türü değişmez; yeni kayıtta üstteki sekmeden gelir
        String tur = (duzenlenenKayit == null) ? yeniKayitTuru() : duzenlenenKayit.getTur();
        int alarm;
        if (cmbAlarm.getSelectedIndex() == Veri.ALARM_DIGER) {
            alarm = Veri.alarmHesapla(txtAlarmMiktar.getText(), cmbAlarmBirim.getSelectedIndex());
            if (alarm < 0) {
                Tasarim.uyari(this, "Alarm süresi 1 veya daha büyük bir tam sayı olmalı ve 365 günü geçmemelidir (örnek 2 Saat).");
                txtAlarmMiktar.requestFocus();
                return;
            }
        } else {
            alarm = Veri.ALARM_DAKIKALARI[cmbAlarm.getSelectedIndex()];
        }
        String aciklama = txtAciklama.getText().trim();

        String sorumlu = kullaniciAdlari.get(cmbSorumlu.getSelectedIndex());

        boolean yeniKayit = (duzenlenenKayit == null);
        AjandaKaydi a = duzenlenenKayit;
        if (yeniKayit) {
            a = new AjandaKaydi(Veri.yeniId(), seciliGun.toString(), saat, tur, baslik, aciklama,
                    sorumlu, "Aktif", "", alarm, false);
            a.setOlusturan(Veri.aktifKullanici.getKullaniciAdi());
        }

        // Yeni dosyaları veri klasörüne kopyala; biri bile kopyalanamazsa kayıt yapılmaz
        String eskiEkler = a.getEkler();
        String dosyaHatasi = Veri.gorevDosyalariKopyala(a, yeniDosyalar);
        if (!dosyaHatasi.isEmpty()) {
            Tasarim.uyari(this, dosyaHatasi + "\nKayıt yapılmadı; dosyayı listeden çıkarıp yeniden deneyin.");
            return;
        }
        // Formdan çıkarılan eski dosyaları kayıttan ayır (diskten silme işi kayıt başarılı olunca yapılır)
        for (String yol : cikarilanEkler) {
            a.ekCikar(yol);
        }
        a.setKontrolListesi(Gorev.kontrolListesiYap(txtKontrol.getText(), a.getKontrolListesi()));
        if (yeniKayit) {
            Veri.ajanda.add(a);
        } else {
            a.setTarih(seciliGun.toString());
            a.setSaat(saat);
            a.setBaslik(baslik);
            a.setAciklama(aciklama);
            a.sorumluDegistir(sorumlu);
            a.setAlarmDakika(alarm);
            a.setAlarmCaldi(false);   // Saat değişmiş olabilir; alarm yeniden kurulur
        }

        if (!Veri.ajandayiKaydet()) {
            Veri.gorevEkleriniGeriAl(a, eskiEkler);
            if (yeniKayit) {
                Veri.ajanda.remove(a);    // Dosyaya yazılamadıysa bellekte de tutma
            }
            return;
        }
        for (String yol : cikarilanEkler) {
            Veri.belgeSil(yol);
        }
        Veri.denetimEkle(yeniKayit ? "Ajanda kaydı eklendi" : "Ajanda kaydı güncellendi",
                a.getIsEmriNo() + " - " + tur + ": " + baslik + " (" + Veri.tarihYaz(a.getTarih()) + " " + saat + ") -> " + sorumlu);
        seciliKayit = a;
        listeTemizlendi = false;      // Kaydedilen kayıt listede görünsün
        if (yeniKayit && !filtreyeUyar(a)) {
            filtreyiTemizle();        // Yeni eklenen kayıt, açık filtre yüzünden görünmez kalmasın
        }
        formuTemizle();
    }

    // Formu boşaltır ve "yeni kayıt" moduna döner
    private void formuTemizle() {
        duzenlenenKayit = null;
        mevcutEkler.clear();
        cikarilanEkler.clear();
        yeniDosyalar.clear();
        dosyaModeli.clear();
        sorumluSec(Veri.aktifKullanici.getKullaniciAdi());
        txtKontrol.setText("");
        txtBaslik.setText("");
        txtSaat.setText("09:30");
        txtAciklama.setText("");
        cmbAlarm.setSelectedIndex(0);
        txtAlarmMiktar.setText("30");
        cmbAlarmBirim.setSelectedIndex(0);
        btnKaydet.setText("Takvime Kaydet");
        btnVazgec.setVisible(false);
        yenile();
    }

    // Satırdaki butonların işlemleri (ajanda kaydı ve görev için ortaktır)
    private void satirIslemi(Gorev g, String islem) {
        // Erteleme, güncelleme ve silmeyi her kullanıcı yapabilir (Görevler ekranıyla aynı kural)
        switch (islem) {
            case "Dosyalar":
                GorevlerEkrani.dosyalariAc(this, g);     // Bu iki pencere Görevler ekranıyla ortaktır
                yenile();
                return;
            case "Kontrol Listesi":
                GorevlerEkrani.kontrolListesiAc(this, g);
                yenile();
                return;
            case "Görevlere Git":
                ana.ekranAc(3);
                return;
            case "Yapıldı":
                gorevIslemi(g, "Yapıldı");               // Kural ve kayıt Görevler ekranıyla ortaktır
                return;
            case "Yapılmadı":
                if (Tasarim.onay(this, g.getIsEmriNo() + " için \"Yapılmadı\" işlemi yapılsın mı?")) {
                    gorevIslemi(g, "Yapılmadı");
                }
                return;
            case "Ertele":
                String cevap = (String) JOptionPane.showInputDialog(Tasarim.pencere(this), "Kaç gün ertelensin? (1-365)",
                        "Ertele", JOptionPane.QUESTION_MESSAGE, null, null, "1");
                if (cevap == null) {
                    return;                          // Kullanıcı vazgeçti
                }
                int gun;
                try {
                    gun = Integer.parseInt(cevap.trim());
                } catch (NumberFormatException e) {
                    Tasarim.uyari(this, "Lütfen 1 ile 365 arasında bir tam sayı girin.");
                    return;
                }
                if (gun < 1 || gun > 365) {
                    Tasarim.uyari(this, "Erteleme 1 ile 365 gün arasında olmalıdır.");
                    return;
                }
                g.setTarih(LocalDate.parse(g.getTarih()).plusDays(gun).toString());
                g.setDurum("Aktif");
                g.setAlarmCaldi(false);
                break;
            case "Güncelle":
                if (!(g instanceof AjandaKaydi)) {
                    ana.goreviGuncelle(g);               // Görevin önem, yineleme gibi alanları yalnız Görevler formunda var
                    return;
                }
                // Kaydı forma doldur; kaydet() güncelleme modunda çalışır
                AjandaKaydi a = (AjandaKaydi) g;
                duzenlenenKayit = a;
                seciliGun = LocalDate.parse(a.getTarih());
                txtBaslik.setText(a.getBaslik());
                txtSaat.setText(a.getSaat());
                txtAciklama.setText(a.getAciklama());
                alarmiFormaYaz(a.getAlarmDakika());
                sorumluSec(a.getSorumlu());
                String maddeler = "";
                for (String m : a.maddeler()) {
                    maddeler += (maddeler.isEmpty() ? "" : "\n") + m.substring(3).trim();   // "[x] " kısmı formda gösterilmez
                }
                txtKontrol.setText(maddeler);
                mevcutEkler.clear();
                cikarilanEkler.clear();
                yeniDosyalar.clear();
                dosyaModeli.clear();
                for (String yol : a.ekYollari()) {
                    mevcutEkler.add(yol);
                    dosyaModeli.addElement(Veri.ekAdi(yol) + "  (kayıtlı)");
                }
                lblFormBaslik.setText("Kaydı Güncelle");
                btnKaydet.setText("Güncellemeyi Kaydet");
                btnVazgec.setVisible(true);
                lblFormTarih.setText(seciliGun.format(Veri.TARIH_BICIMI));
                atamaZamaniGoster();
                formKart.scrollRectToVisible(new java.awt.Rectangle(0, 0, 10, 300));   // Formun üst kısmı görünsün diye kaydır
                txtBaslik.requestFocus();
                return;
            case "Sil":
                if (!Tasarim.onay(this, "\"" + g.getBaslik() + "\" kaydı silinsin mi? Bu işlem geri alınamaz.")) {
                    return;
                }
                String hata = Veri.gorevSil(g);          // Kural ve denetim kaydı Görevler ekranıyla ortaktır
                if (!hata.isEmpty()) {
                    Tasarim.uyari(this, hata);
                    return;
                }
                if (duzenlenenKayit == g) {
                    formuTemizle();                      // Silinen kayıt formda düzenleniyorsa formu da boşalt
                }
                yenile();
                return;
            default:
                return;
        }
        if (Veri.goreviKaydet(g)) {
            Veri.denetimEkle("Ajanda: " + islem, g.getIsEmriNo() + " - " + g.getBaslik() + " (" + Veri.tarihYaz(g.getTarih()) + ")");
        }
        yenile();
    }

    // Takvimden görev durumunu değiştirme (Görevler ekranıyla aynı kural kullanılır)
    private void gorevIslemi(Gorev g, String islem) {
        if (islem.equals("Yapıldı") && !GorevlerEkrani.yapildiOnayi(this, g)) {
            return;               // Başkasının görevi: "Hayır" dendi
        }
        String hata = Veri.gorevIslemi(g, islem);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        if (g == duzenlenenKayit) {
            formuTemizle();       // Sonuçlanan kayıt formda düzenleniyorsa formu boşalt
        }
        if (Veri.sonrakiTekrar != null) {
            Tasarim.bilgi(this, GorevlerEkrani.tekrarMesaji());
        }
        if (g.getDurum().equals("Onay Bekliyor") && GorevlerEkrani.kendiGoreviMi(g)) {
            Tasarim.bilgi(this, GorevlerEkrani.onayMesaji(g));
        }
        yenile();
    }

    // "Fotoğraf Yükle": seçili kayda fotoğraf ekler; panelde en son eklenen fotoğraf gösterilir
    private void seciliKayitaGorselYukle() {
        if (seciliKayit == null) {
            Tasarim.uyari(this, "Önce listeden bir kaydın başlığına tıklayarak seçin.");
            return;
        }
        File f = gorselSec();
        if (f == null) {
            return;
        }
        ArrayList<File> dosyalar = new ArrayList<>();
        dosyalar.add(f);
        String hata = Veri.gorevDosyaEkle(seciliKayit, dosyalar);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
        }
        yenile();
    }
}
