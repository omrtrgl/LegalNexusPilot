import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// YetkiEkrani (Yetkiler ve Erişim): Yalnızca Kurucu Avukat ve onun tam yetki verdiği kişi açabilir.
// Yeni avukat/personel ekleme, kişi bazlı ekran erişimini açıp kapatma hesabı pasif yapma ve silme (RBAC).
public class YetkiEkrani extends EsnekEkran {
    private AnaPencere ana;
    private Kullanici duzenlenen;    // Yetkisi düzenlenen kullanıcı (yeni kullanıcıda null)

    private JLabel lblFormBaslik;
    private JTextField txtAdSoyad;
    private JTextField txtKullaniciAdi;
    private JPasswordField txtSifre;
    private JComboBox<String> cmbRol;
    private JCheckBox[] kutular = new JCheckBox[Veri.SON_YETKI_EKRANI + 1];   // Ekran numarasıyla kullanılır
    private JCheckBox chkTam = new JCheckBox("Tam yetki: Kurucu Avukat ile aynı (bütün ekranlar, onaylar, kullanıcı yönetimi)");
    private YuvarlakButon btnKaydet;
    private DefaultTableModel model;
    private JTable tablo;
    private YuvarlakPanel form;
    private YuvarlakPanel liste;

    public YetkiEkrani(AnaPencere ana) {
        this.ana = ana;

        // ---- Sol: kullanıcı formu ve ekran yetkileri ----
        form = Tasarim.kart(24, 20, 540, 780);
        lblFormBaslik = Tasarim.etiket("+ Yeni Kullanıcı (Avukat / Personel)", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblFormBaslik.setBounds(20, 18, 500, 24);
        form.add(lblFormBaslik);

        form.add(etiket("Ad Soyad *", 20, 56));
        txtAdSoyad = Tasarim.metinKutusu();
        txtAdSoyad.setBounds(20, 76, 245, 36);
        form.add(txtAdSoyad);
        form.add(etiket("Kullanıcı adı *", 275, 56));
        txtKullaniciAdi = Tasarim.metinKutusu();
        txtKullaniciAdi.setBounds(275, 76, 245, 36);
        form.add(txtKullaniciAdi);
        form.add(etiket("Şifre * (en az 6 karakter)", 20, 120));
        txtSifre = Tasarim.sifreKutusu();
        txtSifre.setBounds(20, 140, 245, 36);
        form.add(txtSifre);
        form.add(etiket("Rol *", 275, 120));
        cmbRol = Tasarim.secimKutusu(new String[] { "Avukat", "Personel" });
        cmbRol.setBounds(275, 140, 245, 36);
        form.add(cmbRol);

        form.add(etiket("Ekran erişim yetkileri", 20, 190));
        YuvarlakButon btnVarsayilan = new YuvarlakButon("Rol varsayılanını uygula", null, null, Tasarim.MAVI_YAZI);
        btnVarsayilan.setFont(Tasarim.KUCUK_KALIN);
        btnVarsayilan.setBounds(330, 184, 190, 28);
        form.add(btnVarsayilan);
        btnVarsayilan.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (chkTam.isSelected()) {
                    Tasarim.uyari(YetkiEkrani.this, "Tam yetki açıkken ekranlar tek tek seçilmez. Önce \"Tam yetki\" işaretini kaldırın.");
                    return;
                }
                yetkileriIsaretle(cmbRol.getSelectedItem().toString().equals("Avukat")
                        ? Veri.AVUKAT_VARSAYILAN : Veri.PERSONEL_VARSAYILAN);
            }
        });

        // Yetkisi kişiye göre verilen ekranlar için onay kutuları (2 sütunlu ızgara). Mesajlar herkese açık olduğu için yoktur.
        JPanel kutuPaneli = new JPanel(new GridLayout(0, 2, 6, 2));
        kutuPaneli.setOpaque(false);
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            kutular[i] = new JCheckBox(Veri.EKRANLAR[i]);
            kutular[i].setFont(Tasarim.KUCUK);
            kutular[i].setOpaque(false);
            if (Veri.ekranVarMi(i)) {
                kutuPaneli.add(kutular[i]);
            }
        }
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            if (Kullanici.yalnizKurucuMu(i)) {       // Yetkiler ve Erişim ile Denetim Kaydı tek başına verilemez
                kutular[i].setToolTipText("Yalnızca tam yetkiyle açılır");
            }
        }
        // Tam yetki işaretlenince bütün kutular dolar ve kilitlenir. Bu yetkiyi yalnızca Kurucu Avukat verebilir.
        chkTam.setFont(Tasarim.KUCUK_KALIN);
        chkTam.setForeground(Tasarim.YAZI);
        chkTam.setOpaque(false);
        chkTam.setBounds(16, 216, 504, 28);
        chkTam.setToolTipText("Bu kişi bütün ekranları ve kayıtları Kurucu Avukat gibi görür, onaylar ve siler. Yalnızca Kurucu Avukat verebilir.");
        chkTam.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (!chkTam.isSelected()) {
                    yetkileriIsaretle(cmbRol.getSelectedItem().toString().equals("Avukat") ? Veri.AVUKAT_VARSAYILAN : Veri.PERSONEL_VARSAYILAN);
                }
                kutulariAyarla();
            }
        });
        form.add(chkTam);
        kutuPaneli.setBounds(20, 250, 500, 312);
        form.add(kutuPaneli);

        JLabel lblNot = Tasarim.etiket("<html>Kullanıcı menüde yalnızca işaretli ekranları görür; ekran açılırken "
                + "yetki ayrıca kontrol edilir. Rol varsayılanları öneridir, kişi bazında değiştirilebilir. "
                + "Düzenlemede şifre alanı boş bırakılırsa şifre değişmez; kullanıcı adı değişse de eski şifre geçerlidir.</html>",
                Tasarim.KUCUK, Tasarim.SOLUK_YAZI);
        lblNot.setBounds(20, 572, 500, 84);
        form.add(lblNot);

        YuvarlakButon btnTemizle = Tasarim.buton("Temizle", false);
        btnTemizle.setBounds(20, 716, 120, 40);
        form.add(btnTemizle);
        btnTemizle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                formuTemizle();
            }
        });
        btnKaydet = Tasarim.buton("Kullanıcıyı Ekle", true);
        btnKaydet.setBounds(270, 716, 250, 40);
        form.add(btnKaydet);
        btnKaydet.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kaydet();
            }
        });
        hepsiOrantili(form);
        add(form);

        // ---- Sağ: kullanıcı tablosu ----
        liste = Tasarim.kart(576, 20, 608, 780);
        JLabel lblListe = Tasarim.etiket("Kullanıcılar", Tasarim.KART_BASLIK, Tasarim.YAZI);
        lblListe.setBounds(20, 18, 300, 24);
        liste.add(lblListe);
        String[] sutunlar = { "Kullanıcı Adı", "Ad Soyad", "Rol", "Durum", "Ekran" };
        model = new DefaultTableModel(sutunlar, 0);
        tablo = new JTable(model);
        Tasarim.tabloyuSusle(tablo);
        tablo.getColumnModel().getColumn(4).setMaxWidth(60);
        JScrollPane kaydirma = Tasarim.kaydir(tablo);
        kaydirma.setBounds(20, 56, 568, 640);
        liste.add(kaydirma);

        YuvarlakButon btnDuzenle = Tasarim.buton("Seçili Kullanıcının Yetkilerini Düzenle", false);
        btnDuzenle.setBounds(20, 716, 280, 40);
        liste.add(btnDuzenle);
        btnDuzenle.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                seciliyiFormaAl();
            }
        });
        YuvarlakButon btnPasif = new YuvarlakButon("Aktif / Pasif Yap", Tasarim.KART, Tasarim.KENAR, Tasarim.KIRMIZI);
        btnPasif.setBounds(308, 716, 136, 40);
        liste.add(btnPasif);
        btnPasif.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                aktiflikDegistir();
            }
        });
        YuvarlakButon btnSil = new YuvarlakButon("Kullanıcıyı Sil", Tasarim.KART, Tasarim.KENAR, Tasarim.KIRMIZI);
        btnSil.setBounds(452, 716, 136, 40);
        liste.add(btnSil);
        btnSil.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                kullaniciSil();
            }
        });
        kural(kaydirma, "GU");
        kural(btnDuzenle, "A");
        kural(btnPasif, "SA");
        kural(btnSil, "SA");
        add(liste);

        formuTemizle();
        tabloyuDoldur();
    }

    protected void yerlestir() {
        formVeListe(form, liste, 20, 460, 608);
    }

    private JLabel etiket(String metin, int x, int y) {
        JLabel lbl = Tasarim.etiket(metin, Tasarim.KUCUK_KALIN, Tasarim.SOLUK_YAZI);
        lbl.setBounds(x, y, 245, 18);
        return lbl;
    }

    // Kullanıcı bilgilerini kontrol eder (ilk kurulum ekranı da bu metodu kullanır). Hata yoksa "" döner.
    public static String kullaniciBilgisiKontrol(String adSoyad, String kullaniciAdi, String sifre, boolean sifreZorunlu) {
        if (adSoyad.isEmpty() || kullaniciAdi.isEmpty()) {
            return "Ad soyad ve kullanıcı adı boş bırakılamaz.";
        }
        if (kullaniciAdi.length() < 3 || kullaniciAdi.length() > 30) {
            return "Kullanıcı adı 3-30 karakter olmalıdır.";
        }
        // Kullanıcı adında yalnızca harf, rakam, nokta ve alt çizgi olabilir
        for (int i = 0; i < kullaniciAdi.length(); i++) {
            char c = kullaniciAdi.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '.' && c != '_') {
                return "Kullanıcı adında yalnızca harf, rakam, nokta (.) ve alt çizgi (_) kullanılabilir.";
            }
        }
        if (sifreZorunlu || !sifre.isEmpty()) {
            if (sifre.length() < 6) {
                return "Şifre en az 6 karakter olmalıdır.";
            }
        }
        return "";
    }

    // Kullanıcı tablosunu doldurur
    private void tabloyuDoldur() {
        model.setRowCount(0);
        for (Kullanici k : Veri.kullanicilar) {
            model.addRow(new Object[] { k.getKullaniciAdi(), k.getAdSoyad(), k.getRol() + (k.tamYetkiliMi() && !k.kurucuMu() ? " (tam yetki)" : ""),
                    k.isAktif() ? "Aktif" : "Pasif", k.yetkiSayisi() });
        }
    }

    // Verilen "1,2,3" metnine göre onay kutularını işaretler
    private void yetkileriIsaretle(String yetkiler) {
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            kutular[i].setSelected(false);
        }
        for (String p : yetkiler.split(",")) {
            try {
                int no = Integer.parseInt(p.trim());
                if (no <= Veri.SON_YETKI_EKRANI && Veri.ekranVarMi(no) && !Kullanici.yalnizKurucuMu(no)) {
                    kutular[no].setSelected(true);
                }
            } catch (NumberFormatException e) {
                // Boş veya hatalı parça atlanır
            }
        }
    }

    // Tam yetkide bütün kutular dolu ve kilitlidir; değilse yalnızca tek tek verilebilen ekranlar seçilebilir
    private void kutulariAyarla() {
        boolean kurucu = duzenlenen != null && duzenlenen.kurucuMu();
        boolean tam = kurucu || chkTam.isSelected();
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            if (tam) {
                kutular[i].setSelected(true);
            } else if (Kullanici.yalnizKurucuMu(i)) {
                kutular[i].setSelected(false);
            }
            kutular[i].setEnabled(!tam && !Kullanici.yalnizKurucuMu(i));
        }
        chkTam.setEnabled(!kurucu && Veri.aktifKullanici.kurucuMu());
    }

    // İşaretli kutulardan "1,2,3" metni üretir; tam yetkide başa "0" yazılır
    private String isaretliYetkiler() {
        String sonuc = chkTam.isSelected() ? "0" : "";
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            if (kutular[i].isSelected() && !Kullanici.yalnizKurucuMu(i)) {
                sonuc += (sonuc.isEmpty() ? "" : ",") + i;
            }
        }
        return sonuc;
    }

    // Denetim kaydında yetkinin yazılışı
    private static String yetkiYaz(String yetkiler) {
        return (yetkiler + ",").startsWith("0,") ? "Tam yetki" : yetkiler;
    }

    // Yeni kullanıcı ekler veya seçili kullanıcının bilgi/yetkilerini günceller
    private void kaydet() {
        String adSoyad = txtAdSoyad.getText().trim();
        String kullaniciAdi = txtKullaniciAdi.getText().trim();
        String sifre = new String(txtSifre.getPassword());
        String rol = cmbRol.getSelectedItem().toString();
        String yetkiler = isaretliYetkiler();

        String hata = kullaniciBilgisiKontrol(adSoyad, kullaniciAdi, sifre, duzenlenen == null);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        if (yetkiler.isEmpty() && (duzenlenen == null || !duzenlenen.kurucuMu())) {
            Tasarim.uyari(this, "En az bir ekran yetkisi seçilmelidir.");
            return;
        }

        // Aynı kullanıcı adı varsa uyar ve hiçbir şey kaydetme (düzenlenen kişinin kendi adı sayılmaz)
        if (Veri.kullaniciAdiVarMi(kullaniciAdi, duzenlenen)) {
            Tasarim.uyari(this, "\"" + kullaniciAdi + "\" kullanıcı adı zaten kullanılıyor.\nKayıt yapılmadı, lütfen farklı bir ad yazın.");
            txtKullaniciAdi.requestFocus();
            return;
        }

        if (duzenlenen == null) {
            Kullanici k = new Kullanici(Veri.yeniId(), adSoyad, "", "", kullaniciAdi, "", rol, yetkiler, true);
            k.sifreBelirle(sifre);
            Veri.kullanicilar.add(k);
            if (!Veri.kullanicilariKaydet()) {
                Veri.kullanicilar.remove(k);
                return;
            }
            Veri.denetimEkle("Kullanıcı eklendi", kullaniciAdi + " (" + rol + ") yetkiler: " + yetkiYaz(yetkiler));
            Tasarim.bilgi(this, kullaniciAdi + " eklendi.");
        } else {
            String eskiAd = duzenlenen.getKullaniciAdi();
            if (!eskiAd.equals(kullaniciAdi)) {
                String adHatasi = Veri.kullaniciAdiDegistir(duzenlenen, kullaniciAdi);
                if (!adHatasi.isEmpty()) {
                    Tasarim.uyari(this, adHatasi);
                    return;
                }
            }
            String eskiYetki = duzenlenen.getYetkiler();
            duzenlenen.setAdSoyad(adSoyad);
            if (!duzenlenen.kurucuMu()) {        // Kurucu Avukat'ın rolü ve yetkileri değiştirilemez
                duzenlenen.setRol(rol);
                duzenlenen.setYetkiler(yetkiler);
            }
            if (!sifre.isEmpty()) {
                duzenlenen.sifreBelirle(sifre);
            }
            if (!Veri.kullanicilariKaydet()) {
                return;
            }
            Veri.denetimEkle("Yetki güncellendi", duzenlenen.getKullaniciAdi() + ": " + yetkiYaz(eskiYetki) + " -> "
                    + yetkiYaz(duzenlenen.getYetkiler()) + (sifre.isEmpty() ? "" : " (şifre sıfırlandı)"));
            Tasarim.bilgi(this, kullaniciAdi + " güncellendi." + (eskiAd.equals(kullaniciAdi) ? ""
                    : "\nBundan sonra girişte \"" + eskiAd + "\" yerine \"" + kullaniciAdi + "\" yazılacak."));
        }
        formuTemizle();
        tabloyuDoldur();
        PersonelKurallari.esitle();
        ana.rozetleriGuncelle();
    }

    // Seçili kullanıcıyı forma alır
    private void seciliyiFormaAl() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            Tasarim.uyari(this, "Lütfen tablodan bir kullanıcı seçin.");
            return;
        }
        Kullanici secilen = Veri.kullanicilar.get(satir);
        if (secilen != Veri.aktifKullanici && !degistirebilirMi(secilen)) {
            return;
        }
        duzenlenen = secilen;
        txtAdSoyad.setText(duzenlenen.getAdSoyad());
        txtKullaniciAdi.setText(duzenlenen.getKullaniciAdi());
        txtSifre.setText("");
        boolean kurucu = duzenlenen.kurucuMu();
        cmbRol.setEnabled(!kurucu);
        if (!kurucu) {
            cmbRol.setSelectedItem(duzenlenen.getRol());
        }
        chkTam.setSelected(duzenlenen.tamYetkiliMi());
        if (kurucu) {
            lblFormBaslik.setText("Kurucu Avukat (bütün ekranlara erişir)");
        } else {
            yetkileriIsaretle(duzenlenen.getYetkiler());
            lblFormBaslik.setText("Düzenle: " + duzenlenen.getKullaniciAdi());
        }
        kutulariAyarla();
        btnKaydet.setText("Değişiklikleri Kaydet");
    }

    // Tam yetkili kişi, Kurucu Avukat'ın ve diğer tam yetkililerin hesabına dokunamaz
    private boolean degistirebilirMi(Kullanici k) {
        if (!Veri.aktifKullanici.kurucuMu() && k.tamYetkiliMi()) {
            Tasarim.uyari(this, "Bu hesabı yalnızca Kurucu Avukat değiştirebilir.");
            return false;
        }
        return true;
    }

    // Formu boşaltır ve yeni kullanıcı eklemeye hazır duruma getirir.
    private void formuTemizle() {
        duzenlenen = null;
        txtAdSoyad.setText("");
        txtKullaniciAdi.setText("");
        txtSifre.setText("");
        cmbRol.setEnabled(true);
        cmbRol.setSelectedIndex(0);
        chkTam.setSelected(false);
        yetkileriIsaretle(Veri.AVUKAT_VARSAYILAN);
        kutulariAyarla();
        lblFormBaslik.setText("+ Yeni Kullanıcı (Avukat / Personel)");
        btnKaydet.setText("Kullanıcıyı Ekle");
    }

    // Seçili kullanıcıyı onay alarak siler (Kurucu Avukat silinemez)
    private void kullaniciSil() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            Tasarim.uyari(this, "Lütfen tablodan silinecek kullanıcıyı seçin.");
            return;
        }
        Kullanici k = Veri.kullanicilar.get(satir);
        if (k.kurucuMu()) {
            Tasarim.uyari(this, "Kurucu Avukat hesabı silinemez.");
            return;
        }
        if (!degistirebilirMi(k)) {
            return;
        }
        int acik = Veri.acikKayitSayisi(k.getKullaniciAdi());
        String devir = (acik == 0) ? "" : "\nSorumlu olduğu " + acik + " açık görev/hatırlatma size devredilecek.";
        if (!Tasarim.onay(this, k.getKullaniciAdi() + " (" + k.getAdSoyad() + ") silinsin mi? Bu işlem geri alınamaz." + devir)) {
            return;
        }
        String hata = Veri.kullaniciSil(k);
        if (!hata.isEmpty()) {
            Tasarim.uyari(this, hata);
            return;
        }
        if (duzenlenen == k) {
            formuTemizle();          // Silinen kişi formda açıksa formu boşalt
        }
        tabloyuDoldur();
        PersonelKurallari.esitle();
        ana.rozetleriGuncelle();
    }

    // Seçili kullanıcıyı aktif/pasif yapar (Kurucu Avukat pasif yapılamaz)
    private void aktiflikDegistir() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            Tasarim.uyari(this, "Lütfen tablodan bir kullanıcı seçin.");
            return;
        }
        Kullanici k = Veri.kullanicilar.get(satir);
        if (k.kurucuMu()) {
            Tasarim.uyari(this, "Kurucu Avukat hesabı pasif yapılamaz.");
            return;
        }
        if (!degistirebilirMi(k)) {
            return;
        }
        String yeniDurum = k.isAktif() ? "pasif" : "aktif";
        if (!Tasarim.onay(this, k.getKullaniciAdi() + " " + yeniDurum + " yapılsın mı?")) {
            return;
        }
        k.setAktif(!k.isAktif());
        if (Veri.kullanicilariKaydet()) {
            Veri.denetimEkle("Kullanıcı " + yeniDurum + " yapıldı", k.getKullaniciAdi());
            PersonelKurallari.esitle();
        } else {
            k.setAktif(!k.isAktif());   // Yazılamadıysa eski hâline döndür
        }
        tabloyuDoldur();
    }
}
