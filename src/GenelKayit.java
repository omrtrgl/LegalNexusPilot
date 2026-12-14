// GenelKayit: Ayrıntılı alanları henüz belirlenmemiş modüllerin (İcra, Dava, Bordro, Makbuz vb.)
// ortak temel kaydı. Hangi modüle ait olduğu "modulNo" ile ayrılır.
public class GenelKayit extends Kayit {
    private int modulNo;      // Ekran numarası (örnek 14 = Makbuz)
    private String baslik;
    private String tarih;     // "2026-12-12"
    private double tutar;     // Finans modüllerinde kullanılır, diğerlerinde 0
    private String aciklama;
    private String ekleyen;

    public GenelKayit(int id, int modulNo, String baslik, String tarih, double tutar, String aciklama, String ekleyen) {
        super(id);
        this.modulNo = modulNo;
        this.baslik = baslik;
        this.tarih = tarih;
        this.tutar = tutar;
        this.aciklama = aciklama;
        this.ekleyen = ekleyen;
    }

    public int getModulNo() { return modulNo; }
    public String getBaslik() { return baslik; }
    public String getTarih() { return tarih; }
    public double getTutar() { return tutar; }
    public String getAciklama() { return aciklama; }
    public String getEkleyen() { return ekleyen; }
    public void setEkleyen(String ekleyen) { this.ekleyen = ekleyen; }

    public String satir() {
        return Veri.birlestir(new String[] { "" + getId(), "" + modulNo, baslik, tarih, "" + tutar, aciklama, ekleyen });
    }
}
