import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;

// GostergeEkrani (Gösterge Paneli): Büronun durumu tek bakışta. Küçük kartlar: para özeti, takvim, ekip iş yükü, işler,
// aylık tahsilat ve gider, kâr/zarar, görev tamamlama, ödenecekler, dosyalar, önümüzdeki 7 gün, sıradaki işler ve gider dağılımı.
// Para kartlarını yalnızca Kurucu Avukat ve tam yetkili kişiler görür; çalışanın panelinde bunların yerine mesajlar vardır.
// Bütün sayılar kayıtlardan anlık hesaplanır. Geniş pencerede 4, dar pencerede 2 sütun vardır.
public class GostergeEkrani extends EsnekEkran {
    private static final String[] DONEMLER = { "Bu ay", "Bu yıl" };
    private static final String[] KISA_AYLAR = { "Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara" };
    private static final String[] KISA_GUNLER = { "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz" };
    private static final Font SIMGE = new Font("Segoe MDL2 Assets", Font.PLAIN, 14);
    private static final int BASLIK = 54;              // Kart başlığının altında içeriğin başladığı yer
    private static final int SIRA_1 = 264;             // Üç kart sırasının en küçük yükseklikleri
    private static final int SIRA_2 = 286;
    private static final int SIRA_3 = 252;

    private AnaPencere ana;
    private boolean paraGorur = Veri.aktifKullanici.tamYetkiliMi();

    private YuvarlakPanel paraKart = kart("Para Özeti");
    private JComboBox<String> cmbPara = Tasarim.secimKutusu(DONEMLER);
    private YuvarlakPanel[] paraSimgeleri = new YuvarlakPanel[3];
    private JLabel[] paraAdlari = new JLabel[3];       // Net tahsilat, toplam gider, kâr/zarar
    private JLabel[] paraDegerleri = new JLabel[3];

    private YuvarlakPanel takvimKart = Tasarim.kart(0, 0, 300, SIRA_1);
    private JLabel lblAy = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
    private YuvarlakButon btnOnceki = simgeButon("", "Önceki ay");
    private YuvarlakButon btnSonraki = simgeButon("", "Sonraki ay");
    private JLabel[] gunAdlari = new JLabel[7];
    private TakvimGunu[] gunler = new TakvimGunu[42];
    private int haftaSayisi = 6;
    private JLabel lblTakvimNotu = Tasarim.etiket("<html><font color='#8B5CF6'>●</font> Duruşma &nbsp; <font color='#DE4747'>●</font> Son süre &nbsp; "
            + "<font color='#1F9D61'>●</font> İzin &nbsp; <font color='#2884DD'>●</font> Diğer işler</html>", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private LocalDate ay = LocalDate.now().withDayOfMonth(1);

    private YuvarlakPanel ekipKart = kart("Ekip İş Yükü");
    private PanoGrafigi ekipGrafigi = new PanoGrafigi(PanoGrafigi.ILERLEME, false);

    private YuvarlakPanel isKart = kart("İşler");
    private ArrayList<YuvarlakButon> isSatirlari = new ArrayList<>();       // Satırın içinde adı ve sayısı durur

    private YuvarlakPanel cizgiKart = kart("Net Tahsilat ve Gider (son 12 ay)");
    private PanoGrafigi cizgi = new PanoGrafigi(PanoGrafigi.CIZGI, true);

    private YuvarlakPanel karKart = kart("Kâr / Zarar (son 12 ay)");
    private PanoGrafigi karGrafigi = new PanoGrafigi(PanoGrafigi.KAR_ZARAR, true);

    private YuvarlakPanel mesajKart = kart("Mesajlar");
    private ArrayList<YuvarlakButon> mesajSatirlari = new ArrayList<>();

    private YuvarlakPanel oranKart = kart("Görev Tamamlama");
    private PanoGrafigi oran = new PanoGrafigi(PanoGrafigi.HALKA, false);
    private JLabel lblOran = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private YuvarlakButon btnGorevler = Tasarim.buton("Görevleri Aç", true);

    private YuvarlakPanel odemeKart = kart("Ödenecekler");
    private ArrayList<JLabel[]> odemeler = new ArrayList<>();               // Ad, son ödeme günü, tutar
    private JLabel lblOdemeAd = Tasarim.etiket("Toplam Ödenecek", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
    private JLabel lblOdeme = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
    private JLabel lblGecikmisAd = Tasarim.etiket("Gecikmiş Ödeme", Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
    private JLabel lblGecikmis = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);

    private YuvarlakPanel dosyaKart = kart("Dosyalar");
    private PanoGrafigi dosyaGrafigi = new PanoGrafigi(PanoGrafigi.PARCALI, false);

    private YuvarlakPanel haftaKart = kart("Önümüzdeki 7 Gün");
    private PanoGrafigi hafta = new PanoGrafigi(PanoGrafigi.SUTUN, false);

    private YuvarlakPanel siradakiKart = kart("Sıradaki İşler");
    private ArrayList<JLabel[]> siradakiler = new ArrayList<>();            // Gün, başlık, sorumlu

    private YuvarlakPanel giderKart = kart("Gider Dağılımı");
    private JComboBox<String> cmbGider = Tasarim.secimKutusu(DONEMLER);
    private PanoGrafigi giderGrafigi = new PanoGrafigi(PanoGrafigi.HALKA, true);

    // Yapıcı metot: kartları sırayla oluşturur. Para kartlarını yalnızca yetkisi olan kullanıcı görür.
    public GostergeEkrani(AnaPencere ana) {
        this.ana = ana;
        takvimKarti();
        ekipKarti();
        isKarti();
        oranKarti();
        if (paraGorur) {
            paraKarti();
            cizgiKarti();
            karKarti();
            odemeKarti();
            giderKarti();
        } else {
            mesajKarti();
        }
        dosyaKarti();
        haftaKarti();
        siradakiKarti();
    }

    // ===================== YERLEŞİM =====================

    protected void yerlestir() {
        if (!paraGorur) {
            calisanYerlestir();
            return;
        }
        int ic = genislik() - 2 * DIS_BOSLUK;
        int x = DIS_BOSLUK;
        int y = 16;
        if (ic >= 1180) {
            // 4 sütun, 3 sıra. Pencere uzunsa sıralar biraz açılır.
            int s = (ic - 3 * ARA) / 4;
            int gereken = y + SIRA_1 + SIRA_2 + SIRA_3 + 2 * ARA + 16;
            int artan = Math.max(0, Math.min(210, getHeight() - gereken)) / 3;
            paraYerlestir(x, y, s, SIRA_1 + artan);
            takvimYerlestir(x + s + ARA, y, s, SIRA_1 + artan);
            grafikYerlestir(ekipKart, ekipGrafigi, x + 2 * (s + ARA), y, s, SIRA_1 + artan);
            isYerlestir(x + 3 * (s + ARA), y, s, SIRA_1 + artan);
            y += SIRA_1 + artan + ARA;
            grafikYerlestir(cizgiKart, cizgi, x, y, s, SIRA_2 + artan);
            grafikYerlestir(karKart, karGrafigi, x + s + ARA, y, s, SIRA_2 + artan);
            oranYerlestir(x + 2 * (s + ARA), y, s, SIRA_2 + artan);
            odemeYerlestir(x + 3 * (s + ARA), y, s, SIRA_2 + artan);
            y += SIRA_2 + artan + ARA;
            grafikYerlestir(dosyaKart, dosyaGrafigi, x, y, s, SIRA_3 + artan);
            grafikYerlestir(haftaKart, hafta, x + s + ARA, y, s, SIRA_3 + artan);
            siradakiYerlestir(x + 2 * (s + ARA), y, s, SIRA_3 + artan);
            giderYerlestir(x + 3 * (s + ARA), y, s, SIRA_3 + artan);
            yukseklikAyarla(gereken);
        } else {
            int s = (ic - ARA) / 2;
            int sag = x + s + ARA;
            paraYerlestir(x, y, s, SIRA_1);
            isYerlestir(sag, y, s, SIRA_1);
            y += SIRA_1 + ARA;
            takvimYerlestir(x, y, s, SIRA_1);
            grafikYerlestir(ekipKart, ekipGrafigi, sag, y, s, SIRA_1);
            y += SIRA_1 + ARA;
            grafikYerlestir(cizgiKart, cizgi, x, y, s, SIRA_2);
            grafikYerlestir(karKart, karGrafigi, sag, y, s, SIRA_2);
            y += SIRA_2 + ARA;
            oranYerlestir(x, y, s, SIRA_2);
            odemeYerlestir(sag, y, s, SIRA_2);
            y += SIRA_2 + ARA;
            grafikYerlestir(dosyaKart, dosyaGrafigi, x, y, s, SIRA_3);
            grafikYerlestir(haftaKart, hafta, sag, y, s, SIRA_3);
            y += SIRA_3 + ARA;
            siradakiYerlestir(x, y, s, SIRA_3);
            giderYerlestir(sag, y, s, SIRA_3);
            yukseklikAyarla(y + SIRA_3 + 16);
        }
    }

    // Çalışanın paneli: para kartı yoktur, Para Özeti'nin yerinde Mesajlar durur. Takvim, kurucunun panelindekiyle
    // aynı yerde ve aynı boydadır.
    private void calisanYerlestir() {
        int ic = genislik() - 2 * DIS_BOSLUK;
        int x = DIS_BOSLUK;
        int y = 16;
        if (ic >= 1180) {
            int s = (ic - 3 * ARA) / 4;
            int cift = 2 * s + ARA;
            int gereken = y + SIRA_1 + SIRA_2 + SIRA_3 + 2 * ARA + 16;
            int artan = Math.max(0, Math.min(210, getHeight() - gereken)) / 3;
            mesajYerlestir(x, y, s, SIRA_1 + artan);
            takvimYerlestir(x + s + ARA, y, s, SIRA_1 + artan);
            grafikYerlestir(ekipKart, ekipGrafigi, x + 2 * (s + ARA), y, s, SIRA_1 + artan);
            isYerlestir(x + 3 * (s + ARA), y, s, SIRA_1 + artan);
            y += SIRA_1 + artan + ARA;
            siradakiYerlestir(x, y, cift, SIRA_2 + artan);
            oranYerlestir(x + cift + ARA, y, cift, SIRA_2 + artan);
            y += SIRA_2 + artan + ARA;
            grafikYerlestir(haftaKart, hafta, x, y, cift, SIRA_3 + artan);
            grafikYerlestir(dosyaKart, dosyaGrafigi, x + cift + ARA, y, cift, SIRA_3 + artan);
            yukseklikAyarla(gereken);
        } else {
            int s = (ic - ARA) / 2;
            int sag = x + s + ARA;
            mesajYerlestir(x, y, s, SIRA_1);
            isYerlestir(sag, y, s, SIRA_1);
            y += SIRA_1 + ARA;
            takvimYerlestir(x, y, s, SIRA_1);
            grafikYerlestir(ekipKart, ekipGrafigi, sag, y, s, SIRA_1);
            y += SIRA_1 + ARA;
            siradakiYerlestir(x, y, s, SIRA_2);
            oranYerlestir(sag, y, s, SIRA_2);
            y += SIRA_2 + ARA;
            grafikYerlestir(haftaKart, hafta, x, y, s, SIRA_3);
            grafikYerlestir(dosyaKart, dosyaGrafigi, sag, y, s, SIRA_3);
            yukseklikAyarla(y + SIRA_3 + 16);
        }
    }

    // Başlığı olan boş kart
    private static YuvarlakPanel kart(String baslik) {
        YuvarlakPanel k = Tasarim.kart(0, 0, 300, SIRA_1);
        JLabel lbl = Tasarim.etiket(baslik, Tasarim.KART_BASLIK, Tasarim.YAZI);
        lbl.setBounds(20, 16, 340, 24);
        k.add(lbl);
        return k;
    }

    private static YuvarlakButon simgeButon(String simge, String aciklama) {
        YuvarlakButon b = new YuvarlakButon(simge, null, null, Tasarim.MAVI_YAZI);
        b.setFont(SIMGE);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.setToolTipText(aciklama);
        b.getAccessibleContext().setAccessibleName(aciklama);
        return b;
    }

    private void grafikYerlestir(YuvarlakPanel kart, PanoGrafigi grafik, int x, int y, int en, int boy) {
        kart.setBounds(x, y, en, boy);
        grafik.setBounds(20, BASLIK, en - 40, boy - BASLIK - 14);
    }

    // Seçilen dönemin ilk ve son günü
    private static LocalDate[] donem(JComboBox<String> secim) {
        LocalDate bugun = LocalDate.now();
        if (secim.getSelectedIndex() == 0) {
            return new LocalDate[] { bugun.withDayOfMonth(1), bugun.withDayOfMonth(bugun.lengthOfMonth()) };
        }
        return new LocalDate[] { bugun.withDayOfYear(1), bugun.withDayOfYear(bugun.lengthOfYear()) };
    }

    // ===================== PARA ÖZETİ =====================

    // Net tahsilat - toplam gider = kâr/zarar (hesap: Rapor.paraOzeti; Raporlar ekranıyla aynıdır)
    private void paraKarti() {
        String[] adlar = { "Net Tahsilat", "Toplam Gider", "Kâr / Zarar" };
        String[] aciklamalar = { "Kesilen makbuzların net ücreti ve dosyalardan alınan vekâlet ücreti (KDV hariç)", "Büro giderleri (KDV dahil) ve bordroların işverene maliyeti",
            "Net tahsilat - toplam gider. Vergi hesabı değildir." };
        String[] simgeler = { "", "", "" };      // Yukarı ok, aşağı ok, eşittir
        Color[] renkler = { Tasarim.GRAFIK_1, Tasarim.GRAFIK_2, Tasarim.GRAFIK_3 };
        for (int i = 0; i < 3; i++) {
            paraSimgeleri[i] = new YuvarlakPanel(Tasarim.SECILI_ARKA, null, 40, false);
            JLabel lblSimge = Tasarim.etiket(simgeler[i], SIMGE, renkler[i]);
            lblSimge.setHorizontalAlignment(SwingConstants.CENTER);
            lblSimge.setBounds(0, 0, 40, 40);
            paraSimgeleri[i].add(lblSimge);
            paraKart.add(paraSimgeleri[i]);
            paraAdlari[i] = Tasarim.etiket(adlar[i], Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            paraAdlari[i].setToolTipText(aciklamalar[i]);
            paraKart.add(paraAdlari[i]);
            paraDegerleri[i] = Tasarim.etiket("", Tasarim.ORTA_SAYI, Tasarim.YAZI);
            paraDegerleri[i].setToolTipText(aciklamalar[i]);
            paraKart.add(paraDegerleri[i]);
        }
        cmbPara.setSelectedIndex(1);
        cmbPara.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                paraYaz();
            }
        });
        paraKart.add(cmbPara);
        paraYaz();
        add(paraKart);
    }

    private void paraYaz() {
        LocalDate[] d = donem(cmbPara);
        double[] t = Rapor.paraOzeti(d[0], d[1]);
        double[] tutarlar = { t[0], Hesap.yuvarla(t[1] + t[2]), t[3] };
        for (int i = 0; i < 3; i++) {
            paraDegerleri[i].setText(Veri.para(tutarlar[i]));
            paraDegerleri[i].setForeground(tutarlar[i] < 0 ? Tasarim.KIRMIZI : Tasarim.YAZI);
        }
    }

    // Para kartını ve içindeki üç satırı verilen yere ve boyuta göre yerleştirir.
    private void paraYerlestir(int x, int y, int en, int boy) {
        paraKart.setBounds(x, y, en, boy);
        cmbPara.setBounds(en - 20 - 104, 12, 104, 32);
        int satir = (boy - BASLIK - 14) / 3;
        for (int i = 0; i < 3; i++) {
            int sy = BASLIK + i * satir;
            paraSimgeleri[i].setBounds(20, sy + (satir - 40) / 2, 40, 40);
            paraAdlari[i].setBounds(74, sy + satir / 2 - 24, en - 94, 18);
            paraDegerleri[i].setBounds(74, sy + satir / 2 - 6, en - 94, 28);
        }
    }

    // ===================== TAKVİM =====================

    // Küçük takvim kartı: ay değiştirme butonları, gün adları ve gün butonları.
    private void takvimKarti() {
        lblAy.setHorizontalAlignment(SwingConstants.CENTER);
        takvimKart.add(lblAy);
        ActionListener ayDegistir = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ay = ay.plusMonths(e.getSource() == btnOnceki ? -1 : 1);
                takvimiYaz();
            }
        };
        btnOnceki.addActionListener(ayDegistir);
        btnSonraki.addActionListener(ayDegistir);
        takvimKart.add(btnOnceki);
        takvimKart.add(btnSonraki);
        for (int i = 0; i < 7; i++) {
            gunAdlari[i] = Tasarim.etiket(KISA_GUNLER[i], Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            gunAdlari[i].setHorizontalAlignment(SwingConstants.CENTER);
            takvimKart.add(gunAdlari[i]);
        }
        for (int i = 0; i < gunler.length; i++) {
            final int sira = i;
            gunler[i] = new TakvimGunu();
            gunler[i].addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    if (Veri.aktifKullanici.yetkisiVarMi(2)) {
                        ana.takvimGunuAc(gunler[sira].getGun());
                    }
                }
            });
            takvimKart.add(gunler[i]);
        }
        lblTakvimNotu.setHorizontalAlignment(SwingConstants.CENTER);
        takvimKart.add(lblTakvimNotu);
        takvimiYaz();
        add(takvimKart);
    }

    // Günlere o günün açık işleri yazılır; kutu küçükse renkli nokta olarak görünür (bkz. TakvimGunu)
    private void takvimiYaz() {
        lblAy.setText(Veri.AYLAR[ay.getMonthValue() - 1] + " " + ay.getYear());
        int bosluk = ay.getDayOfWeek().getValue() - 1;
        haftaSayisi = (bosluk + ay.lengthOfMonth() + 6) / 7;
        for (int i = 0; i < gunler.length; i++) {
            int gun = i - bosluk + 1;
            LocalDate tarih = gun >= 1 && gun <= ay.lengthOfMonth() ? ay.withDayOfMonth(gun) : null;
            ArrayList<Gorev> isler = new ArrayList<>();
            for (Gorev g : Veri.tumGorevler()) {
                if (tarih != null && g.takvimdeGorunurMu() && g.getTarih().equals(tarih.toString())) {
                    int yer = isler.size();
                    while (yer > 0 && isler.get(yer - 1).getSaat().compareTo(g.getSaat()) > 0) {       // Saati erken olan üstte
                        yer--;
                    }
                    isler.add(yer, g);
                }
            }
            gunler[i].setVisible(i < haftaSayisi * 7);
            gunler[i].goster(tarih, isler, false);
        }
        gunleriDiz();
    }

    private void gunleriDiz() {
        double sutun = (takvimKart.getWidth() - 40) / 7.0;
        int satir = (takvimKart.getHeight() - 68 - 32) / haftaSayisi;
        for (int i = 0; i < gunler.length; i++) {
            int x = 20 + (int) (i % 7 * sutun);
            gunler[i].setBounds(x, 67 + i / 7 * satir, 20 + (int) ((i % 7 + 1) * sutun) - x + 1, satir + 1);
        }
    }

    // Takvim kartını ve içindekileri verilen yere ve boyuta göre yerleştirir.
    private void takvimYerlestir(int x, int y, int en, int boy) {
        takvimKart.setBounds(x, y, en, boy);
        btnOnceki.setBounds(20, 12, 32, 30);
        btnSonraki.setBounds(en - 52, 12, 32, 30);
        lblAy.setBounds(56, 14, en - 112, 26);
        double sutun = (en - 40) / 7.0;
        for (int i = 0; i < 7; i++) {
            gunAdlari[i].setBounds(20 + (int) (i * sutun), 46, (int) sutun, 18);
        }
        gunleriDiz();
        lblTakvimNotu.setBounds(10, boy - 27, en - 20, 18);
    }

    // ===================== EKİP İŞ YÜKÜ =====================

    // Çalışanların açık iş sayısı, çoktan aza. Kurucu Avukat çalışan olmadığı için burada yer almaz.
    private void ekipKarti() {
        ArrayList<Kullanici> ekip = new ArrayList<>();
        for (Kullanici k : Veri.kullanicilar) {
            if (k.isAktif() && !k.kurucuMu()) {
                int is = Veri.acikIsSayisi(k.getKullaniciAdi());
                int yer = ekip.size();
                while (yer > 0 && Veri.acikIsSayisi(ekip.get(yer - 1).getKullaniciAdi()) < is) {
                    yer--;
                }
                ekip.add(yer, k);
            }
        }
        int adet = Math.min(5, ekip.size());                       // Karta en çok 5 kişi sığar
        String[] adlar = new String[adet];
        String[] ipuclari = new String[adet];
        double[][] sayilar = new double[1][adet];
        for (int i = 0; i < adet; i++) {
            String ad = ekip.get(i).getKullaniciAdi();
            adlar[i] = ekip.get(i).getAdSoyad();
            sayilar[0][i] = Veri.acikIsSayisi(ad);
            ipuclari[i] = adlar[i] + ": " + Veri.gorevSayisi("Aktif", ad) + " bekleyen, " + Veri.gorevSayisi("Onay Bekliyor", ad)
                    + " onay bekleyen, " + Veri.gorevSayisi("Tamamlandı", ad) + " tamamlanan iş";
        }
        if (adet < ekip.size()) {
            ekipKart.setToolTipText("En çok işi olan 5 kişi; tamamı Raporlar > İş Yükü'nde");
        }
        ekipGrafigi.goster(adlar, new String[0], sayilar);
        ekipGrafigi.setIpuclari(ipuclari);
        ekipKart.add(ekipGrafigi);
        add(ekipKart);
    }

    // ===================== İŞLER =====================

    // Sayılar, Görevler ekranındaki bölümlerle aynı kuralla bulunur; satıra tıklanınca o bölüm açılır
    private void isKarti() {
        isSatiri("Toplam İş", bolumSay("tum"), "tum", "Sonuçlanmamış bütün işler: bekleyen + onay bekleyen", false);
        isSatiri("Bekleyen", Veri.gorevSayisi("Aktif", ""), "tum", "Yapılmayı bekleyen işler", false);
        isSatiri("Onay Bekleyen", bolumSay("onay"), "onay", "Yapıldığı bildirilen, onay bekleyen işler", false);
        isSatiri("Geciken", bolumSay("geciken"), "geciken", "Günü geçmiş, sonuçlanmamış işler", true);
        isSatiri("Tarafıma Atanan", bolumSay("bana"), "bana", "Sorumlusu siz olan açık işler", false);
        isSatiri("Bugün Yapılacak", bolumSay("bugun"), "bugun", "Tarihi bugün olan açık işler", false);
        add(isKart);
    }

    private static int bolumSay(String kod) {
        GorevListesi bolum = new GorevListesi(0, Veri.aktifKullanici.getKullaniciAdi(), "Hazır", 0, "", kod);
        int sayac = 0;
        for (Gorev g : Veri.tumGorevler()) {
            sayac += g.takvimdeGorunurMu() && Veri.listedeMi(g, bolum) ? 1 : 0;      // Biten işler sayılmaz
        }
        return sayac;
    }

    private void isSatiri(String ad, int sayi, final String bolum, String aciklama, boolean uyari) {
        YuvarlakButon b = new YuvarlakButon("", null, null, Tasarim.YAZI);
        b.setLayout(null);
        b.add(Tasarim.etiket(ad, Tasarim.YAZI_TIPI, Tasarim.YAZI));
        JLabel lblSayi = Tasarim.etiket("" + sayi, Tasarim.KART_BASLIK, uyari && sayi > 0 ? Tasarim.KIRMIZI : Tasarim.YAZI);
        lblSayi.setHorizontalAlignment(SwingConstants.RIGHT);
        b.add(lblSayi);
        b.setToolTipText(aciklama);
        b.getAccessibleContext().setAccessibleName(ad + ": " + sayi);
        b.setEnabled(Veri.aktifKullanici.yetkisiVarMi(3));          // Yetkisi yoksa sayı görünür ama tıklanmaz
        b.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ana.gorevBolumuAc(bolum);
            }
        });
        isSatirlari.add(b);
        isKart.add(b);
    }

    // İş sayıları kartını yerleştirir. Kartın yüksekliği satırlara eşit bölünür.
    private void isYerlestir(int x, int y, int en, int boy) {
        isKart.setBounds(x, y, en, boy);
        int satir = (boy - BASLIK - 10) / isSatirlari.size();
        for (int i = 0; i < isSatirlari.size(); i++) {
            YuvarlakButon b = isSatirlari.get(i);
            b.setBounds(12, BASLIK - 6 + i * satir, en - 24, satir);
            b.getComponent(0).setBounds(8, 0, en - 130, satir);
            b.getComponent(1).setBounds(en - 24 - 88, 0, 80, satir);
        }
    }

    // ===================== NET TAHSİLAT VE GİDER =====================

    // Son 12 ayın tahsilat ve gider toplamlarını bulup çizgi grafiğe verir.
    private void cizgiKarti() {
        String[] adlar = new String[12];
        double[][] t = new double[2][12];
        for (int i = 0; i < 12; i++) {
            LocalDate bas = LocalDate.now().withDayOfMonth(1).minusMonths(11 - i);
            double[] para = Rapor.paraOzeti(bas, bas.withDayOfMonth(bas.lengthOfMonth()));
            adlar[i] = KISA_AYLAR[bas.getMonthValue() - 1];
            t[0][i] = para[0];
            t[1][i] = Hesap.yuvarla(para[1] + para[2]);
        }
        cizgi.goster(adlar, new String[] { "Net Tahsilat", "Toplam Gider" }, t);
        cizgiKart.add(cizgi);
        add(cizgiKart);
    }

    // ===================== KÂR / ZARAR =====================

    // Ay ay net tahsilat - toplam gider. Artı ise kâr, eksi ise zarar.
    private void karKarti() {
        String[] adlar = new String[12];
        String[] ipuclari = new String[12];
        double[][] t = new double[1][12];
        for (int i = 0; i < 12; i++) {
            LocalDate bas = LocalDate.now().withDayOfMonth(1).minusMonths(11 - i);
            t[0][i] = Rapor.paraOzeti(bas, bas.withDayOfMonth(bas.lengthOfMonth()))[3];
            adlar[i] = KISA_AYLAR[bas.getMonthValue() - 1];
            ipuclari[i] = Veri.AYLAR[bas.getMonthValue() - 1] + " " + bas.getYear() + (t[0][i] < 0 ? " zararı: " : " kârı: ") + Veri.para(Math.abs(t[0][i]));
        }
        karGrafigi.goster(adlar, new String[] { "Kâr", "Zarar" }, t);
        karGrafigi.setIpuclari(ipuclari);
        karKart.add(karGrafigi);
        add(karKart);
    }

    // ===================== MESAJLAR =====================

    // Son yazışılan 5 kişi: ad, son mesajın başı, zamanı ve okunmamış mesaj sayısı. Tıklanınca yazışma açılır.
    private void mesajKarti() {
        for (final String kisi : Veri.sohbetKisileri()) {
            ArrayList<Mesaj> sohbet = Veri.sohbet(kisi);
            if (sohbet.isEmpty() || mesajSatirlari.size() == 5) {
                continue;
            }
            Mesaj son = sohbet.get(sohbet.size() - 1);
            int okunmamis = Veri.okunmamisMesaj(kisi);
            YuvarlakButon b = new YuvarlakButon("", null, null, Tasarim.YAZI);
            b.setLayout(null);
            b.add(Tasarim.etiket(Veri.kisiAdi(kisi), okunmamis > 0 ? Tasarim.KALIN : Tasarim.YAZI_TIPI, Tasarim.YAZI));
            JLabel lblZaman = Tasarim.etiket(son.gun().equals(LocalDate.now().toString()) ? son.saat() : Veri.tarihYaz(son.gun()), Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            lblZaman.setHorizontalAlignment(SwingConstants.RIGHT);
            b.add(lblZaman);
            JLabel lblMetin = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            lblMetin.putClientProperty("html.disable", Boolean.TRUE);             // Mesajda "<html>" yazsa bile düz metin kalsın
            lblMetin.setText((son.getGonderen().equals(kisi) ? "" : "Siz: ") + son.getMetin().replace('\n', ' '));
            b.add(lblMetin);
            JLabel lblYeni = Tasarim.etiket(okunmamis > 0 ? okunmamis + " yeni" : "", Tasarim.KUCUK_KALIN, Tasarim.KIRMIZI);
            lblYeni.setHorizontalAlignment(SwingConstants.RIGHT);
            b.add(lblYeni);
            b.getAccessibleContext().setAccessibleName(Veri.kisiAdi(kisi) + ", " + okunmamis + " okunmamış mesaj");
            b.addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    ana.mesajAc(kisi);
                }
            });
            mesajSatirlari.add(b);
            mesajKart.add(b);
        }
        if (mesajSatirlari.isEmpty()) {
            JLabel lblBos = Tasarim.etiket("Henüz mesajınız yok.", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            lblBos.setBounds(20, BASLIK, 300, 24);
            mesajKart.add(lblBos);
        }
        add(mesajKart);
    }

    private void mesajYerlestir(int x, int y, int en, int boy) {
        mesajKart.setBounds(x, y, en, boy);
        for (int i = 0; i < mesajSatirlari.size(); i++) {
            YuvarlakButon b = mesajSatirlari.get(i);
            int by = BASLIK - 4 + i * 54;
            b.setVisible(by + 50 <= boy - 8);                      // Sığmayanlar Mesajlar ekranındadır
            b.setBounds(12, by, en - 24, 50);
            b.getComponent(0).setBounds(8, 6, en - 124, 20);
            b.getComponent(1).setBounds(en - 24 - 88, 7, 80, 18);
            b.getComponent(2).setBounds(8, 27, en - 104, 18);
            b.getComponent(3).setBounds(en - 24 - 68, 27, 60, 18);
        }
    }

    // ===================== GÖREV TAMAMLAMA =====================

    // Tamamlanan işlerin yüzdesini halka grafikte gösterir. Hiç iş yoksa sıfıra bölme yapılmaz.
    private void oranKarti() {
        int tamam = Veri.gorevSayisi("Tamamlandı", "");
        int hepsi = Veri.tumGorevler().size();
        oran.goster(new String[0], new String[0], new double[][] { { tamam, hepsi - tamam } });
        oran.setOrtaYazi(hepsi == 0 ? "-" : "%" + Math.round(100.0 * tamam / hepsi));
        oranKart.add(oran);
        lblOran.setText(hepsi == 0 ? "Henüz iş yok" : hepsi + " işten " + tamam + " tanesi tamamlandı");
        lblOran.setHorizontalAlignment(SwingConstants.CENTER);
        oranKart.add(lblOran);
        btnGorevler.setEnabled(Veri.aktifKullanici.yetkisiVarMi(3));
        btnGorevler.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ana.gorevBolumuAc("tum");
            }
        });
        oranKart.add(btnGorevler);
        add(oranKart);
    }

    private void oranYerlestir(int x, int y, int en, int boy) {
        oranKart.setBounds(x, y, en, boy);
        oran.setBounds(20, 46, en - 40, boy - 46 - 84);
        lblOran.setBounds(20, boy - 80, en - 40, 18);
        btnGorevler.setBounds((en - 160) / 2, boy - 54, 160, 36);
    }

    // ===================== ÖDENECEKLER =====================

    // "Ödenecek" durumundaki giderler ile kesinleşmiş ama ödenmemiş bordrolar; son ödeme günü en yakın olan üstte
    private void odemeKarti() {
        ArrayList<String[]> liste = new ArrayList<>();              // { tarih, ad, tutar }
        double toplam = 0;
        double gecikmis = 0;
        for (DosyaKaydi k : Veri.modulKayitlari(15)) {
            if (k.oku("Ödeme Durumu").equals("Ödenecek")) {
                String tarih = k.oku("Son Ödeme Tarihi");
                odemeSirala(liste, new String[] { tarih, k.oku("Gider Adı"), Veri.para(k.sayi("Tutar")) });
                toplam += k.sayi("Tutar");
                gecikmis += !tarih.isEmpty() && Veri.kalanGun(tarih) < 0 ? k.sayi("Tutar") : 0;
            }
        }
        // Maaşlar tek satırda toplanır; kimin ne aldığı burada görünmez
        int bordro = 0;
        double maas = 0;
        String maasGunu = "";                                      // Ödenmemiş maaşların en yakın ödeme günü
        for (DosyaKaydi k : Veri.modulKayitlari(12)) {
            if (k.oku("Durum").equals("Kesinleşti")) {
                double net = new BordroHesabi(k).getNet();
                String tarih = BordroHesabi.odemeGunu(k);
                maas += net;
                bordro++;
                gecikmis += !tarih.isEmpty() && Veri.kalanGun(tarih) < 0 ? net : 0;
                maasGunu = maasGunu.isEmpty() || (!tarih.isEmpty() && tarih.compareTo(maasGunu) < 0) ? tarih : maasGunu;
            }
        }
        if (bordro > 0) {
            odemeSirala(liste, new String[] { maasGunu, "Maaşlar (" + bordro + " bordro)", Veri.para(maas) });
        }
        for (String[] o : liste) {
            boolean gecti = !o[0].isEmpty() && Veri.kalanGun(o[0]) < 0;
            JLabel[] satir = { Tasarim.etiket(o[1], Tasarim.YAZI_TIPI, Tasarim.YAZI),
                Tasarim.etiket(o[0].isEmpty() ? "Tarihi yok" : gunYaz(o[0], Veri.kalanGun(o[0])), Tasarim.KUCUK, gecti ? Tasarim.KIRMIZI : Tasarim.SOLUK_YAZI),
                Tasarim.etiket(o[2], Tasarim.KALIN, Tasarim.YAZI) };
            satir[0].setToolTipText(o[1]);
            satir[2].setHorizontalAlignment(SwingConstants.RIGHT);
            for (JLabel l : satir) {
                odemeKart.add(l);
            }
            odemeler.add(satir);
        }
        if (liste.isEmpty()) {
            JLabel lblBos = Tasarim.etiket("Ödenecek gider yok.", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            lblBos.setBounds(20, BASLIK, 300, 24);
            odemeKart.add(lblBos);
        }
        lblOdeme.setText(Veri.para(Hesap.yuvarla(toplam + maas)));
        lblGecikmis.setText(Veri.para(Hesap.yuvarla(gecikmis)));
        lblGecikmis.setForeground(gecikmis > 0 ? Tasarim.KIRMIZI : Tasarim.YAZI);
        odemeKart.add(lblOdemeAd);
        odemeKart.add(lblOdeme);
        odemeKart.add(lblGecikmisAd);
        odemeKart.add(lblGecikmis);
        add(odemeKart);
    }

    // Tarihi yakın olan önce, tarihi olmayan en sonda
    private static void odemeSirala(ArrayList<String[]> liste, String[] yeni) {
        int yer = liste.size();
        while (yer > 0 && !yeni[0].isEmpty() && (liste.get(yer - 1)[0].isEmpty() || liste.get(yer - 1)[0].compareTo(yeni[0]) > 0)) {
            yer--;
        }
        liste.add(yer, yeni);
    }

    private void odemeYerlestir(int x, int y, int en, int boy) {
        odemeKart.setBounds(x, y, en, boy);
        int sigan = (boy - BASLIK - 66) / 40;                      // Sığmayanlar toplamın içindedir, Büro Giderleri'nde listelenir
        for (int i = 0; i < odemeler.size(); i++) {
            JLabel[] s = odemeler.get(i);
            for (JLabel l : s) {
                l.setVisible(i < sigan);
            }
            s[0].setBounds(20, BASLIK - 2 + i * 40, en - 180, 20);
            s[1].setBounds(20, BASLIK + 17 + i * 40, en - 180, 16);
            s[2].setBounds(en - 160, BASLIK - 2 + i * 40, 140, 36);
        }
        int yari = (en - 40) / 2;
        lblOdemeAd.setBounds(20, boy - 62, yari, 18);
        lblOdeme.setBounds(20, boy - 43, yari, 24);
        lblGecikmisAd.setBounds(20 + yari, boy - 62, yari, 18);
        lblGecikmis.setBounds(20 + yari, boy - 43, yari, 24);
    }

    // ===================== DOSYALAR =====================

    private void dosyaKarti() {
        int[] moduller = { 4, 5, 7 };
        double[][] sayilar = new double[2][3];                     // Devam eden, sonuçlanan
        for (int i = 0; i < moduller.length; i++) {
            for (DosyaKaydi k : Veri.modulKayitlari(moduller[i])) {
                sayilar[DosyaKurallari.sonuclandiMi(k) ? 1 : 0][i]++;
            }
        }
        dosyaGrafigi.goster(new String[] { "İcra Dosyaları", "Dava Dosyaları", "Hacizler" }, new String[] { "Devam eden", "Sonuçlanan" }, sayilar);
        dosyaKart.add(dosyaGrafigi);
        add(dosyaKart);
    }

    // ===================== ÖNÜMÜZDEKİ 7 GÜN =====================

    // Gün gün açık iş sayısı: bütün büro ve yalnızca giriş yapan kişi
    private void haftaKarti() {
        String[] adlar = new String[7];
        double[][] sayilar = new double[2][7];
        for (int i = 0; i < 7; i++) {
            adlar[i] = i == 0 ? "Bugün" : KISA_GUNLER[LocalDate.now().plusDays(i).getDayOfWeek().getValue() - 1];
        }
        for (Gorev g : Veri.tumGorevler()) {
            int kalan = Veri.kalanGun(g.getTarih());
            if (g.takvimdeGorunurMu() && kalan >= 0 && kalan < 7) {
                sayilar[0][kalan]++;
                sayilar[1][kalan] += g.getSorumlu().equals(Veri.aktifKullanici.getKullaniciAdi()) ? 1 : 0;
            }
        }
        hafta.goster(adlar, new String[] { "Bütün büro", "Tarafıma atanan" }, sayilar);
        haftaKart.add(hafta);
        add(haftaKart);
    }

    // ===================== SIRADAKİ İŞLER =====================

    // Sıradaki en fazla 6 işi tarih, başlık ve sorumlu ile listeler. Geciken işin tarihi kırmızıdır.
    private void siradakiKarti() {
        for (Gorev g : Veri.siradakiIsler(6)) {
            int kalan = Veri.kalanGun(g.getTarih());
            JLabel[] satir = { Tasarim.etiket(gunYaz(g.getTarih(), kalan), Tasarim.KUCUK_KALIN,
                    kalan < 0 ? Tasarim.KIRMIZI : (kalan == 0 ? Tasarim.MAVI_YAZI : Tasarim.SOLUK_YAZI)),
                Tasarim.etiket(g.getBaslik(), Tasarim.YAZI_TIPI, Tasarim.YAZI),
                Tasarim.etiket(Veri.kisiAdi(g.getSorumlu()), Tasarim.KUCUK, Tasarim.SOLUK_YAZI) };
            satir[1].setToolTipText(g.getBaslik() + " - " + Veri.tarihYaz(g.getTarih()) + " " + g.getSaat());
            satir[2].setHorizontalAlignment(SwingConstants.RIGHT);
            for (JLabel l : satir) {
                siradakiKart.add(l);
            }
            siradakiler.add(satir);
        }
        if (siradakiler.isEmpty()) {
            JLabel lblBos = Tasarim.etiket("Bekleyen iş yok.", Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            lblBos.setBounds(20, BASLIK, 300, 24);
            siradakiKart.add(lblBos);
        }
        add(siradakiKart);
    }

    // Sıradaki işler kartını yerleştirir. Her satırda üç etiket yan yanadır.
    private void siradakiYerlestir(int x, int y, int en, int boy) {
        siradakiKart.setBounds(x, y, en, boy);
        int satir = (boy - BASLIK - 10) / 6;
        for (int i = 0; i < siradakiler.size(); i++) {
            JLabel[] s = siradakiler.get(i);
            int sy = BASLIK - 4 + i * satir;
            s[0].setBounds(20, sy, 92, satir);
            s[1].setBounds(114, sy, en - 114 - 130, satir);
            s[2].setBounds(en - 126, sy, 106, satir);
        }
    }

    // "Bugün", "Yarın", "3 gün gecikti" veya "16 Aralık"
    static String gunYaz(String tarih, int kalan) {
        if (kalan < 0) {
            return -kalan + " gün gecikti";
        }
        if (kalan == 0) {
            return "Bugün";
        }
        if (kalan == 1) {
            return "Yarın";
        }
        LocalDate gun = LocalDate.parse(tarih);
        return gun.getDayOfMonth() + " " + Veri.AYLAR[gun.getMonthValue() - 1];
    }

    // ===================== GİDER DAĞILIMI =====================

    // Gider kartı. Açılır kutudan seçim yapılınca grafik yeniden çizilir.
    private void giderKarti() {
        cmbGider.setSelectedIndex(1);
        cmbGider.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                giderYaz();
            }
        });
        giderKart.add(cmbGider);
        giderKart.add(giderGrafigi);
        giderYaz();
        add(giderKart);
    }

    // Dönemin en büyük üç gider kalemi ve kalanların toplamı ("Diğerleri"). Personel gideri de bir kalemdir.
    private void giderYaz() {
        LocalDate[] d = donem(cmbGider);
        ArrayList<String> adlar = new ArrayList<>();
        ArrayList<Double> tutarlar = new ArrayList<>();
        double toplam = 0;
        for (String tur : (Alanlar.GIDER_TURLERI + "|Personel").split("\\|")) {
            double t = tur.equals("Personel") ? Rapor.paraOzeti(d[0], d[1])[2] : 0;
            for (DosyaKaydi k : Veri.modulKayitlari(15)) {
                LocalDate tarih = k.tarih("Tarih");
                if (k.oku("Gider Türü").equals(tur) && tarih != null && !tarih.isBefore(d[0]) && !tarih.isAfter(d[1])) {
                    t += k.sayi("Tutar");
                }
            }
            if (t > 0) {
                int yer = tutarlar.size();
                while (yer > 0 && tutarlar.get(yer - 1) < t) {
                    yer--;
                }
                adlar.add(yer, tur);
                tutarlar.add(yer, t);
                toplam += t;
            }
        }
        int adet = Math.min(4, adlar.size());
        String[] dilimler = new String[adet];
        double[][] degerler = new double[1][adet];
        double kalan = toplam;
        for (int i = 0; i < adet; i++) {
            boolean diger = i == 3 && adlar.size() > 4;            // Dördüncü dilim, kalan bütün kalemlerin toplamı
            dilimler[i] = diger ? "Diğerleri" : adlar.get(i);
            degerler[0][i] = Hesap.yuvarla(diger ? kalan : tutarlar.get(i));
            kalan -= tutarlar.get(i);
        }
        giderGrafigi.setOrtaYazi(adet == 0 ? "Gider yok" : PanoGrafigi.kisaSayi(toplam));
        giderGrafigi.goster(dilimler, dilimler, degerler);
    }

    private void giderYerlestir(int x, int y, int en, int boy) {
        giderKart.setBounds(x, y, en, boy);
        cmbGider.setBounds(en - 20 - 104, 12, 104, 32);
        giderGrafigi.setBounds(20, BASLIK, en - 40, boy - BASLIK - 14);
    }
}
