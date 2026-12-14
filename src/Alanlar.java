import java.time.LocalDate;
import java.util.ArrayList;

// Alanlar: İcra, Dava, Haciz, Müvekkil, Personel ve İzin, Bordro, Dosya Muhasebesi, Makbuz,
// Büro Giderleri, Toplu Takip, Toplu Talep, Yetki Belgesi ve Mazeret Dilekçesi ekranlarının alan listesi. Yeni bir bilgi gerektiğinde yalnızca buradaki listeye bir satır eklenir;
// form, dosyaya kayıt ve Excel kendiliğinden ona göre çalışır. Kurallar DosyaKurallari sınıfındadır.
// Her alan: { ad, tür, ipucu, ek }. Türler: metin, tarih, saat, para, oran, sayi, kimlik, iban, uzun (çok satır), kisi, muvekkil,
// dosya (ek: modül numarası), personel, belge (ek: buton adları; bkz. BelgeKutusu) ve secim (ek: seçenekler). Sondaki * zorunlu demektir. "bolum" form içindeki başlıktır.
public class Alanlar {
    public static final String TAKIP_TURLERI = "İlamsız takip (Örnek 7)|Kambiyo senedi - haciz (Örnek 10)|İlamlı takip (Örnek 4-5)"
            + "|Kira alacağı ve tahliye (Örnek 13)|Kira süresi sonu tahliye (Örnek 14)|Taşınır rehni - ilamsız (Örnek 8)"
            + "|İpotek - ilamsız (Örnek 9)|İpotek - ilamlı (Örnek 6)|Teslim / tahliye - ilamlı (Örnek 2)|İflas yolu - adi (Örnek 11)"
            + "|İflas yolu - kambiyo (Örnek 12)|Diğer";
    public static final String FAIZ_TURLERI = "Yasal faiz|Ticari temerrüt (avans) faizi|Sabit oran|Faiz yok";
    public static final String ICRA_DURUMLARI = "Takip açıldı|Tebligat bekleniyor|İtiraz edildi|Kesinleşti|Haciz aşamasında|Satış aşamasında"
            + "|Taahhüt / taksit|İşlemden kaldırıldı|İnfaz / kapandı";
    public static final String DAVA_DURUMLARI = "Hazırlık|Derdest|Karar çıktı|İstinafta|Temyizde|Kesinleşti|Kapandı";
    public static final String HACIZ_DURUMLARI = "Talep edildi|Haciz konuldu|Cevap bekleniyor|Olumsuz cevap|Kıymet takdirinde|Satış istendi"
            + "|Satıldı|Kaldırıldı / düştü";
    public static final String HAREKET_TURLERI = "Masraf|Masraf avansı (müvekkilden)|Borçludan tahsilat|Vekâlet ücreti tahsilatı|Müvekkile ödeme";
    public static final String MAKBUZ_DURUMLARI = "Taslak|Kesildi|İptal";
    public static final String TALEP_TURLERI = "Haciz talebi|Banka haczi (89/1)|Maaş haczi|Araç haczi ve sorgusu|Taşınmaz haczi ve sorgusu"
            + "|SGK sorgusu|Adres (MERNİS) sorgusu|Yeniden tebligat|Tebligat Kanunu m.21/2 tebligat|Takibin kesinleştirilmesi|Kıymet takdiri"
            + "|Satış talebi|Dosyanın yenilenmesi|Haczin kaldırılması|Ödeme / reddiyat|Dosyanın kapatılması|Diğer";
    public static final String IZIN_TURLERI = "Yıllık ücretli izin|Evlilik izni|Evlat edinme izni|Ölüm izni|Babalık izni|Doğum izni (anne)|"
            + "Çocuğun tedavisi izni|Sağlık raporu|Yol izni (ücretsiz)|Ücretsiz izin|Diğer";
    public static final String PERSONEL_DURUMLARI = "Çalışıyor|İzinli|Pasif|Ayrıldı";
    public static final String BORDRO_DURUMLARI = "Taslak|Kesinleşti|Ödendi";
    public static final String GIDER_TURLERI = "Kira|Aidat|Elektrik|Su|Doğal gaz|İnternet ve telefon|Kırtasiye|Yazılım ve abonelik|Baro ve meslek gideri"
            + "|Vergi ve harç|Ulaşım|Ağırlama|Bakım ve onarım|Demirbaş|Diğer";
    public static final String YETKI_DURUMLARI = "Taslak|İmzalandı|Kullanımdan kaldırıldı";
    public static final String MAZERET_DURUMLARI = "Taslak|Sunuldu|Kabul edildi|Reddedildi";
    public static final String TALEP_DURUMLARI = "Hazırlandı|Gönderildi|Kabul edildi|Reddedildi|Eksik / düzeltilecek";

    private static final String[][] ICRA = {
        { "Takip Bilgileri", "bolum", "", "" },
        { "İcra Dairesi", "metin*", "Örnek: İstanbul 5. İcra Dairesi", "" },
        { "Dosya No", "metin*", "Örnek: 2026/1254", "" },
        { "Takip Türü", "secim*", "", TAKIP_TURLERI },
        { "Takip Tarihi", "tarih*", "Takip sonrası faiz bu tarihten başlar", "" },
        { "Durum", "secim", "", ICRA_DURUMLARI },
        { "Kapanış Tarihi", "tarih", "Borç bitince veya dosya kapanınca kendiliğinden dolar", "" },
        { "Sorumlu", "kisi", "", "" },
        { "Taraflar", "bolum", "", "" },
        { "Müvekkil", "muvekkil", "Müvekkiller ekranında kayıtlı kişi", "" },
        { "Müvekkil Sıfatı", "secim", "", "Alacaklı|Borçlu" },
        { "Borçlu Vekili", "metin", "", "" },
        { "Alacaklı", "metin*", "", "" },
        { "Alacaklı TCKN / VKN", "kimlik", "10 veya 11 rakam", "" },
        { "Borçlu Telefonu", "metin", "", "" },
        { "Borçlu", "metin*", "", "" },
        { "Borçlu TCKN / VKN", "kimlik", "10 veya 11 rakam", "" },
        { "Borçlu Adresi", "metin", "Tebligat adresi", "" },
        { "Alacak ve Faiz", "bolum", "", "" },
        { "Asıl Alacak", "para*", "", "" },
        { "Diğer Alacak Kalemleri", "para", "Protesto, komisyon, BSMV gibi", "" },
        { "Alacağın Dayanağı", "metin", "Fatura, senet, ilam numarası ve tarihi", "" },
        { "Takip Öncesi Faiz", "secim*", "", FAIZ_TURLERI + "|Elle tutar gireceğim" },
        { "Faiz Başlangıç Tarihi", "tarih", "Vade veya temerrüt tarihi", "" },
        { "Takip Öncesi Sabit Oran (%)", "oran", "Yalnızca \"Sabit oran\" seçildiyse", "" },
        { "İşlemiş Faiz Tutarı", "para", "Yalnızca \"Elle tutar gireceğim\" seçildiyse", "" },
        { "Takip Sonrası Faiz", "secim*", "Takip tarihinden sonra işleyecek faiz", FAIZ_TURLERI },
        { "Takip Sonrası Sabit Oran (%)", "oran", "Yalnızca \"Sabit oran\" seçildiyse", "" },
        { "Masraf, Vekâlet Ücreti ve Harç", "bolum", "", "" },
        { "Başvurma Harcı", "para", "Yeni kayıtta tarifeden gelir", "" },
        { "Vekâlet Suret Harcı", "para", "Yeni kayıtta tarifeden gelir", "" },
        { "Diğer Masraflar", "para", "Sonradan çıkanları Dosya Muhasebesi'ne girin", "" },
        { "Vekâlet Ücreti", "secim", "Tarife: takip çıkışı üzerinden", "Tarifeye göre|Ödeme süresinde ödendi (3/4)|Elle tutar gireceğim|Yok" },
        { "Vekâlet Ücreti Tutarı", "para", "Yalnızca \"Elle tutar gireceğim\" seçildiyse", "" },
        { "Tahsil Harcı Aşaması", "secim", "Oran, paranın ödendiği aşamaya göre değişir", KapakHesabi.HARC_ASAMALARI },
        { "Tebligat", "bolum", "", "" },
        { "Tebligat Durumu", "secim", "", "Hazırlanmadı|Gönderildi|Tebliğ edildi|İade edildi|Yeniden gönderilecek" },
        { "Tebligat Barkodu", "metin", "PTT takip barkodu", "" },
        { "Tebligat Gideri", "para", "", "" },
        { "Tebliğ Tarihi", "tarih", "İtiraz süresi bu tarihten hesaplanır", "" },
        { "Kesinleşme Tarihi", "tarih", "", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] DAVA = {
        { "Dava Bilgileri", "bolum", "", "" },
        { "Mahkeme", "metin*", "Örnek: İstanbul 3. Asliye Hukuk Mahkemesi", "" },
        { "Esas No", "metin*", "Örnek: 2026/215", "" },
        { "Karar No", "metin", "Örnek: 2026/480", "" },
        { "Dava Türü", "secim*", "", "Alacak|Tazminat|İtirazın iptali|Menfi tespit / istirdat|Tapu iptali ve tescil|Kira / tahliye|Boşanma"
            + "|Velayet / nafaka|Miras|İş (işçilik alacağı)|İşe iade|Tüketici|Ticari dava|Ceza davası|İdari dava|Vergi davası|İcra mahkemesi|Diğer" },
        { "Dava Konusu", "metin", "", "" },
        { "Dava Tarihi", "tarih*", "", "" },
        { "Dava Değeri", "para", "", "" },
        { "Durum", "secim", "", DAVA_DURUMLARI },
        { "Sorumlu", "kisi", "", "" },
        { "Taraflar", "bolum", "", "" },
        { "Müvekkil", "muvekkil", "Müvekkiller ekranında kayıtlı kişi", "" },
        { "Müvekkil Sıfatı", "secim", "", "Davacı|Davalı|Sanık|Şüpheli|Katılan / müşteki|İhbar olunan|Feri müdahil|Diğer" },
        { "Karşı Taraf Vekili", "metin", "", "" },
        { "Davacı", "metin*", "Ceza davasında katılan / müşteki", "" },
        { "Davalı", "metin*", "Ceza davasında sanık", "" },
        { "Arabuluculuk Dosya No", "metin", "Dava şartı arabuluculuk varsa", "" },
        { "Duruşma", "bolum", "", "" },
        { "Sonraki Duruşma", "tarih", "Takvime \"Duruşma\" olarak eklenir", "" },
        { "Duruşma Saati", "saat", "SS:DD, örnek 10:30", "" },
        { "Duruşma Notu", "metin", "Salon, hazırlanacak evrak gibi", "" },
        { "Karar ve Kanun Yolu", "bolum", "", "" },
        { "Karar Tarihi", "tarih", "", "" },
        { "Gerekçeli Karar Tebliği", "tarih", "", "" },
        { "Kanun Yolu", "secim", "", "Yok|İstinaf (hukuk)|Temyiz (hukuk)|İstinaf (ceza)|Temyiz (ceza)|İstinaf (idari yargı)|Temyiz (idari yargı)" },
        { "Kanun Yolu Son Günü", "tarih", "Boşsa tebliğden hesaplanır, takvime eklenir", "" },
        { "Üst Mahkeme ve Dosya No", "metin", "", "" },
        { "Kesinleşme Tarihi", "tarih", "", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] HACIZ = {
        { "Haciz Bilgileri", "bolum", "", "" },
        { "Dosya", "dosya*", "İcra dosyası", "4" },
        { "Haciz Türü", "secim*", "", "Banka hesabı|Üçüncü kişideki alacak|Maaş / ücret|Araç|Taşınmaz|Taşınır (menkul)|Şirket hissesi"
            + "|Marka / patent|İhtiyati haciz|Diğer" },
        { "Durum", "secim", "", HACIZ_DURUMLARI },
        { "Muhatap Kurum / Kişi", "metin", "Banka, işveren, tapu veya trafik müdürlüğü", "" },
        { "Haczedilen Mal / Hak", "metin", "Plaka, ada-parsel, hesap gibi", "" },
        { "Haciz Miktarı", "para", "", "" },
        { "Talep Tarihi", "tarih", "", "" },
        { "Haciz Tarihi", "tarih", "Satış isteme süresi bu tarihten başlar", "" },
        { "Satış İsteme Son Günü", "tarih", "Boşsa hacizden 1 yıl sonrası, takvime eklenir", "" },
        { "Haciz İhbarnamesi (İİK m.89)", "bolum", "", "" },
        { "İhbarname", "secim", "", "Yok|89/1|89/2|89/3" },
        { "İhbarname Tebliğ Tarihi", "tarih", "", "" },
        { "Cevap", "metin", "Kurumun veya üçüncü kişinin cevabı", "" },
        { "Kıymet Takdiri ve Satış", "bolum", "", "" },
        { "Kıymet Takdiri Tutarı", "para", "", "" },
        { "Satış Talep Tarihi", "tarih", "Girilince satış isteme süresi takipten çıkar", "" },
        { "Satış Tarihi", "tarih", "", "" },
        { "Sorumlu", "kisi", "", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] MUVEKKIL = {
        { "Kimlik ve İletişim", "bolum", "", "" },
        { "Müvekkil Türü", "secim", "", "Gerçek kişi|Tüzel kişi (şirket / kurum)" },
        { "Ad Soyad / Unvan", "metin*", "", "" },
        { "TCKN / VKN", "kimlik", "Gerçek kişide 11, şirkette 10 rakam", "" },
        { "Telefon", "metin", "10 veya 11 rakam, boşluksuz", "" },
        { "E-posta", "metin", "", "" },
        { "Durum", "secim", "", "Aktif|Pasif" },
        { "Vergi Dairesi", "metin", "Makbuz için gerekir", "" },
        { "Yetkili Kişi", "metin", "Şirketlerde görüşülen kişi", "" },
        { "Adres", "uzun", "", "" },
        { "Vekâletname", "bolum", "", "" },
        { "Vekâletname Noteri", "metin", "Örnek: Kadıköy 12. Noterliği", "" },
        { "Vekâletname Tarihi", "tarih", "", "" },
        { "Vekâletname Yevmiye No", "metin", "", "" },
        { "Vekâletname Bitiş Tarihi", "tarih", "Süresizse boş bırakın", "" },
        { "Vekâletname Dosyası", "belge", "", "Vekâlet Yükle|Vekâleti Aç|Vekâleti Sil" },
        { "Not", "uzun", "", "" } };

    private static final String[][] MUHASEBE = {
        { "Dosya Sorgulama", "bolum", "", "" },
        { "Dosya", "sorgu", "İcra veya dava dosyası", "" },
        { "Hesap Hareketi", "bolum", "", "" },
        { "Tarih", "tarih*", "", "" },
        { "İşlem Türü", "secim*", "", HAREKET_TURLERI },
        { "Tutar", "para*", "", "" },
        { "Müvekkil", "muvekkil", "Boşsa dosyanın müvekkili kullanılır", "" },
        { "Kalem", "metin", "Harç, tebligat, bilirkişi, keşif, yol gibi", "" },
        { "Ödeme Şekli", "secim", "", "Banka|Nakit|Kredi kartı|UYAP / Barokart|Diğer" },
        { "Belge No", "metin", "Dekont, makbuz veya alındı numarası", "" },
        { "Kapak Hesabına Ekle", "secim", "Yalnızca icra dosyasına yapılan masrafta kullanılır: masraf borçludan istenecek mi?", "Evet|Hayır" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] MAKBUZ = {
        { "Dosya Sorgulama", "bolum", "", "" },
        { "Dosya", "sorgu", "İcra veya dava dosyası", "" },
        { "Makbuz", "bolum", "", "" },
        { "Makbuz No", "metin*", "Seri ve sıra numarası", "" },
        { "Tarih", "tarih*", "", "" },
        { "Düzenleme Saati", "saat", "", "" },
        { "Durum", "secim", "", MAKBUZ_DURUMLARI },
        { "Müşteri", "bolum", "", "" },
        { "Müvekkil", "muvekkil", "Boş bırakılan müşteri bilgileri buradan alınır", "" },
        { "Müşteri Adı / Unvanı", "metin", "Boşsa müvekkilin adı", "" },
        { "Müşteri TCKN / VKN", "kimlik", "", "" },
        { "Müşteri Vergi Dairesi", "metin", "", "" },
        { "Müşteri Adresi", "metin", "", "" },
        { "Ücret", "bolum", "", "" },
        { "Hizmet Açıklaması", "metin*", "Örnek: 2026/215 E. vekâlet ücreti", "" },
        { "Tutar", "para*", "", "" },
        { "Tutar Türü", "secim", "Yazılan tutar hangisi?", "Brüt ücret|Net ücret (brüt - stopaj)|KDV dahil ücret" },
        { "Stopaj", "secim", "Müşteri stopaj yapmakla yükümlüyse %20", "%20|Yok" },
        { "KDV Oranı", "secim", "Aile, tüketici, çocuk mahkemesi işinde %10", "%20|%10|Yok" },
        { "Ödeme Şekli", "secim", "", "Banka|Nakit|Kredi kartı|Diğer" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] PERSONEL = {
        { "Kimlik ve İletişim", "bolum", "", "" },
        { "Ad Soyad", "sabit", "Yetkiler ve Erişim ekranından değişir", "" },
        { "T.C. Kimlik No", "kimlik", "11 haneli", "" },
        { "Doğum Tarihi", "tarih", "Yıllık izin süresi için gerekir", "" },
        { "Telefon", "metin", "", "" },
        { "E-posta", "metin", "", "" },
        { "Acil Durumda Aranacak", "metin", "Ad ve telefon", "" },
        { "Adres", "uzun", "", "" },
        { "İş Bilgileri", "bolum", "", "" },
        { "Görevi", "secim", "", PersonelKurallari.BELIRSIZ + "|Avukat|Stajyer avukat|Kâtip|Sekreter|Muhasebe|İdari personel|Diğer" },
        { "İşe Giriş Tarihi", "tarih", "Kıdem ve yıllık izin bu tarihten hesaplanır", "" },
        { "Brüt Aylık Ücret", "para", "Bordroya kendiliğinden yazılır", "" },
        { "Önceden Kullanılan İzin", "sayi", "Programdan önce kullanılmış yıllık izin günü", "" },
        { "İşten Ayrılış Tarihi", "tarih", "Önce hesabı Yetkiler ve Erişim ekranında pasif yapılmalıdır", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] IZIN = {
        { "İzin", "bolum", "", "" },
        { "Personel", "personel*", "", "" },
        { "İzin Türü", "secim", "", IZIN_TURLERI },
        { "Yakınlık", "secim", "Ölüm izninde kimin vefat ettiği", "|Ana|Baba|Eş|Kardeş|Çocuk" },
        { "Durum", "secim", "Kurucu Avukat veya tam yetkili onaylar", "Talep edildi|Onaylandı|Reddedildi" },
        { "Başlangıç Tarihi", "tarih*", "İznin ilk günü", "" },
        { "Bitiş Tarihi", "tarih*", "İznin son günü", "" },
        { "Cumartesi", "secim", "Büroda cumartesi çalışılmıyorsa ve sayılmayacağı kararlaştırıldıysa ikinciyi seçin", "İzin gününden sayılır|Sayılmaz" },
        { "Dinî Bayram Günü", "sayi", "İzinden düşülecek gün", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] BORDRO = {
        { "Dönem", "bolum", "", "" },
        { "Personel", "personel*", "", "" },
        { "Ay", "secim*", "", BordroHesabi.AYLAR },
        { "Yıl", "sayi*", "", "" },
        { "Durum", "secim", "", BORDRO_DURUMLARI },
        { "İşveren Prim İndirimi", "secim", "Prim borcu olmayan işveren için 5510 s.K. m.81/1-ı", "Uygulansın|Uygulanmasın" },
        { "Kazanç", "bolum", "", "" },
        { "Brüt Aylık Ücret", "para", "Personel seçilince personel kartından dolar", "" },
        { "Çalışılan Gün", "sayi", "İşe giriş, ayrılış ve ücretsiz izne göre dolar; tam ay 30 gündür", "" },
        { "Fazla Çalışma (Saat)", "oran", "Saati %50 zamlı hesaplanır", "" },
        { "Ek Ödeme", "para", "Prim, ikramiye (brüt)", "" },
        { "Önceki Ayların Matrahı", "para", "Boşsa programdaki önceki bordrolardan toplanır", "" },
        { "Kesintiler", "bolum", "", "" },
        { "Avans Kesintisi", "para", "", "" },
        { "İcra ve Diğer Kesinti", "para", "", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] GIDER = {
        { "Gider", "bolum", "", "" },
        { "Gider Adı", "metin*", "Örnek: Aralık ayı kirası", "" },
        { "Gider Türü", "secim*", "", GIDER_TURLERI },
        { "Tarih", "tarih*", "Fatura veya fiş tarihi", "" },
        { "Tutar", "para*", "KDV dahil ödenen tutar", "" },
        { "KDV Oranı", "secim", "", "%20|%10|%1|Yok" },
        { "Firma / Kişi", "metin", "Kime ödendi?", "" },
        { "Belge ve Ödeme", "bolum", "", "" },
        { "Belge Türü", "secim", "", "Fatura|Fiş|Serbest meslek makbuzu|Dekont|Belge yok" },
        { "Belge No", "metin", "", "" },
        { "Ödeme Şekli", "secim", "", "Banka|Nakit|Kredi kartı|Diğer" },
        { "Ödeme Durumu", "secim", "", "Ödendi|Ödenecek" },
        { "Son Ödeme Tarihi", "tarih", "Ödenecek giderde gerekir, takvime eklenir", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] YETKI_BELGESI = {
        { "Yetki Belgesi", "bolum", "", "" },
        { "Belge Tarihi", "tarih*", "", "" },
        { "Geçerlilik Bitişi", "tarih", "Süresizse boş bırakın", "" },
        { "Durum", "secim", "", YETKI_DURUMLARI },
        { "Yetki Veren Avukat", "bolum", "", "" },
        { "Yetki Veren", "metin*", "Vekâletnamedeki avukat", "" },
        { "Yetki Verenin Barosu", "metin", "Örnek: İstanbul Barosu", "" },
        { "Yetki Verenin Sicil No", "metin", "", "" },
        { "Yetkilendirilen Avukat", "bolum", "", "" },
        { "Yetki Verilen", "metin*", "", "" },
        { "Yetki Verilenin Barosu", "metin", "", "" },
        { "Yetki Verilenin Sicil No", "metin", "", "" },
        { "Vekâletname", "bolum", "", "" },
        { "Müvekkil", "muvekkil*", "Vekâletname bilgileri müvekkil kaydından alınır", "" },
        { "Dosya", "dosya", "Boşsa müvekkilin bütün işleri", "" },
        { "Tevkil Yetkisi", "secim*", "Vekâletnamede başkasını tevkil yetkisi var mı? (Avukatlık K. m.56)", "Var|Yok" },
        { "Kapsam", "uzun*", "Yetkinin kapsamı", "" },
        { "Açıklama", "uzun", "Belgeye yazılmaz", "" } };

    private static final String[][] MAZERET = {
        { "Dilekçe", "bolum", "", "" },
        { "Dosya", "dosya*", "Dava dosyası", "5" },
        { "Dilekçe Tarihi", "tarih*", "", "" },
        { "Durum", "secim", "", MAZERET_DURUMLARI },
        { "Duruşma Tarihi", "tarih", "Boşsa dosyadaki sonraki duruşma", "" },
        { "Duruşma Saati", "saat", "", "" },
        { "Vekil", "metin*", "Dilekçeyi imzalayacak avukat", "" },
        { "Mazeret", "bolum", "", "" },
        { "Mazeret Türü", "secim*", "", "Başka mahkemede duruşma|Sağlık|Şehir dışında bulunma|Diğer" },
        { "Ekler", "metin", "Örnek: duruşma tutanağı, sağlık raporu", "" },
        { "Sorumlu", "kisi", "", "" },
        { "Mazeret Açıklaması", "uzun*", "Dilekçeye aynen yazılır", "" },
        { "Sonuç", "bolum", "", "" },
        { "Yeni Duruşma Tarihi", "tarih", "Kabul edilirse dava dosyasına aktarılabilir", "" },
        { "Yeni Duruşma Saati", "saat", "", "" },
        { "Açıklama", "uzun", "Dilekçeye yazılmaz", "" } };

    private static final String[][] BURO = {
        { "Düzenleyen", "bolum", "", "" },
        { "Büro / Avukat Adı", "metin*", "Makbuz ve belgelerde görünür", "" },
        { "Vergi Dairesi", "metin", "", "" },
        { "VKN / TCKN", "kimlik", "Vergi no 10, T.C. kimlik no 11 haneli", "" },
        { "Telefon", "metin", "", "" },
        { "E-posta", "metin", "", "" },
        { "Web Sitesi", "metin", "", "" },
        { "Baro", "metin", "Örnek: İstanbul Barosu", "" },
        { "Baro Sicil No", "metin", "", "" },
        { "Adres", "uzun", "", "" },
        { "Banka Hesabı", "bolum", "", "" },
        { "Banka Adı", "metin", "", "" },
        { "TL IBAN", "iban", "TR ile başlayan 26 karakter", "" },
        { "EUR IBAN", "iban", "", "" },
        { "USD IBAN", "iban", "", "" } };

    private static final String[][] TOPLU_TAKIP = {
        { "Takip", "bolum", "", "" },
        { "İcra Dairesi", "metin*", "Takibin açılacağı yer, örnek: İstanbul", "" },
        { "Takip Türü", "secim*", "", TAKIP_TURLERI },
        { "Takip Tarihi", "tarih", "Boşsa aktarıldığı gün", "" },
        { "Dosya No", "metin", "Takip UYAP'ta açılınca verilen numara", "" },
        { "Taraflar", "bolum", "", "" },
        { "Alacaklı", "metin*", "", "" },
        { "Alacaklı TCKN / VKN", "kimlik", "10 veya 11 rakam", "" },
        { "Alacağın Dayanağı", "metin", "Fatura, senet, sözleşme numarası ve tarihi", "" },
        { "Borçlu", "metin*", "", "" },
        { "Borçlu TCKN / VKN", "kimlik*", "10 veya 11 rakam", "" },
        { "Borçlu Adresi", "metin*", "Tebligat adresi", "" },
        { "Alacak", "bolum", "", "" },
        { "Asıl Alacak", "para*", "", "" },
        { "Takip Öncesi Faiz", "secim*", "", FAIZ_TURLERI },
        { "Faiz Başlangıç Tarihi", "tarih", "Vade veya temerrüt tarihi", "" },
        { "Takip Öncesi Sabit Oran (%)", "oran", "Yalnızca \"Sabit oran\" seçildiyse", "" },
        { "Takip Sonrası Faiz", "secim*", "", FAIZ_TURLERI },
        { "Takip Sonrası Sabit Oran (%)", "oran", "Yalnızca \"Sabit oran\" seçildiyse", "" },
        { "Açıklama", "uzun", "", "" } };

    private static final String[][] TOPLU_TALEP = {
        { "Talep", "bolum", "", "" },
        { "Dosya", "dosya*", "İcra dosyası", "4" },
        { "Talep Türü", "secim*", "", TALEP_TURLERI },
        { "Talep Tarihi", "tarih*", "", "" },
        { "Durum", "secim", "Gönderim UYAP'ta yapılır, burada işaretlenir", TALEP_DURUMLARI },
        { "Gönderim Tarihi", "tarih", "", "" },
        { "Sonuç Tarihi", "tarih", "", "" },
        { "Sorumlu", "kisi", "", "" },
        { "Talep Metni", "uzun", "", "" },
        { "Sonuç", "uzun", "İcra dairesinin cevabı", "" } };

    // Modülün alan listesi; tanımlı değilse null
    public static String[][] liste(int modulNo) {
        switch (modulNo) {
            case 4: return ICRA;
            case 5: return DAVA;
            case 7: return HACIZ;
            case 10: return MUVEKKIL;
            case 11: return PERSONEL;
            case 12: return BORDRO;
            case 13: return MUHASEBE;
            case 14: return MAKBUZ;
            case 15: return GIDER;
            case 17: return TOPLU_TAKIP;
            case 18: return TOPLU_TALEP;
            case 19: return YETKI_BELGESI;
            case 20: return MAZERET;
            case Veri.IZIN_KAYDI: return IZIN;
            case Veri.BURO_BILGISI: return BURO;
            default: return null;
        }
    }

    // Bu modülün kayıtları dosyalar.dat'ta mı tutuluyor? (Müvekkiller kendi dosyasındadır)
    public static boolean varMi(int modulNo) {
        return liste(modulNo) != null && modulNo != 10;
    }

    // Formdan veya Excel'den gelen metni kayda yazılacak biçime çevirir: "15.12.2026" -> "2026-12-15", "1.250,50" -> "1250.5".
    // Metin hatalıysa açıklamalı hata fırlatır.
    public static String cevir(String ad, String tur, String metin) throws Exception {
        String deger = metin.trim();
        boolean zorunlu = tur.endsWith("*");
        tur = tur.replace("*", "");
        if (deger.isEmpty()) {
            if (zorunlu) {
                throw new Exception("\"" + ad + "\" boş bırakılamaz.");
            }
            return "";
        }
        if (tur.equals("tarih")) {
            try {
                return Veri.tarihOku(deger).toString();
            } catch (Exception e) {
                throw new Exception("\"" + ad + "\" gg.aa.yyyy biçiminde geçerli bir tarih olmalıdır (örnek 15.12.2026).");
            }
        }
        if (tur.equals("saat")) {
            try {
                return Veri.saatOku(deger);
            } catch (Exception e) {
                throw new Exception("\"" + ad + "\" SS:DD biçiminde olmalıdır (örnek 10:30).");
            }
        }
        if (tur.equals("para") || tur.equals("oran")) {
            double sayi = Veri.paraOku(deger.replace("%", ""));
            double enCok = tur.equals("para") ? 1000000000.0 : 1000;
            if (Double.isNaN(sayi) || sayi < 0 || sayi > enCok || (zorunlu && sayi == 0)) {
                throw new Exception("\"" + ad + "\" geçerli bir sayı olmalıdır (örnek " + (tur.equals("para") ? "12.500,75" : "31 veya 4,55") + ").");
            }
            return Veri.sayiYaz(tur.equals("para") ? Hesap.yuvarla(sayi) : sayi);
        }
        if (tur.equals("sayi")) {
            if (!deger.matches("\\d{1,4}") || Integer.parseInt(deger) == 0) {
                throw new Exception("\"" + ad + "\" 1 ile 9999 arasında bir tam sayı olmalıdır.");
            }
            return "" + Integer.parseInt(deger);
        }
        if (tur.equals("kimlik")) {
            String hata = kimlikHatasi(ad, deger);
            if (!hata.isEmpty()) {
                throw new Exception("\"" + ad + "\" " + hata + ".");
            }
            return deger;
        }
        if (tur.equals("iban")) {
            deger = deger.replace(" ", "").toUpperCase(Veri.TURKCE);
            if (!ibanDogruMu(deger)) {
                throw new Exception("\"" + ad + "\" geçerli değil; TR ile başlayan 26 karakteri kontrol edin.");
            }
            return deger;
        }
        if (!tur.equals("uzun") && deger.length() > 300) {
            throw new Exception("\"" + ad + "\" en çok 300 karakter olabilir.");
        }
        return deger;
    }

    // T.C. kimlik numarası 11, vergi numarası 10 hanelidir; harf yazılamaz. Başka denetim yapılmaz. Sorun yoksa "" döner.
    public static String kimlikHatasi(String ad, String deger) {
        if (!deger.matches("\\d*")) {
            return "yalnızca rakamlardan oluşmalıdır";
        }
        if (deger.length() > 11) {
            return "en çok 11 haneli olabilir";
        }
        if (ad.startsWith("T.C.")) {
            return deger.length() == 11 ? "" : "11 haneli olmalıdır";
        }
        return deger.length() == 10 || deger.length() == 11 ? "" : "T.C. kimlik no ise 11, vergi no ise 10 haneli olmalıdır";
    }

    // Türkiye IBAN'ı: TR + 24 rakam. Denetim: ilk dört karakter sona alınır, harfler sayıya çevrilir (T=29, R=27), 97'ye bölününce 1 kalmalıdır.
    public static boolean ibanDogruMu(String iban) {
        if (!iban.matches("TR\\d{24}")) {
            return false;
        }
        String sayi = iban.substring(4) + "2927" + iban.substring(2, 4);
        int kalan = 0;
        for (int i = 0; i < sayi.length(); i++) {
            kalan = (kalan * 10 + sayi.charAt(i) - '0') % 97;
        }
        return kalan == 1;
    }

    // Yeni kaydın hazır gelen değerleri
    public static void varsayilanlar(DosyaKaydi k) {
        LocalDate bugun = LocalDate.now();
        switch (k.getModulNo()) {
            case 4:
                k.yaz("Takip Tarihi", bugun.toString());
                k.yaz("Başvurma Harcı", Veri.sayiYaz(Hesap.oran(Hesap.BASVURMA, bugun)));
                k.yaz("Vekâlet Suret Harcı", Veri.sayiYaz(Hesap.oran(Hesap.SURET, bugun)));
                break;
            case 5:
                k.yaz("Dava Tarihi", bugun.toString());
                break;
            case 12:
                k.yaz("Ay", BordroHesabi.AYLAR.split("\\|")[bugun.getMonthValue() - 1]);
                k.yaz("Yıl", "" + bugun.getYear());
                break;
            case 13:
            case 15:
                k.yaz("Tarih", bugun.toString());
                break;
            case 14:
                k.yaz("Tarih", bugun.toString());
                k.yaz("Düzenleme Saati", Veri.simdi().substring(11, 16));
                break;
            case 19:
                DosyaKaydi buro = Veri.buroBilgisi();
                k.yaz("Belge Tarihi", bugun.toString());
                k.yaz("Yetki Veren", Veri.aktifKullanici.getAdSoyad());
                k.yaz("Yetki Verenin Barosu", buro.oku("Baro"));
                k.yaz("Yetki Verenin Sicil No", buro.oku("Baro Sicil No"));
                k.yaz("Kapsam", "Vekâletnamedeki yetkilerle sınırlı olmak üzere dosyayı incelemek, duruşma ve keşiflere katılmak, "
                        + "dilekçe ve belge sunmak, belge örneği almak.");
                break;
            case 20:
                k.yaz("Dilekçe Tarihi", bugun.toString());
                k.yaz("Vekil", Veri.aktifKullanici.getAdSoyad());
                break;
            case 18:
                k.yaz("Talep Tarihi", bugun.toString());
                break;
            default:
                break;
        }
    }

    // Eski taslak ekranda girilmiş kaydı (başlık, tarih, tutar, açıklama) yeni alanlara yerleştirir
    public static DosyaKaydi eskidenCevir(GenelKayit g) {
        DosyaKaydi k = new DosyaKaydi(g.getId(), g.getModulNo(), g.getEkleyen(), "");
        int[] moduller = { 4, 5, 7, 13, 14, 17, 18, 11, 12, 15, 19, 20 };
        String[] baslikAlani = { "Dosya No", "Esas No", "Haczedilen Mal / Hak", "Kalem", "Hizmet Açıklaması",
            "Borçlu", "Talep Metni", "Ad Soyad", "", "Gider Adı", "Kapsam", "Mazeret Açıklaması" };
        String[] tarihAlani = { "Takip Tarihi", "Dava Tarihi", "Haciz Tarihi", "Tarih", "Tarih", "Takip Tarihi",
            "Talep Tarihi", "İşe Giriş Tarihi", "Ödeme Tarihi", "Tarih", "Belge Tarihi", "Dilekçe Tarihi" };
        String[] tutarAlani = { "Asıl Alacak", "Dava Değeri", "Haciz Miktarı", "Tutar", "Tutar", "Asıl Alacak", "", "", "Brüt Aylık Ücret",
            "Tutar", "", "" };
        String aciklama = g.getAciklama();
        for (int i = 0; i < moduller.length; i++) {
            if (moduller[i] == g.getModulNo()) {
                if (baslikAlani[i].isEmpty()) {
                    aciklama = (g.getBaslik() + " " + aciklama).trim();
                } else {
                    k.yaz(baslikAlani[i], g.getBaslik());
                }
                k.yaz(tarihAlani[i], g.getTarih());
                if (g.getTutar() > 0 && !tutarAlani[i].isEmpty()) {
                    k.yaz(tutarAlani[i], Veri.sayiYaz(g.getTutar()));
                } else if (g.getTutar() > 0) {
                    aciklama = (aciklama + " Tutar: " + Veri.para(g.getTutar())).trim();     // Tutar alanı olmayan ekranda kaybolmasın
                }
            }
        }
        if (g.getModulNo() == 13) {
            k.yaz("İşlem Türü", "Masraf");
        } else if (g.getModulNo() == 14) {
            k.yaz("Durum", "Kesildi");
            k.yaz("Tutar Türü", "Brüt ücret");
        }
        k.yaz("Açıklama", aciklama);
        return k;
    }
}
