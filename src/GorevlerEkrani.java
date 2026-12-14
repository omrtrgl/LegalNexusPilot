import javax.swing.DefaultListModel;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// GorevlerEkrani: Ekip içi görev oluşturma, kontrol listesi, onay akışı ve geri alma.
// Oluşturulan her görev Takvim ve Ajanda ekranında otomatik görünür (Takvim görevleri bu listeden okur).
// Takvimden eklenen ajanda kayıtları da (hatırlatma, duruşma, son süre, izin) burada görev olarak listelenir.
// Üç sütun vardır: solda menü (bölümler, klasörler, listeler), ortada seçili bölümün görevleri, sağda yeni görev formu.
// Durum ve atama bölümleri de soldaki menüdedir; ortada ayrı bir sekme yoktur.
// Pencere üç sütuna yetmeyecek kadar darsa form, sol panelin altına iner; daha da darsa üçü alt alta gelir.
public class GorevlerEkrani extends EsnekEkran {
    private AnaPencere ana;
    private boolean bitenlerAcik = false; // "Sonuçlanan görevleri göster" butonuna basıldı mı?
    private ArrayList<String> kullaniciAdlari = new ArrayList<>(); // Sorumlu kutusundaki sıraya karşılık gelen kullanıcı adları

    private static final Font YILDIZ_YAZISI = new Font("Segoe MDL2 Assets", Font.PLAIN, 18);   // Windows 10 simge yazı tipi
    private static final Color YILDIZ_RENGI = new Color(224, 145, 0);
    private static final int FORM_GENISLIK = 400;
    private static final int FORM_YUKSEKLIK = 914;
    private static final int PANEL_GENISLIK = 280;     // Sol panel açıkken
    private static final int PANEL_KAPALI = 56;        // Sol panel daraltılmışken
    private static final int ORTA_EN_AZ = 748;         // Üç sütun için ortada gereken en az genişlik
    private static final int ORTA_EN_AZ_IKI = 620;     // İki sütun için ortada gereken en az genişlik

    private ListePaneli listePaneli;
    private YuvarlakPanel form;
    private JLabel lblBolumAdi;                        // Ortada, sol panelde seçili satırın adı
    private JLabel lblBolumBilgi;                      // Altında görev sayısı ve bölümün açıklaması
    private JLabel lblSirala;
    private JComboBox<String> cmbSirala;               // Sıralama ölçütü
    private YuvarlakButon btnYon;                      // Sıralamanın yönü; tıklanınca tersine döner
    private int siralama = 0;                          // Açık bölümde kullanılan ölçüt ve yön
    private boolean tersSira = false;
    private static int genelSiralama = 0;              // Seçilen sıralama; ekrandan çıkıp dönünce de korunsun diye static
    private static boolean genelTers = false;
    private GorevListesi siralananBolum = null;        // Sıralaması ayarlanmış olan bölüm
    private JScrollPane satirKaydirma;
    private JComboBox<String> cmbListe;                // Formda: görevin konacağı klasör veya liste
    private ArrayList<GorevListesi> listeSecenekleri = new ArrayList<>(); // Kutudaki sıraya karşılık gelen listeler (ilki null)

    private JTextField txtBaslik;
    private JComboBox<String> cmbSorumlu;
    private JTextField txtTarih;
    private JTextField txtSaat;
    private JComboBox<String> cmbOnem;
    private JComboBox<String> cmbYinele;
    private JComboBox<String> cmbAnimsat;
    private JTextField txtAnimsatMiktar;               // Bu üçü yalnızca "Diğer (kendim gireyim)" seçiliyken görünür
    private JComboBox<String> cmbAnimsatBirim;
    private JLabel lblAnimsatOnce;
    private JLabel lblAnimsatBilgi;                    // Aynı yerde, "Diğer" seçili değilken görünen açıklama
    private JTextArea txtAciklama;
    private JTextArea txtKontrol;
    private ArrayList<File> secilenDosyalar = new ArrayList<>();          // Formda seçilen, henüz kopyalanmamış dosyalar
    private DefaultListModel<String> dosyaModeli = new DefaultListModel<>(); // Aynı dosyaların ekranda görünen adları
    private JList<String> lstDosyalar;
    private JLabel lblSiradakiNo;
    private JLabel lblAtama;                      // Formda atama tarihi ve saati
    private JLabel lblFormBaslik;
    private YuvarlakButon btnKaydet;
    private YuvarlakButon btnVazgec;

    // "Güncelle" ile forma alınan görev; null ise form yeni görev oluşturur
    private Gorev duzenlenen;
    private ArrayList<String> mevcutEkler = new ArrayList<>();    // Görevde zaten bulunan dosyalar (formdaki listenin başında)
    private ArrayList<String> cikarilanEkler = new ArrayList<>(); // Formdan çıkarılan, kaydedince silinecek dosyalar
    private String formIlkHali = "";                              // Formda kaydedilmemiş değişiklik var mı diye karşılaştırmak için

    // "Bana Atananlar" ve "Atadığım Görevler" bölümleri: kişi ve durum süzgeci (yalnızca bu iki bölümde görünür)
    private static final String[] ATAMA_DURUMLARI = { "Açık işler", "Onay Bekliyor", "Gecikmiş", "Tamamlandı", "Tamamlanmadı", "Tüm durumlar" };
    private JComboBox<String> cmbAtananKisi;
    private JComboBox<String> cmbAtamaDurumu;
    private JLabel lblAtamaOzeti;
    private ArrayList<String> atananKisiler = new ArrayList<>();   // Kişi kutusundaki sıraya karşılık gelen kullanıcı adları

    // "Onay Bekleyenler" bölümü: toplu onaylama ve reddetme (yalnızca Kurucu Avukat'ta görünür)
    private static final int SATIR_BOYU = 112;       // Bir görev satırının yüksekliği
    private static final int SECIM_SUTUNU = 30;                    // Satırların solunda seçim kutusu için bırakılan yer
    private JCheckBox chkTumunuSec;
    private YuvarlakButon btnTopluOnayla;
    private YuvarlakButon btnTopluReddet;
    private ArrayList<Gorev> onaySecilenler = new ArrayList<>();   // Kutusu işaretli görevler
    private ArrayList<JCheckBox> onayKutulari = new ArrayList<>(); // Ekrandaki kutular ve aynı sırayla görevleri
    private ArrayList<Gorev> onayGorevleri = new ArrayList<>();
    private boolean kutuDolduruluyor = false;                      // Kutu doldurulurken ekran boşuna yenilenmesin
    private YuvarlakPanel listeKart;
    private JPanel satirPaneli;

    public GorevlerEkrani(AnaPencere ana) {
        this.ana = ana;
        setBackground(Tasarim.ARKA_PLAN);

        // ---- Sol: bölümler, klasörler ve listeler ----
        Veri.listeleriHazirla();
        listePaneli = new ListePaneli(this);
        add(listePaneli);

        // ---- Sağ: yeni görev / güncelleme formu (sütunların yeri yerlestir() metodunda verilir) ----
        form = Tasarim.kart(0, 0, FORM_GENISLIK, FORM_YUKSEKLIK);
        lblFormBaslik = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblFormBaslik.setBounds(20, 18, 360, 24);
        form.add(lblFormBaslik);
        lblSiradakiNo = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblSiradakiNo.setBounds(20, 40, 360, 16);
        form.add(lblSiradakiNo);
        lblAtama = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblAtama.setBounds(20, 56, 360, 16);
        form.add(lblAtama);

        form.add(etiket("Görev başlığı *", 20, 74));
        txtBaslik = Tasarim.metinKutusu();
        txtBaslik.setBounds(20, 94, 360, 36);
        form.add(txtBaslik);

        form.add(etiket("Sorumlu *", 20, 140));
        cmbSorumlu = Tasarim.secimKutusu(new String[0]);
        for (Kullanici k : Veri.kullanicilar) {
            if (k.isAktif()) {
                cmbSorumlu.addItem(k.getAdSoyad() + " (" + k.getRol() + ")");
                kullaniciAdlari.add(k.getKullaniciAdi());
            }
        }
        cmbSorumlu.setBounds(20, 160, 360, 34);
        form.add(cmbSorumlu);

        form.add(etiket("Klasör / liste (isteğe bağlı)", 20, 202));
        cmbListe = Tasarim.secimKutusu(new String[0]);
        cmbListe.setBounds(20, 222, 360, 34);
        cmbListe.setToolTipText("Görev, soldaki menünüzde seçtiğiniz klasöre veya listeye konur");
        form.add(cmbListe);

        form.add(etiket("Son tarih (gg.aa.yyyy) *", 20, 264));
        txtTarih = Tasarim.metinKutusu();
        txtTarih.setText(LocalDate.now().format(Veri.TARIH_BICIMI));
        txtTarih.setBounds(20, 284, 175, 36);
        form.add(txtTarih);
        form.add(etiket("Saat (SS:DD) *", 205, 264));
        txtSaat = Tasarim.metinKutusu();
        txtSaat.setText("09:00");
        txtSaat.setBounds(205, 284, 175, 36);
        form.add(txtSaat);

        form.add(etiket("Önem derecesi", 20, 328));
        cmbOnem = Tasarim.secimKutusu(Veri.ONEM_DERECELERI);
        cmbOnem.setSelectedItem("Normal");
        cmbOnem.setBounds(20, 348, 175, 34);
        form.add(cmbOnem);
        form.add(etiket("Yinele", 205, 328));
        cmbYinele = Tasarim.secimKutusu(Veri.YINELEME);
        cmbYinele.setToolTipText("Görev sonuçlanınca aynı görev sıradaki tarihle yeniden oluşturulur");
        cmbYinele.setBounds(205, 348, 175, 34);
        form.add(cmbYinele);

        form.add(etiket("Bana anımsat", 20, 390));
        cmbAnimsat = Tasarim.secimKutusu(Veri.ALARM_ADLARI);
        cmbAnimsat.removeItemAt(0);
        cmbAnimsat.insertItemAt("Anımsatma yok", 0);      // Takvimdeki "Alarm Kapalı" seçeneğinin buradaki adı
        cmbAnimsat.setSelectedIndex(0);
        cmbAnimsat.setBounds(20, 410, 175, 34);
        form.add(cmbAnimsat);
        cmbAnimsat.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                digerAnimsatmayiGoster();
            }
        });
        // "Diğer (kendim gireyim)" seçilince: [ 30 ] [ Dakika ] önce
        txtAnimsatMiktar = Tasarim.metinKutusu();
        txtAnimsatMiktar.setText("30");
        txtAnimsatMiktar.setToolTipText("Son tarihten ne kadar önce anımsatılsın?");
        txtAnimsatMiktar.setBounds(205, 410, 52, 34);
        form.add(txtAnimsatMiktar);
        cmbAnimsatBirim = Tasarim.secimKutusu(Veri.ALARM_BIRIMLERI);
        cmbAnimsatBirim.setBounds(261, 410, 84, 34);
        form.add(cmbAnimsatBirim);
        lblAnimsatOnce = Tasarim.etiket("önce", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
        lblAnimsatOnce.setBounds(349, 410, 34, 34);
        form.add(lblAnimsatOnce);
        lblAnimsatBilgi = Tasarim.etiket("<html>Program açıkken görevin sorumlusuna çalar.</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblAnimsatBilgi.setBounds(205, 410, 175, 34);
        form.add(lblAnimsatBilgi);
        digerAnimsatmayiGoster();

        form.add(etiket("Açıklama", 20, 452));
        txtAciklama = Tasarim.metinAlani();
        javax.swing.JScrollPane k1 = Tasarim.kaydir(txtAciklama);
        k1.setBounds(20, 472, 360, 62);
        form.add(k1);

        form.add(etiket("Kontrol listesi (her satıra bir madde)", 20, 542));
        txtKontrol = Tasarim.metinAlani();
        javax.swing.JScrollPane k2 = Tasarim.kaydir(txtKontrol);
        k2.setBounds(20, 562, 360, 84);
        form.add(k2);

        // Dosya ekleme: fotoğraf, PDF, Word, Excel, ZIP... tür sınırı yoktur, birden çok dosya seçilebilir
        form.add(etiket("Dosyalar (her tür, dosya başına en çok 100 MB)", 20, 654));
        lstDosyalar = new JList<>(dosyaModeli);
        lstDosyalar.setFont(Tasarim.KUCUK);
        JScrollPane k3 = Tasarim.kaydir(lstDosyalar);
        k3.setBounds(20, 674, 360, 70);
        form.add(k3);
        YuvarlakButon btnDosyaEkle = Tasarim.buton("+ Dosya Ekle", false);
        btnDosyaEkle.setBounds(20, 750, 175, 34);
        form.add(btnDosyaEkle);
        btnDosyaEkle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formaDosyaEkle(dosyaSec(GorevlerEkrani.this));
            }
        });
        YuvarlakButon btnDosyaCikar = Tasarim.buton("Seçiliyi Çıkar", false);
        btnDosyaCikar.setBounds(205, 750, 175, 34);
        form.add(btnDosyaCikar);
        btnDosyaCikar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formdanDosyaCikar();
            }
        });

        JLabel lblKural = Tasarim.etiket("<html>Görev kaydedilince takvime otomatik eklenir. Sorumlu kişi \"Yapıldı\" "
                + "deyince görev onaya gider, onaylanınca takvimden kalkar.</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblKural.setBounds(20, 792, 360, 52);
        form.add(lblKural);

        btnVazgec = Tasarim.buton("Vazgeç", false);
        btnVazgec.setBounds(20, 850, 110, 40);
        form.add(btnVazgec);
        btnVazgec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formuTemizle();
                yenile();
            }
        });
        btnKaydet = Tasarim.buton("", true);
        form.add(btnKaydet);
        btnKaydet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formuKaydet();
            }
        });
        add(form);

        // ---- Orta: seçili bölümün adı, açıklaması ve görev satırları ----
        listeKart = Tasarim.kart(0, 0, ORTA_EN_AZ, 300);
        lblBolumAdi = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
        listeKart.add(lblBolumAdi);
        lblBolumBilgi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        listeKart.add(lblBolumBilgi);
        siralamaOlustur();
        atamaSuzgeciOlustur();
        topluOnayOlustur();
        satirPaneli = new JPanel(null);
        satirPaneli.setOpaque(false);
        satirKaydirma = new JScrollPane(satirPaneli);
        satirKaydirma.setBorder(null);
        satirKaydirma.setOpaque(false);
        satirKaydirma.getViewport().setOpaque(false);
        satirKaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        satirKaydirma.getVerticalScrollBar().setUnitIncrement(24);
        listeKart.add(satirKaydirma);
        add(listeKart);

        hepsiOrantili(form);       // Form genişleyince alanları da genişler
        listeKutusunuDoldur();
        formuTemizle();
        yerlestir();                         // Sonraki boyut değişimlerinde EsnekEkran çağırır
    }

    // Sütunların yerini pencere genişliğine göre hesaplar, sonra içeriği çizer
    protected void yerlestir() {
        int genislik = genislik();
        boolean kapali = listePaneli.kapaliMi();
        int panel = kapali ? PANEL_KAPALI : PANEL_GENISLIK;
        int ucSutun = 24 + panel + ARA + ORTA_EN_AZ + ARA + FORM_GENISLIK + 24;
        int ortaX;
        int ortaY = 20;
        int ortaGenislik;
        int ortaBoyu = 0;
        int enAzYukseklik;
        if (genislik >= ucSutun) {
            enAzYukseklik = 20 + FORM_YUKSEKLIK + 24;
            int kartBoyu = Math.max(getHeight(), enAzYukseklik) - 44;
            listePaneli.boyutla(24, 20, panel, kapali ? PANEL_KAPALI : kartBoyu);
            boyutla(form, genislik - 24 - FORM_GENISLIK, 20, FORM_GENISLIK, FORM_YUKSEKLIK);
            ortaX = 24 + panel + ARA;
            ortaGenislik = genislik - ortaX - ARA - FORM_GENISLIK - 24;
        } else if (genislik >= 24 + FORM_GENISLIK + ARA + ORTA_EN_AZ_IKI + 24) {
            // Orta genişlik: solda panel, altında form
            int panelBoyu = kapali ? PANEL_KAPALI : 440;
            enAzYukseklik = 20 + panelBoyu + ARA + FORM_YUKSEKLIK + 24;
            listePaneli.boyutla(24, 20, FORM_GENISLIK, panelBoyu);
            boyutla(form, 24, 20 + panelBoyu + ARA, FORM_GENISLIK, FORM_YUKSEKLIK);
            ortaX = 24 + FORM_GENISLIK + ARA;
            ortaGenislik = genislik - ortaX - 24;
        } else {
            // Dar pencere: panel, görev listesi ve form alt alta
            int panelBoyu = kapali ? PANEL_KAPALI : 300;
            int listeBoyu = 620;
            ortaX = 24;
            ortaY = 20 + panelBoyu + ARA;
            ortaGenislik = genislik - 48;
            enAzYukseklik = ortaY + listeBoyu + ARA + FORM_YUKSEKLIK + 24;
            listePaneli.boyutla(24, 20, ortaGenislik, panelBoyu);
            boyutla(form, 24, ortaY + listeBoyu + ARA, ortaGenislik, FORM_YUKSEKLIK);
            ortaBoyu = listeBoyu;
        }
        if (ortaBoyu == 0) {
            ortaBoyu = Math.max(getHeight(), enAzYukseklik) - 44;      // Yan yana düzende liste bütün yüksekliği kullanır
        }
        listeKart.setBounds(ortaX, ortaY, ortaGenislik, ortaBoyu);
        yukseklikAyarla(enAzYukseklik);

        // Ortadaki kart: başlık, açıklama ve yalnızca atama bölümlerinde görünen süzgeç kutuları
        int ic = ortaGenislik - 40;
        int yarim = (ic - 8) / 2;
        lblBolumAdi.setBounds(20, 14, ic - 314, 26);
        lblSirala.setBounds(ic - 284, 8, 46, 30);
        cmbSirala.setBounds(ic - 236, 8, 150, 30);
        btnYon.setBounds(ic - 80, 8, 100, 30);
        lblBolumBilgi.setBounds(20, 40, ic, 20);
        cmbAtananKisi.setBounds(20, 70, yarim, 34);
        cmbAtamaDurumu.setBounds(28 + yarim, 70, yarim, 34);
        lblAtamaOzeti.setBounds(20, 112, ic, 20);
        int butonEni = Math.min(190, (ic - 128) / 2);
        chkTumunuSec.setBounds(22, 70, 110, 34);
        btnTopluOnayla.setBounds(140, 70, butonEni, 34);
        btnTopluReddet.setBounds(148 + butonEni, 70, butonEni, 34);
        yenile();
    }

    // Sol panelde bir satır seçilince: yalnız o satırın görevleri gösterilir
    void bolumAc(String kod) {
        GorevListesi bolum = Veri.hazirBolum(kod);
        listePaneli.sec(bolum == null ? Veri.hazirBolum("tum") : bolum);   // "Onay Bekleyenler" yalnızca Kurucu Avukat'ta vardır
    }

    void listeSecildi(GorevListesi l) {
        if (duzenlenen == null) {              // Güncellemede kutu, görevin bulunduğu yeri göstermeye devam eder
            cmbListe.setSelectedIndex(Math.max(0, listeSecenekleri.indexOf(l)));   // Klasör/liste açıksa yeni görev de oraya eklensin
        }
        bitenlerAcik = false;
        siralananBolum = null;                 // Aynı bölüme yeniden tıklanınca da varsayılan sıralama gelsin
        onaySecilenler.clear();                // Her açılışta seçim boş başlar; unutulan seçim yanlışlıkla onaylanmasın
        if (atamaBolumuMu()) {
            atamaKisileriniDoldur();
        }
        yenile();
        satirKaydirma.getVerticalScrollBar().setValue(0);
    }

    // Klasör veya liste eklenince, silinince ya da adı değişince
    void listelerDegisti() {
        listeKutusunuDoldur();
        yenile();
    }

    // Formdaki kutu: ilk seçenek boş, sonra her klasör ve altında "Klasör / Liste" biçiminde listeleri
    private void listeKutusunuDoldur() {
        GorevListesi onceki = cmbListe.getSelectedIndex() > 0 ? listeSecenekleri.get(cmbListe.getSelectedIndex()) : null;
        cmbListe.removeAllItems();
        listeSecenekleri.clear();
        ArrayList<GorevListesi> klasorler = Veri.listelerim("Klasör", 0);
        cmbListe.addItem(klasorler.isEmpty() ? "Henüz klasörünüz yok" : "Seçilmedi");
        cmbListe.setEnabled(!klasorler.isEmpty());
        listeSecenekleri.add(null);
        for (GorevListesi klasor : klasorler) {
            cmbListe.addItem(klasor.getAd());
            listeSecenekleri.add(klasor);
            for (GorevListesi l : Veri.listelerim("Liste", klasor.getId())) {
                cmbListe.addItem(klasor.getAd() + " / " + l.getAd());
                listeSecenekleri.add(l);
            }
        }
        cmbListe.setSelectedIndex(Math.max(0, listeSecenekleri.indexOf(onceki)));
    }

    // Görevlerden yalnızca sol panelde seçili satıra uyanları bırakır
    private ArrayList<Gorev> panelSuz(ArrayList<Gorev> gorevler) {
        ArrayList<Gorev> sonuc = new ArrayList<>();
        for (Gorev g : gorevler) {
            if (Veri.listedeMi(g, listePaneli.getSecili())) {
                sonuc.add(g);
            }
        }
        return sonuc;
    }

    // Ortadaki kartın sağ üstü: sıralama ölçütü ve yönü. Bütün bölümlerde geçerlidir.
    private void siralamaOlustur() {
        lblSirala = Tasarim.etiket("Sırala", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        listeKart.add(lblSirala);
        cmbSirala = Tasarim.secimKutusu(Veri.SIRALAMA);
        cmbSirala.setFont(Tasarim.KUCUK);
        cmbSirala.setSelectedIndex(siralama);
        cmbSirala.setToolTipText("Görevler neye göre sıralansın? Sabitlenen görevler her zaman en üstte kalır.");
        listeKart.add(cmbSirala);
        btnYon = Tasarim.buton("", false);
        btnYon.setFont(Tasarim.KUCUK_KALIN);
        btnYon.setMargin(new Insets(0, 0, 0, 0));
        btnYon.setToolTipText("Sıralamayı tersine çevirir");
        listeKart.add(btnYon);
        cmbSirala.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (kutuDolduruluyor) {
                    return;
                }
                siralama = cmbSirala.getSelectedIndex();
                tersSira = false;                // Her ölçüt kendi doğal yönüyle başlar
                siralamayiSakla();
                yenile();
                satirKaydirma.getVerticalScrollBar().setValue(0);
            }
        });
        btnYon.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                tersSira = !tersSira;
                siralamayiSakla();
                yenile();
                satirKaydirma.getVerticalScrollBar().setValue(0);
            }
        });
    }

    // Bölüm değişince sıralamayı ayarlar: "Tamamlananlar" ve "Tamamlanmayanlar" her açılışta en son yapılandan başlar,
    // diğer bölümler kullanıcının son seçtiği sıralamayı kullanır
    private void siralamayiAyarla(GorevListesi bolum) {
        if (bolum == siralananBolum) {
            return;
        }
        siralananBolum = bolum;
        boolean biten = bolum.bitenleriGosterirMi();
        siralama = biten ? Veri.EN_SON_YAPILAN : genelSiralama;
        tersSira = biten ? false : genelTers;
        kutuDolduruluyor = true;
        cmbSirala.setSelectedIndex(siralama);
        kutuDolduruluyor = false;
    }

    // Biten bölümlerinde yapılan seçim geçicidir, diğer bölümlerin sıralamasını değiştirmez
    private void siralamayiSakla() {
        if (!listePaneli.getSecili().bitenleriGosterirMi()) {
            genelSiralama = siralama;
            genelTers = tersSira;
        }
    }

    // "Bana Atananlar" ve "Atadığım Görevler" bölümlerinin kişi ve durum kutuları ile özet satırı
    private void atamaSuzgeciOlustur() {
        ActionListener suz = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (!kutuDolduruluyor) {
                    yenile();
                }
            }
        };
        cmbAtananKisi = Tasarim.secimKutusu(new String[0]);
        cmbAtananKisi.addActionListener(suz);
        listeKart.add(cmbAtananKisi);
        cmbAtamaDurumu = Tasarim.secimKutusu(ATAMA_DURUMLARI);
        cmbAtamaDurumu.setToolTipText("Hangi durumdaki görevler gösterilsin?");
        cmbAtamaDurumu.addActionListener(suz);
        listeKart.add(cmbAtamaDurumu);
        lblAtamaOzeti = Tasarim.etiket("", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        listeKart.add(lblAtamaOzeti);
    }

    // "Onay Bekleyenler"in üstündeki satır: tümünü seç, seçilenleri onayla, seçilenleri reddet
    private void topluOnayOlustur() {
        chkTumunuSec = new JCheckBox("Tümünü seç");
        chkTumunuSec.setFont(Tasarim.KUCUK_KALIN);
        chkTumunuSec.setOpaque(false);
        listeKart.add(chkTumunuSec);
        chkTumunuSec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onaySecilenler.clear();
                if (chkTumunuSec.isSelected()) {
                    onaySecilenler.addAll(onayGorevleri);
                }
                for (JCheckBox kutu : onayKutulari) {
                    kutu.setSelected(chkTumunuSec.isSelected());
                }
                onaySeciminiGoster();
            }
        });
        btnTopluOnayla = Tasarim.buton("", true);
        btnTopluOnayla.setFont(Tasarim.KUCUK_KALIN);
        btnTopluOnayla.setMargin(new Insets(0, 0, 0, 0));
        listeKart.add(btnTopluOnayla);
        btnTopluOnayla.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                topluIslem("Onayla");
            }
        });
        btnTopluReddet = Tasarim.buton("", false);
        btnTopluReddet.setFont(Tasarim.KUCUK_KALIN);
        btnTopluReddet.setMargin(new Insets(0, 0, 0, 0));
        listeKart.add(btnTopluReddet);
        btnTopluReddet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                topluIslem("Reddet");
            }
        });
    }

    private boolean onayBolumuMu() {
        return listePaneli.getSecili().getSimge().equals("onay");
    }

    // Görevin solundaki seçim kutusunu ekler
    private void secimKutusuEkle(final Gorev g, int y) {
        final JCheckBox kutu = new JCheckBox("", onaySecilenler.contains(g));
        kutu.setOpaque(false);
        kutu.setBounds(2, y + 36, 24, 30);
        kutu.setToolTipText("Toplu onaylama veya reddetme için seç");
        kutu.getAccessibleContext().setAccessibleName("Seç: " + g.getBaslik());
        kutu.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (kutu.isSelected()) {
                    onaySecilenler.add(g);
                } else {
                    onaySecilenler.remove(g);
                }
                onaySeciminiGoster();
            }
        });
        satirPaneli.add(kutu);
        onayKutulari.add(kutu);
        onayGorevleri.add(g);
    }

    // Butonlardaki sayıyı ve "Tümünü seç" kutusunu seçime göre ayarlar; seçim yoksa butonlar pasiftir
    private void onaySeciminiGoster() {
        int sayi = onaySecilenler.size();
        btnTopluOnayla.setText("Seçilenleri Onayla (" + sayi + ")");
        btnTopluReddet.setText("Seçilenleri Reddet (" + sayi + ")");
        btnTopluOnayla.setEnabled(sayi > 0);
        if (sayi > 0) {                        // Pasifken mavi zeminde yazı okunmuyor, o yüzden beyaz olur
            btnTopluOnayla.renkleriAyarla(Tasarim.ANA_MAVI, null, Color.WHITE);
        } else {
            btnTopluOnayla.renkleriAyarla(Tasarim.KART, Tasarim.KENAR, Tasarim.YAZI);
        }
        btnTopluReddet.setEnabled(sayi > 0);
        chkTumunuSec.setEnabled(!onayGorevleri.isEmpty());
        chkTumunuSec.setSelected(sayi > 0 && sayi == onayGorevleri.size());
    }

    // Seçilen görevlerin hepsini onaylar veya reddeder
    private void topluIslem(String islem) {
        boolean onayla = islem.equals("Onayla");
        int sayi = onaySecilenler.size();
        String soru = onayla ? sayi + " görev onaylansın mı?\nGörevler Tamamlananlar bölümüne geçer."
                : sayi + " görev reddedilsin mi?\nGörevler yeniden aktif olur, sorumluları tamamlayıp tekrar bildirir.";
        if (!Tasarim.onay(this, soru)) {
            return;
        }
        ArrayList<String> sorunlar = new ArrayList<>();
        int gorevSayisi = Veri.tumGorevler().size();
        int basarili = Veri.topluGorevIslemi(new ArrayList<>(onaySecilenler), islem, sorunlar);
        int tekrar = Veri.tumGorevler().size() - gorevSayisi;      // Yinelenen görevlerin yeni oluşan sıradakileri
        onaySecilenler.clear();
        if (duzenlenen != null && !duzenlenen.takvimdeGorunurMu()) {
            formuTemizle();                   // Sonuçlanan görev formda açıksa güncelleme biter
        }
        yenile();
        String mesaj = basarili + " görev " + (onayla ? "onaylandı." : "reddedildi ve yeniden aktif oldu.");
        if (tekrar > 0) {
            mesaj += "\nYinelenen " + tekrar + " görevin sıradakisi oluşturuldu.";
        }
        if (sorunlar.isEmpty()) {
            Tasarim.bilgi(this, mesaj);
            return;
        }
        mesaj += "\n" + sorunlar.size() + " görevde işlem yapılamadı:";
        for (int i = 0; i < sorunlar.size() && i < 10; i++) {      // Pencere ekrana sığsın diye en çok 10 satır
            mesaj += "\n" + sorunlar.get(i);
        }
        Tasarim.uyari(this, mesaj);
    }

    // Kişi kutusunu doldurur: "Bana Atananlar"da işi verenler, "Atadığım Görevler"de benim iş verdiklerim
    private void atamaKisileriniDoldur() {
        boolean banaMi = listePaneli.getSecili().getSimge().equals("bana");
        cmbAtananKisi.setToolTipText(banaMi ? "Kimin verdiği görevler gösterilsin?" : "Kime atadığınız görevler gösterilsin?");
        kutuDolduruluyor = true;
        cmbAtananKisi.removeAllItems();
        atananKisiler.clear();
        cmbAtananKisi.addItem("Herkes");
        atananKisiler.add("");
        for (Gorev g : panelSuz(Veri.atamalar(banaMi, "", ""))) {
            String kisi = banaMi ? g.getOlusturan() : g.getSorumlu();
            if (!atananKisiler.contains(kisi)) {
                atananKisiler.add(kisi);
                cmbAtananKisi.addItem(Veri.kisiAdi(kisi));
            }
        }
        cmbAtamaDurumu.setSelectedIndex(0);
        kutuDolduruluyor = false;
    }

    // Açık olan atama bölümünde, seçilen kişi ve duruma uyan görevleri verir; özet satırını da yazar
    private ArrayList<Gorev> atamalariSuz() {
        boolean banaMi = listePaneli.getSecili().getSimge().equals("bana");
        String kisi = atananKisiler.get(cmbAtananKisi.getSelectedIndex());
        lblAtamaOzeti.setText("Açık " + panelSuz(Veri.atamalar(banaMi, kisi, "Açık")).size()
                + "   |   Onay bekleyen " + panelSuz(Veri.atamalar(banaMi, kisi, "Onay Bekliyor")).size()
                + "   |   Gecikmiş " + panelSuz(Veri.atamalar(banaMi, kisi, "Gecikmiş")).size()
                + "   |   Tamamlanan " + panelSuz(Veri.atamalar(banaMi, kisi, "Tamamlandı")).size()
                + "   |   Tamamlanmayan " + panelSuz(Veri.atamalar(banaMi, kisi, "Tamamlanmadı")).size()
                + "   |   Toplam " + panelSuz(Veri.atamalar(banaMi, kisi, "")).size());
        String durum = ATAMA_DURUMLARI[cmbAtamaDurumu.getSelectedIndex()];
        if (durum.equals("Açık işler")) {
            durum = "Açık";
        } else if (durum.equals("Tüm durumlar")) {
            durum = "";
        }
        return panelSuz(Veri.atamalar(banaMi, kisi, durum));
    }

    private JLabel etiket(String metin, int x, int y) {
        JLabel lbl = Tasarim.etiket(metin, Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        lbl.setBounds(x, y, 360, 18);
        return lbl;
    }

    // Ortadaki listeyi ve soldaki sayıları yeniden çizer
    void yenile() {
        GorevListesi secim = listePaneli.getSecili();
        siralamayiAyarla(secim);
        boolean atama = atamaBolumuMu();
        lblSiradakiNo.setText(duzenlenen == null ? "İş emri numarası otomatik verilir. Sıradaki: " + Veri.yeniIsEmriNo()
                : duzenlenen.getIsEmriNo() + " numaralı görevi güncelliyorsunuz.");
        atamaZamaniGoster();
        cmbAtananKisi.setVisible(atama);
        cmbAtamaDurumu.setVisible(atama);
        lblAtamaOzeti.setVisible(atama);
        boolean onay = onayBolumuMu();
        chkTumunuSec.setVisible(onay);
        btnTopluOnayla.setVisible(onay);
        btnTopluReddet.setVisible(onay);

        // Önce açık görevler, sonra bitenler. Atama bölümlerinde bunu kişi ve durum kutuları belirler.
        ArrayList<Gorev> liste = new ArrayList<>();
        ArrayList<Gorev> bitenler = new ArrayList<>();
        if (atama) {
            liste = atamalariSuz();
            Veri.gorevSirala(liste, siralama, tersSira);
        } else {
            for (Gorev g : panelSuz(Veri.tumGorevler())) {
                if (g.takvimdeGorunurMu()) {
                    liste.add(g);
                } else {
                    bitenler.add(g);
                }
            }
            Veri.gorevSirala(liste, siralama, tersSira);
            Veri.gorevSirala(bitenler, siralama, tersSira);
            if (secim.bitenleriGosterirMi()) {
                liste.addAll(bitenler);          // Bu bölümde bitenler saklanmaz
                bitenler.clear();
            }
        }
        lblBolumAdi.setText(secim.getAd());
        btnYon.setText(Veri.SIRALAMA_YONLERI[siralama][tersSira ? 1 : 0]);
        lblBolumBilgi.setText(liste.size() + " görev   |   " + ListePaneli.aciklama(secim)
                + (secim.getSimge().equals("tum") ? "   |   " + Veri.gorevToplami() : ""));

        satirPaneli.removeAll();
        onayKutulari.clear();
        onayGorevleri.clear();
        onaySecilenler.retainAll(liste);       // Listeden çıkan (tek tek onaylanan, silinen...) görev seçili kalmasın
        int y = 0;
        for (Gorev g : liste) {
            satirPaneli.add(gorevSatiri(g, y));
            if (onay) {
                secimKutusuEkle(g, y);
            }
            y += SATIR_BOYU + 10;
        }
        onaySeciminiGoster();
        if (liste.isEmpty()) {
            JLabel bos = Tasarim.etiket(bosMesaji(secim, atama, !bitenler.isEmpty()), Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            bos.setBounds(0, 4, satirGenisligi(), 24);
            satirPaneli.add(bos);
            y = 40;
        }
        // Biten görevler listenin altında gizli durur, butonla açılır
        if (!bitenler.isEmpty()) {
            YuvarlakButon btnBitenler = Tasarim.buton("Sonuçlanan görevleri " + (bitenlerAcik ? "gizle" : "göster")
                    + " (" + bitenler.size() + ")", false);
            btnBitenler.setFont(Tasarim.KUCUK_KALIN);
            btnBitenler.setBounds(0, y, 260, 32);
            btnBitenler.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    bitenlerAcik = !bitenlerAcik;
                    yenile();
                }
            });
            satirPaneli.add(btnBitenler);
            y += 44;
            if (bitenlerAcik) {
                for (Gorev g : bitenler) {
                    satirPaneli.add(gorevSatiri(g, y));
                    y += SATIR_BOYU + 10;
                }
            }
        }
        int ust = 72;
        if (atama) {
            ust = 142;                    // Süzgeç kutuları ve özet satırı için yer bırakılır
        } else if (onay) {
            ust = 116;                    // Toplu onay satırı için yer bırakılır
        }
        satirPaneli.setPreferredSize(new Dimension(listeKart.getWidth() - 44, y));
        satirPaneli.revalidate();
        satirKaydirma.setBounds(20, ust, listeKart.getWidth() - 24, listeKart.getHeight() - ust - 20);
        listePaneli.ciz();                // Soldaki sayılar da güncellensin
        revalidate();
        repaint();
        ana.rozetleriGuncelle();
    }

    // Kişiler arası atamaları gösteren iki bölümden biri mi açık?
    private boolean atamaBolumuMu() {
        String kod = listePaneli.getSecili().getSimge();
        return kod.equals("bana") || kod.equals("atadigim");
    }

    // Ortada gösterilecek görev yoksa yazılacak açıklama
    private String bosMesaji(GorevListesi secim, boolean atama, boolean bitenVar) {
        if (atama) {
            return "Seçtiğiniz kişi ve duruma uyan görev yok.";
        }
        if (bitenVar) {
            return "Burada açık görev kalmadı.";
        }
        if (secim.getSimge().equals("onay")) {
            return "Onay bekleyen görev yok.";
        }
        if (secim.favoriMi()) {
            return "Henüz favori görev yok. Görevin solundaki yıldıza tıklayınca burada görünür.";
        }
        if (secim.listeMi() || secim.klasorMu()) {
            return "Burada henüz görev yok. Var olan bir görevi \"Listeye Ekle\" butonuyla, yenisini formdan ekleyin.";
        }
        return "Bu bölümde görev yok.";
    }

    // Bir görev satırı: bilgiler + duruma göre işlem butonları (her görevin kendi butonları vardır)
    private JPanel gorevSatiri(final Gorev g, int y) {
        // Formda güncellenen görev mavi çerçeveyle belli olur
        YuvarlakPanel satir = new YuvarlakPanel(Tasarim.KART, g == duzenlenen ? Tasarim.MAVI_YAZI : Tasarim.KENAR, 12, false);
        int gen = satirGenisligi();
        satir.setBounds(onayBolumuMu() ? SECIM_SUTUNU : 0, y, gen, SATIR_BOYU);

        // Favori yıldızı: dolu = favorilerde, boş = değil
        boolean favori = Veri.favoriMi(g);
        YuvarlakButon btnYildiz = new YuvarlakButon(favori ? "\uE735" : "\uE734", null, null,
                favori ? YILDIZ_RENGI : Tasarim.SOLUK_YAZI);
        btnYildiz.setFont(YILDIZ_YAZISI);
        btnYildiz.setMargin(new Insets(0, 0, 0, 0));
        btnYildiz.setBounds(7, 14, 34, 34);
        btnYildiz.setToolTipText(favori ? "Favorilerden çıkar" : "Favorilere ekle");
        btnYildiz.getAccessibleContext().setAccessibleName((favori ? "Favorilerden çıkar: " : "Favorilere ekle: ") + g.getBaslik());
        btnYildiz.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Veri.favoriDegistir(g);        // Yazılamazsa Veri sınıfı hatayı gösterir
                yenile();
            }
        });
        satir.add(btnYildiz);

        // Sabitleme iğnesi: dolu = en üste sabitlenmiş
        boolean sabit = Veri.sabitMi(g);
        YuvarlakButon btnSabit = new YuvarlakButon(sabit ? "\uE840" : "\uE718", sabit ? Tasarim.SECILI_ARKA : null, null,
                sabit ? Tasarim.MAVI_YAZI : Tasarim.SOLUK_YAZI);
        btnSabit.setFont(YILDIZ_YAZISI);
        btnSabit.setMargin(new Insets(0, 0, 0, 0));
        btnSabit.setBounds(7, 54, 34, 34);
        btnSabit.setToolTipText(sabit ? "Sabitlemeyi kaldır" : "Görevi listenin en üstüne sabitle");
        btnSabit.getAccessibleContext().setAccessibleName((sabit ? "Sabitlemeyi kaldır: " : "Sabitle: ") + g.getBaslik());
        btnSabit.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Veri.sabitDegistir(g);         // Yazılamazsa Veri sınıfı hatayı gösterir
                yenile();
                if (Veri.sabitMi(g)) {
                    satirKaydirma.getVerticalScrollBar().setValue(0);      // Sabitlenen görev en üste gitti, orası görünsün
                }
            }
        });
        satir.add(btnSabit);

        YuvarlakPanel rNo = Tasarim.rozet(g.getIsEmriNo(), Tasarim.SECILI_ARKA, Tasarim.CELIK_MAVI);
        rNo.setLocation(48, 12);
        satir.add(rNo);
        YuvarlakPanel rDurum = durumRozeti(g.getDurum());
        YuvarlakPanel rGecikti = null;
        if (Veri.gecikmisMi(g)) {
            rGecikti = Tasarim.rozet((-Veri.kalanGun(g.getTarih())) + " gün gecikti", Tasarim.KIRMIZI_ACIK, Tasarim.KIRMIZI);
        }
        // Dar satırda iki rozet birden sığmazsa durum yerine gecikme gösterilir; durum, sağdaki butonlardan da anlaşılır
        int rx = 54 + rNo.getWidth();
        if (rGecikti == null || rx + rDurum.getWidth() + 6 + rGecikti.getWidth() < gen - 304) {
            rDurum.setLocation(rx, 12);
            satir.add(rDurum);
            rx += rDurum.getWidth() + 6;
        }
        if (rGecikti != null) {
            rGecikti.setLocation(rx, 12);
            satir.add(rGecikti);
        }

        JLabel lblBaslik = Tasarim.etiket(g.getBaslik(), Tasarim.KALIN, Tasarim.YAZI);
        int baslikX = 48;
        if (!g.getOnem().equals("Normal")) {       // Normal önemdeki görevlerde rozet gösterilmez, farklı olanlar öne çıksın
            YuvarlakPanel rOnem = onemRozeti(g.getOnem());
            rOnem.setLocation(48, 37);
            satir.add(rOnem);
            baslikX += rOnem.getWidth() + 6;
        }
        lblBaslik.setBounds(baslikX, 38, gen - 308 - baslikX, 20);
        lblBaslik.setToolTipText(g.getBaslik());
        satir.add(lblBaslik);
        JLabel lblBilgi = Tasarim.etiket("Son tarih: " + Veri.tarihYaz(g.getTarih()) + " " + g.getSaat()
                + "  |  Sorumlu: " + Veri.kisiAdi(g.getSorumlu()) + "  |  Kontrol: "
                + g.tamamlananKontrol() + "/" + g.kontrolSayisi(), Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblBilgi.setBounds(48, 59, gen - 356, 16);
        lblBilgi.setToolTipText(lblBilgi.getText());
        satir.add(lblBilgi);
        String atama = Veri.atamaYaz(g);
        String kaynak = atama.isEmpty() ? "" : "  |  Atama: " + atama;
        if (g.yineleniyorMu()) {
            kaynak += "  |  Yinele: " + g.getYinele();
        }
        if (g instanceof AjandaKaydi) {
            AjandaKaydi a = (AjandaKaydi) g;
            kaynak += "  |  Takvimden: " + a.getTur() + "  |  " + Veri.alarmAdi(a.getAlarmDakika());
        } else if (g.getAlarmDakika() >= 0) {
            kaynak += "  |  Anımsat: " + Veri.alarmAdi(g.getAlarmDakika());
        }
        JLabel lblOlusturan = Tasarim.etiket("Oluşturan: " + Veri.kisiAdi(g.getOlusturan()) + kaynak, Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblOlusturan.setBounds(48, 75, gen - 356, 16);
        lblOlusturan.setToolTipText(lblOlusturan.getText());     // Dar pencerede yazının sonu kesilirse
        satir.add(lblOlusturan);
        // Üçüncü satır sonuçlanan veya onaya giden görevde doludur: işi kim, ne zaman yaptı?
        if (!g.getYapan().isEmpty() || !g.getYapilma().isEmpty()) {
            JLabel lblYapan = Tasarim.etiket(yapanYazisi(g), Tasarim.KUCUK_KALIN,
                    g.getDurum().equals("Tamamlanmadı") ? Tasarim.KIRMIZI : Tasarim.YESIL);
            lblYapan.setBounds(48, 91, gen - 356, 16);
            lblYapan.setToolTipText(lblYapan.getText());
            satir.add(lblYapan);
        }

        // Görevin dosyaları: ek sayısını gösterir, tıklanınca dosya penceresini açar
        YuvarlakButon btnDosyalar = Tasarim.buton("Dosyalar (" + g.ekYollari().length + ")", false);
        btnDosyalar.setFont(Tasarim.KUCUK_KALIN);
        btnDosyalar.setBounds(gen - 300, 8, 124, 28);
        btnDosyalar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                dosyalariAc(GorevlerEkrani.this, g);
                if (g == duzenlenen) {
                    ekleriFormaYaz();        // Pencerede dosya eklenmiş veya kaldırılmış olabilir
                }
                yenile();
            }
        });
        satir.add(btnDosyalar);

        // Görevin sol paneldeki yeri: tıklanınca klasör ve listelerin menüsü açılır
        GorevListesi bulundugu = Veri.gorevinListesi(g);
        final YuvarlakButon btnListe = Tasarim.buton(bulundugu == null ? "Listeye Ekle" : bulundugu.getAd(), false);
        btnListe.setFont(Tasarim.KUCUK_KALIN);
        btnListe.setBounds(gen - 300, 40, 124, 28);
        btnListe.setToolTipText(bulundugu == null ? "Görevi soldaki klasör veya listelerinizden birine koyun"
                : "Bulunduğu yer: " + bulundugu.getAd() + " (değiştirmek için tıklayın)");
        btnListe.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                listeMenusu(g).show(btnListe, 0, btnListe.getHeight());
            }
        });
        satir.add(btnListe);

        // Güncelle ve Sil: her kullanıcı yapabilir
        YuvarlakButon btnGuncelle = Tasarim.buton("Güncelle", false);
        btnGuncelle.setFont(Tasarim.KUCUK_KALIN);
        btnGuncelle.setMargin(new Insets(0, 0, 0, 0));
        btnGuncelle.setBounds(gen - 300, 72, 76, 28);
        btnGuncelle.setEnabled(g.takvimdeGorunurMu());
        btnGuncelle.setToolTipText(g.takvimdeGorunurMu() ? "Görevi formda açar"
                : "Sonuçlanmış görev güncellenemez, önce \"Geri Al\" ile yeniden açın");
        btnGuncelle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                guncellemeyeAl(g);
            }
        });
        satir.add(btnGuncelle);
        YuvarlakButon btnSil = new YuvarlakButon("Sil", Tasarim.KART, Tasarim.KENAR, Tasarim.KIRMIZI);
        btnSil.setFont(Tasarim.KUCUK_KALIN);
        btnSil.setMargin(new Insets(0, 0, 0, 0));
        btnSil.setBounds(gen - 220, 72, 44, 28);
        btnSil.setToolTipText("Görevi siler");
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sil(g);
            }
        });
        satir.add(btnSil);

        // Duruma göre gösterilecek butonlar
        boolean yetkili = Veri.sonuclandirabilirMi(g);
        ArrayList<String> islemler = new ArrayList<>();
        islemler.add("Kontrol Listesi");
        if (g.getDurum().equals("Aktif")) {
            islemler.add("Yapıldı");       // Takvim ekranıyla aynı butonlar
            islemler.add("Yapılmadı");
        } else if (g.getDurum().equals("Onay Bekliyor")) {
            islemler.add("Onayla");
            islemler.add("Reddet");
        } else {
            islemler.add("Geri Al");   // Tamamlananlar ve Tamamlanmayanlar bölümünde
        }

        int by = 8;
        for (String islem : islemler) {
            final String secilenIslem = islem;
            YuvarlakButon btn = Tasarim.buton(islem, yetkili && (islem.equals("Onayla") || islem.equals("Geri Al")));
            btn.setFont(Tasarim.KUCUK_KALIN);
            btn.setBounds(gen - 168, by, 154, 28);
            if (islem.equals("Kontrol Listesi")) {
                // Takvim ekranındaki butonla aynı biçim: işaretlenen / toplam madde
                btn.setText("Kontrol Listesi (" + g.tamamlananKontrol() + "/" + g.kontrolSayisi() + ")");
            }
            // Sonuçlandırma butonları, görevi oluşturan ve Kurucu Avukat dışındakilere pasif görünür (Enabled kısıtlaması)
            if (islem.equals("Yapıldı")) {
                btn.setToolTipText(yapildiAciklamasi(g));
            } else if (!islem.equals("Kontrol Listesi") && !yetkili) {
                btn.setEnabled(false);
                btn.setToolTipText(YETKI_ACIKLAMASI);
            }
            btn.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    if (secilenIslem.equals("Kontrol Listesi")) {
                        kontrolListesiAc(GorevlerEkrani.this, g);
                        yenile();
                    } else {
                        islemYap(g, secilenIslem);
                    }
                }
            });
            satir.add(btn);
            by += 32;
        }
        return satir;
    }

    // "Yapıldı" butonunun ipucu; Takvim ekranı da kullanır
    static final String YETKI_ACIKLAMASI = "Yalnızca görevi oluşturan kişi veya Kurucu Avukat yapabilir";

    static String yapildiAciklamasi(Gorev g) {
        return Veri.sonuclandirabilirMi(g) ? "Görevi tamamlandı olarak kapatır"
                : "Görevi oluşturan kişinin ve Kurucu Avukat'ın onayına gönderir";
    }

    // "Yapan: AZRA AKIN  |  Yapılma: 13.12.2026 14:05"; bilinmeyen kısım yazılmaz. Takvim ekranı da kullanır.
    static String yapanYazisi(Gorev g) {
        String yazi = g.getYapan().isEmpty() ? "" : "Yapan: " + Veri.kisiAdi(g.getYapan());
        if (!g.getYapilma().isEmpty()) {
            yazi += (yazi.isEmpty() ? "" : "  |  ") + (g.getDurum().equals("Tamamlanmadı") ? "Yapılmadı: " : "Yapılma: ") + Veri.zamanYaz(g.getYapilma());
        }
        return yazi;
    }

    // Formdaki "Atama" yazısı: yeni kayıtta şu an (AnaPencere her 3 saniyede yeniler), güncellemede kayıtlı zaman
    static String atamaYazisi(Gorev duzenlenen) {
        if (duzenlenen == null) {
            return "Atama tarihi: " + Veri.zamanYaz(Veri.simdi()) + " (otomatik kaydedilir)";
        }
        String atama = Veri.atamaYaz(duzenlenen);
        return "Atama tarihi: " + (atama.isEmpty() ? "kayıtlı değil" : atama) + " (sorumlu değişirse yenilenir)";
    }

    void atamaZamaniGoster() {
        lblAtama.setText(atamaYazisi(duzenlenen));
    }

    // Giriş yapan kişi bu görevin sorumlusu mu?
    static boolean kendiGoreviMi(Gorev g) {
        return g.getSorumlu().equals(Veri.aktifKullanici.getKullaniciAdi());
    }

    // "Yapıldı" denmeden önce çalışır: görev başkasınınsa Evet/Hayır sorar, "Hayır" denirse false döner.
    // Kontrol listesi eksikse sorulmaz, çünkü işlem zaten yapılamaz ve nedeni ayrıca yazılır.
    // Takvim ekranı da kullanır.
    static boolean yapildiOnayi(Component ust, Gorev g) {
        if (!g.getDurum().equals("Aktif") || kendiGoreviMi(g) || g.tamamlananKontrol() < g.kontrolSayisi()) {
            return true;
        }
        return Tasarim.onay(ust, "Başka birinin görevini yapıyorsunuz.\n\n"
                + "Görev: " + g.getBaslik() + "\n"
                + "Sorumlu: " + Veri.kisiAdi(g.getSorumlu()) + "\n\n"
                + "Görev sizin adınıza yapıldı olarak kaydedilecek"
                + (Veri.sonuclandirabilirMi(g) ? " ve tamamlanacak.\n" : " ve onaya gönderilecek.\n")
                + "Devam etmek istiyor musunuz?");
    }

    // "Yapıldı" denen görev onaya düştüyse kullanıcıya bildirilir; Takvim ekranı da kullanır
    static String onayMesaji(Gorev g) {
        return "\"" + g.getBaslik() + "\" onaya gönderildi. Oluşturan kişi veya Kurucu Avukat onaylayınca tamamlanır.";
    }

    private int satirGenisligi() {
        int gen = listeKart.getWidth() - 44;   // Kenar boşlukları ve kaydırma çubuğu düşülür
        return onayBolumuMu() ? gen - SECIM_SUTUNU : gen;
    }

    // "Listeye Ekle" menüsü: bütün klasör ve listeler + listeden çıkarma + yeni klasör.
    // Son seçenek her zaman bulunduğu için, hiç klasör yokken de menü boş kalmaz.
    JPopupMenu listeMenusu(final Gorev g) {
        JPopupMenu menu = new JPopupMenu();
        GorevListesi bulundugu = Veri.gorevinListesi(g);
        for (int i = 1; i < listeSecenekleri.size(); i++) {      // 0. seçenek "Seçilmedi"
            final GorevListesi hedef = listeSecenekleri.get(i);
            if (hedef != bulundugu) {                            // Zaten bulunduğu yer gösterilmez
                ListePaneli.menuOgesi(menu, cmbListe.getItemAt(i), new ActionListener() {
                    public void actionPerformed(ActionEvent e) {
                        listeyeTasi(g, hedef);
                    }
                });
            }
        }
        if (menu.getComponentCount() > 0) {
            menu.addSeparator();
        }
        if (bulundugu != null) {
            ListePaneli.menuOgesi(menu, "\"" + bulundugu.getAd() + "\" içinden çıkar", new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    listeyeTasi(g, null);
                }
            });
        }
        ListePaneli.menuOgesi(menu, "Yeni klasör oluştur ve ekle...", new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                GorevListesi yeni = listePaneli.klasorEkle();
                if (yeni != null) {
                    listeyeTasi(g, yeni);
                }
            }
        });
        return menu;
    }

    private void listeyeTasi(Gorev g, GorevListesi hedef) {
        Veri.gorevListeyeKoy(g, hedef);      // Yazılamazsa Veri sınıfı hatayı gösterir
        if (g == duzenlenen) {
            cmbListe.setSelectedIndex(Math.max(0, listeSecenekleri.indexOf(Veri.gorevinListesi(g))));
        }
        yenile();
    }

    // Görevin önemini gösteren renkli küçük etiket.
    private YuvarlakPanel onemRozeti(String onem) {
        switch (onem) {
            case "Acil":
                return Tasarim.rozet(onem, Tasarim.KIRMIZI_DOLGU, Color.WHITE);
            case "Yüksek":
                return Tasarim.rozet(onem, Tasarim.TURUNCU_ACIK, Tasarim.TURUNCU);
            default:
                return Tasarim.rozet(onem, Tasarim.GUN_ARKA, Tasarim.SOLUK_YAZI);
        }
    }

    // Görevin durumunu gösteren renkli küçük etiket.
    private YuvarlakPanel durumRozeti(String durum) {
        switch (durum) {
            case "Onay Bekliyor":
                return Tasarim.rozet(durum, Tasarim.TURUNCU_ACIK, Tasarim.TURUNCU);
            case "Tamamlandı":
                return Tasarim.rozet(durum, Tasarim.YESIL_ACIK, Tasarim.YESIL);
            case "Tamamlanmadı":
                return Tasarim.rozet(durum, Tasarim.KIRMIZI_ACIK, Tasarim.KIRMIZI);
            default:
                return Tasarim.rozet(durum, Tasarim.SECILI_ARKA, Tasarim.MAVI_YAZI);
        }
    }

    // Formdaki bilgileri doğrular; sonra yeni görev oluşturur veya "Güncelle" ile açılan görevi günceller
    private void formuKaydet() {
        String baslik = txtBaslik.getText().trim();
        if (baslik.isEmpty()) {
            Tasarim.uyari(this, "Görev başlığı boş bırakılamaz.");
            txtBaslik.requestFocus();
            return;
        }
        if (cmbSorumlu.getSelectedIndex() < 0) {
            Tasarim.uyari(this, "Sorumlu seçilmelidir.");
            return;
        }
        LocalDate tarih;
        try {
            tarih = Veri.tarihOku(txtTarih.getText());
        } catch (Exception e) {
            Tasarim.uyari(this, "Tarih gg.aa.yyyy biçiminde ve geçerli olmalıdır (örnek 15.12.2026).");
            txtTarih.requestFocus();
            return;
        }
        // Gecikmiş görevin tarihi değiştirilmeden de diğer bilgileri güncellenebilsin
        boolean tarihAyni = duzenlenen != null && duzenlenen.getTarih().equals(tarih.toString());
        if (tarih.isBefore(LocalDate.now()) && !tarihAyni) {
            Tasarim.uyari(this, "Görev tarihi bugünden önce olamaz.");
            return;
        }
        String saat;
        try {
            saat = Veri.saatOku(txtSaat.getText());
        } catch (Exception e) {
            Tasarim.uyari(this, "Saat SS:DD biçiminde olmalıdır (örnek 14:30).");
            txtSaat.requestFocus();
            return;
        }

        int animsat;
        if (cmbAnimsat.getSelectedIndex() == Veri.ALARM_DIGER) {
            animsat = Veri.alarmHesapla(txtAnimsatMiktar.getText(), cmbAnimsatBirim.getSelectedIndex());
            if (animsat < 0) {
                Tasarim.uyari(this, "Anımsatma süresi 1 veya daha büyük bir tam sayı olmalı ve 365 günü geçmemelidir (örnek 2 Saat).");
                txtAnimsatMiktar.requestFocus();
                return;
            }
        } else {
            animsat = Veri.ALARM_DAKIKALARI[cmbAnimsat.getSelectedIndex()];
        }

        String sorumlu = kullaniciAdlari.get(cmbSorumlu.getSelectedIndex());
        if (duzenlenen == null) {
            gorevOlustur(baslik, sorumlu, tarih.toString(), saat, animsat);
        } else {
            gorevGuncelle(baslik, sorumlu, tarih.toString(), saat, animsat);
        }
    }

    private void gorevOlustur(String baslik, String sorumlu, String tarih, String saat, int animsat) {
        Gorev g = new Gorev(Veri.yeniId(), Veri.yeniIsEmriNo(), baslik, txtAciklama.getText().trim(),
                sorumlu, Veri.aktifKullanici.getKullaniciAdi(),
                tarih, saat, "Aktif", Gorev.kontrolListesiYap(txtKontrol.getText(), ""));
        g.setOnem(cmbOnem.getSelectedItem().toString());
        g.setYinele(cmbYinele.getSelectedItem().toString());
        g.setAlarmDakika(animsat);
        String dosyaHatasi = Veri.gorevDosyalariKopyala(g, secilenDosyalar);
        if (!dosyaHatasi.isEmpty()) {
            Tasarim.uyari(this, dosyaHatasi + "\nGörev oluşturulmadı; dosyayı listeden çıkarıp yeniden deneyin.");
            return;
        }
        Veri.gorevler.add(g);
        if (!Veri.gorevleriKaydet()) {
            Veri.gorevler.remove(g);    // Dosyaya yazılamadıysa bellekte de tutma
            Veri.gorevEkleriniGeriAl(g, "");
            return;
        }
        int dosyaSayisi = g.ekYollari().length;
        String dosyaBilgisi = dosyaSayisi == 0 ? "" : " (" + dosyaSayisi + " dosya)";
        Veri.denetimEkle("Görev oluşturuldu", g.getIsEmriNo() + " - " + baslik + " -> " + g.getSorumlu() + dosyaBilgisi);
        GorevListesi hedefListe = listeSecenekleri.get(cmbListe.getSelectedIndex());
        String listeBilgisi = "";
        if (hedefListe != null && Veri.gorevListeyeKoy(g, hedefListe)) {
            listeBilgisi = "\nKonduğu yer: " + cmbListe.getSelectedItem();
        }
        Tasarim.bilgi(this, g.getIsEmriNo() + " numaralı görev oluşturuldu ve takvime eklendi." + dosyaBilgisi
                + "\nAtama: " + Veri.atamaYaz(g) + " - " + Veri.kisiAdi(sorumlu) + listeBilgisi);
        formuTemizle();
        // Yeni görev ekranda görünsün: açık bölüme uymuyorsa ait olduğu bölüme geçilir
        GorevListesi goster = hedefListe != null ? hedefListe : listePaneli.getSecili();
        if (!Veri.listedeMi(g, goster)) {
            boolean kendime = g.getSorumlu().equals(g.getOlusturan());
            goster = Veri.hazirBolum(kendime ? "tum" : "atadigim");
        }
        listePaneli.sec(goster);
    }

    // Formdaki bilgileri, "Güncelle" ile açılan göreve yazar
    private void gorevGuncelle(String baslik, String sorumlu, String tarih, String saat, int animsat) {
        Gorev g = duzenlenen;
        boolean onayBekliyordu = g.getDurum().equals("Onay Bekliyor");
        String hata = Veri.gorevGuncelle(g, baslik, txtAciklama.getText().trim(), sorumlu, tarih, saat,
                txtKontrol.getText(), secilenDosyalar, cikarilanEkler,
                cmbOnem.getSelectedItem().toString(), animsat, cmbYinele.getSelectedItem().toString());
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata + "\nGörev güncellenmedi.");
            return;
        }
        Veri.gorevListeyeKoy(g, listeSecenekleri.get(cmbListe.getSelectedIndex()));
        formuTemizle();
        yenile();
        Tasarim.bilgi(this, g.getIsEmriNo() + " numaralı görev güncellendi."
                + (onayBekliyordu && g.getDurum().equals("Aktif")
                ? "\nKontrol listesinde işaretlenmemiş madde olduğu için onay beklemekten çıkıp yeniden aktif oldu." : ""));
    }

    // "Diğer" seçiliyse miktar ve birim kutularını, değilse kısa açıklamayı gösterir
    private void digerAnimsatmayiGoster() {
        boolean diger = cmbAnimsat.getSelectedIndex() == Veri.ALARM_DIGER;
        txtAnimsatMiktar.setVisible(diger);
        cmbAnimsatBirim.setVisible(diger);
        lblAnimsatOnce.setVisible(diger);
        lblAnimsatBilgi.setVisible(!diger);
    }

    // Kayıtlı dakikayı forma yansıtır; hazır seçeneklerde yoksa "Diğer" seçilip süre yazılır
    private void animsatmayiFormaYaz(int dakika) {
        for (int i = 0; i < Veri.ALARM_DAKIKALARI.length; i++) {
            if (Veri.ALARM_DAKIKALARI[i] == dakika) {
                cmbAnimsat.setSelectedIndex(i);
                return;
            }
        }
        int birim = Veri.alarmBirimi(dakika);
        txtAnimsatMiktar.setText("" + dakika / Veri.BIRIM_DAKIKALARI[birim]);
        cmbAnimsatBirim.setSelectedIndex(birim);
        cmbAnimsat.setSelectedIndex(Veri.ALARM_DIGER);
    }

    // Yinelenen görev sonuçlanınca gösterilen bilgi (Takvim ekranı da kullanır)
    static String tekrarMesaji() {
        Gorev g = Veri.sonrakiTekrar;
        return "Bu görev yineleniyor (" + g.getYinele() + "). Sıradaki oluşturuldu: " + g.getIsEmriNo()
                + "\nSon tarihi: " + Veri.tarihYaz(g.getTarih()) + " " + g.getSaat();
    }

    // "Güncelle" butonu: görevin bilgilerini forma doldurur
    void guncellemeyeAl(Gorev g) {
        if (g != duzenlenen && !formMetni().equals(formIlkHali)
                && !Tasarim.onay(this, "Formda kaydedilmemiş bilgiler var. Silinip " + g.getIsEmriNo() + " açılsın mı?")) {
            return;
        }
        duzenlenen = g;
        cikarilanEkler.clear();
        secilenDosyalar.clear();
        txtBaslik.setText(g.getBaslik());
        cmbSorumlu.setSelectedIndex(kullaniciAdlari.indexOf(g.getSorumlu()));     // Pasif kullanıcıysa kutu boş kalır, yenisi seçilir
        cmbListe.setSelectedIndex(Math.max(0, listeSecenekleri.indexOf(Veri.gorevinListesi(g))));
        txtTarih.setText(Veri.tarihYaz(g.getTarih()));
        txtSaat.setText(g.getSaat());
        cmbOnem.setSelectedItem(g.getOnem());
        cmbYinele.setSelectedItem(g.getYinele());
        animsatmayiFormaYaz(g.getAlarmDakika());
        txtAciklama.setText(g.getAciklama());
        String maddeler = "";
        for (String m : g.maddeler()) {
            maddeler += (maddeler.isEmpty() ? "" : "\n") + m.substring(3).trim();   // "[x] " kısmı formda gösterilmez
        }
        txtKontrol.setText(maddeler);
        txtAciklama.setCaretPosition(0);
        txtKontrol.setCaretPosition(0);
        ekleriFormaYaz();
        formModunuGoster();
        formIlkHali = formMetni();
        yenile();
        form.scrollRectToVisible(new java.awt.Rectangle(0, 0, 10, 300));      // Dar pencerede form aşağıda kalır
        txtBaslik.requestFocus();
    }

    // Formu boşaltır ve yeni görev oluşturma hâline döndürür
    private void formuTemizle() {
        boolean guncellemedeydi = duzenlenen != null;
        duzenlenen = null;
        mevcutEkler.clear();
        cikarilanEkler.clear();
        secilenDosyalar.clear();
        dosyaModeli.clear();
        txtBaslik.setText("");
        txtAciklama.setText("");
        txtKontrol.setText("");
        cmbOnem.setSelectedItem("Normal");     // Bunlar kalırsa sonraki görev fark edilmeden "Acil" veya yinelenen olabilir
        cmbYinele.setSelectedIndex(0);
        cmbAnimsat.setSelectedIndex(0);
        txtAnimsatMiktar.setText("30");
        cmbAnimsatBirim.setSelectedIndex(0);
        if (guncellemedeydi) {                 // Güncellenen görevin bilgileri yeni görev formunda kalmasın
            cmbSorumlu.setSelectedIndex(kullaniciAdlari.indexOf(Veri.aktifKullanici.getKullaniciAdi()));
            cmbListe.setSelectedIndex(Math.max(0, listeSecenekleri.indexOf(listePaneli.getSecili())));
            txtTarih.setText(LocalDate.now().format(Veri.TARIH_BICIMI));
            txtSaat.setText("09:00");
        }
        formModunuGoster();
        formIlkHali = formMetni();
    }

    // Formun başlığını ve butonlarını yapılan işe göre ayarlar
    private void formModunuGoster() {
        boolean guncelleme = duzenlenen != null;
        lblFormBaslik.setText(guncelleme ? "Görevi Güncelle" : "+ Yeni Görev Oluştur");
        btnKaydet.setText(guncelleme ? "Güncellemeyi Kaydet" : "Görevi Oluştur");
        btnVazgec.setVisible(guncelleme);
        // Butonun yeri önce formun ilk boyutuna göre verilir, sonra formun o anki genişliğine uydurulur
        btnKaydet.setBounds(guncelleme ? 140 : 20, 850, guncelleme ? 240 : 360, 40);
        kural(btnKaydet, "O");
        boyutla(form, form.getX(), form.getY(), form.getWidth(), form.getHeight());
    }

    // Formda yazılı olanların tamamı; kaydedilmemiş değişiklik var mı diye karşılaştırmak için
    private String formMetni() {
        return txtBaslik.getText() + "|" + txtAciklama.getText() + "|" + txtKontrol.getText() + "|" + secilenDosyalar.size()
                + "|" + cikarilanEkler.size() + "|" + cmbOnem.getSelectedIndex() + "|" + cmbYinele.getSelectedIndex()
                + "|" + cmbAnimsat.getSelectedIndex() + "|" + txtAnimsatMiktar.getText() + "|" + cmbAnimsatBirim.getSelectedIndex()
                + (duzenlenen == null ? "" : "|" + cmbSorumlu.getSelectedIndex() + "|" + txtTarih.getText() + "|" + txtSaat.getText());
    }

    // Formdaki dosya listesi: önce görevde bulunanlar, sonra yeni seçilenler
    private void ekleriFormaYaz() {
        mevcutEkler.clear();
        dosyaModeli.clear();
        for (String yol : duzenlenen.ekYollari()) {
            if (!cikarilanEkler.contains(yol)) {
                mevcutEkler.add(yol);
                dosyaModeli.addElement(Veri.ekAdi(yol) + "  (kayıtlı)");
            }
        }
        for (File f : secilenDosyalar) {
            dosyaModeli.addElement(f.getName() + "  (" + Veri.boyutYaz(f.length()) + ")");
        }
    }

    private void sil(Gorev g) {
        int dosyaSayisi = g.ekYollari().length;
        if (!Tasarim.onay(this, g.getIsEmriNo() + " - \"" + g.getBaslik() + "\" silinsin mi?\nGörev takvimden de kalkar"
                + (dosyaSayisi == 0 ? "" : " ve " + dosyaSayisi + " dosyası silinir") + ". Bu işlem geri alınamaz.")) {
            return;
        }
        String hata = Veri.gorevSil(g);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        if (g == duzenlenen) {
            formuTemizle();                    // Silinen görev formda açıksa formu da boşalt
        }
        yenile();
    }

    // ===================== Dosya ekleri =====================

    // Dosya seçme penceresi: bütün dosya türleri görünür, birden çok dosya seçilebilir. Vazgeçilirse boş dizi döner.
    static File[] dosyaSec(Component ust) {
        JFileChooser secici = new JFileChooser();
        secici.setDialogTitle("Göreve eklenecek dosyaları seçin");
        secici.setMultiSelectionEnabled(true);
        if (secici.showOpenDialog(Tasarim.pencere(ust)) != JFileChooser.APPROVE_OPTION) {
            return new File[0];
        }
        return secici.getSelectedFiles();
    }

    // Seçilen dosyaları formdaki listeye ekler (kopyalama, form kaydedilirken yapılır)
    void formaDosyaEkle(File[] dosyalar) {
        String sorunlar = "";
        for (File f : dosyalar) {
            String hata = Veri.ekKontrol(f);
            if (!hata.isEmpty()) {
                sorunlar += hata + "\n";
            } else if (!secilenDosyalar.contains(f)) {      // Aynı dosya iki kez eklenmez
                secilenDosyalar.add(f);
                dosyaModeli.addElement(f.getName() + "  (" + Veri.boyutYaz(f.length()) + ")");
            }
        }
        if (!sorunlar.isEmpty()) {
            Tasarim.uyari(this, "Eklenemeyen dosyalar:\n" + sorunlar);
        }
    }

    // Seçili dosyayı formdan çıkarır. Görevde kayıtlı dosya ancak "Güncellemeyi Kaydet" denince silinir.
    private void formdanDosyaCikar() {
        int sira = lstDosyalar.getSelectedIndex();
        if (sira < 0) {
            Tasarim.uyari(this, "Lütfen listeden çıkarılacak dosyayı seçin.");
            return;
        }
        if (sira < mevcutEkler.size()) {
            cikarilanEkler.add(mevcutEkler.remove(sira));
        } else {
            secilenDosyalar.remove(sira - mevcutEkler.size());
        }
        dosyaModeli.remove(sira);
    }

    // Görevin dosya penceresi: aç, yeni dosya ekle, kaldır. "Kapat" denene kadar liste güncel hâliyle yeniden açılır.
    // Takvim ekranı da aynı pencereyi kullanır (static olmasının nedeni budur).
    static void dosyalariAc(Component ust, Gorev g) {
        boolean acikGorev = g.takvimdeGorunurMu();      // Sonuçlanan görevin dosyaları yalnızca açılabilir
        ArrayList<String> secenekler = new ArrayList<>();
        secenekler.add("Aç");
        if (acikGorev) {
            secenekler.add("Dosya Ekle");
            secenekler.add("Kaldır");
        }
        secenekler.add("Kapat");

        while (true) {
            String[] yollar = g.ekYollari();
            DefaultListModel<String> adlar = new DefaultListModel<>();
            for (String yol : yollar) {
                File f = Veri.dosya(yol).toFile();
                adlar.addElement(Veri.ekAdi(yol) + (f.isFile() ? "  (" + Veri.boyutYaz(f.length()) + ")" : "  (dosya bulunamadı)"));
            }
            if (yollar.length == 0) {
                adlar.addElement("Bu görevde dosya yok.");
            }
            JList<String> liste = new JList<>(adlar);
            liste.setFont(Tasarim.YAZI_TIPI);
            if (yollar.length > 0) {
                liste.setSelectedIndex(0);
            } else {
                liste.setForeground(Tasarim.SOLUK_YAZI);
            }
            JScrollPane kaydirma = Tasarim.kaydir(liste);
            kaydirma.setPreferredSize(new Dimension(460, 200));

            int cevap = JOptionPane.showOptionDialog(Tasarim.pencere(ust), kaydirma, "Dosyalar - " + g.getIsEmriNo(),
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, secenekler.toArray(), "Kapat");
            String secim = cevap < 0 ? "Kapat" : secenekler.get(cevap);
            if (secim.equals("Kapat")) {
                break;
            }
            if (secim.equals("Dosya Ekle")) {
                ArrayList<File> yeniler = new ArrayList<>();
                for (File f : dosyaSec(ust)) {
                    yeniler.add(f);
                }
                if (!yeniler.isEmpty()) {
                    String hata = Veri.gorevDosyaEkle(g, yeniler);
                    if (!hata.isEmpty()) {
                        Tasarim.uyari(ust, hata);
                    }
                }
                continue;
            }
            if (yollar.length == 0 || liste.getSelectedIndex() < 0) {
                Tasarim.uyari(ust, "Lütfen listeden bir dosya seçin.");
                continue;
            }
            String yol = yollar[liste.getSelectedIndex()];
            if (secim.equals("Aç")) {
                dosyaAc(ust, g, yol);
            } else if (Tasarim.onay(ust, Veri.ekAdi(yol) + " görevden kaldırılıp silinsin mi? Bu işlem geri alınamaz.")) {
                String hata = Veri.gorevDosyaKaldir(g, yol);
                if (!hata.isEmpty()) {
                    Tasarim.uyari(ust, hata);
                }
            }
        }
    }

    // Dosyayı bilgisayarın varsayılan programıyla açar; program gibi çalışabilen türlerde önce uyarır
    private static void dosyaAc(Component ust, Gorev g, String yol) {
        String ad = Veri.ekAdi(yol);
        if (Veri.calistirilabilirMi(ad) && !Tasarim.onay(ust, ad + " açılınca bilgisayarınızda program gibi çalışabilir.\n"
                + "Yalnızca kaynağına güveniyorsanız açın. Devam edilsin mi?")) {
            return;
        }
        try {
            Desktop.getDesktop().open(Veri.dosya(yol).toFile());
            Veri.denetimEkle("Görev dosyası açıldı", g.getIsEmriNo());
        } catch (Exception e) {
            Tasarim.hata(ust, "Dosya açılamadı (dosya silinmiş veya bu türü açan program olmayabilir).\n" + e.getMessage());
        }
    }

    // Durum değiştiren işlemler (onay akışı ve geri alma) için ortak metot
    private void islemYap(Gorev g, String islem) {
        if (islem.equals("Yapılmadı") || islem.equals("Geri Al")) {
            if (!Tasarim.onay(this, g.getIsEmriNo() + " için \"" + islem + "\" işlemi yapılsın mı?")) {
                return;
            }
        }
        if (islem.equals("Yapıldı") && !yapildiOnayi(this, g)) {
            return;                            // "Hayır" dendi, hiçbir şey değişmez
        }
        String hata = Veri.gorevIslemi(g, islem);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        if (g == duzenlenen && !g.takvimdeGorunurMu()) {
            formuTemizle();                    // Sonuçlanan görev formda açıksa güncelleme biter
        }
        if (Veri.sonrakiTekrar != null) {
            Tasarim.bilgi(this, tekrarMesaji());
        }
        if (islem.equals("Geri Al")) {
            Tasarim.bilgi(this, g.getIsEmriNo() + " yeniden aktif. Eski tarih ve saatiyle ("
                    + Veri.tarihYaz(g.getTarih()) + " " + g.getSaat() + ") takvimde görünüyor.");
        }
        if (islem.equals("Yapıldı") && g.getDurum().equals("Onay Bekliyor") && kendiGoreviMi(g)) {      // Diğerinde soru söyledi
            Tasarim.bilgi(this, onayMesaji(g));
        }
        yenile();
    }

    // Kontrol listesini onay kutularıyla gösterir; yalnızca aktif görevde değiştirilebilir.
    // Takvim ekranı da aynı pencereyi kullanır.
    static void kontrolListesiAc(Component ust, Gorev g) {
        String[] maddeler = g.maddeler();
        if (maddeler.length == 0) {
            Tasarim.bilgi(ust, "Bu görevde kontrol listesi yok.");
            return;
        }
        boolean degistirilebilir = g.getDurum().equals("Aktif");
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
        JCheckBox[] kutular = new JCheckBox[maddeler.length];
        for (int i = 0; i < maddeler.length; i++) {
            kutular[i] = new JCheckBox(maddeler[i].substring(3).trim(), maddeler[i].startsWith("[x]"));
            kutular[i].setFont(Tasarim.YAZI_TIPI);
            kutular[i].setEnabled(degistirilebilir);
            panel.add(kutular[i]);
        }
        int cevap = JOptionPane.showConfirmDialog(Tasarim.pencere(ust), panel, "Kontrol Listesi - " + g.getIsEmriNo(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (cevap != JOptionPane.OK_OPTION || !degistirilebilir) {
            return;
        }
        String eski = g.getKontrolListesi();
        for (int i = 0; i < kutular.length; i++) {
            g.maddeAyarla(i, kutular[i].isSelected());
        }
        if (!g.getKontrolListesi().equals(eski)) {
            if (Veri.goreviKaydet(g)) {
                Veri.denetimEkle("Kontrol listesi güncellendi", g.getIsEmriNo() + " (" + g.tamamlananKontrol()
                        + "/" + g.kontrolSayisi() + ")");
            } else {
                g.setKontrolListesi(eski);
            }
        }
    }
}
