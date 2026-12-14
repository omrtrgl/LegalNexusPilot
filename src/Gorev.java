import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Gorev: Ekip içi iş emri. Durumları: "Aktif", "Onay Bekliyor", "Tamamlandı", "Tamamlanmadı".
// Görevler ayrıca takvime kopyalanmaz; Takvim ekranı aktif görevleri doğrudan bu listeden okur.
// Böylece görev ile takvim her zaman senkron kalır ve "Geri Al" yapılınca görev
// eski tarih/saat bilgisiyle takvimde kendiliğinden yeniden görünür (mükerrer kayıt oluşmaz).
public class Gorev extends Kayit {
    private String isEmriNo;        // Otomatik üretilir, örnek: IE-2026-0001
    private String baslik;
    private String aciklama;
    private String sorumlu;         // Görevi yapacak kullanıcının kullanıcı adı
    private String olusturan;
    private String tarih;           // Son tarih, "2026-12-12"
    private String saat;            // "09:30"
    private String durum;
    private String kontrolListesi;  // Her satır bir madde: "[x] Dilekçe yazıldı" veya "[ ] Harç yatırıldı"
    private String ekler = "";      // Eklenen dosyaların yolları, her satırda bir tane: "belgeler/gorev_12_1_sozlesme.pdf"
    private String onem = "Normal";              // Veri.ONEM_DERECELERI içinden biri
    private String yinele = "Yinelenmez";        // Veri.YINELEME içinden biri
    private String olusturma = LocalDate.now().toString();   // Oluşturulduğu gün; eski kayıtlarda bilinmez ("")
    private int alarmDakika = -1;                // Son tarihten kaç dakika önce anımsatılacak (-1 = anımsatma yok)
    private String yapan = "";      // İşi gerçekten yapan kişi; sorumludan farklı olabilir. "Yapıldı" denmediyse ""
    private String atama = Veri.simdi();         // Sorumluya verildiği an, "2026-12-13 14:05:30"; eski kayıtlarda bilinmez ("")
    private String yapilma = "";                 // "Yapıldı" veya "Yapılmadı" dendiği an; görev hâlâ açıksa ""
    private boolean alarmCaldi = false;          // Bir kez çaldıysa tekrar çalmasın diye

    public Gorev(int id, String isEmriNo, String baslik, String aciklama, String sorumlu, String olusturan,
                 String tarih, String saat, String durum, String kontrolListesi) {
        super(id);
        this.isEmriNo = isEmriNo;
        this.baslik = baslik;
        this.aciklama = aciklama;
        this.sorumlu = sorumlu;
        this.olusturan = olusturan;
        this.tarih = tarih;
        this.saat = saat;
        // Dosyada tanınmayan bir durum yazıyorsa görev "Aktif" sayılır; yoksa hiçbir bölümde görünmez, gözden kaçardı
        boolean taniniyor = durum.equals("Onay Bekliyor") || durum.equals("Tamamlandı") || durum.equals("Tamamlanmadı");
        this.durum = taniniyor ? durum : "Aktif";
        this.kontrolListesi = kontrolListesi;
    }

    public String getIsEmriNo() { return isEmriNo; }
    public String getBaslik() { return baslik; }
    public String getAciklama() { return aciklama; }
    public String getSorumlu() { return sorumlu; }
    public String getOlusturan() { return olusturan; }
    public String getTarih() { return tarih; }
    public String getSaat() { return saat; }
    public String getDurum() { return durum; }
    public String getKontrolListesi() { return kontrolListesi; }
    public void setBaslik(String baslik) { this.baslik = baslik; }
    public void setAciklama(String aciklama) { this.aciklama = aciklama; }
    public void setSorumlu(String sorumlu) { this.sorumlu = sorumlu; }
    public void setOlusturan(String olusturan) { this.olusturan = olusturan; }
    public void setTarih(String tarih) { this.tarih = tarih; }
    public void setSaat(String saat) { this.saat = saat; }
    public void setDurum(String durum) {
        this.durum = durum;
        if (durum.equals("Aktif") || durum.equals("Tamamlanmadı")) {
            yapan = "";            // İş yapılmamış sayılır: yapan ve yapılma zamanı da silinir ("Yapılmadı" anını Veri.gorevIslemi yazar)
            yapilma = "";
        }
    }
    public String getYapan() { return yapan; }
    public void setYapan(String yapan) { this.yapan = yapan; }
    public String getYapilma() { return yapilma; }
    public void setYapilma(String yapilma) { this.yapilma = yapilma; }
    public String getAtama() { return atama; }
    public void setAtama(String atama) { this.atama = atama; }

    // Görevi başka birine verir. Kişi gerçekten değiştiyse atama zamanı da yenilenir.
    public void sorumluDegistir(String yeniSorumlu) {
        if (!sorumlu.equals(yeniSorumlu)) {
            sorumlu = yeniSorumlu;
            atama = Veri.simdi();
        }
    }
    public void setKontrolListesi(String kontrolListesi) { this.kontrolListesi = kontrolListesi; }

    public String getEkler() { return ekler; }
    public void setEkler(String ekler) { this.ekler = ekler; }
    public String getOnem() { return onem; }
    public void setOnem(String onem) { this.onem = onem; }
    public String getYinele() { return yinele; }
    public void setYinele(String yinele) { this.yinele = yinele; }
    public String getOlusturma() { return olusturma; }
    public void setOlusturma(String olusturma) { this.olusturma = olusturma; }
    public int getAlarmDakika() { return alarmDakika; }
    public void setAlarmDakika(int alarmDakika) { this.alarmDakika = alarmDakika; }
    public boolean isAlarmCaldi() { return alarmCaldi; }
    public void setAlarmCaldi(boolean alarmCaldi) { this.alarmCaldi = alarmCaldi; }

    // Görev bitince yenisi oluşturulacak mı?
    public boolean yineleniyorMu() {
        return !yinele.equals("Yinelenmez");
    }

    // Son tarih ve saat
    public LocalDateTime olayZamani() {
        return LocalDateTime.of(LocalDate.parse(tarih), LocalTime.parse(saat));
    }

    // Alarm (anımsatma) çalmalı mı? Tetikleyici - koşul - sonuç mantığı:
    // Koşul 1: alarm kurulmuş ve daha önce çalmamış olmalı
    // Koşul 2: kayıt hâlâ "Aktif" durumda olmalı
    // Koşul 3: alarm zamanı gelmiş ama olayın üzerinden 1 saatten fazla geçmemiş olmalı
    //          (program günlerce kapalı kaldıysa eski alarmlar birden çalmasın)
    public boolean alarmCalmaliMi(LocalDateTime simdi) {
        if (alarmDakika < 0 || alarmCaldi || !durum.equals("Aktif")) {
            return false;
        }
        LocalDateTime alarmZamani = olayZamani().minusMinutes(alarmDakika);
        return !simdi.isBefore(alarmZamani) && simdi.isBefore(olayZamani().plusHours(1));
    }

    // Henüz çalmamış ve zamanı gelmemiş alarm mı? ("Aktif Alarm" sayacı için)
    public boolean aktifAlarmMi(LocalDateTime simdi) {
        return alarmDakika >= 0 && !alarmCaldi && durum.equals("Aktif") && simdi.isBefore(olayZamani());
    }

    // Ekli dosyaların yollarını dizi olarak verir (ek yoksa boş dizi döner)
    public String[] ekYollari() {
        if (ekler.isEmpty()) {
            return new String[0];
        }
        return ekler.split("\n");
    }

    // Listeye bir dosya yolu ekler
    public void ekEkle(String yol) {
        ekler = ekler.isEmpty() ? yol : ekler + "\n" + yol;
    }

    // Bir dosya yolunu listeden çıkarır
    public void ekCikar(String yol) {
        String yeni = "";
        for (String y : ekYollari()) {
            if (!y.equals(yol)) {
                yeni += (yeni.isEmpty() ? "" : "\n") + y;
            }
        }
        ekler = yeni;
    }

    // Formda her satıra bir madde yazılan metni kontrol listesine çevirir: boş satırlar atılır, başa "[ ] " konur.
    // eskiListe'de işaretli olan ve metni değişmeyen maddelerin işareti korunur (yeni görevde eskiListe "" verilir).
    public static String kontrolListesiYap(String metin, String eskiListe) {
        String liste = "";
        for (String s : metin.split("\n")) {
            String madde = s.trim();
            if (!madde.isEmpty()) {
                boolean isaretli = ("\n" + eskiListe + "\n").contains("\n[x] " + madde + "\n");
                liste += (liste.isEmpty() ? "" : "\n") + (isaretli ? "[x] " : "[ ] ") + madde;
            }
        }
        return liste;
    }

    // Kontrol listesini satırlara ayırır (boş liste için boş dizi döner)
    public String[] maddeler() {
        if (kontrolListesi.trim().isEmpty()) {
            return new String[0];
        }
        return kontrolListesi.split("\n");
    }

    // Toplam madde sayısı
    public int kontrolSayisi() {
        return maddeler().length;
    }

    // İşaretlenmiş ([x]) madde sayısı
    public int tamamlananKontrol() {
        int sayac = 0;
        for (String m : maddeler()) {
            if (m.startsWith("[x]")) {
                sayac++;
            }
        }
        return sayac;
    }

    // Görev takvimde görünmeli mi? Yalnızca sonuçlanmamış görevler görünür.
    public boolean takvimdeGorunurMu() {
        return durum.equals("Aktif") || durum.equals("Onay Bekliyor");
    }

    // Görev üzerindeki bütün durum değişiklikleri bu metottan geçer (onay akışı).
    // yetkili: işlemi yapan kişi görevi oluşturan kişi veya Kurucu Avukat ise true (bkz. Veri.sonuclandirabilirMi)
    // Başarılıysa "" döner, kurala aykırıysa kullanıcıya gösterilecek hata mesajını döner.
    public String islemYap(String islem, boolean yetkili) {
        switch (islem) {
            case "Yapıldı":
                // Yetkili kişi (oluşturan veya Kurucu Avukat) doğrudan sonuçlandırır, diğerleri onun onayına gönderir
                if (!takvimdeGorunurMu()) {
                    return "Görev zaten sonuçlandırılmış.";
                }
                if (tamamlananKontrol() < kontrolSayisi()) {
                    return "Önce kontrol listesindeki bütün maddeleri işaretleyin ("
                            + tamamlananKontrol() + "/" + kontrolSayisi() + ").";
                }
                if (!yetkili && durum.equals("Onay Bekliyor")) {
                    return "Görev zaten onay bekliyor.";
                }
                durum = yetkili ? "Tamamlandı" : "Onay Bekliyor";
                return "";
            case "Onayla":
                if (!yetkili) {
                    return "Görevi yalnızca oluşturan kişi veya Kurucu Avukat onaylayabilir.";
                }
                if (!durum.equals("Onay Bekliyor")) {
                    return "Yalnızca onay bekleyen görev onaylanabilir.";
                }
                durum = "Tamamlandı";      // Takvimden kalkar, Tamamlananlar'a geçer
                return "";
            case "Reddet":
                if (!yetkili) {
                    return "Görevi yalnızca oluşturan kişi veya Kurucu Avukat reddedebilir.";
                }
                if (!durum.equals("Onay Bekliyor")) {
                    return "Yalnızca onay bekleyen görev reddedilebilir.";
                }
                setDurum("Aktif");         // Yeniden çalışılmak üzere aktife döner
                return "";
            case "Yapılmadı":
                if (!yetkili) {
                    return "Görevi yalnızca oluşturan kişi veya Kurucu Avukat yapılmadı olarak kapatabilir.";
                }
                if (!takvimdeGorunurMu()) {
                    return "Görev zaten sonuçlandırılmış.";
                }
                setDurum("Tamamlanmadı");  // Takvimden kalkar, Tamamlanmayanlar'a geçer
                return "";
            case "Geri Al":
                if (!yetkili) {
                    return "Görevi yalnızca oluşturan kişi veya Kurucu Avukat geri alabilir.";
                }
                if (takvimdeGorunurMu()) {
                    return "Görev zaten aktif.";
                }
                setDurum("Aktif");         // Tarih ve saat hiç silinmediği için takvime aynen geri döner
                return "";
            default:
                return "Bilinmeyen işlem: " + islem;
        }
    }

    // Kontrol listesindeki bir maddeyi işaretler veya işareti kaldırır
    public void maddeAyarla(int sira, boolean tamam) {
        String[] liste = maddeler();
        String yeni = "";
        for (int i = 0; i < liste.length; i++) {
            String metin = liste[i].substring(3).trim();   // "[x] " kısmını atıp madde metnini al
            if (i == sira) {
                liste[i] = (tamam ? "[x] " : "[ ] ") + metin;
            }
            yeni += liste[i];
            if (i < liste.length - 1) {
                yeni += "\n";
            }
        }
        kontrolListesi = yeni;
    }

    public String satir() {
        return Veri.birlestir(new String[] { "" + getId(), isEmriNo, baslik, aciklama, sorumlu, olusturan,
                tarih, saat, durum, kontrolListesi, ekler, onem, olusturma, "" + alarmDakika, alarmCaldi ? "1" : "0", yinele, yapan,
                atama, yapilma });
    }
}
