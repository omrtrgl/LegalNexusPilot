// Mesaj: Bir kullanıcının başka bir kullanıcıya yazdığı tek mesaj.
// Toplu mesajda her alıcı için ayrı bir Mesaj oluşur; alıcılar birbirini görmez.
public class Mesaj {
    private String gonderen;   // Yazan kişinin kullanıcı adı
    private String alici;      // Okuyacak kişinin kullanıcı adı
    private String zaman;      // "2026-12-12 14:30:05.123" (metin olarak karşılaştırılınca da tarih sırası verir)
    private String metin;
    private boolean toplu;     // "Toplu Mesaj" penceresinden mi gönderildi?
    private boolean okundu;    // Dosyada ayrı satırda durur, okurken hesaplanır (bkz. Veri.mesajlariOku)

    public Mesaj(String gonderen, String alici, String zaman, String metin, boolean toplu) {
        this.gonderen = gonderen;
        this.alici = alici;
        this.zaman = zaman;
        this.metin = metin;
        this.toplu = toplu;
    }

    public String getGonderen() { return gonderen; }
    public String getAlici() { return alici; }
    public String getZaman() { return zaman; }
    public String getMetin() { return metin; }
    public boolean isToplu() { return toplu; }
    public boolean isOkundu() { return okundu; }
    public void setGonderen(String gonderen) { this.gonderen = gonderen; }
    public void setAlici(String alici) { this.alici = alici; }
    public void setOkundu(boolean okundu) { this.okundu = okundu; }

    // "2026-12-12" (gün ayraçları için)
    public String gun() {
        return zaman.substring(0, 10);
    }

    // "14:30"
    public String saat() {
        return zaman.substring(11, 16);
    }

    // Dosya satırı. Baştaki "M" mesaj demektir; okundu bilgisi "O" ile başlayan ayrı satırlardadır.
    public String satir() {
        return Veri.birlestir(new String[] { "M", gonderen, alici, zaman, metin, toplu ? "1" : "0" });
    }
}
