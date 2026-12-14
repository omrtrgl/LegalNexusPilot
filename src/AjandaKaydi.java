// AjandaKaydi: Takvimden eklenen hatırlatma, duruşma, son süre veya izin kaydı.
// Her ajanda kaydı aynı zamanda bir görevdir (Gorev'den türer): sorumlusu, kontrol listesi, dosyaları, alarmı ve durumu
// Gorev sınıfındadır. Burada yalnızca tür bilgisi eklenir. Kayıt bu sayede kopyalanmadan
// hem Takvim hem Görevler ekranında görünür.
public class AjandaKaydi extends Gorev {
    private String tur;         // "Not / Alarm", "Duruşma", "Son Süre", "İzin"

    // Kaydı oluşturan kişi başlangıçta sorumlunun kendisidir; başkasına atanırsa setOlusturan ile değiştirilir.
    // gorsel: eski sürümdeki tek fotoğrafın yolu; artık diğer dosyalarla birlikte ekler listesinde tutulur.
    public AjandaKaydi(int id, String tarih, String saat, String tur, String baslik, String aciklama,
                       String sorumlu, String durum, String gorsel, int alarmDakika, boolean alarmCaldi) {
        super(id, "AJ-" + id, baslik, aciklama, sorumlu, sorumlu, tarih, saat, durumCevir(durum), "");
        this.tur = tur;
        setAlarmDakika(alarmDakika);
        setAlarmCaldi(alarmCaldi);
        setEkler(gorsel);
    }

    // Eski sürümün durum adlarını görevlerle ortak adlara çevirir
    private static String durumCevir(String durum) {
        switch (durum) {
            case "Bekliyor":
                return "Aktif";
            case "Yapıldı":
                return "Tamamlandı";
            case "Yapılmadı":
                return "Tamamlanmadı";
            default:
                return durum;
        }
    }

    public String getTur() { return tur; }

    // 9. alan eski sürümdeki fotoğraf yoluydu; sıra bozulmasın diye boş bırakılır
    public String satir() {
        return Veri.birlestir(new String[] { "" + getId(), getTarih(), getSaat(), tur, getBaslik(), getAciklama(),
                getSorumlu(), getDurum(), "", "" + getAlarmDakika(), isAlarmCaldi() ? "1" : "0",
                getOlusturan(), getKontrolListesi(), getEkler(), getOnem(), getOlusturma(), getYinele(), getYapan(),
                getAtama(), getYapilma() });
    }
}
