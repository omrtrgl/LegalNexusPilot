import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

// MesajlarEkrani: Kullanıcıların birbirine yazdığı mesajlar.
// Solda kişiler (en son yazışılan üstte), sağda seçili kişiyle yazışma ve mesaj kutusu vardır.
// "Toplu Mesaj" aynı metni seçilen birden çok kişiye ayrı ayrı gönderir.
// Mesajlar mesajlar.dat dosyasındadır; yalnızca aynı veri klasörünü kullanan pencereler arasında iletilir.
public class MesajlarEkrani extends EsnekEkran {
    private static final int KISI_GENISLIK = 320;
    private static final int KISI_BOYU = 66;
    private static final int EN_AZ_YUKSEKLIK = 430;
    private static final Color BENIM_RENGIM = Tasarim.renk("DAE8FD", "26426E");     // Kendi yazdığım mesajın zemini
    private static final String KISI_YOK = "Yazışmak için soldan bir kişi seçin.";

    private AnaPencere ana;
    private String secili = "";                // Yazışması açık olan kişinin kullanıcı adı
    private HashMap<String, String> taslaklar = new HashMap<>();   // Kişi değişince yarım kalan yazı kaybolmasın, yanlış kişiye de gitmesin

    private YuvarlakPanel kisiKart;
    private JPanel kisiPaneli;
    private JScrollPane kisiKaydirma;
    private YuvarlakButon btnToplu;
    private YuvarlakPanel sohbetKart;
    private JLabel lblKisi;
    private JLabel lblKisiBilgi;
    private JPanel mesajPaneli;
    private JScrollPane mesajKaydirma;
    private JTextArea txtMesaj;
    private JScrollPane yaziKaydirma;
    private JLabel lblIpucu;
    private YuvarlakButon btnGonder;

    public MesajlarEkrani(AnaPencere ana) {
        this.ana = ana;

        // ---- Sol: kişiler ----
        kisiKart = Tasarim.kart(0, 0, KISI_GENISLIK, 500);
        JLabel lblKisiler = Tasarim.etiket("Kişiler", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblKisiler.setBounds(20, 14, 110, 34);
        kisiKart.add(lblKisiler);
        btnToplu = Tasarim.buton("Toplu Mesaj", false);
        btnToplu.setFont(Tasarim.KUCUK_KALIN);
        btnToplu.setToolTipText("Aynı mesajı birden çok kişiye veya herkese gönderir");
        btnToplu.setBounds(KISI_GENISLIK - 136, 14, 116, 34);
        kisiKart.add(btnToplu);
        btnToplu.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                topluMesajPenceresi();
            }
        });
        kisiPaneli = new JPanel(null);
        kisiPaneli.setBackground(Tasarim.KART);
        kisiKaydirma = kaydirmaYap(kisiPaneli);
        kisiKart.add(kisiKaydirma);
        add(kisiKart);

        // ---- Sağ: yazışma ----
        sohbetKart = Tasarim.kart(0, 0, 600, 500);
        lblKisi = Tasarim.etiket("", Tasarim.KART_BASLIK, Tasarim.YAZI);
        sohbetKart.add(lblKisi);
        lblKisiBilgi = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        sohbetKart.add(lblKisiBilgi);
        mesajPaneli = new JPanel(null);
        mesajPaneli.setBackground(Tasarim.GUN_ARKA);
        mesajKaydirma = kaydirmaYap(mesajPaneli);
        mesajKaydirma.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Tasarim.KENAR));
        mesajKaydirma.getViewport().setBackground(Tasarim.GUN_ARKA);
        sohbetKart.add(mesajKaydirma);

        txtMesaj = Tasarim.metinAlani("Mesajınızı yazın...");
        yaziKaydirma = Tasarim.kaydir(txtMesaj);
        sohbetKart.add(yaziKaydirma);
        // Enter gönderir, Shift+Enter alt satıra geçer
        ActionListener gonderIslemi = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                gonder();
            }
        };
        txtMesaj.registerKeyboardAction(gonderIslemi, KeyStroke.getKeyStroke("ENTER"), WHEN_FOCUSED);
        txtMesaj.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "insert-break");
        btnGonder = Tasarim.buton("Gönder", true);
        btnGonder.addActionListener(gonderIslemi);
        sohbetKart.add(btnGonder);
        lblIpucu = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        sohbetKart.add(lblIpucu);
        add(sohbetKart);

        sohbetAlaniniAyarla();
        yerlestir();
    }

    private JScrollPane kaydirmaYap(JPanel icerik) {
        JScrollPane kaydirma = new JScrollPane(icerik);
        kaydirma.setBorder(null);
        kaydirma.getViewport().setBackground(Tasarim.KART);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kaydirma.getVerticalScrollBar().setUnitIncrement(20);
        return kaydirma;
    }

    // Kişiler solda sabit genişlikte durur, yazışma kalan yeri doldurur
    protected void yerlestir() {
        int boy = Math.max(getHeight(), EN_AZ_YUKSEKLIK) - 40;
        kisiKart.setBounds(DIS_BOSLUK, 20, KISI_GENISLIK, boy);
        kisiKaydirma.setBounds(8, 60, KISI_GENISLIK - 16, boy - 76);
        int x = DIS_BOSLUK + KISI_GENISLIK + ARA;
        int gen = genislik() - x - DIS_BOSLUK;
        sohbetKart.setBounds(x, 20, gen, boy);
        lblKisi.setBounds(20, 12, gen - 40, 24);
        lblKisiBilgi.setBounds(20, 36, gen - 40, 18);
        mesajKaydirma.setBounds(8, 62, gen - 16, boy - 62 - 122);
        yaziKaydirma.setBounds(20, boy - 110, gen - 40 - 122, 66);
        btnGonder.setBounds(gen - 130, boy - 110, 110, 66);
        lblIpucu.setBounds(20, boy - 38, gen - 40, 18);
        yukseklikAyarla(EN_AZ_YUKSEKLIK);
        kisileriCiz();
        mesajlariCiz(true);
    }

    // Ana penceredeki zamanlayıcı çağırır. Yazılmakta olan mesaja dokunmaz, yalnızca listeleri yeniler.
    void zamanliYenile(boolean yeniMesajVar) {
        boolean okunacak = !secili.isEmpty() && Veri.okunmamisMesaj(secili) > 0 && pencereOndeMi();
        if (okunacak) {
            Veri.mesajlariOkunduYap(secili);      // Kullanıcı bu yazışmaya bakıyor
            ana.rozetleriGuncelle();
        }
        if (yeniMesajVar || okunacak) {
            kisileriCiz();
            mesajlariCiz(false);
        }
    }

    // Program başka pencerelerin arkasındaysa gelen mesaj "okundu" sayılmaz
    private boolean pencereOndeMi() {
        Window w = Tasarim.pencere(this);
        return w != null && w.isActive();
    }

    // ---------------- Kişi listesi ----------------
    private void kisileriCiz() {
        kisiPaneli.removeAll();
        int gen = KISI_GENISLIK - 16 - 18;        // Kaydırma çubuğunun yeri düşülür
        int y = 0;
        for (String kisi : Veri.sohbetKisileri()) {
            kisiPaneli.add(kisiSatiri(kisi, y, gen));
            y += KISI_BOYU + 10;
        }
        if (y == 0) {
            JLabel bos = Tasarim.etiket("<html>Yazışılacak başka aktif kullanıcı yok. Kullanıcılar \"Yetkiler ve Erişim\" ekranından eklenir.</html>",
                    Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
            bos.setBounds(12, 4, gen - 20, 54);
            kisiPaneli.add(bos);
            y = 60;
        }
        kisiPaneli.setPreferredSize(new Dimension(gen, y));
        kisiPaneli.revalidate();
        kisiPaneli.repaint();
    }

    // Tek kişinin kutusu: solda baş harfleri, yanında adı, son mesajın başı, zamanı ve okunmamış mesaj sayısı.
    // Seçili kişinin kutusu mavi çerçevelidir.
    private YuvarlakButon kisiSatiri(final String kisi, int y, int gen) {
        boolean seciliMi = kisi.equals(secili);
        YuvarlakButon satir = new YuvarlakButon("", seciliMi ? Tasarim.SECILI_ARKA : Tasarim.KART,
                seciliMi ? Tasarim.MAVI_YAZI : Tasarim.KENAR, Tasarim.YAZI);
        satir.setLayout(null);
        satir.setBounds(2, y, gen, KISI_BOYU);

        ArrayList<Mesaj> sohbet = Veri.sohbet(kisi);
        String onizleme = "Henüz yazışma yok";
        String zaman = "";
        if (!sohbet.isEmpty()) {
            Mesaj son = sohbet.get(sohbet.size() - 1);
            onizleme = (son.getGonderen().equals(kisi) ? "" : "Siz: ") + son.getMetin().replace('\n', ' ');
            zaman = son.gun().equals(LocalDate.now().toString()) ? son.saat() : Veri.tarihYaz(son.gun());
        }
        int okunmamis = Veri.okunmamisMesaj(kisi);

        YuvarlakPanel harfKutusu = new YuvarlakPanel(seciliMi ? Tasarim.ANA_MAVI : Tasarim.SECILI_ARKA, null, 12, false);
        harfKutusu.setBounds(12, 13, 40, 40);
        Kullanici k = Veri.kullaniciBul(kisi);
        JLabel lblHarf = Tasarim.etiket(k == null ? "?" : k.basHarfler(), Tasarim.KALIN, seciliMi ? Color.WHITE : Tasarim.MAVI_YAZI);
        lblHarf.setHorizontalAlignment(SwingConstants.CENTER);
        lblHarf.setBounds(0, 0, 39, 39);
        harfKutusu.add(lblHarf);
        satir.add(harfKutusu);

        JLabel lblZaman = Tasarim.etiket(zaman, Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        int zamanEni = lblZaman.getPreferredSize().width;          // Ada kalan yer, yazılan zamana göre değişir
        JLabel lblAd = Tasarim.etiket(Veri.kisiAdi(kisi), Tasarim.KALIN, Tasarim.YAZI);
        lblAd.setBounds(62, 12, gen - 62 - zamanEni - 18, 20);
        satir.add(lblAd);
        lblZaman.setHorizontalAlignment(SwingConstants.RIGHT);
        lblZaman.setBounds(gen - 12 - zamanEni, 13, zamanEni, 18);
        satir.add(lblZaman);
        // Düz metin: mesajda "<html>" yazsa bile biçimlendirme olarak yorumlanmasın
        JLabel lblOnizleme = new JLabel();
        lblOnizleme.putClientProperty("html.disable", Boolean.TRUE);
        lblOnizleme.setText(onizleme.length() > 80 ? onizleme.substring(0, 80) : onizleme);
        lblOnizleme.setFont(okunmamis > 0 ? Tasarim.KUCUK_KALIN : Tasarim.KUCUK);
        lblOnizleme.setForeground(Tasarim.SOLUK_YAZI);
        lblOnizleme.setBounds(62, 35, gen - 62 - (okunmamis > 0 ? 50 : 12), 18);
        satir.add(lblOnizleme);
        if (okunmamis > 0) {
            YuvarlakPanel rozet = Tasarim.rozet("" + okunmamis, Tasarim.KIRMIZI_DOLGU, Color.WHITE);
            rozet.setLocation(gen - 12 - rozet.getWidth(), 34);
            satir.add(rozet);
        }
        satir.getAccessibleContext().setAccessibleName(Veri.kisiAdi(kisi) + ", " + okunmamis + " okunmamış mesaj");
        satir.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kisiSec(kisi);
            }
        });
        return satir;
    }

    // Kişiye tıklanınca yazışmasını açar ve gelen mesajları okundu yapar
    void kisiSec(String kisi) {
        taslaklar.put(secili, txtMesaj.getText());
        secili = kisi;
        txtMesaj.setText(taslaklar.containsKey(kisi) ? taslaklar.get(kisi) : "");
        Veri.mesajlariOkunduYap(kisi);
        sohbetAlaniniAyarla();
        kisileriCiz();
        mesajlariCiz(true);
        ana.rozetleriGuncelle();
        txtMesaj.requestFocus();
    }

    // Başlığı ve mesaj kutusunu seçili kişiye göre ayarlar
    private void sohbetAlaniniAyarla() {
        Kullanici k = Veri.kullaniciBul(secili);
        boolean yazilabilir = k != null && k.isAktif();
        lblKisi.setText(secili.isEmpty() ? "Mesajlar" : Veri.kisiAdi(secili));
        if (secili.isEmpty()) {
            lblKisiBilgi.setText(KISI_YOK);
        } else {
            lblKisiBilgi.setText(k == null ? "Hesap silinmiş" : k.getRol() + (k.isAktif() ? "" : " (hesap pasif)"));
        }
        txtMesaj.setEnabled(yazilabilir);
        btnGonder.setEnabled(yazilabilir);
        lblIpucu.setText(secili.isEmpty() || yazilabilir ? "Enter: gönder   |   Shift+Enter: alt satır"
                : "Bu kişiye yeni mesaj gönderilemez; eski yazışmayı okuyabilirsiniz.");
    }

    // ---------------- Yazışma ----------------

    // Seçili kişiyle olan mesajları balon biçiminde çizer. enAlta: en yeni mesaja kaydırılsın mı?
    private void mesajlariCiz(boolean enAlta) {
        // Kullanıcı eski mesajları okuyorsa yeni mesaj gelince yeri değişmesin; en alttaysa en altta kalsın
        javax.swing.JScrollBar cubuk = mesajKaydirma.getVerticalScrollBar();
        final boolean altaKaydir = enAlta || cubuk.getValue() + cubuk.getVisibleAmount() >= cubuk.getMaximum() - 40;

        mesajPaneli.removeAll();
        int gen = mesajKaydirma.getWidth() - 20;
        int y = 12;
        String gun = "";
        ArrayList<Mesaj> sohbet = Veri.sohbet(secili);
        for (Mesaj m : sohbet) {
            if (!m.gun().equals(gun)) {           // Her günün başında ortada tarih yazar
                gun = m.gun();
                JLabel lblGun = Tasarim.etiket(gun.equals(LocalDate.now().toString()) ? "Bugün" : Veri.tarihYaz(gun),
                        Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
                lblGun.setHorizontalAlignment(SwingConstants.CENTER);
                lblGun.setBounds(0, y, gen, 20);
                mesajPaneli.add(lblGun);
                y += 28;
            }
            YuvarlakPanel balon = balon(m, gen * 70 / 100);
            boolean benim = !m.getGonderen().equals(secili);
            balon.setLocation(benim ? gen - 8 - balon.getWidth() : 12, y);
            mesajPaneli.add(balon);
            y += balon.getHeight() + 8;
        }
        if (sohbet.isEmpty()) {
            JLabel bos = Tasarim.etiket(secili.isEmpty() ? KISI_YOK : "Henüz mesaj yok. İlk mesajı aşağıdan yazın.",
                    Tasarim.YAZI_TIPI, Tasarim.SOLUK_YAZI);
            bos.setHorizontalAlignment(SwingConstants.CENTER);
            bos.setBounds(0, 40, gen, 24);
            mesajPaneli.add(bos);
            y = 80;
        }
        mesajPaneli.setPreferredSize(new Dimension(gen, y + 4));
        mesajPaneli.revalidate();
        mesajPaneli.repaint();
        if (altaKaydir) {
            SwingUtilities.invokeLater(new Runnable() {      // Yeni yükseklik hesaplandıktan sonra kaydırılır
                public void run() {
                    mesajKaydirma.getVerticalScrollBar().setValue(mesajKaydirma.getVerticalScrollBar().getMaximum());
                }
            });
        }
    }

    // Tek mesaj balonu: metin (seçilip kopyalanabilir) ve altında saat, okundu bilgisi
    private YuvarlakPanel balon(Mesaj m, int enCok) {
        boolean benim = !m.getGonderen().equals(secili);
        JTextArea txt = new JTextArea(m.getMetin());
        txt.setFont(Tasarim.YAZI_TIPI);
        txt.setForeground(Tasarim.YAZI);
        txt.setOpaque(false);
        txt.setEditable(false);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);

        String bilgi = m.saat() + (m.isToplu() ? "  |  Toplu mesaj" : "");
        if (benim) {
            bilgi += m.isOkundu() ? "  |  Okundu" : "  |  Gönderildi";
        }
        JLabel lblBilgi = Tasarim.etiket(bilgi, Tasarim.KUCUK, Tasarim.SOLUK_YAZI);

        // Genişlik: en uzun satır kadar, ama en çok "enCok"
        FontMetrics olcu = txt.getFontMetrics(txt.getFont());
        int genislik = lblBilgi.getPreferredSize().width;
        for (String satir : m.getMetin().split("\n")) {
            genislik = Math.max(genislik, olcu.stringWidth(satir) + 6);
        }
        genislik = Math.min(genislik, enCok - 24);
        txt.setSize(genislik, 10);                 // Satırlar bu genişlikte bölünür, yükseklik buna göre hesaplanır
        int boy = txt.getPreferredSize().height;

        YuvarlakPanel balon = new YuvarlakPanel(benim ? BENIM_RENGIM : Tasarim.KART, benim ? null : Tasarim.KENAR, 14, false);
        balon.setSize(genislik + 24, boy + 34);
        txt.setBounds(12, 8, genislik, boy);
        balon.add(txt);
        lblBilgi.setBounds(12, boy + 10, genislik, 16);
        balon.add(lblBilgi);
        return balon;
    }

    private void gonder() {
        if (!btnGonder.isEnabled() || txtMesaj.getText().trim().isEmpty()) {
            return;                                // Boş mesaj gönderilmez
        }
        ArrayList<String> alici = new ArrayList<>();
        alici.add(secili);
        String hata = Veri.mesajGonder(alici, txtMesaj.getText(), false);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        txtMesaj.setText("");
        taslaklar.remove(secili);
        kisileriCiz();
        mesajlariCiz(true);
        txtMesaj.requestFocus();
    }

    // ---------------- Toplu mesaj ----------------

    // Alıcıların işaretlendiği ve metnin yazıldığı pencere. Hata olursa yazılanlar kaybolmadan yeniden açılır.
    private void topluMesajPenceresi() {
        ArrayList<String> kisiler = Veri.mesajAlicilari();
        if (kisiler.isEmpty()) {
            Tasarim.bilgi(this, "Mesaj gönderilebilecek başka aktif kullanıcı yok.");
            return;
        }
        final JCheckBox chkHerkes = new JCheckBox("Herkes (" + kisiler.size() + " kişi)");
        chkHerkes.setFont(Tasarim.KALIN);
        JPanel kutuPaneli = new JPanel(new GridLayout(0, 1, 0, 2));
        kutuPaneli.setBackground(Tasarim.KART);
        final JCheckBox[] kutular = new JCheckBox[kisiler.size()];
        for (int i = 0; i < kutular.length; i++) {
            kutular[i] = new JCheckBox(Veri.kisiAdi(kisiler.get(i)) + " (" + Veri.kullaniciBul(kisiler.get(i)).getRol() + ")");
            kutular[i].setFont(Tasarim.YAZI_TIPI);
            kutular[i].setOpaque(false);
            kutuPaneli.add(kutular[i]);
            kutular[i].addActionListener(new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    boolean hepsi = true;          // Biri kaldırılınca "Herkes" işareti de kalkar
                    for (JCheckBox kutu : kutular) {
                        hepsi = hepsi && kutu.isSelected();
                    }
                    chkHerkes.setSelected(hepsi);
                }
            });
        }
        chkHerkes.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                for (JCheckBox kutu : kutular) {
                    kutu.setSelected(chkHerkes.isSelected());
                }
            }
        });

        JPanel ust = new JPanel(new BorderLayout(0, 4));
        ust.add(chkHerkes, BorderLayout.NORTH);
        JPanel hizali = new JPanel(new BorderLayout());       // Az kişi varken kutular aşağı yayılmasın
        hizali.setBackground(Tasarim.KART);
        hizali.add(kutuPaneli, BorderLayout.NORTH);
        JScrollPane k1 = Tasarim.kaydir(hizali);
        k1.setPreferredSize(new Dimension(420, 150));
        ust.add(k1, BorderLayout.CENTER);
        JTextArea txt = Tasarim.metinAlani("Mesajınızı yazın...");
        JScrollPane k2 = Tasarim.kaydir(txt);
        k2.setPreferredSize(new Dimension(420, 130));
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.add(ust, BorderLayout.NORTH);
        panel.add(k2, BorderLayout.CENTER);
        panel.add(Tasarim.etiket("Her kişiye ayrı gider; alıcılar birbirini görmez.", Tasarim.KUCUK, Tasarim.SOLUK_YAZI), BorderLayout.SOUTH);

        Object[] secenekler = { "Gönder", "Vazgeç" };
        while (true) {
            int cevap = JOptionPane.showOptionDialog(Tasarim.pencere(this), panel, "Toplu Mesaj", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, secenekler, secenekler[0]);
            if (cevap != 0) {
                return;
            }
            ArrayList<String> alicilar = new ArrayList<>();
            for (int i = 0; i < kutular.length; i++) {
                if (kutular[i].isSelected()) {
                    alicilar.add(kisiler.get(i));
                }
            }
            String hata = Veri.mesajGonder(alicilar, txt.getText(), true);
            if (hata.isEmpty()) {
                kisileriCiz();
                mesajlariCiz(true);
                Tasarim.bilgi(this, "Mesaj " + alicilar.size() + " kişiye gönderildi.");
                return;
            }
            Tasarim.uyari(this, hata);
        }
    }
}
