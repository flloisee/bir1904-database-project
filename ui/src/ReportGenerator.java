import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.HashMap;

// Builds a plain-text summary of everything in the database and lets the
// user view it or save it to a file. Hooked up to the "Generate Report"
// button in the sidebar.
public class ReportGenerator {

    public static void showReportDialog(Component owner) {
        String report;
        try {
            report = buildReport();
        } catch (SQLException ex) {
            UITheme.error(owner, "Could not generate report:\n" + ex.getMessage());
            return;
        }

        JTextArea area = new JTextArea(report);
        area.setEditable(false);
        area.setFont(UITheme.F_MONO);
        area.setBackground(UITheme.WHITE);
        area.setBorder(new EmptyBorder(14, 16, 14, 16));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(620, 520));
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));

        JButton saveBtn = UITheme.successButton("Save to File...");
        saveBtn.addActionListener(e -> saveToFile(owner, report));

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.add(scroll, BorderLayout.CENTER);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnRow.add(saveBtn);
        panel.add(btnRow, BorderLayout.SOUTH);

        JOptionPane.showMessageDialog(owner, panel, "Registration System Report", JOptionPane.PLAIN_MESSAGE);
    }

    private static void saveToFile(Component owner, String report) {
        JFileChooser chooser = new JFileChooser();
        String defaultName = "bir1904_report_" +
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
        chooser.setSelectedFile(new File(defaultName));
        int result = chooser.showSaveDialog(owner);
        if (result != JFileChooser.APPROVE_OPTION) return;

        try {
            Files.writeString(chooser.getSelectedFile().toPath(), report);
            UITheme.info(owner, "Report saved to:\n" + chooser.getSelectedFile().getAbsolutePath());
        } catch (IOException ex) {
            UITheme.error(owner, "Could not save the report:\n" + ex.getMessage());
        }
    }

    private static String buildReport() throws SQLException {
        List<RegistrationDetails> registrations = new RegistrationDAO().findAll();
        List<AgentInformation> agents = new AgentDAO().findAll();
        List<TaxpayerInformation> taxpayers = new TaxpayerDAO().findAll();
        List<IdInformation> ids = new IdInformationDAO().findAll();
        List<SpouseInformation> spouses = new SpouseDAO().findAll();

        Map<String, Integer> byTaxpayerType = new TreeMap<>();
        long withAgent = registrations.stream().filter(r -> r.getAgentTin() != null).count();
        for (RegistrationDetails r : registrations) {
            byTaxpayerType.merge(r.getTaxpayerType(), 1, Integer::sum);
        }

        Map<String, Integer> byNameCategory = new TreeMap<>();
        for (TaxpayerInformation t : taxpayers) {
            byNameCategory.merge(t.getNameCategory(), 1, Integer::sum);
        }

        Map<String, Long> idsPerRegistration = new HashMap<>();
        for (IdInformation id : ids) {
            idsPerRegistration.merge(id.getRegistrationId(), 1L, Long::sum);
        }
        double avgIdsPerReg = registrations.isEmpty() ? 0
            : ids.size() / (double) registrations.size();

        StringBuilder sb = new StringBuilder();
        sb.append("BIR FORM 1904 - REGISTRATION SYSTEM REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");
        sb.append("=".repeat(56)).append("\n\n");

        sb.append("RECORD COUNTS\n");
        sb.append(String.format("  %-25s %d%n", "Registrations", registrations.size()));
        sb.append(String.format("  %-25s %d%n", "Agents", agents.size()));
        sb.append(String.format("  %-25s %d%n", "Taxpayers", taxpayers.size()));
        sb.append(String.format("  %-25s %d%n", "ID Documents", ids.size()));
        sb.append(String.format("  %-25s %d%n", "Spouse Records", spouses.size()));
        sb.append("\n");

        sb.append("REGISTRATIONS BY TAXPAYER TYPE\n");
        for (var entry : byTaxpayerType.entrySet()) {
            sb.append(String.format("  %-25s %d%n", entry.getKey(), entry.getValue()));
        }
        sb.append("\n");

        sb.append("TAXPAYERS BY NAME CATEGORY\n");
        for (var entry : byNameCategory.entrySet()) {
            sb.append(String.format("  %-25s %d%n", entry.getKey(), entry.getValue()));
        }
        sb.append("\n");

        sb.append("RELATIONSHIP COVERAGE\n");
        sb.append(String.format("  Registrations with an agent:   %d of %d%n", withAgent, registrations.size()));
        sb.append(String.format("  Registrations with a spouse:   %d of %d%n", spouses.size(), registrations.size()));
        sb.append(String.format("  Average ID documents per reg.: %.2f%n", avgIdsPerReg));
        sb.append("\n");

        long withoutId = registrations.stream()
            .filter(r -> !idsPerRegistration.containsKey(r.getRegistrationId()))
            .count();
        if (withoutId > 0) {
            sb.append("WARNINGS\n");
            sb.append(String.format("  %d registration(s) have no ID document on file.%n", withoutId));
            sb.append("\n");
        }

        sb.append("=".repeat(56)).append("\n");
        sb.append("End of report.\n");
        return sb.toString();
    }
}
