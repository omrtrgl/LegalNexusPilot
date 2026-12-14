// Muvekkil: Büronun müvekkili (gerçek kişi veya şirket). Kişi bilgilerine ek olarak adres, kimlik/vergi bilgisi,
// vekâletname bilgileri ve vekâlet belgesi tutar.
public class Muvekkil extends Kisi {
    // Sonradan eklenen bilgiler. Dosyada bu sırayla yazılır; sıra değişmez, yeni alan yalnızca sona eklenir.
    public static final String[] EK_ALANLAR = { "Müvekkil Türü", "TCKN / VKN", "Vergi Dairesi", "Yetkili Kişi",
        "Vekâletname Noteri", "Vekâletname Tarihi", "Vekâletname Yevmiye No", "Vekâletname Bitiş Tarihi", "Durum" };

    private String adres;
    private String notlar;
    private String vekaletDosyasi; // "belgeler/..." biçiminde, veri klasörüne göre dosya yolu (boşsa belge yok)
    private String[] ekler = new String[EK_ALANLAR.length];      // EK_ALANLAR ile aynı sırada değerler

    public Muvekkil(int id, String adSoyad, String telefon, String eposta,
                    String adres, String notlar, String vekaletDosyasi) {
        super(id, adSoyad, telefon, eposta);
        this.adres = adres;
        this.notlar = notlar;
        this.vekaletDosyasi = vekaletDosyasi;
        for (int i = 0; i < ekler.length; i++) {
            ekler[i] = "";
        }
    }

    public String getAdres() { return adres; }
    public String getNotlar() { return notlar; }
    public String getVekaletDosyasi() { return vekaletDosyasi; }
    public void setAdres(String adres) { this.adres = adres; }
    public void setNotlar(String notlar) { this.notlar = notlar; }
    public void setVekaletDosyasi(String vekaletDosyasi) { this.vekaletDosyasi = vekaletDosyasi; }

    // Ek bilgiyi adıyla okur; tanınmayan ad için "" döner
    public String ekOku(String ad) {
        for (int i = 0; i < EK_ALANLAR.length; i++) {
            if (EK_ALANLAR[i].equals(ad)) {
                return ekler[i];
            }
        }
        return "";
    }

    public void ekYaz(String ad, String deger) {
        for (int i = 0; i < EK_ALANLAR.length; i++) {
            if (EK_ALANLAR[i].equals(ad)) {
                ekler[i] = deger;
            }
        }
    }

    // Vekâlet belgesi eklenmiş mi?
    public boolean vekaletVarMi() {
        return !vekaletDosyasi.isEmpty();
    }

    // Müvekkil hâlâ çalışılan biri mi? (durumu yazılmamış eski kayıtlar aktif sayılır)
    public boolean aktifMi() {
        return !ekOku("Durum").equals("Pasif");
    }

    // Müvekkil bilgilerini .dat dosyasına yazılacak tek satıra çevirir.
    public String satir() {
        String[] alanlar = new String[7 + ekler.length];
        alanlar[0] = "" + getId();
        alanlar[1] = getAdSoyad();
        alanlar[2] = getTelefon();
        alanlar[3] = getEposta();
        alanlar[4] = adres;
        alanlar[5] = notlar;
        alanlar[6] = vekaletDosyasi;
        for (int i = 0; i < ekler.length; i++) {
            alanlar[7 + i] = ekler[i];
        }
        return Veri.birlestir(alanlar);
    }
}
