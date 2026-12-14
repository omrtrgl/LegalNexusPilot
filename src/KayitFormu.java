import javax.swing.AbstractAction;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.ArrayList;

// KayitFormu: "Yeni" ve "Düzenle" butonlarıyla açılan kayıt penceresi. Alanları Alanlar sınıfındaki listeden okur ve
// türüne göre metin kutusu, tarih, tutar veya seçim kutusu oluşturur. Böylece her ekran için ayrı form yazılmaz.
// Hesap gerektiren modüllerde (icra, makbuz...) altta, yazdıkça yenilenen bir hesap özeti bulunur.
public class KayitFormu extends JPanel {
    private static final int SUTUN = 3;               // Bir satırdaki alan sayısı
    private static final int SATIR = 62;              // Etiket + kutu + boşluk

    // Yalnızca belirli bir seçimde kullanılan alanlar: { alan, bağlı olduğu seçim kutusu, seçimin başlangıcı }
    private static final String[][] BAGLI_ALANLAR = {
        { "Takip Öncesi Sabit Oran (%)", "Takip Öncesi Faiz", "Sabit" },
        { "İşlemiş Faiz Tutarı", "Takip Öncesi Faiz", "Elle" },
        { "Takip Sonrası Sabit Oran (%)", "Takip Sonrası Faiz", "Sabit" },
        { "Vekâlet Ücreti Tutarı", "Vekâlet Ücreti", "Elle" },
        { "Yakınlık", "İzin Türü", "Ölüm" } };

    private String[][] alanlar;
    private DosyaKaydi kayit;                         // Üzerinde çalışılan kopya; "Kaydet" denince doldurulur
    private ArrayList<JLabel> etiketler = new ArrayList<>();
    private ArrayList<JComponent> kutular = new ArrayList<>();     // Alanlarla aynı sırada (bölüm başlığında null)
    private JPanel alanPaneli = new JPanel(null);
    private JScrollPane kaydirma;
    private YuvarlakPanel ozetKart = new YuvarlakPanel(Tasarim.GUN_ARKA, Tasarim.KENAR, 12, false);
    private ArrayList<JLabel> ozetEtiketleri = new ArrayList<>();
    private YuvarlakButon btnKaydet = Tasarim.buton("Kaydet", true);
    private YuvarlakButon btnVazgec = Tasarim.buton("Vazgeç", false);
    private JLabel lblBilgi = Tasarim.etiket("* işaretli alanlar zorunludur", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
    private DosyaKaydi ilkHali;                       // Form açıldığındaki değerler; "değişiklik var mı?" sorusu için
    private boolean kaydedildi = false;
    private boolean kilitli;                          // Kapanan dosyanın kaydı: yalnızca bakılır, değiştirilemez
    private boolean dolduruluyor = true;
    private HesapPaneli hesapPaneli;                  // Yalnızca Dosya Muhasebesi'nde: seçilen dosyanın kapak hesabı; diğerlerinde null
    private JScrollPane hesapKaydirma;
    private YuvarlakButon btnTamami = Tasarim.buton("Tamamını Öde", true);
    private YuvarlakButon btnKismi = Tasarim.buton("Kısmi Ödeme Gir", false);
    private String bordroAnahtari = "";               // Son doldurulan personel ve ay; değişince bordro yeniden doldurulur

    public KayitFormu(String[][] alanlar, DosyaKaydi kayit) {
        this.alanlar = alanlar;
        this.kayit = kayit;
        setLayout(null);
        setBackground(Tasarim.KART);
        alanPaneli.setBackground(Tasarim.KART);

        DocumentListener yazildi = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { ozetiYenile(); }
            public void removeUpdate(DocumentEvent e) { ozetiYenile(); }
            public void changedUpdate(DocumentEvent e) { ozetiYenile(); }
        };
        ActionListener secildi = new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                ozetiYenile();
            }
        };

        for (String[] alan : alanlar) {
            String ad = alan[0];
            String tur = alan[1];
            // İşe giriş tarihi çalışan için zorunludur, işveren olan Kurucu Avukat için değildir
            boolean zorunlu = tur.endsWith("*") || (ad.equals("İşe Giriş Tarihi") && !PersonelKurallari.kurucuMu(kayit));
            if (tur.equals("bolum")) {
                JLabel lbl = Tasarim.etiket(ad, Tasarim.KART_BASLIK, Tasarim.YAZI);
                etiketler.add(lbl);
                kutular.add(null);
                alanPaneli.add(lbl);
                continue;
            }
            JLabel lbl = Tasarim.etiket(ad + (zorunlu ? " *" : ""), Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
            lbl.setToolTipText(alan[2].isEmpty() ? null : alan[2]);
            JComponent kutu;
            if (tur.equals("belge")) {
                kutu = new BelgeKutusu(ad, alan[3], lbl, kayit.oku(ad));
            } else {
                kutu = tur.equals("sorgu") ? new DosyaSorgu(kayit.oku(ad), secildi) : kutuOlustur(alan, kayit.oku(ad));
            }
            lbl.setLabelFor(kutu);
            kutu.getAccessibleContext().setAccessibleName(ad);
            etiketler.add(lbl);
            kutular.add(kutu);
            alanPaneli.add(lbl);
            if (kutu instanceof JComboBox) {
                ((JComboBox<?>) kutu).addActionListener(secildi);
                alanPaneli.add(kutu);
            } else if (kutu instanceof BelgeKutusu || kutu instanceof DosyaSorgu) {
                alanPaneli.add(kutu);
            } else {
                ((JTextComponent) kutu).getDocument().addDocumentListener(yazildi);
                // Çok satırlı alan kaydırma paneliyle birlikte eklenir
                alanPaneli.add(kutu instanceof JTextArea ? Tasarim.kaydir(kutu) : kutu);
            }
        }
        kaydirma = new JScrollPane(alanPaneli);
        kaydirma.setBorder(null);
        kaydirma.getVerticalScrollBar().setUnitIncrement(18);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(kaydirma);
        if (kayit.getModulNo() == 13) {
            odemeBolumu();
        }
        add(ozetKart);
        add(lblBilgi);
        add(btnVazgec);
        add(btnKaydet);
        btnKaydet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kaydet();
            }
        });
        btnVazgec.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                vazgec();
            }
        });
        kilitli = kayit.getId() != 0 && TahsilatKurallari.kapaliDosya(kayit) != null;
        if (kilitli) {
            boolean dosyaMi = kayit.getModulNo() == 4 || kayit.getModulNo() == 5;
            btnKaydet.setText("Yeniden Aç");
            btnKaydet.setVisible(dosyaMi && Veri.aktifKullanici.avukatMi());
            btnVazgec.setText("Kapat");
            lblBilgi.setText("Dosya kapandı, işlem yapılamaz");
        }
        dolduruluyor = false;
        ilkHali = kayit.kopya();
        kaydaAktar(ilkHali, false);
        bordroAnahtari = bordroAnahtari(ilkHali);
        ozetiYenile();
    }

    // Dosya Muhasebesi: yanda kapak hesabı, "Tutar"ın üstünde ödeme butonları (yalnızca yeni kayıtta)
    private void odemeBolumu() {
        hesapPaneli = new HesapPaneli();
        hesapKaydirma = Tasarim.kaydir(hesapPaneli);
        hesapKaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        hesapKaydirma.getViewport().setBackground(Tasarim.GUN_ARKA);
        add(hesapKaydirma);
        if (kayit.getId() != 0) {
            return;
        }
        btnTamami.setToolTipText("Seçili icra dosyasının kalan borcunun tamamını tahsil edildi yazar ve dosyayı kapatır");
        btnKismi.setToolTipText("Ödenen tutarı sorar ve borçtan düşer; borç biterse dosya kapanır, fazlası iade yazılır");
        alanPaneli.add(btnTamami);
        alanPaneli.add(btnKismi);
        btnTamami.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                odemeYap(true);
            }
        });
        btnKismi.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                odemeYap(false);
            }
        });
    }

    // Ödeme butonları: tutarı belirler, formu "Borçludan tahsilat" olarak doldurur ve kaydeder
    private void odemeYap(boolean tamami) {
        DosyaKaydi deneme = kayit.kopya();
        kaydaAktar(deneme, false);
        DosyaKaydi dosya = TahsilatKurallari.icraDosyasi(deneme);
        if (dosya == null) {
            Tasarim.uyari(this, "Önce yukarıdaki listeden icra dosyasını seçin.");
            return;
        }
        if (deneme.tarih("Tarih") == null) {
            Tasarim.uyari(this, "Ödeme tarihini gg.aa.yyyy biçiminde yazın.");
            return;
        }
        double borc = TahsilatKurallari.kapatmaTutari(dosya, deneme);
        if (borc <= 0) {
            Tasarim.uyari(this, "Bu dosyada ödenecek borç kalmamış.");
            return;
        }
        double tutar = borc;
        if (!tamami) {
            tutar = OdemePenceresi.ac(this, dosya, borc);
        } else if (!Tasarim.onay(this, DosyaKurallari.dosyaAdi(dosya) + "\n\nKalan borcun tamamı (" + Veri.para(borc)
                + ") tahsil edildi yazılacak ve dosya kapanacak. Onaylıyor musunuz?")) {
            return;
        }
        if (tutar <= 0) {
            return;                                              // Tutar ekranında vazgeçildi
        }
        deneme.yaz("İşlem Türü", TahsilatKurallari.TAHSILAT);
        kutuyaYaz("İşlem Türü", deneme);
        ((JTextComponent) kutu("Tutar")).setText(Veri.para(tutar).replace(" TL", ""));
        if (deneme.oku("Kalem").isEmpty()) {
            ((JTextComponent) kutu("Kalem")).setText(tutar < borc ? "Kısmi ödeme" : "Dosya borcunun tamamı");
        }
        kaydet();
    }

    // Alanın türüne göre kutu oluşturur ve kayıttaki değeri yazar
    private JComponent kutuOlustur(String[] alan, String deger) {
        String tur = alan[1].replace("*", "");
        if (tur.equals("secim")) {
            String[] secenekler = alan[3].split("\\|");
            if (deger.isEmpty() && !secenekler[0].isEmpty() && Veri.dosyaBul("#" + kayit.getId()) != null) {
                // Kayıtlı dosyada bu bilgi boş: ilk seçenek kullanıcı fark etmeden yazılmasın diye boş seçenek gösterilir
                String[] degerler = ("|" + alan[3]).split("\\|");
                String[] yazilar = ("(seçilmedi)|" + alan[3]).split("\\|");
                return secimKutusu(degerler, yazilar, deger, alan[2]);
            }
            return secimKutusu(secenekler, secenekler, deger, alan[2]);
        }
        if (tur.equals("kisi")) {
            String[] degerler = new String[Veri.kullanicilar.size()];
            String[] yazilar = new String[degerler.length];
            for (int i = 0; i < degerler.length; i++) {
                degerler[i] = Veri.kullanicilar.get(i).getKullaniciAdi();
                yazilar[i] = Veri.kullanicilar.get(i).getAdSoyad();
            }
            return secimKutusu(degerler, yazilar, deger.isEmpty() ? Veri.aktifKullanici.getKullaniciAdi() : deger, alan[2]);
        }
        if (tur.equals("muvekkil") || tur.equals("dosya") || tur.equals("personel")) {
            // İlk seçenek boştur; değer olarak kaydın numarası ("#12") saklanır, ad değişse bile bağ kopmaz
            ArrayList<String> degerler = new ArrayList<>();
            ArrayList<String> yazilar = new ArrayList<>();
            degerler.add("");
            yazilar.add("(seçilmedi)");
            if (tur.equals("muvekkil")) {
                for (Muvekkil m : Veri.muvekkiller) {
                    degerler.add("#" + m.getId());
                    yazilar.add(m.getAdSoyad());
                }
            } else if (tur.equals("personel")) {
                for (DosyaKaydi p : Veri.modulKayitlari(11)) {
                    if (!PersonelKurallari.kurucuMu(p)) {          // İşverenin bordrosu ve izni olmaz
                        degerler.add("#" + p.getId());
                        yazilar.add(p.oku("Ad Soyad"));
                    }
                }
            } else {
                for (DosyaKaydi d : Veri.dosyalar) {
                    // alan[3]: yalnızca bu modülün dosyaları ("4" = icra); boşsa icra ve dava
                    boolean uygun = alan[3].isEmpty() ? (d.getModulNo() == 4 || d.getModulNo() == 5) : alan[3].equals("" + d.getModulNo());
                    // Kapanan dosya haciz, talep ve mazeret için seçilemez (kaydın kendi dosyası listede kalır)
                    if (kayit.getModulNo() != 14 && kayit.getModulNo() != 19 && TahsilatKurallari.kapaliMi(d) && !deger.equals("#" + d.getId())) {
                        uygun = false;
                    }
                    if (uygun) {
                        degerler.add("#" + d.getId());
                        yazilar.add(DosyaKurallari.dosyaAdi(d));
                    }
                }
            }
            return secimKutusu(degerler.toArray(new String[0]), yazilar.toArray(new String[0]), deger, alan[2]);
        }
        JTextComponent kutu;
        if (tur.equals("uzun")) {
            kutu = Tasarim.metinAlani();
            kutu.setText(deger);
        } else {
            kutu = Tasarim.metinKutusu(tur.equals("tarih") ? "gg.aa.yyyy" : (tur.equals("para") ? "0,00" : alan[2]));
            if (tur.equals("tarih") && !deger.isEmpty()) {
                kutu.setText(Veri.tarihYaz(deger));
            } else if (tur.equals("para") && !deger.isEmpty()) {
                kutu.setText(Veri.para(kayit.sayi(alan[0])).replace(" TL", ""));
            } else if (tur.equals("oran")) {
                kutu.setText(deger.replace(".", ","));
            } else {
                kutu.setText(deger);
            }
        }
        if (tur.equals("sabit")) {
            kutu.setEditable(false);                  // Bilgi başka ekrandan gelir, burada yalnızca okunur
            kutu.setFocusable(false);
        }
        if (!alan[2].isEmpty()) {
            kutu.setToolTipText(alan[2]);
        }
        return kutu;
    }

    // Seçim kutusu: ekranda "yazilar" görünür, kayda aynı sıradaki "degerler" yazılır
    private JComponent secimKutusu(String[] degerler, String[] yazilar, String deger, String ipucu) {
        JComboBox<String> cmb = Tasarim.secimKutusu(yazilar);
        cmb.putClientProperty("degerler", degerler);
        boolean bulundu = deger.isEmpty();
        for (int i = 0; i < degerler.length; i++) {
            if (degerler[i].equals(deger)) {
                cmb.setSelectedIndex(i);
                bulundu = true;
            }
        }
        if (!bulundu) {
            // Kayıttaki değer artık listede yok (örnek: silinen kullanıcı). Sessizce başka seçeneğe dönmesin diye eklenir.
            String[] yeniDegerler = new String[degerler.length + 1];
            System.arraycopy(degerler, 0, yeniDegerler, 0, degerler.length);
            yeniDegerler[degerler.length] = deger;
            cmb.putClientProperty("degerler", yeniDegerler);
            cmb.addItem(deger.startsWith("#") ? "(silinmiş kayıt)" : deger);
            cmb.setSelectedIndex(degerler.length);
        }
        cmb.setMaximumRowCount(14);
        cmb.setToolTipText(ipucu.isEmpty() ? null : ipucu);
        return cmb;
    }

    // Alanın kutusu (testler ve özel kurallar için ada göre bulunur)
    public JComponent kutu(String ad) {
        for (int i = 0; i < alanlar.length; i++) {
            if (alanlar[i][0].equals(ad)) {
                return kutular.get(i);
            }
        }
        return null;
    }

    // Kutudaki yazıyı kayda yazılacak biçime çevirir. Yazı hatalıysa açıklamalı hata fırlatır.
    private String degerOku(int sira) throws Exception {
        String ad = alanlar[sira][0];
        String tur = alanlar[sira][1];
        JComponent kutu = kutular.get(sira);
        if (kutu instanceof BelgeKutusu) {
            return ((BelgeKutusu) kutu).getYol();
        }
        if (kutu instanceof DosyaSorgu) {
            return ((DosyaSorgu) kutu).getDeger();
        }
        if (kutu instanceof JComboBox) {
            String[] degerler = (String[]) kutu.getClientProperty("degerler");
            int secili = ((JComboBox<?>) kutu).getSelectedIndex();
            String deger = secili < 0 ? "" : degerler[secili];
            if (tur.endsWith("*") && deger.isEmpty()) {
                throw new Exception("\"" + ad + "\" seçilmelidir.");
            }
            return deger;
        }
        return Alanlar.cevir(ad, tur, ((JTextComponent) kutu).getText());
    }

    // Formdaki bütün alanları kayda aktarır. hataGoster açıksa ilk hatada uyarır ve false döner;
    // kapalıysa (yazarken özet hesaplanırken) hatalı alan boş sayılır.
    private boolean kaydaAktar(DosyaKaydi hedef, boolean hataGoster) {
        for (int i = 0; i < alanlar.length; i++) {
            if (kutular.get(i) == null) {
                continue;
            }
            try {
                hedef.yaz(alanlar[i][0], degerOku(i));
            } catch (Exception e) {
                if (hataGoster) {
                    Tasarim.uyari(this, e.getMessage());
                    kutular.get(i).requestFocusInWindow();
                    alanPaneli.scrollRectToVisible(kutular.get(i).getBounds());
                    return false;
                }
                hedef.yaz(alanlar[i][0], "");
            }
        }
        return true;
    }

    // Kapanan dosyanın formundaki "Yeniden Aç" butonu: elle kapatılan dosya önceki durumuna döner
    private void yenidenAc() {
        if (TahsilatKurallari.odemeyleKapandiMi(kayit)) {
            Tasarim.uyari(this, "Dosyayı borcun ödenmesi kapattı. Ödeme yanlışsa Dosya Muhasebesi'nde o ödemeyi silin;\ndosya kendiliğinden açılır.");
        } else if (Tasarim.onay(this, DosyaKurallari.dosyaAdi(kayit) + " yeniden açılsın mı?")) {
            TahsilatKurallari.yenidenAc(kayit);
            kaydedildi = true;
            Tasarim.pencere(this).dispose();
        }
    }

    // "Kaydet": alanları doğrular, modülün kendi kurallarını uygular, sorun yoksa pencereyi kapatır
    public boolean kaydet() {
        if (kilitli) {
            yenidenAc();
            return kaydedildi;
        }
        DosyaKaydi deneme = kayit.kopya();
        if (!kaydaAktar(deneme, true)) {
            return false;
        }
        String sorun = DosyaKurallari.kuralKontrol(deneme);
        if (!sorun.isEmpty()) {
            Tasarim.uyari(this, sorun);
            return false;
        }
        String soru = DosyaKurallari.dikkatSorusu(deneme);       // Kaydı engellemeyen, ama görülmesi gereken durumlar
        if (!soru.isEmpty() && !Tasarim.onay(this, soru + "\n\nYine de kaydedilsin mi?")) {
            return false;
        }
        kayit.alanlariAl(deneme);
        kaydedildi = true;
        if (Tasarim.pencere(this) != null) {
            Tasarim.pencere(this).dispose();
        }
        return true;
    }

    // "Vazgeç", Esc veya pencerenin çarpısı: yazılanlar kaydedilmediyse önce sorulur
    private void vazgec() {
        DosyaKaydi simdiki = kayit.kopya();
        boolean okunabildi = kaydaAktar(simdiki, false);
        if (okunabildi && !simdiki.degisenler(ilkHali).isEmpty()
                && !Tasarim.onay(this, "Yaptığınız değişiklikler kaydedilmedi. Pencere kapatılsın mı?")) {
            return;
        }
        Tasarim.pencere(this).dispose();
    }

    // Bordroda personel, ay ve yıl seçiliyse bunların birleşimi; değilse ""
    private static String bordroAnahtari(DosyaKaydi k) {
        if (k.getModulNo() != 12 || k.oku("Personel").isEmpty() || k.sayi("Yıl") < 2000) {
            return "";
        }
        return k.oku("Personel") + " " + k.oku("Ay") + " " + k.oku("Yıl");
    }

    // Kaydın değerini formdaki kutuya yazar. Açılır kutuda eşit olan seçenek aranıp seçilir.
    private void kutuyaYaz(String ad, DosyaKaydi kaynak) {
        JComponent kutu = kutu(ad);
        if (kutu instanceof JComboBox) {
            String[] degerler = (String[]) kutu.getClientProperty("degerler");
            for (int i = 0; i < degerler.length; i++) {
                if (degerler[i].equals(kaynak.oku(ad))) {
                    ((JComboBox<?>) kutu).setSelectedIndex(i);
                }
            }
        } else {
            ((JTextComponent) kutu).setText(ad.equals("Brüt Aylık Ücret") ? Veri.para(kaynak.sayi(ad)).replace(" TL", "") : kaynak.oku(ad));
        }
    }

    // Kimlik ve vergi numarasına harf veya 11'den çok rakam yazılınca alanın adı hemen kırmızıya döner
    private void kimlikleriDenetle() {
        for (int i = 0; i < alanlar.length; i++) {
            if (!alanlar[i][1].startsWith("kimlik")) {
                continue;
            }
            String yazi = ((JTextComponent) kutular.get(i)).getText().trim();
            boolean hatali = !yazi.matches("\\d{0,11}");
            etiketler.get(i).setText(alanlar[i][0] + (!hatali ? "" : (yazi.matches("\\d*") ? " - en çok 11 hane" : " - yalnızca rakam")));
            etiketler.get(i).setForeground(hatali ? Tasarim.KIRMIZI : Tasarim.SOLUK_YAZI);
        }
    }

    // Alttaki hesap özeti: her değişiklikte yeniden hesaplanır
    private void ozetiYenile() {
        if (dolduruluyor) {
            return;
        }
        DosyaKaydi deneme = kayit.kopya();
        kaydaAktar(deneme, false);
        String anahtar = bordroAnahtari(deneme);
        if (!anahtar.equals(bordroAnahtari)) {
            bordroAnahtari = anahtar;
            BordroHesabi.doldur(deneme);
            dolduruluyor = true;                                 // Program yazarken özet her kutuda yeniden hesaplanmasın
            for (String ad : new String[] { "Brüt Aylık Ücret", "Çalışılan Gün", "İşveren Prim İndirimi", "Açıklama" }) {
                kutuyaYaz(ad, deneme);
            }
            dolduruluyor = false;
        }
        kimlikleriDenetle();
        for (String[] b : BAGLI_ALANLAR) {
            if (kutu(b[0]) != null && kutu(b[1]) != null) {
                kutu(b[0]).setEnabled(deneme.oku(b[1]).startsWith(b[2]));
            }
        }
        if (hesapPaneli != null) {
            // Dava dosyasında kapak hesabı yoktur; avans ve tahsilat da masraf değildir
            boolean masraf = deneme.oku("İşlem Türü").equals("Masraf") && TahsilatKurallari.icraDosyasi(deneme) != null;
            kutu("Kapak Hesabına Ekle").setEnabled(masraf);
            if (!kilitli) {
                boolean acik = TahsilatKurallari.kapaliDosya(deneme) == null;     // Kapanan dosya seçilince hiçbir işlem yapılamaz
                btnTamami.setEnabled(acik);
                btnKismi.setEnabled(acik);
                btnKaydet.setEnabled(acik);
                lblBilgi.setText(acik ? "* işaretli alanlar zorunludur" : "Dosya kapandı, işlem yapılamaz");
            }
            hesapPaneli.goster(deneme);
        }
        if (kilitli) {
            for (JComponent kutu : kutular) {
                if (kutu instanceof JTextComponent) {
                    ((JTextComponent) kutu).setEditable(false);                   // Yazı okunur ve kopyalanır, değiştirilemez
                } else if (kutu != null) {
                    kutu.setEnabled(false);
                }
            }
        }
        ArrayList<String[]> bilgiler = DosyaKurallari.formOzeti(deneme);
        boolean yenidenDiz = ozetEtiketleri.size() != bilgiler.size() * 2;
        if (yenidenDiz) {
            ozetKart.removeAll();
            ozetEtiketleri.clear();
            for (int i = 0; i < bilgiler.size(); i++) {
                JLabel lblAd = Tasarim.etiket("", Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
                JLabel lblDeger = Tasarim.etiket("", Tasarim.KALIN, Tasarim.YAZI);
                ozetEtiketleri.add(lblAd);
                ozetEtiketleri.add(lblDeger);
                ozetKart.add(lblAd);
                ozetKart.add(lblDeger);
            }
        }
        for (int i = 0; i < bilgiler.size(); i++) {
            ozetEtiketleri.get(i * 2).setText(bilgiler.get(i)[0]);
            ozetEtiketleri.get(i * 2 + 1).setText(bilgiler.get(i)[1]);
            ozetEtiketleri.get(i * 2 + 1).setToolTipText(bilgiler.get(i)[1]);
        }
        if (yenidenDiz) {
            doLayout();
        }
        ozetKart.repaint();
    }

    // Alanları üç sütun hâlinde dizer; "uzun" alanlar bütün satırı kaplar
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        if (hesapPaneli != null) {
            // Yan bölüm yalnızca pencere yeterince genişse görünür; form kalan yere dizilir
            boolean sigar = w >= 640 + HesapPaneli.EN;
            hesapKaydirma.setVisible(sigar);
            if (sigar) {
                w -= HesapPaneli.EN;
                hesapKaydirma.setBounds(w, 16, HesapPaneli.EN - 16, h - 32);
            }
        }
        int ozetSatiri = (ozetEtiketleri.size() / 2 + 3) / 4;                 // Özet kartında bir satıra 4 bilgi sığar
        int ozetBoy = ozetSatiri == 0 ? 0 : ozetSatiri * 44 + 16;
        btnKaydet.setBounds(w - 24 - 150, h - 56, 150, 40);
        btnVazgec.setBounds(w - 24 - 150 - 118, h - 56, 110, 40);
        lblBilgi.setBounds(24, h - 46, Math.max(100, w - 340), 20);
        ozetKart.setBounds(24, h - 72 - ozetBoy, w - 48, ozetBoy);
        ozetKart.setVisible(ozetBoy > 0);
        int ozetEn = (w - 48 - 32) / 4;
        for (int i = 0; i < ozetEtiketleri.size() / 2; i++) {
            int x = 16 + (i % 4) * ozetEn;
            int y = 8 + (i / 4) * 44;
            ozetEtiketleri.get(i * 2).setBounds(x, y, ozetEn - 8, 18);
            ozetEtiketleri.get(i * 2 + 1).setBounds(x, y + 18, ozetEn - 8, 22);
        }
        kaydirma.setBounds(0, 0, w, h - 80 - ozetBoy - 4);

        int ic = w - 48 - 14;                                                 // 14: kaydırma çubuğunun yeri
        int en = (ic - (SUTUN - 1) * 14) / SUTUN;
        int y = 16;
        int sutun = 0;
        for (int i = 0; i < alanlar.length; i++) {
            String tur = alanlar[i][1].replace("*", "");
            boolean tamSatir = tur.equals("bolum") || tur.equals("uzun") || tur.equals("sorgu");
            int kacSutun = tur.equals("belge") ? 2 : 1;                       // Üç butonlu dosya alanı iki sütun kaplar
            if (tamSatir && sutun > 0 || sutun + kacSutun > SUTUN) {
                y += SATIR;
                sutun = 0;
            }
            if (tur.equals("bolum")) {
                y += (i == 0) ? 0 : 8;
                etiketler.get(i).setBounds(24, y, ic, 24);
                if (hesapPaneli != null && i > 0) {                           // Ödeme butonları "Tutar" sütununun üstünde durur
                    y += 6;
                    int sag = 24 + 3 * en + 28;                               // "Tutar" kutusunun sağ kenarı
                    btnKismi.setBounds(sag - 144, y - 6, 144, 34);
                    btnTamami.setBounds(sag - 144 - 8 - 138, y - 6, 138, 34);
                }
                y += 32;
            } else if (tur.equals("sorgu")) {
                kutular.get(i).setBounds(24, y, ic, DosyaSorgu.BOY);          // Adı bölüm başlığında yazar
                y += DosyaSorgu.BOY + 4;
            } else if (tur.equals("uzun")) {
                etiketler.get(i).setBounds(24, y, ic, 18);
                kutular.get(i).getParent().getParent().setBounds(24, y + 20, ic, 74);     // Metin alanının kaydırma paneli
                y += 104;
            } else {
                int x = 24 + sutun * (en + 14);
                int alanEn = kacSutun * en + (kacSutun - 1) * 14;
                etiketler.get(i).setBounds(x, y, alanEn, 18);
                kutular.get(i).setBounds(x, y + 20, alanEn, 34);
                sutun += kacSutun;
            }
        }
        if (sutun > 0) {
            y += SATIR;
        }
        alanPaneli.setPreferredSize(new Dimension(w - 20, y + 8));
        alanPaneli.revalidate();
    }

    // Alanların tamamının sığması için gereken yükseklik
    public int gerekenYukseklik() {
        int boy = alanPaneli.getPreferredSize().height + 84 + ozetKart.getHeight();
        return hesapPaneli == null ? boy : Math.max(boy, 800);   // Yandaki hesap da kaydırmadan görünsün
    }

    // Formu ayrı pencerede açar. Kaydedilirse true döner ve kayıttaki alanlar değişmiş olur.
    public static boolean ac(Component sahip, String baslik, String[][] alanlar, DosyaKaydi kayit) {
        final KayitFormu form = new KayitFormu(alanlar, kayit);
        JDialog pencere = new JDialog(Tasarim.pencere(sahip), baslik, Dialog.ModalityType.APPLICATION_MODAL);
        pencereHazirla(pencere, form);
        // Kaydedilmemiş bilgi varken yanlışlıkla kapanmasın: Esc ve çarpı da "Vazgeç" gibi çalışır
        pencere.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        pencere.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                form.vazgec();
            }
        });
        pencere.getRootPane().getActionMap().put("kapat", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                form.vazgec();
            }
        });
        int en = 920 + (form.hesapPaneli == null ? 0 : HesapPaneli.EN);
        form.setSize(en, 700);
        form.doLayout();
        Dimension ekran = Toolkit.getDefaultToolkit().getScreenSize();
        int boy = Math.min(form.gerekenYukseklik(), ekran.height - 120);
        pencere.getContentPane().setPreferredSize(new Dimension(Math.min(en, ekran.width - 40), boy));
        pencere.pack();
        pencere.setMinimumSize(new Dimension(640, 420));
        pencere.setLocationRelativeTo(Tasarim.pencere(sahip));
        pencere.getRootPane().setDefaultButton(form.btnKaydet);
        pencere.setVisible(true);                       // Pencere kapanana kadar burada beklenir
        return form.kaydedildi;
    }

    // Programın bütün alt pencerelerinde ortak olanlar: simge ve Esc tuşuyla kapanma
    public static void pencereHazirla(final JDialog pencere, JComponent icerik) {
        pencere.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        pencere.getContentPane().setLayout(new BorderLayout());
        pencere.getContentPane().add(icerik, BorderLayout.CENTER);
        if (Tasarim.logo(64) != null) {
            pencere.setIconImage(Tasarim.logo(64).getImage());
        }
        pencere.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "kapat");
        pencere.getRootPane().getActionMap().put("kapat", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                pencere.dispose();
            }
        });
    }
}
