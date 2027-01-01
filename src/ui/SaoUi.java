package ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.JToolTip;
import javax.swing.ListCellRenderer;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.BasicSliderUI;
import javax.swing.plaf.basic.BasicToolTipUI;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Compact, understated dark UI kit with square-ish panels, subtle grey borders,
 * small inline status text, and cyan reserved strictly for active accents.
 * Zero external dependencies.
 */
public final class SaoUi {

    // Core dark surfaces, subtle neutral greys, and sparse cyan accent
    public static final Color DEEP_NAVY   = new Color(0x09, 0x10, 0x17); // Main window background
    public static final Color PANEL_BLUE  = new Color(0x0F, 0x18, 0x22); // Panel container surface
    public static final Color INPUT_BG    = new Color(0x07, 0x0C, 0x12); // Recessed input & list surface
    public static final Color CTRL_BG     = new Color(0x16, 0x21, 0x2E); // Neutral button / inactive track
    public static final Color CTRL_HOVER  = new Color(0x1D, 0x2B, 0x3B); // Neutral control hover
    public static final Color BORDER_SUBTLE = new Color(0x23, 0x2E, 0x3B); // Subtle grey panel border
    public static final Color BORDER_CTRL   = new Color(0x2D, 0x3A, 0x4A); // Subtle grey control border
    public static final Color BORDER_HOVER  = new Color(0x3E, 0x4F, 0x63); // Hover grey border
    public static final Color HOLO_CYAN   = new Color(0x36, 0xCF, 0xFF); // Primary accent ONLY
    public static final Color LIGHT_CYAN  = new Color(0x7A, 0xE2, 0xFF); // Subtle hover accent ONLY
    public static final Color ICE_WHITE   = new Color(0xE6, 0xEC, 0xF2); // Primary readable text
    public static final Color TEXT_MUTED  = new Color(0x88, 0x96, 0xA8); // Secondary muted grey text
    public static final Color TEXT_DIM    = new Color(0x64, 0x73, 0x85); // Subtle hint grey text
    public static final Color STATUS_ERR  = new Color(0xE5, 0x73, 0x73); // Muted coral for error dot/text
    public static final Color TITLEBAR_BG = new Color(0x0C, 0x13, 0x1B); // Custom dark window title bar
    public static final Color CLOSE_HOVER = new Color(0xC4, 0x2B, 0x1C); // Windows dark-mode close red hover

    public static final int PANEL_ARC = 4;
    public static final int CTRL_ARC  = 4;

    public static final Font FONT_TITLE     = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_SECTION   = new Font("Segoe UI", Font.BOLD, 10);
    public static final Font FONT_STATUS    = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_UI        = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_UI_BOLD   = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_SMALL_BTN = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FONT_HINT      = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_CHIP_KEY  = new Font("Segoe UI", Font.BOLD, 10);
    public static final Font FONT_MONO      = new Font("Consolas", Font.PLAIN, 11);
    public static final Font FONT_MONO_BOLD = new Font("Consolas", Font.BOLD, 11);

    private SaoUi() {}

    public static final class SaoTheme {
        public final boolean isLight = false;
        public final Color bgTop = DEEP_NAVY;
        public final Color bgBottom = DEEP_NAVY;
        public final Color cardTop = PANEL_BLUE;
        public final Color cardBottom = PANEL_BLUE;
        public final Color cardBorder = BORDER_SUBTLE;
        public final Color listBg = INPUT_BG;
        public final Color listHover = new Color(0x13, 0x1E, 0x2A);
        public final Color listSelectedBg = new Color(0x14, 0x24, 0x33);
        public final Color inputBg = INPUT_BG;
        public final Color inputBorder = BORDER_CTRL;
        public final Color text = ICE_WHITE;
        public final Color muted = TEXT_MUTED;
        public final Color dim = TEXT_DIM;
        public final Color accent = HOLO_CYAN;
        public final Color accentText = DEEP_NAVY;
        public final Color accentSoftBg = new Color(0x36, 0xCF, 0xFF, 22);
        public final Color accentSoftBorder = new Color(0x36, 0xCF, 0xFF, 95);
        public final Color neutralTop = CTRL_BG;
        public final Color neutralBottom = CTRL_BG;
        public final Color neutralBorder = BORDER_CTRL;
        public final Color neutralText = ICE_WHITE;
        public final Color switchOffBg = CTRL_BG;
        public final Color switchOffKnob = TEXT_MUTED;
        public final Color ok = HOLO_CYAN;
        public final Color warn = TEXT_MUTED;
        public final Color danger = STATUS_ERR;
        public final Color boxEmpty = BORDER_HOVER;
        public final Color swatchEdge = new Color(255, 255, 255, 45);
        public final Color checkMark = DEEP_NAVY;
        public final Color scrollThumb = new Color(0x2E, 0x3C, 0x4C);
    }

    public static final SaoTheme AINCRAD = new SaoTheme();
    public static final SaoTheme DARK = AINCRAD;
    public static final SaoTheme LIGHT = AINCRAD;

    public static void enableQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Color blend(Color a, Color b, float t) {
        float cl = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * cl);
        int g = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * cl);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * cl);
        int al = Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * cl);
        return new Color(r, g, bl, al);
    }

    /** Installs clean dark UI defaults with subtle grey borders for tooltips, popups, and dialogs. */
    public static void installGlobalUiDefaults() {
        ToolTipManager.sharedInstance().setInitialDelay(250);
        ToolTipManager.sharedInstance().setDismissDelay(9000);

        ColorUIResource deepNavyRes = new ColorUIResource(DEEP_NAVY);
        ColorUIResource panelBlueRes = new ColorUIResource(PANEL_BLUE);
        ColorUIResource ctrlBgRes = new ColorUIResource(CTRL_BG);
        ColorUIResource iceWhiteRes = new ColorUIResource(ICE_WHITE);
        ColorUIResource cyanRes = new ColorUIResource(HOLO_CYAN);

        UIManager.put("ToolTipUI", CleanToolTipUI.class.getName());
        UIManager.put("ToolTip.background", panelBlueRes);
        UIManager.put("ToolTip.foreground", iceWhiteRes);
        UIManager.put("ToolTip.font", new FontUIResource(FONT_HINT));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(5, 8, 5, 8));

        UIManager.put("PopupMenu.background", panelBlueRes);
        UIManager.put("PopupMenu.foreground", iceWhiteRes);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(BORDER_CTRL, 1));

        UIManager.put("Panel.background", deepNavyRes);
        UIManager.put("Panel.foreground", iceWhiteRes);
        UIManager.put("OptionPane.background", deepNavyRes);
        UIManager.put("OptionPane.foreground", iceWhiteRes);
        UIManager.put("OptionPane.messageForeground", iceWhiteRes);
        UIManager.put("Button.background", ctrlBgRes);
        UIManager.put("Button.foreground", iceWhiteRes);
        UIManager.put("Button.select", panelBlueRes);
        UIManager.put("Button.focus", cyanRes);
        UIManager.put("Label.foreground", iceWhiteRes);
    }

    /** Clean square-ish tooltip with dark panel fill and 1px subtle grey border. */
    public static final class CleanToolTipUI extends BasicToolTipUI {
        private static final CleanToolTipUI INSTANCE = new CleanToolTipUI();

        public static ComponentUI createUI(JComponent c) {
            return INSTANCE;
        }

        @Override
        public void installUI(JComponent c) {
            super.installUI(c);
            c.setOpaque(true);
            c.setBackground(PANEL_BLUE);
            c.setForeground(ICE_WHITE);
            c.setFont(FONT_HINT);
            c.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            if (c instanceof JToolTip tip) {
                Window w = javax.swing.SwingUtilities.getWindowAncestor(tip);
                if (w != null) {
                    w.setBackground(PANEL_BLUE);
                }
            }
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = c.getWidth();
            int h = c.getHeight();
            g2.setColor(PANEL_BLUE);
            g2.fillRect(0, 0, w, h);
            g2.setColor(BORDER_HOVER);
            g2.drawRect(0, 0, w - 1, h - 1);

            String tipText = ((JToolTip) c).getTipText();
            if (tipText != null && !tipText.isEmpty()) {
                g2.setFont(c.getFont());
                g2.setColor(ICE_WHITE);
                FontMetrics fm = g2.getFontMetrics();
                Insets in = c.getInsets();
                g2.drawString(tipText, in.left, (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize(JComponent c) {
            String tipText = ((JToolTip) c).getTipText();
            if (tipText == null || tipText.isEmpty()) {
                return new Dimension(0, 0);
            }
            FontMetrics fm = c.getFontMetrics(c.getFont());
            Insets in = c.getInsets();
            return new Dimension(fm.stringWidth(tipText) + in.left + in.right, fm.getHeight() + in.top + in.bottom);
        }
    }

    /** Generates multi-resolution dark SAO crossed-blades app icons (replaces the Java Duke icon). */
    public static List<Image> createAppIcons() {
        int[] sizes = { 16, 20, 24, 32, 48, 64, 128 };
        List<Image> icons = new ArrayList<>(sizes.length);
        for (int sz : sizes) {
            BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            enableQuality(g2);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            paintAppEmblem(g2, 0f, 0f, sz);
            g2.dispose();
            icons.add(img);
        }
        return icons;
    }

    /** Paints a crisp crossed-blades SAO emblem inside a dark square-ish badge. */
    public static void paintAppEmblem(Graphics2D g2, float x, float y, float size) {
        float arc = Math.max(3f, size * 0.22f);
        RoundRectangle2D.Float bg = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, size - 1f, size - 1f, arc, arc);
        g2.setColor(PANEL_BLUE);
        g2.fill(bg);
        g2.setColor(BORDER_HOVER);
        g2.setStroke(new BasicStroke(Math.max(1f, size * 0.055f)));
        g2.draw(bg);

        float strokeMain = Math.max(1.35f, size * 0.105f);
        float strokeGuard = Math.max(1.2f, size * 0.09f);

        // Secondary blade (bottom-right to top-left) in accent cyan
        g2.setColor(HOLO_CYAN);
        g2.setStroke(new BasicStroke(strokeMain, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(x + size * 0.74f, y + size * 0.74f, x + size * 0.24f, y + size * 0.24f));
        g2.setStroke(new BasicStroke(strokeGuard, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(x + size * 0.56f, y + size * 0.72f, x + size * 0.72f, y + size * 0.56f));

        // Primary blade (bottom-left to top-right) in crisp ice white
        g2.setColor(ICE_WHITE);
        g2.setStroke(new BasicStroke(strokeMain, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(x + size * 0.26f, y + size * 0.74f, x + size * 0.76f, y + size * 0.24f));
        g2.setStroke(new BasicStroke(strokeGuard, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Float(x + size * 0.28f, y + size * 0.56f, x + size * 0.44f, y + size * 0.72f));
    }

    /** Custom dark frameless title bar matching the UI (replaces the bright white OS title bar). */
    public static final class WindowTitleBar extends JPanel {
        private Point dragOffset;
        private Point pressScreen;

        public WindowTitleBar(
                JFrame frame,
                String titleText,
                String versionText,
                JComponent rightExtra,
                Runnable onClose) {
            super(new BorderLayout(8, 0));
            setOpaque(true);
            setBackground(TITLEBAR_BG);
            setPreferredSize(new Dimension(100, 32));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 7));
            left.setOpaque(false);

            JComponent emblem = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(17, 17);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    enableQuality(g2);
                    g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                    paintAppEmblem(g2, 0f, 0f, 17f);
                    g2.dispose();
                }
            };

            JLabel titleLbl = new JLabel(titleText);
            titleLbl.setFont(FONT_UI_BOLD);
            titleLbl.setForeground(ICE_WHITE);

            left.add(emblem);
            left.add(titleLbl);
            if (versionText != null && !versionText.isEmpty()) {
                JLabel verLbl = new JLabel(versionText);
                verLbl.setFont(FONT_MONO);
                verLbl.setForeground(TEXT_DIM);
                left.add(verLbl);
            }

            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            right.setOpaque(false);
            if (rightExtra != null) {
                JPanel extraWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
                extraWrap.setOpaque(false);
                extraWrap.add(rightExtra);
                right.add(extraWrap);
            }

            CaptionButton minBtn = new CaptionButton(CaptionKind.MINIMIZE, () -> frame.setState(Frame.ICONIFIED), frame);
            CaptionButton maxBtn = new CaptionButton(CaptionKind.MAXIMIZE, () -> toggleMaximize(frame), frame);
            CaptionButton closeBtn = new CaptionButton(CaptionKind.CLOSE, onClose, frame);
            minBtn.setToolTipText("Minimize");
            maxBtn.setToolTipText("Maximize");
            closeBtn.setToolTipText("Close");

            right.add(minBtn);
            right.add(maxBtn);
            right.add(closeBtn);

            add(left, BorderLayout.WEST);
            add(right, BorderLayout.EAST);

            MouseAdapter dragHandler = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        dragOffset = e.getPoint();
                        pressScreen = e.getLocationOnScreen();
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() == 2 && frame.isResizable()) {
                        toggleMaximize(frame);
                    }
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (dragOffset == null) {
                        return;
                    }
                    Point scr = e.getLocationOnScreen();
                    if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                        if (pressScreen != null && scr.distance(pressScreen) < 5) {
                            return;
                        }
                        int maxW = Math.max(1, frame.getWidth());
                        float ratio = Math.max(0.1f, Math.min(0.9f, dragOffset.x / (float) maxW));
                        frame.setExtendedState(Frame.NORMAL);
                        int restoredW = frame.getWidth();
                        dragOffset = new Point(Math.round(restoredW * ratio), dragOffset.y);
                    }
                    frame.setLocation(scr.x - dragOffset.x, scr.y - dragOffset.y);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    dragOffset = null;
                    pressScreen = null;
                }
            };
            addMouseListener(dragHandler);
            addMouseMotionListener(dragHandler);
            left.addMouseListener(dragHandler);
            left.addMouseMotionListener(dragHandler);
        }

        private static void toggleMaximize(JFrame frame) {
            if ((frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                frame.setExtendedState(Frame.NORMAL);
            } else {
                GraphicsConfiguration gc = frame.getGraphicsConfiguration();
                if (gc != null) {
                    Rectangle bounds = gc.getBounds();
                    Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
                    frame.setMaximizedBounds(new Rectangle(
                            insets.left,
                            insets.top,
                            bounds.width - insets.left - insets.right,
                            bounds.height - insets.top - insets.bottom));
                }
                frame.setExtendedState(Frame.MAXIMIZED_BOTH);
            }
            frame.repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(BORDER_SUBTLE);
            g.fillRect(0, getHeight() - 1, getWidth(), 1);
        }

        private enum CaptionKind { MINIMIZE, MAXIMIZE, CLOSE }

        private static final class CaptionButton extends JButton {
            private final CaptionKind kind;
            private final JFrame frame;

            CaptionButton(CaptionKind kind, Runnable action, JFrame frame) {
                this.kind = kind;
                this.frame = frame;
                setOpaque(false);
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setRolloverEnabled(true);
                setPreferredSize(new Dimension(40, 31));
                if (action != null) {
                    addActionListener(e -> action.run());
                }
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int w = getWidth();
                int h = getHeight();
                boolean hover = getModel().isRollover();
                boolean press = getModel().isPressed();

                if (hover || press) {
                    if (kind == CaptionKind.CLOSE) {
                        g2.setColor(press ? blend(CLOSE_HOVER, DEEP_NAVY, 0.2f) : CLOSE_HOVER);
                    } else {
                        g2.setColor(press ? CTRL_BG : CTRL_HOVER);
                    }
                    g2.fillRect(0, 0, w, h);
                }

                Color iconCol = (kind == CaptionKind.CLOSE && (hover || press))
                        ? Color.WHITE
                        : (hover ? ICE_WHITE : TEXT_MUTED);
                g2.setColor(iconCol);
                int cx = w / 2;
                int cy = h / 2;

                if (kind == CaptionKind.MINIMIZE) {
                    g2.fillRect(cx - 5, cy, 10, 1);
                } else if (kind == CaptionKind.MAXIMIZE) {
                    boolean maxed = frame != null && (frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0;
                    if (maxed) {
                        g2.drawRect(cx - 3, cy - 5, 7, 7);
                        g2.setColor((hover || press) ? CTRL_HOVER : TITLEBAR_BG);
                        g2.fillRect(cx - 5, cy - 3, 7, 7);
                        g2.setColor(iconCol);
                        g2.drawRect(cx - 5, cy - 3, 7, 7);
                    } else {
                        g2.drawRect(cx - 4, cy - 4, 8, 8);
                    }
                } else {
                    g2.setStroke(new BasicStroke(1.25f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
                    g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
                }
                g2.dispose();
            }
        }
    }

    /**
     * Wraps a frameless JFrame with a 1px subtle grey outer border, custom dark WindowTitleBar,
     * and full 8-edge/corner window resizing.
     */
    public static JPanel wrapFramelessWindow(
            JFrame frame,
            String titleText,
            String versionText,
            JComponent rightExtra,
            JComponent contentBody,
            Runnable onClose) {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(DEEP_NAVY);
        shell.setBorder(BorderFactory.createLineBorder(BORDER_CTRL, 1));

        WindowTitleBar titleBar = new WindowTitleBar(frame, titleText, versionText, rightExtra, onClose);
        shell.add(titleBar, BorderLayout.NORTH);
        shell.add(contentBody, BorderLayout.CENTER);

        installWindowResizer(frame, shell);
        return shell;
    }

    private static void installWindowResizer(JFrame frame, JComponent shell) {
        final int grip = 5;
        final int[] activeDir = { 0 };
        final Point[] startMouse = { null };
        final Rectangle[] startBounds = { null };

        // DIR bitmask: 1=N, 2=S, 4=W, 8=E
        java.util.function.BiFunction<Integer, Integer, Integer> hitDir = (mx, my) -> {
            if (!frame.isResizable() || (frame.getExtendedState() & Frame.MAXIMIZED_BOTH) != 0) {
                return 0;
            }
            int w = shell.getWidth();
            int h = shell.getHeight();
            // Keep top-right caption buttons easily clickable except on the outermost 2px rim
            int topGrip = (mx > w - 125) ? 2 : grip;
            int rightGrip = (my < 32) ? 2 : grip;

            int dir = 0;
            if (my < topGrip) dir |= 1;
            else if (my >= h - grip) dir |= 2;
            if (mx < grip) dir |= 4;
            else if (mx >= w - rightGrip) dir |= 8;
            return dir;
        };

        java.util.function.IntFunction<Integer> cursorForDir = (dir) -> switch (dir) {
            case 1 -> Cursor.N_RESIZE_CURSOR;
            case 2 -> Cursor.S_RESIZE_CURSOR;
            case 4 -> Cursor.W_RESIZE_CURSOR;
            case 8 -> Cursor.E_RESIZE_CURSOR;
            case 5 -> Cursor.NW_RESIZE_CURSOR;
            case 9 -> Cursor.NE_RESIZE_CURSOR;
            case 6 -> Cursor.SW_RESIZE_CURSOR;
            case 10 -> Cursor.SE_RESIZE_CURSOR;
            default -> Cursor.DEFAULT_CURSOR;
        };

        AWTEventListener globalResizeListener = event -> {
            if (!(event instanceof MouseEvent me) || !frame.isShowing()) {
                return;
            }
            Component src = me.getComponent();
            if (src == null || (src != frame && javax.swing.SwingUtilities.getWindowAncestor(src) != frame)) {
                return;
            }
            Point pt = javax.swing.SwingUtilities.convertPoint(src, me.getPoint(), shell);
            int id = me.getID();

            if (id == MouseEvent.MOUSE_MOVED) {
                if (activeDir[0] == 0) {
                    int dir = hitDir.apply(pt.x, pt.y);
                    shell.setCursor(Cursor.getPredefinedCursor(cursorForDir.apply(dir)));
                }
            } else if (id == MouseEvent.MOUSE_PRESSED && me.getButton() == MouseEvent.BUTTON1) {
                int dir = hitDir.apply(pt.x, pt.y);
                if (dir != 0) {
                    activeDir[0] = dir;
                    startMouse[0] = me.getLocationOnScreen();
                    startBounds[0] = frame.getBounds();
                    me.consume();
                }
            } else if (id == MouseEvent.MOUSE_DRAGGED && activeDir[0] != 0) {
                Point cur = me.getLocationOnScreen();
                int dx = cur.x - startMouse[0].x;
                int dy = cur.y - startMouse[0].y;
                Rectangle b = new Rectangle(startBounds[0]);
                Dimension min = frame.getMinimumSize();
                int dir = activeDir[0];

                if ((dir & 8) != 0) {
                    b.width = Math.max(min.width, startBounds[0].width + dx);
                }
                if ((dir & 2) != 0) {
                    b.height = Math.max(min.height, startBounds[0].height + dy);
                }
                if ((dir & 4) != 0) {
                    int newW = Math.max(min.width, startBounds[0].width - dx);
                    b.x = startBounds[0].x + (startBounds[0].width - newW);
                    b.width = newW;
                }
                if ((dir & 1) != 0) {
                    int newH = Math.max(min.height, startBounds[0].height - dy);
                    b.y = startBounds[0].y + (startBounds[0].height - newH);
                    b.height = newH;
                }
                frame.setBounds(b);
                frame.validate();
                me.consume();
            } else if (id == MouseEvent.MOUSE_RELEASED && activeDir[0] != 0) {
                activeDir[0] = 0;
                startMouse[0] = null;
                startBounds[0] = null;
                int dir = hitDir.apply(pt.x, pt.y);
                shell.setCursor(Cursor.getPredefinedCursor(cursorForDir.apply(dir)));
                me.consume();
            }
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(
                globalResizeListener,
                java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK);
    }

    /** Compact update dialog using custom dark frameless chrome, square-ish panel, and subtle grey borders. */
    public static boolean showUpdateDialog(JFrame owner, String currentVersion, String latestTag) {
        boolean[] accepted = { false };
        JDialog dialog = new JDialog(owner, "Update Available", true);
        dialog.setUndecorated(true);
        dialog.setIconImages(createAppIcons());
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        Supplier<SaoTheme> theme = () -> AINCRAD;
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(DEEP_NAVY);
        outer.setBorder(BorderFactory.createLineBorder(BORDER_CTRL, 1));

        JPanel dlgBar = new JPanel(new BorderLayout());
        dlgBar.setBackground(TITLEBAR_BG);
        dlgBar.setPreferredSize(new Dimension(100, 30));
        dlgBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE));
        JLabel dlgTitle = new JLabel("  SAO Quality of Life Tool — Update");
        dlgTitle.setFont(FONT_SMALL_BTN);
        dlgTitle.setForeground(ICE_WHITE);
        JButton dlgClose = new JButton("×");
        dlgClose.setFont(FONT_UI_BOLD);
        dlgClose.setForeground(TEXT_MUTED);
        dlgClose.setOpaque(false);
        dlgClose.setContentAreaFilled(false);
        dlgClose.setBorderPainted(false);
        dlgClose.setFocusPainted(false);
        dlgClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        dlgClose.addActionListener(e -> dialog.dispose());
        dlgBar.add(dlgTitle, BorderLayout.WEST);
        dlgBar.add(dlgClose, BorderLayout.EAST);

        Point[] dragPt = { null };
        MouseAdapter dlgDrag = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { dragPt[0] = e.getPoint(); }
            @Override public void mouseDragged(MouseEvent e) {
                if (dragPt[0] != null) {
                    Point s = e.getLocationOnScreen();
                    dialog.setLocation(s.x - dragPt[0].x, s.y - dragPt[0].y);
                }
            }
        };
        dlgBar.addMouseListener(dlgDrag);
        dlgBar.addMouseMotionListener(dlgDrag);

        GradientRootPanel root = new GradientRootPanel(theme);
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        RoundedCardPanel card = new RoundedCardPanel(theme, new Insets(12, 14, 12, 14));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(0f);
        topRow.add(new SectionHeader("UPDATE AVAILABLE", theme), BorderLayout.WEST);
        topRow.add(new PillBadge(latestTag, theme), BorderLayout.EAST);

        JLabel title = new JLabel("A new release of SAO Quality of Life Tool is ready.");
        title.setFont(FONT_UI_BOLD);
        title.setForeground(ICE_WHITE);
        title.setAlignmentX(0f);

        JLabel details = new JLabel("Installed: v" + currentVersion + "   ·   Latest: " + latestTag);
        details.setFont(FONT_HINT);
        details.setForeground(TEXT_MUTED);
        details.setAlignmentX(0f);

        card.add(topRow);
        card.add(Box.createVerticalStrut(8));
        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(details);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        SaoButton laterBtn = SaoButton.neutral("Later", theme);
        SaoButton downloadBtn = SaoButton.primary("Download", theme);
        laterBtn.addActionListener(e -> dialog.dispose());
        downloadBtn.addActionListener(e -> {
            accepted[0] = true;
            dialog.dispose();
        });
        actions.add(laterBtn);
        actions.add(downloadBtn);

        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);

        outer.add(dlgBar, BorderLayout.NORTH);
        outer.add(root, BorderLayout.CENTER);

        dialog.setContentPane(outer);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return accepted[0];
    }

    /** Clean flat root panel without noisy radial gradients. */
    public static final class GradientRootPanel extends JPanel {
        public GradientRootPanel(Supplier<SaoTheme> theme) {
            super(new BorderLayout(0, 8));
            setOpaque(true);
            setBackground(DEEP_NAVY);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(DEEP_NAVY);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    /** Square-ish panel (4px corner radius) with flat dark surface and 1px subtle grey border. */
    public static class RoundedCardPanel extends JPanel {
        private final Supplier<SaoTheme> theme;

        public RoundedCardPanel(Supplier<SaoTheme> theme, Insets padding) {
            this.theme = theme;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(padding.top, padding.left, padding.bottom, padding.right));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            SaoTheme t = theme.get();
            int w = getWidth();
            int h = getHeight();

            g2.setColor(t.cardTop);
            g2.fillRoundRect(0, 0, w, h, PANEL_ARC, PANEL_ARC);

            g2.setColor(t.cardBorder);
            g2.drawRoundRect(0, 0, w - 1, h - 1, PANEL_ARC, PANEL_ARC);
            g2.dispose();
        }
    }

    /** Small inline metadata/version text (no puffy pill border). */
    public static final class PillBadge extends JComponent {
        private final String text;

        public PillBadge(String text, Supplier<SaoTheme> theme) {
            this.text = text;
            setFont(FONT_MONO);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(text) + 4, 16);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            g2.setFont(getFont());
            g2.setColor(TEXT_DIM);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Compact uppercase section title with a slim 2px cyan accent tick. */
    public static final class SectionHeader extends JComponent {
        private final String title;

        public SectionHeader(String title, Supplier<SaoTheme> theme) {
            this.title = title;
            setFont(FONT_SECTION);
            setOpaque(false);
            setAlignmentX(0f);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(title) + 12, 16);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int h = getHeight();
            int barH = 10;
            int barY = (h - barH) / 2;

            g2.setColor(HOLO_CYAN);
            g2.fillRect(0, barY, 2, barH);

            g2.setFont(getFont());
            g2.setColor(TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(title, 7, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Compact yellow Work-in-Progress / warning banner box. */
    public static final class WarningNoticeBox extends JComponent {
        private static final Color WARN_BG     = new Color(0x28, 0x1F, 0x0A);
        private static final Color WARN_BORDER = new Color(0xC9, 0x97, 0x1E);
        private static final Color WARN_ACCENT = new Color(0xFA, 0xCC, 0x15);
        private static final Color WARN_TEXT   = new Color(0xFD, 0xE6, 0x8A);

        private final String message;

        public WarningNoticeBox(String message) {
            this.message = message != null ? message : "";
            setFont(FONT_HINT);
            setOpaque(false);
            setAlignmentX(0f);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(fm.stringWidth(message) + 38, 26);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 26);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(WARN_BG);
            g2.fillRoundRect(0, 0, w, h, PANEL_ARC, PANEL_ARC);

            g2.setColor(WARN_BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 1, PANEL_ARC, PANEL_ARC);

            g2.setColor(WARN_ACCENT);
            g2.fillRect(1, 2, 3, Math.max(2, h - 4));

            // Crisp small warning triangle icon
            int ix = 14;
            int iy = h / 2;
            int[] tx = { ix, ix - 6, ix + 6 };
            int[] ty = { iy - 5, iy + 5, iy + 5 };
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolygon(tx, ty, 3);
            g2.fillRect(ix, iy - 2, 1, 4);
            g2.fillRect(ix, iy + 3, 1, 1);

            g2.setFont(getFont());
            g2.setColor(WARN_TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(message, 26, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Small inline status text with a crisp 5px dot (replaces pill-shaped status labels). */
    public static final class StatusBadge extends JComponent {
        private String text = "Ready";
        private String kind = "muted";

        public StatusBadge(Supplier<SaoTheme> theme) {
            setFont(FONT_STATUS);
            setOpaque(false);
        }

        public void setStatus(String text, String kind) {
            this.text = text != null ? text : "";
            this.kind = kind != null ? kind : "muted";
            revalidate();
            repaint();
        }

        public String getStatusText() {
            return text;
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            return new Dimension(11 + fm.stringWidth(text) + 2, 16);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int h = getHeight();

            Color dotColor;
            Color textColor;
            if ("ok".equals(kind)) {
                dotColor = HOLO_CYAN;
                textColor = ICE_WHITE;
            } else if ("danger".equals(kind)) {
                dotColor = STATUS_ERR;
                textColor = STATUS_ERR;
            } else if ("warn".equals(kind)) {
                dotColor = HOLO_CYAN;
                textColor = TEXT_MUTED;
            } else {
                dotColor = TEXT_DIM;
                textColor = TEXT_DIM;
            }

            int dot = 5;
            int dy = (h - dot) / 2;
            g2.setColor(dotColor);
            g2.fillOval(1, dy, dot, dot);

            g2.setFont(getFont());
            g2.setColor(textColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 10, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** Clean flat navigation tab button with subtle hover and 2px cyan bottom underline when active. */
    public static final class SaoTabButton extends JButton {
        private boolean activeTab;

        public SaoTabButton(String text, boolean activeTab) {
            super(text);
            this.activeTab = activeTab;
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(FONT_SMALL_BTN);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(6, 12, 7, 12));
        }

        public void setActiveTab(boolean active) {
            this.activeTab = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();
            boolean hover = getModel().isRollover();

            if (activeTab) {
                g2.setColor(PANEL_BLUE);
                g2.fillRoundRect(0, 0, w, h, CTRL_ARC, CTRL_ARC);
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, CTRL_ARC, CTRL_ARC);
                g2.setColor(HOLO_CYAN);
                g2.fillRect(1, h - 2, w - 2, 2);
            } else if (hover) {
                g2.setColor(new Color(0x11, 0x1B, 0x26));
                g2.fillRoundRect(0, 0, w, h, CTRL_ARC, CTRL_ARC);
            }

            setForeground(activeTab ? ICE_WHITE : (hover ? ICE_WHITE : TEXT_MUTED));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Compact square-ish toggle switch with subtle grey off-state and clean cyan on-state. */
    public static final class SaoSwitch extends JCheckBox {
        private float progress;
        private final Timer animTimer;

        public SaoSwitch(String text, boolean selected, Supplier<SaoTheme> theme) {
            super(text, selected);
            this.progress = selected ? 1f : 0f;
            setOpaque(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setFont(FONT_UI);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(2, 1, 2, 4));

            this.animTimer = new Timer(15, null);
            this.animTimer.addActionListener(e -> {
                float target = isSelected() ? 1f : 0f;
                float diff = target - progress;
                if (Math.abs(diff) <= 0.09f) {
                    progress = target;
                    animTimer.stop();
                } else {
                    progress += diff * 0.36f;
                }
                repaint();
            });

            addItemListener(e -> {
                if (!animTimer.isRunning()) {
                    animTimer.start();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            Insets in = getInsets();
            int textW = getText() == null || getText().isEmpty() ? 0 : fm.stringWidth(getText()) + 7;
            return new Dimension(in.left + 28 + textW + in.right, Math.max(20, fm.getHeight() + in.top + in.bottom));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            Insets in = getInsets();
            int h = getHeight();
            boolean hover = isEnabled() && getModel().isRollover();

            int swW = 28;
            int swH = 15;
            int swX = in.left;
            int swY = (h - swH) / 2;

            Color trackColor = blend(CTRL_BG, HOLO_CYAN, progress);
            g2.setColor(trackColor);
            g2.fillRoundRect(swX, swY, swW, swH, 6, 6);

            Color borderCol = progress > 0.5f
                    ? HOLO_CYAN
                    : (hover ? BORDER_HOVER : BORDER_CTRL);
            g2.setColor(borderCol);
            g2.drawRoundRect(swX, swY, swW - 1, swH - 1, 6, 6);

            int knobSize = 9;
            int knobY = swY + (swH - knobSize) / 2;
            int knobX = swX + 3 + Math.round((swW - knobSize - 6) * progress);
            g2.setColor(blend(TEXT_MUTED, DEEP_NAVY, progress));
            g2.fillRoundRect(knobX, knobY, knobSize, knobSize, 4, 4);

            String label = getText();
            if (label != null && !label.isEmpty()) {
                g2.setFont(getFont());
                g2.setColor(!isEnabled() ? TEXT_DIM : (hover ? ICE_WHITE : blend(ICE_WHITE, TEXT_MUTED, 0.15f)));
                FontMetrics fm = g2.getFontMetrics();
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(label, swX + swW + 7, ty);
            }
            g2.dispose();
        }
    }

    /** Compact square-ish button (4px radius, zero glow, subtle grey border for neutral, clean cyan accent for primary). */
    public static final class SaoButton extends JButton {
        public enum Kind { PRIMARY, NEUTRAL, WARN }

        private Kind kind;
        private final int arc;

        public SaoButton(String text, Kind kind, Supplier<SaoTheme> theme, Insets pad, int arc) {
            super(text);
            this.kind = kind;
            this.arc = arc;
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(FONT_SMALL_BTN);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(pad.top, pad.left, pad.bottom, pad.right));
        }

        public void setKind(Kind kind) {
            this.kind = kind;
            repaint();
        }

        public static SaoButton primary(String text, Supplier<SaoTheme> theme) {
            return new SaoButton(text, Kind.PRIMARY, theme, new Insets(5, 12, 5, 12), CTRL_ARC);
        }

        public static SaoButton neutral(String text, Supplier<SaoTheme> theme) {
            return new SaoButton(text, Kind.NEUTRAL, theme, new Insets(5, 10, 5, 10), CTRL_ARC);
        }

        public static SaoButton mini(String text, Kind kind, Supplier<SaoTheme> theme) {
            SaoButton b = new SaoButton(text, kind, theme, new Insets(3, 8, 3, 8), 3);
            b.setFont(FONT_HINT);
            return b;
        }

        public static SaoButton warn(String text, Supplier<SaoTheme> theme) {
            return new SaoButton(text, Kind.WARN, theme, new Insets(4, 10, 4, 10), CTRL_ARC);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();
            boolean enabled = isEnabled();
            boolean hover = enabled && getModel().isRollover();
            boolean press = enabled && getModel().isPressed();

            Color fill;
            Color border;
            Color fg;

            if (kind == Kind.PRIMARY) {
                fill = press ? blend(HOLO_CYAN, DEEP_NAVY, 0.22f) : (hover ? LIGHT_CYAN : HOLO_CYAN);
                border = fill;
                fg = DEEP_NAVY;
            } else if (kind == Kind.WARN) {
                fill = hover ? new Color(0x36, 0xCF, 0xFF, 36) : new Color(0x36, 0xCF, 0xFF, 22);
                border = HOLO_CYAN;
                fg = HOLO_CYAN;
            } else {
                fill = press ? INPUT_BG : (hover ? CTRL_HOVER : CTRL_BG);
                border = hover ? BORDER_HOVER : BORDER_CTRL;
                fg = ICE_WHITE;
            }

            if (!enabled) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.40f));
            }

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w, h, arc, arc);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Square-ish dropdown with subtle grey border (cyan border only while open/focused). */
    public static <T> void styleComboBox(JComboBox<T> combo, Supplier<SaoTheme> theme) {
        combo.setOpaque(false);
        combo.setFont(FONT_UI);
        combo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        combo.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 4));

        boolean[] hover = { false };
        combo.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover[0] = true; combo.repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover[0] = false; combo.repaint(); }
        });

        combo.setRenderer(new ListCellRenderer<T>() {
            private final JLabel lbl = new JLabel();
            {
                lbl.setOpaque(true);
                lbl.setFont(FONT_UI);
                lbl.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
            }

            @Override
            public Component getListCellRendererComponent(
                    JList<? extends T> list, T value, int index, boolean isSelected, boolean cellHasFocus) {
                lbl.setText(value == null ? "" : value.toString());
                if (index < 0) {
                    lbl.setOpaque(false);
                    lbl.setForeground(ICE_WHITE);
                } else {
                    lbl.setOpaque(true);
                    lbl.setBackground(isSelected ? CTRL_HOVER : PANEL_BLUE);
                    lbl.setForeground(ICE_WHITE);
                }
                return lbl;
            }
        });

        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        enableQuality(g2);
                        int cx = getWidth() / 2 - 1;
                        int cy = getHeight() / 2;
                        g2.setColor(combo.isPopupVisible() ? HOLO_CYAN : TEXT_MUTED);
                        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx - 3, cy - 1, cx, cy + 2);
                        g2.drawLine(cx, cy + 2, cx + 3, cy - 1);
                        g2.dispose();
                    }
                };
                btn.setOpaque(false);
                btn.setContentAreaFilled(false);
                btn.setBorderPainted(false);
                btn.setFocusPainted(false);
                btn.setPreferredSize(new Dimension(22, 22));
                return btn;
            }

            @Override
            protected ComboPopup createPopup() {
                return new BasicComboPopup(comboBox) {
                    @Override
                    public void show() {
                        setBackground(PANEL_BLUE);
                        setBorder(BorderFactory.createLineBorder(BORDER_HOVER, 1));
                        list.setBackground(PANEL_BLUE);
                        list.setForeground(ICE_WHITE);
                        list.setSelectionBackground(CTRL_HOVER);
                        list.setSelectionForeground(ICE_WHITE);
                        if (scroller != null) {
                            scroller.setBackground(PANEL_BLUE);
                            scroller.getViewport().setBackground(PANEL_BLUE);
                            scroller.setBorder(BorderFactory.createEmptyBorder());
                            styleScrollPane(scroller, theme);
                        }
                        super.show();
                    }
                };
            }

            @Override
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                ListCellRenderer<Object> renderer = comboBox.getRenderer();
                Component c = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
                c.setFont(comboBox.getFont());
                c.setForeground(ICE_WHITE);
                if (c instanceof JComponent jc) {
                    jc.setOpaque(false);
                }
                currentValuePane.paintComponent(g, c, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, true);
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {}

            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int w = c.getWidth();
                int h = c.getHeight();
                g2.setColor(INPUT_BG);
                g2.fillRoundRect(0, 0, w, h, CTRL_ARC, CTRL_ARC);
                Color border = combo.isPopupVisible()
                        ? HOLO_CYAN
                        : (hover[0] ? BORDER_HOVER : BORDER_CTRL);
                g2.setColor(border);
                g2.drawRoundRect(0, 0, w - 1, h - 1, CTRL_ARC, CTRL_ARC);
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    /** Slim slider with dark grey track, clean cyan active bar, and compact circular thumb. */
    public static void styleSlider(JSlider slider, Supplier<SaoTheme> theme) {
        slider.setOpaque(false);
        slider.setFocusable(false);
        slider.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boolean[] hover = { false };
        slider.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover[0] = true; slider.repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover[0] = false; slider.repaint(); }
        });

        slider.setUI(new BasicSliderUI(slider) {
            @Override
            protected Dimension getThumbSize() {
                return new Dimension(12, 12);
            }

            @Override
            public void paintTrack(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int trackH = 4;
                int cy = trackRect.y + (trackRect.height - trackH) / 2;
                int x = trackRect.x;
                int w = trackRect.width;

                g2.setColor(CTRL_BG);
                g2.fillRoundRect(x, cy, w, trackH, 2, 2);
                g2.setColor(BORDER_SUBTLE);
                g2.drawRoundRect(x, cy, w - 1, trackH - 1, 2, 2);

                int fillW = Math.max(0, Math.min(w, (thumbRect.x + thumbRect.width / 2) - x));
                if (fillW > 0) {
                    g2.setColor(HOLO_CYAN);
                    g2.fillRoundRect(x, cy, fillW, trackH, 2, 2);
                }
                g2.dispose();
            }

            @Override
            public void paintThumb(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int cx = thumbRect.x + thumbRect.width / 2;
                int cy = thumbRect.y + thumbRect.height / 2;
                boolean active = hover[0] || isDragging();
                g2.setColor(active ? ICE_WHITE : HOLO_CYAN);
                g2.fillOval(cx - 5, cy - 5, 10, 10);
                g2.dispose();
            }

            @Override
            public void paintFocus(Graphics g) {}
        });
    }

    /** Square-ish search box with subtle grey border (1px cyan border only on keyboard focus). */
    public static final class SearchField extends JPanel {
        private final JTextField field;
        private final JButton clearMiniBtn;
        private final String placeholder;
        private boolean focused = false;
        private boolean hovered = false;

        public SearchField(String placeholder, Supplier<SaoTheme> theme) {
            super(new BorderLayout(4, 0));
            this.placeholder = placeholder;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(4, 24, 4, 6));

            this.field = new JTextField() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (getText().isEmpty() && !isFocusOwner()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        enableQuality(g2);
                        g2.setColor(TEXT_DIM);
                        g2.setFont(FONT_HINT);
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(SearchField.this.placeholder, 1, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                        g2.dispose();
                    }
                }
            };
            this.field.setOpaque(false);
            this.field.setBorder(BorderFactory.createEmptyBorder());
            this.field.setFont(FONT_UI);
            this.field.setSelectedTextColor(DEEP_NAVY);
            this.field.setSelectionColor(HOLO_CYAN);

            this.clearMiniBtn = new JButton("×") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    enableQuality(g2);
                    g2.setColor(getModel().isRollover() ? ICE_WHITE : TEXT_MUTED);
                    g2.setFont(FONT_UI_BOLD);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("×", (getWidth() - fm.stringWidth("×")) / 2, (getHeight() - fm.getHeight()) / 2 + fm.getAscent() - 1);
                    g2.dispose();
                }
            };
            this.clearMiniBtn.setOpaque(false);
            this.clearMiniBtn.setContentAreaFilled(false);
            this.clearMiniBtn.setBorderPainted(false);
            this.clearMiniBtn.setFocusPainted(false);
            this.clearMiniBtn.setPreferredSize(new Dimension(16, 16));
            this.clearMiniBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            this.clearMiniBtn.setVisible(false);
            this.clearMiniBtn.setToolTipText("Clear search");
            this.clearMiniBtn.addActionListener(e -> {
                field.setText("");
                field.requestFocusInWindow();
            });

            MouseAdapter hoverWatch = new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            };
            addMouseListener(hoverWatch);
            this.field.addMouseListener(hoverWatch);

            this.field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e) { focused = false; repaint(); }
            });

            this.field.getDocument().addDocumentListener(new DocumentListener() {
                private void sync() {
                    clearMiniBtn.setVisible(!field.getText().isEmpty());
                    repaint();
                }
                @Override public void insertUpdate(DocumentEvent e) { sync(); }
                @Override public void removeUpdate(DocumentEvent e) { sync(); }
                @Override public void changedUpdate(DocumentEvent e) { sync(); }
            });

            add(this.field, BorderLayout.CENTER);
            add(this.clearMiniBtn, BorderLayout.EAST);
        }

        public JTextField textField() {
            return field;
        }

        public void applyTheme() {
            field.setForeground(ICE_WHITE);
            field.setCaretColor(HOLO_CYAN);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(INPUT_BG);
            g2.fillRoundRect(0, 0, w, h, CTRL_ARC, CTRL_ARC);

            g2.setColor(focused ? HOLO_CYAN : (hovered ? BORDER_HOVER : BORDER_CTRL));
            g2.drawRoundRect(0, 0, w - 1, h - 1, CTRL_ARC, CTRL_ARC);

            g2.setColor(focused ? HOLO_CYAN : TEXT_DIM);
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int cy = h / 2;
            g2.drawOval(8, cy - 5, 7, 7);
            g2.drawLine(14, cy + 1, 17, cy + 4);
            g2.dispose();
        }
    }

    /** Slim subtle grey scrollbar without noisy cyan fills. */
    public static void styleScrollPane(JScrollPane scroll, Supplier<SaoTheme> theme) {
        JScrollBar vbar = scroll.getVerticalScrollBar();
        vbar.setOpaque(false);
        vbar.setPreferredSize(new Dimension(7, 0));
        vbar.setUI(new BasicScrollBarUI() {
            private JButton zeroBtn() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }

            @Override protected JButton createDecreaseButton(int orientation) { return zeroBtn(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroBtn(); }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
                g.setColor(c.getParent() != null && c.getParent().getBackground() != null
                        ? c.getParent().getBackground()
                        : INPUT_BG);
                g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle tb) {
                if (tb.isEmpty() || !scrollbar.isEnabled()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                g2.setColor((isDragging || isThumbRollover()) ? BORDER_HOVER : AINCRAD.scrollThumb);
                g2.fillRoundRect(tb.x + 1, tb.y + 2, Math.max(4, tb.width - 2), Math.max(12, tb.height - 4), 3, 3);
                g2.dispose();
            }
        });
    }

    /** Wrap-aware left-aligned FlowLayout panel so toggle rows never clip when wrapped. */
    public static class WrapFlowPanel extends JPanel {
        private final int hgap;
        private final int vgap;
        private int lastWidth = -1;

        public WrapFlowPanel(int hgap, int vgap) {
            super(new FlowLayout(FlowLayout.LEFT, hgap, vgap));
            this.hgap = hgap;
            this.vgap = vgap;
            setOpaque(false);
            setAlignmentX(0f);
            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    int w = getWidth();
                    if (w != lastWidth) {
                        lastWidth = w;
                        revalidate();
                    }
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension base = super.getPreferredSize();
            int maxW;
            int ownW = getWidth();
            if (ownW > 20) {
                Insets in = getInsets();
                maxW = Math.max(80, ownW - in.left - in.right);
            } else {
                Container parent = getParent();
                int parentW = parent != null ? parent.getWidth() : 0;
                if (parentW <= 20) {
                    return base;
                }
                Insets pin = parent.getInsets();
                int availW = parentW - pin.left - pin.right;
                if (parent.getLayout() instanceof BorderLayout bl) {
                    Component west = bl.getLayoutComponent(parent, BorderLayout.WEST);
                    Component east = bl.getLayoutComponent(parent, BorderLayout.EAST);
                    if (west != null && west != this && west.isVisible()) {
                        availW -= west.getPreferredSize().width + bl.getHgap();
                    }
                    if (east != null && east != this && east.isVisible()) {
                        availW -= east.getPreferredSize().width + bl.getHgap();
                    }
                }
                maxW = Math.max(80, availW);
            }
            int x = hgap;
            int rows = 1;
            int rowH = 20;
            for (int i = 0; i < getComponentCount(); i++) {
                Component c = getComponent(i);
                if (!c.isVisible()) continue;
                Dimension cd = c.getPreferredSize();
                rowH = Math.max(rowH, cd.height);
                if (x > hgap && x + cd.width + hgap > maxW) {
                    rows++;
                    x = hgap + cd.width + hgap;
                } else {
                    x += cd.width + hgap;
                }
            }
            return new Dimension(Math.min(base.width, maxW), rows * (rowH + vgap) + vgap);
        }
    }

    /** Compact neutral grey keycap hint row (no bright cyan spam). */
    public static final class HintChipRow extends WrapFlowPanel {
        public HintChipRow(Supplier<SaoTheme> theme, String[][] pairs) {
            super(6, 2);
            for (String[] pair : pairs) {
                add(new HintChip(pair[0], pair[1]));
            }
        }
    }

    private static final class HintChip extends JComponent {
        private final String keyText;
        private final String descText;

        HintChip(String keyText, String descText) {
            this.keyText = keyText;
            this.descText = descText;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            FontMetrics fk = getFontMetrics(FONT_CHIP_KEY);
            FontMetrics fd = getFontMetrics(FONT_HINT);
            int w = 8 + fk.stringWidth(keyText) + 5 + fd.stringWidth(descText) + 6;
            return new Dimension(w, 19);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int h = getHeight();
            FontMetrics fk = g2.getFontMetrics(FONT_CHIP_KEY);
            FontMetrics fd = g2.getFontMetrics(FONT_HINT);

            int keyW = fk.stringWidth(keyText) + 8;
            g2.setColor(CTRL_BG);
            g2.fillRoundRect(0, 2, keyW, h - 4, 3, 3);
            g2.setColor(BORDER_CTRL);
            g2.drawRoundRect(0, 2, keyW - 1, h - 5, 3, 3);

            g2.setFont(FONT_CHIP_KEY);
            g2.setColor(ICE_WHITE);
            g2.drawString(keyText, 4, (h - fk.getHeight()) / 2 + fk.getAscent());

            g2.setFont(FONT_HINT);
            g2.setColor(TEXT_DIM);
            g2.drawString(descText, keyW + 4, (h - fd.getHeight()) / 2 + fd.getAscent());
            g2.dispose();
        }
    }

    /** Clean square-ish empty state for Painting overlay list. */
    public static final class EmptyPalettePanel extends JComponent {
        private static final String LINK_TEXT = "https://sao.trashwiki.com/painting/";
        private final Runnable onOpenSite;
        private Rectangle linkBounds = new Rectangle();
        private boolean linkHover = false;

        public EmptyPalettePanel(Supplier<SaoTheme> theme) {
            this(theme, null);
        }

        public EmptyPalettePanel(Supplier<SaoTheme> theme, Runnable onOpenSite) {
            this.onOpenSite = onOpenSite;
            setOpaque(false);
            if (onOpenSite != null) {
                setToolTipText("Click link to open " + LINK_TEXT);
                MouseAdapter ma = new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        boolean over = linkBounds.contains(e.getPoint());
                        if (over != linkHover) {
                            linkHover = over;
                            setCursor(Cursor.getPredefinedCursor(over ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                            repaint();
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        if (linkHover) {
                            linkHover = false;
                            setCursor(Cursor.getDefaultCursor());
                            repaint();
                        }
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (linkBounds.contains(e.getPoint())) {
                            onOpenSite.run();
                        }
                    }
                };
                addMouseListener(ma);
                addMouseMotionListener(ma);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(INPUT_BG);
            g2.fillRoundRect(0, 0, w, h, PANEL_ARC, PANEL_ARC);
            g2.setColor(BORDER_SUBTLE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, PANEL_ARC, PANEL_ARC);

            int cx = w / 2;
            int cy = h / 2 - 16;

            g2.setColor(CTRL_BG);
            g2.fillRoundRect(cx - 16, cy - 22, 32, 32, 4, 4);
            g2.setColor(BORDER_CTRL);
            g2.drawRoundRect(cx - 16, cy - 22, 31, 31, 4, 4);

            g2.setColor(HOLO_CYAN);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawRect(cx - 7, cy - 14, 14, 10);
            g2.drawLine(cx - 4, cy - 4, cx - 6, cy + 2);
            g2.drawLine(cx + 4, cy - 4, cx + 6, cy + 2);
            g2.drawLine(cx, cy - 4, cx, cy + 1);

            String title = "No painting overlay loaded";
            g2.setFont(FONT_UI_BOLD);
            FontMetrics ft = g2.getFontMetrics();
            g2.setColor(ICE_WHITE);
            g2.drawString(title, cx - ft.stringWidth(title) / 2, cy + 24);

            String sub = "Get JSON from SAO Painting Converter, then click Paste JSON:";
            g2.setFont(FONT_HINT);
            FontMetrics fs = g2.getFontMetrics();
            g2.setColor(TEXT_DIM);
            g2.drawString(sub, cx - fs.stringWidth(sub) / 2, cy + 39);

            int lw = fs.stringWidth(LINK_TEXT);
            int lx = cx - lw / 2;
            int ly = cy + 55;
            g2.setColor(linkHover ? LIGHT_CYAN : HOLO_CYAN);
            g2.drawString(LINK_TEXT, lx, ly);
            if (linkHover) {
                g2.drawLine(lx, ly + 2, lx + lw, ly + 2);
            }
            linkBounds = new Rectangle(lx - 6, ly - fs.getAscent() - 2, lw + 12, fs.getHeight() + 6);
            g2.dispose();
        }
    }

    /** Clean square-ish empty state for Blacksmithing Blade Designer list. */
    public static final class EmptyBladeOverlayPanel extends JComponent {
        private static final String LINK_TEXT = "https://sao.trashwiki.com/blade-designer/";
        private final Runnable onOpenSite;
        private Rectangle linkBounds = new Rectangle();
        private boolean linkHover = false;

        public EmptyBladeOverlayPanel(Supplier<SaoTheme> theme) {
            this(theme, null);
        }

        public EmptyBladeOverlayPanel(Supplier<SaoTheme> theme, Runnable onOpenSite) {
            this.onOpenSite = onOpenSite;
            setOpaque(false);
            if (onOpenSite != null) {
                setToolTipText("Click link to open " + LINK_TEXT);
                MouseAdapter ma = new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        boolean over = linkBounds.contains(e.getPoint());
                        if (over != linkHover) {
                            linkHover = over;
                            setCursor(Cursor.getPredefinedCursor(over ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                            repaint();
                        }
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        if (linkHover) {
                            linkHover = false;
                            setCursor(Cursor.getDefaultCursor());
                            repaint();
                        }
                    }

                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (linkBounds.contains(e.getPoint())) {
                            onOpenSite.run();
                        }
                    }
                };
                addMouseListener(ma);
                addMouseMotionListener(ma);
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth();
            int h = getHeight();

            g2.setColor(INPUT_BG);
            g2.fillRoundRect(0, 0, w, h, PANEL_ARC, PANEL_ARC);
            g2.setColor(BORDER_SUBTLE);
            g2.drawRoundRect(0, 0, w - 1, h - 1, PANEL_ARC, PANEL_ARC);

            int cx = w / 2;
            int cy = h / 2 - 16;

            g2.setColor(CTRL_BG);
            g2.fillRoundRect(cx - 16, cy - 22, 32, 32, 4, 4);
            g2.setColor(BORDER_CTRL);
            g2.drawRoundRect(cx - 16, cy - 22, 31, 31, 4, 4);

            g2.setColor(HOLO_CYAN);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx - 5, cy - 2, cx + 7, cy - 14);
            g2.drawLine(cx - 8, cy - 5, cx - 2, cy + 1);
            g2.drawLine(cx - 5, cy - 2, cx - 8, cy + 1);
            g2.drawLine(cx - 7, cy + 4, cx + 7, cy + 4);

            String title = "No blade overlay loaded";
            g2.setFont(FONT_UI_BOLD);
            FontMetrics ft = g2.getFontMetrics();
            g2.setColor(ICE_WHITE);
            g2.drawString(title, cx - ft.stringWidth(title) / 2, cy + 24);

            String sub = "Get JSON from SAO Blade Designer, then click Paste JSON:";
            g2.setFont(FONT_HINT);
            FontMetrics fs = g2.getFontMetrics();
            g2.setColor(TEXT_DIM);
            g2.drawString(sub, cx - fs.stringWidth(sub) / 2, cy + 39);

            int lw = fs.stringWidth(LINK_TEXT);
            int lx = cx - lw / 2;
            int ly = cy + 55;
            g2.setColor(linkHover ? LIGHT_CYAN : HOLO_CYAN);
            g2.drawString(LINK_TEXT, lx, ly);
            if (linkHover) {
                g2.drawLine(lx, ly + 2, lx + lw, ly + 2);
            }
            linkBounds = new Rectangle(lx - 6, ly - fs.getAscent() - 2, lw + 12, fs.getHeight() + 6);
            g2.dispose();
        }
    }

    /**
     * Compact single-row Community Panel replacing the bulky generic Discord card:
     * 34x34 square-ish server icon, server title, small inline online/offline counts, and compact Join button.
     */
    public static final class DiscordInviteCard extends RoundedCardPanel {
        private final ServerIconBox iconBox;
        private final JLabel serverNameLabel;
        private final InlineMetaLabel metaLabel;
        private final String displayInvite;

        public DiscordInviteCard(String displayInvite, Supplier<SaoTheme> theme, Runnable onJoin) {
            super(theme, new Insets(8, 10, 8, 10));
            this.displayInvite = displayInvite;
            setLayout(new BorderLayout(10, 0));
            setAlignmentX(0f);

            this.iconBox = new ServerIconBox(onJoin);
            this.iconBox.setToolTipText("Join " + displayInvite);

            JPanel textCol = new JPanel();
            textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
            textCol.setOpaque(false);

            JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            nameRow.setOpaque(false);
            nameRow.setAlignmentX(0f);

            this.serverNameLabel = new JLabel("Community Discord");
            this.serverNameLabel.setFont(FONT_UI_BOLD);
            this.serverNameLabel.setForeground(ICE_WHITE);
            nameRow.add(this.serverNameLabel);

            this.metaLabel = new InlineMetaLabel(displayInvite, onJoin);
            this.metaLabel.setAlignmentX(0f);

            textCol.add(nameRow);
            textCol.add(Box.createVerticalStrut(2));
            textCol.add(this.metaLabel);

            JPanel actionWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
            actionWrap.setOpaque(false);
            SaoButton joinBtn = SaoButton.neutral("Join", theme);
            joinBtn.setToolTipText("Open https://" + displayInvite);
            joinBtn.addActionListener(e -> {
                if (onJoin != null) {
                    onJoin.run();
                }
            });
            actionWrap.add(joinBtn);

            add(this.iconBox, BorderLayout.WEST);
            add(textCol, BorderLayout.CENTER);
            add(actionWrap, BorderLayout.EAST);
        }

        public void updateServerInfo(
                String guildName,
                String description,
                int onlineCount,
                int offlineCount,
                int totalMembers,
                BufferedImage iconImage) {
            if (guildName != null && !guildName.isBlank()) {
                serverNameLabel.setText(guildName.trim());
                iconBox.setInitialsFromName(guildName.trim());
            }
            if (iconImage != null) {
                iconBox.setIconImage(iconImage);
            }
            if (description != null && !description.isBlank()) {
                serverNameLabel.setToolTipText(description.replace('\n', ' ').trim());
            }
            metaLabel.setCounts(onlineCount, offlineCount);
            revalidate();
            repaint();
        }

        public void markOfflineFallback() {
            metaLabel.markFallback();
        }

        private static String formatCount(int n) {
            return String.format("%,d", Math.max(0, n));
        }

        private static final class ServerIconBox extends JComponent {
            private BufferedImage scaledIcon;
            private String initials = "DC";
            private boolean hovered = false;

            ServerIconBox(Runnable onClick) {
                setOpaque(false);
                setPreferredSize(new Dimension(34, 34));
                setMinimumSize(new Dimension(34, 34));
                setMaximumSize(new Dimension(34, 34));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { if (onClick != null) onClick.run(); }
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
                });
            }

            void setInitialsFromName(String name) {
                StringBuilder sb = new StringBuilder();
                for (String p : name.split("\\s+")) {
                    if (!p.isEmpty() && Character.isLetterOrDigit(p.charAt(0))) {
                        sb.append(Character.toUpperCase(p.charAt(0)));
                        if (sb.length() == 2) break;
                    }
                }
                if (sb.length() > 0) {
                    this.initials = sb.toString();
                    repaint();
                }
            }

            void setIconImage(BufferedImage raw) {
                if (raw == null) return;
                int target = 68;
                BufferedImage dst = new BufferedImage(target, target, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = dst.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.drawImage(raw, 0, 0, target, target, null);
                g2.dispose();
                this.scaledIcon = dst;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D.Float box = new RoundRectangle2D.Float(0, 0, w, h, CTRL_ARC, CTRL_ARC);

                g2.setColor(CTRL_BG);
                g2.fill(box);

                if (scaledIcon != null) {
                    Shape oldClip = g2.getClip();
                    g2.clip(box);
                    g2.drawImage(scaledIcon, 0, 0, w, h, null);
                    g2.setClip(oldClip);
                } else {
                    g2.setFont(FONT_CHIP_KEY);
                    g2.setColor(TEXT_MUTED);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(initials, (w - fm.stringWidth(initials)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
                }

                g2.setColor(hovered ? BORDER_HOVER : BORDER_CTRL);
                g2.drawRoundRect(0, 0, w - 1, h - 1, CTRL_ARC, CTRL_ARC);
                g2.dispose();
            }
        }

        private static final class InlineMetaLabel extends JComponent {
            private final String invite;
            private int online = -1;
            private int offline = -1;
            private boolean hovered = false;

            InlineMetaLabel(String invite, Runnable onClick) {
                this.invite = invite;
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText("Click to open https://" + invite);
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { if (onClick != null) onClick.run(); }
                    @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
                });
            }

            void setCounts(int online, int offline) {
                this.online = online;
                this.offline = offline;
                revalidate();
                repaint();
            }

            void markFallback() {
                if (online < 0) {
                    repaint();
                }
            }

            @Override
            public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(FONT_HINT);
                if (online < 0) {
                    return new Dimension(fm.stringWidth(invite) + 4, 15);
                }
                String txt = formatCount(online) + " online   " + formatCount(offline) + " offline   ·   " + invite;
                return new Dimension(fm.stringWidth(txt) + 24, 15);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                int h = getHeight();
                g2.setFont(FONT_HINT);
                FontMetrics fm = g2.getFontMetrics();
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
                int x = 0;

                if (online >= 0) {
                    int dot = 5;
                    int dy = (h - dot) / 2;
                    g2.setColor(HOLO_CYAN);
                    g2.fillOval(x, dy, dot, dot);
                    x += 8;

                    String onStr = formatCount(online) + " online";
                    g2.setColor(TEXT_MUTED);
                    g2.drawString(onStr, x, ty);
                    x += fm.stringWidth(onStr) + 10;

                    g2.setColor(TEXT_DIM);
                    g2.drawOval(x, dy, dot - 1, dot - 1);
                    x += 8;

                    String offStr = formatCount(offline) + " offline  ·  ";
                    g2.setColor(TEXT_DIM);
                    g2.drawString(offStr, x, ty);
                    x += fm.stringWidth(offStr);
                }

                g2.setColor(hovered ? ICE_WHITE : TEXT_DIM);
                g2.drawString(invite, x, ty);
                g2.dispose();
            }
        }
    }
}
