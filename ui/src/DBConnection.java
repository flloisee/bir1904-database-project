import java.io.*;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.*;
import java.util.Properties;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Manages the MySQL connection. Reads credentials from db.properties in the
 * project root. If missing, shows a setup dialog on first run and saves the file.
 *
 * Search order for db.properties:
 *   1. Current working directory (Eclipse Run)
 *   2. Directory of the running JAR
 */
public class DBConnection {

    private static final String PROPS_FILE = "db.properties";

    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/bir_1904?useSSL=false&serverTimezone=Asia/Manila&allowPublicKeyRetrieval=true";

    // Cached after the first successful connection attempt.
    private static String cachedUrl;
    private static String cachedUser;
    private static String cachedPass;

    private DBConnection() {}

    /**
     * Returns a live connection. Loads db.properties on first call;
     * shows the setup dialog if the file doesn't exist yet.
     */
    public static Connection getConnection() throws SQLException {
        if (cachedUrl == null) {
            loadOrPromptConfig();
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver not found. " +
                "Add mysql-connector-j-*.jar to the classpath.", e);
        }
        return DriverManager.getConnection(cachedUrl, cachedUser, cachedPass);
    }

    /** Silently close any number of AutoCloseable resources. */
    public static void close(AutoCloseable... resources) {
        for (AutoCloseable r : resources) {
            if (r != null) { try { r.close(); } catch (Exception ignored) {} }
        }
    }

    // -------------------------------------------------------------------------

    /** Appends connect/socket timeouts to a JDBC URL unless it already sets them. */
    private static String withTimeouts(String url) {
        StringBuilder extra = new StringBuilder();
        if (!url.contains("connectTimeout=")) extra.append("connectTimeout=5000");
        if (!url.contains("socketTimeout=")) {
            if (extra.length() > 0) extra.append('&');
            extra.append("socketTimeout=10000");
        }
        if (extra.length() == 0) return url;
        return url + (url.contains("?") ? "&" : "?") + extra;
    }

    private static File resolvePropsFile() {
        // 1. current working directory
        File f = new File(PROPS_FILE);
        if (f.exists()) return f;

        // 2. directory of the running JAR (if launched as a .jar)
        try {
            File jarDir = new File(DBConnection.class
                .getProtectionDomain().getCodeSource().getLocation().toURI())
                .getParentFile();
            File candidate = new File(jarDir, PROPS_FILE);
            if (candidate.exists()) return candidate;
        } catch (Exception ignored) {}

        // 3. Fall back to CWD even if it doesn't exist yet (we'll write it there)
        return new File(PROPS_FILE);
    }

    private static void loadOrPromptConfig() throws SQLException {
        File f = resolvePropsFile();

        if (f.exists()) {
            Properties p = new Properties();
            try (FileInputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (IOException ex) {
                throw new SQLException("Could not read " + f.getAbsolutePath() + ": " + ex.getMessage(), ex);
            }
            cachedUrl  = withTimeouts(p.getProperty("db.url", DEFAULT_URL));
            cachedUser = p.getProperty("db.user",     "root");
            cachedPass = p.getProperty("db.password", "");
        } else {
            // First run — show the setup dialog.
            boolean[] saved = {false};
            try {
                if (SwingUtilities.isEventDispatchThread()) {
                    // Called from the EDT (e.g. login button) — call directly.
                    saved[0] = showSetupDialog(f);
                } else {
                    // Background thread — dispatch to EDT and wait.
                    SwingUtilities.invokeAndWait(() -> saved[0] = showSetupDialog(f));
                }
            } catch (Exception ex) {
                throw new SQLException("Setup dialog failed: " + ex.getMessage(), ex);
            }
            if (!saved[0]) {
                throw new SQLException("Database setup was cancelled.");
            }
        }
    }

    // Shows the first-run DB setup dialog. Writes db.properties on success.
    // Returns true if the connection tested OK and the file was saved.
    private static boolean showSetupDialog(File propsFile) {
        JDialog dlg = new JDialog((Frame) null, "Database Setup - First Run", true);
        dlg.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dlg.getContentPane().setBackground(UITheme.WHITE);
        dlg.setLayout(new BorderLayout());

        // --- Body ---
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(UITheme.WHITE);
        body.setBorder(new EmptyBorder(20, 28, 10, 28));

        JLabel title = new JLabel("Connect to MySQL");
        title.setFont(UITheme.F_TITLE);
        title.setForeground(UITheme.HEADER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Enter your local MySQL details. This is saved to db.properties and won't be asked again.");
        sub.setFont(UITheme.F_SUB);
        sub.setForeground(UITheme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(4, 0, 18, 0));

        body.add(title);
        body.add(sub);

        JPanel grid = new JPanel(new GridLayout(0, 2, 10, 8));
        grid.setOpaque(false);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField fHost   = UITheme.field(128); fHost.setText("localhost");
        JTextField fPort   = UITheme.field(6);   fPort.setText("3306");
        JTextField fDb     = UITheme.field(64);  fDb.setText("bir_1904");
        JTextField fUser   = UITheme.field(64);  fUser.setText("root");
        JPasswordField fPass = new JPasswordField(); UITheme.styleField(fPass);

        grid.add(UITheme.fieldLabel("Host"));         grid.add(fHost);
        grid.add(UITheme.fieldLabel("Port"));         grid.add(fPort);
        grid.add(UITheme.fieldLabel("Database"));     grid.add(fDb);
        grid.add(UITheme.fieldLabel("Username"));     grid.add(fUser);
        grid.add(UITheme.fieldLabel("Password"));     grid.add(fPass);

        grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
        body.add(grid);

        JLabel statusLabel = new JLabel(" ");
        statusLabel.setFont(UITheme.F_SMALL);
        statusLabel.setForeground(UITheme.DANGER);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setBorder(new EmptyBorder(10, 0, 0, 0));
        body.add(statusLabel);

        dlg.add(body, BorderLayout.CENTER);

        // --- Button bar ---
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        bar.setBackground(UITheme.BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, UITheme.BORDER),
            new EmptyBorder(6, 10, 6, 10)));

        JButton cancelBtn = UITheme.neutralButton("Cancel");
        JButton saveBtn   = UITheme.primaryButton("Test & Save");
        boolean[] result  = {false};

        cancelBtn.addActionListener(e -> dlg.dispose());

        saveBtn.addActionListener(e -> {
            String host = fHost.getText().trim();
            String port = fPort.getText().trim();
            String db   = fDb.getText().trim();
            String user = fUser.getText().trim();
            String pass = new String(fPass.getPassword());

            if (host.isEmpty() || port.isEmpty() || db.isEmpty() || user.isEmpty()) {
                statusLabel.setText("Host, port, database, and username are required.");
                return;
            }

            String url = withTimeouts("jdbc:mysql://" + host + ":" + port + "/" + db
                + "?useSSL=false&serverTimezone=Asia/Manila&allowPublicKeyRetrieval=true");

            statusLabel.setForeground(UITheme.MUTED);
            statusLabel.setText("Testing connection…");
            dlg.repaint();

            // Test connection before writing.
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                try (Connection c = DriverManager.getConnection(url, user, pass)) {
                    // Connection works — save the file.
                    Properties p = new Properties();
                    p.setProperty("db.url",      url);
                    p.setProperty("db.user",     user);
                    p.setProperty("db.password", pass);
                    try (FileOutputStream out = new FileOutputStream(propsFile)) {
                        p.store(out, "BIR Form 1904 - database credentials");
                    }
                    try {
                        Files.setPosixFilePermissions(propsFile.toPath(),
                            PosixFilePermissions.fromString("rw-------"));
                    } catch (UnsupportedOperationException ex) {
                        // Non-POSIX filesystem (e.g. Windows) — nothing to set.
                    } catch (IOException ex) {
                        statusLabel.setForeground(UITheme.DANGER);
                        statusLabel.setText("Could not secure db.properties: " + ex.getMessage());
                        return;
                    }
                    cachedUrl  = url;
                    cachedUser = user;
                    cachedPass = pass;
                    result[0]  = true;
                    dlg.dispose();
                }
            } catch (ClassNotFoundException ex) {
                statusLabel.setForeground(UITheme.DANGER);
                statusLabel.setText("JDBC driver not found - check your classpath.");
            } catch (IOException ex) {
                statusLabel.setForeground(UITheme.DANGER);
                statusLabel.setText("Could not write db.properties: " + ex.getMessage());
            } catch (SQLException ex) {
                statusLabel.setForeground(UITheme.DANGER);
                String msg = ex.getMessage();
                if (msg != null && msg.length() > 80) msg = msg.substring(0, 80) + "…";
                statusLabel.setText("Connection failed: " + msg);
            }
        });

        bar.add(cancelBtn);
        bar.add(saveBtn);
        dlg.add(bar, BorderLayout.SOUTH);

        dlg.getRootPane().setDefaultButton(saveBtn);
        dlg.pack();
        dlg.setMinimumSize(new Dimension(480, dlg.getHeight()));
        dlg.setLocationRelativeTo(null);
        dlg.setVisible(true);

        return result[0];
    }
}
