import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.util.ArrayList;

// TakvimGunu: Çizgili takvimdeki tek gün kutusu. Takvim ve Ajanda ile Gösterge Paneli aynı kutuyu kullanır.
// Kutu büyükse günün işleri renkli şeritlerle ve adlarıyla, küçükse renkli noktalarla görünür.
public class TakvimGunu extends YuvarlakButon {
    private static final int SERIT = 18;               // Bir iş şeridinin yüksekliği (boşluğuyla)
    private static final String GOREV_RENGI = "#2A78C5";

    private LocalDate gun;                             // Ayın dışındaki boş kutuda null
    private ArrayList<Gorev> isler = new ArrayList<>();
    private boolean secili;

    public TakvimGunu() {
        super("", null, null, Tasarim.YAZI);
    }

    public LocalDate getGun() { return gun; }

    // Butona gününü ve o günün işlerini verir. Tarihi olmayan kutu tıklanamaz.
    public void goster(LocalDate gun, ArrayList<Gorev> isler, boolean secili) {
        this.gun = gun;
        this.isler = isler;
        this.secili = secili;
        setEnabled(gun != null);
        String ad = gun == null ? "" : gun.getDayOfMonth() + " " + Veri.AYLAR[gun.getMonthValue() - 1] + ", " + (isler.isEmpty() ? "iş yok" : isler.size() + " iş");
        getAccessibleContext().setAccessibleName(ad);
        setToolTipText(gun == null ? null : ipucu(ad));
        repaint();
    }

    // Fare üzerine gelince günün işleri alt alta yazar (en çok 8)
    private String ipucu(String ad) {
        String metin = "<html><b>" + ad + "</b>";
        for (int i = 0; i < isler.size() && i < 8; i++) {
            metin += "<br>" + isYazisi(isler.get(i)).replace("&", "&amp;").replace("<", "&lt;");
        }
        return metin + (isler.size() > 8 ? "<br>ve " + (isler.size() - 8) + " iş daha" : "") + "</html>";
    }

    private static String isYazisi(Gorev g) {
        return (g.getSaat() + " " + g.getBaslik()).trim();
    }

    // Takvim kaydının türüne göre renk; görevler ayrı bir mavidir
    static String turRengi(String tur) {
        switch (tur) {
            case "Duruşma":
                return "#8B5CF6";
            case "Son Süre":
                return "#DE4747";
            case "İzin":
                return "#1F9D61";
            default:
                return "#2884DD";
        }
    }

    private static Color isRengi(Gorev g) {
        return Color.decode(g instanceof AjandaKaydi ? turRengi(((AjandaKaydi) g).getTur()) : GOREV_RENGI);
    }

    protected void paintComponent(Graphics g) {
        Graphics2D c = (Graphics2D) g.create();
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        c.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;

        // Zemin ve çizgiler. Komşu kutular bir piksel üst üste biner, böylece çizgiler tek görünür.
        boolean uzerinde = gun != null && getModel().isRollover();
        c.setColor(gun == null ? Tasarim.GUN_ARKA : (secili ? Tasarim.SECILI_ARKA : (uzerinde ? Tasarim.UZERINDE : Tasarim.KART)));
        c.fillRect(0, 0, w, h);
        c.setColor(Tasarim.KENAR);
        c.drawRect(0, 0, w, h);
        if (gun == null) {
            c.dispose();
            return;
        }
        if (secili || isFocusOwner()) {
            c.setColor(Tasarim.MAVI_YAZI);
            c.setStroke(new BasicStroke(2));
            c.drawRect(1, 1, w - 2, h - 2);
            c.setStroke(new BasicStroke(1));
        }

        // Gün numarası: büyük kutuda sol üstte, küçük kutuda ortada; bugün mavi dairenin içindedir
        boolean buyuk = w >= 76 && h >= 24 + SERIT;
        boolean bugun = gun.equals(LocalDate.now());
        c.setFont(bugun || secili ? Tasarim.KUCUK_KALIN : Tasarim.KUCUK);
        FontMetrics olcu = c.getFontMetrics();
        String no = "" + gun.getDayOfMonth();
        int noX = buyuk ? 15 : w / 2;
        int noY = buyuk ? 13 : (isler.isEmpty() ? h / 2 : h / 2 - 4);
        if (bugun) {
            c.setColor(Tasarim.ANA_MAVI);
            c.fillOval(noX - 10, noY - 10, 20, 20);
        }
        c.setColor(bugun ? Color.WHITE : Tasarim.YAZI);
        c.drawString(no, noX - olcu.stringWidth(no) / 2, noY + olcu.getAscent() / 2 - 1);

        if (buyuk) {
            seritleriCiz(c, w, h);
        } else {
            noktalariCiz(c, w, Math.min(h - 6, noY + 14));
        }
        c.dispose();
    }

    // Sığan işler adıyla yazılır; kalanların sayısı son satırdadır
    private void seritleriCiz(Graphics2D c, int w, int h) {
        int sigan = (h - 26) / SERIT;
        int gosterilen = isler.size() <= sigan ? isler.size() : sigan - 1;
        FontMetrics olcu = c.getFontMetrics(Tasarim.KUCUK);
        c.setFont(Tasarim.KUCUK);
        for (int i = 0; i < gosterilen; i++) {
            int y = 25 + i * SERIT;
            Color renk = isRengi(isler.get(i));
            c.setColor(new Color(renk.getRed(), renk.getGreen(), renk.getBlue(), 45));
            c.fillRect(4, y, w - 7, SERIT - 2);
            c.setColor(renk);
            c.fillRect(4, y, 3, SERIT - 2);
            c.setColor(Tasarim.YAZI);
            c.drawString(PanoGrafigi.kisalt(isYazisi(isler.get(i)), olcu, w - 16), 11, y + olcu.getAscent());
        }
        if (gosterilen < isler.size()) {
            if (gosterilen == 0) {                                 // Tek ad bile sığmıyorsa renkler noktayla görünür
                noktalariCiz(c, 90, 33);
            }
            c.setColor(Tasarim.SOLUK_YAZI);
            c.drawString(gosterilen == 0 ? isler.size() + " iş" : "+" + (isler.size() - gosterilen) + " iş daha", 8, 25 + gosterilen * SERIT + olcu.getAscent());
        }
    }

    private void noktalariCiz(Graphics2D c, int w, int y) {
        int adet = Math.min(4, isler.size());
        for (int i = 0; i < adet; i++) {
            c.setColor(isRengi(isler.get(i)));
            c.fillOval(w / 2 - adet * 4 + i * 8 + 1, y - 3, 6, 6);
        }
    }
}
