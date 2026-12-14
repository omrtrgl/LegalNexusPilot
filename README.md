<div align="center">

<img src="icon.png" alt="LegalNexusPilot logosu" width="150">

# LegalNexusPilot

**Hukuk + Bütünleşik Yönetim + Akıllı Rehberlik**

Hukuk bürosunun dosya, görev, takvim ve para işlerini tek merkezde toplayan masaüstü programı

`Java 27` · `Swing` · `Apache POI` · `Apache PDFBox` · `Yerel .dat dosyaları`

</div>

---

## İçindekiler

- [Proje Hakkında](#proje-hakkında)
- [Özellikler](#özellikler)
- [Programın Çalışma Mantığı](#programın-çalışma-mantığı)
- [Kurulum ve Çalıştırma](#kurulum-ve-çalıştırma)
- [Başlarken](#başlarken)
- [Roller ve Yetkiler](#roller-ve-yetkiler)
- [Demo Giriş Bilgileri](#demo-giriş-bilgileri)
- [Proje Yapısı](#proje-yapısı)
- [Kullanılan Teknolojiler](#kullanılan-teknolojiler)
- [Veriler ve Güvenlik](#veriler-ve-güvenlik)
- [Sınırlar](#sınırlar)

## Proje Hakkında

LegalNexusPilot; icra ve dava dosyalarını, müvekkilleri, görevleri, duruşmaları ve büro muhasebesini birbirine bağlı olarak yönetir. Bir dosyaya yazılan duruşma tarihi takvime, yapılan tahsilat borç hesabına, kapanan dosyanın vekâlet ücreti makbuza kendiliğinden işlenir.

Adı, programın üç görevini anlatır:

| | Anlamı | Programdaki karşılığı |
|---|---|---|
| **Legal** | Hukuk | İcra, dava ve haciz dosyaları; borç ve faiz hesabı |
| **Nexus** | Bağlantı | Müvekkil, dosya, tahsilat ve makbuzun birbirine bağlı olması |
| **Pilot** | Rehberlik | Alarmlar, görev onay akışı ve otomatik işlemler |

Proje, Doğuş Üniversitesi Bilgisayar Programcılığı programı **Nesne Tabanlı Programlama** dersi için hazırlanmıştır.

## Özellikler

**Genel**
- **Gösterge Paneli:** Para özeti, açık işler, ekip iş yükü ve grafikler
- **Takvim ve Ajanda:** Duruşma, son süre, izin ve hatırlatmalar; alarm desteği
- **Görevler:** Görev atama, kontrol listesi, dosya ekleme ve onay akışı
- **Mesajlar:** Büro içi kişisel ve toplu mesaj

**Dosya işlemleri**
- **İcra Dosyaları:** Takip kaydı, kapak hesabı ve güncellenebilir oranlar
- **Dava Dosyaları:** Duruşma, karar ve kanun yolu süreleri
- **Haciz Takibi:** Haciz kaydı ve satış isteme süresi
- **Toplu Takip ve Toplu Talep:** Excel'den toplu kayıt alma
- **Yetki Belgesi ve Mazeret Dilekçesi:** PDF belge hazırlama

**Büro**
- **Müvekkiller:** Kişi ve şirket bilgileri, vekâletname dosyaları
- **Personel ve İzin:** Çalışan kartı, izin talebi ve onayı
- **Bordro:** Brüt ücretten net ücret ve işveren maliyeti

**Finans**
- **Dosya Muhasebesi:** Masraf, tahsilat ve kalan borç takibi
- **Makbuz:** Otomatik makbuz, stopaj ve KDV hesabı
- **Büro Giderleri:** Gider kaydı ve son ödeme günleri
- **Raporlar:** Sekiz rapor, grafik, Excel ve PDF çıktısı

**Sistem**
- **Yetkiler ve Erişim:** Kullanıcı ekleme ve ekran yetkileri
- **Denetim Kaydı:** Yapılan işlemlerin geçmişi
- **Yedekler:** Otomatik ve elle yedek alma, geri yükleme

Ayrıca her kullanıcı için ayrı saklanan **açık ve koyu tema** vardır.

## Programın Çalışma Mantığı

```text
Müvekkil  →  Dosya  →  Görev  →  Takvim  →  Tahsilat  →  Makbuz ve Rapor
 kaydedilir   açılır    atanır    hatırlatır   girilir       hazırlanır
```

**Tahsilat sırası:** Borçludan gelen para önce vekâlet ücretinden, sonra masraftan, sonra faizden, en son asıl alacaktan düşer.

**Borç bitince program kendiliğinden:**
1. Dosyayı kapatır ve kapanış tarihini yazar.
2. Müvekkilin payını "Müvekkile ödeme" olarak kaydeder.
3. Vekâlet ücretinin makbuzunu hazırlar.

**Görev onayı:** Sorumlu kişi "Yapıldı" deyince görev onaya gider. Görevi oluşturan kişi veya Kurucu Avukat onaylayınca tamamlanır, reddederse yeniden aktif olur.

## Kurulum ve Çalıştırma

**Gereken:** JDK 27. Excel ve PDF kütüphaneleri `lib/` klasöründe hazırdır.

### IntelliJ IDEA ile

1. **File > Open** ile proje klasörünü açın.
2. **File > Project Structure > Project** bölümünde SDK olarak 27'yi seçin.
3. `src` klasörüne sağ tıklayıp **Mark Directory as > Sources Root** deyin.
4. `lib` klasörüne sağ tıklayıp **Add as Library** deyin.
5. `src/LegalNexusPilot.java` dosyasını çalıştırın.

### Komut satırı ile

Proje klasöründe PowerShell açın.

Derleme:

```powershell
javac -encoding UTF-8 -cp "lib/*" -d out/production (Get-ChildItem src/*.java).FullName
```

Çalıştırma:

```powershell
java -cp "out/production;lib/*" LegalNexusPilot
```

> Program, proje klasörünün içinden çalıştırılmalıdır. Logo (`icon.png`) ve kayıtlar (`veri/`) buradan okunur.

## Başlarken

`veri/` klasöründe hazır örnek kayıtlar ve kullanıcılar vardır. Programa [Demo Giriş Bilgileri](#demo-giriş-bilgileri) bölümündeki kullanıcılardan biriyle girilir.

Programı boş başlatmak için:

1. Program kapalıyken `veri/` klasörünü başka bir yere taşıyın.
2. Programı açın. **İlk Kurulum** ekranı gelir.
3. Kurucu Avukat hesabını oluşturun.
4. **Yetkiler ve Erişim** ekranından diğer kullanıcıları ekleyin.

Deneme için önerilen sıra: müvekkil ekleyin, icra dosyası açın, **Kapak Hesabı** ile borcu görün, **Dosya Muhasebesi** ekranından tahsilat girin.

## Roller ve Yetkiler

| Rol | Yetkisi |
|---|---|
| **Kurucu Avukat** | Bütün ekranları açar, kullanıcıları ve yetkileri yönetir |
| **Avukat** | Kendisine açılan ekranları kullanır |
| **Personel** | Kendisine açılan ekranları kullanır |

Ekran yetkileri kişi bazında verilir. Kurucu Avukat, güvendiği bir kullanıcıya **tam yetki** de verebilir.

## Demo Giriş Bilgileri

> `veri/` klasöründeki tüm kişi, şirket ve dosya kayıtları programı test etmek için oluşturulmuş **örnek (uydurma) verilerdir**.

| Rol | Ad Soyad | Kullanıcı Adı | Şifre | Erişim |
| :--- | :--- | :--- | :--- | :--- |
| **Kurucu Avukat (Admin)** | Kemal Aydın | `lnp` | `123456` | Tüm 21 ekran + Kâr/Zarar + Sistem |
| **Avukat** | Hasan Hüseyin | `lnp2` | `123456` | Sistem hariç 18 ekran (silme yetkili) |
| **Avukat** | Azra Akın | `lnp3` | `123456` | Genel + Dosya İşlemleri + Müvekkiller (silme yetkili) |
| **Personel** | Zehra Kara | `lnp4` | `123456` | `lnp3` ile aynı 12 ekran (**silme kapalı**) |
| **Avukat** | Emre Demir | `lnp5` | `123456` | Genel + Dosya İşlemleri + Müvekkiller (silme yetkili) |

## Proje Yapısı

```text
LegalNexusPilot
├── src/         Java kaynak kodları (59 dosya)
├── lib/         Excel ve PDF kütüphaneleri
├── veri/        Programın kayıtları (.dat dosyaları)
├── out/         Derlenmiş sınıflar
├── yedekler/    Otomatik yedekler (program oluşturur)
└── icon.png     Program logosu
```

| Bölüm | Sınıflar | Görevi |
|---|---|---|
| **Ekranlar** | `AnaPencere`, `GorevlerEkrani`, `TakvimEkrani`, `DosyaEkrani` | Kullanıcının gördüğü pencereler |
| **Kurallar** | `KapakHesabi`, `TahsilatKurallari`, `MakbuzKurallari`, `DosyaKurallari` | Hesaplar ve kontroller |
| **Veri** | `Veri`, `Yedek` | Kayıtları okuma, yazma ve yedekleme |
| **Kayıtlar** | `Kayit`, `Kisi`, `Gorev`, `DosyaKaydi` | Saklanan bilgiler |

**Kalıtım örneği:**

```text
Kayit
├── Kisi
│   ├── Kullanici
│   └── Muvekkil
├── Gorev
│   └── AjandaKaydi
└── DosyaKaydi
```

## Kullanılan Teknolojiler

| Teknoloji | Kullanım amacı | Lisans |
|---|---|---|
| Java 27 ve Swing | Programın kendisi ve arayüzü | |
| [Apache POI](https://poi.apache.org/) 6.0.0 | Excel dosyası okuma ve yazma | Apache-2.0 |
| [Apache PDFBox](https://pdfbox.apache.org/) 3.0.8 | PDF belgesi oluşturma | Apache-2.0 |

`lib/` klasöründeki diğer dosyalar bu iki kütüphanenin çalışması için gereklidir.

## Veriler ve Güvenlik

- Kayıtlar yalnızca bilgisayardaki `veri/` klasöründe tutulur. Veritabanı ve internet bağlantısı kullanılmaz.
- Şifrelerin kendisi saklanmaz, SHA-256 özeti saklanır. Şifre 5 kez yanlış yazılırsa giriş 30 saniye kilitlenir.
- Diğer kayıtlar şifrelenmez. Klasöre ulaşabilen kişi bu dosyaları okuyabilir.
- Program açılırken gerekirse, açıkken 4 saatte bir ve kapanırken yedek alır. Son 20 otomatik yedek `yedekler/` klasöründe tutulur.
- Aynı kayıtlarla program ikinci kez açılamaz. Böylece kayıtlar birbirinin üzerine yazılmaz.

## Sınırlar

- UYAP bağlantısı yoktur. Dosya numarası ve tahsilat bilgileri elle veya Excel ile girilir.
- Hesaplar bilgi amaçlıdır. İcra dosyalarında icra dairesinin hesabı esas alınır.
- Makbuz çıktısı resmî e-Serbest Meslek Makbuzu yerine geçmez.
- Faiz, harç ve vergi oranları değiştiğinde **Oranlar** penceresinden güncellenmelidir.
- Mesajlaşma aynı bilgisayardaki kullanıcılar arasındadır.
