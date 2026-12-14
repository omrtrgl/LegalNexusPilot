// Kisi: Kullanıcı (avukat/personel) ve müvekkil için ortak kişi bilgilerini tutar.
// Hiyerarşi: Kayit -> Kisi -> Kullanici / Muvekkil
public class Kisi extends Kayit {
    private String adSoyad;
    private String telefon;
    private String eposta;

    // Constructor: üst sınıfın (Kayit) constructor'ı super(id) ile çağrılır, sonra kişi bilgileri atanır
    public Kisi(int id, String adSoyad, String telefon, String eposta) {
        super(id);
        this.adSoyad = adSoyad;
        this.telefon = telefon;
        this.eposta = eposta;
    }

    // Getter ve setter metotları: private alanlara kontrollü erişim sağlar
    public String getAdSoyad() { return adSoyad; }
    public String getTelefon() { return telefon; }
    public String getEposta() { return eposta; }
    public void setAdSoyad(String adSoyad) { this.adSoyad = adSoyad; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public void setEposta(String eposta) { this.eposta = eposta; }

    // Ad soyadın baş harflerini verir (profil yuvarlağında "AÖ" gibi göstermek için)
    public String basHarfler() {
        String sonuc = "";
        String[] parcalar = adSoyad.trim().split(" ");
        // En fazla ilk iki kelimenin baş harfini alıyoruz
        for (int i = 0; i < parcalar.length && sonuc.length() < 2; i++) {
            if (!parcalar[i].isEmpty()) {
                sonuc += parcalar[i].substring(0, 1);
            }
        }
        return sonuc.toUpperCase(Veri.TURKCE);
    }
}
