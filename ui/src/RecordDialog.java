import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

// Base class for all Add/Edit dialogs. Handles the layout, Save/Cancel buttons,
// ESC-to-close, and centering. Subclasses implement buildForm(), validateForm(), and save().
public abstract class RecordDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    protected boolean saved = false;
    private final JPanel body;

    protected RecordDialog(Window owner, String title) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(UITheme.WHITE);
        setLayout(new BorderLayout());

        body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UITheme.WHITE);
        body.setBorder(new EmptyBorder(UITheme.GAP_L, UITheme.GAP_L, UITheme.GAP_M, UITheme.GAP_L));
        // buildForm() is NOT called here — the superclass constructor runs before
        // subclass fields are assigned, so DAOs would be null. Subclasses call init().

        getRootPane().registerKeyboardAction(
            e -> dispose(),
            KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void sizeAndCenter() {
        pack();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int maxHeight = (int) (screen.height * 0.85);
        Dimension pref = getSize();
        if (pref.height > maxHeight) {
            setSize(pref.width, maxHeight);
        }
        setMinimumSize(new Dimension(440, Math.min(pref.height, maxHeight)));
        setLocationRelativeTo(getOwner());
    }

    // Call at the end of the subclass constructor, after all fields are initialized.
    protected final void init() {
        buildForm(body);

        JScrollPane scroll = new JScrollPane(body,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        add(buildButtonBar(), BorderLayout.SOUTH);

        sizeAndCenter();
    }

    // Re-measure the dialog if content changes after init (e.g. a label gets a generated ID).
    protected final void repack() {
        sizeAndCenter();
    }

    private JPanel buildButtonBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        bar.setBackground(UITheme.BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
            new EmptyBorder(6, 10, 6, 10)));
        JButton cancel = UITheme.neutralButton("Cancel");
        JButton save   = UITheme.successButton("Save");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> {
            String error = validateForm();
            if (error != null) { UITheme.warn(this, error); return; }
            try {
                save();
                saved = true;
                dispose();
            } catch (java.sql.SQLException ex) {
                UITheme.error(this, "Database error:\n" + ex.getMessage());
            }
        });
        bar.add(cancel);
        bar.add(save);
        return bar;
    }

    protected abstract void buildForm(JPanel body);
    protected abstract String validateForm();
    protected abstract void save() throws java.sql.SQLException;

    public boolean wasSaved() { return saved; }

    protected JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UITheme.F_TITLE);
        l.setForeground(UITheme.HEADER);
        return l;
    }

    protected JPanel section(String label) {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setOpaque(false);
        wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        wrap.add(UITheme.sectionLabel(label));
        return wrap;
    }
}
