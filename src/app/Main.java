package app;

import blacksmithing.BlacksmithOverlay;
import painting.PaintingColorCheck;
import ui.SaoUi;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStreamReader;
import javax.imageio.ImageIO;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Main {

    private static volatile HttpServer bladeBridgeServer = null;

    private static Preferences userPrefs() {
        return Preferences.userRoot().node("/painting");
    }

    private static final String APP_VERSION = "0.6.4";
    private static final String GITHUB_REPO_DISPLAY = "github.com/fembexx/SAO-QoL";
    private static final String GITHUB_REPO_URL = "https://github.com/fembexx/SAO-QoL";
    private static final String PAINTING_SITE_DISPLAY = "sao.trashwiki.com/painting/";
    private static final String PAINTING_SITE_URL = "https://sao.trashwiki.com/painting/";
    private static final String BLADE_DESIGNER_DISPLAY = "sao.trashwiki.com/blade-designer/";
    private static final String BLADE_DESIGNER_URL = "https://sao.trashwiki.com/blade-designer/";
    private static final String RELEASES_API_URL = "https://api.github.com/repos/fembexx/SAO-QoL/releases/latest";
    private static final String RELEASES_PAGE_URL = "https://github.com/fembexx/SAO-QoL/releases";
    private static final String DISCORD_INVITE_CODE = "vg96GHMRev";
    private static final String DISCORD_INVITE_DISPLAY = "discord.gg/" + DISCORD_INVITE_CODE;
    private static final String DISCORD_INVITE_URL = "https://discord.gg/" + DISCORD_INVITE_CODE;
    private static final String DISCORD_API_URL = "https://discord.com/api/v10/invites/" + DISCORD_INVITE_CODE + "?with_counts=true";
    private static final Pattern DISCORD_GUILD_START = Pattern.compile("\"guild\"\\s*:\\s*\\{");
    private static final Pattern DISCORD_PRESENCE_COUNT = Pattern.compile("\"approximate_presence_count\"\\s*:\\s*(\\d+)");
    private static final Pattern DISCORD_MEMBER_COUNT = Pattern.compile("\"approximate_member_count\"\\s*:\\s*(\\d+)");

    private static final Path OVERLAY_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay.json");
    private static final Path OVERLAY_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay.json.tmp");
    private static final Path CONFIG_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay-cfg.txt");
    private static final Path CONFIG_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-overlay-cfg.txt.tmp");
    private static final Path PROGRESS_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-progress.txt");
    private static final Path PROGRESS_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Painting-progress.txt.tmp");
    private static final Path MISC_PREVIEW_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Misc-weapon-preview.json");
    private static final Path MISC_PREVIEW_TMP_FILE = Path.of(System.getProperty("java.io.tmpdir"), "Misc-weapon-preview.json.tmp");
    private static final Pattern INT_W = Pattern.compile("\"w\"\\s*:\\s*(\\d+)");
    private static final Pattern INT_H = Pattern.compile("\"h\"\\s*:\\s*(\\d+)");
    private static final Pattern PIXELS_ARR = Pattern.compile("\"pixels\"\\s*:\\s*\\[");
    private static final Pattern PALETTE_START = Pattern.compile("\"palette\"\\s*:\\s*\\{");
    private static final Pattern PALETTE_ENTRY = Pattern.compile("\"#([0-9a-fA-F]{6})\"\\s*:\\s*\\{([^}]*)\\}");
    private static final Pattern JSON_NAME = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern JSON_RECIPE = Pattern.compile("\"recipe\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern GH_TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern GH_URL = Pattern.compile("\"html_url\"\\s*:\\s*\"(https://github\\.com/[^\"]+/releases/[^\"]+)\"");

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 10);
    private static final Font FONT_STATUS = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_UI = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_UI_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_HINT = new Font("Segoe UI", Font.PLAIN, 11);

    private static volatile String activePid = null;
    private static volatile String activeTempJarPath = null;
    private static volatile boolean busy = false;
    private static volatile boolean hasOverlay = false;
    private static volatile int loadedOverlayW = 0;
    private static volatile int loadedOverlayH = 0;
    private static volatile boolean cfgDirty = false;
    private static volatile boolean cfgEnabled = true;
    private static volatile int cfgOpacity = 45;
    private static volatile String cfgFilter = "all";
    private static volatile boolean cfgPaintZoom = true;
    private static volatile boolean cfgPaintPan = true;
    private static volatile boolean cfgPaintEyedropper = true;
    private static volatile boolean cfgPaintGrid = true;
    private static volatile int cfgPaintDragSens = 100;
    private static volatile int cfgPaintZoomSens = 80;
    private static volatile int cfgPaintResetSeq = 0;
    private static volatile boolean cfgHideEasel = true;
    private static volatile boolean cfgColorCheck = false;
    private static volatile boolean cfgGlow = false;
    private static volatile boolean cfgForgeZoom = true;
    private static volatile boolean cfgForgeOrbit = true;
    private static volatile boolean cfgForgeHiltSpin = true;
    private static volatile int cfgForgeSens = 45;
    private static volatile int cfgForgeZoomSens = 80;
    private static volatile int cfgForgeResetSeq = 0;
    private static volatile boolean cfgMiscInspect = true;
    private static volatile int cfgMiscDragSens = 45;
    private static volatile int cfgMiscZoomSens = 80;
    private static volatile int cfgMiscResetSeq = 0;
    private static volatile int cfgMiscShowWeaponSeq = 0;
    private static volatile boolean cfgFishHud = true;
    private static volatile boolean cfgFishRadar = true;
    private static volatile int cfgFishScale = 100;
    private static volatile int cfgFishYOffset = 0;
    private static volatile boolean cfgWriterRunning = false;

    private static volatile boolean hasBsOverlay = false;
    private static volatile boolean bsCfgDirty = false;
    private static volatile boolean bsCfgEnabled = true;
    private static volatile int bsCfgOpacity = 45;
    private static volatile String bsCfgFilter = "all";
    private static volatile boolean bsCfgToolCheck = false;
    private static volatile boolean bsCfgWriterRunning = false;

    private static final int[] SAO_DYE_ARGB = {
        -856606, -881358, -3908917, -10110758,
        -863159, -6501563, -1269575, -11183770,
        -4670528, -14181729, -7974730, -12164165,
        -7905987, -11503044, -4374207, -14474452
    };
    private static final int[] SAO_DYE_R = new int[16];
    private static final int[] SAO_DYE_G = new int[16];
    private static final int[] SAO_DYE_B = new int[16];
    private static final int[][] MIX_RATIOS = { { 1, 1 }, { 2, 1 }, { 1, 2 }, { 3, 1 }, { 1, 3 } };
    static {
        for (int i = 0; i < SAO_DYE_ARGB.length; i++) {
            int c = SAO_DYE_ARGB[i];
            SAO_DYE_R[i] = (c >>> 16) & 0xFF;
            SAO_DYE_G[i] = (c >>> 8) & 0xFF;
            SAO_DYE_B[i] = c & 0xFF;
        }
    }
    private static final String[] SAO_DYE_NAMES = {
        "White", "Orange", "Magenta", "Light Blue",
        "Yellow", "Lime", "Pink", "Gray",
        "Light Gray", "Cyan", "Purple", "Blue",
        "Brown", "Green", "Red", "Black"
    };

    private Main() {}

    public static final class ColorEntry {
        public final int rgb;
        public final String baseLabel;
        public final String hex;
        public final String filterKey;
        public final String colorName;
        public final String recipeText;
        public final int count;
        public int remaining;
        public boolean selected;

        public ColorEntry(int rgb, String baseLabel, String hex, int count, boolean selected) {
            this(rgb, baseLabel, hex, hex, count, selected);
        }

        public ColorEntry(int rgb, String baseLabel, String hex, String filterKey, int count, boolean selected) {
            this(rgb, baseLabel, hex, filterKey, null, null, count, selected);
        }

        public ColorEntry(
                int rgb,
                String baseLabel,
                String hex,
                String filterKey,
                String colorName,
                String recipeText,
                int count,
                boolean selected) {
            this.rgb = rgb;
            this.baseLabel = baseLabel;
            this.hex = hex;
            this.filterKey = filterKey;
            this.colorName = colorName;
            this.recipeText = recipeText;
            this.count = count;
            this.remaining = count;
            this.selected = selected;
        }

        public String displayLabel() {
            return baseLabel + "  -  " + remaining + " left / " + count + " px";
        }

        public boolean matchesSearch(String queryLower) {
            if (queryLower == null || queryLower.isEmpty()) {
                return true;
            }
            return baseLabel.toLowerCase().contains(queryLower)
                    || hex.toLowerCase().contains(queryLower)
                    || (filterKey != null && filterKey.toLowerCase().contains(queryLower))
                    || (colorName != null && colorName.toLowerCase().contains(queryLower))
                    || (recipeText != null && recipeText.toLowerCase().contains(queryLower));
        }
    }

    public static final class ProcessEntry {
        public final String pid;
        public final String label;
        public final boolean isMinecraft;

        public ProcessEntry(String pid, String label, boolean isMinecraft) {
            this.pid = pid;
            this.label = label;
            this.isMinecraft = isMinecraft;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "--cli".equals(args[0])) {
            String pidOverride = args.length > 1 ? args[1] : null;
            runCli(pidOverride);
            return;
        }

        String pidOverride = (args.length > 0 && !args[0].isBlank()) ? args[0].trim() : null;
        SwingUtilities.invokeLater(() -> createAndShowGui(pidOverride));
    }

    private static void runCli(String pidOverride) {
        try {
            String pid = (pidOverride != null && !pidOverride.isBlank()) ? pidOverride : findMinecraftPid();
            if (pid == null) {
                System.err.println("Could not find a running Minecraft / NeoForge process.");
                System.exit(1);
                return;
            }
            injectInto(pid);
            System.out.println("Injected SAO Quality of Life Tool into Minecraft (PID " + pid + ")!");
        } catch (Throwable t) {
            t.printStackTrace(System.err);
            System.exit(1);
        }
    }

    private static void createAndShowGui(String pidOverride) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SaoUi.installGlobalUiDefaults();

        SaoUi.SaoTheme[] activeTheme = { SaoUi.AINCRAD };
        Supplier<SaoUi.SaoTheme> themeRef = () -> activeTheme[0];

        JFrame frame = new JFrame("SAO Quality of Life Tool v" + APP_VERSION);
        frame.setUndecorated(true);
        frame.setIconImages(SaoUi.createAppIcons());
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.setBackground(SaoUi.DEEP_NAVY);
        frame.setResizable(true);
        frame.setMinimumSize(new Dimension(565, 275));

        SaoUi.GradientRootPanel root = new SaoUi.GradientRootPanel(themeRef);

        SaoUi.SaoButton updateBannerBtn = SaoUi.SaoButton.warn("Update available", themeRef);
        updateBannerBtn.setVisible(false);

        JPanel windowShell = SaoUi.wrapFramelessWindow(
                frame,
                "SAO Quality of Life Tool",
                "v" + APP_VERSION,
                updateBannerBtn,
                root,
                () -> frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING)));

        // --- Center Stack with Clean Square-ish Tabs (Home / Painting / Blacksmithing / Misc) ---
        JPanel centerStack = new JPanel(new BorderLayout(0, 8));
        centerStack.setOpaque(false);

        JPanel tabStripWrap = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(SaoUi.BORDER_SUBTLE);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        tabStripWrap.setOpaque(false);

        JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        tabBar.setOpaque(false);
        tabBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 1, 0));
        SaoUi.SaoTabButton tabHomeBtn = new SaoUi.SaoTabButton("Home", true);
        SaoUi.SaoTabButton tabPaintingBtn = new SaoUi.SaoTabButton("Painting", false);
        SaoUi.SaoTabButton tabBlacksmithBtn = new SaoUi.SaoTabButton("Blacksmithing", false);
        SaoUi.SaoTabButton tabFishingBtn = new SaoUi.SaoTabButton("Fishing", false);
        SaoUi.SaoTabButton tabMiscBtn = new SaoUi.SaoTabButton("Misc", false);
        tabBar.add(tabHomeBtn);
        tabBar.add(tabPaintingBtn);
        tabBar.add(tabBlacksmithBtn);
        tabBar.add(tabFishingBtn);
        tabBar.add(tabMiscBtn);
        tabStripWrap.add(tabBar, BorderLayout.WEST);

        CardLayout mainTabLayout = new CardLayout() {
            @Override
            public Dimension preferredLayoutSize(Container parent) {
                synchronized (parent.getTreeLock()) {
                    Insets insets = parent.getInsets();
                    for (int i = 0; i < parent.getComponentCount(); i++) {
                        Component comp = parent.getComponent(i);
                        if (comp.isVisible()) {
                            Dimension d = comp.getPreferredSize();
                            return new Dimension(
                                    d.width + insets.left + insets.right,
                                    d.height + insets.top + insets.bottom);
                        }
                    }
                    return super.preferredLayoutSize(parent);
                }
            }
        };
        JPanel mainTabDeck = new JPanel(mainTabLayout);
        mainTabDeck.setOpaque(false);

        // 1) Home Tab: Compact Community Panel + Connection + Updates Bar
        JPanel homeTab = new JPanel(new BorderLayout());
        homeTab.setOpaque(false);
        JPanel homeTopStack = new JPanel();
        homeTopStack.setLayout(new BoxLayout(homeTopStack, BoxLayout.Y_AXIS));
        homeTopStack.setOpaque(false);

        SaoUi.DiscordInviteCard discordCard = new SaoUi.DiscordInviteCard(
                DISCORD_INVITE_DISPLAY,
                themeRef,
                () -> openUrl(DISCORD_INVITE_URL));

        SaoUi.RoundedCardPanel statusCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        statusCard.setLayout(new BoxLayout(statusCard, BoxLayout.Y_AXIS));
        statusCard.setAlignmentX(0f);

        JPanel connTopRow = new JPanel(new BorderLayout(8, 0));
        connTopRow.setOpaque(false);
        connTopRow.setAlignmentX(0f);

        SaoUi.SectionHeader connSectionLabel = new SaoUi.SectionHeader("CONNECTION", themeRef);
        SaoUi.StatusBadge statusBadge = new SaoUi.StatusBadge(themeRef);
        statusBadge.setStatus("Ready", "muted");

        connTopRow.add(connSectionLabel, BorderLayout.WEST);
        connTopRow.add(statusBadge, BorderLayout.EAST);

        JPanel procRow = new JPanel(new BorderLayout(6, 0));
        procRow.setOpaque(false);
        procRow.setAlignmentX(0f);

        DefaultComboBoxModel<ProcessEntry> procModel = new DefaultComboBoxModel<>();
        JComboBox<ProcessEntry> procCombo = new JComboBox<>(procModel);
        procCombo.setPreferredSize(new Dimension(260, 28));
        SaoUi.styleComboBox(procCombo, themeRef);

        SaoUi.SaoButton refreshBtn = SaoUi.SaoButton.neutral("Refresh", themeRef);

        procRow.add(procCombo, BorderLayout.CENTER);
        procRow.add(refreshBtn, BorderLayout.EAST);

        JPanel statusToggles = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        statusToggles.setOpaque(false);
        statusToggles.setAlignmentX(0f);

        SaoUi.SaoSwitch alwaysOnTopCheck = new SaoUi.SaoSwitch("Always on Top", false, themeRef);
        alwaysOnTopCheck.addActionListener(e -> frame.setAlwaysOnTop(alwaysOnTopCheck.isSelected()));
        statusToggles.add(alwaysOnTopCheck);

        statusCard.add(connTopRow);
        statusCard.add(Box.createVerticalStrut(6));
        statusCard.add(procRow);
        statusCard.add(Box.createVerticalStrut(6));
        statusCard.add(statusToggles);

        // Compact single-row Updates & GitHub Strip
        SaoUi.RoundedCardPanel updatesCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(7, 12, 7, 12));
        updatesCard.setLayout(new BorderLayout(10, 0));
        updatesCard.setAlignmentX(0f);
        SaoUi.SectionHeader updatesSectionLabel = new SaoUi.SectionHeader("UPDATES", themeRef);

        JPanel updatesRightRow = new JPanel();
        updatesRightRow.setLayout(new BoxLayout(updatesRightRow, BoxLayout.X_AXIS));
        updatesRightRow.setOpaque(false);

        JLabel updatesInfoLabel = new JLabel("v" + APP_VERSION + "  ·  Automatic release check  ·  ");
        updatesInfoLabel.setFont(SaoUi.FONT_HINT);

        JLabel githubLinkLabel = new JLabel(GITHUB_REPO_DISPLAY);
        githubLinkLabel.setFont(SaoUi.FONT_HINT);
        githubLinkLabel.setForeground(SaoUi.HOLO_CYAN);
        githubLinkLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        githubLinkLabel.setToolTipText("Open " + GITHUB_REPO_URL);
        githubLinkLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openUrl(GITHUB_REPO_URL);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                githubLinkLabel.setForeground(SaoUi.LIGHT_CYAN);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                githubLinkLabel.setForeground(SaoUi.HOLO_CYAN);
            }
        });

        SaoUi.SaoButton githubBtn = SaoUi.SaoButton.neutral("GitHub", themeRef);
        githubBtn.setToolTipText("Open " + GITHUB_REPO_URL);
        githubBtn.addActionListener(e -> openUrl(GITHUB_REPO_URL));

        updatesRightRow.add(updatesInfoLabel);
        updatesRightRow.add(githubLinkLabel);
        updatesRightRow.add(Box.createHorizontalStrut(10));
        updatesRightRow.add(githubBtn);

        updatesCard.add(updatesSectionLabel, BorderLayout.WEST);
        updatesCard.add(updatesRightRow, BorderLayout.EAST);

        homeTopStack.add(discordCard);
        homeTopStack.add(Box.createVerticalStrut(8));
        homeTopStack.add(statusCard);
        homeTopStack.add(Box.createVerticalStrut(8));
        homeTopStack.add(updatesCard);

        homeTab.add(homeTopStack, BorderLayout.NORTH);

        // 2) Painting Tab: Painting Controls + Image Overlay Card
        JPanel paintingTab = new JPanel(new BorderLayout(0, 8));
        paintingTab.setOpaque(false);

        SaoUi.RoundedCardPanel paintingControlsCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(8, 12, 8, 12));
        paintingControlsCard.setLayout(new BoxLayout(paintingControlsCard, BoxLayout.Y_AXIS));
        paintingControlsCard.setAlignmentX(0f);

        JPanel paintingTopRow = new JPanel(new BorderLayout(8, 0));
        paintingTopRow.setOpaque(false);
        paintingTopRow.setAlignmentX(0f);
        SaoUi.SectionHeader paintingHeader = new SaoUi.SectionHeader("PAINTING", themeRef);
        SaoUi.SaoButton resetPaintViewBtn = SaoUi.SaoButton.neutral("Reset View", themeRef);
        resetPaintViewBtn.setToolTipText("Reset painting canvas zoom and pan back to default");
        paintingTopRow.add(paintingHeader, BorderLayout.WEST);
        paintingTopRow.add(resetPaintViewBtn, BorderLayout.EAST);

        boolean savedPaintZoom = true;
        boolean savedPaintPan = true;
        boolean savedPaintEyedropper = true;
        boolean savedPaintGrid = true;
        boolean savedHideEasel = true;
        int savedPaintDragSens = 100;
        int savedPaintZoomSens = 80;
        try {
            Preferences prefs = userPrefs();
            savedPaintZoom = prefs.getBoolean("paintZoom", true);
            savedPaintPan = prefs.getBoolean("paintPan", true);
            savedPaintEyedropper = prefs.getBoolean("paintEyedropper", true);
            savedPaintGrid = prefs.getBoolean("paintGrid", true);
            savedHideEasel = prefs.getBoolean("paintHideEasel", true);
            savedPaintDragSens = Math.max(10, Math.min(200, prefs.getInt("paintDragSens", 100)));
            savedPaintZoomSens = Math.max(10, Math.min(200, prefs.getInt("paintZoomSens", 80)));
        } catch (Exception ignored) {
        }
        cfgPaintZoom = savedPaintZoom;
        cfgPaintPan = savedPaintPan;
        cfgPaintEyedropper = savedPaintEyedropper;
        cfgPaintGrid = savedPaintGrid;
        cfgHideEasel = savedHideEasel;
        cfgPaintDragSens = savedPaintDragSens;
        cfgPaintZoomSens = savedPaintZoomSens;

        SaoUi.WrapFlowPanel paintingToggles = new SaoUi.WrapFlowPanel(10, 2);
        SaoUi.SaoSwitch paintZoomCheck = new SaoUi.SaoSwitch("Zoom", savedPaintZoom, themeRef);
        paintZoomCheck.setToolTipText("Enable cursor-anchored Scroll / +/- zoom on the painting canvas");
        SaoUi.SaoSwitch paintPanCheck = new SaoUi.SaoSwitch("Right-Drag Pan", savedPaintPan, themeRef);
        paintPanCheck.setToolTipText("Enable right-click dragging to pan across the zoomed painting canvas");
        SaoUi.SaoSwitch paintEyedropperCheck = new SaoUi.SaoSwitch("Eyedropper", savedPaintEyedropper, themeRef);
        paintEyedropperCheck.setToolTipText("Enable quick right-tap on painted canvas pixels to pick their color");
        SaoUi.SaoSwitch paintGridCheck = new SaoUi.SaoSwitch("Pixel Grid", savedPaintGrid, themeRef);
        paintGridCheck.setToolTipText("Show the in-game Grid: ON/OFF button and pixel grid lines while painting");
        SaoUi.SaoSwitch hideEaselCheck = new SaoUi.SaoSwitch("Hide Easel", savedHideEasel, themeRef);
        hideEaselCheck.setToolTipText("Hides the wooden easel frame and stand while painting");

        paintingToggles.add(paintZoomCheck);
        paintingToggles.add(paintPanCheck);
        paintingToggles.add(paintEyedropperCheck);
        paintingToggles.add(paintGridCheck);
        paintingToggles.add(hideEaselCheck);

        JPanel paintDragSensRow = new JPanel(new BorderLayout(10, 0));
        paintDragSensRow.setOpaque(false);
        paintDragSensRow.setAlignmentX(0f);
        paintDragSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel paintDragSensTitleLabel = new JLabel("Drag Sensitivity");
        paintDragSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel paintDragSensValLabel = new JLabel(savedPaintDragSens + "%");
        paintDragSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        paintDragSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider paintDragSensSlider = new JSlider(10, 200, savedPaintDragSens);
        paintDragSensSlider.setPreferredSize(new Dimension(180, 22));
        paintDragSensSlider.setToolTipText("Adjust Right-Drag pan speed across the painting canvas (10% – 200%)");
        SaoUi.styleSlider(paintDragSensSlider, themeRef);
        paintDragSensRow.add(paintDragSensTitleLabel, BorderLayout.WEST);
        paintDragSensRow.add(paintDragSensSlider, BorderLayout.CENTER);
        paintDragSensRow.add(paintDragSensValLabel, BorderLayout.EAST);

        JPanel paintZoomSensRow = new JPanel(new BorderLayout(10, 0));
        paintZoomSensRow.setOpaque(false);
        paintZoomSensRow.setAlignmentX(0f);
        paintZoomSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel paintZoomSensTitleLabel = new JLabel("Zoom Sensitivity");
        paintZoomSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel paintZoomSensValLabel = new JLabel(savedPaintZoomSens + "%");
        paintZoomSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        paintZoomSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider paintZoomSensSlider = new JSlider(10, 200, savedPaintZoomSens);
        paintZoomSensSlider.setPreferredSize(new Dimension(180, 22));
        paintZoomSensSlider.setToolTipText("Adjust Scroll / +/- zoom step speed for Painting (10% – 200%)");
        SaoUi.styleSlider(paintZoomSensSlider, themeRef);
        paintZoomSensRow.add(paintZoomSensTitleLabel, BorderLayout.WEST);
        paintZoomSensRow.add(paintZoomSensSlider, BorderLayout.CENTER);
        paintZoomSensRow.add(paintZoomSensValLabel, BorderLayout.EAST);

        SaoUi.HintChipRow hintRow = new SaoUi.HintChipRow(themeRef, new String[][] {
            { "Scroll / ±", "Zoom" },
            { "Right-Drag", "Pan" },
            { "Right-Tap", "Eyedropper" },
            { "Grid", "Pixel Grid" }
        });

        paintingControlsCard.add(paintingTopRow);
        paintingControlsCard.add(Box.createVerticalStrut(6));
        paintingControlsCard.add(paintingToggles);
        paintingControlsCard.add(Box.createVerticalStrut(4));
        paintingControlsCard.add(paintDragSensRow);
        paintingControlsCard.add(Box.createVerticalStrut(2));
        paintingControlsCard.add(paintZoomSensRow);
        paintingControlsCard.add(Box.createVerticalStrut(4));
        paintingControlsCard.add(hintRow);

        // Image Overlay & Palette Card
        SaoUi.RoundedCardPanel overlayCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        overlayCard.setLayout(new BorderLayout(0, 8));

        JPanel overlayHeaderStack = new JPanel();
        overlayHeaderStack.setLayout(new BoxLayout(overlayHeaderStack, BoxLayout.Y_AXIS));
        overlayHeaderStack.setOpaque(false);

        JPanel overlayTop = new JPanel(new BorderLayout(8, 0));
        overlayTop.setOpaque(false);
        overlayTop.setAlignmentX(0f);

        JPanel overlayTitleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        overlayTitleLeft.setOpaque(false);
        SaoUi.SectionHeader overlaySectionLabel = new SaoUi.SectionHeader("IMAGE OVERLAY", themeRef);
        SaoUi.StatusBadge overlayBadge = new SaoUi.StatusBadge(themeRef);
        overlayBadge.setStatus("None loaded", "muted");
        overlayTitleLeft.add(overlaySectionLabel);
        overlayTitleLeft.add(overlayBadge);

        JPanel overlayBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        overlayBtns.setOpaque(false);
        SaoUi.SaoButton clearBtn = SaoUi.SaoButton.neutral("Clear", themeRef);
        SaoUi.SaoButton pasteBtn = SaoUi.SaoButton.primary("Paste JSON", themeRef);
        overlayBtns.add(clearBtn);
        overlayBtns.add(pasteBtn);

        overlayTop.add(overlayTitleLeft, BorderLayout.WEST);
        overlayTop.add(overlayBtns, BorderLayout.EAST);

        JPanel overlayToggles = new JPanel(new BorderLayout(8, 0));
        overlayToggles.setOpaque(false);
        overlayToggles.setAlignmentX(0f);

        boolean savedPaintGlow = false;
        boolean savedPaintAutoNext = false;
        try {
            Preferences prefs = userPrefs();
            savedPaintGlow = prefs.getBoolean("paintOverlayGlow", false);
            savedPaintAutoNext = prefs.getBoolean("paintAutoNextColor", false);
        } catch (Exception ignored) {
        }
        cfgGlow = savedPaintGlow;

        SaoUi.WrapFlowPanel overlaySwitchesLeft = new SaoUi.WrapFlowPanel(8, 2);
        SaoUi.SaoSwitch showOverlayCheck = new SaoUi.SaoSwitch("Show Overlay", true, themeRef);
        SaoUi.SaoSwitch colorCheckBox = new SaoUi.SaoSwitch("Color Check", false, themeRef);
        colorCheckBox.setToolTipText("Clear = right color  •  Yellow = close  •  Red = wrong color");
        SaoUi.SaoSwitch glowOverlayCheck = new SaoUi.SaoSwitch("Glow", savedPaintGlow, themeRef);
        glowOverlayCheck.setToolTipText("Highlight remaining unpainted squares with a crisp single-line blue glow outline");
        SaoUi.SaoSwitch autoNextColorCheck = new SaoUi.SaoSwitch("Auto Next", savedPaintAutoNext, themeRef);
        autoNextColorCheck.setToolTipText("Automatically switch to the next unfinished color when you finish painting all pixels of the current color");
        overlaySwitchesLeft.add(showOverlayCheck);
        overlaySwitchesLeft.add(colorCheckBox);
        overlaySwitchesLeft.add(glowOverlayCheck);
        overlaySwitchesLeft.add(autoNextColorCheck);

        JPanel paintingSiteRight = new JPanel();
        paintingSiteRight.setLayout(new BoxLayout(paintingSiteRight, BoxLayout.X_AXIS));
        paintingSiteRight.setOpaque(false);
        JLabel paintingSiteLabel = new JLabel(PAINTING_SITE_DISPLAY);
        paintingSiteLabel.setFont(SaoUi.FONT_HINT);
        paintingSiteLabel.setForeground(SaoUi.HOLO_CYAN);
        paintingSiteLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        paintingSiteLabel.setToolTipText("Get Painting JSON at " + PAINTING_SITE_URL);
        paintingSiteLabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openUrl(PAINTING_SITE_URL); }
            @Override public void mouseEntered(MouseEvent e) { paintingSiteLabel.setForeground(SaoUi.LIGHT_CYAN); }
            @Override public void mouseExited(MouseEvent e) { paintingSiteLabel.setForeground(SaoUi.HOLO_CYAN); }
        });
        SaoUi.SaoButton paintingSiteBtn = SaoUi.SaoButton.mini("Get JSON", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        paintingSiteBtn.setToolTipText("Open " + PAINTING_SITE_URL);
        paintingSiteBtn.addActionListener(e -> openUrl(PAINTING_SITE_URL));
        paintingSiteRight.add(paintingSiteLabel);
        paintingSiteRight.add(Box.createHorizontalStrut(8));
        paintingSiteRight.add(paintingSiteBtn);

        overlayToggles.add(overlaySwitchesLeft, BorderLayout.CENTER);
        overlayToggles.add(paintingSiteRight, BorderLayout.EAST);

        JPanel opacityRow = new JPanel(new BorderLayout(10, 0));
        opacityRow.setOpaque(false);
        opacityRow.setAlignmentX(0f);
        opacityRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel opacityTitleLabel = new JLabel("Overlay Opacity");
        opacityTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel opacityValLabel = new JLabel("45%");
        opacityValLabel.setFont(SaoUi.FONT_UI_BOLD);
        opacityValLabel.setPreferredSize(new Dimension(36, 20));
        JSlider opacitySlider = new JSlider(10, 90, 45);
        opacitySlider.setPreferredSize(new Dimension(180, 22));
        SaoUi.styleSlider(opacitySlider, themeRef);
        opacityRow.add(opacityTitleLabel, BorderLayout.WEST);
        opacityRow.add(opacitySlider, BorderLayout.CENTER);
        opacityRow.add(opacityValLabel, BorderLayout.EAST);

        JComponent sectionDivider = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(10, 1);
            }

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(themeRef.get().cardBorder);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        sectionDivider.setAlignmentX(0f);

        JPanel colorHeaderRow = new JPanel(new BorderLayout(6, 0));
        colorHeaderRow.setOpaque(false);
        colorHeaderRow.setAlignmentX(0f);

        JPanel colorMetaLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        colorMetaLeft.setOpaque(false);
        JLabel colorStatsLabel = new JLabel("Colors: None");
        colorStatsLabel.setFont(SaoUi.FONT_UI_BOLD);
        JLabel colorHintLabel = new JLabel("•  Box: toggle   Row: solo");
        colorHintLabel.setFont(SaoUi.FONT_HINT);
        colorMetaLeft.add(colorStatsLabel);
        colorMetaLeft.add(colorHintLabel);

        JLabel progressStatsLabel = new JLabel("");
        progressStatsLabel.setFont(SaoUi.FONT_UI_BOLD);

        colorHeaderRow.add(colorMetaLeft, BorderLayout.WEST);
        colorHeaderRow.add(progressStatsLabel, BorderLayout.EAST);

        JPanel toolbarRow = new JPanel(new BorderLayout(8, 0));
        toolbarRow.setOpaque(false);
        toolbarRow.setAlignmentX(0f);

        SaoUi.SearchField searchBox = new SaoUi.SearchField("Search colors, dye recipes, or #hex...", themeRef);
        JTextField searchField = searchBox.textField();

        JPanel colorActionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        colorActionBtns.setOpaque(false);
        SaoUi.SaoButton prevColorBtn = SaoUi.SaoButton.mini("‹", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton nextColorBtn = SaoUi.SaoButton.mini("›", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton noneColorsBtn = SaoUi.SaoButton.mini("None", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton showAllColorsBtn = SaoUi.SaoButton.mini("Show All", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        prevColorBtn.setToolTipText("Previous color (solo)");
        nextColorBtn.setToolTipText("Next color (solo)");
        prevColorBtn.setEnabled(false);
        nextColorBtn.setEnabled(false);
        noneColorsBtn.setEnabled(false);
        showAllColorsBtn.setEnabled(false);

        colorActionBtns.add(prevColorBtn);
        colorActionBtns.add(nextColorBtn);
        colorActionBtns.add(noneColorsBtn);
        colorActionBtns.add(showAllColorsBtn);

        toolbarRow.add(searchBox, BorderLayout.CENTER);
        toolbarRow.add(colorActionBtns, BorderLayout.EAST);

        overlayHeaderStack.add(overlayTop);
        overlayHeaderStack.add(Box.createVerticalStrut(6));
        overlayHeaderStack.add(overlayToggles);
        overlayHeaderStack.add(Box.createVerticalStrut(4));
        overlayHeaderStack.add(opacityRow);
        overlayHeaderStack.add(Box.createVerticalStrut(8));
        overlayHeaderStack.add(sectionDivider);
        overlayHeaderStack.add(Box.createVerticalStrut(8));
        overlayHeaderStack.add(colorHeaderRow);
        overlayHeaderStack.add(Box.createVerticalStrut(6));
        overlayHeaderStack.add(toolbarRow);

        List<ColorEntry> allColorEntries = new ArrayList<>();
        DefaultListModel<ColorEntry> colorModel = new DefaultListModel<>();
        JList<ColorEntry> colorList = new JList<>(colorModel) {
            @Override
            public String getToolTipText(MouseEvent e) {
                int idx = locationToIndex(e.getPoint());
                if (idx < 0 || idx >= colorModel.size()) {
                    return null;
                }
                Rectangle bounds = getCellBounds(idx, idx);
                if (bounds == null || !bounds.contains(e.getPoint())) {
                    return null;
                }
                ColorEntry ce = colorModel.getElementAt(idx);
                if (ce == null) {
                    return null;
                }
                if (ce.recipeText != null && !ce.recipeText.isEmpty()) {
                    String nm = (ce.colorName != null && !ce.colorName.isEmpty()) ? ce.colorName : ce.baseLabel;
                    return nm + "  •  #" + ce.hex.toUpperCase()
                            + "  •  Recipe: " + ce.recipeText
                            + "  •  Progress: " + ce.remaining + " left / " + ce.count + " px";
                }
                return ce.baseLabel + "  •  " + ce.remaining + " left / " + ce.count + " px";
            }
        };
        colorList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ColorCellRenderer colorRenderer = new ColorCellRenderer(themeRef);
        colorList.setCellRenderer(colorRenderer);
        colorList.setFixedCellWidth(200);
        colorList.setFixedCellHeight(28);

        JScrollPane colorScroll = new JScrollPane(colorList);
        colorScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        colorScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        colorScroll.getVerticalScrollBar().setUnitIncrement(16);
        SaoUi.styleScrollPane(colorScroll, themeRef);

        CardLayout paletteCardsLayout = new CardLayout();
        JPanel paletteDeck = new JPanel(paletteCardsLayout);
        paletteDeck.setOpaque(false);
        paletteDeck.setPreferredSize(new Dimension(480, 175));
        SaoUi.EmptyPalettePanel emptyPalettePanel = new SaoUi.EmptyPalettePanel(
                themeRef, () -> openUrl(PAINTING_SITE_URL));
        paletteDeck.add(emptyPalettePanel, "empty");
        paletteDeck.add(colorScroll, "list");
        paletteCardsLayout.show(paletteDeck, "empty");

        overlayCard.add(overlayHeaderStack, BorderLayout.NORTH);
        overlayCard.add(paletteDeck, BorderLayout.CENTER);

        paintingTab.add(paintingControlsCard, BorderLayout.NORTH);
        paintingTab.add(overlayCard, BorderLayout.CENTER);

        // 3) Blacksmithing Tab: Forging Camera Controls + Blade Designer Overlay
        JPanel blacksmithTab = new JPanel(new BorderLayout(0, 8));
        blacksmithTab.setOpaque(false);

        SaoUi.RoundedCardPanel blacksmithCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(8, 12, 8, 12));
        blacksmithCard.setLayout(new BoxLayout(blacksmithCard, BoxLayout.Y_AXIS));
        blacksmithCard.setAlignmentX(0f);

        JPanel blacksmithTopRow = new JPanel(new BorderLayout(8, 0));
        blacksmithTopRow.setOpaque(false);
        blacksmithTopRow.setAlignmentX(0f);

        SaoUi.SectionHeader blacksmithHeader = new SaoUi.SectionHeader("BLACKSMITHING", themeRef);

        SaoUi.SaoButton resetForgeCamBtn = SaoUi.SaoButton.neutral("Reset Camera", themeRef);
        resetForgeCamBtn.setToolTipText("Reset forging camera angle, pan, and zoom back to default");

        blacksmithTopRow.add(blacksmithHeader, BorderLayout.WEST);
        blacksmithTopRow.add(resetForgeCamBtn, BorderLayout.EAST);

        JPanel blacksmithToggles = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        blacksmithToggles.setOpaque(false);
        blacksmithToggles.setAlignmentX(0f);

        SaoUi.SaoSwitch forgeZoomCheck = new SaoUi.SaoSwitch("Forging Zoom", true, themeRef);
        forgeZoomCheck.setToolTipText("Deep cursor-anchored scroll & +/- zoom (up to 25x magnification + wide zoom-out)");
        SaoUi.SaoSwitch forgeOrbitCheck = new SaoUi.SaoSwitch("Right-Drag Orbit", true, themeRef);
        forgeOrbitCheck.setToolTipText("Right-drag to orbit 360° around the sword, Shift + Right-drag to pan, quick Right-tap for normal right-click");
        SaoUi.SaoSwitch forgeHiltSpinCheck = new SaoUi.SaoSwitch("3D Weapon Inspect", true, themeRef);
        forgeHiltSpinCheck.setToolTipText("CS:GO-style full-detail 3D weapon inspect on the anvil in 'The hilt' stage (live Guard/Grip/Pommel, Left-Drag spin, press F for showcase)");
        blacksmithToggles.add(forgeZoomCheck);
        blacksmithToggles.add(forgeOrbitCheck);
        blacksmithToggles.add(forgeHiltSpinCheck);

        int savedForgeSens = 45;
        try {
            savedForgeSens = Math.max(5, Math.min(200,
                    userPrefs().getInt("forgeSens", 45)));
        } catch (Exception ignored) {
        }
        cfgForgeSens = savedForgeSens;

        JPanel forgeSensRow = new JPanel(new BorderLayout(10, 0));
        forgeSensRow.setOpaque(false);
        forgeSensRow.setAlignmentX(0f);
        forgeSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel forgeSensTitleLabel = new JLabel("Drag Sensitivity");
        forgeSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel forgeSensValLabel = new JLabel(savedForgeSens + "%");
        forgeSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        forgeSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider forgeSensSlider = new JSlider(5, 200, savedForgeSens);
        forgeSensSlider.setPreferredSize(new Dimension(180, 22));
        forgeSensSlider.setToolTipText("Adjust rotation speed for Right-Drag Orbit and 3D Weapon Inspect (5% – 200%)");
        SaoUi.styleSlider(forgeSensSlider, themeRef);
        forgeSensRow.add(forgeSensTitleLabel, BorderLayout.WEST);
        forgeSensRow.add(forgeSensSlider, BorderLayout.CENTER);
        forgeSensRow.add(forgeSensValLabel, BorderLayout.EAST);

        int savedForgeZoomSens = 80;
        try {
            savedForgeZoomSens = Math.max(10, Math.min(200,
                    userPrefs().getInt("forgeZoomSens", 80)));
        } catch (Exception ignored) {
        }
        cfgForgeZoomSens = savedForgeZoomSens;

        JPanel forgeZoomSensRow = new JPanel(new BorderLayout(10, 0));
        forgeZoomSensRow.setOpaque(false);
        forgeZoomSensRow.setAlignmentX(0f);
        forgeZoomSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel forgeZoomSensTitleLabel = new JLabel("Zoom Sensitivity");
        forgeZoomSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel forgeZoomSensValLabel = new JLabel(savedForgeZoomSens + "%");
        forgeZoomSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        forgeZoomSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider forgeZoomSensSlider = new JSlider(10, 200, savedForgeZoomSens);
        forgeZoomSensSlider.setPreferredSize(new Dimension(180, 22));
        forgeZoomSensSlider.setToolTipText("Adjust scroll & +/- zoom step speed for Blacksmithing (10% – 200%)");
        SaoUi.styleSlider(forgeZoomSensSlider, themeRef);
        forgeZoomSensRow.add(forgeZoomSensTitleLabel, BorderLayout.WEST);
        forgeZoomSensRow.add(forgeZoomSensSlider, BorderLayout.CENTER);
        forgeZoomSensRow.add(forgeZoomSensValLabel, BorderLayout.EAST);

        SaoUi.HintChipRow blacksmithHintRow = new SaoUi.HintChipRow(themeRef, new String[][] {
            { "Scroll / ±", "Deep Zoom" },
            { "Right-Drag", "360° Orbit" },
            { "Left-Drag", "3D Inspect" },
            { "F", "CS:GO Showcase" }
        });

        blacksmithCard.add(blacksmithTopRow);
        blacksmithCard.add(Box.createVerticalStrut(6));
        blacksmithCard.add(blacksmithToggles);
        blacksmithCard.add(Box.createVerticalStrut(4));
        blacksmithCard.add(forgeSensRow);
        blacksmithCard.add(Box.createVerticalStrut(2));
        blacksmithCard.add(forgeZoomSensRow);
        blacksmithCard.add(Box.createVerticalStrut(4));
        blacksmithCard.add(blacksmithHintRow);

        // Blade Designer Overlay & Forging Steps Card (matches Painting IMAGE OVERLAY)
        SaoUi.RoundedCardPanel bsOverlayCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        bsOverlayCard.setLayout(new BorderLayout(0, 8));

        JPanel bsOverlayHeaderStack = new JPanel();
        bsOverlayHeaderStack.setLayout(new BoxLayout(bsOverlayHeaderStack, BoxLayout.Y_AXIS));
        bsOverlayHeaderStack.setOpaque(false);

        JPanel bsOverlayTop = new JPanel(new BorderLayout(8, 0));
        bsOverlayTop.setOpaque(false);
        bsOverlayTop.setAlignmentX(0f);

        JPanel bsOverlayTitleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        bsOverlayTitleLeft.setOpaque(false);
        SaoUi.SectionHeader bsOverlaySectionLabel = new SaoUi.SectionHeader("BLADE OVERLAY", themeRef);
        SaoUi.StatusBadge bsOverlayBadge = new SaoUi.StatusBadge(themeRef);
        bsOverlayBadge.setStatus("None loaded", "muted");
        bsOverlayTitleLeft.add(bsOverlaySectionLabel);
        bsOverlayTitleLeft.add(bsOverlayBadge);

        JPanel bsOverlayBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        bsOverlayBtns.setOpaque(false);
        SaoUi.SaoButton bsClearBtn = SaoUi.SaoButton.neutral("Clear", themeRef);
        SaoUi.SaoButton bsPasteBtn = SaoUi.SaoButton.primary("Paste JSON", themeRef);
        bsOverlayBtns.add(bsClearBtn);
        bsOverlayBtns.add(bsPasteBtn);

        bsOverlayTop.add(bsOverlayTitleLeft, BorderLayout.WEST);
        bsOverlayTop.add(bsOverlayBtns, BorderLayout.EAST);

        JPanel bsOverlayToggles = new JPanel(new BorderLayout(8, 0));
        bsOverlayToggles.setOpaque(false);
        bsOverlayToggles.setAlignmentX(0f);

        JPanel bsOverlaySwitchesLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        bsOverlaySwitchesLeft.setOpaque(false);
        SaoUi.SaoSwitch bsShowOverlayCheck = new SaoUi.SaoSwitch("Show Overlay", true, themeRef);
        SaoUi.SaoSwitch bsToolCheckBox = new SaoUi.SaoSwitch("Tool Check", false, themeRef);
        bsToolCheckBox.setToolTipText("Clear = matching tool/mark  •  Yellow = close  •  Red = missing or wrong mark");
        bsOverlaySwitchesLeft.add(bsShowOverlayCheck);
        bsOverlaySwitchesLeft.add(bsToolCheckBox);

        JPanel bladeSiteRight = new JPanel();
        bladeSiteRight.setLayout(new BoxLayout(bladeSiteRight, BoxLayout.X_AXIS));
        bladeSiteRight.setOpaque(false);
        JLabel bladeSiteLabel = new JLabel(BLADE_DESIGNER_DISPLAY);
        bladeSiteLabel.setFont(SaoUi.FONT_HINT);
        bladeSiteLabel.setForeground(SaoUi.HOLO_CYAN);
        bladeSiteLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bladeSiteLabel.setToolTipText("Get Blade JSON at " + BLADE_DESIGNER_URL);
        bladeSiteLabel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openUrl(BLADE_DESIGNER_URL); }
            @Override public void mouseEntered(MouseEvent e) { bladeSiteLabel.setForeground(SaoUi.LIGHT_CYAN); }
            @Override public void mouseExited(MouseEvent e) { bladeSiteLabel.setForeground(SaoUi.HOLO_CYAN); }
        });
        SaoUi.SaoButton bladeSiteBtn = SaoUi.SaoButton.mini("Get JSON", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        bladeSiteBtn.setToolTipText("Open " + BLADE_DESIGNER_URL);
        bladeSiteBtn.addActionListener(e -> openUrl(BLADE_DESIGNER_URL));
        bladeSiteRight.add(bladeSiteLabel);
        bladeSiteRight.add(Box.createHorizontalStrut(8));
        bladeSiteRight.add(bladeSiteBtn);

        bsOverlayToggles.add(bsOverlaySwitchesLeft, BorderLayout.WEST);
        bsOverlayToggles.add(bladeSiteRight, BorderLayout.EAST);

        JPanel bsOpacityRow = new JPanel(new BorderLayout(10, 0));
        bsOpacityRow.setOpaque(false);
        bsOpacityRow.setAlignmentX(0f);
        bsOpacityRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel bsOpacityTitleLabel = new JLabel("Overlay Opacity");
        bsOpacityTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel bsOpacityValLabel = new JLabel("45%");
        bsOpacityValLabel.setFont(SaoUi.FONT_UI_BOLD);
        bsOpacityValLabel.setPreferredSize(new Dimension(36, 20));
        JSlider bsOpacitySlider = new JSlider(10, 90, 45);
        bsOpacitySlider.setPreferredSize(new Dimension(180, 22));
        SaoUi.styleSlider(bsOpacitySlider, themeRef);
        bsOpacityRow.add(bsOpacityTitleLabel, BorderLayout.WEST);
        bsOpacityRow.add(bsOpacitySlider, BorderLayout.CENTER);
        bsOpacityRow.add(bsOpacityValLabel, BorderLayout.EAST);

        JLabel bsRecipeInfoLabel = new JLabel("");
        bsRecipeInfoLabel.setFont(SaoUi.FONT_HINT);
        bsRecipeInfoLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        bsRecipeInfoLabel.setAlignmentX(0f);
        bsRecipeInfoLabel.setVisible(false);

        JComponent bsSectionDivider = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(10, 1);
            }

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(themeRef.get().cardBorder);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        bsSectionDivider.setAlignmentX(0f);

        JPanel bsStepHeaderRow = new JPanel(new BorderLayout(6, 0));
        bsStepHeaderRow.setOpaque(false);
        bsStepHeaderRow.setAlignmentX(0f);

        JPanel bsStepMetaLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bsStepMetaLeft.setOpaque(false);
        JLabel bsStepStatsLabel = new JLabel("Steps: None");
        bsStepStatsLabel.setFont(SaoUi.FONT_UI_BOLD);
        JLabel bsStepHintLabel = new JLabel("•  Box: toggle   Row: solo");
        bsStepHintLabel.setFont(SaoUi.FONT_HINT);
        bsStepMetaLeft.add(bsStepStatsLabel);
        bsStepMetaLeft.add(bsStepHintLabel);

        JLabel bsProgressStatsLabel = new JLabel("");
        bsProgressStatsLabel.setFont(SaoUi.FONT_UI_BOLD);

        bsStepHeaderRow.add(bsStepMetaLeft, BorderLayout.WEST);
        bsStepHeaderRow.add(bsProgressStatsLabel, BorderLayout.EAST);

        JPanel bsToolbarRow = new JPanel(new BorderLayout(8, 0));
        bsToolbarRow.setOpaque(false);
        bsToolbarRow.setAlignmentX(0f);

        SaoUi.SearchField bsSearchBox = new SaoUi.SearchField("Search tools, wire/glow inlays, or shade...", themeRef);
        JTextField bsSearchField = bsSearchBox.textField();

        JPanel bsStepActionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        bsStepActionBtns.setOpaque(false);
        SaoUi.SaoButton bsPrevStepBtn = SaoUi.SaoButton.mini("‹", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton bsNextStepBtn = SaoUi.SaoButton.mini("›", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton bsNoneStepsBtn = SaoUi.SaoButton.mini("None", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        SaoUi.SaoButton bsShowAllStepsBtn = SaoUi.SaoButton.mini("Show All", SaoUi.SaoButton.Kind.NEUTRAL, themeRef);
        bsPrevStepBtn.setToolTipText("Previous forging step (solo)");
        bsNextStepBtn.setToolTipText("Next forging step (solo)");
        bsPrevStepBtn.setEnabled(false);
        bsNextStepBtn.setEnabled(false);
        bsNoneStepsBtn.setEnabled(false);
        bsShowAllStepsBtn.setEnabled(false);

        bsStepActionBtns.add(bsPrevStepBtn);
        bsStepActionBtns.add(bsNextStepBtn);
        bsStepActionBtns.add(bsNoneStepsBtn);
        bsStepActionBtns.add(bsShowAllStepsBtn);

        bsToolbarRow.add(bsSearchBox, BorderLayout.CENTER);
        bsToolbarRow.add(bsStepActionBtns, BorderLayout.EAST);

        SaoUi.WarningNoticeBox bsWipBanner = new SaoUi.WarningNoticeBox(
                "Work in Progress — The Blade Overlay is still a work in progress.");

        bsOverlayHeaderStack.add(bsOverlayTop);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(6));
        bsOverlayHeaderStack.add(bsWipBanner);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(6));
        bsOverlayHeaderStack.add(bsOverlayToggles);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(4));
        bsOverlayHeaderStack.add(bsOpacityRow);
        bsOverlayHeaderStack.add(bsRecipeInfoLabel);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(8));
        bsOverlayHeaderStack.add(bsSectionDivider);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(8));
        bsOverlayHeaderStack.add(bsStepHeaderRow);
        bsOverlayHeaderStack.add(Box.createVerticalStrut(6));
        bsOverlayHeaderStack.add(bsToolbarRow);

        List<ColorEntry> allBsStepEntries = new ArrayList<>();
        DefaultListModel<ColorEntry> bsStepModel = new DefaultListModel<>();
        JList<ColorEntry> bsStepList = new JList<>(bsStepModel);
        bsStepList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ColorCellRenderer bsStepRenderer = new ColorCellRenderer(themeRef);
        bsStepList.setCellRenderer(bsStepRenderer);
        bsStepList.setFixedCellWidth(200);
        bsStepList.setFixedCellHeight(28);

        JScrollPane bsStepScroll = new JScrollPane(bsStepList);
        bsStepScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        bsStepScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        bsStepScroll.getVerticalScrollBar().setUnitIncrement(16);
        SaoUi.styleScrollPane(bsStepScroll, themeRef);

        CardLayout bsPaletteCardsLayout = new CardLayout();
        JPanel bsPaletteDeck = new JPanel(bsPaletteCardsLayout);
        bsPaletteDeck.setOpaque(false);
        bsPaletteDeck.setPreferredSize(new Dimension(480, 145));
        SaoUi.EmptyBladeOverlayPanel emptyBladePanel = new SaoUi.EmptyBladeOverlayPanel(
                themeRef, () -> openUrl(BLADE_DESIGNER_URL));
        bsPaletteDeck.add(emptyBladePanel, "empty");
        bsPaletteDeck.add(bsStepScroll, "list");
        bsPaletteCardsLayout.show(bsPaletteDeck, "empty");

        bsOverlayCard.add(bsOverlayHeaderStack, BorderLayout.NORTH);
        bsOverlayCard.add(bsPaletteDeck, BorderLayout.CENTER);

        blacksmithTab.add(blacksmithCard, BorderLayout.NORTH);
        blacksmithTab.add(bsOverlayCard, BorderLayout.CENTER);

        // 4) Fishing Tab: Interactive A/S/D Minigame HUD Settings + Live Preview
        JPanel fishingTab = new JPanel(new BorderLayout(0, 8));
        fishingTab.setOpaque(false);

        SaoUi.RoundedCardPanel fishingCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        fishingCard.setLayout(new BoxLayout(fishingCard, BoxLayout.Y_AXIS));
        fishingCard.setAlignmentX(0f);

        JPanel fishingTopRow = new JPanel(new BorderLayout(8, 0));
        fishingTopRow.setOpaque(false);
        fishingTopRow.setAlignmentX(0f);

        SaoUi.SectionHeader fishingHeader = new SaoUi.SectionHeader("FISHING — MINIGAME HUD", themeRef);
        SaoUi.SaoButton resetFishLayoutBtn = SaoUi.SaoButton.neutral("Reset Layout", themeRef);
        resetFishLayoutBtn.setToolTipText("Reset fishing minigame HUD scale (100%) and vertical offset (0px)");

        fishingTopRow.add(fishingHeader, BorderLayout.WEST);
        fishingTopRow.add(resetFishLayoutBtn, BorderLayout.EAST);

        boolean savedFishHud = true;
        boolean savedFishRadar = true;
        int savedFishScale = 100;
        int savedFishYOffset = 0;
        try {
            Preferences prefs = userPrefs();
            savedFishHud = prefs.getBoolean("fishHud", true);
            savedFishRadar = prefs.getBoolean("fishRadar", true);
            savedFishScale = Math.max(75, Math.min(150, prefs.getInt("fishScale", 100)));
            savedFishYOffset = Math.max(-80, Math.min(40, prefs.getInt("fishYOffset", 0)));
        } catch (Exception ignored) {
        }
        cfgFishHud = savedFishHud;
        cfgFishRadar = savedFishRadar;
        cfgFishScale = savedFishScale;
        cfgFishYOffset = savedFishYOffset;

        SaoUi.WrapFlowPanel fishingToggles = new SaoUi.WrapFlowPanel(12, 2);
        SaoUi.SaoSwitch fishHudCheck = new SaoUi.SaoSwitch("A / S / D Minigame HUD", savedFishHud, themeRef);
        fishHudCheck.setToolTipText("Replaces SAO's plain keybind line with an interactive fish battle lane and A / S / D counter-key prompts");
        SaoUi.SaoSwitch fishRadarCheck = new SaoUi.SaoSwitch("Bite & Approach Radar", savedFishRadar, themeRef);
        fishRadarCheck.setToolTipText("Shows a holographic bobber radar with nibble pips and a HOOK NOW! flash before a fish bites");
        fishingToggles.add(fishHudCheck);
        fishingToggles.add(fishRadarCheck);

        JPanel fishScaleRow = new JPanel(new BorderLayout(10, 0));
        fishScaleRow.setOpaque(false);
        fishScaleRow.setAlignmentX(0f);
        fishScaleRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel fishScaleTitleLabel = new JLabel("HUD Scale");
        fishScaleTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel fishScaleValLabel = new JLabel(savedFishScale + "%");
        fishScaleValLabel.setFont(SaoUi.FONT_UI_BOLD);
        fishScaleValLabel.setPreferredSize(new Dimension(46, 20));
        JSlider fishScaleSlider = new JSlider(75, 150, savedFishScale);
        fishScaleSlider.setPreferredSize(new Dimension(180, 22));
        fishScaleSlider.setToolTipText("Resize the in-game fishing minigame HUD panel (75% – 150%)");
        SaoUi.styleSlider(fishScaleSlider, themeRef);
        fishScaleRow.add(fishScaleTitleLabel, BorderLayout.WEST);
        fishScaleRow.add(fishScaleSlider, BorderLayout.CENTER);
        fishScaleRow.add(fishScaleValLabel, BorderLayout.EAST);

        JPanel fishYOffsetRow = new JPanel(new BorderLayout(10, 0));
        fishYOffsetRow.setOpaque(false);
        fishYOffsetRow.setAlignmentX(0f);
        fishYOffsetRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel fishYOffsetTitleLabel = new JLabel("Vertical Offset");
        fishYOffsetTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel fishYOffsetValLabel = new JLabel((savedFishYOffset > 0 ? "+" : "") + savedFishYOffset + "px");
        fishYOffsetValLabel.setFont(SaoUi.FONT_UI_BOLD);
        fishYOffsetValLabel.setPreferredSize(new Dimension(46, 20));
        JSlider fishYOffsetSlider = new JSlider(-80, 40, savedFishYOffset);
        fishYOffsetSlider.setPreferredSize(new Dimension(180, 22));
        fishYOffsetSlider.setToolTipText("Move the in-game fishing minigame HUD up (negative) or down (positive) above the hotbar");
        SaoUi.styleSlider(fishYOffsetSlider, themeRef);
        fishYOffsetRow.add(fishYOffsetTitleLabel, BorderLayout.WEST);
        fishYOffsetRow.add(fishYOffsetSlider, BorderLayout.CENTER);
        fishYOffsetRow.add(fishYOffsetValLabel, BorderLayout.EAST);

        SaoUi.HintChipRow fishingHintRow = new SaoUi.HintChipRow(themeRef, new String[][] {
            { "Fish Left", "Hold D" },
            { "Fish Right", "Hold A" },
            { "Away / Tired", "Hold S" }
        });

        fishingCard.add(fishingTopRow);
        fishingCard.add(Box.createVerticalStrut(8));
        fishingCard.add(fishingToggles);
        fishingCard.add(Box.createVerticalStrut(6));
        fishingCard.add(fishScaleRow);
        fishingCard.add(Box.createVerticalStrut(2));
        fishingCard.add(fishYOffsetRow);
        fishingCard.add(Box.createVerticalStrut(6));
        fishingCard.add(fishingHintRow);

        // Live Interactive Fishing Minigame Preview Card
        SaoUi.RoundedCardPanel fishPreviewCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        fishPreviewCard.setLayout(new BorderLayout(0, 6));

        JPanel fishPreviewHeaderRow = new JPanel(new BorderLayout(8, 0));
        fishPreviewHeaderRow.setOpaque(false);
        SaoUi.SectionHeader fishPreviewHeader = new SaoUi.SectionHeader("LIVE MINIGAME PREVIEW", themeRef);
        SaoUi.StatusBadge fishPreviewBadge = new SaoUi.StatusBadge(themeRef);
        fishPreviewBadge.setStatus("Try A / S / D", "ok");
        fishPreviewHeaderRow.add(fishPreviewHeader, BorderLayout.WEST);
        fishPreviewHeaderRow.add(fishPreviewBadge, BorderLayout.EAST);

        final int[] fishSimKeys = { 0 };
        final long[] fishSimTickMs = { System.currentTimeMillis() };
        final int[] fishSimPhase = { 0 }; // 0=Left(D), 1=Rest(S), 2=Right(A)
        final float[] fishSimX = { 0f };
        final float[] fishSimStamina = { 0.82f };
        final float[] fishSimStrain = { 0.34f };
        final float[] fishSimDist = { 12.6f };
        final boolean[] fishSimHit = { false };

        JComponent fishPreviewCanvas = new JComponent() {
            private final Color DEEP_NAVY = new Color(0x07, 0x15, 0x22);
            private final Color TRACK_DARK = new Color(0x04, 0x0E, 0x17);
            private final Color PANEL_BLUE = new Color(0x10, 0x2C, 0x40);
            private final Color HOLO_CYAN = new Color(0x36, 0xCF, 0xFF);
            private final Color LIGHT_CYAN = new Color(0x8C, 0xEB, 0xFF);
            private final Color ICE_WHITE = new Color(0xE5, 0xF8, 0xFF);
            private final Color MUTED = new Color(0x8F, 0xAF, 0xC4);
            private final Color DIM = new Color(0x5D, 0x7A, 0x8E);
            private final Color BORDER_DIM = new Color(0x25, 0x44, 0x5A);
            private final Color WARN_CORAL = new Color(0xE5, 0x73, 0x73);
            private final Color WARN_RED = new Color(0xFF, 0x4D, 0x5E);

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(460, 108);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                SaoUi.enableQuality(g2);
                int cw = getWidth();
                int ch = getHeight();

                // Background arena
                g2.setColor(TRACK_DARK);
                g2.fillRoundRect(0, 0, cw - 1, ch - 1, 6, 6);
                g2.setColor(BORDER_DIM);
                g2.drawRoundRect(0, 0, cw - 1, ch - 1, 6, 6);

                long now = System.currentTimeMillis();
                float t = (now % 100000L) / 1000f;
                float pulse = 0.5f + 0.5f * (float) Math.sin(t * 7f);

                int phase = fishSimPhase[0];
                int reqKey = (phase == 0 ? 2 : phase == 2 ? 1 : 4);
                int held = fishSimKeys[0];
                boolean match = (held & reqKey) != 0;
                boolean wrong = (phase == 0 && (held & 1) != 0) || (phase == 2 && (held & 2) != 0);
                fishSimHit[0] = match;

                String hdr;
                Color hdrCol;
                if (phase == 0) {
                    hdr = "FISH LEFT  >>  HOLD [D]";
                    hdrCol = LIGHT_CYAN;
                } else if (phase == 2) {
                    hdr = "HOLD [A]  <<  FISH RIGHT";
                    hdrCol = LIGHT_CYAN;
                } else {
                    hdr = "RESTING  --  HOLD [S] REEL IN";
                    hdrCol = ICE_WHITE;
                }

                // Scale preview softly so the panel fits neatly inside the card
                float userScale = Math.max(0.75f, Math.min(1.18f, fishScaleSlider.getValue() / 100f));
                int pw = Math.round(286 * userScale);
                int ph = Math.round(72 * userScale);
                pw = Math.min(cw - 18, pw);
                ph = Math.min(ch - 14, ph);
                int x1 = (cw - pw) / 2;
                int y1 = (ch - ph) / 2;
                int x2 = x1 + pw;
                int y2 = y1 + ph;

                Color borderCol = wrong ? WARN_CORAL : (match ? LIGHT_CYAN : HOLO_CYAN);

                // Outer glow
                g2.setColor(SaoUi.withAlpha(borderCol, match ? 58 : 34));
                g2.fillRoundRect(x1 - 3, y1 - 3, pw + 6, ph + 6, 8, 8);
                // Main body
                g2.setColor(DEEP_NAVY);
                g2.fillRoundRect(x1, y1, pw, ph, 5, 5);
                g2.setColor(borderCol);
                g2.drawRoundRect(x1, y1, pw - 1, ph - 1, 5, 5);

                // Subtle SAO Aincrad corner brackets
                int brk = 7;
                g2.setColor(borderCol);
                g2.fillRect(x1 - 1, y1 - 1, brk, 2);
                g2.fillRect(x1 - 1, y1 - 1, 2, brk);
                g2.fillRect(x2 - brk + 1, y1 - 1, brk, 2);
                g2.fillRect(x2 - 1, y1 - 1, 2, brk);
                g2.fillRect(x1 - 1, y2 - 1, brk, 2);
                g2.fillRect(x1 - 1, y2 - brk + 1, 2, brk);
                g2.fillRect(x2 - brk + 1, y2 - 1, brk, 2);
                g2.fillRect(x2 - 1, y2 - brk + 1, 2, brk);

                // Header strip
                int hdrH = Math.max(18, Math.round(ph * 0.28f));
                g2.setColor(PANEL_BLUE);
                g2.fillRect(x1 + 1, y1 + 1, pw - 2, hdrH);
                g2.setColor(SaoUi.withAlpha(borderCol, 150));
                g2.fillRect(x1 + 1, y1 + hdrH, pw - 2, 1);

                g2.setFont(SaoUi.FONT_SMALL_BTN);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(hdrCol);
                String distTxt = String.format(java.util.Locale.ROOT, "%.1fm", fishSimDist[0]);
                int distW = fm.stringWidth(distTxt);
                g2.drawString(distTxt, x2 - distW - 8, y1 + (hdrH - fm.getHeight()) / 2 + fm.getAscent());
                int hdrMaxW = pw - distW - 22;
                String drawHdr = hdr;
                if (fm.stringWidth(drawHdr) > hdrMaxW) {
                    drawHdr = reqKey == 2 ? "HOLD [D]" : reqKey == 1 ? "HOLD [A]" : "HOLD [S]";
                }
                g2.drawString(drawHdr, x1 + (pw - distW - 10 - fm.stringWidth(drawHdr)) / 2,
                        y1 + (hdrH - fm.getHeight()) / 2 + fm.getAscent());

                // Fish battle lane
                int lx = x1 + 10;
                int lw = pw - 20;
                int ly = y1 + hdrH + 6;
                int lh = Math.max(14, Math.round(ph * 0.23f));
                g2.setColor(TRACK_DARK);
                g2.fillRect(lx, ly, lw, lh);
                g2.setColor(BORDER_DIM);
                g2.drawRect(lx, ly, lw - 1, lh - 1);

                int zw = (lw - 2) / 3;
                int zx = (phase == 0) ? (lx + 1) : (phase == 2 ? lx + lw - 1 - zw : lx + (lw - zw) / 2);
                g2.setColor(SaoUi.withAlpha(HOLO_CYAN, 60 + Math.round(pulse * 55)));
                g2.fillRect(zx, ly + 1, zw, lh - 2);

                int midX = lx + lw / 2;
                int fishCx = midX + Math.round(fishSimX[0] * (lw / 2f - 18));
                int fishCy = ly + lh / 2;
                int dir = (phase == 0) ? -1 : 1;
                Color fishCol = match ? LIGHT_CYAN : HOLO_CYAN;
                g2.setColor(fishCol);
                g2.fillRect(fishCx - 6, fishCy - 3, 12, 6);
                g2.fillRect(fishCx + (dir > 0 ? 6 : -9), fishCy - 2, 3, 4);
                g2.fillRect(fishCx - dir * 9, fishCy - 4, 3, 3);
                g2.fillRect(fishCx - dir * 9, fishCy + 1, 3, 3);
                g2.setColor(DEEP_NAVY);
                g2.fillRect(fishCx + dir * 3, fishCy - 2, 2, 2);

                // Keycap Trio: A / S / D (crisp ASCII letters + vector chevrons/checkmarks)
                int ky = ly + lh + 6;
                int kh = Math.max(18, Math.round(ph * 0.30f));
                int gap = 10;
                int kw = (lw - gap * 2) / 3;
                String[] kLabels = { "A", "S", "D" };
                int[] kBits = { 1, 4, 2 };
                g2.setFont(SaoUi.FONT_UI_BOLD);
                FontMetrics fmk = g2.getFontMetrics();
                for (int i = 0; i < 3; i++) {
                    int kx = lx + i * (kw + gap);
                    int kcy = ky + kh / 2;
                    boolean isTgt = (reqKey == kBits[i]);
                    boolean isHld = (held & kBits[i]) != 0;
                    boolean isWrg = isHld && ((phase == 0 && kBits[i] == 1) || (phase == 2 && kBits[i] == 2));
                    boolean isPerf = isTgt && isHld && !isWrg;
                    Color kBg = isWrg ? SaoUi.withAlpha(WARN_CORAL, 95)
                            : isPerf ? SaoUi.withAlpha(HOLO_CYAN, 225)
                            : isTgt ? SaoUi.withAlpha(HOLO_CYAN, 70)
                            : PANEL_BLUE;
                    Color kBrd = isWrg ? WARN_RED
                            : isPerf ? ICE_WHITE
                            : isTgt ? (pulse > 0.45f ? LIGHT_CYAN : HOLO_CYAN)
                            : BORDER_DIM;
                    Color kTxt = isPerf ? DEEP_NAVY : (isTgt || isHld ? ICE_WHITE : DIM);

                    if (isPerf || isTgt || isWrg) {
                        Color glowCol = isWrg ? WARN_RED : (isPerf ? LIGHT_CYAN : HOLO_CYAN);
                        g2.setColor(SaoUi.withAlpha(glowCol, isPerf ? 72 : (42 + Math.round(pulse * 40))));
                        g2.fillRoundRect(kx - 2, ky - 2, kw + 4, kh + 4, 5, 5);
                    }
                    g2.setColor(kBg);
                    g2.fillRoundRect(kx, ky, kw, kh, 3, 3);
                    g2.setColor(kBrd);
                    g2.drawRoundRect(kx, ky, kw - 1, kh - 1, 3, 3);

                    if (isPerf) {
                        g2.setColor(SaoUi.withAlpha(LIGHT_CYAN, 210));
                        g2.fillRect(kx + 2, ky + 1, kw - 4, 1);
                        // Crisp vector checkmark on right side
                        int cx = kx + kw - 16;
                        g2.setColor(DEEP_NAVY);
                        g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx, kcy, cx + 3, kcy + 3);
                        g2.drawLine(cx + 3, kcy + 3, cx + 8, kcy - 3);
                        g2.setStroke(new BasicStroke(1f));
                    } else if (isTgt) {
                        Color chevCol = pulse > 0.4f ? LIGHT_CYAN : HOLO_CYAN;
                        g2.setColor(SaoUi.withAlpha(chevCol, 200));
                        g2.fillRect(kx + 3, ky + kh - 2, kw - 6, 1);
                        // Smooth animated inward chevrons
                        float slide = pulse * 2.0f;
                        int lxCh = Math.round(kx + 11 + slide);
                        int rxCh = Math.round(kx + kw - 11 - slide);
                        g2.setColor(chevCol);
                        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(lxCh - 3, kcy - 3, lxCh + 1, kcy);
                        g2.drawLine(lxCh + 1, kcy, lxCh - 3, kcy + 3);
                        g2.drawLine(rxCh + 3, kcy - 3, rxCh - 1, kcy);
                        g2.drawLine(rxCh - 1, kcy, rxCh + 3, kcy + 3);
                        g2.setStroke(new BasicStroke(1f));
                    } else if (isWrg) {
                        // Crisp vector X mark on right side
                        int cx = kx + kw - 14;
                        g2.setColor(ICE_WHITE);
                        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawLine(cx, kcy - 3, cx + 6, kcy + 3);
                        g2.drawLine(cx + 6, kcy - 3, cx, kcy + 3);
                        g2.setStroke(new BasicStroke(1f));
                    } else {
                        g2.setColor(SaoUi.withAlpha(DEEP_NAVY, 160));
                        g2.fillRect(kx + 1, ky + kh - 2, kw - 2, 1);
                    }

                    g2.setColor(kTxt);
                    g2.drawString(kLabels[i], kx + (kw - fmk.stringWidth(kLabels[i])) / 2,
                            ky + (kh - fmk.getHeight()) / 2 + fmk.getAscent());
                }

                g2.dispose();
            }
        };
        fishPreviewCanvas.setFocusable(true);
        fishPreviewCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        fishPreviewCanvas.setToolTipText("Hold A, S, or D on your keyboard (or click the keycaps) to test the minigame!");
        fishPreviewCanvas.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                fishPreviewCanvas.requestFocusInWindow();
                int cw = fishPreviewCanvas.getWidth();
                if (e.getX() < cw * 0.38) fishSimKeys[0] |= 1;
                else if (e.getX() > cw * 0.62) fishSimKeys[0] |= 2;
                else fishSimKeys[0] |= 4;
                fishPreviewCanvas.repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                fishSimKeys[0] = 0;
                fishPreviewCanvas.repaint();
            }
        });
        fishPreviewCanvas.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                int kc = e.getKeyCode();
                if (kc == java.awt.event.KeyEvent.VK_A) fishSimKeys[0] |= 1;
                else if (kc == java.awt.event.KeyEvent.VK_D) fishSimKeys[0] |= 2;
                else if (kc == java.awt.event.KeyEvent.VK_S) fishSimKeys[0] |= 4;
            }

            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                int kc = e.getKeyCode();
                if (kc == java.awt.event.KeyEvent.VK_A) fishSimKeys[0] &= ~1;
                else if (kc == java.awt.event.KeyEvent.VK_D) fishSimKeys[0] &= ~2;
                else if (kc == java.awt.event.KeyEvent.VK_S) fishSimKeys[0] &= ~4;
            }
        });

        fishPreviewCard.add(fishPreviewHeaderRow, BorderLayout.NORTH);
        fishPreviewCard.add(fishPreviewCanvas, BorderLayout.CENTER);

        fishingTab.add(fishingCard, BorderLayout.NORTH);
        fishingTab.add(fishPreviewCard, BorderLayout.CENTER);

        // 5) Misc Tab: SAO Inventory Menu "Inspect" button & Controls Reference
        JPanel miscTab = new JPanel(new BorderLayout(0, 8));
        miscTab.setOpaque(false);

        SaoUi.RoundedCardPanel miscCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        miscCard.setLayout(new BoxLayout(miscCard, BoxLayout.Y_AXIS));
        miscCard.setAlignmentX(0f);

        JPanel miscTopRow = new JPanel(new BorderLayout(8, 0));
        miscTopRow.setOpaque(false);
        miscTopRow.setAlignmentX(0f);

        SaoUi.SectionHeader miscHeader = new SaoUi.SectionHeader("MISC — INVENTORY INSPECT", themeRef);

        SaoUi.SaoButton resetMiscInspectBtn = SaoUi.SaoButton.neutral("Reset Pose", themeRef);
        resetMiscInspectBtn.setToolTipText("Reset 3D item inspect rotation, pan, and zoom back to default");

        miscTopRow.add(miscHeader, BorderLayout.WEST);
        miscTopRow.add(resetMiscInspectBtn, BorderLayout.EAST);

        boolean savedMiscInspect = true;
        int savedMiscDragSens = 45;
        int savedMiscZoomSens = 80;
        try {
            Preferences prefs = userPrefs();
            savedMiscInspect = prefs.getBoolean("miscInspect", true);
            savedMiscDragSens = Math.max(5, Math.min(200, prefs.getInt("miscDragSens", 45)));
            savedMiscZoomSens = Math.max(10, Math.min(200, prefs.getInt("miscZoomSens", 80)));
        } catch (Exception ignored) {
        }
        cfgMiscInspect = savedMiscInspect;
        cfgMiscDragSens = savedMiscDragSens;
        cfgMiscZoomSens = savedMiscZoomSens;

        JPanel miscToggles = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        miscToggles.setOpaque(false);
        miscToggles.setAlignmentX(0f);

        SaoUi.SaoSwitch miscInspectCheck = new SaoUi.SaoSwitch("Inventory 3D Inspect Button", savedMiscInspect, themeRef);
        miscInspectCheck.setToolTipText("Adds an 'Inspect' button above 'Give' in the SAO Items menu to inspect any weapon or item in full 3D like CS:GO");
        miscToggles.add(miscInspectCheck);

        JPanel miscDragSensRow = new JPanel(new BorderLayout(10, 0));
        miscDragSensRow.setOpaque(false);
        miscDragSensRow.setAlignmentX(0f);
        miscDragSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel miscDragSensTitleLabel = new JLabel("Drag Sensitivity");
        miscDragSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel miscDragSensValLabel = new JLabel(savedMiscDragSens + "%");
        miscDragSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        miscDragSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider miscDragSensSlider = new JSlider(5, 200, savedMiscDragSens);
        miscDragSensSlider.setPreferredSize(new Dimension(180, 22));
        miscDragSensSlider.setToolTipText("Adjust 3D rotation speed when dragging an item in SAO Menu Inspect (5% – 200%)");
        SaoUi.styleSlider(miscDragSensSlider, themeRef);
        miscDragSensRow.add(miscDragSensTitleLabel, BorderLayout.WEST);
        miscDragSensRow.add(miscDragSensSlider, BorderLayout.CENTER);
        miscDragSensRow.add(miscDragSensValLabel, BorderLayout.EAST);

        JPanel miscZoomSensRow = new JPanel(new BorderLayout(10, 0));
        miscZoomSensRow.setOpaque(false);
        miscZoomSensRow.setAlignmentX(0f);
        miscZoomSensRow.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        JLabel miscZoomSensTitleLabel = new JLabel("Zoom Sensitivity");
        miscZoomSensTitleLabel.setFont(SaoUi.FONT_UI);
        JLabel miscZoomSensValLabel = new JLabel(savedMiscZoomSens + "%");
        miscZoomSensValLabel.setFont(SaoUi.FONT_UI_BOLD);
        miscZoomSensValLabel.setPreferredSize(new Dimension(42, 20));
        JSlider miscZoomSensSlider = new JSlider(10, 200, savedMiscZoomSens);
        miscZoomSensSlider.setPreferredSize(new Dimension(180, 22));
        miscZoomSensSlider.setToolTipText("Adjust scroll & +/- optical zoom speed in SAO Menu Inspect (10% – 200%)");
        SaoUi.styleSlider(miscZoomSensSlider, themeRef);
        miscZoomSensRow.add(miscZoomSensTitleLabel, BorderLayout.WEST);
        miscZoomSensRow.add(miscZoomSensSlider, BorderLayout.CENTER);
        miscZoomSensRow.add(miscZoomSensValLabel, BorderLayout.EAST);

        SaoUi.HintChipRow miscHintRow = new SaoUi.HintChipRow(themeRef, new String[][] {
            { "Inspect", "Above Give" },
            { "Drag", "360° Spin" },
            { "Shift + Drag", "Move" },
            { "Scroll / ±", "25× Zoom" },
            { "F", "CS:GO Showcase" }
        });

        miscCard.add(miscTopRow);
        miscCard.add(Box.createVerticalStrut(8));
        miscCard.add(miscToggles);
        miscCard.add(Box.createVerticalStrut(6));
        miscCard.add(miscDragSensRow);
        miscCard.add(Box.createVerticalStrut(2));
        miscCard.add(miscZoomSensRow);
        miscCard.add(Box.createVerticalStrut(6));
        miscCard.add(miscHintRow);

        // 4b) Misc Weapon 3D Preview Card (Paste Blade Designer .blade.json -> Show Weapon In-Game)
        SaoUi.RoundedCardPanel miscPreviewCard = new SaoUi.RoundedCardPanel(themeRef, new Insets(10, 12, 10, 12));
        miscPreviewCard.setLayout(new BoxLayout(miscPreviewCard, BoxLayout.Y_AXIS));
        miscPreviewCard.setAlignmentX(0f);

        JPanel miscPreviewTopRow = new JPanel(new BorderLayout(8, 0));
        miscPreviewTopRow.setOpaque(false);
        miscPreviewTopRow.setAlignmentX(0f);

        JPanel miscPreviewTitleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        miscPreviewTitleRow.setOpaque(false);
        SaoUi.SectionHeader miscPreviewHeader = new SaoUi.SectionHeader("WEAPON 3D PREVIEW", themeRef);
        SaoUi.StatusBadge miscPreviewBadge = new SaoUi.StatusBadge(themeRef);
        miscPreviewBadge.setStatus("None loaded", "muted");
        miscPreviewTitleRow.add(miscPreviewHeader);
        miscPreviewTitleRow.add(miscPreviewBadge);

        JPanel miscPreviewBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        miscPreviewBtns.setOpaque(false);
        SaoUi.SaoButton miscPreviewClearBtn = SaoUi.SaoButton.neutral("Clear", themeRef);
        miscPreviewClearBtn.setToolTipText("Clear loaded weapon blueprint JSON");
        SaoUi.SaoButton miscPreviewPasteBtn = SaoUi.SaoButton.neutral("Paste JSON", themeRef);
        miscPreviewPasteBtn.setToolTipText("Paste Blade Designer Overlay JSON from clipboard");
        SaoUi.SaoButton miscShowWeaponBtn = SaoUi.SaoButton.primary("Show Weapon In-Game", themeRef);
        miscShowWeaponBtn.setToolTipText("Build and open this custom weapon in full 3D CS:GO-style Inspect in Minecraft");
        miscPreviewBtns.add(miscPreviewClearBtn);
        miscPreviewBtns.add(miscPreviewPasteBtn);
        miscPreviewBtns.add(miscShowWeaponBtn);

        miscPreviewTopRow.add(miscPreviewTitleRow, BorderLayout.WEST);
        miscPreviewTopRow.add(miscPreviewBtns, BorderLayout.EAST);

        String[] miscLoadedWeaponJson = { "" };
        java.util.concurrent.atomic.AtomicReference<java.util.function.Consumer<String>> applyMiscJsonRef =
                new java.util.concurrent.atomic.AtomicReference<>();

        Runnable pasteFromClipToMisc = () -> {
            try {
                Object clip = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                String textJson = clip != null ? clip.toString().trim() : "";
                java.util.function.Consumer<String> fn = applyMiscJsonRef.get();
                if (fn != null) {
                    fn.accept(textJson);
                }
            } catch (Exception ignored) {
            }
        };

        JTextField miscJsonInnerField = new JTextField() {
            @Override
            public void paste() {
                pasteFromClipToMisc.run();
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText() == null || getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(SaoUi.FONT_HINT);
                    g2.setColor(themeRef.get().dim);
                    FontMetrics fm = g2.getFontMetrics();
                    int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString("Click here & press Ctrl+V, or click Paste JSON (.blade.json)...", 2, ty);
                    g2.dispose();
                }
            }
        };
        miscJsonInnerField.setEditable(false);
        miscJsonInnerField.setOpaque(false);
        miscJsonInnerField.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 4));
        miscJsonInnerField.setFont(SaoUi.FONT_UI);
        miscJsonInnerField.setForeground(SaoUi.ICE_WHITE);
        miscJsonInnerField.setCaretColor(SaoUi.HOLO_CYAN);
        miscJsonInnerField.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
        miscJsonInnerField.setToolTipText("Click here and press Ctrl+V (or click Paste JSON) to load a Blade Designer weapon JSON");
        miscJsonInnerField.getInputMap().put(
                javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                "paste-blade-json");
        miscJsonInnerField.getActionMap().put("paste-blade-json", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent ev) {
                pasteFromClipToMisc.run();
            }
        });

        JLabel miscJsonTag = new JLabel("JSON");
        miscJsonTag.setFont(SaoUi.FONT_SECTION);
        miscJsonTag.setForeground(SaoUi.HOLO_CYAN);
        miscJsonTag.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 6));

        JPanel miscJsonBox = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean focused = miscJsonInnerField.isFocusOwner();
                g2.setColor(SaoUi.DEEP_NAVY);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.setColor(focused ? SaoUi.HOLO_CYAN : themeRef.get().cardBorder);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
            }
        };
        miscJsonBox.setOpaque(false);
        miscJsonBox.setAlignmentX(0f);
        miscJsonBox.setPreferredSize(new Dimension(240, 28));
        miscJsonBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        miscJsonBox.add(miscJsonTag, BorderLayout.WEST);
        miscJsonBox.add(miscJsonInnerField, BorderLayout.CENTER);
        miscJsonInnerField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { miscJsonBox.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { miscJsonBox.repaint(); }
        });

        JLabel miscPreviewRecipeLabel = new JLabel("Copy Overlay JSON from Blade Designer, paste here, and click Show Weapon In-Game.");
        miscPreviewRecipeLabel.setFont(SaoUi.FONT_HINT);
        miscPreviewRecipeLabel.setAlignmentX(0f);

        boolean initialWikiBridge = userPrefs().getBoolean("wikiBladeBridgeEnabled", false);
        SaoUi.SaoSwitch miscWikiBridgeCheck = new SaoUi.SaoSwitch("Wiki Open In-Game", initialWikiBridge, themeRef);
        miscWikiBridgeCheck.setToolTipText("Allow sao.trashwiki.com Blade Designer's Open In-Game button to load and preview weapons here (off by default)");
        JPanel miscWikiBridgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        miscWikiBridgeRow.setOpaque(false);
        miscWikiBridgeRow.setAlignmentX(0f);
        miscWikiBridgeRow.add(miscWikiBridgeCheck);

        miscPreviewCard.add(miscPreviewTopRow);
        miscPreviewCard.add(Box.createVerticalStrut(7));
        miscPreviewCard.add(miscJsonBox);
        miscPreviewCard.add(Box.createVerticalStrut(5));
        miscPreviewCard.add(miscPreviewRecipeLabel);
        miscPreviewCard.add(Box.createVerticalStrut(6));
        miscPreviewCard.add(miscWikiBridgeRow);

        miscTab.add(miscCard, BorderLayout.NORTH);
        miscTab.add(miscPreviewCard, BorderLayout.CENTER);

        mainTabDeck.add(homeTab, "home");
        mainTabDeck.add(paintingTab, "painting");
        mainTabDeck.add(blacksmithTab, "blacksmith");
        mainTabDeck.add(fishingTab, "fishing");
        mainTabDeck.add(miscTab, "misc");
        mainTabLayout.show(mainTabDeck, "home");

        String[] activeTab = { "home" };
        Runnable fitFrameToActiveTab = () -> {
            if ((frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0) {
                return;
            }
            int curW = Math.max(700, frame.getWidth());
            windowShell.revalidate();
            int prefH = windowShell.getPreferredSize().height;
            boolean listTab = "painting".equals(activeTab[0]) || "blacksmith".equals(activeTab[0]);
            int targetH = listTab ? Math.max(555, prefH) : Math.max(275, prefH);
            frame.setSize(curW, targetH);
        };
        Runnable updateTabButtons = () -> {
            tabHomeBtn.setActiveTab("home".equals(activeTab[0]));
            tabPaintingBtn.setActiveTab("painting".equals(activeTab[0]));
            tabBlacksmithBtn.setActiveTab("blacksmith".equals(activeTab[0]));
            tabFishingBtn.setActiveTab("fishing".equals(activeTab[0]));
            tabMiscBtn.setActiveTab("misc".equals(activeTab[0]));
            tabStripWrap.repaint();
        };
        java.util.function.Consumer<String> switchTab = (tabId) -> {
            activeTab[0] = tabId;
            mainTabLayout.show(mainTabDeck, tabId);
            updateTabButtons.run();
            fitFrameToActiveTab.run();
            if ("fishing".equals(tabId)) {
                fishPreviewCanvas.requestFocusInWindow();
            }
        };
        tabHomeBtn.addActionListener(e -> switchTab.accept("home"));
        tabPaintingBtn.addActionListener(e -> switchTab.accept("painting"));
        tabBlacksmithBtn.addActionListener(e -> switchTab.accept("blacksmith"));
        tabFishingBtn.addActionListener(e -> switchTab.accept("fishing"));
        tabMiscBtn.addActionListener(e -> switchTab.accept("misc"));

        centerStack.add(tabStripWrap, BorderLayout.NORTH);
        centerStack.add(mainTabDeck, BorderLayout.CENTER);

        // --- Compact Bottom Action Bar ---
        JPanel footer = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(SaoUi.BORDER_SUBTLE);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(7, 2, 0, 0));

        SaoUi.StatusBadge footerStatusBadge = new SaoUi.StatusBadge(themeRef);
        footerStatusBadge.setStatus("Auto-detaches on exit", "muted");

        java.util.function.BiConsumer<String, String> setInjectStatus = (text, kind) -> {
            statusBadge.setStatus(text, kind);
            footerStatusBadge.setStatus(text, kind);
        };

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setOpaque(false);
        SaoUi.SaoButton uninjectBtn = SaoUi.SaoButton.neutral("Uninject", themeRef);
        uninjectBtn.setToolTipText("Cleanly uninject from Minecraft so you can rebuild or relaunch");
        SaoUi.SaoButton injectBtn = SaoUi.SaoButton.primary("Inject", themeRef);
        injectBtn.setToolTipText("Attach and inject SAO Quality of Life Tool into Minecraft");
        buttons.add(uninjectBtn);
        buttons.add(injectBtn);

        footer.add(footerStatusBadge, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);

        root.add(centerStack, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        Runnable applyTheme = () -> {
            SaoUi.SaoTheme t = activeTheme[0];

            opacityTitleLabel.setForeground(t.muted);
            opacityValLabel.setForeground(t.text);
            paintDragSensTitleLabel.setForeground(t.muted);
            paintDragSensValLabel.setForeground(t.text);
            paintZoomSensTitleLabel.setForeground(t.muted);
            paintZoomSensValLabel.setForeground(t.text);
            colorStatsLabel.setForeground(t.text);
            colorHintLabel.setForeground(t.dim);
            progressStatsLabel.setForeground(t.muted);
            updatesInfoLabel.setForeground(t.muted);
            forgeSensTitleLabel.setForeground(t.muted);
            forgeSensValLabel.setForeground(t.text);
            forgeZoomSensTitleLabel.setForeground(t.muted);
            forgeZoomSensValLabel.setForeground(t.text);
            bsOpacityTitleLabel.setForeground(t.muted);
            bsOpacityValLabel.setForeground(t.text);
            bsRecipeInfoLabel.setForeground(t.muted);
            bsStepStatsLabel.setForeground(t.text);
            bsStepHintLabel.setForeground(t.dim);
            bsProgressStatsLabel.setForeground(t.muted);
            fishScaleTitleLabel.setForeground(t.muted);
            fishScaleValLabel.setForeground(t.text);
            fishYOffsetTitleLabel.setForeground(t.muted);
            fishYOffsetValLabel.setForeground(t.text);
            miscDragSensTitleLabel.setForeground(t.muted);
            miscDragSensValLabel.setForeground(t.text);
            miscZoomSensTitleLabel.setForeground(t.muted);
            miscZoomSensValLabel.setForeground(t.text);
            miscPreviewRecipeLabel.setForeground(t.muted);
            miscJsonInnerField.setForeground(t.text);
            miscJsonBox.repaint();
            updateTabButtons.run();

            searchBox.applyTheme();
            colorList.setBackground(t.listBg);
            colorList.setForeground(t.text);
            colorScroll.setBorder(BorderFactory.createLineBorder(t.cardBorder));
            colorScroll.getViewport().setBackground(t.listBg);

            bsSearchBox.applyTheme();
            bsStepList.setBackground(t.listBg);
            bsStepList.setForeground(t.text);
            bsStepScroll.setBorder(BorderFactory.createLineBorder(t.cardBorder));
            bsStepScroll.getViewport().setBackground(t.listBg);

            frame.repaint();
        };

        applyTheme.run();

        frame.setContentPane(windowShell);
        frame.pack();
        frame.setSize(Math.max(700, frame.getWidth()), frame.getHeight());
        frame.setLocationRelativeTo(null);

        long[] lastProgressMtime = { -1L };
        boolean[] firstProgressPending = { false };
        long[] lastBsProgressMtime = { -1L };

        Runnable rebuildBsFilteredModel = () -> {
            String q = bsSearchField.getText() != null ? bsSearchField.getText().trim().toLowerCase() : "";
            bsStepModel.clear();
            for (ColorEntry entry : allBsStepEntries) {
                if (entry.matchesSearch(q)) {
                    bsStepModel.addElement(entry);
                }
            }
            if (!bsStepModel.isEmpty()) {
                bsStepList.setSelectedIndex(0);
                bsStepList.ensureIndexIsVisible(0);
            }
        };

        Runnable syncBsStepSummaryAndConfig = () -> {
            int total = allBsStepEntries.size();
            int selCount = 0;
            for (int i = 0; i < total; i++) {
                if (allBsStepEntries.get(i).selected) {
                    selCount++;
                }
            }
            if (total == 0) {
                bsStepStatsLabel.setText("Steps: None");
            } else {
                bsStepStatsLabel.setText("Steps: " + selCount + " / " + total + " shown");
            }
            boolean hasSteps = total > 0;
            bsPaletteCardsLayout.show(bsPaletteDeck, hasSteps ? "list" : "empty");
            bsPrevStepBtn.setEnabled(hasSteps);
            bsNextStepBtn.setEnabled(hasSteps);
            bsNoneStepsBtn.setEnabled(hasSteps);
            bsShowAllStepsBtn.setEnabled(hasSteps);

            if (!hasBsOverlay) {
                return;
            }
            String filterSpec = buildFilterSpec(allBsStepEntries.size(), allBsStepEntries::get);
            scheduleBsConfigWrite(
                    bsShowOverlayCheck.isSelected(),
                    bsOpacitySlider.getValue(),
                    filterSpec,
                    bsToolCheckBox.isSelected());
        };

        bsSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { rebuildBsFilteredModel.run(); }
            @Override public void removeUpdate(DocumentEvent e) { rebuildBsFilteredModel.run(); }
            @Override public void changedUpdate(DocumentEvent e) { rebuildBsFilteredModel.run(); }
        });

        bsStepList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int idx = bsStepList.locationToIndex(e.getPoint());
                if (idx < 0 || idx >= bsStepModel.size()) {
                    return;
                }
                Rectangle bounds = bsStepList.getCellBounds(idx, idx);
                if (bounds == null || !bounds.contains(e.getPoint())) {
                    return;
                }
                ColorEntry clicked = bsStepModel.getElementAt(idx);
                if (e.getX() <= 32 || e.isControlDown() || e.isShiftDown()) {
                    clicked.selected = !clicked.selected;
                } else {
                    for (ColorEntry entry : allBsStepEntries) {
                        entry.selected = (entry == clicked);
                    }
                }
                bsStepList.repaint();
                syncBsStepSummaryAndConfig.run();
            }
        });

        bsShowAllStepsBtn.addActionListener(e -> {
            boolean hasNonShape = allBsStepEntries.size() > 1;
            boolean allNonShapeAlreadySelected = true;
            if (hasNonShape) {
                for (ColorEntry entry : allBsStepEntries) {
                    if (!"SHAPE".equals(entry.filterKey) && !entry.selected) {
                        allNonShapeAlreadySelected = false;
                        break;
                    }
                }
            }
            for (ColorEntry entry : allBsStepEntries) {
                if (hasNonShape && !allNonShapeAlreadySelected && "SHAPE".equals(entry.filterKey)) {
                    entry.selected = false;
                } else {
                    entry.selected = true;
                }
            }
            bsStepList.repaint();
            syncBsStepSummaryAndConfig.run();
        });

        bsNoneStepsBtn.addActionListener(e -> {
            for (ColorEntry entry : allBsStepEntries) {
                entry.selected = false;
            }
            bsStepList.repaint();
            syncBsStepSummaryAndConfig.run();
        });

        java.util.function.IntConsumer stepSoloBs = (delta) -> {
            int visTotal = bsStepModel.size();
            if (visTotal == 0) {
                return;
            }
            int current = -1;
            int selVisCount = 0;
            for (int i = 0; i < visTotal; i++) {
                if (bsStepModel.getElementAt(i).selected) {
                    if (current < 0) current = i;
                    selVisCount++;
                }
            }
            int next;
            if (current < 0 || selVisCount > 1) {
                next = delta >= 0 ? 0 : visTotal - 1;
            } else {
                next = (current + delta + visTotal) % visTotal;
            }
            ColorEntry targetEntry = bsStepModel.getElementAt(next);
            for (ColorEntry entry : allBsStepEntries) {
                entry.selected = (entry == targetEntry);
            }
            bsStepList.setSelectedIndex(next);
            bsStepList.ensureIndexIsVisible(next);
            bsStepList.repaint();
            syncBsStepSummaryAndConfig.run();
        };

        bsPrevStepBtn.addActionListener(e -> stepSoloBs.accept(-1));
        bsNextStepBtn.addActionListener(e -> stepSoloBs.accept(1));

        java.util.function.Function<String, Boolean> applyBladeOverlayJson = (rawJson) -> {
            String textJson = rawJson != null ? rawJson.trim() : "";
            BlacksmithOverlay.UiBlueprintSummary summary = BlacksmithOverlay.extractUiBlueprint(textJson);
            if (summary == null || summary.steps.isEmpty()) {
                SwingUtilities.invokeLater(() -> {
                    bsOverlayBadge.setStatus("Invalid Blade Designer JSON", "danger");
                });
                return false;
            }
            List<ColorEntry> extracted = new ArrayList<>(summary.steps.size());
            for (BlacksmithOverlay.UiStepInfo st : summary.steps) {
                String hex6 = String.format("%06x", st.rgb & 0x00FFFFFF);
                extracted.add(new ColorEntry(
                        st.rgb,
                        st.label,
                        hex6,
                        st.key,
                        st.count,
                        st.defaultSelected));
            }
            String initialFilter = buildFilterSpec(extracted.size(), extracted::get);
            int opacityNow = bsOpacitySlider.getValue();

            writeFileAtomic(BlacksmithOverlay.OVERLAY_TMP_FILE, BlacksmithOverlay.OVERLAY_FILE, textJson);
            hasBsOverlay = true;
            lastBsProgressMtime[0] = -1L;
            scheduleBsConfigWrite(
                    true,
                    opacityNow,
                    initialFilter,
                    bsToolCheckBox.isSelected());

            SwingUtilities.invokeLater(() -> {
                bsShowOverlayCheck.setSelected(true);
                bsSearchField.setText("");
                allBsStepEntries.clear();
                allBsStepEntries.addAll(extracted);
                int initTotal = 0;
                boolean hasFin = extracted.size() > 1
                        || (extracted.size() == 1 && !"SHAPE".equals(extracted.get(0).filterKey));
                for (ColorEntry entry : extracted) {
                    if (!hasFin || !"SHAPE".equals(entry.filterKey)) {
                        initTotal += entry.count;
                    }
                }
                bsRecipeInfoLabel.setText(summary.recipeLine);
                bsRecipeInfoLabel.setVisible(true);
                bsProgressStatsLabel.setText("Left: " + initTotal + " / " + initTotal + " px  (0 done)");
                rebuildBsFilteredModel.run();
                syncBsStepSummaryAndConfig.run();
                bsOverlayBadge.setStatus(
                        summary.templateDisplay + " (" + summary.rows + "×" + summary.cols + ")",
                        "ok");
            });
            return true;
        };

        bsPasteBtn.addActionListener(e -> {
            bsPasteBtn.setEnabled(false);
            bsOverlayBadge.setStatus("Reading clipboard...", "warn");

            new Thread(() -> {
                try {
                    Object clip = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                    String textJson = clip != null ? clip.toString().trim() : "";
                    applyBladeOverlayJson.apply(textJson);
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        bsOverlayBadge.setStatus("Clipboard read failed", "danger");
                    });
                } finally {
                    SwingUtilities.invokeLater(() -> bsPasteBtn.setEnabled(true));
                }
            }, "Blacksmith-Paste").start();
        });

        bsClearBtn.addActionListener(e -> {
            hasBsOverlay = false;
            lastBsProgressMtime[0] = -1L;
            deleteBsOverlayFiles();
            allBsStepEntries.clear();
            bsSearchField.setText("");
            bsStepModel.clear();
            bsRecipeInfoLabel.setText("");
            bsRecipeInfoLabel.setVisible(false);
            bsProgressStatsLabel.setText("");
            syncBsStepSummaryAndConfig.run();
            scheduleBsConfigWrite(
                    false,
                    bsOpacitySlider.getValue(),
                    "all",
                    bsToolCheckBox.isSelected());
            bsOverlayBadge.setStatus("None loaded", "muted");
        });

        bsShowOverlayCheck.addActionListener(e -> syncBsStepSummaryAndConfig.run());
        bsToolCheckBox.addActionListener(e -> syncBsStepSummaryAndConfig.run());
        bsOpacitySlider.addChangeListener(e -> {
            bsOpacityValLabel.setText(bsOpacitySlider.getValue() + "%");
            syncBsStepSummaryAndConfig.run();
        });

        Runnable rebuildFilteredModel = () -> {
            String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
            colorModel.clear();
            for (ColorEntry entry : allColorEntries) {
                if (entry.matchesSearch(q)) {
                    colorModel.addElement(entry);
                }
            }
            if (!colorModel.isEmpty()) {
                colorList.setSelectedIndex(0);
                colorList.ensureIndexIsVisible(0);
            }
        };

        Runnable syncColorSummaryAndConfig = () -> {
            int total = allColorEntries.size();
            int selCount = 0;
            for (int i = 0; i < total; i++) {
                if (allColorEntries.get(i).selected) {
                    selCount++;
                }
            }
            if (total == 0) {
                colorStatsLabel.setText("Colors: None");
            } else {
                colorStatsLabel.setText("Colors: " + selCount + " / " + total + " shown");
            }
            boolean hasColors = total > 0;
            paletteCardsLayout.show(paletteDeck, hasColors ? "list" : "empty");
            prevColorBtn.setEnabled(hasColors);
            nextColorBtn.setEnabled(hasColors);
            noneColorsBtn.setEnabled(hasColors);
            showAllColorsBtn.setEnabled(hasColors);

            if (!hasOverlay) {
                return;
            }
            String filterSpec = buildFilterSpec(allColorEntries.size(), allColorEntries::get);
            scheduleConfigWrite(
                    showOverlayCheck.isSelected(),
                    opacitySlider.getValue(),
                    filterSpec,
                    hideEaselCheck.isSelected(),
                    colorCheckBox.isSelected());
        };

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildFilteredModel.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildFilteredModel.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildFilteredModel.run();
            }
        });

        colorList.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int idx = colorList.locationToIndex(e.getPoint());
                if (idx < 0 || idx >= colorModel.size()) {
                    return;
                }
                Rectangle bounds = colorList.getCellBounds(idx, idx);
                if (bounds == null || !bounds.contains(e.getPoint())) {
                    return;
                }
                ColorEntry clicked = colorModel.getElementAt(idx);
                if (e.getX() <= 32 || e.isControlDown() || e.isShiftDown()) {
                    clicked.selected = !clicked.selected;
                } else {
                    for (ColorEntry entry : allColorEntries) {
                        entry.selected = (entry == clicked);
                    }
                }
                colorList.repaint();
                syncColorSummaryAndConfig.run();
            }
        });

        showAllColorsBtn.addActionListener(e -> {
            for (ColorEntry entry : allColorEntries) {
                entry.selected = true;
            }
            colorList.repaint();
            syncColorSummaryAndConfig.run();
        });

        noneColorsBtn.addActionListener(e -> {
            for (ColorEntry entry : allColorEntries) {
                entry.selected = false;
            }
            colorList.repaint();
            syncColorSummaryAndConfig.run();
        });

        java.util.function.IntConsumer stepSoloColor = (delta) -> {
            int visTotal = colorModel.size();
            if (visTotal == 0) {
                return;
            }
            int current = -1;
            for (int i = 0; i < visTotal; i++) {
                if (colorModel.getElementAt(i).selected) {
                    current = i;
                    break;
                }
            }
            int next = (current < 0)
                    ? (delta >= 0 ? 0 : visTotal - 1)
                    : (current + delta + visTotal) % visTotal;
            ColorEntry targetEntry = colorModel.getElementAt(next);
            for (ColorEntry entry : allColorEntries) {
                entry.selected = (entry == targetEntry);
            }
            colorList.setSelectedIndex(next);
            colorList.ensureIndexIsVisible(next);
            colorList.repaint();
            syncColorSummaryAndConfig.run();
        };

        prevColorBtn.addActionListener(e -> stepSoloColor.accept(-1));
        nextColorBtn.addActionListener(e -> stepSoloColor.accept(1));

        Runnable advanceToNextUnfinishedColor = () -> {
            int total = allColorEntries.size();
            if (total == 0) {
                return;
            }
            // Prefer advancing forward in the visible filtered list first
            int visTotal = colorModel.size();
            ColorEntry targetEntry = null;
            if (visTotal > 0) {
                int lastSelVis = -1;
                for (int i = 0; i < visTotal; i++) {
                    if (colorModel.getElementAt(i).selected) {
                        lastSelVis = i;
                    }
                }
                int startVis = (lastSelVis >= 0) ? (lastSelVis + 1) % visTotal : 0;
                for (int step = 0; step < visTotal; step++) {
                    int idx = (startVis + step) % visTotal;
                    ColorEntry cand = colorModel.getElementAt(idx);
                    if (cand.remaining > 0) {
                        targetEntry = cand;
                        break;
                    }
                }
            }
            // Fall back to all colors if the active search filter hid remaining entries
            boolean clearedSearch = false;
            if (targetEntry == null) {
                int lastSelAll = -1;
                for (int i = 0; i < total; i++) {
                    if (allColorEntries.get(i).selected) {
                        lastSelAll = i;
                    }
                }
                int startAll = (lastSelAll >= 0) ? (lastSelAll + 1) % total : 0;
                for (int step = 0; step < total; step++) {
                    int idx = (startAll + step) % total;
                    ColorEntry cand = allColorEntries.get(idx);
                    if (cand.remaining > 0) {
                        targetEntry = cand;
                        break;
                    }
                }
                if (targetEntry != null && !colorModel.contains(targetEntry)) {
                    clearedSearch = true;
                }
            }
            if (targetEntry == null) {
                return;
            }
            for (ColorEntry entry : allColorEntries) {
                entry.selected = (entry == targetEntry);
            }
            if (clearedSearch) {
                searchField.setText("");
                rebuildFilteredModel.run();
            }
            int visIdx = colorModel.indexOf(targetEntry);
            if (visIdx >= 0) {
                colorList.setSelectedIndex(visIdx);
                colorList.ensureIndexIsVisible(visIdx);
            }
            colorList.repaint();
            syncColorSummaryAndConfig.run();
        };

        Runnable refreshProcesses = () -> new Thread(() -> {
            List<ProcessEntry> entries = listCandidateProcesses();
            SwingUtilities.invokeLater(() -> updateProcessCombo(procCombo, procModel, entries, pidOverride));
        }, "Painting-Refresh").start();

        refreshBtn.addActionListener(e -> refreshProcesses.run());

        pasteBtn.addActionListener(e -> {
            pasteBtn.setEnabled(false);
            overlayBadge.setStatus("Reading clipboard...", "warn");
            int opacityNow = opacitySlider.getValue();

            new Thread(() -> {
                try {
                    Object clip = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                    String textJson = clip != null ? clip.toString().trim() : "";
                    Matcher mw = INT_W.matcher(textJson);
                    Matcher mh = INT_H.matcher(textJson);
                    Matcher mp = PIXELS_ARR.matcher(textJson);
                    if (!mw.find() || !mh.find() || !mp.find()) {
                        SwingUtilities.invokeLater(() -> {
                            overlayBadge.setStatus("Invalid clipboard JSON", "danger");
                            pasteBtn.setEnabled(true);
                        });
                        return;
                    }
                    String dimW = mw.group(1);
                    String dimH = mh.group(1);
                    Map<Integer, Integer> rawCounts = countRawColors(textJson, mp.end());
                    Map<Integer, String[]> paletteMeta = parsePaletteMeta(textJson);
                    List<ColorEntry> extracted = buildPaletteEntries(rawCounts, paletteMeta);
                    boolean autoNextNow = autoNextColorCheck.isSelected();
                    if (autoNextNow && !extracted.isEmpty()) {
                        for (int i = 0; i < extracted.size(); i++) {
                            extracted.get(i).selected = (i == 0);
                        }
                    }
                    String initialFilter = buildFilterSpec(extracted.size(), extracted::get);

                    writeFileAtomic(OVERLAY_TMP_FILE, OVERLAY_FILE, textJson);
                    try {
                        loadedOverlayW = Integer.parseInt(dimW);
                        loadedOverlayH = Integer.parseInt(dimH);
                    } catch (NumberFormatException ignored) {
                        loadedOverlayW = 0;
                        loadedOverlayH = 0;
                    }
                    hasOverlay = true;
                    lastProgressMtime[0] = -1L;
                    firstProgressPending[0] = true;
                    scheduleConfigWrite(true, opacityNow, initialFilter, hideEaselCheck.isSelected(), colorCheckBox.isSelected());
                    SwingUtilities.invokeLater(() -> {
                        showOverlayCheck.setSelected(true);
                        searchField.setText("");
                        allColorEntries.clear();
                        allColorEntries.addAll(extracted);
                        int initTotal = 0;
                        for (ColorEntry entry : extracted) {
                            initTotal += entry.count;
                        }
                        progressStatsLabel.setText("Left: " + initTotal + " / " + initTotal + " px  (0 done)");
                        rebuildFilteredModel.run();
                        syncColorSummaryAndConfig.run();
                        overlayBadge.setStatus(dimW + " × " + dimH + " loaded", "ok");
                        pasteBtn.setEnabled(true);
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        overlayBadge.setStatus("Clipboard read failed", "danger");
                        pasteBtn.setEnabled(true);
                    });
                }
            }, "Painting-Paste").start();
        });

        clearBtn.addActionListener(e -> {
            hasOverlay = false;
            loadedOverlayW = 0;
            loadedOverlayH = 0;
            lastProgressMtime[0] = -1L;
            firstProgressPending[0] = false;
            deleteOverlayFiles();
            allColorEntries.clear();
            searchField.setText("");
            colorModel.clear();
            progressStatsLabel.setText("");
            syncColorSummaryAndConfig.run();
            scheduleConfigWrite(
                    false,
                    opacitySlider.getValue(),
                    "all",
                    hideEaselCheck.isSelected(),
                    colorCheckBox.isSelected());
            overlayBadge.setStatus("None loaded", "muted");
        });

        Runnable pushGlobalSettings = () -> {
            cfgPaintZoom = paintZoomCheck.isSelected();
            cfgPaintPan = paintPanCheck.isSelected();
            cfgPaintEyedropper = paintEyedropperCheck.isSelected();
            cfgPaintGrid = paintGridCheck.isSelected();
            cfgPaintDragSens = paintDragSensSlider.getValue();
            cfgPaintZoomSens = paintZoomSensSlider.getValue();
            cfgForgeZoom = forgeZoomCheck.isSelected();
            cfgForgeOrbit = forgeOrbitCheck.isSelected();
            cfgForgeHiltSpin = forgeHiltSpinCheck.isSelected();
            cfgForgeSens = forgeSensSlider.getValue();
            cfgForgeZoomSens = forgeZoomSensSlider.getValue();
            cfgMiscInspect = miscInspectCheck.isSelected();
            cfgMiscDragSens = miscDragSensSlider.getValue();
            cfgMiscZoomSens = miscZoomSensSlider.getValue();
            cfgFishHud = fishHudCheck.isSelected();
            cfgFishRadar = fishRadarCheck.isSelected();
            cfgFishScale = fishScaleSlider.getValue();
            cfgFishYOffset = fishYOffsetSlider.getValue();
            cfgGlow = glowOverlayCheck.isSelected();
            scheduleConfigWrite(
                    hasOverlay && showOverlayCheck.isSelected(),
                    opacitySlider.getValue(),
                    hasOverlay ? buildFilterSpec(allColorEntries.size(), allColorEntries::get) : "all",
                    hideEaselCheck.isSelected(),
                    colorCheckBox.isSelected());
        };

        paintZoomCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintZoom", paintZoomCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        paintPanCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintPan", paintPanCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        paintEyedropperCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintEyedropper", paintEyedropperCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        paintGridCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintGrid", paintGridCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        paintDragSensSlider.addChangeListener(e -> {
            int val = paintDragSensSlider.getValue();
            paintDragSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("paintDragSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        paintZoomSensSlider.addChangeListener(e -> {
            int val = paintZoomSensSlider.getValue();
            paintZoomSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("paintZoomSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        resetPaintViewBtn.addActionListener(e -> {
            cfgPaintResetSeq++;
            pushGlobalSettings.run();
        });

        forgeZoomCheck.addActionListener(e -> pushGlobalSettings.run());
        forgeOrbitCheck.addActionListener(e -> pushGlobalSettings.run());
        forgeHiltSpinCheck.addActionListener(e -> pushGlobalSettings.run());
        forgeSensSlider.addChangeListener(e -> {
            int val = forgeSensSlider.getValue();
            forgeSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("forgeSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        forgeZoomSensSlider.addChangeListener(e -> {
            int val = forgeZoomSensSlider.getValue();
            forgeZoomSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("forgeZoomSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        resetForgeCamBtn.addActionListener(e -> {
            cfgForgeResetSeq++;
            pushGlobalSettings.run();
        });
        miscInspectCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("miscInspect", miscInspectCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        miscDragSensSlider.addChangeListener(e -> {
            int val = miscDragSensSlider.getValue();
            miscDragSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("miscDragSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        miscZoomSensSlider.addChangeListener(e -> {
            int val = miscZoomSensSlider.getValue();
            miscZoomSensValLabel.setText(val + "%");
            try {
                userPrefs().putInt("miscZoomSens", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        resetMiscInspectBtn.addActionListener(e -> {
            cfgMiscResetSeq++;
            pushGlobalSettings.run();
        });
        fishHudCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("fishHud", fishHudCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        fishRadarCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("fishRadar", fishRadarCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        fishScaleSlider.addChangeListener(e -> {
            int val = fishScaleSlider.getValue();
            fishScaleValLabel.setText(val + "%");
            try {
                userPrefs().putInt("fishScale", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
            fishPreviewCanvas.repaint();
        });
        fishYOffsetSlider.addChangeListener(e -> {
            int val = fishYOffsetSlider.getValue();
            fishYOffsetValLabel.setText((val > 0 ? "+" : "") + val + "px");
            try {
                userPrefs().putInt("fishYOffset", val);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        resetFishLayoutBtn.addActionListener(e -> {
            fishScaleSlider.setValue(100);
            fishYOffsetSlider.setValue(0);
            try {
                Preferences prefs = userPrefs();
                prefs.putInt("fishScale", 100);
                prefs.putInt("fishYOffset", 0);
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
            fishPreviewCanvas.repaint();
        });

        applyMiscJsonRef.set((rawJson) -> {
            String trimmed = rawJson != null ? rawJson.trim() : "";
            BlacksmithOverlay.UiBlueprintSummary summary = BlacksmithOverlay.extractUiBlueprint(trimmed);
            if (summary == null || summary.steps.isEmpty()) {
                SwingUtilities.invokeLater(() -> {
                    miscPreviewBadge.setStatus("Invalid Blade JSON", "danger");
                });
                return;
            }
            int markOps = 0;
            for (BlacksmithOverlay.UiStepInfo st : summary.steps) {
                if (!"SHAPE".equals(st.key)) {
                    markOps += st.count;
                }
            }
            final int totalMarks = markOps;
            writeFileAtomic(MISC_PREVIEW_TMP_FILE, MISC_PREVIEW_FILE, trimmed);
            miscLoadedWeaponJson[0] = trimmed;
            SwingUtilities.invokeLater(() -> {
                String wName = (summary.name != null && !summary.name.isBlank())
                        ? summary.name
                        : summary.templateDisplay;
                miscJsonInnerField.setText(wName + "  —  " + summary.templateDisplay
                        + " (" + summary.rows + "×" + summary.cols + ")  •  "
                        + String.format("%,d", trimmed.length()) + " chars");
                miscJsonInnerField.setCaretPosition(0);
                miscPreviewRecipeLabel.setText(summary.recipeLine
                        + (totalMarks > 0 ? (" • " + totalMarks + " finishing marks") : ""));
                miscPreviewBadge.setStatus(summary.templateDisplay + " ready", "ok");
            });
        });

        miscPreviewPasteBtn.addActionListener(e -> {
            miscPreviewPasteBtn.setEnabled(false);
            miscPreviewBadge.setStatus("Reading clipboard...", "warn");
            new Thread(() -> {
                try {
                    Object clip = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                    String textJson = clip != null ? clip.toString().trim() : "";
                    java.util.function.Consumer<String> fn = applyMiscJsonRef.get();
                    if (fn != null) {
                        fn.accept(textJson);
                    }
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> miscPreviewBadge.setStatus("Clipboard read failed", "danger"));
                } finally {
                    SwingUtilities.invokeLater(() -> miscPreviewPasteBtn.setEnabled(true));
                }
            }, "Misc-Weapon-Paste").start();
        });

        miscPreviewClearBtn.addActionListener(e -> {
            miscLoadedWeaponJson[0] = "";
            miscJsonInnerField.setText("");
            miscPreviewRecipeLabel.setText("Copy Overlay JSON from Blade Designer, paste here, and click Show Weapon In-Game.");
            miscPreviewBadge.setStatus("None loaded", "muted");
            try {
                Files.deleteIfExists(MISC_PREVIEW_TMP_FILE);
                Files.deleteIfExists(MISC_PREVIEW_FILE);
            } catch (Exception ignored) {
            }
        });

        miscShowWeaponBtn.addActionListener(e -> {
            miscShowWeaponBtn.setEnabled(false);
            new Thread(() -> {
                try {
                    String currentJson = miscLoadedWeaponJson[0];
                    if (currentJson == null || currentJson.isEmpty()) {
                        try {
                            Object clip = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
                            String clipStr = clip != null ? clip.toString().trim() : "";
                            BlacksmithOverlay.UiBlueprintSummary clipSum = BlacksmithOverlay.extractUiBlueprint(clipStr);
                            if (clipSum != null && !clipSum.steps.isEmpty()) {
                                java.util.function.Consumer<String> fn = applyMiscJsonRef.get();
                                if (fn != null) {
                                    fn.accept(clipStr);
                                }
                                currentJson = clipStr;
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    if (currentJson == null || currentJson.isEmpty()) {
                        SwingUtilities.invokeLater(() -> {
                            miscPreviewBadge.setStatus("Paste a .blade.json first", "warn");
                            miscShowWeaponBtn.setEnabled(true);
                        });
                        return;
                    }
                    writeFileAtomic(MISC_PREVIEW_TMP_FILE, MISC_PREVIEW_FILE, currentJson);
                    cfgMiscShowWeaponSeq++;
                    pushGlobalSettings.run();
                    boolean injectedNow = (activePid != null && isPidAlive(activePid));
                    SwingUtilities.invokeLater(() -> {
                        if (injectedNow) {
                            miscPreviewBadge.setStatus("Showing in 3D", "ok");
                        } else {
                            miscPreviewBadge.setStatus("Inject first", "warn");
                        }
                        miscShowWeaponBtn.setEnabled(true);
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        miscPreviewBadge.setStatus("Preview error", "danger");
                        miscShowWeaponBtn.setEnabled(true);
                    });
                }
            }, "Misc-ShowWeapon").start();
        });
        pushGlobalSettings.run();

        hideEaselCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintHideEasel", hideEaselCheck.isSelected());
            } catch (Exception ignored) {
            }
            pushGlobalSettings.run();
        });
        showOverlayCheck.addActionListener(e -> syncColorSummaryAndConfig.run());
        colorCheckBox.addActionListener(e -> syncColorSummaryAndConfig.run());
        glowOverlayCheck.addActionListener(e -> {
            try {
                userPrefs().putBoolean("paintOverlayGlow", glowOverlayCheck.isSelected());
            } catch (Exception ignored) {
            }
            cfgGlow = glowOverlayCheck.isSelected();
            syncColorSummaryAndConfig.run();
            pushGlobalSettings.run();
        });
        autoNextColorCheck.addActionListener(e -> {
            boolean enabled = autoNextColorCheck.isSelected();
            try {
                userPrefs().putBoolean("paintAutoNextColor", enabled);
            } catch (Exception ignored) {
            }
            if (enabled && !allColorEntries.isEmpty()) {
                int selCount = 0;
                boolean allSelZero = true;
                for (ColorEntry entry : allColorEntries) {
                    if (entry.selected) {
                        selCount++;
                        if (entry.remaining > 0) {
                            allSelZero = false;
                        }
                    }
                }
                if (selCount == 0 || selCount > 1 || allSelZero) {
                    advanceToNextUnfinishedColor.run();
                }
            }
        });
        opacitySlider.addChangeListener(e -> {
            opacityValLabel.setText(opacitySlider.getValue() + "%");
            syncColorSummaryAndConfig.run();
        });

        Runnable doInject = () -> {
            if (busy) return;
            busy = true;
            injectBtn.setEnabled(false);
            setInjectStatus.accept("Injecting...", "warn");

            new Thread(() -> {
                try {
                    Object selected = procCombo.getSelectedItem();
                    String targetPid = (selected instanceof ProcessEntry pe && !pe.pid.isEmpty()) ? pe.pid : null;
                    if (targetPid == null || !isPidAlive(targetPid)) {
                        List<ProcessEntry> entries = listCandidateProcesses();
                        String pickedPid = null;
                        for (ProcessEntry pe : entries) {
                            if (pe.isMinecraft || (pidOverride != null && pidOverride.equals(pe.pid))) {
                                pickedPid = pe.pid;
                                break;
                            }
                        }
                        if (pickedPid == null && !entries.isEmpty()) {
                            pickedPid = entries.get(0).pid;
                        }
                        targetPid = pickedPid;
                        final String selectPid = targetPid;
                        SwingUtilities.invokeLater(() -> updateProcessCombo(procCombo, procModel, entries, selectPid));
                    }

                    if (targetPid == null || targetPid.isEmpty()) {
                        SwingUtilities.invokeLater(() -> {
                            setInjectStatus.accept("Start Minecraft, then click Inject", "danger");
                            injectBtn.setEnabled(true);
                            busy = false;
                        });
                        return;
                    }

                    if (activePid != null && !activePid.equals(targetPid)) {
                        if (isPidAlive(activePid)) {
                            try {
                                uninjectActive();
                            } catch (Throwable ignored) {
                            }
                        } else {
                            activePid = null;
                            activeTempJarPath = null;
                        }
                    }

                    try {
                        pushGlobalSettings.run();
                        writeConfigFile(
                                cfgEnabled,
                                cfgOpacity,
                                cfgFilter,
                                cfgHideEasel,
                                cfgColorCheck);
                        if (hasBsOverlay) {
                            syncBsStepSummaryAndConfig.run();
                        }
                        injectInto(targetPid);
                    } catch (com.sun.tools.attach.AttachNotSupportedException staleEx) {
                        List<ProcessEntry> fresh = listCandidateProcesses();
                        String retryPid = null;
                        for (ProcessEntry pe : fresh) {
                            if (pe.isMinecraft && !pe.pid.equals(targetPid) && isPidAlive(pe.pid)) {
                                retryPid = pe.pid;
                                break;
                            }
                        }
                        final String selRetry = retryPid;
                        SwingUtilities.invokeLater(() -> updateProcessCombo(procCombo, procModel, fresh, selRetry));
                        if (retryPid == null) {
                            throw staleEx;
                        }
                        targetPid = retryPid;
                        injectInto(targetPid);
                    }

                    String finalPid = targetPid;
                    SwingUtilities.invokeLater(() -> {
                        setInjectStatus.accept("Injected & Active (PID " + finalPid + ")", "ok");
                        injectBtn.setEnabled(true);
                        busy = false;
                    });
                } catch (Throwable t) {
                    t.printStackTrace(System.err);
                    SwingUtilities.invokeLater(() -> {
                        setInjectStatus.accept("Error — " + t.getClass().getSimpleName(), "danger");
                        injectBtn.setEnabled(true);
                        busy = false;
                    });
                }
            }, "Painting-Inject").start();
        };

        injectBtn.addActionListener(e -> doInject.run());

        uninjectBtn.addActionListener(e -> {
            if (busy) return;
            busy = true;
            uninjectBtn.setEnabled(false);
            injectBtn.setEnabled(false);
            setInjectStatus.accept("Uninjecting all modules...", "warn");
            new Thread(() -> {
                try {
                    Object selected = procCombo.getSelectedItem();
                    String comboPid = (selected instanceof ProcessEntry pe && !pe.pid.isEmpty()) ? pe.pid : null;
                    boolean didUninject = uninjectTargetOrActive(comboPid);
                    SwingUtilities.invokeLater(() -> {
                        setInjectStatus.accept(
                                didUninject ? "Uninjected all modules — Ready" : "No running Minecraft found",
                                didUninject ? "muted" : "warn");
                        uninjectBtn.setEnabled(true);
                        injectBtn.setEnabled(true);
                        busy = false;
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        setInjectStatus.accept("Uninject error: " + ex.getClass().getSimpleName(), "danger");
                        uninjectBtn.setEnabled(true);
                        injectBtn.setEnabled(true);
                        busy = false;
                    });
                }
            }, "SAO-QoL-Uninject").start();
        });

        Timer progressTimer = new Timer(150, e -> {
            String curActive = activePid;
            if (curActive != null && !busy && !isPidAlive(curActive)) {
                activePid = null;
                activeTempJarPath = null;
                setInjectStatus.accept("Minecraft closed — click Inject after restart", "warn");
            }
            if (hasOverlay && !allColorEntries.isEmpty() && Files.isRegularFile(PROGRESS_FILE)) {
                try {
                    long mtime = Files.getLastModifiedTime(PROGRESS_FILE).toMillis();
                    if (mtime != lastProgressMtime[0]) {
                        List<String> lines = Files.readAllLines(PROGRESS_FILE, StandardCharsets.UTF_8);
                        int totalAll = 0;
                        int totalDone = 0;
                        int totalLeft = 0;
                        int canvasW = 0;
                        int canvasH = 0;
                        Map<Integer, Integer> leftByRgb = new HashMap<>();
                        for (String line : lines) {
                            int eq = line.indexOf('=');
                            if (eq <= 0) continue;
                            String k = line.substring(0, eq).trim();
                            String v = line.substring(eq + 1).trim();
                            int val = Integer.parseInt(v);
                            if ("total".equals(k)) totalAll = val;
                            else if ("done".equals(k)) totalDone = val;
                            else if ("left".equals(k)) totalLeft = val;
                            else if ("canvasW".equals(k)) canvasW = val;
                            else if ("canvasH".equals(k)) canvasH = val;
                            else if (k.length() == 6) {
                                int rgb = parseHex6(k, 0);
                                if (rgb >= 0) {
                                    leftByRgb.put(rgb, val);
                                }
                            }
                        }
                        lastProgressMtime[0] = mtime;
                        int selectedCount = 0;
                        boolean selectedHadRemaining = false;
                        boolean allSelectedNowZero = true;
                        for (ColorEntry entry : allColorEntries) {
                            int prevRem = entry.remaining;
                            int nextRem = leftByRgb.getOrDefault(entry.rgb, 0);
                            entry.remaining = nextRem;
                            if (entry.selected) {
                                selectedCount++;
                                if (prevRem > 0) {
                                    selectedHadRemaining = true;
                                }
                                if (nextRem > 0) {
                                    allSelectedNowZero = false;
                                }
                            }
                        }
                        boolean wasFirst = firstProgressPending[0];
                        firstProgressPending[0] = false;
                        progressStatsLabel.setText("Left: " + totalLeft + " / " + totalAll + " px  (" + totalDone + " done)");
                        if (loadedOverlayW > 0 && loadedOverlayH > 0 && canvasW > 0 && canvasH > 0) {
                            if (canvasW != loadedOverlayW || canvasH != loadedOverlayH) {
                                overlayBadge.setStatus(
                                        "JSON " + loadedOverlayW + "x" + loadedOverlayH
                                                + " != Easel " + canvasW + "x" + canvasH,
                                        "warn");
                            } else {
                                overlayBadge.setStatus(loadedOverlayW + " × " + loadedOverlayH + " loaded", "ok");
                            }
                        }
                        if (autoNextColorCheck.isSelected()
                                && selectedCount > 0
                                && allSelectedNowZero
                                && (selectedHadRemaining || wasFirst)) {
                            advanceToNextUnfinishedColor.run();
                        } else {
                            colorList.repaint();
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            if (hasBsOverlay && !allBsStepEntries.isEmpty() && Files.isRegularFile(BlacksmithOverlay.PROGRESS_FILE)) {
                try {
                    long mtime = Files.getLastModifiedTime(BlacksmithOverlay.PROGRESS_FILE).toMillis();
                    if (mtime != lastBsProgressMtime[0]) {
                        List<String> lines = Files.readAllLines(BlacksmithOverlay.PROGRESS_FILE, StandardCharsets.UTF_8);
                        int totalAll = 0;
                        int totalDone = 0;
                        int totalLeft = 0;
                        Map<String, Integer> leftByStepKey = new HashMap<>();
                        for (String line : lines) {
                            int eq = line.indexOf('=');
                            if (eq <= 0) continue;
                            String k = line.substring(0, eq).trim();
                            String v = line.substring(eq + 1).trim();
                            int val = Integer.parseInt(v);
                            if ("total".equals(k)) totalAll = val;
                            else if ("done".equals(k)) totalDone = val;
                            else if ("left".equals(k)) totalLeft = val;
                            else leftByStepKey.put(k, val);
                        }
                        lastBsProgressMtime[0] = mtime;
                        for (ColorEntry entry : allBsStepEntries) {
                            entry.remaining = leftByStepKey.getOrDefault(entry.filterKey, 0);
                        }
                        bsProgressStatsLabel.setText("Left: " + totalLeft + " / " + totalAll + " px  (" + totalDone + " done)");
                        bsStepList.repaint();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        progressTimer.start();

        Timer discordTimer = new Timer(60_000, e -> fetchDiscordInviteAsync(discordCard));
        discordTimer.start();

        Timer fishPreviewTimer = new Timer(50, e -> {
            if (!"fishing".equals(activeTab[0]) || !frame.isShowing()) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - fishSimTickMs[0] > 3200L) {
                fishSimTickMs[0] = now;
                fishSimPhase[0] = (fishSimPhase[0] + 1) % 3;
            }
            int ph = fishSimPhase[0];
            float targetX = (ph == 0) ? -0.78f : (ph == 2) ? 0.78f : (float) Math.sin(now / 450.0) * 0.12f;
            fishSimX[0] += (targetX - fishSimX[0]) * 0.18f;
            float targetStrain = (ph == 1 ? 0.24f : 0.48f);
            fishSimStrain[0] += (targetStrain - fishSimStrain[0]) * 0.08f;
            fishSimStamina[0] -= (fishSimHit[0] ? 0.008f : 0.002f);
            if (fishSimStamina[0] < 0.15f) fishSimStamina[0] = 0.96f;
            fishSimDist[0] = 3.2f + fishSimStamina[0] * 11.4f;
            fishPreviewCanvas.repaint();
        });
        fishPreviewTimer.start();

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                progressTimer.stop();
                discordTimer.stop();
                fishPreviewTimer.stop();
                injectBtn.setEnabled(false);
                deleteOverlayFiles();
                deleteBsOverlayFiles();
                try {
                    Files.deleteIfExists(MISC_PREVIEW_TMP_FILE);
                    Files.deleteIfExists(MISC_PREVIEW_FILE);
                } catch (Exception ignored) {
                }
                if (activePid != null) {
                    statusBadge.setStatus("Uninjecting before exit...", "warn");
                    new Thread(() -> {
                        try {
                            uninjectActive();
                        } catch (Throwable ignored) {
                        }
                        SwingUtilities.invokeLater(() -> {
                            frame.dispose();
                            System.exit(0);
                        });
                    }, "Painting-Shutdown").start();
                } else {
                    frame.dispose();
                    System.exit(0);
                }
            }
        });

        miscWikiBridgeCheck.addActionListener(e -> {
            boolean enabled = miscWikiBridgeCheck.isSelected();
            userPrefs().putBoolean("wikiBladeBridgeEnabled", enabled);
            if (enabled) {
                startBladeBridgeServer(applyMiscJsonRef, tabMiscBtn, miscShowWeaponBtn);
            } else {
                stopBladeBridgeServer();
            }
        });

        frame.setVisible(true);
        if (miscWikiBridgeCheck.isSelected()) {
            startBladeBridgeServer(applyMiscJsonRef, tabMiscBtn, miscShowWeaponBtn);
        }
        fetchDiscordInviteAsync(discordCard);
        checkForUpdatesAsync(frame, updateBannerBtn);
        setInjectStatus.accept("Scanning processes...", "muted");
        injectBtn.setEnabled(false);
        new Thread(() -> {
            List<ProcessEntry> entries = listCandidateProcesses();
            boolean hasMc = false;
            for (ProcessEntry pe : entries) {
                if (pe.isMinecraft) {
                    hasMc = true;
                    break;
                }
            }
            final boolean mcFound = hasMc;
            SwingUtilities.invokeLater(() -> {
                updateProcessCombo(procCombo, procModel, entries, pidOverride);
                injectBtn.setEnabled(true);
                setInjectStatus.accept(
                        mcFound ? "Ready — click Inject" : "Start Minecraft, then click Inject",
                        "muted");
            });
        }, "Painting-Init").start();
    }

    private static synchronized void stopBladeBridgeServer() {
        HttpServer srv = bladeBridgeServer;
        bladeBridgeServer = null;
        if (srv != null) {
            try {
                srv.stop(0);
            } catch (Throwable ignored) {
            }
        }
    }

    private static synchronized void startBladeBridgeServer(
            java.util.concurrent.atomic.AtomicReference<java.util.function.Consumer<String>> applyMiscJsonRef,
            SaoUi.SaoTabButton tabMiscBtn,
            SaoUi.SaoButton miscShowWeaponBtn) {
        if (bladeBridgeServer != null) {
            return;
        }
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 27419), 0);
            server.createContext("/open-blade", exchange -> {
                try {
                    Headers h = exchange.getResponseHeaders();
                    h.set("Access-Control-Allow-Origin", "*");
                    h.set("Access-Control-Allow-Methods", "POST, OPTIONS");
                    h.set("Access-Control-Allow-Headers", "Content-Type");
                    h.set("Access-Control-Allow-Private-Network", "true");

                    String method = exchange.getRequestMethod();
                    if ("OPTIONS".equalsIgnoreCase(method)) {
                        exchange.sendResponseHeaders(204, -1);
                        return;
                    }
                    if (!"POST".equalsIgnoreCase(method)) {
                        byte[] resp = "{\"error\":\"Method not allowed\"}".getBytes(StandardCharsets.UTF_8);
                        h.set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(405, resp.length);
                        exchange.getResponseBody().write(resp);
                        return;
                    }

                    byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
                    String json = new String(bodyBytes, StandardCharsets.UTF_8).trim();
                    if (json.isEmpty() || !json.startsWith("{")) {
                        byte[] resp = "{\"error\":\"Invalid JSON\"}".getBytes(StandardCharsets.UTF_8);
                        h.set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(400, resp.length);
                        exchange.getResponseBody().write(resp);
                        return;
                    }

                    BlacksmithOverlay.UiBlueprintSummary summary = BlacksmithOverlay.extractUiBlueprint(json);
                    if (summary == null || summary.steps.isEmpty()) {
                        byte[] resp = "{\"error\":\"Invalid Blade Designer JSON\"}".getBytes(StandardCharsets.UTF_8);
                        h.set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(400, resp.length);
                        exchange.getResponseBody().write(resp);
                        return;
                    }

                    java.util.function.Consumer<String> miscFn = applyMiscJsonRef.get();
                    if (miscFn != null) {
                        miscFn.accept(json);
                    }

                    SwingUtilities.invokeLater(() -> {
                        tabMiscBtn.doClick();
                        miscShowWeaponBtn.doClick();
                    });

                    byte[] resp = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
                    h.set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, resp.length);
                    exchange.getResponseBody().write(resp);
                } catch (Throwable ex) {
                    try {
                        byte[] resp = "{\"error\":\"Internal error\"}".getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(500, resp.length);
                        exchange.getResponseBody().write(resp);
                    } catch (Throwable ignored) {
                    }
                } finally {
                    exchange.close();
                }
            });
            server.setExecutor(null);
            server.start();
            bladeBridgeServer = server;
        } catch (Throwable ignored) {
            // Port already in use or unavailable — fail silently so SAO-QoL-Tool still launches normally
        }
    }

    private static void updateProcessCombo(
            JComboBox<ProcessEntry> procCombo,
            DefaultComboBoxModel<ProcessEntry> procModel,
            List<ProcessEntry> entries,
            String pidOverride) {
        Object prev = procCombo.getSelectedItem();
        String prevPid = prev instanceof ProcessEntry pe ? pe.pid : pidOverride;
        procModel.removeAllElements();
        if (entries.isEmpty()) {
            procModel.addElement(new ProcessEntry("", "No Java processes found (start Minecraft, then Refresh)", false));
        } else {
            int selectIdx = 0;
            for (int i = 0; i < entries.size(); i++) {
                ProcessEntry pe = entries.get(i);
                procModel.addElement(pe);
                if (prevPid != null && prevPid.equals(pe.pid)) {
                    selectIdx = i;
                }
            }
            procCombo.setSelectedIndex(selectIdx);
        }
    }

    private static synchronized void scheduleConfigWrite(
            boolean enabled, int opacity, String filter, boolean hideEasel, boolean colorCheck) {
        cfgEnabled = enabled;
        cfgOpacity = opacity;
        cfgFilter = (filter != null && !filter.isEmpty()) ? filter : "all";
        cfgHideEasel = hideEasel;
        cfgColorCheck = colorCheck;
        cfgDirty = true;
        if (cfgWriterRunning) {
            return;
        }
        cfgWriterRunning = true;
        Thread t = new Thread(() -> {
            while (true) {
                boolean e;
                int o;
                String f;
                boolean h;
                boolean c;
                synchronized (Main.class) {
                    if (!cfgDirty) {
                        cfgWriterRunning = false;
                        return;
                    }
                    cfgDirty = false;
                    e = cfgEnabled;
                    o = cfgOpacity;
                    f = cfgFilter;
                    h = cfgHideEasel;
                    c = cfgColorCheck;
                }
                writeConfigFile(e, o, f, h, c);
                try {
                    Thread.sleep(40L);
                } catch (InterruptedException ignored) {
                    synchronized (Main.class) {
                        cfgWriterRunning = false;
                    }
                    return;
                }
            }
        }, "Painting-ConfigWriter");
        t.setDaemon(true);
        t.start();
    }

    private static void writeFileAtomic(Path tmpFile, Path targetFile, String content) {
        try {
            Files.writeString(tmpFile, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmpFile, targetFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception atomicFallback) {
                Files.move(tmpFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ignored) {
        }
    }

    private static void writeConfigFile(boolean enabled, int opacity, String filter, boolean hideEasel, boolean colorCheck) {
        writeFileAtomic(
                CONFIG_TMP_FILE,
                CONFIG_FILE,
                "enabled=" + enabled
                        + "\nopacity=" + opacity
                        + "\nhideEasel=" + hideEasel
                        + "\ncolorCheck=" + colorCheck
                        + "\nglow=" + cfgGlow
                        + "\npaintZoom=" + cfgPaintZoom
                        + "\npaintPan=" + cfgPaintPan
                        + "\npaintEyedropper=" + cfgPaintEyedropper
                        + "\npaintGrid=" + cfgPaintGrid
                        + "\npaintDragSens=" + cfgPaintDragSens
                        + "\npaintZoomSens=" + cfgPaintZoomSens
                        + "\npaintResetSeq=" + cfgPaintResetSeq
                        + "\nforgeZoom=" + cfgForgeZoom
                        + "\nforgeOrbit=" + cfgForgeOrbit
                        + "\nforgeHiltSpin=" + cfgForgeHiltSpin
                        + "\nforgeSens=" + cfgForgeSens
                        + "\nforgeZoomSens=" + cfgForgeZoomSens
                        + "\nforgeResetSeq=" + cfgForgeResetSeq
                        + "\nmiscInspect=" + cfgMiscInspect
                        + "\nmiscDragSens=" + cfgMiscDragSens
                        + "\nmiscZoomSens=" + cfgMiscZoomSens
                        + "\nmiscResetSeq=" + cfgMiscResetSeq
                        + "\nmiscShowWeaponSeq=" + cfgMiscShowWeaponSeq
                        + "\nfishHud=" + cfgFishHud
                        + "\nfishRadar=" + cfgFishRadar
                        + "\nfishScale=" + cfgFishScale
                        + "\nfishYOffset=" + cfgFishYOffset
                        + "\nfilter=" + filter + "\n");
    }

    private static synchronized void scheduleBsConfigWrite(
            boolean enabled, int opacity, String filter, boolean toolCheck) {
        bsCfgEnabled = enabled;
        bsCfgOpacity = opacity;
        bsCfgFilter = (filter != null && !filter.isEmpty()) ? filter : "all";
        bsCfgToolCheck = toolCheck;
        bsCfgDirty = true;
        if (bsCfgWriterRunning) {
            return;
        }
        bsCfgWriterRunning = true;
        Thread t = new Thread(() -> {
            while (true) {
                boolean e;
                int o;
                String f;
                boolean tc;
                synchronized (Main.class) {
                    if (!bsCfgDirty) {
                        bsCfgWriterRunning = false;
                        return;
                    }
                    bsCfgDirty = false;
                    e = bsCfgEnabled;
                    o = bsCfgOpacity;
                    f = bsCfgFilter;
                    tc = bsCfgToolCheck;
                }
                writeFileAtomic(
                        BlacksmithOverlay.CONFIG_TMP_FILE,
                        BlacksmithOverlay.CONFIG_FILE,
                        "enabled=" + e
                                + "\nopacity=" + o
                                + "\ntoolCheck=" + tc
                                + "\nfilter=" + f + "\n");
                try {
                    Thread.sleep(40L);
                } catch (InterruptedException ignored) {
                    synchronized (Main.class) {
                        bsCfgWriterRunning = false;
                    }
                    return;
                }
            }
        }, "Blacksmith-ConfigWriter");
        t.setDaemon(true);
        t.start();
    }

    private static String buildFilterSpec(int total, IntFunction<ColorEntry> at) {
        if (total == 0) {
            return "all";
        }
        int selCount = 0;
        for (int i = 0; i < total; i++) {
            if (at.apply(i).selected) {
                selCount++;
            }
        }
        if (selCount == 0) {
            return "none";
        }
        if (selCount == total) {
            return "all";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < total; i++) {
            ColorEntry ce = at.apply(i);
            if (!ce.selected) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(ce.filterKey != null ? ce.filterKey : ce.hex);
        }
        return sb.length() == 0 ? "none" : sb.toString();
    }

    private static Map<Integer, Integer> countRawColors(String json, int arrContentStart) {
        int arrEnd = json.indexOf(']', arrContentStart);
        if (arrEnd < 0) {
            arrEnd = json.length();
        }
        Map<Integer, Integer> counts = new HashMap<>();
        int i = arrContentStart;
        while (i < arrEnd) {
            char ch = json.charAt(i);
            if (ch == '"') {
                int q2 = json.indexOf('"', i + 1);
                if (q2 < 0 || q2 > arrEnd) {
                    break;
                }
                int tokLen = q2 - (i + 1);
                int rgb = -1;
                if (tokLen == 7 && json.charAt(i + 1) == '#') {
                    rgb = parseHex6(json, i + 2);
                } else if (tokLen == 6) {
                    rgb = parseHex6(json, i + 1);
                }
                if (rgb >= 0) {
                    counts.merge(rgb, 1, Integer::sum);
                }
                i = q2 + 1;
            } else {
                i++;
            }
        }
        return counts;
    }

    private static Map<Integer, String[]> parsePaletteMeta(String json) {
        Map<Integer, String[]> meta = new HashMap<>();
        Matcher ps = PALETTE_START.matcher(json);
        if (!ps.find()) {
            return meta;
        }
        int start = ps.end();
        int depth = 1;
        boolean inStr = false;
        boolean esc = false;
        int end = start;
        int len = json.length();
        while (end < len && depth > 0) {
            char ch = json.charAt(end);
            if (esc) {
                esc = false;
            } else if (ch == '\\' && inStr) {
                esc = true;
            } else if (ch == '"') {
                inStr = !inStr;
            } else if (!inStr) {
                if (ch == '{') {
                    depth++;
                } else if (ch == '}') {
                    depth--;
                }
            }
            end++;
        }
        if (end <= start) {
            return meta;
        }
        String block = json.substring(start, end);
        Matcher em = PALETTE_ENTRY.matcher(block);
        while (em.find()) {
            int rgb = parseHex6(em.group(1), 0);
            if (rgb < 0) {
                continue;
            }
            String body = em.group(2);
            Matcher nm = JSON_NAME.matcher(body);
            Matcher rm = JSON_RECIPE.matcher(body);
            String name = nm.find() ? nm.group(1) : null;
            String recipe = rm.find() ? rm.group(1) : null;
            if (name != null && recipe != null && !name.isEmpty() && !recipe.isEmpty()) {
                meta.put(rgb, new String[] { name, recipe });
            }
        }
        return meta;
    }

    private static List<ColorEntry> buildPaletteEntries(Map<Integer, Integer> counts, Map<Integer, String[]> paletteMeta) {
        if (counts == null || counts.isEmpty()) {
            return List.of();
        }
        List<ColorEntry> list = new ArrayList<>(counts.size());
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            int rgb = e.getKey();
            int count = e.getValue();
            String hex6 = String.format("%06x", rgb);
            String[] meta = paletteMeta != null ? paletteMeta.get(rgb) : null;
            String name;
            String recipe;
            if (meta != null) {
                name = meta[0];
                recipe = meta[1];
            } else {
                int r = (rgb >>> 16) & 0xFF;
                int g = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                String[] fallback = findBestSaoRecipe(r, g, b);
                name = fallback[0];
                recipe = fallback[1];
            }
            String recipeDisplay = formatRecipeFirstLabel(name, recipe);
            String fullRecipe = normalizeExplicitOpacity(recipe);
            list.add(new ColorEntry(rgb, recipeDisplay, hex6, hex6, name, fullRecipe, count, false));
        }
        list.sort((a, b) -> {
            int cmp = Integer.compare(b.count, a.count);
            return cmp != 0 ? cmp : Integer.compare(a.rgb, b.rgb);
        });
        if (!list.isEmpty()) {
            list.get(0).selected = true;
        }
        return list;
    }

    private static String normalizeExplicitOpacity(String recipe) {
        if (recipe == null || recipe.isBlank()) {
            return "Custom";
        }
        String lower = recipe.toLowerCase();
        if (lower.contains("%")) {
            return recipe.trim();
        }
        return recipe.trim() + ", 100% opacity";
    }

    private static String formatRecipeFirstLabel(String colorName, String recipe) {
        if (recipe == null || recipe.isBlank()) {
            return colorName != null ? colorName : "Custom";
        }
        String r = recipe.trim();
        String lower = r.toLowerCase();
        int opPct = 100;
        int pctIdx = lower.indexOf('%');
        if (pctIdx > 0) {
            int start = pctIdx - 1;
            while (start >= 0 && (lower.charAt(start) == ' ' || Character.isDigit(lower.charAt(start)))) {
                start--;
            }
            try {
                opPct = Integer.parseInt(lower.substring(start + 1, pctIdx).trim());
            } catch (NumberFormatException ignored) {
                opPct = 100;
            }
        }
        String mixOnly = r;
        int comma = mixOnly.indexOf(',');
        if (comma >= 0) {
            mixOnly = mixOnly.substring(0, comma).trim();
        }
        int paren = mixOnly.indexOf('(');
        if (paren >= 0) {
            mixOnly = mixOnly.substring(0, paren).trim();
        }
        String nm = colorName != null ? colorName.trim() : "";
        boolean isPureSingle = !mixOnly.contains("+") && opPct == 100;
        if (opPct < 100) {
            return "[" + opPct + "%] " + mixOnly + (nm.isEmpty() ? "" : ("  ·  " + nm));
        }
        if (isPureSingle && !nm.isEmpty() && mixOnly.equalsIgnoreCase("1 " + nm)) {
            return mixOnly + " (100%)";
        }
        return mixOnly + " (100%)" + (nm.isEmpty() ? "" : ("  ·  " + nm));
    }

    private static String[] findBestSaoRecipe(int r1, int g1, int b1) {
        return PaintingColorCheck.findBestSaoRecipe(r1, g1, b1);
    }

    private static double srgbToLinear(int c) {
        double n = c / 255.0;
        return n <= 0.04045 ? n / 12.92 : Math.pow((n + 0.055) / 1.055, 2.4);
    }

    private static int linearToSrgb(double x) {
        double n = x <= 0.0031308 ? x * 12.92 : 1.055 * Math.pow(x, 0.4166666666666667) - 0.055;
        return (int) Math.max(0, Math.min(255, Math.round(n * 255.0)));
    }

    private static long redmeanDist(int r1, int g1, int b1, int r2, int g2, int b2) {
        long rMean = (r1 + r2) >> 1;
        long dr = r1 - r2;
        long dg = g1 - g2;
        long db = b1 - b2;
        return (((512L + rMean) * dr * dr) >> 8) + 4L * dg * dg + (((767L - rMean) * db * db) >> 8);
    }

    private static String describeColorName(int r, int g, int b, String pureDyeName) {
        if (pureDyeName != null) {
            return pureDyeName;
        }
        double rn = r / 255.0;
        double gn = g / 255.0;
        double bn = b / 255.0;
        double max = Math.max(rn, Math.max(gn, bn));
        double min = Math.min(rn, Math.min(gn, bn));
        double l = (max + min) / 2.0;
        double d = max - min;
        if (d == 0.0) {
            return neutralName(l);
        }
        double s = d / (1.0 - Math.abs(2.0 * l - 1.0));
        if (s < 0.11) {
            return neutralName(l);
        }
        double hRaw;
        if (max == rn) {
            hRaw = ((gn - bn) / d) % 6.0;
        } else if (max == gn) {
            hRaw = (bn - rn) / d + 2.0;
        } else {
            hRaw = (rn - gn) / d + 4.0;
        }
        int h = (int) Math.round(hRaw * 60.0);
        if (h < 0) h += 360;

        String hueName;
        if (h < 12 || h >= 348) hueName = h >= 348 ? "Crimson" : "Red";
        else if (h < 22) hueName = l < 0.45 ? "Rust" : "Coral";
        else if (h < 36) hueName = (l < 0.42 && s < 0.65) ? "Brown" : "Orange";
        else if (h < 46) hueName = (l < 0.48 && s < 0.55) ? "Tan" : "Amber";
        else if (h < 54) hueName = (l > 0.78 && s < 0.55) ? "Cream" : "Gold";
        else if (h < 68) hueName = "Yellow";
        else if (h < 96) hueName = "Lime";
        else if (h < 152) hueName = "Green";
        else if (h < 176) hueName = "Teal";
        else if (h < 198) hueName = "Cyan";
        else if (h < 216) hueName = "Sky Blue";
        else if (h < 242) hueName = "Blue";
        else if (h < 268) hueName = "Indigo";
        else if (h < 296) hueName = "Purple";
        else if (h < 322) hueName = "Magenta";
        else if (h < 338) hueName = "Pink";
        else hueName = "Rose";

        String prefix = "";
        if (l < 0.24) prefix = "Deep ";
        else if (l < 0.40) prefix = "Dark ";
        else if (l > 0.82) prefix = "Pale ";
        else if (l > 0.68) prefix = s >= 0.55 ? "Light " : "Pastel ";
        else if (s < 0.34) prefix = "Muted ";
        else if (s < 0.52) prefix = "Soft ";
        else if (s >= 0.80 && l >= 0.45 && l <= 0.65) prefix = "Bright ";

        return prefix + hueName;
    }

    private static String neutralName(double l) {
        if (l < 0.14) return "Black";
        if (l < 0.28) return "Charcoal";
        if (l < 0.45) return "Dark Gray";
        if (l < 0.65) return "Gray";
        if (l < 0.82) return "Silver";
        if (l < 0.94) return "Off-White";
        return "White";
    }

    private static int parseHex6(String s, int offset) {
        int val = 0;
        for (int k = 0; k < 6; k++) {
            int d = Character.digit(s.charAt(offset + k), 16);
            if (d < 0) {
                return -1;
            }
            val = (val << 4) | d;
        }
        return val;
    }

    private static final class ColorCellRenderer extends JPanel implements ListCellRenderer<ColorEntry> {
        private static final BasicStroke CHECK_STROKE = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        private final Supplier<SaoUi.SaoTheme> themeRef;
        private ColorEntry item;
        private boolean focusedRow;

        ColorCellRenderer(Supplier<SaoUi.SaoTheme> themeRef) {
            this.themeRef = themeRef;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(480, 28);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends ColorEntry> list,
                ColorEntry value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {
            this.item = value;
            this.focusedRow = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (item == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            SaoUi.enableQuality(g2);
            SaoUi.SaoTheme theme = themeRef.get();

            int w = getWidth();
            int h = getHeight();

            // Base recessed background
            g2.setColor(theme.listBg);
            g2.fillRect(0, 0, w, h);

            // Square-ish subtle row highlight with 1px subtle grey border
            if (item.selected || focusedRow) {
                g2.setColor(item.selected ? theme.listSelectedBg : theme.listHover);
                g2.fillRoundRect(3, 1, w - 6, h - 2, 3, 3);
                g2.setColor(item.selected ? SaoUi.BORDER_HOVER : SaoUi.BORDER_SUBTLE);
                g2.drawRoundRect(3, 1, w - 7, h - 3, 3, 3);
            }

            // Square-ish 14px checkbox at x=10 (clickable zone <= 32)
            int cbX = 10;
            int cbSize = 14;
            int cbY = (h - cbSize) / 2;
            if (item.selected) {
                g2.setColor(SaoUi.HOLO_CYAN);
                g2.fillRoundRect(cbX, cbY, cbSize, cbSize, 3, 3);
                g2.setColor(theme.checkMark);
                g2.setStroke(CHECK_STROKE);
                g2.drawLine(cbX + 3, cbY + 7, cbX + 6, cbY + 10);
                g2.drawLine(cbX + 6, cbY + 10, cbX + 11, cbY + 4);
            } else {
                g2.setColor(SaoUi.CTRL_BG);
                g2.fillRoundRect(cbX, cbY, cbSize, cbSize, 3, 3);
                g2.setColor(theme.boxEmpty);
                g2.drawRoundRect(cbX, cbY, cbSize - 1, cbSize - 1, 3, 3);
            }

            // Square-ish 15px color swatch (actual Minecraft dye/metal RGB)
            int swX = 31;
            int swSize = 15;
            int swY = (h - swSize) / 2;
            g2.setColor(new Color(item.rgb));
            g2.fillRoundRect(swX, swY, swSize, swSize, 3, 3);
            g2.setColor(theme.swatchEdge);
            g2.drawRoundRect(swX, swY, swSize - 1, swSize - 1, 3, 3);

            // Right-aligned small inline pixel count text (no pill bubbles)
            boolean done = item.remaining == 0;
            String countText = done
                    ? ("Done · " + item.count + " px")
                    : (item.remaining + " / " + item.count + " px");
            g2.setFont(SaoUi.FONT_MONO);
            FontMetrics fCount = g2.getFontMetrics();
            int countW = fCount.stringWidth(countText);
            int countX = w - countW - 10;
            int countY = (h - fCount.getHeight()) / 2 + fCount.getAscent();
            g2.setColor(done ? SaoUi.HOLO_CYAN : (item.selected ? SaoUi.TEXT_MUTED : SaoUi.TEXT_DIM));
            g2.drawString(countText, countX, countY);

            // Left label (clipped cleanly before right count)
            g2.setFont(item.selected ? SaoUi.FONT_UI_BOLD : SaoUi.FONT_UI);
            FontMetrics fm = g2.getFontMetrics();
            int textX = 54;
            int maxTextW = Math.max(40, countX - textX - 10);
            String label = item.baseLabel;
            if (fm.stringWidth(label) > maxTextW) {
                while (label.length() > 4 && fm.stringWidth(label + "…") > maxTextW) {
                    label = label.substring(0, label.length() - 1);
                }
                label = label + "…";
            }
            int textY = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(done ? theme.dim : (item.selected ? SaoUi.ICE_WHITE : theme.muted));
            g2.drawString(label, textX, textY);

            // Slim 1px progress underline on partially completed rows
            int painted = Math.max(0, item.count - item.remaining);
            if (painted > 0 && item.count > 0) {
                int barX = 54;
                int barMaxW = Math.max(20, w - barX - 10);
                int fillW = Math.round((painted / (float) item.count) * barMaxW);
                g2.setColor(SaoUi.withAlpha(SaoUi.HOLO_CYAN, done ? 160 : 110));
                g2.fillRect(barX, h - 2, fillW, 1);
            }

            g2.dispose();
        }
    }

    private static void deleteBsOverlayFiles() {
        try {
            Files.deleteIfExists(BlacksmithOverlay.OVERLAY_TMP_FILE);
            Files.deleteIfExists(BlacksmithOverlay.OVERLAY_FILE);
            Files.deleteIfExists(BlacksmithOverlay.CONFIG_TMP_FILE);
            Files.deleteIfExists(BlacksmithOverlay.CONFIG_FILE);
            Files.deleteIfExists(BlacksmithOverlay.PROGRESS_TMP_FILE);
            Files.deleteIfExists(BlacksmithOverlay.PROGRESS_FILE);
        } catch (Exception ignored) {
        }
    }

    private static void deleteOverlayFiles() {
        try {
            Files.deleteIfExists(OVERLAY_TMP_FILE);
            Files.deleteIfExists(OVERLAY_FILE);
            Files.deleteIfExists(CONFIG_TMP_FILE);
            Files.deleteIfExists(CONFIG_FILE);
            Files.deleteIfExists(PROGRESS_TMP_FILE);
            Files.deleteIfExists(PROGRESS_FILE);
        } catch (Exception ignored) {
        }
    }

    private static volatile boolean discordFetchInFlight = false;
    private static volatile String cachedDiscordIconKey = null;
    private static volatile BufferedImage cachedDiscordIconImg = null;

    private static void fetchDiscordInviteAsync(SaoUi.DiscordInviteCard discordCard) {
        if (discordFetchInFlight) {
            return;
        }
        discordFetchInFlight = true;
        Thread t = new Thread(() -> {
            try {
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(6))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
                HttpRequest req = HttpRequest.newBuilder(URI.create(DISCORD_API_URL))
                        .timeout(Duration.ofSeconds(6))
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) SAO-QoL-Tool/" + APP_VERSION)
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() != 200 || resp.body() == null) {
                    SwingUtilities.invokeLater(discordCard::markOfflineFallback);
                    return;
                }
                String body = resp.body();
                int online = matchPositiveInt(DISCORD_PRESENCE_COUNT, body, -1);
                int total = matchPositiveInt(DISCORD_MEMBER_COUNT, body, -1);
                int offline = (online >= 0 && total >= 0) ? Math.max(0, total - online) : 0;

                Map<String, String> guildFields = parseTopLevelObjectStrings(body, DISCORD_GUILD_START);
                String guildId = guildFields.get("id");
                String guildName = guildFields.get("name");
                String guildIcon = guildFields.get("icon");
                String guildDesc = guildFields.get("description");

                BufferedImage iconImg = cachedDiscordIconImg;
                if (guildId != null && !guildId.isEmpty() && guildIcon != null && !guildIcon.isEmpty()) {
                    String iconKey = guildId + "/" + guildIcon;
                    if (!iconKey.equals(cachedDiscordIconKey) || iconImg == null) {
                        String iconUrl = "https://cdn.discordapp.com/icons/" + guildId + "/" + guildIcon + ".png?size=128";
                        try {
                            HttpRequest iconReq = HttpRequest.newBuilder(URI.create(iconUrl))
                                    .timeout(Duration.ofSeconds(6))
                                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) SAO-QoL-Tool/" + APP_VERSION)
                                    .GET()
                                    .build();
                            HttpResponse<byte[]> iconResp = client.send(iconReq, HttpResponse.BodyHandlers.ofByteArray());
                            if (iconResp.statusCode() == 200 && iconResp.body() != null && iconResp.body().length > 0) {
                                BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(iconResp.body()));
                                if (decoded != null) {
                                    cachedDiscordIconKey = iconKey;
                                    cachedDiscordIconImg = decoded;
                                    iconImg = decoded;
                                }
                            }
                        } catch (Exception ignored) {
                        }
                    }
                }

                final BufferedImage finalIcon = iconImg;
                SwingUtilities.invokeLater(() -> discordCard.updateServerInfo(
                        guildName, guildDesc, online, offline, total, finalIcon));
            } catch (Exception e) {
                SwingUtilities.invokeLater(discordCard::markOfflineFallback);
            } finally {
                discordFetchInFlight = false;
            }
        }, "SAO-DiscordInviteCheck");
        t.setDaemon(true);
        t.start();
    }

    private static int matchPositiveInt(Pattern p, String text, int fallback) {
        Matcher m = p.matcher(text);
        if (!m.find()) {
            return fallback;
        }
        try {
            return Integer.parseInt(m.group(1));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Extracts top-level string fields (depth == 1) from a JSON object matched by objectStartPattern. */
    private static Map<String, String> parseTopLevelObjectStrings(String json, Pattern objectStartPattern) {
        Map<String, String> out = new HashMap<>();
        Matcher m = objectStartPattern.matcher(json);
        if (!m.find()) {
            return out;
        }
        int i = m.end();
        int len = json.length();
        int depth = 1;
        while (i < len && depth > 0) {
            char ch = json.charAt(i);
            if (Character.isWhitespace(ch) || ch == ',') {
                i++;
                continue;
            }
            if (ch == '{' || ch == '[') {
                depth++;
                i++;
                continue;
            }
            if (ch == '}' || ch == ']') {
                depth--;
                i++;
                continue;
            }
            if (ch == '"') {
                int[] nextIdx = { i };
                String str = readJsonString(json, nextIdx);
                i = nextIdx[0];
                if (depth == 1) {
                    while (i < len && Character.isWhitespace(json.charAt(i))) {
                        i++;
                    }
                    if (i < len && json.charAt(i) == ':') {
                        i++;
                        while (i < len && Character.isWhitespace(json.charAt(i))) {
                            i++;
                        }
                        if (i < len && json.charAt(i) == '"') {
                            nextIdx[0] = i;
                            String val = readJsonString(json, nextIdx);
                            i = nextIdx[0];
                            out.put(str, val);
                        }
                    }
                }
                continue;
            }
            i++;
        }
        return out;
    }

    private static String readJsonString(String json, int[] idxRef) {
        int len = json.length();
        int i = idxRef[0] + 1; // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (i < len) {
            char c = json.charAt(i++);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i < len) {
                char esc = json.charAt(i++);
                switch (esc) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (i + 4 <= len) {
                            try {
                                sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                                i += 4;
                            } catch (NumberFormatException ignored) {
                            }
                        }
                        break;
                    default:
                        sb.append(esc);
                        break;
                }
            } else {
                sb.append(c);
            }
        }
        idxRef[0] = i;
        return sb.toString();
    }

    private static void checkForUpdatesAsync(JFrame parentFrame, JButton updateBannerBtn) {
        new Thread(() -> {
            try {
                HttpClient client = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
                HttpRequest req = HttpRequest.newBuilder(URI.create(RELEASES_API_URL))
                        .timeout(Duration.ofSeconds(5))
                        .header("User-Agent", "SAO-QoL-Tool/" + APP_VERSION)
                        .header("Accept", "application/vnd.github+json")
                        .GET()
                        .build();
                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() != 200 || resp.body() == null) {
                    return;
                }
                String body = resp.body();
                Matcher tm = GH_TAG.matcher(body);
                if (!tm.find()) {
                    return;
                }
                String latestTag = tm.group(1).trim();
                if (compareVersions(latestTag, APP_VERSION) <= 0) {
                    return;
                }
                Matcher um = GH_URL.matcher(body);
                String downloadUrl = um.find() ? um.group(1).trim() : RELEASES_PAGE_URL;

                SwingUtilities.invokeLater(() -> {
                    updateBannerBtn.setText("Update: " + latestTag);
                    for (var al : updateBannerBtn.getActionListeners()) {
                        updateBannerBtn.removeActionListener(al);
                    }
                    updateBannerBtn.addActionListener(ev -> openUrl(downloadUrl));
                    updateBannerBtn.setVisible(true);
                    if (updateBannerBtn.getParent() != null) {
                        updateBannerBtn.getParent().revalidate();
                        updateBannerBtn.getParent().repaint();
                    }

                    if (SaoUi.showUpdateDialog(parentFrame, APP_VERSION, latestTag)) {
                        openUrl(downloadUrl);
                    }
                });
            } catch (Exception ignored) {
            }
        }, "Painting-UpdateCheck").start();
    }

    private static int compareVersions(String latest, String current) {
        int[] a = parseVersionParts(latest);
        int[] b = parseVersionParts(current);
        int len = Math.max(a.length, b.length);
        for (int i = 0; i < len; i++) {
            int av = i < a.length ? a[i] : 0;
            int bv = i < b.length ? b[i] : 0;
            if (av != bv) {
                return Integer.compare(av, bv);
            }
        }
        return 0;
    }

    private static int[] parseVersionParts(String raw) {
        if (raw == null) {
            return new int[] { 0 };
        }
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        int dash = s.indexOf('-');
        if (dash >= 0) {
            s = s.substring(0, dash);
        }
        String[] tokens = s.split("\\.");
        int[] nums = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try {
                nums[i] = Integer.parseInt(tokens[i].replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignored) {
                nums[i] = 0;
            }
        }
        return nums;
    }

    private static void openUrl(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
        }
    }

    private static synchronized void injectInto(String pid) throws Exception {
        File jarFile = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path tempAgentJar = Path.of(
                System.getProperty("java.io.tmpdir"),
                "SAO-QoL-Tool-live-" + pid + "-" + System.currentTimeMillis() + ".jar");
        Files.copy(jarFile.toPath(), tempAgentJar, StandardCopyOption.REPLACE_EXISTING);
        String agentJarPath = tempAgentJar.toAbsolutePath().toString();

        VirtualMachine vm = VirtualMachine.attach(pid);
        try {
            vm.loadAgent(agentJarPath, agentJarPath);
        } finally {
            vm.detach();
        }
        activePid = pid;
        activeTempJarPath = agentJarPath;
    }

    private static synchronized void uninjectActive() throws Exception {
        uninjectTargetOrActive(null);
    }

    private static synchronized boolean uninjectTargetOrActive(String fallbackPid) throws Exception {
        String pid = activePid;
        String prevLiveJar = activeTempJarPath;
        activePid = null;
        activeTempJarPath = null;
        if (pid == null || !isPidAlive(pid)) {
            pid = (fallbackPid != null && !fallbackPid.isEmpty() && isPidAlive(fallbackPid))
                    ? fallbackPid
                    : findMinecraftPid();
        }
        if (pid == null || pid.isEmpty() || !isPidAlive(pid)) {
            return false;
        }
        File jarFile = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path tempUninjectJar = Files.createTempFile("SAO-QoL-Tool-uninject-", ".jar");
        Files.copy(jarFile.toPath(), tempUninjectJar, StandardCopyOption.REPLACE_EXISTING);
        tempUninjectJar.toFile().deleteOnExit();
        String uninjectJarPath = tempUninjectJar.toAbsolutePath().toString();

        VirtualMachine vm = VirtualMachine.attach(pid);
        try {
            // 1) Pass -uninject- jar path so even an older already-loaded QoLAgent loads our latest
            //    QoLCore/CoreEngine uninstaller, redefines all bootstrap hooks, and shuts off all modules.
            vm.loadAgent(uninjectJarPath, uninjectJarPath);
            // 2) Clear QoLAgent's activeCore / activeLoader state cleanly.
            vm.loadAgent(uninjectJarPath, "uninject");
        } finally {
            vm.detach();
        }
        if (prevLiveJar != null) {
            try {
                Files.deleteIfExists(Path.of(prevLiveJar));
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    private static List<ProcessEntry> listCandidateProcesses() {
        String selfPid = String.valueOf(ProcessHandle.current().pid());
        Map<String, String> byPid = new LinkedHashMap<>();

        for (VirtualMachineDescriptor desc : VirtualMachine.list()) {
            if (!selfPid.equals(desc.id())) {
                byPid.putIfAbsent(desc.id(), desc.displayName() != null ? desc.displayName() : "");
            }
        }

        ProcessHandle.allProcesses().forEach(ph -> {
            String pid = String.valueOf(ph.pid());
            if (selfPid.equals(pid)) {
                return;
            }
            ph.info().commandLine().ifPresent(cmd -> {
                String lower = cmd.toLowerCase();
                if (lower.contains("java")) {
                    String prev = byPid.get(pid);
                    if (prev == null || prev.length() < cmd.length()) {
                        byPid.put(pid, cmd);
                    }
                }
            });
        });

        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            collectWindowsJavaProcesses(selfPid, byPid);
        } else {
            collectUnixJavaProcesses(selfPid, byPid);
        }

        List<ProcessEntry> mcList = new ArrayList<>();
        List<ProcessEntry> otherList = new ArrayList<>();
        for (Map.Entry<String, String> e : byPid.entrySet()) {
            String pid = e.getKey();
            String cmd = e.getValue();
            if (cmd.contains("PaintingZoom") || cmd.contains("StrataClient") || cmd.contains("KeyAuthManager")) {
                continue;
            }
            boolean isMc = isMinecraftCommandLine(cmd);
            String label = formatProcessLabel(pid, cmd, isMc);
            ProcessEntry entry = new ProcessEntry(pid, label, isMc);
            if (isMc) {
                mcList.add(entry);
            } else {
                otherList.add(entry);
            }
        }

        List<ProcessEntry> all = new ArrayList<>(mcList.size() + otherList.size());
        all.addAll(mcList);
        all.addAll(otherList);
        return all;
    }

    private static String formatProcessLabel(String pid, String cmd, boolean isMc) {
        if (isMc) {
            String user = extractFlag(cmd, "--username");
            String ver = extractFlag(cmd, "--fml.mcVersion");
            if (ver == null) ver = extractFlag(cmd, "--version");
            StringBuilder sb = new StringBuilder("PID ").append(pid).append(" — Minecraft");
            if (ver != null) sb.append(' ').append(ver);
            if (user != null) sb.append(" (").append(user).append(')');
            return sb.toString();
        }
        String shortCmd = cmd.trim();
        if (shortCmd.length() > 55) {
            shortCmd = shortCmd.substring(0, 52) + "...";
        }
        return "PID " + pid + (shortCmd.isEmpty() ? "" : " — " + shortCmd);
    }

    private static String extractFlag(String cmd, String flag) {
        int idx = cmd.indexOf(flag + " ");
        if (idx < 0) return null;
        int start = idx + flag.length() + 1;
        while (start < cmd.length() && cmd.charAt(start) == ' ') start++;
        if (start >= cmd.length()) return null;
        int end = cmd.indexOf(' ', start);
        if (end < 0) end = cmd.length();
        String val = cmd.substring(start, end).trim();
        return val.isEmpty() ? null : val;
    }

    private static void collectWindowsJavaProcesses(String selfPid, Map<String, String> byPid) {
        try {
            String psScript = "$ProgressPreference='SilentlyContinue'; "
                    + "Get-CimInstance Win32_Process -Filter \"Name='java.exe' OR Name='javaw.exe'\" "
                    + "| ForEach-Object { \"$($_.ProcessId)|$($_.CommandLine)\" }";
            String encoded = Base64.getEncoder().encodeToString(psScript.getBytes(StandardCharsets.UTF_16LE));
            Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-EncodedCommand", encoded)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    int sep = line.indexOf('|');
                    if (sep <= 0) continue;
                    String pid = line.substring(0, sep).trim();
                    if (selfPid.equals(pid)) continue;
                    String cmd = line.substring(sep + 1);
                    String prev = byPid.get(pid);
                    if (prev == null || prev.length() < cmd.length()) {
                        byPid.put(pid, cmd);
                    }
                }
            } finally {
                p.waitFor();
            }
        } catch (Exception ignored) {
        }
    }

    private static void collectUnixJavaProcesses(String selfPid, Map<String, String> byPid) {
        try {
            Process p = new ProcessBuilder("ps", "-eo", "pid=,args=")
                    .redirectErrorStream(true)
                    .start();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String trimmed = line.trim();
                    int sp = trimmed.indexOf(' ');
                    if (sp <= 0) continue;
                    String pid = trimmed.substring(0, sp).trim();
                    String cmd = trimmed.substring(sp + 1).trim();
                    if (selfPid.equals(pid) || !cmd.toLowerCase().contains("java")) continue;
                    String prev = byPid.get(pid);
                    if (prev == null || prev.length() < cmd.length()) {
                        byPid.put(pid, cmd);
                    }
                }
            } finally {
                p.waitFor();
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean isPidAlive(String pid) {
        if (pid == null || pid.isEmpty()) {
            return false;
        }
        try {
            return ProcessHandle.of(Long.parseLong(pid.trim()))
                    .map(ProcessHandle::isAlive)
                    .orElse(false);
        } catch (Exception e) {
            return false;
        }
    }

    private static String findMinecraftPid() {
        for (ProcessEntry pe : listCandidateProcesses()) {
            if (pe.isMinecraft) {
                return pe.pid;
            }
        }
        return null;
    }

    private static boolean isMinecraftCommandLine(String cmd) {
        if (cmd == null || cmd.isEmpty()) {
            return false;
        }
        if (cmd.contains("StrataClient") || cmd.contains("KeyAuthManager") || cmd.contains("PaintingZoom")) {
            return false;
        }
        return cmd.contains("net.neoforged.fml.startup.Client")
                || cmd.contains("net.minecraft.client.main.Main")
                || cmd.contains("cpw.mods.bootstraplauncher")
                || cmd.contains("net.fabricmc")
                || (cmd.contains("--gameDir") && cmd.contains("--assetsDir"));
    }
}
