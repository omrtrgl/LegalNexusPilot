import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicCheckBoxUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;

// Tema: Açık ve koyu görünüm. Renklerin kendisi Tasarim sınıfındadır; burada hangi temanın açık olduğu tutulur ve
// Swing'in hazır parçaları (açılır kutu, kaydırma çubuğu, onay kutusu, mesaj penceresi) bu renklere uydurulur.
public class Tema {
    public static boolean koyu = false;      // false = açık tema

    // Temaya göre değişen renk. Bileşenler bu nesneyi bir kez alır; tema değişince aynı nesne öbür rengi verir.
    // Böylece pencereyi yeniden kurmadan, yalnızca yeniden çizerek tema değişir ve formda yazılanlar silinmez.
    public static class Renk extends Color {
        private int koyuDeger;

        public Renk(Color acikRenk, Color koyuRenk) {
            super(acikRenk.getRed(), acikRenk.getGreen(), acikRenk.getBlue());
            koyuDeger = koyuRenk.getRGB();
        }

        // Java2D ve Swing her çizimde rengi bu metottan okur
        public int getRGB() {
            return koyu ? koyuDeger : super.getRGB();
        }
    }

    // Temayı değiştirir ve açık pencereleri yeniden çizer
    public static void ayarla(boolean koyuOlsun) {
        koyu = koyuOlsun;
        for (Window w : Window.getWindows()) {
            htmlYenile(w);
            w.repaint();
        }
    }

    // HTML yazılar rengini ilk çizimde saklar; tema değişince yeniden hazırlanmaları gerekir
    private static void htmlYenile(Container kap) {
        for (Component c : kap.getComponents()) {
            String metin = null;
            if (c instanceof JLabel) {
                metin = ((JLabel) c).getText();
            } else if (c instanceof AbstractButton) {
                metin = ((AbstractButton) c).getText();
            }
            if (metin != null && metin.startsWith("<html>")) {
                ((JComponent) c).updateUI();
            }
            if (c instanceof Container) {
                htmlYenile((Container) c);
            }
        }
    }

    // Program açılırken bir kez çağrılır: hazır Swing parçalarına programın renklerini ve çizimlerini tanıtır
    public static void kur() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.out.println("Sistem görünümü yüklenemedi, varsayılan görünüm kullanılacak.");
        }
        Border inceKenar = BorderFactory.createLineBorder(Tasarim.KENAR, 1);

        // Çizimi değiştirilen parçalar
        UIManager.put("ButtonUI", ButonCizimi.class.getName());
        UIManager.put("CheckBoxUI", OnayCizimi.class.getName());
        UIManager.put("ComboBoxUI", KutuCizimi.class.getName());
        UIManager.put("ScrollBarUI", CubukCizimi.class.getName());
        UIManager.put("TableHeaderUI", "javax.swing.plaf.basic.BasicTableHeaderUI");
        UIManager.put("MenuItemUI", "javax.swing.plaf.basic.BasicMenuItemUI");
        UIManager.put("PopupMenuUI", "javax.swing.plaf.basic.BasicPopupMenuUI");
        UIManager.put("PopupMenuSeparatorUI", "javax.swing.plaf.basic.BasicPopupMenuSeparatorUI");
        UIManager.put("CheckBox.icon", new OnayKutusu());

        // Zemin, yazı ve seçim renkleri
        String[] parcalar = { "Panel", "OptionPane", "Label", "CheckBox", "ComboBox", "List", "Table", "TextField", "PasswordField",
            "TextArea", "MenuItem", "PopupMenu", "ToolTip", "Viewport", "ScrollPane" };
        for (String p : parcalar) {
            UIManager.put(p + ".background", Tasarim.KART);
            UIManager.put(p + ".foreground", Tasarim.YAZI);
            UIManager.put(p + ".selectionBackground", Tasarim.SECILI_ARKA);
            UIManager.put(p + ".selectionForeground", Tasarim.YAZI);
            UIManager.put(p + ".caretForeground", Tasarim.YAZI);
            UIManager.put(p + ".disabledForeground", Tasarim.SOLUK_YAZI);
            UIManager.put(p + ".inactiveForeground", Tasarim.SOLUK_YAZI);
        }
        UIManager.put("MenuItem.acceleratorForeground", Tasarim.SOLUK_YAZI);
        UIManager.put("TableHeader.background", Tasarim.GUN_ARKA);
        UIManager.put("TableHeader.foreground", Tasarim.SOLUK_YAZI);
        UIManager.put("TableHeader.cellBorder", BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 1, Tasarim.KENAR), BorderFactory.createEmptyBorder(5, 6, 5, 6)));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder(1, 1, 1, 1));
        UIManager.put("Separator.foreground", Tasarim.KENAR);
        UIManager.put("Separator.background", Tasarim.KART);
        UIManager.put("ComboBox.border", inceKenar);
        UIManager.put("ComboBox.padding", new Insets(2, 8, 2, 4));
        UIManager.put("ComboBox.disabledBackground", Tasarim.GUN_ARKA);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("PopupMenu.border", BorderFactory.createCompoundBorder(inceKenar, BorderFactory.createEmptyBorder(4, 4, 4, 4)));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(inceKenar, BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        UIManager.put("ToolTip.font", Tasarim.KUCUK);

        // Mesaj ve onay pencereleri
        UIManager.put("OptionPane.messageForeground", Tasarim.YAZI);
        UIManager.put("OptionPane.messageFont", Tasarim.YAZI_TIPI);
        UIManager.put("OptionPane.buttonFont", Tasarim.KUCUK_KALIN);
        UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(20, 22, 18, 22));
        UIManager.put("OptionPane.buttonAreaBorder", BorderFactory.createEmptyBorder(20, 0, 0, 0));
        UIManager.put("OptionPane.buttonOrientation", SwingConstants.RIGHT);     // Butonlar sağ altta durur
        UIManager.put("OptionPane.buttonPadding", 8);
        UIManager.put("OptionPane.informationIcon", new Simge("i", Tasarim.SECILI_ARKA, Tasarim.MAVI_YAZI));
        UIManager.put("OptionPane.questionIcon", new Simge("?", Tasarim.SECILI_ARKA, Tasarim.MAVI_YAZI));
        UIManager.put("OptionPane.warningIcon", new Simge("!", Tasarim.TURUNCU_ACIK, Tasarim.TURUNCU));
        UIManager.put("OptionPane.errorIcon", new Simge("!", Tasarim.KIRMIZI_ACIK, Tasarim.KIRMIZI));
        UIManager.put("OptionPane.yesButtonText", "Evet");
        UIManager.put("OptionPane.noButtonText", "Hayır");
        UIManager.put("OptionPane.okButtonText", "Tamam");
        UIManager.put("OptionPane.cancelButtonText", "Vazgeç");

        // Dosya seçme penceresi
        UIManager.put("ToggleButtonUI", KisayolCizimi.class.getName());
        UIManager.put("ToggleButton.background", Tasarim.KART);
        UIManager.put("ToggleButton.select", Tasarim.SECILI_ARKA);
        UIManager.put("ToolBarUI", "javax.swing.plaf.basic.BasicToolBarUI");
        String[] seritler = { "ToolBar.background", "ToolBar.shadow", "ToolBar.highlight", "ToolBar.light", "ToolBar.darkShadow",
            "FileChooser.listViewBackground" };
        for (String p : seritler) {
            UIManager.put(p, Tasarim.KART);
        }
        UIManager.put("ToolBar.foreground", Tasarim.YAZI);
        UIManager.put("FileChooser.listViewBorder", inceKenar);
        UIManager.put("FileChooser.openDialogTitleText", "Dosya Seç");
        UIManager.put("FileChooser.saveDialogTitleText", "Kaydet");
        UIManager.put("FileChooser.lookInLabelText", "Konum:");
        UIManager.put("FileChooser.saveInLabelText", "Konum:");
        UIManager.put("FileChooser.fileNameLabelText", "Dosya adı:");
        UIManager.put("FileChooser.filesOfTypeLabelText", "Dosya türü:");
        UIManager.put("FileChooser.acceptAllFileFilterText", "Bütün dosyalar");
        UIManager.put("FileChooser.openButtonText", "Aç");
        UIManager.put("FileChooser.saveButtonText", "Kaydet");
        UIManager.put("FileChooser.cancelButtonText", "Vazgeç");
        UIManager.put("TextField.font", Tasarim.YAZI_TIPI);
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(inceKenar, BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    }

    private static Graphics2D yumusat(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    // Aşağı bakan ok ("v"), açılır kutuda kullanılır
    private static void okCiz(Graphics2D g2, int x, int y, Color renk) {
        g2.setColor(renk);
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawLine(x - 4, y - 2, x, y + 2);
        g2.drawLine(x, y + 2, x + 4, y - 2);
    }

    // ---------------- Hazır parçaların çizimi ----------------

    // Buton: mesaj pencerelerindeki butonları programın butonlarına benzetir. YuvarlakButon kendi zeminini
    // kendisi çizer, buradan yalnızca pasif yazının rengini alır.
    public static class ButonCizimi extends BasicButtonUI {
        public static ComponentUI createUI(JComponent c) {
            return new ButonCizimi();
        }

        protected void installDefaults(AbstractButton b) {
            super.installDefaults(b);
            if (!(b instanceof YuvarlakButon) && b.getIcon() == null) {
                b.setOpaque(false);
                b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.setRolloverEnabled(true);
            }
        }

        public void paint(Graphics g, JComponent c) {
            if (!(c instanceof YuvarlakButon)) {
                JButton b = (JButton) c;
                boolean birincil = b.isDefaultButton() && b.isEnabled();      // Enter tuşunun bastığı buton mavi görünür
                Color zemin = b.getModel().isRollover() ? Tasarim.UZERINDE : Tasarim.KART;
                b.setForeground(birincil ? Color.WHITE : Tasarim.YAZI);
                Graphics2D g2 = yumusat(g);
                g2.setColor(birincil ? Tasarim.ANA_MAVI : zemin);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                g2.setColor(birincil ? Tasarim.ANA_MAVI : Tasarim.KENAR);
                g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                if (b.isFocusOwner()) {
                    g2.setColor(birincil ? Color.WHITE : Tasarim.MAVI_YAZI);
                    g2.drawRoundRect(3, 3, c.getWidth() - 7, c.getHeight() - 7, 7, 7);
                }
                g2.dispose();
            }
            super.paint(g, c);
        }

        protected void paintFocus(Graphics g, AbstractButton b, Rectangle yaziAlani, Rectangle metin, Rectangle simge) {
            // Odak halkası yukarıda ve YuvarlakButon'da çizilir
        }

        // Butonun yazısını çizer. Pasif butonda yazı soluk renkte olur.
        protected void paintText(Graphics g, AbstractButton b, Rectangle alan, String metin) {
            if (b.isEnabled()) {
                super.paintText(g, b, alan, metin);
                return;
            }
            Graphics2D g2 = yumusat(g);
            g2.setFont(b.getFont());
            g2.setColor(Tasarim.PASIF_YAZI);
            g2.drawString(metin, alan.x, alan.y + b.getFontMetrics(b.getFont()).getAscent());
            g2.dispose();
        }
    }

    // Dosya seçme penceresinin solundaki kısayollar (Masaüstü, Belgeler...): Windows yazıyı hep siyah yazar
    public static class KisayolCizimi extends BasicToggleButtonUI {
        public static ComponentUI createUI(JComponent c) {
            return new KisayolCizimi();
        }

        protected void paintText(Graphics g, AbstractButton b, Rectangle alan, String metin) {
            b.setForeground(Tasarim.YAZI);
            super.paintText(g, b, alan, metin);
        }
    }

    // Onay kutusunun yazısı: basılamıyorsa soluk ama okunur renkte yazılır
    public static class OnayCizimi extends BasicCheckBoxUI {
        public static ComponentUI createUI(JComponent c) {
            return new OnayCizimi();
        }

        protected void paintText(Graphics g, JComponent c, Rectangle alan, String metin) {
            Graphics2D g2 = yumusat(g);
            g2.setFont(c.getFont());
            g2.setColor(c.isEnabled() ? c.getForeground() : Tasarim.PASIF_YAZI);
            g2.drawString(metin, alan.x, alan.y + c.getFontMetrics(c.getFont()).getAscent());
            g2.dispose();
        }

        protected void paintFocus(Graphics g, Rectangle yazi, Dimension boyut) {
            // Odak halkası OnayKutusu simgesinde çizilir
        }
    }

    // Açılır seçim kutusu
    public static class KutuCizimi extends BasicComboBoxUI {
        public static ComponentUI createUI(JComponent c) {
            return new KutuCizimi();
        }

        // Açılan listenin kenarlığı (Swing'de siyahtır)
        protected ComboPopup createPopup() {
            BasicComboPopup liste = new BasicComboPopup(comboBox);
            liste.setBorder(BorderFactory.createLineBorder(Tasarim.KENAR, 1));
            return liste;
        }

        // Açılır kutunun sağındaki oku çizen buton.
        protected JButton createArrowButton() {
            JButton ok = new JButton() {
                public void paint(Graphics g) {
                    Graphics2D g2 = yumusat(g);
                    g2.setColor(comboBox.isEnabled() ? Tasarim.KART : Tasarim.GUN_ARKA);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    okCiz(g2, getWidth() / 2, getHeight() / 2, Tasarim.SOLUK_YAZI);
                    g2.dispose();
                }
            };
            ok.setFocusable(false);
            return ok;
        }

        // Kutuda yazan seçili değerin zemini: odaktayken açık mavi, değilse kart rengi
        public void paintCurrentValueBackground(Graphics g, Rectangle alan, boolean odakta) {
            g.setColor(comboBox.isEnabled() ? Tasarim.KART : Tasarim.GUN_ARKA);
            g.fillRect(alan.x, alan.y, alan.width, alan.height);
        }

        public void paint(Graphics g, JComponent c) {
            g.setColor(comboBox.isEnabled() ? Tasarim.KART : Tasarim.GUN_ARKA);
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
            super.paint(g, c);
            if (c.isFocusOwner()) {
                g.setColor(Tasarim.MAVI_YAZI);
                g.drawRect(1, 1, c.getWidth() - 3, c.getHeight() - 3);
            }
        }

        public void paintCurrentValue(Graphics g, Rectangle alan, boolean odakta) {
            super.paintCurrentValue(g, alan, false);       // Odak, zemin yerine kenardaki mavi çizgiyle gösterilir
        }
    }

    // Kaydırma çubuğu: ok düğmesi yok, yuvarlak uçlu ince tutamak var
    public static class CubukCizimi extends BasicScrollBarUI {
        public static ComponentUI createUI(JComponent c) {
            return new CubukCizimi();
        }

        protected JButton createDecreaseButton(int yon) {
            return bosDugme();
        }

        protected JButton createIncreaseButton(int yon) {
            return bosDugme();
        }

        private JButton bosDugme() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            b.setFocusable(false);
            return b;
        }

        protected Dimension getMinimumThumbSize() {
            return new Dimension(12, 32);
        }

        protected void paintTrack(Graphics g, JComponent c, Rectangle alan) {
            Container ust = c.getParent();
            boolean sayfa = ust != null && ust.getParent() != null && !(ust.getParent() instanceof YuvarlakPanel);
            g.setColor(sayfa ? Tasarim.GUN_ARKA : Tasarim.KART);
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }

        // Kaydırma çubuğunun tutulan parçasını çizer. Fare üzerindeyken koyulaşır.
        protected void paintThumb(Graphics g, JComponent c, Rectangle alan) {
            if (alan.isEmpty()) {
                return;
            }
            Graphics2D g2 = yumusat(g);
            g2.setColor(isDragging || isThumbRollover() ? Tasarim.SOLUK_YAZI : Tasarim.TUTAMAK);
            boolean dikey = ((JScrollBar) c).getOrientation() == JScrollBar.VERTICAL;
            if (dikey) {
                g2.fillRoundRect(alan.x + 3, alan.y + 2, alan.width - 6, alan.height - 4, 6, 6);
            } else {
                g2.fillRoundRect(alan.x + 2, alan.y + 3, alan.width - 4, alan.height - 6, 6, 6);
            }
            g2.dispose();
        }
    }

    // Onay kutusu: boşken çerçeve, işaretliyken mavi zeminde beyaz tik
    public static class OnayKutusu implements Icon {
        public int getIconWidth() { return 16; }
        public int getIconHeight() { return 16; }

        // Onay kutusunu çizer: seçiliyse dolu kutu ve tik, değilse boş kutu.
        public void paintIcon(Component c, Graphics g, int x, int y) {
            JCheckBox kutu = (JCheckBox) c;
            Graphics2D g2 = yumusat(g);
            boolean secili = kutu.isSelected();
            g2.setColor(secili ? (kutu.isEnabled() ? Tasarim.ANA_MAVI : Tasarim.TUTAMAK)
                    : (kutu.isEnabled() ? Tasarim.KART : Tasarim.GUN_ARKA));
            g2.fillRoundRect(x, y, 15, 15, 5, 5);
            if (!secili) {
                g2.setColor(kutu.isEnabled() ? Tasarim.SOLUK_YAZI : Tasarim.KENAR);
                g2.drawRoundRect(x, y, 15, 15, 5, 5);
            } else {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2));
                g2.drawLine(x + 4, y + 8, x + 7, y + 11);
                g2.drawLine(x + 7, y + 11, x + 12, y + 5);
            }
            if (kutu.isFocusOwner()) {
                g2.setStroke(new BasicStroke(1));
                g2.setColor(Tasarim.MAVI_YAZI);
                g2.drawRoundRect(x - 2, y - 2, 19, 19, 7, 7);
            }
            g2.dispose();
        }
    }

    // Mesaj pencerelerindeki yuvarlak simge (i, ?, !)
    public static class Simge implements Icon {
        private String harf;
        private Color zemin;
        private Color renk;

        public Simge(String harf, Color zemin, Color renk) {
            this.harf = harf;
            this.zemin = zemin;
            this.renk = renk;
        }

        public int getIconWidth() { return 40; }
        public int getIconHeight() { return 40; }

        // Renkli daireyi ve ortasına harfi çizer.
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = yumusat(g);
            g2.setColor(zemin);
            g2.fillOval(x, y, 39, 39);
            g2.setColor(renk);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 20));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(harf, x + (40 - fm.stringWidth(harf)) / 2, y + (40 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
