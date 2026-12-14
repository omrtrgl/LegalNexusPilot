import javax.swing.JToggleButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

// TemaAnahtari: Üst bardaki açık/koyu tema anahtarı (Custom Swing).
// Solda ve gri = açık tema, sağda ve mavi = koyu tema. Yuvarlağın içinde güneş veya ay simgesi vardır.
public class TemaAnahtari extends JToggleButton {
    public static final int EN = 54;
    public static final int BOY = 30;

    // Yapıcı metot: koyu tema anahtarının boyutunu ve görünümünü ayarlar.
    public TemaAnahtari(boolean koyu) {
        setSelected(koyu);
        setPreferredSize(new Dimension(EN, BOY));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName("Koyu tema");
        ipucuAyarla();
    }

    // Fareyle üstüne gelince ne yapacağını yazar
    public void ipucuAyarla() {
        setToolTipText(isSelected() ? "Açık temaya geç" : "Koyu temaya geç");
    }

    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int h = getHeight() - 4;
        int w = getWidth() - 4;

        // Yol
        Color yol = isSelected() ? Tasarim.ANA_MAVI : Tasarim.ANAHTAR_KAPALI;
        g2.setColor(yol);
        g2.fillRoundRect(2, 2, w, h, h, h);

        // Yuvarlak düğme: açıkken sağda, kapalıyken solda
        int cap = h - 6;
        int x = isSelected() ? 2 + w - cap - 3 : 5;
        g2.setColor(Color.WHITE);
        g2.fillOval(x, 5, cap, cap);

        // Segoe MDL2 simgeleri: E706 güneş, E708 ay
        String simge = isSelected() ? "" : "";
        g2.setFont(new Font("Segoe MDL2 Assets", Font.PLAIN, 12));
        g2.setColor(yol);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(simge, x + (cap - fm.stringWidth(simge)) / 2, 5 + (cap - fm.getHeight()) / 2 + fm.getAscent());

        // Klavye ile odaklanınca görünür halka (erişilebilirlik)
        if (isFocusOwner()) {
            g2.setColor(Tasarim.MAVI_YAZI);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
        }
        g2.dispose();
    }
}
