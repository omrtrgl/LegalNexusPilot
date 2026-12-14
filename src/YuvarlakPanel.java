import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

// YuvarlakPanel: Köşeleri yuvarlatılmış, istenirse hafif gölgeli panel.
// Kart tabanlı tasarımdaki bütün kartlar, rozetler ve etiket kutuları bu sınıftan oluşturulur.
public class YuvarlakPanel extends JPanel {
    private Color dolgu;     // İç renk
    private Color kenar;     // Kenarlık rengi (null ise yok)
    private int kavis;       // Köşe yuvarlaklığı
    private boolean golge;   // Altta hafif gölge olsun mu?

    public YuvarlakPanel(Color dolgu, Color kenar, int kavis, boolean golge) {
        this.dolgu = dolgu;
        this.kenar = kenar;
        this.kavis = kavis;
        this.golge = golge;
        setOpaque(false);   // Köşelerin dışı şeffaf kalsın
        setLayout(null);    // İçerik setBounds ile yerleştirilir
    }

    public void renkleriAyarla(Color dolgu, Color kenar) {
        this.dolgu = dolgu;
        this.kenar = kenar;
        repaint();
    }

    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        if (golge) {
            // Gölge: yarı saydam koyu renk, kartın 3 piksel altına çizilir
            g2.setColor(new Color(16, 24, 40, 18));
            g2.fillRoundRect(0, 3, w, h - 3, kavis, kavis);
            h = h - 3;
        }
        g2.setColor(dolgu);
        g2.fillRoundRect(0, 0, w, h, kavis, kavis);
        if (kenar != null) {
            g2.setColor(kenar);
            g2.drawRoundRect(0, 0, w, h, kavis, kavis);
        }
        g2.dispose();
    }
}
