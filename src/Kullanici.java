// Kullanici: Programa giriş yapan kişi (Kurucu Avukat, Avukat veya Personel).
// Rol tabanlı erişim (RBAC) bilgisi de bu sınıftadır: hangi ekranları açabileceği "yetkiler" alanında tutulur.
public class Kullanici extends Kisi {
    private String kullaniciAdi;
    private String sifreOzeti;   // Şifrenin kendisi değil, SHA-256 özeti saklanır
    private String sifreTuzu;    // Şifre belirlendiği andaki kullanıcı adı (ad sonradan değişse de şifre çalışsın diye)
    private String rol;          // "Kurucu Avukat", "Avukat" veya "Personel"
    private String yetkiler;     // İzin verilen ekran numaraları, örnek: "1,2,3,10". Başında "0" varsa Kurucu Avukat ile aynı yetki
    private boolean aktif;       // Pasif kullanıcı giriş yapamaz

    // Constructor: bütün alanlar dosyadan okunurken veya yeni kullanıcı eklenirken doldurulur
    public Kullanici(int id, String adSoyad, String telefon, String eposta, String kullaniciAdi,
                     String sifreOzeti, String rol, String yetkiler, boolean aktif) {
        super(id, adSoyad, telefon, eposta);
        this.kullaniciAdi = kullaniciAdi;
        this.sifreOzeti = sifreOzeti;
        this.sifreTuzu = kullaniciAdi;
        this.rol = rol;
        this.yetkiler = yetkiler;
        this.aktif = aktif;
    }

    public String getKullaniciAdi() { return kullaniciAdi; }
    public String getRol() { return rol; }
    public String getYetkiler() { return yetkiler; }
    public boolean isAktif() { return aktif; }
    public void setKullaniciAdi(String kullaniciAdi) { this.kullaniciAdi = kullaniciAdi; }
    public void setSifreTuzu(String sifreTuzu) { this.sifreTuzu = sifreTuzu; }
    public void setRol(String rol) { this.rol = rol; }
    public void setYetkiler(String yetkiler) { this.yetkiler = yetkiler; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    // Kurucu Avukat mı? (Admin)
    public boolean kurucuMu() {
        return rol.equals("Kurucu Avukat");
    }

    // Kurucu Avukat'ın kendisi veya onun "aynı yetki" verdiği kişi mi? Bütün ekranlar, onaylar ve silmeler açıktır.
    // Bu yetkiyi yalnızca Kurucu Avukat verir ve geri alır (bkz. YetkiEkrani).
    public boolean tamYetkiliMi() {
        return kurucuMu() || (yetkiler + ",").startsWith("0,");
    }

    // Müvekkil ve modül kayıtlarını silmek avukat yetkisi ister
    public boolean avukatMi() {
        return tamYetkiliMi() || rol.equals("Avukat");
    }

    // Şifreyi özet (hash) olarak kaydeder. Kullanıcı adı "tuz" olarak eklenir;
    // böylece aynı şifreyi kullanan iki kişinin özeti farklı olur.
    public void sifreBelirle(String sifre) {
        sifreTuzu = kullaniciAdi;
        sifreOzeti = Veri.ozet(sifreTuzu + ":" + sifre);
    }

    // Girilen şifrenin özeti kayıtlı özetle aynı mı?
    public boolean sifreDogruMu(String sifre) {
        return Veri.ozet(sifreTuzu + ":" + sifre).equals(sifreOzeti);
    }

    // RBAC kontrolü: Bu kullanıcı verilen numaralı ekranı açabilir mi?
    // Menüde gizlemek yetmez; ekran açılırken de bu metot çağrılır (gerçek erişim kontrolü).
    public boolean yetkisiVarMi(int ekranNo) {
        if (!aktif || !Veri.ekranVarMi(ekranNo)) {
            return false;
        }
        if (ekranNo == Veri.MESAJ_EKRANI) {
            return true;              // Mesajlar ekranı yetki istemez, bütün aktif kullanıcılara açıktır
        }
        if (tamYetkiliMi()) {
            return true;              // Kurucu Avukat ve aynı yetkiyi verdiği kişi her ekranı açar
        }
        if (yalnizKurucuMu(ekranNo)) {
            return false;             // Dosyada bu numara yazsa bile açılmaz
        }
        String[] parcalar = yetkiler.split(",");
        for (String p : parcalar) {
            if (p.trim().equals(String.valueOf(ekranNo))) {
                return true;
            }
        }
        return false;
    }

    // Tek tek verilemeyen, yalnızca tam yetkiyle açılan ekranlar: "Yetkiler ve Erişim" (21), "Denetim Kaydı" (22)
    public static boolean yalnizKurucuMu(int ekranNo) {
        return ekranNo == 21 || ekranNo == 22 || ekranNo == Veri.YEDEK_EKRANI;
    }

    // Yetkili ekran sayısı (tabloda göstermek için). Herkese açık olan Mesajlar sayılmaz.
    public int yetkiSayisi() {
        int sayac = 0;
        for (int i = 1; i <= Veri.SON_YETKI_EKRANI; i++) {
            if (yetkisiVarMi(i)) {
                sayac++;
            }
        }
        return sayac;
    }

    // Dosyaya yazılacak tek satırı hazırlar (alanlar TAB ile ayrılır)
    public String satir() {
        return Veri.birlestir(new String[] { "" + getId(), getAdSoyad(), getTelefon(), getEposta(),
                kullaniciAdi, sifreOzeti, rol, yetkiler, aktif ? "1" : "0", sifreTuzu });
    }
}
