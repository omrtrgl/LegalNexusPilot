import java.util.ArrayList;

// GorevListesi: Görevler ekranının sol panelindeki bir satırdır. Her kullanıcının kendi satırları vardır;
// birinin verdiği ad veya yaptığı düzen başkasının panelini değiştirmez.
// Altı türü vardır:
//   "Hazır"  : Programın kuralla doldurduğu bölüm (Bugün, Hafta...). Adı değişebilir, silinemez.
//   "Favori" : Yıldızı tıklanan görevler. Kişi başına bir tanedir; adı değişebilir, silinemez.
//   "Sabit"  : Sabitlenen görevlerin numaraları. Kişi başına bir tanedir, panelde satır olarak görünmez.
//   "Başlık" : Klasörlerin üstündeki "KLASÖRLER" yazısı. Kişi başına bir tanedir; adı değişebilir, silinemez.
//   "Klasör" : Listeleri bir arada tutar.
//   "Liste"  : Kullanıcının görevleri elle koyduğu liste. Bir klasörün içinde durur.
public class GorevListesi extends Kayit {
    private String sahip;       // Panelin sahibi olan kullanıcının kullanıcı adı
    private String tur;
    private int klasorId;       // Liste ise içinde durduğu klasörün numarası, değilse 0
    private String ad;          // Ekranda görünen ad (yeniden adlandırılabilir)
    private String simge;       // Satırın kısa kodu. Hazır bölümde hangi kuralın çalışacağını belirler ("bugun", "hafta"...).
    private boolean sabit;      // Sabitlendiyse panelin en üstünde durur
    private ArrayList<Integer> gorevler = new ArrayList<>();   // Listeye konan görevlerin numaraları

    public GorevListesi(int id, String sahip, String tur, int klasorId, String ad, String simge) {
        super(id);
        this.sahip = sahip;
        this.tur = tur;
        this.klasorId = klasorId;
        this.ad = ad;
        this.simge = simge;
    }

    public String getSahip() { return sahip; }
    public String getTur() { return tur; }
    public int getKlasorId() { return klasorId; }
    public String getAd() { return ad; }
    public String getSimge() { return simge; }
    public ArrayList<Integer> getGorevler() { return gorevler; }
    public void setSahip(String sahip) { this.sahip = sahip; }
    public void setAd(String ad) { this.ad = ad; }
    public boolean isSabit() { return sabit; }
    public void setSabit(boolean sabit) { this.sabit = sabit; }

    public boolean listeMi() {
        return tur.equals("Liste");
    }

    // Biten görevleri de doğrudan gösteren hazır bölümler.
    // Diğerlerinde bitenler gizli durur, ortadaki "Sonuçlanan görevleri göster" butonuyla açılır.
    public boolean bitenleriGosterirMi() {
        return simge.equals("tamamlanan") || simge.equals("tamamlanmayan");
    }

    public boolean favoriMi() {
        return tur.equals("Favori");
    }

    public boolean klasorMu() {
        return tur.equals("Klasör");
    }

    // Dosyadaki "12,15,40" metnini görev numaralarına çevirir
    public void gorevleriOku(String metin) {
        gorevler.clear();
        if (metin.isEmpty()) {
            return;
        }
        for (String parca : metin.split(",")) {
            gorevler.add(Integer.parseInt(parca));
        }
    }

    public String satir() {
        String numaralar = "";
        for (int no : gorevler) {
            numaralar += (numaralar.isEmpty() ? "" : ",") + no;
        }
        return Veri.birlestir(new String[] { "" + getId(), sahip, tur, "" + klasorId, ad, simge, numaralar,
                sabit ? "1" : "0" });
    }
}
