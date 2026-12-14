import java.time.LocalDate;
import java.util.ArrayList;

// DosyaKaydi: Alanları belirlenmiş modüllerin (İcra, Dava, Haciz, Dosya Muhasebesi, Makbuz,
// Toplu Takip, Toplu Talep) ortak kaydı. Her modülün alanları farklı olduğu için değerler "alan adı - değer" çiftleri
// olarak tutulur; hangi modülde hangi alanların bulunduğu Alanlar sınıfında yazar.
// Örnek: kayit.oku("Dosya No") -> "2026/1254"
public class DosyaKaydi extends Kayit {
    private int modulNo;                // Ekran numarası (örnek 4 = İcra Dosyaları)
    private String ekleyen;             // Kaydı ekleyenin kullanıcı adı
    private String zaman;               // Eklendiği an, "2026-12-13 14:05:30"
    private ArrayList<String> adlar = new ArrayList<>();       // Alan adları
    private ArrayList<String> degerler = new ArrayList<>();    // Aynı sıradaki alanın değeri

    public DosyaKaydi(int id, int modulNo, String ekleyen, String zaman) {
        super(id);
        this.modulNo = modulNo;
        this.ekleyen = ekleyen;
        this.zaman = zaman;
    }

    public int getModulNo() { return modulNo; }
    public String getEkleyen() { return ekleyen; }
    public void setEkleyen(String ekleyen) { this.ekleyen = ekleyen; }
    public String getZaman() { return zaman; }

    // Alanın değerini verir; alan boşsa veya hiç yazılmamışsa "" döner
    public String oku(String ad) {
        int sira = adlar.indexOf(ad);
        return sira < 0 ? "" : degerler.get(sira);
    }

    // Alana değer yazar. Boş değer saklanmaz, varsa alan silinir.
    public void yaz(String ad, String deger) {
        int sira = adlar.indexOf(ad);
        if (sira >= 0) {
            adlar.remove(sira);
            degerler.remove(sira);
        }
        if (!deger.isEmpty()) {
            adlar.add(ad);
            degerler.add(deger);
        }
    }

    // Kaydın kendisinde ve başka kayıtlara verdiği bağlarda ("#12", "57;2026-12-20;10:30") geçen en büyük numara.
    // Bağlı kayıt silinmiş olsa bile numarası yeni bir kayda verilmesin diye kullanılır.
    public int enBuyukNumara() {
        int enBuyuk = getId();
        for (int i = 0; i < adlar.size(); i++) {
            String no = degerler.get(i).split(";")[0].replace("#", "");
            boolean bagMi = adlar.get(i).startsWith("_") || degerler.get(i).startsWith("#");
            if (bagMi && no.matches("\\d{1,9}")) {
                enBuyuk = Math.max(enBuyuk, Integer.parseInt(no));
            }
        }
        return enBuyuk;
    }

    // Para, oran ve gün sayısı alanları için: boş veya bozuk değer 0 sayılır
    public double sayi(String ad) {
        try {
            return Double.parseDouble(oku(ad));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Tarih alanları "2026-12-13" biçiminde saklanır; boş veya bozuksa null döner
    public LocalDate tarih(String ad) {
        try {
            return LocalDate.parse(oku(ad));
        } catch (Exception e) {
            return null;
        }
    }

    // Başka bir kaydın bütün alanlarını bu kayda kopyalar (form "Kaydet" denmeden asıl kaydı değiştirmesin diye kullanılır)
    public void alanlariAl(DosyaKaydi kaynak) {
        adlar = new ArrayList<>(kaynak.adlar);
        degerler = new ArrayList<>(kaynak.degerler);
    }

    // Aynı numara ve alanlarla yeni bir nesne
    public DosyaKaydi kopya() {
        DosyaKaydi k = new DosyaKaydi(getId(), modulNo, ekleyen, zaman);
        k.alanlariAl(this);
        return k;
    }

    // İki kaydın farklı olan alanlarının adları (denetim kaydında neyin değiştiği yazsın diye)
    public String degisenler(DosyaKaydi eski) {
        ArrayList<String> hepsi = new ArrayList<>(adlar);
        for (String ad : eski.adlar) {
            if (!hepsi.contains(ad)) {
                hepsi.add(ad);
            }
        }
        String sonuc = "";
        for (String ad : hepsi) {
            if (!ad.startsWith("_") && !oku(ad).equals(eski.oku(ad))) {
                sonuc += (sonuc.isEmpty() ? "" : ", ") + ad;
            }
        }
        return sonuc;
    }

    // Bütün alanlarda arama: aranan metin herhangi birinde geçiyor mu? "_" ile başlayan gizli alanlara bakılmaz.
    public boolean iceriyorMu(String aranan) {
        for (int i = 0; i < adlar.size(); i++) {
            if (!adlar.get(i).startsWith("_") && Veri.kucuk(degerler.get(i)).contains(aranan)) {
                return true;
            }
        }
        return false;
    }

    // Dosya satırı: numara, modül, ekleyen, zaman ve ardından "ad, değer" çiftleri
    public String satir() {
        String[] alanlar = new String[4 + adlar.size() * 2];
        alanlar[0] = "" + getId();
        alanlar[1] = "" + modulNo;
        alanlar[2] = ekleyen;
        alanlar[3] = zaman;
        for (int i = 0; i < adlar.size(); i++) {
            alanlar[4 + i * 2] = adlar.get(i);
            alanlar[5 + i * 2] = degerler.get(i);
        }
        return Veri.birlestir(alanlar);
    }

    // satir() işleminin tersi: dosyadan okunan alanlardan kayıt oluşturur
    public static DosyaKaydi satirdan(String[] p) {
        DosyaKaydi k = new DosyaKaydi(Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2], p[3]);
        for (int i = 4; i + 1 < p.length; i += 2) {
            k.yaz(p[i], p[i + 1]);
        }
        return k;
    }
}
