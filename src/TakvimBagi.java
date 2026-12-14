import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;

// TakvimBagi: Dosya kayıtlarındaki duruşma ve son günleri takvimle eşleştirir.
// Dava dosyasına yazılan "Sonraki Duruşma" takvimde duruşma, haczin "Satış İsteme Son Günü" takvimde son süre olur.
// Kayıt değişince takvim, takvimde tarih değişince kayıt güncellenir. Bağ, kayıttaki gizli bir alanda
// "takvim numarası;tarih;saat" olarak saklanır (örnek "_Duruşma" = "57;2026-12-20;10:30"). Tarih ve saat, iki tarafın
// en son eşitlendiği değerdir; takvimdeki değer bundan farklıysa takvimde değiştirilmiş demektir.
// Sondaki "bitti" işareti, takvimdeki kaydı kullanıcının değil bu kaydın sonuçlandırdığını gösterir.
public class TakvimBagi {

    // Kaydın takvimde görünmesi gereken işleri: { gizli alan, tür, tarih ("" = takvimde olmasın), saat, başlık, tarih alanı, yapıldı mı }
    public static ArrayList<String[]> isler(DosyaKaydi k) {
        ArrayList<String[]> liste = new ArrayList<>();
        String dosya = DosyaKurallari.dosyaYaz(k.oku("Dosya"));
        switch (k.getModulNo()) {
            case 4:
                // Müvekkil borçluysa itiraz süresi büronun süresidir; alacaklı tarafında takvime eklenmez
                boolean bizimSure = k.oku("Müvekkil Sıfatı").equals("Borçlu") && k.oku("Kesinleşme Tarihi").isEmpty();
                LocalDate itiraz = bizimSure ? DosyaKurallari.itirazSonGunu(k) : null;
                liste.add(new String[] { "_İtiraz", "Son Süre", itiraz == null ? "" : itiraz.toString(), "17:00",
                    "İtiraz / ödeme son günü: " + DosyaKurallari.dosyaAdi(k), "", TahsilatKurallari.kapaliMi(k) ? "evet" : "" });
                break;
            case 5:
                liste.add(new String[] { "_Duruşma", "Duruşma", k.oku("Sonraki Duruşma"),
                    k.oku("Duruşma Saati").isEmpty() ? "09:00" : k.oku("Duruşma Saati"), "Duruşma: " + DosyaKurallari.dosyaAdi(k),
                    "Sonraki Duruşma", "" });
                liste.add(new String[] { "_Kanun Yolu", "Son Süre", k.oku("Kanun Yolu Son Günü"), "17:00",
                    k.oku("Kanun Yolu") + " son günü: " + DosyaKurallari.dosyaAdi(k), "Kanun Yolu Son Günü",
                    k.oku("Kesinleşme Tarihi").isEmpty() ? "" : "evet" });
                break;
            case 7:
                boolean kalkti = k.oku("Durum").startsWith("Kaldırıldı");
                liste.add(new String[] { "_Satış", "Son Süre", kalkti ? "" : k.oku("Satış İsteme Son Günü"), "17:00",
                    "Satış isteme son günü (" + k.oku("Haciz Türü") + "): " + dosya, "Satış İsteme Son Günü",
                    k.oku("Satış Talep Tarihi").isEmpty() && !k.oku("Durum").equals("Satıldı") ? "" : "evet" });
                break;
            case 15:
                // Ödenecek gider, son ödeme gününde takvimde görünür; "Ödendi" yapılınca takvimde de yapıldı olur
                liste.add(new String[] { "_Ödeme", "Not / Alarm", k.oku("Son Ödeme Tarihi"), "17:00", "Ödeme: " + k.oku("Gider Adı"),
                    "Son Ödeme Tarihi", k.oku("Ödeme Durumu").equals("Ödendi") ? "evet" : "" });
                break;
            case Veri.IZIN_KAYDI:
                liste.add(new String[] { "_İzin", "İzin", k.oku("Durum").equals("Onaylandı") ? k.oku("Başlangıç Tarihi") : "", "09:00",
                    "İzinli: " + DosyaKurallari.personelAdi(k) + " (" + Veri.tarihYazBos(k.oku("Başlangıç Tarihi")) + " - "
                    + Veri.tarihYazBos(k.oku("Bitiş Tarihi")) + ")", "", "" });
                break;
            default:
                break;
        }
        return liste;
    }

    // Gizli alandaki numaraya karşılık gelen takvim kaydı; yoksa (veya silinmişse) null
    public static AjandaKaydi takvimKaydi(DosyaKaydi k, String gizliAlan) {
        String bag = k.oku(gizliAlan);
        for (AjandaKaydi a : Veri.ajanda) {
            if (bag.startsWith(a.getId() + ";")) {
                return a;
            }
        }
        return null;
    }

    // Bağın istenen parçası: 0 takvim numarası, 1 tarih, 2 saat, 3 "bitti"; yoksa ""
    private static String parca(DosyaKaydi k, String gizliAlan, int sira) {
        String[] parcalar = k.oku(gizliAlan).split(";");
        return sira < parcalar.length ? parcalar[sira] : "";
    }

    private static void bagla(DosyaKaydi k, String gizliAlan, AjandaKaydi a) {
        k.yaz(gizliAlan, a.getId() + ";" + a.getTarih() + ";" + a.getSaat());
    }

    // Takvim kaydının hangi dosya kaydından geldiği; elle eklenmişse null
    public static DosyaKaydi kaynagi(AjandaKaydi a) {
        for (DosyaKaydi k : Veri.dosyalar) {
            for (String[] is : isler(k)) {
                if (k.oku(is[0]).startsWith(a.getId() + ";")) {
                    return k;
                }
            }
        }
        return null;
    }

    // Kayıt eklenince veya değişince takvimi günceller. Sorun olursa açıklamasını, yoksa "" döner.
    // Bağlar kayda yazılır; dosyayı kaydetmek çağıranın işidir.
    public static String takvimeYaz(DosyaKaydi k, String eskiSorumlu) {
        String sorun = "";
        for (String[] is : isler(k)) {
            AjandaKaydi a = takvimKaydi(k, is[0]);
            String sonuc = "";
            if (a != null && !is[2].isEmpty() && is[6].isEmpty() && parca(k, is[0], 3).equals("bitti")) {
                // İş yapıldı sayılmıştı, kayıt düzeltilince yeniden açıldı: takvimdeki karşılığı da geri döner
                if (!a.getDurum().equals("Aktif")) {
                    sonuc = Veri.gorevIslemi(a, a.getDurum().equals("Onay Bekliyor") ? "Reddet" : "Geri Al");
                }
                if (!sonuc.isEmpty()) {
                    sorun = sonuc;
                    continue;
                }
                bagla(k, is[0], a);
            }
            if (is[2].isEmpty()) {
                if (a != null && a.takvimdeGorunurMu()) {
                    sonuc = Veri.gorevSil(a);                     // Tarih silindi: takvimden de kalkar
                }
                if (sonuc.isEmpty()) {
                    k.yaz(is[0], "");
                }
            } else if (!is[6].isEmpty()) {
                if (a != null && a.getDurum().equals("Aktif")) {
                    sonuc = Veri.gorevIslemi(a, "Yapıldı");       // İş yapıldı: takvimdeki karşılığı da yapıldı olur
                    if (sonuc.isEmpty()) {
                        bagla(k, is[0], a);
                        k.yaz(is[0], k.oku(is[0]) + ";bitti");
                    }
                }
            } else if (a != null && a.takvimdeGorunurMu()) {
                String sorumlu = k.oku("Sorumlu").equals(eskiSorumlu) || k.oku("Sorumlu").isEmpty() ? a.getSorumlu() : k.oku("Sorumlu");
                sonuc = Veri.gorevGuncelle(a, is[4], aciklama(k), sorumlu, is[2], is[3], kontrolMetni(a), new ArrayList<File>(),
                        new ArrayList<String>());
                if (sonuc.isEmpty()) {
                    bagla(k, is[0], a);                           // Takvim yazılamadıysa bağ eski tarihte kalır
                }
            } else if (!parca(k, is[0], 1).equals(is[2])) {
                // Takvimde karşılığı yok. Kullanıcı takvimden sildiyse tarih değişmedikçe yeniden eklenmez.
                // Geçmiş tarihli işler takvime eklenmez.
                if (Veri.kalanGun(is[2]) >= 0) {
                    sonuc = ekle(k, is);
                }
            }
            if (!sonuc.isEmpty()) {
                sorun = sonuc;
            }
        }
        return sorun;
    }

    // Kayıttaki bir tarih için takvime iş ekler. Dosyaya yazılamazsa ekleneni geri çıkarır.
    private static String ekle(DosyaKaydi k, String[] is) {
        String sorumlu = k.oku("Sorumlu").isEmpty() ? Veri.aktifKullanici.getKullaniciAdi() : k.oku("Sorumlu");
        AjandaKaydi a = new AjandaKaydi(Veri.yeniId(), is[2], is[3], is[1], is[4], aciklama(k), sorumlu, "Aktif", "", 1440, false);
        a.setOlusturan(Veri.aktifKullanici.getKullaniciAdi());
        Veri.ajanda.add(a);
        if (!Veri.ajandayiKaydet()) {
            Veri.ajanda.remove(a);
            return "Takvim kaydı dosyaya yazılamadı.";
        }
        bagla(k, is[0], a);
        Veri.denetimEkle("Ajanda kaydı eklendi", a.getIsEmriNo() + " - " + a.getBaslik() + " (" + Veri.tarihYaz(a.getTarih()) + ")");
        return "";
    }

    // Takvim kaydının açıklaması: kaydın kendi açıklaması, duruşmada ayrıca duruşma notu
    private static String aciklama(DosyaKaydi k) {
        String not = k.oku("Duruşma Notu");
        return (not + (not.isEmpty() || k.oku("Açıklama").isEmpty() ? "" : "\n") + k.oku("Açıklama")).trim();
    }

    // Görev güncellenirken kontrol listesi aynen korunur: maddelerin yalnızca metni verilir
    private static String kontrolMetni(AjandaKaydi a) {
        String metin = "";
        for (String madde : a.maddeler()) {
            metin += madde.replace("[x] ", "").replace("[ ] ", "") + "\n";
        }
        return metin.trim();
    }

    // Takvimde tarihi veya saati değiştirilen işlerin yeni değerini kayıtlara yazar. Değişiklik olduysa dosya kaydedilir.
    public static void takvimdenOku() {
        boolean degisti = false;
        for (DosyaKaydi k : Veri.dosyalar) {
            for (String[] is : isler(k)) {
                AjandaKaydi a = takvimKaydi(k, is[0]);
                boolean saatliMi = is[1].equals("Duruşma");
                if (a == null || is[5].isEmpty() || (parca(k, is[0], 1).equals(a.getTarih())
                        && (!saatliMi || parca(k, is[0], 2).equals(a.getSaat())))) {
                    continue;
                }
                boolean bitti = parca(k, is[0], 3).equals("bitti");
                k.yaz(is[5], a.getTarih());
                if (is[1].equals("Duruşma")) {
                    k.yaz("Duruşma Saati", a.getSaat());
                }
                bagla(k, is[0], a);
                if (bitti) {
                    k.yaz(is[0], k.oku(is[0]) + ";bitti");
                }
                degisti = true;
            }
        }
        if (degisti) {
            Veri.dosyalariKaydet();
        }
    }

    // Kayıt silinince takvimdeki bekleyen karşılıkları da silinir; sonuçlanmış olanlar geçmiş olarak kalır
    public static void takvimdenSil(DosyaKaydi k) {
        for (String[] is : isler(k)) {
            AjandaKaydi a = takvimKaydi(k, is[0]);
            if (a != null && a.takvimdeGorunurMu()) {
                Veri.gorevSil(a);
            }
        }
    }
}
