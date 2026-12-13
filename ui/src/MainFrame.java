import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
//import java.awt.event.*;

// Main window: header bar, sidebar navigation, and CardLayout content area.
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final String[][] NAV_ITEMS = {
        {"NEW_FORM",     "+ New Form"},
        {"REGISTRATION", "Registration Details"},
        {"AGENT",        "Agent Information"},
        {"TAXPAYER",     "Taxpayer Information"},
        {"ID",           "ID Documents"},
        {"SPOUSE",       "Spouse Information"},
    };

    private CardLayout contentCards;
    private JPanel contentPanel;
    private JList<String> navList;

    private static User currentUser;

    public static User currentUser() { return currentUser; }

    private final java.util.Map<String, JPanel> panelCache = new java.util.HashMap<>();

    public static void main(String[] args) {
        User user = LoginDialog.authenticate();
        if (user == null) {
            System.exit(0);
        }
        currentUser = user;

        try (var c = DBConnection.getConnection()) {
            System.out.println("DB connected: " + c.getMetaData().getURL());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null,
                "Cannot connect to MySQL.\n\n" +
                "Ensure:\n" +
                "  \u2022 MySQL is running on the host and port you configured\n" +
                "  \u2022 Database 'bir_1904' exists (run database/schema.sql first)\n" +
                "  \u2022 Your credentials in db.properties are correct\n\n" +
                "To re-enter your credentials, delete db.properties and restart.\n\n" +
                "Error: " + ex.getMessage(),
                "Connection Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            applyLookAndFeel();
            new MainFrame();
        });
    }

    private static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to default L&F if system one fails
        }
    }

    public MainFrame() {
        setTitle("BIR Form 1904 - Registration Information System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1360, 860);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(UITheme.BG);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(UITheme.BG);
        body.add(buildSidebar(), BorderLayout.WEST);
        body.add(buildContentArea(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        navList.setSelectedIndex(0);

        setVisible(true);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UITheme.HEADER);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 3, 0, UITheme.GOLD),
            new EmptyBorder(14, 20, 13, 20)));

        JLabel title = new JLabel("BIR Form 1904 - Registration Information System");
        title.setFont(new Font(UITheme.FACE, Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("For one-time taxpayers");
        subtitle.setFont(UITheme.F_SMALL);
        subtitle.setForeground(new Color(0xFFC300));

        p.add(title, BorderLayout.WEST);
        p.add(subtitle, BorderLayout.EAST);
        return p;
    }

    private JPanel buildSidebar() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UITheme.SIDEBAR);
        wrap.setPreferredSize(new Dimension(230, 0));
        wrap.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0x112B55)));

        JLabel heading = new JLabel("  MAIN MENU");
        heading.setFont(new Font(UITheme.FACE, Font.BOLD, 13));
        heading.setForeground(new Color(0xA8C0E8));
        heading.setBorder(new EmptyBorder(16, 6, 10, 6));
        wrap.add(heading, BorderLayout.NORTH);

        String[] labels = new String[NAV_ITEMS.length];
        for (int i = 0; i < NAV_ITEMS.length; i++) labels[i] = NAV_ITEMS[i][1];

        navList = new JList<>(labels);
        navList.setBackground(UITheme.SIDEBAR);
        navList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        navList.setFixedCellHeight(46);
        navList.setBorder(new EmptyBorder(4, 0, 4, 0));
        navList.setFont(UITheme.F_NAV);
        navList.setCellRenderer(new SidebarCellRenderer());
        navList.setSelectionBackground(UITheme.SIDEBAR_SEL);
        navList.setSelectionForeground(Color.WHITE);

        navList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int idx = navList.getSelectedIndex();
            if (idx < 0) return;
            showCard(NAV_ITEMS[idx][0]);
        });

        JScrollPane sp = new JScrollPane(navList);
        sp.setBorder(null);
        sp.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        sp.getViewport().setBackground(UITheme.SIDEBAR);
        wrap.add(sp, BorderLayout.CENTER);

        JButton reportBtn = UITheme.button("Generate Report", new Color(0x1E4DB7), Color.WHITE);
        reportBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        reportBtn.addActionListener(e -> ReportGenerator.showReportDialog(this));
        JPanel reportWrap = new JPanel(new BorderLayout());
        reportWrap.setOpaque(false);
        reportWrap.setBorder(new EmptyBorder(10, 14, 10, 14));
        reportWrap.add(reportBtn, BorderLayout.CENTER);
        wrap.add(reportWrap, BorderLayout.AFTER_LAST_LINE);

        JLabel footer = new JLabel("<html><div style='width:190px;'>Bureau of Internal Revenue</div></html>");
        footer.setFont(UITheme.F_SMALL);
        footer.setForeground(UITheme.MUTED);
        footer.setBorder(new EmptyBorder(10, 16, 14, 10));
        wrap.add(footer, BorderLayout.SOUTH);

        return wrap;
    }

    private static class SidebarCellRenderer extends JLabel implements ListCellRenderer<String> {
        private static final long serialVersionUID = 1L;

        SidebarCellRenderer() {
            setOpaque(true);
            setFont(UITheme.F_NAV);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value,
                                                        int index, boolean isSelected, boolean hasFocus) {
            setText("  " + value);
            setPreferredSize(new Dimension(list.getWidth(), 46));
            Border divider = (index == 0)
                ? BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x2E5099))
                : null;
            if (isSelected) {
                setBackground(UITheme.SIDEBAR_SEL);
                setForeground(Color.WHITE);
                Border accent = BorderFactory.createMatteBorder(0, 4, 0, 0, UITheme.GOLD);
                setBorder(divider != null
                    ? BorderFactory.createCompoundBorder(divider, BorderFactory.createCompoundBorder(accent, new EmptyBorder(0, 12, 0, 0)))
                    : BorderFactory.createCompoundBorder(accent, new EmptyBorder(0, 12, 0, 0)));
            } else {
                setBackground(UITheme.SIDEBAR);
                setForeground(index == 0 ? Color.WHITE : new Color(0xC8D8F0));
                setFont(index == 0 ? UITheme.F_NAV.deriveFont(Font.BOLD) : UITheme.F_NAV);
                setBorder(divider != null
                    ? BorderFactory.createCompoundBorder(divider, new EmptyBorder(0, 16, 0, 0))
                    : new EmptyBorder(0, 16, 0, 0));
            }
            return this;
        }
    }

    private JPanel buildContentArea() {
        contentCards = new CardLayout();
        contentPanel = new JPanel(contentCards);
        contentPanel.setBackground(UITheme.BG);
        return contentPanel;
    }

    private void showCard(String key) {
        JPanel panel = panelCache.get(key);
        if (panel == null) {
            panel = createPanel(key);
            panelCache.put(key, panel);
            contentPanel.add(panel, key);
        } else if (panel instanceof TablePanelBase tableable) {
            tableable.reload();
        } else if (panel instanceof NewFormPanel form) {
            form.onShown();
        }
        contentCards.show(contentPanel, key);
    }

    private JPanel createPanel(String key) {
        return switch (key) {
            case "NEW_FORM"     -> new NewFormPanel();
            case "REGISTRATION" -> new RegistrationPanel();
            case "AGENT"        -> new AgentPanel();
            case "TAXPAYER"     -> new TaxpayerPanel();
            case "ID"           -> new IdPanel();
            case "SPOUSE"       -> new SpousePanel();
            default -> throw new IllegalArgumentException("Unknown nav key: " + key);
        };
    }
}
