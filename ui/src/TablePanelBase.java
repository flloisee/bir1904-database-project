import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.SQLException;

// Base class for the five table tabs. Provides the search box, sortable JTable,
// CRUD toolbar, and status bar. Subclasses supply column names and implement reload/onAdd/onEdit/onDelete.
public abstract class TablePanelBase extends JPanel {
    private static final long serialVersionUID = 1L;

    protected DefaultTableModel model;
    protected JTable table;
    protected TableRowSorter<DefaultTableModel> sorter;
    protected JTextField searchField;
    protected JLabel statusLabel;

    private final String titleText;
    private final String subtitleText;

    protected TablePanelBase(String titleText, String subtitleText, String[] columns) {
        this.titleText = titleText;
        this.subtitleText = subtitleText;
        setLayout(new BorderLayout(0, UITheme.GAP_M));
        setBackground(UITheme.BG);
        setBorder(new EmptyBorder(UITheme.PAD, UITheme.PAD, UITheme.PAD, UITheme.PAD));

        add(buildHeading(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, UITheme.GAP_M));
        center.setOpaque(false);
        center.add(buildToolbar(), BorderLayout.NORTH);
        center.add(buildTable(columns), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildHeading() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, UITheme.GAP_M, 0));

        JLabel title = new JLabel(titleText);
        title.setFont(UITheme.F_TITLE);
        title.setForeground(UITheme.HEADER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel(subtitleText);
        sub.setFont(UITheme.F_SUB);
        sub.setForeground(UITheme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(2, 0, 0, 0));

        p.add(title);
        p.add(sub);
        return p;
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout(UITheme.GAP_M, 0));
        bar.setOpaque(false);

        searchField = UITheme.searchField();
        JPanel searchWrap = new JPanel(new BorderLayout());
        searchWrap.setOpaque(false);
        JLabel searchIcon = new JLabel("Search:");
        searchIcon.setFont(UITheme.F_LABEL);
        searchIcon.setForeground(UITheme.MUTED);
        searchIcon.setBorder(new EmptyBorder(0, 0, 0, 8));
        searchWrap.add(searchIcon, BorderLayout.WEST);
        searchWrap.add(searchField, BorderLayout.CENTER);
        bar.add(searchWrap, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton bAdd = UITheme.primaryButton("+ Add");
        JButton bEdit = UITheme.secondaryButton("Edit");
        JButton bDelete = UITheme.dangerButton("Delete");
        JButton bRefresh = UITheme.neutralButton("Refresh");
        buttons.add(bAdd);
        buttons.add(bEdit);
        buttons.add(bDelete);
        buttons.add(bRefresh);
        bar.add(buttons, BorderLayout.EAST);

        bAdd.addActionListener(e -> onAdd());
        bEdit.addActionListener(e -> {
            int row = selectedModelRow();
            if (row < 0) { UITheme.warn(this, "Select a row to edit."); return; }
            onEdit(row);
        });
        bDelete.addActionListener(e -> {
            if (!isAdmin()) {
                UITheme.warn(this, "Only an administrator can delete records.");
                return;
            }
            int row = selectedModelRow();
            if (row < 0) { UITheme.warn(this, "Select a row to delete."); return; }
            onDelete(row);
        });
        bRefresh.addActionListener(e -> reload());

        return bar;
    }

    private JScrollPane buildTable(String[] columns) {
        model = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        UITheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e)  { applyFilter(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e)  { applyFilter(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilter(); }
        });

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = selectedModelRow();
                    if (row >= 0) onEdit(row);
                }
            }
        });

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        return sp;
    }

    private void applyFilter() {
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            try {
                sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text)));
            } catch (Exception ex) {
                sorter.setRowFilter(null);
            }
        }
        updateStatus();
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(UITheme.GAP_S, 2, 0, 2));
        statusLabel = new JLabel(" ");
        statusLabel.setFont(UITheme.F_SMALL);
        statusLabel.setForeground(UITheme.MUTED);
        p.add(statusLabel, BorderLayout.WEST);
        return p;
    }

    protected void updateStatus() {
        int total = model.getRowCount();
        int shown = table.getRowCount();
        if (shown == 0 && total > 0) {
            statusLabel.setText("  No matching records found.");
            statusLabel.setForeground(UITheme.DANGER);
        } else {
            statusLabel.setForeground(UITheme.MUTED);
            statusLabel.setText(shown == total
                ? "  " + total + " record(s)"
                : "  Showing " + shown + " of " + total + " record(s)");
        }
    }

    protected int selectedModelRow() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return -1;
        return table.convertRowIndexToModel(viewRow);
    }

    public abstract void reload();
    protected abstract void onAdd();
    protected abstract void onEdit(int modelRow);
    protected abstract void onDelete(int modelRow);

    protected static String nvl(String s) { return s == null ? "" : s; }

    protected static boolean isAdmin() {
        User user = MainFrame.currentUser();
        return user != null && user.isAdmin();
    }

    protected static String nullableText(JTextField f) {
        String s = f.getText().trim();
        return s.isEmpty() ? null : s;
    }

    protected void handleSQLException(SQLException ex, String action) {
        UITheme.error(this, action + " failed:\n" + ex.getMessage());
    }
}
