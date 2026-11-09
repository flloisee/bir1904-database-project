import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;

// Login dialog shown before the main window. Checks credentials against the
// users table. Allows 3 attempts before closing the app.
public class LoginDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private static final int MAX_ATTEMPTS = 3;

    private final UserDAO userDAO = new UserDAO();
    private final JTextField userField;
    private final JPasswordField passField;
    private final JLabel statusLabel;
    private int attemptsLeft = MAX_ATTEMPTS;
    private boolean loggedIn = false;

    private LoginDialog() {
        super((Frame) null, "Log In - BIR Form 1904", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(UITheme.WHITE);
        setLayout(new BorderLayout());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UITheme.WHITE);
        body.setBorder(new EmptyBorder(28, 32, 20, 32));

        JLabel title = new JLabel("BIR Form 1904");
        title.setFont(UITheme.F_TITLE);
        title.setForeground(UITheme.HEADER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Registration Information System");
        sub.setFont(UITheme.F_SUB);
        sub.setForeground(UITheme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(2, 0, 20, 0));

        body.add(title);
        body.add(sub);

        JPanel grid = UITheme.formGrid();
        userField = UITheme.field(30);
        passField = new JPasswordField();
        UITheme.styleField(passField);
        UITheme.formRow(grid, "Username", userField);
        UITheme.formRow(grid, "Password", passField);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
        body.add(grid);

        statusLabel = new JLabel(" ");
        statusLabel.setFont(UITheme.F_SMALL);
        statusLabel.setForeground(UITheme.DANGER);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setBorder(new EmptyBorder(10, 0, 0, 0));
        body.add(statusLabel);

        add(body, BorderLayout.CENTER);
        add(buildButtonBar(), BorderLayout.SOUTH);

        getRootPane().registerKeyboardAction(
            e -> attemptLogin(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setMinimumSize(new Dimension(380, getHeight()));
        setLocationRelativeTo(null);
    }

    private JPanel buildButtonBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        bar.setBackground(UITheme.BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
            new EmptyBorder(6, 10, 6, 10)));
        JButton exit  = UITheme.neutralButton("Exit");
        JButton login = UITheme.primaryButton("Log In");
        exit.addActionListener(e -> {
            loggedIn = false;
            dispose();
        });
        login.addActionListener(e -> attemptLogin());
        bar.add(exit);
        bar.add(login);
        return bar;
    }

    private void attemptLogin() {
        String username = userField.getText().trim();
        String password = new String(passField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Enter both a username and a password.");
            return;
        }

        User user;
        try {
            user = userDAO.findByCredentials(username, password);
        } catch (SQLException ex) {
            statusLabel.setText("Could not reach the database: " + ex.getMessage());
            return;
        }

        if (user != null) {
            loggedIn = true;
            dispose();
            return;
        }

        attemptsLeft--;
        if (attemptsLeft <= 0) {
            JOptionPane.showMessageDialog(this,
                "Too many failed login attempts. The application will now close.",
                "Access Denied", JOptionPane.ERROR_MESSAGE);
            loggedIn = false;
            dispose();
            return;
        }

        statusLabel.setText("Invalid username or password - " + attemptsLeft + " attempt(s) left.");
        passField.setText("");
        passField.requestFocusInWindow();
    }

    // Blocks until dialog closes. Returns true only if login succeeded.
    public static boolean authenticate() {
        LoginDialog dlg = new LoginDialog();
        dlg.setVisible(true);
        return dlg.loggedIn;
    }
}
