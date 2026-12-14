import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

// YuvarlakButon: Köşeleri yuvarlatılmış özel buton (Custom Swing).
// JButton sınıfından kalıtım alır; yalnızca çizim (paintComponent) kısmını Java2D ile değiştiririz.
public class YuvarlakButon extends JButton {
    private Color dolguRengi;  // Arka plan rengi (null ise şeffaf)
    private Color kenarRengi;  // Kenarlık rengi (null ise kenarlık yok)

    public YuvarlakButon(String metin, Color dolgu, Color kenar, Color yazi) {
        super(metin);
        dolguRengi = dolgu;
        kenarRengi = kenar;
        setForeground(yazi);
        setFont(Tasarim.KALIN);
        setContentAreaFilled(false);   // Standart Swing arka planını kapat, kendimiz çizeceğiz
        setBorderPainted(false);
        setFocusPainted(false);        // Odak halkasını aşağıda kendimiz çiziyoruz
        setOpaque(false);
        setMargin(new Insets(4, 12, 4, 12));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // Renkleri sonradan değiştirmek için (örnek: seçili menü öğesi, seçili takvim günü)
    public void renkleriAyarla(Color dolgu, Color kenar, Color yazi) {
        dolguRengi = dolgu;
        kenarRengi = kenar;
        setForeground(yazi);
        repaint();
    }

    // Java2D ile yuvarlak köşeli buton çizimi
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;

        // Fare üzerindeyken rengi biraz koyulaştır (hover efekti)
        Color dolgu = dolguRengi;
        if (getModel().isRollover() && isEnabled()) {
            if (dolgu == null || dolgu.equals(Tasarim.KART)) {
                dolgu = Tasarim.UZERINDE;
            } else {
                dolgu = new Color(Math.max(dolgu.getRed() - 20, 0), Math.max(dolgu.getGreen() - 20, 0),
                        Math.max(dolgu.getBlue() - 20, 0));
            }
        }
        if (dolgu != null) {
            g2.setColor(dolgu);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
        }
        // Basılamayan mavi buton renksiz çizilir; yoksa soluk yazı mavinin üstünde okunmaz
        Color kenar = kenarRengi;
        if (!isEnabled() && dolgu != null && dolgu.equals(Tasarim.ANA_MAVI)) {
            g2.setColor(Tasarim.GUN_ARKA);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            kenar = Tasarim.KENAR;
        }
        if (kenar != null) {
            g2.setColor(kenar);
            g2.drawRoundRect(0, 0, w, h, 10, 10);
        }
        // Klavye ile odaklanınca görünür mavi halka (erişilebilirlik)
        if (isFocusOwner()) {
            g2.setColor(Tasarim.MAVI_YAZI);
            g2.setStroke(new BasicStroke(2));
            g2.drawRoundRect(1, 1, w - 2, h - 2, 10, 10);
        }
        g2.dispose();
        super.paintComponent(g); // Yazıyı standart JButton çizer
    }
}
