import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;

// Central theme: colors, fonts, spacing, and shared widget builders.
public final class UITheme {

    private UITheme() {}

    // --- Color palette: white base, yellow highlights, blue accents ---
    public static final Color BG          = new Color(0xFFFFFF);   // white
    public static final Color SIDEBAR     = new Color(0x1B3A6B);   // dark navy blue
    public static final Color SIDEBAR_HOV = new Color(0x254A82);
    public static final Color SIDEBAR_SEL = new Color(0x2E5BB8);
    public static final Color HEADER      = new Color(0x1B3A6B);   // matches sidebar
    public static final Color ACCENT      = new Color(0x1E4DB7);   // primary blue
    public static final Color ACCENT_LT   = new Color(0xDDE8FF);   // light blue selection
    public static final Color WHITE       = Color.WHITE;
    public static final Color BORDER      = new Color(0xD0D7E3);   // light blue-gray border
    public static final Color TEXT        = new Color(0x1A1A2E);   // near-black
    public static final Color MUTED       = new Color(0x5A6A84);   // muted blue-gray
    public static final Color SUCCESS     = new Color(0x1648A0);   // blue (save/confirm)
    public static final Color DANGER      = new Color(0xC0392B);   // red, used sparingly
    public static final Color WARNING     = new Color(0xB8860B);   // amber
    public static final Color DISABLED    = new Color(0xF0F2F5);
    public static final Color ERR_BG      = new Color(0xFDE8E8);
    public static final Color ROW_ALT     = new Color(0xF5F7FF);   // very light blue stripe
    public static final Color GOLD        = new Color(0xFFC300);   // yellow accent

    // Try Arial first, then Calibri, then system default.
    private static final String[] FONT_STACK = {"Arial", "Calibri", "Segoe UI", "Dialog"};

    private static String resolveFont() {
        java.util.Set<String> available = new java.util.HashSet<>(
            java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames()));
        for (String f : FONT_STACK) {
            if (available.contains(f)) return f;
        }
        return Font.DIALOG;
    }

    public static final String FACE = resolveFont();

    public static final Font F_LABEL = new Font(FACE, Font.PLAIN,  14);
    public static final Font F_INPUT = new Font(FACE, Font.PLAIN,  15);
    public static final Font F_TITLE = new Font(FACE, Font.BOLD,   19);
    public static final Font F_SUB   = new Font(FACE, Font.PLAIN,  14);
    public static final Font F_SMALL = new Font(FACE, Font.PLAIN,  13);
    public static final Font F_BTN   = new Font(FACE, Font.BOLD,   14);
    public static final Font F_NAV   = new Font(FACE, Font.PLAIN,  15);
    public static final Font F_MONO  = new Font("Courier New", Font.PLAIN, 15);

    public static final int PAD   = 16;
    public static final int GAP_S = 6;
    public static final int GAP_M = 10;
    public static final int GAP_L = 18;

    // Flat rounded button, slightly darker on hover.
    public static JButton button(String text, Color bg, Color fg) {
        JButton b = new JButton(text) {
            private static final long serialVersionUID = 1L;
            private boolean hover = false;
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                    RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = !isEnabled() ? DISABLED : (hover ? bg.darker() : bg);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.dispose();
                super.paintComponent(g);
            }
            { addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
            }); }
        };
        b.setFont(F_BTN);
        b.setForeground(fg);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(7, 16, 7, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton primaryButton(String text)   { return button(text, ACCENT,   WHITE); }
    public static JButton successButton(String text)   { return button(text, SUCCESS,  WHITE); }
    public static JButton dangerButton(String text)    { return button(text, DANGER,   WHITE); }
    public static JButton neutralButton(String text)   { return button(text, MUTED,    WHITE); }
    public static JButton secondaryButton(String text) { return button(text, new Color(0xB8860B), WHITE); }

    // Text field with a max-length cap. A document filter enforces it for typing,
    // pasting and setText alike; Ctrl+V still works, it just gets truncated.
    public static JTextField field(int maxLen) {
        JTextField f = new JTextField();
        ((AbstractDocument) f.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                String cut = truncate(fb.getDocument().getLength(), 0, text);
                if (cut != null && !cut.isEmpty()) super.insertString(fb, offset, cut, attrs);
            }
            @Override public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                super.replace(fb, offset, length,
                    truncate(fb.getDocument().getLength(), length, text), attrs);
            }
            private String truncate(int docLen, int removed, String text) {
                if (text == null) return null;
                int room = Math.max(maxLen - (docLen - removed), 0);
                return text.length() <= room ? text : text.substring(0, room);
            }
        });
        styleField(f);
        return f;
    }

    public static void styleField(JTextField f) {
        f.setFont(F_INPUT);
        f.setBackground(WHITE);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(6, 9, 6, 9)));
        // Highlight border on focus
        f.addFocusListener(new FocusAdapter() {
            private final Border normal = f.getBorder();
            private final Border focus  = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT, 1),
                new EmptyBorder(6, 9, 6, 9));
            @Override public void focusGained(FocusEvent e) { f.setBorder(focus); }
            @Override public void focusLost(FocusEvent e)   { f.setBorder(normal); }
        });
    }

    @SafeVarargs
    public static <T> JComboBox<T> combo(T... items) {
        JComboBox<T> cb = new JComboBox<>(items);
        cb.setFont(F_INPUT);
        cb.setBackground(WHITE);
        cb.setForeground(TEXT);
        cb.setBorder(BorderFactory.createLineBorder(BORDER));
        return cb;
    }

    public static JTextField searchField() {
        JTextField f = new JTextField();
        styleField(f);
        f.setToolTipText("Type to filter rows…");
        f.setPreferredSize(new Dimension(260, 32));
        return f;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_LABEL);
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel sectionLabel(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(new Font(FACE, Font.BOLD, 12));
        l.setForeground(ACCENT);
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
            new EmptyBorder(10, 0, 5, 0)));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static void styleTable(JTable t) {
        t.setFont(F_INPUT);
        t.setRowHeight(32);
        t.setBackground(WHITE);
        t.setForeground(TEXT);
        JTableHeader header = t.getTableHeader();
        header.setFont(new Font(FACE, Font.BOLD, 14));
        header.setBackground(HEADER);
        header.setForeground(Color.WHITE);
        header.setReorderingAllowed(false);
        header.setOpaque(true);
        // Custom renderer keeps header colors consistent across all L&Fs
        header.setDefaultRenderer(new HeaderCellRenderer());
        t.setGridColor(BORDER);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(ACCENT_LT);
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, sel, foc, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!sel) setBackground(row % 2 == 0 ? WHITE : ROW_ALT);
                setForeground(TEXT);
                return this;
            }
        });
    }

    private static class HeaderCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        HeaderCellRenderer() {
            setHorizontalAlignment(LEFT);
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(HEADER);
            setForeground(Color.WHITE);
            setFont(new Font(FACE, Font.BOLD, 14));
            setBorder(new EmptyBorder(8, 10, 8, 10));
            String text = value == null ? "" : value.toString();
            javax.swing.RowSorter<?> sorter = table.getRowSorter();
            if (sorter != null) {
                int modelColumn = table.convertColumnIndexToModel(column);
                for (javax.swing.RowSorter.SortKey key : sorter.getSortKeys()) {
                    if (key.getColumn() == modelColumn) {
                        text += key.getSortOrder() == javax.swing.SortOrder.ASCENDING
                            ? "  \u25B2" : "  \u25BC";
                        break;
                    }
                }
            }
            setText(text);
            return this;
        }
    }

    public static JPanel formGrid() {
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 8));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    public static void formRow(JPanel grid, String label, JComponent field) {
        JLabel l = fieldLabel(label);
        if (field instanceof JTextField tf) styleField(tf);
        if (field instanceof JComboBox<?> cb) cb.setBorder(BorderFactory.createLineBorder(BORDER));
        grid.add(l);
        grid.add(field);
    }

    public static Component vgap(int h) { return Box.createRigidArea(new Dimension(0, h)); }

    public static JPanel paddedPanel(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(PAD, PAD, PAD, PAD));
        return p;
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Validation", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirmDelete(Component parent, String what) {
        int c = JOptionPane.showConfirmDialog(parent,
            "Delete " + what + "?\nThis action cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return c == JOptionPane.YES_OPTION;
    }
}
