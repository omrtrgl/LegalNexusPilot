import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Font;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

// AnaPencere: Giriş yapıldıktan sonra açılan ana pencere.
// Solda kategorilere ayrılmış menü, üstte profil çubuğu, ortada seçili ekran bulunur.
public class AnaPencere extends JFrame {
    private JPanel menuPanel;            // Sol menü öğelerinin bulunduğu panel
    private JScrollPane icerikKaydirma;  // Ortadaki ekranı taşıyan kaydırma paneli
    private JLabel lblGrup;              // Üst bardaki küçük grup adı (örnek "GENEL")
    private JLabel lblBaslik;            // Üst bardaki ekran başlığı
    private int seciliEkran = 1;
    private boolean[] grupAcik = new boolean[Veri.GRUPLAR.length];   // Sol menüde açık olan başlıklar (başta hepsi kapalı)
    private Timer alarmZamanlayici;
    private Timer mesajZamanlayici;
    private Timer yedekZamanlayici;
    private MesajlarEkrani mesajEkrani;            // Açık ekran Mesajlar ise; değilse null
    private int oncekiOkunmamis = 0;               // Yeni mesaj gelince bir kez ses çıkarmak için

    private static final int DAR_PENCERE = 1100;   // Bundan dar pencerede sol menü gizlenir
    private boolean darPencere = false;
    private JPanel solMenu;
    private JPanel ustBar;
    private YuvarlakButon btnMenu;                 // Yalnızca dar pencerede görünür: sol menüyü açar/kapatır
    private YuvarlakPanel avatar;
    private JLabel lblAd;
    private JLabel lblRol;
    private YuvarlakButon btnCikis;
    private TemaAnahtari anahtar;                  // Açık / koyu tema

    public AnaPencere() {
        Tema.koyu = Veri.temaOku(Veri.aktifKullanici.getId());      // Her kullanıcı kendi seçtiği temayla çalışır
        setTitle("LegalNexusPilot - Hukuk Bürosu Yönetimi");
        setSize(1480, 900);
        setMinimumSize(new Dimension(820, 560));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Tam ekran başlasın
        // Pencere kapatılınca program hemen bitmez; önce otomatik yedek alınır
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                YedekEkrani.programiKapat(AnaPencere.this);
            }
        });
        if (Tasarim.logo(64) != null) {
            setIconImage(Tasarim.logo(64).getImage());
        }
        setLayout(new BorderLayout());

        solMenu = solMenuOlustur();
        add(solMenu, BorderLayout.WEST);

        JPanel sag = new JPanel(new BorderLayout());
        sag.add(ustBarOlustur(), BorderLayout.NORTH);
        icerikKaydirma = new JScrollPane();
        icerikKaydirma.setBorder(null);
        icerikKaydirma.getVerticalScrollBar().setUnitIncrement(18);
        icerikKaydirma.getViewport().setBackground(Tasarim.ARKA_PLAN);
        sag.add(icerikKaydirma, BorderLayout.CENTER);
        add(sag, BorderLayout.CENTER);

        // Pencere daralınca sol menü gizlenir, üst bardaki düğmeyle açılır; genişleyince kendiliğinden geri gelir
        addComponentListener(new ComponentAdapter() {
            public void componentResized(ComponentEvent e) {
                boolean dar = getWidth() < DAR_PENCERE;
                if (dar != darPencere) {
                    darPencere = dar;
                    menuyuGoster(!dar);
                }
            }
        });

        PersonelKurallari.esitle();                  // Her kullanıcının personel kartı olsun
        DosyaEkrani.kapanislariEsitle();             // Kapanmış dosyaların eksik makbuzu ve müvekkil ödemesi yazılsın
        // İlk açılışta yetkili olunan ilk ekranı aç
        Veri.mesajlariYenile();
        oncekiOkunmamis = Veri.okunmamisMesaj("");
        for (int i = 1; i < Veri.EKRANLAR.length; i++) {
            if (Veri.aktifKullanici.yetkisiVarMi(i)) {
                ekranAc(i);
                break;
            }
        }

        // Alarm zamanlayıcısı: her 20 saniyede bir çalması gereken alarm var mı diye bakar
        alarmZamanlayici = new Timer(20000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                alarmKontrol();
            }
        });
        alarmZamanlayici.start();

        // Mesaj zamanlayıcısı: başka bir pencereden yazılan mesajlar için dosyaya 3 saniyede bir bakar
        mesajZamanlayici = new Timer(3000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                mesajKontrol();
                // Görev ve takvim formundaki atama saati ilerlesin
                Component ekran = icerikKaydirma.getViewport().getView();
                if (ekran instanceof GorevlerEkrani) {
                    ((GorevlerEkrani) ekran).atamaZamaniGoster();
                } else if (ekran instanceof TakvimEkrani) {
                    ((TakvimEkrani) ekran).atamaZamaniGoster();
                }
            }
        });
        mesajZamanlayici.start();

        // Program gün boyu açık kalırsa 4 saatte bir de yedek alınır [varsayım]
        yedekZamanlayici = new Timer(4 * 60 * 60 * 1000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String sorun = Yedek.degistiMi() ? Yedek.alVeKopyala(Yedek.OTOMATIK) : "";
                if (!sorun.isEmpty()) {
                    Tasarim.uyari(AnaPencere.this, sorun);
                }
            }
        });
        yedekZamanlayici.start();
    }

    // ---------------- Sol menü ----------------
    private JPanel solMenuOlustur() {
        JPanel sol = new JPanel(new BorderLayout());
        sol.setPreferredSize(new Dimension(250, 100));
        sol.setBackground(Tasarim.KART);
        sol.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Tasarim.KENAR)); // Sağ kenarda ince çizgi

        // Üst kısım: logo ve marka adı
        JPanel ust = new JPanel(null);
        ust.setBackground(Tasarim.KART);
        ust.setPreferredSize(new Dimension(250, 62));
        if (Tasarim.logo(34) != null) {
            JLabel lblLogo = new JLabel(Tasarim.logo(34));
            lblLogo.setBounds(18, 14, 44, 36);
            ust.add(lblLogo);
        }
        JLabel lblMarka = new JLabel("<html><b>Legal<font color='#2884DD'>Nexus</font>Pilot</b></html>");
        lblMarka.setFont(Tasarim.YAZI_TIPI);
        lblMarka.setForeground(Tasarim.YAZI);
        lblMarka.setBounds(66, 14, 180, 20);
        ust.add(lblMarka);
        JLabel lblAlt = Tasarim.etiket("Hukuk bürosu yönetimi", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblAlt.setBounds(66, 32, 180, 18);
        ust.add(lblAlt);

        sol.add(ust, BorderLayout.NORTH);

        menuPanel = new JPanel(null);
        menuPanel.setBackground(Tasarim.KART);
        JScrollPane kaydirma = new JScrollPane(menuPanel);
        kaydirma.setBorder(null);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        sol.add(kaydirma, BorderLayout.CENTER);
        return sol;
    }

    // Menüyü yeniden çizer: yalnızca kullanıcının yetkili olduğu ekranlar gösterilir (RBAC).
    // Başlıklar açılır kapanır; kapalı başlığın altındaki ekranlar çizilmez.
    public void menuyuCiz() {
        // Klavye odağı menüdeyse hangi öğede olduğu hatırlanır, çizimden sonra aynı öğeye geri verilir
        String odakAdi = null;
        for (Component c : menuPanel.getComponents()) {
            if (c.isFocusOwner()) {
                odakAdi = c.getName();
            }
        }
        menuPanel.removeAll();
        int y = 8;
        int gorevRozeti = aktifGorevSayisi();
        int onayRozeti = Veri.gorevSayisi("Onay Bekliyor", "");

        for (int g = 0; g < Veri.GRUPLAR.length; g++) {
            ArrayList<Integer> ekranlar = Veri.grupEkranlari(g);

            // Bu grupta yetkili en az bir ekran var mı? Yoksa grup başlığı hiç gösterilmez.
            boolean grupVar = false;
            for (int i : ekranlar) {
                if (Veri.aktifKullanici.yetkisiVarMi(i)) {
                    grupVar = true;
                }
            }
            if (!grupVar) {
                continue;
            }

            grupBasligiCiz(g, y, ekranlar, onayRozeti);
            y += 36;
            if (!grupAcik[g]) {
                continue;
            }

            for (int i : ekranlar) {
                if (!Veri.aktifKullanici.yetkisiVarMi(i)) {
                    continue;
                }
                final int ekranNo = i;   // Anonim sınıf içinde kullanılacağı için final
                YuvarlakButon oge = new YuvarlakButon(Veri.EKRANLAR[i], null, null, Tasarim.YAZI);
                oge.setName("ekran" + i);
                oge.setFont(Tasarim.YAZI_TIPI);
                oge.setHorizontalAlignment(SwingConstants.LEFT);
                if (i == seciliEkran) {
                    oge.renkleriAyarla(Tasarim.SECILI_ARKA, null, Tasarim.MAVI_YAZI); // Seçili öğe vurgusu
                    oge.setFont(Tasarim.KALIN);
                }
                oge.setBounds(10, y, 206, 36);
                oge.addActionListener(new ActionListener() {
                    public void actionPerformed(ActionEvent e) {
                        ekranAc(ekranNo);
                    }
                });

                // Sayı rozetleri: mavi = açık görev, kırmızı = onay bekleyen görev veya izin, okunmamış mesaj
                if (i == 3) {
                    int sag = rozetCiz(gorevRozeti, Tasarim.ANA_MAVI, 208, y);
                    rozetCiz(onayRozeti, Tasarim.KIRMIZI_DOLGU, sag, y);
                    oge.setToolTipText(gorevRozeti + " açık görev" + (onayRozeti > 0 ? ", " + onayRozeti + " görev onay bekliyor" : ""));
                } else if (i == Veri.MESAJ_EKRANI) {
                    rozetCiz(Veri.okunmamisMesaj(""), Tasarim.KIRMIZI_DOLGU, 208, y);
                }
                if (i == 11) {
                    rozetCiz(izinRozeti(), Tasarim.KIRMIZI_DOLGU, 208, y);
                    oge.setToolTipText(izinRozeti() > 0 ? izinRozeti() + " izin talebi onay bekliyor" : null);
                }
                menuPanel.add(oge);
                y += 40;
            }
        }
        menuPanel.setPreferredSize(new Dimension(220, y + 16));
        menuPanel.revalidate();
        menuPanel.repaint();
        if (odakAdi != null) {
            for (Component c : menuPanel.getComponents()) {
                if (odakAdi.equals(c.getName())) {
                    c.requestFocusInWindow();
                }
            }
        }
    }

    // Onay bekleyen izin sayısı yalnızca izni onaylayabilenlerin menüsünde görünür
    private int izinRozeti() {
        return Veri.aktifKullanici.tamYetkiliMi() ? PersonelKurallari.onayBekleyenIzin() : 0;
    }

    // Sağ kenarı verilen yere sayı rozeti koyar (sayı 0 ise koymaz). Soluna gelecek rozetin sağ kenarını döner.
    private int rozetCiz(int sayi, Color renk, int sag, int y) {
        if (sayi == 0) {
            return sag;
        }
        YuvarlakPanel rozet = Tasarim.rozet("" + sayi, renk, Color.WHITE);
        rozet.setLocation(sag - rozet.getWidth(), y + 7);
        menuPanel.add(rozet);
        return rozet.getX() - 4;
    }

    // Tek bir menü başlığı: tıklanınca altındaki ekranlar açılır, yeniden tıklanınca kapanır
    private void grupBasligiCiz(final int grup, int y, ArrayList<Integer> ekranlar, int onaySayisi) {
        // Kapalı başlıkta gizlenen uyarılar kaybolmasın: okunmamış mesaj ve onay bekleyen görev sayısı başlıkta yazar.
        // Açık olan ekran kapalı başlığın altındaysa başlık mavi görünür.
        int uyariSayisi = 0;
        boolean seciliBurada = false;
        for (int i : ekranlar) {
            if (i == seciliEkran) {
                seciliBurada = true;
            }
            if (Veri.aktifKullanici.yetkisiVarMi(i)) {
                if (i == 3) {
                    uyariSayisi += onaySayisi;
                } else if (i == Veri.MESAJ_EKRANI) {
                    uyariSayisi += Veri.okunmamisMesaj("");
                } else if (i == 11) {
                    uyariSayisi += izinRozeti();
                }
            }
        }
        Color yaziRengi = (seciliBurada && !grupAcik[grup]) ? Tasarim.MAVI_YAZI : Tasarim.SOLUK_YAZI;

        // Ok ve rozet butondan önce eklenir, böylece butonun üstünde görünür
        JLabel lblOk = Tasarim.etiket(grupAcik[grup] ? "\uE70D" : "\uE76C", new Font("Segoe MDL2 Assets", Font.PLAIN, 10), yaziRengi);
        lblOk.setBounds(196, y + 2, 12, 32);
        menuPanel.add(lblOk);
        if (!grupAcik[grup]) {
            rozetCiz(uyariSayisi, Tasarim.KIRMIZI_DOLGU, 188, y);
        }

        YuvarlakButon btnGrup = new YuvarlakButon(Veri.GRUPLAR[grup], null, null, yaziRengi);
        btnGrup.setName("grup" + grup);
        btnGrup.setFont(Tasarim.KUCUK_KALIN);
        btnGrup.setHorizontalAlignment(SwingConstants.LEFT);
        btnGrup.setToolTipText(grupAcik[grup] ? "Alt menüyü kapat" : "Alt menüyü aç");
        btnGrup.getAccessibleContext().setAccessibleName(Veri.GRUPLAR[grup] + (grupAcik[grup] ? " (açık)" : " (kapalı)"));
        btnGrup.setBounds(10, y + 2, 206, 32);
        btnGrup.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                grupAcik[grup] = !grupAcik[grup];
                menuyuCiz();
                if (grupAcik[grup]) {
                    grubuGoster(grup);
                }
            }
        });
        menuPanel.add(btnGrup);
    }

    // Açılan alt menü pencerenin altında kalıyorsa menüyü onu gösterecek kadar kaydırır
    private void grubuGoster(int grup) {
        menuPanel.getParent().validate();
        Rectangle alan = null;
        ArrayList<Integer> ekranlar = Veri.grupEkranlari(grup);
        for (Component c : menuPanel.getComponents()) {
            boolean bizim = ("grup" + grup).equals(c.getName());
            for (int i : ekranlar) {
                if (("ekran" + i).equals(c.getName())) {
                    bizim = true;
                }
            }
            if (bizim) {
                alan = (alan == null) ? c.getBounds() : alan.union(c.getBounds());
            }
        }
        if (alan != null) {
            menuPanel.scrollRectToVisible(alan);
        }
    }

    // Sol menüyü gösterir veya gizler
    private void menuyuGoster(boolean goster) {
        solMenu.setVisible(goster);
        btnMenu.setVisible(darPencere);
        ustBariYerlestir();
        revalidate();
    }

    // ---------------- Üst bar ----------------
    private JPanel ustBarOlustur() {
        ustBar = new JPanel(null) {
            public void doLayout() {
                ustBariYerlestir();      // Genişlik her değiştiğinde bileşenler yeniden dizilir
            }
        };
        JPanel ust = ustBar;
        ust.setBackground(Tasarim.KART);
        ust.setPreferredSize(new Dimension(100, 70));
        ust.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tasarim.KENAR));

        btnMenu = new YuvarlakButon("\uE700", Tasarim.KART, Tasarim.KENAR, Tasarim.YAZI);   // Üç çizgi simgesi
        btnMenu.setFont(new Font("Segoe MDL2 Assets", Font.PLAIN, 16));
        btnMenu.setMargin(new Insets(0, 0, 0, 0));
        btnMenu.setToolTipText("Menüyü aç / kapat");
        btnMenu.getAccessibleContext().setAccessibleName("Menüyü aç veya kapat");
        btnMenu.setVisible(false);
        btnMenu.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                menuyuGoster(!solMenu.isVisible());
            }
        });
        ust.add(btnMenu);
        lblGrup = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        ust.add(lblGrup);
        lblBaslik = Tasarim.etiket("", Tasarim.SAYFA_BASLIK, Tasarim.YAZI);
        ust.add(lblBaslik);

        // Kullanıcı profili: baş harfler yuvarlağı + ad + rol
        avatar = new YuvarlakPanel(Tasarim.ANA_MAVI, null, 12, false);
        JLabel lblHarf = Tasarim.etiket(Veri.aktifKullanici.basHarfler(), Tasarim.KUCUK_KALIN, Color.WHITE);
        lblHarf.setHorizontalAlignment(SwingConstants.CENTER);
        lblHarf.setBounds(0, 0, 36, 36);
        avatar.add(lblHarf);
        ust.add(avatar);
        lblAd = Tasarim.etiket(Veri.aktifKullanici.getAdSoyad(), Tasarim.KUCUK_KALIN, Tasarim.YAZI);
        ust.add(lblAd);
        lblRol = Tasarim.etiket(Veri.aktifKullanici.getRol() + (Veri.aktifKullanici.tamYetkiliMi() && !Veri.aktifKullanici.kurucuMu() ? " · Tam yetki" : ""), Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        ust.add(lblRol);

        // Tema anahtarı: renkler anında değişir, açık ekran ve formda yazılanlar yerinde kalır
        anahtar = new TemaAnahtari(Tema.koyu);
        ust.add(anahtar);
        anahtar.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                Tema.ayarla(anahtar.isSelected());
                anahtar.ipucuAyarla();
                Veri.temaYaz(Veri.aktifKullanici.getId(), Tema.koyu);
            }
        });

        btnCikis = new YuvarlakButon("Çıkış yap", Tasarim.KART, Tasarim.KENAR, Tasarim.KIRMIZI);
        ust.add(btnCikis);
        btnCikis.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                cikisYap();
            }
        });
        return ust;
    }

    // Üst bardaki bileşenleri sağdan sola dizer. Yer azalınca kullanıcı adı gizlenir.
    private void ustBariYerlestir() {
        int x = ustBar.getWidth() - 20 - 104;
        btnCikis.setBounds(x, 17, 104, 36);
        x -= TemaAnahtari.EN + 14;
        anahtar.setBounds(x, 20, TemaAnahtari.EN, TemaAnahtari.BOY);
        boolean adGorunsun = ustBar.getWidth() >= 960;
        lblAd.setVisible(adGorunsun);
        lblRol.setVisible(adGorunsun);
        if (adGorunsun) {
            x -= 166;
            lblAd.setBounds(x, 16, 160, 18);
            lblRol.setBounds(x, 34, 160, 18);
        }
        x -= 44;
        avatar.setBounds(x, 17, 36, 36);
        avatar.setToolTipText(lblAd.getText() + " - " + lblRol.getText());

        int baslikX = btnMenu.isVisible() ? 66 : 28;
        btnMenu.setBounds(16, 17, 40, 36);
        lblGrup.setBounds(baslikX, 10, x - baslikX - 12, 16);
        lblBaslik.setBounds(baslikX, 26, x - baslikX - 12, 34);
    }

    // ---------------- Ekran yönetimi ----------------
    // Ekranı açmadan önce yetkiyi tekrar kontrol eder (menüde gizlemek tek başına yeterli değildir)
    public void ekranAc(int no) {
        if (!Veri.aktifKullanici.yetkisiVarMi(no)) {
            Veri.denetimEkle("Yetkisiz erişim denemesi", Veri.EKRANLAR[no]);
            Tasarim.hata(this, "Bu ekrana erişim yetkiniz yok: " + Veri.EKRANLAR[no]);
            return;
        }
        JPanel ekran;
        mesajEkrani = null;
        switch (no) {
            case 1:
                ekran = new GostergeEkrani(this);
                break;
            case 2:
                ekran = new TakvimEkrani(this);
                break;
            case 3:
                ekran = new GorevlerEkrani(this);
                break;
            case 4:
            case 5:
            case 7:
            case 13:
            case 14:
            case 17:
            case 18:
                ekran = new DosyaEkrani(this, no);
                break;
            case 11:
            case 12:
            case 15:
            case 19:
            case 20:
                ekran = new BuroEkrani(this, no);
                break;
            case 16:
                ekran = new RaporEkrani(this);
                break;
            case 10:
                ekran = new MuvekkilEkrani(this);
                break;
            case 21:
                ekran = new YetkiEkrani(this);
                break;
            case 22:
                ekran = new DenetimEkrani();
                break;
            case Veri.YEDEK_EKRANI:
                ekran = new YedekEkrani(this);
                break;
            case Veri.MESAJ_EKRANI:
                mesajEkrani = new MesajlarEkrani(this);
                ekran = mesajEkrani;
                break;
            default:
                return;                                   // Kullanılmayan ekran numarası
        }
        seciliEkran = no;
        // Açılan ekranın başlığı kapalıysa açılır ki menüde nerede olduğu görülsün
        for (int g = 0; g < grupAcik.length; g++) {
            if (Veri.grupEkranlari(g).contains(no)) {
                grupAcik[g] = true;
            }
        }
        lblGrup.setText(Veri.grupAdi(no));
        lblBaslik.setText(Veri.EKRANLAR[no]);
        icerikKaydirma.setViewportView(ekran);
        rozetleriGuncelle();
        if (darPencere) {
            menuyuGoster(false);          // Dar pencerede ekran seçilince menü kapanır
        }
    }

    // Takvimdeki "Güncelle": Görevler ekranını, görev formda açılmış olarak gösterir
    public void goreviGuncelle(Gorev g) {
        ekranAc(3);
        Component ekran = icerikKaydirma.getViewport().getView();
        if (ekran instanceof GorevlerEkrani) {       // Kullanıcının Görevler ekranına yetkisi yoksa ekran açılmamıştır
            validate();
            ((GorevlerEkrani) ekran).guncellemeyeAl(g);
        }
    }

    // Gösterge Paneli'ndeki sayılar: Görevler ekranını, sayının ait olduğu bölüm seçili olarak açar
    public void gorevBolumuAc(String kod) {
        ekranAc(3);
        Component ekran = icerikKaydirma.getViewport().getView();
        if (ekran instanceof GorevlerEkrani) {
            validate();
            ((GorevlerEkrani) ekran).bolumAc(kod);
        }
    }

    // Gösterge Paneli'ndeki mesaj satırı: Mesajlar ekranını o kişinin yazışmasıyla açar
    public void mesajAc(String kisi) {
        ekranAc(Veri.MESAJ_EKRANI);
        if (mesajEkrani != null) {
            mesajEkrani.kisiSec(kisi);
        }
    }

    // Gösterge Paneli'ndeki küçük takvim: Takvim ekranını, tıklanan gün seçili olarak açar
    public void takvimGunuAc(LocalDate gun) {
        ekranAc(2);
        Component ekran = icerikKaydirma.getViewport().getView();
        if (ekran instanceof TakvimEkrani) {
            validate();
            ((TakvimEkrani) ekran).gunAc(gun);
        }
    }

    // Menü rozetlerini günceller (veri değişince ekranlar bunu çağırır)
    public void rozetleriGuncelle() {
        // Okunmamış mesaj sayısı pencere başlığında da yazar; dar pencerede menü düğmesi kırmızı olur
        int okunmamis = Veri.okunmamisMesaj("");
        setTitle((okunmamis > 0 ? "(" + okunmamis + " yeni mesaj) " : "") + "LegalNexusPilot - Hukuk Bürosu Yönetimi");
        btnMenu.renkleriAyarla(okunmamis > 0 ? Tasarim.KIRMIZI_ACIK : Tasarim.KART, Tasarim.KENAR,
                okunmamis > 0 ? Tasarim.KIRMIZI : Tasarim.YAZI);
        menuyuCiz();
    }

    // Yeni mesaj geldiyse rozetleri ve açıksa Mesajlar ekranını yeniler
    void mesajKontrol() {
        boolean degisti = Veri.mesajlariYenile();
        if (mesajEkrani != null) {
            mesajEkrani.zamanliYenile(degisti);
        }
        if (degisti) {
            rozetleriGuncelle();
            int okunmamis = Veri.okunmamisMesaj("");
            if (okunmamis > oncekiOkunmamis) {
                Toolkit.getDefaultToolkit().beep();
            }
            oncekiOkunmamis = okunmamis;
        }
    }

    // Kullanıcının takvimde görünen (aktif veya onay bekleyen) görev sayısı. Kurucu Avukat herkesinkini görür.
    private int aktifGorevSayisi() {
        int sayac = 0;
        for (Gorev g : Veri.tumGorevler()) {
            if (g.takvimdeGorunurMu()
                    && (Veri.aktifKullanici.tamYetkiliMi() || g.getSorumlu().equals(Veri.aktifKullanici.getKullaniciAdi()))) {
                sayac++;
            }
        }
        return sayac;
    }

    // Alarm kontrolü: zamanı gelen alarm varsa sesli uyarı (beep) ve görsel uyarı (mesaj penceresi) verir.
    // Not: Alarm yalnızca program açıkken çalışır.
    private void alarmKontrol() {
        LocalDateTime simdi = LocalDateTime.now();
        for (Gorev a : Veri.tumGorevler()) {
            // Alarm yalnızca kaydın sorumlusuna çalar; başkası açıkken çalıp sorumlusu kaçırmasın
            if (a.getSorumlu().equals(Veri.aktifKullanici.getKullaniciAdi()) && a.alarmCalmaliMi(simdi)) {
                a.setAlarmCaldi(true);       // Önce işaretle ki pencere açıkken tekrar çalmasın
                Veri.goreviKaydet(a);
                Toolkit.getDefaultToolkit().beep();
                Veri.denetimEkle("Alarm çaldı", a.getBaslik());
                String tur = (a instanceof AjandaKaydi) ? ((AjandaKaydi) a).getTur() : "Görev " + a.getIsEmriNo() + ", son tarih";
                Tasarim.uyari(this, "ALARM: " + a.getBaslik() + "\n" + tur + " - "
                        + Veri.tarihYaz(a.getTarih()) + " " + a.getSaat());
            }
        }
    }

    // Çıkış: onay alınır, giriş ekranına dönülür
    private void cikisYap() {
        if (!Tasarim.onay(this, "Oturumu kapatmak istiyor musunuz?")) {
            return;
        }
        Veri.denetimEkle("Çıkış", "");
        girisEkraninaDon();
    }

    // Oturumu bitirip giriş ekranını açar (çıkışta ve yedek geri yüklenince)
    public void girisEkraninaDon() {
        yedekZamanlayici.stop();
        alarmZamanlayici.stop();
        mesajZamanlayici.stop();
        Veri.aktifKullanici = null;
        dispose();
        new GirisPenceresi().setVisible(true);
    }
}
