import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

// RaporGrafigi: Raporun yatay çubuk grafiği. Her satırda bir veya iki çubuk vardır; değer çubuğun ucunda yazar.
// Çizim, Java'nın Graphics2D sınıfıyla yapılır (ek kütüphane kullanılmaz).
public class RaporGrafigi extends JPanel {
    // İki çubuğun rengi: logonun mavisi ve turkuazı
    private static final Color[] RENKLER = { Tasarim.GRAFIK_1, Tasarim.GRAFIK_2 };
    private static final int CUBUK = 13;
    private static final int UST = 34;                 // Açıklama satırının yeri

    private ArrayList<Object[]> satirlar = new ArrayList<>();
    private String[] adlar = {};                       // Çubukların adı (sütun başlıkları)
    private int[] sutunlar = {};

    public RaporGrafigi() {
        setBackground(Tasarim.KART);
        setToolTipText("");                            // İpucu açılsın diye; metni getToolTipText verir
    }

    // Raporun TOPLAM satırı dışındaki satırlarını çizer. Bütün çubukları sıfır olan satırlar atlanır (yer kaplamasın).
    public void goster(Rapor r) {
        satirlar.clear();
        sutunlar = r.getGrafikSutunlari();
        adlar = r.getGrafikAdlari();
        for (Object[] s : r.getGrafikSatirlari()) {
            if (Rapor.baslikMi(s)) {
                continue;
            }
            boolean dolu = false;
            for (int sutun : sutunlar) {
                dolu = dolu || (s[sutun] instanceof Number && ((Number) s[sutun]).doubleValue() != 0);
            }
            if (dolu && !s[0].equals(Rapor.TOPLAM)) {
                satirlar.add(s);
            }
        }
        setPreferredSize(new Dimension(300, Math.max(120, UST + satirlar.size() * satirBoyu() + 8)));
        revalidate();
        repaint();
    }

    private int satirBoyu() {
        return sutunlar.length * (CUBUK + 2) + 14;
    }

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D c = (Graphics2D) g;
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        c.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.setFont(Tasarim.KUCUK);
        FontMetrics olcu = c.getFontMetrics();
        if (satirlar.isEmpty()) {
            c.setColor(Tasarim.SOLUK_YAZI);
            c.drawString("Seçilen tarihlerde grafiğe çizilecek kayıt yok.", 4, 24);
            return;
        }

        // En uzun ad ve en uzun değer yazısı ölçülür; kalan yer çubuklara kalır
        double enBuyuk = 0;
        int adEni = 60;
        int degerEni = 0;
        for (Object[] s : satirlar) {
            adEni = Math.max(adEni, olcu.stringWidth("" + s[0]) + 12);
            for (int sutun : sutunlar) {
                enBuyuk = Math.max(enBuyuk, Math.abs(((Number) s[sutun]).doubleValue()));
                degerEni = Math.max(degerEni, olcu.stringWidth(Rapor.yaz(s[sutun])) + 10);
            }
        }
        adEni = Math.min(adEni, getWidth() / 3);
        int cubukYeri = Math.max(40, getWidth() - adEni - degerEni - 4);

        // Açıklama: hangi renk neyi gösteriyor (tek çubukta gerekmez, başlık söyler)
        if (adlar.length > 1) {
            int x = adEni;
            for (int i = 0; i < adlar.length; i++) {
                c.setColor(RENKLER[i]);
                c.fillRoundRect(x, 8, 12, 12, 4, 4);
                c.setColor(Tasarim.YAZI);
                c.drawString(adlar[i], x + 18, 18);
                x += 18 + olcu.stringWidth(adlar[i]) + 20;
            }
        }

        int y = UST;
        for (Object[] s : satirlar) {
            int orta = y + sutunlar.length * (CUBUK + 2) / 2 + olcu.getAscent() / 2 - 2;
            c.setColor(Tasarim.YAZI);
            String ad = kisalt("" + s[0], olcu, adEni - 10);
            c.drawString(ad, adEni - 10 - olcu.stringWidth(ad), orta);
            for (int i = 0; i < sutunlar.length; i++) {
                double deger = ((Number) s[sutunlar[i]]).doubleValue();
                int en = enBuyuk == 0 ? 0 : (int) Math.round(cubukYeri * Math.abs(deger) / enBuyuk);
                int cubukY = y + i * (CUBUK + 2);
                c.setColor(RENKLER[i]);
                if (en > 0) {
                    // Sol ucu düz, sağ ucu yuvarlak: düz kısım yuvarlağın sol yarısını örter
                    c.fillRoundRect(adEni, cubukY, Math.max(en, 4), CUBUK, 6, 6);
                    c.fillRect(adEni, cubukY, Math.max(en, 4) / 2, CUBUK);
                }
                c.setColor(Tasarim.YAZI);
                c.drawString(Rapor.yaz(s[sutunlar[i]]), adEni + en + 6, cubukY + CUBUK - 2);
            }
            y += satirBoyu();
        }
        c.setColor(Tasarim.KENAR);
        c.drawLine(adEni - 1, UST - 4, adEni - 1, y - 8);
    }

    private static String kisalt(String metin, FontMetrics olcu, int en) {
        if (olcu.stringWidth(metin) <= en) {
            return metin;
        }
        while (metin.length() > 1 && olcu.stringWidth(metin + "...") > en) {
            metin = metin.substring(0, metin.length() - 1);
        }
        return metin + "...";
    }

    // Fare bir satırın üzerindeyken o satırın bütün değerleri görünür
    public String getToolTipText(MouseEvent e) {
        int sira = (e.getY() - UST) / satirBoyu();
        if (e.getY() < UST || sira >= satirlar.size()) {
            return null;
        }
        Object[] s = satirlar.get(sira);
        String metin = "" + s[0];
        for (int i = 0; i < sutunlar.length; i++) {
            metin += (i == 0 ? " - " : ", ") + adlar[i] + ": " + Rapor.yaz(s[sutunlar[i]]);
        }
        return metin;
    }
}
