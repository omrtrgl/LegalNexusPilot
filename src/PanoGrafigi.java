import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;

// PanoGrafigi: Gösterge Paneli'ndeki küçük grafikler. Tek sınıf altı biçim çizer: çizgi, sütun, halka, parçalı çubuk, ilerleme çubuğu, kâr/zarar.
// Renkler logodan gelir (bkz. Tasarim.GRAFIK_1). Çizim Java2D iledir; fare üzerine gelince değerler ipucunda yazar.
public class PanoGrafigi extends JPanel {
    public static final int CIZGI = 1;
    public static final int SUTUN = 2;
    public static final int HALKA = 3;
    public static final int PARCALI = 4;
    public static final int ILERLEME = 5;
    public static final int KAR_ZARAR = 6;             // Kâr çizginin üstünde mavi, zarar altında kırmızı sütun
    private static final Color[] RENKLER = { Tasarim.GRAFIK_1, Tasarim.GRAFIK_2, Tasarim.GRAFIK_3, Tasarim.GRAFIK_4 };
    private static final int SOL = 56;                 // Dikey eksen yazılarının yeri
    private static final int ALT = 46;                 // Ay / gün adları ve renk açıklaması

    private int tur;
    private String[] etiketler = {};                   // Yatay eksen, halka dilimi veya satır adları
    private String[] seriler = {};                     // Her rengin adı
    private double[][] degerler = {};                  // [seri][sıra]
    private boolean para;                              // Değerler tutar mı, adet mi?
    private String ortaYazi = "";                      // Halkanın ortasındaki yazı
    private String[] ipuclari = null;                  // Verilirse fare ipucu bunlardan okunur
    private int uzerinde = -1;                         // Farenin üzerinde olduğu sıra

    public PanoGrafigi(int tur, boolean para) {
        this.tur = tur;
        this.para = para;
        setOpaque(false);
        setToolTipText("");                            // İpucu açılsın diye; metni getToolTipText verir
        MouseAdapter fare = new MouseAdapter() {
            public void mouseMoved(MouseEvent e) {
                uzerineGel(siraBul(e.getX(), e.getY()));
            }

            public void mouseExited(MouseEvent e) {
                uzerineGel(-1);
            }
        };
        addMouseListener(fare);
        addMouseMotionListener(fare);
    }

    public void goster(String[] etiketler, String[] seriler, double[][] degerler) {
        this.etiketler = etiketler;
        this.seriler = seriler;
        this.degerler = degerler;
        repaint();
    }

    public void setOrtaYazi(String ortaYazi) { this.ortaYazi = ortaYazi; }
    public void setIpuclari(String[] ipuclari) { this.ipuclari = ipuclari; }

    private void uzerineGel(int sira) {
        if (sira != uzerinde) {
            uzerinde = sira;
            repaint();
        }
    }

    // Grafiği çizer. Türüne göre halka, satır veya eksenli çizim metodunu çağırır.
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D c = (Graphics2D) g.create();
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        c.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        c.setFont(Tasarim.KUCUK);
        if (tur == HALKA) {
            halkaCiz(c);
        } else if (tur == PARCALI || tur == ILERLEME) {
            satirlariCiz(c);
        } else {
            eksenliCiz(c);
        }
        c.dispose();
    }

    private double enBuyuk() {
        double b = 0;
        for (double[] seri : degerler) {
            for (double d : seri) {
                b = Math.max(b, d);
            }
        }
        return b;
    }

    private double satirToplami(int sira) {
        double t = 0;
        for (double[] seri : degerler) {
            t += seri[sira];
        }
        return t;
    }

    // ===================== ÇİZGİ VE SÜTUN =====================

    private void eksenliCiz(Graphics2D c) {
        FontMetrics olcu = c.getFontMetrics();
        int en = getWidth() - SOL - 10;
        int boy = getHeight() - ALT - 8;
        double enKucuk = 0;                                        // Yalnızca zarar varsa sıfırın altına inilir
        for (int i = 0; tur == KAR_ZARAR && i < etiketler.length; i++) {
            enKucuk = Math.min(enKucuk, degerler[0][i]);
        }
        double adim = adimBul((enBuyuk() - enKucuk) / 3);
        double ust = Math.ceil(enBuyuk() / adim) * adim;
        double alt = Math.floor(enKucuk / adim) * adim;
        ust = ust == 0 && alt == 0 ? adim : ust;

        // Soluk yatay çizgiler ve değerleri
        for (double d = alt; d <= ust + adim / 2; d += adim) {
            int y = 8 + (int) Math.round(boy * (ust - d) / (ust - alt));
            c.setColor(d == 0 ? Tasarim.KENAR : Tasarim.UZERINDE);
            c.drawLine(SOL, y, SOL + en, y);
            c.setColor(Tasarim.SOLUK_YAZI);
            String yazi = kisaSayi(d);
            c.drawString(yazi, SOL - 8 - olcu.stringWidth(yazi), y + 4);
        }
        double dilim = (double) en / Math.max(1, etiketler.length);
        // Yer darsa adların hepsi değil, son ay görünecek şekilde ikide veya üçte biri yazılır
        int enGenis = 0;
        for (String e : etiketler) {
            enGenis = Math.max(enGenis, olcu.stringWidth(e));
        }
        int atla = 1 + (int) ((enGenis + 4) / dilim);
        for (int i = 0; i < etiketler.length; i++) {
            int orta = SOL + (int) Math.round(dilim * (i + 0.5));
            if (i == uzerinde) {
                c.setColor(Tasarim.UZERINDE);
                c.fillRoundRect((int) (orta - dilim / 2) + 1, 8, (int) dilim - 2, boy, 8, 8);
            }
            c.setColor(i == uzerinde ? Tasarim.YAZI : Tasarim.SOLUK_YAZI);
            if ((etiketler.length - 1 - i) % atla == 0 || i == uzerinde) {
                c.drawString(etiketler[i], orta - olcu.stringWidth(etiketler[i]) / 2, 8 + boy + 17);
            }
        }
        if (tur == KAR_ZARAR) {
            karZararCiz(c, dilim, boy, ust, alt);
            aciklamaCiz(c, SOL, getHeight() - 8);
            return;
        }
        for (int s = degerler.length - 1; s >= 0; s--) {
            if (tur == CIZGI) {
                cizgiCiz(c, s, dilim, boy, ust);
            } else {
                sutunCiz(c, s, dilim, boy, ust);
            }
        }
        aciklamaCiz(c, SOL, getHeight() - 8);
    }

    // Her ay için bir çubuk çizer: kâr sıfır çizgisinin üstünde, zarar altında ve kırmızı.
    private void karZararCiz(Graphics2D c, double dilim, int boy, double ust, double alt) {
        int cubuk = (int) Math.max(5, Math.min(22, dilim * 0.6));
        int sifir = 8 + (int) Math.round(boy * ust / (ust - alt));
        for (int i = 0; i < etiketler.length; i++) {
            int boyu = (int) Math.round(boy * Math.abs(degerler[0][i]) / (ust - alt));
            int x = SOL + (int) Math.round(dilim * (i + 0.5)) - cubuk / 2;
            if (boyu > 0) {
                c.setColor(degerler[0][i] < 0 ? Tasarim.KIRMIZI : Tasarim.GRAFIK_1);
                c.fillRoundRect(x, degerler[0][i] < 0 ? sifir : sifir - boyu, cubuk, boyu, 5, 5);
            }
        }
        c.setColor(Tasarim.SOLUK_YAZI);
        c.drawLine(SOL, sifir, getWidth() - 10, sifir);
    }

    private void sutunCiz(Graphics2D c, int s, double dilim, int boy, double ust) {
        int cubuk = (int) Math.min(16, (dilim - 10) / degerler.length);
        for (int i = 0; i < etiketler.length; i++) {
            int yukseklik = (int) Math.round(boy * degerler[s][i] / ust);
            int x = SOL + (int) Math.round(dilim * (i + 0.5) - degerler.length * (cubuk + 2) / 2.0) + s * (cubuk + 2);
            c.setColor(RENKLER[s]);
            if (yukseklik > 0) {
                // Üstü yuvarlak, altı düz: düz kısım yuvarlağın alt yarısını örter
                c.fillRoundRect(x, 8 + boy - yukseklik, cubuk, yukseklik, 6, 6);
                c.fillRect(x, 8 + boy - yukseklik / 2, cubuk, yukseklik / 2);
            }
        }
    }

    private void cizgiCiz(Graphics2D c, int s, double dilim, int boy, double ust) {
        Path2D.Double yol = new Path2D.Double();
        double x = 0;
        for (int i = 0; i < etiketler.length; i++) {
            x = SOL + dilim * (i + 0.5);
            double y = 8 + boy - boy * Math.max(0, degerler[s][i]) / ust;
            if (i == 0) {
                yol.moveTo(x, y);
            } else {
                yol.lineTo(x, y);
            }
        }
        // İlk serinin altı aşağı doğru solan renkle dolar
        if (s == 0 && etiketler.length > 0) {
            Path2D.Double alan = new Path2D.Double(yol);
            alan.lineTo(x, 8 + boy);
            alan.lineTo(SOL + dilim * 0.5, 8 + boy);
            alan.closePath();
            Color renk = RENKLER[s];
            c.setPaint(new GradientPaint(0, 8, new Color(renk.getRed(), renk.getGreen(), renk.getBlue(), 70), 0, 8 + boy,
                    new Color(renk.getRed(), renk.getGreen(), renk.getBlue(), 0)));
            c.fill(alan);
        }
        c.setColor(RENKLER[s]);
        c.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        c.draw(yol);
        for (int i = 0; i < etiketler.length; i++) {
            int nx = SOL + (int) Math.round(dilim * (i + 0.5));
            int ny = 8 + (int) Math.round(boy - boy * Math.max(0, degerler[s][i]) / ust);
            int r = i == uzerinde ? 5 : 3;
            c.setColor(Tasarim.KART);
            c.fillOval(nx - r, ny - r, 2 * r, 2 * r);
            c.setColor(RENKLER[s]);
            c.setStroke(new BasicStroke(2f));
            c.drawOval(nx - r, ny - r, 2 * r, 2 * r);
        }
    }

    // Hangi renk neyi gösteriyor? (renkli kare + adı)
    private void aciklamaCiz(Graphics2D c, int x, int y) {
        for (int i = 0; i < seriler.length; i++) {
            c.setColor(tur == KAR_ZARAR && i == 1 ? Tasarim.KIRMIZI : RENKLER[i]);
            c.fillRoundRect(x, y - 10, 11, 11, 4, 4);
            c.setColor(Tasarim.YAZI);
            c.drawString(seriler[i], x + 17, y);
            x += 17 + c.getFontMetrics().stringWidth(seriler[i]) + 18;
        }
    }

    // Eksendeki çizgilerin arası: 1, 2, 5, 10, 20, 50... gibi yuvarlak bir sayı. Adette 1'den küçük olmaz.
    static double adimBul(double kabaca) {
        double taban = Math.pow(10, Math.floor(Math.log10(Math.max(1, kabaca))));
        double kat = Math.max(1, kabaca) / taban;
        return taban * (kat <= 1 ? 1 : (kat <= 2 ? 2 : (kat <= 5 ? 5 : 10)));
    }

    // 1500000 -> "1,5 mn", 250000 -> "250 bin", 40 -> "40"
    static String kisaSayi(double d) {
        if (d < 0) {
            return "-" + kisaSayi(-d);
        }
        double bolum = d >= 1000000 ? d / 1000000 : (d >= 1000 ? d / 1000 : d);
        double tekHane = Math.round(bolum * 10) / 10.0;
        String yazi = tekHane == Math.rint(tekHane) ? "" + (long) tekHane : ("" + tekHane).replace('.', ',');
        return yazi + (d >= 1000000 ? " mn" : (d >= 1000 ? " bin" : ""));
    }

    // ===================== HALKA =====================

    // Dilim adları varsa halkanın sağında listelenir; yoksa halka ortada tek başına durur
    private int halkaCapi() {
        return Math.min(getHeight() - 8, seriler.length > 0 ? (int) (getWidth() * 0.44) : getWidth() - 8);
    }

    private void halkaCiz(Graphics2D c) {
        int cap = halkaCapi();
        int kalinlik = Math.max(12, cap / 8);
        int x = (seriler.length > 0 ? 4 : (getWidth() - cap) / 2) + kalinlik / 2;
        int y = (getHeight() - cap) / 2 + kalinlik / 2;
        int ic = cap - kalinlik;
        double toplam = 0;
        for (double d : degerler[0]) {
            toplam += d;
        }
        c.setStroke(new BasicStroke(kalinlik, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        c.setColor(Tasarim.UZERINDE);
        c.drawOval(x, y, ic, ic);
        double bas = 90;
        for (int i = 0; i < degerler[0].length && toplam > 0; i++) {
            double aci = 360 * degerler[0][i] / toplam;
            // Tek oranlı halkada ikinci dilim (kalan) boyanmaz; arkadaki soluk halka görünür
            if (seriler.length > 0 || i == 0) {
                if (seriler.length > 0) {
                    c.setColor(RENKLER[i]);
                } else {
                    c.setPaint(new GradientPaint(x, y, Tasarim.GRAFIK_2, x, y + ic, Tasarim.GRAFIK_1));
                }
                double bosluk = seriler.length > 1 && aci > 4 ? 2 : 0;      // Dilimlerin arasında ince boşluk
                c.draw(new Arc2D.Double(x, y, ic, ic, bas - bosluk / 2, -(aci - bosluk), Arc2D.OPEN));
            }
            bas -= aci;
        }
        c.setFont(seriler.length > 0 || degerler[0].length == 0 ? Tasarim.KART_BASLIK : Tasarim.BUYUK_SAYI);
        c.setColor(Tasarim.YAZI);
        FontMetrics olcu = c.getFontMetrics();
        c.drawString(ortaYazi, x + (ic - olcu.stringWidth(ortaYazi)) / 2, y + ic / 2 + olcu.getAscent() / 2 - 3);

        // Dilimlerin listesi: ad, altında oran ve tutar
        int satir = Math.min(44, getHeight() / Math.max(1, seriler.length));
        int lx = cap + 22;
        int ly = (getHeight() - satir * seriler.length) / 2;
        for (int i = 0; i < seriler.length; i++) {
            c.setColor(RENKLER[i]);
            c.fillRoundRect(lx, ly + 4, 11, 11, 4, 4);
            c.setFont(Tasarim.KUCUK_KALIN);
            c.setColor(Tasarim.YAZI);
            c.drawString(kisalt(seriler[i], c.getFontMetrics(), getWidth() - lx - 18), lx + 18, ly + 14);
            c.setFont(Tasarim.KUCUK);
            c.setColor(Tasarim.SOLUK_YAZI);
            String deger = "%" + Math.round(100 * degerler[0][i] / Math.max(1, toplam)) + " · " + Veri.para(degerler[0][i]);
            c.drawString(kisalt(deger, c.getFontMetrics(), getWidth() - lx - 18), lx + 18, ly + 30);
            ly += satir;
        }
    }

    // ===================== SATIRLI ÇUBUKLAR =====================

    private int satirBoyu() {
        int kalan = getHeight() - (tur == PARCALI ? 28 : 0);
        return Math.max(1, Math.min(tur == PARCALI ? 62 : 48, kalan / Math.max(1, etiketler.length)));
    }

    // Parçalı: her satırda serilerin toplamı tam çubuktur. İlerleme: çubuk, en büyük değere göre uzar.
    private void satirlariCiz(Graphics2D c) {
        int satir = satirBoyu();
        double enBuyuk = Math.max(1, enBuyuk());
        for (int i = 0; i < etiketler.length; i++) {
            int y = i * satir;
            int yaziY = y + satir / 2 - 3;
            c.setFont(Tasarim.KUCUK);
            c.setColor(Tasarim.YAZI);
            c.drawString(kisalt(etiketler[i], c.getFontMetrics(), getWidth() - 50), 0, yaziY);
            String sag = "" + (int) satirToplami(i);
            c.setFont(Tasarim.KUCUK_KALIN);
            c.drawString(sag, getWidth() - c.getFontMetrics().stringWidth(sag) - 1, yaziY);

            int cubukY = y + satir / 2 + 4;
            c.setColor(Tasarim.UZERINDE);
            c.fillRoundRect(0, cubukY, getWidth(), 9, 9, 9);
            if (tur == ILERLEME) {
                int en = (int) Math.round(getWidth() * degerler[0][i] / enBuyuk);
                c.setPaint(new GradientPaint(0, 0, Tasarim.GRAFIK_1, getWidth(), 0, Tasarim.GRAFIK_2));
                if (en > 0) {
                    c.fillRoundRect(0, cubukY, Math.max(9, en), 9, 9, 9);
                }
                continue;
            }
            int x = 0;
            for (int s = 0; s < degerler.length && satirToplami(i) > 0; s++) {
                int en = (int) Math.round(getWidth() * degerler[s][i] / satirToplami(i));
                if (en > 0) {
                    c.setColor(RENKLER[s]);
                    c.fillRoundRect(x, cubukY, Math.max(6, en - 2), 9, 7, 7);      // 2 piksel boşluk parçaları ayırır
                }
                x += en;
            }
        }
        if (tur == PARCALI) {
            c.setFont(Tasarim.KUCUK);
            aciklamaCiz(c, 0, getHeight() - 8);
        }
    }

    static String kisalt(String metin, FontMetrics olcu, int en) {
        if (olcu.stringWidth(metin) <= en) {
            return metin;
        }
        while (metin.length() > 1 && olcu.stringWidth(metin + "...") > en) {
            metin = metin.substring(0, metin.length() - 1);
        }
        return metin + "...";
    }

    // ===================== FARE =====================

    // Farenin altındaki ay, gün, dilim veya satır; yoksa -1
    private int siraBul(int x, int y) {
        int sira;
        if (tur == HALKA) {
            return dilimBul(x, y);
        } else if (tur == PARCALI || tur == ILERLEME) {
            sira = y / satirBoyu();
        } else {
            sira = x < SOL ? -1 : (int) ((x - SOL) / ((getWidth() - SOL - 10.0) / Math.max(1, etiketler.length)));
        }
        return sira < etiketler.length ? sira : -1;
    }

    private int dilimBul(int x, int y) {
        int cap = halkaCapi();
        double dx = x - (4 + cap / 2.0);
        double dy = y - getHeight() / 2.0;
        if (seriler.length == 0 || Math.hypot(dx, dy) > cap / 2.0) {
            return -1;
        }
        double toplam = 0;
        for (double d : degerler[0]) {
            toplam += d;
        }
        double aci = (Math.toDegrees(Math.atan2(dx, -dy)) + 360) % 360;       // Saat 12'den sağa doğru
        double gecen = 0;
        for (int i = 0; i < degerler[0].length && toplam > 0; i++) {
            gecen += 360 * degerler[0][i] / toplam;
            if (aci <= gecen) {
                return i;
            }
        }
        return -1;
    }

    // Fare grafiğin üzerindeyken çıkan yazı. Farenin altında değer yoksa null döner.
    public String getToolTipText(MouseEvent e) {
        int sira = siraBul(e.getX(), e.getY());
        if (sira < 0) {
            return null;
        }
        if (ipuclari != null) {
            return ipuclari[sira];
        }
        if (tur == HALKA) {
            return seriler[sira] + ": " + Veri.para(degerler[0][sira]);
        }
        String metin = etiketler[sira];
        for (int s = 0; s < seriler.length; s++) {
            metin += (s == 0 ? " - " : ", ") + seriler[s] + ": " + (para ? Veri.para(degerler[s][sira]) : "" + (int) degerler[s][sira]);
        }
        return metin;
    }
}
