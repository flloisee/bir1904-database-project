import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class SpousePanel extends TablePanelBase {
    private static final long serialVersionUID = 1L;

    private final SpouseDAO spouseDAO = new SpouseDAO();
    private final RegistrationDAO regDAO = new RegistrationDAO();
    private List<SpouseInformation> rows;

    public SpousePanel() {
        super("Spouse Information",
              "Spouse details for married taxpayers. Each registration has at most one.",
              new String[]{"Spouse ID", "Name", "Employment", "Spouse TIN", "Employer Name", "Registration ID"});
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = spouseDAO.findAll();
            model.setRowCount(0);
            for (SpouseInformation s : rows) {
                model.addRow(new Object[]{
                    s.getSpouseId(), s.getSpouseName(), s.getSpouseEmployment(),
                    nvl(s.getSpouseTin()).isEmpty() ? "—" : s.getSpouseTin(),
                    nvl(s.getSpouseEmployerName()).isEmpty() ? "—" : s.getSpouseEmployerName(),
                    s.getRegistrationId()
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            handleSQLException(ex, "Load");
        }
    }

    @Override
    protected void onAdd() {
        SpouseDialog dlg = new SpouseDialog(SwingUtilities.getWindowAncestor(this), null, spouseDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onEdit(int modelRow) {
        SpouseInformation s = rows.get(modelRow);
        SpouseDialog dlg = new SpouseDialog(SwingUtilities.getWindowAncestor(this), s, spouseDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onDelete(int modelRow) {
        SpouseInformation s = rows.get(modelRow);
        if (!UITheme.confirmDelete(this, "spouse record '" + s.getSpouseName() + "' (" + s.getSpouseId() + ")"))
            return;
        try {
            spouseDAO.deleteBySpouseId(s.getSpouseId());
            reload();
            UITheme.info(this, "Spouse record deleted.");
        } catch (SQLException ex) {
            handleSQLException(ex, "Delete");
        }
    }

    // Add / Edit dialog
    private static class SpouseDialog extends RecordDialog {
        private static final long serialVersionUID = 1L;

        private final SpouseInformation existing; // null = Add mode
        private final SpouseDAO spouseDAO;
        private final RegistrationDAO regDAO;

        private JLabel spouseIdLabel;
        private JTextField fName, fTin, fEmployerName, fEmployerTin;
        private JComboBox<String> cbEmployment;
        private JComboBox<String> cbRegistration;

        SpouseDialog(Window owner, SpouseInformation existing, SpouseDAO spouseDAO, RegistrationDAO regDAO) {
            super(owner, existing == null ? "Add Spouse Record" : "Edit Spouse Record - " + existing.getSpouseId());
            this.existing = existing;
            this.spouseDAO = spouseDAO;
            this.regDAO = regDAO;
            init();
            populate();
            repack();
        }

        @Override
        protected void buildForm(JPanel body) {
            body.add(heading(existing == null ? "New Spouse Record" : "Edit Spouse Record"));
            body.add(UITheme.vgap(UITheme.GAP_M));

            JPanel grid = UITheme.formGrid();
            spouseIdLabel = new JLabel();
            spouseIdLabel.setFont(UITheme.F_MONO);
            spouseIdLabel.setForeground(UITheme.MUTED);

            fName         = UITheme.field(70);
            cbEmployment  = UITheme.combo("Unemployed", "Employed-Locally", "Employed-Abroad", "Engaged in Business");
            fTin          = UITheme.field(15);
            fEmployerName = UITheme.field(70);
            fEmployerTin  = UITheme.field(15);

            cbRegistration = new JComboBox<>();
            try {
                List<RegistrationDetails> regs = regDAO.findAll();
                if (existing == null) {
                    // Add mode: only offer registrations that don't already have a spouse record.
                    for (RegistrationDetails r : regs) {
                        if (spouseDAO.findByRegistrationId(r.getRegistrationId()) == null)
                            cbRegistration.addItem(r.getRegistrationId());
                    }
                    if (cbRegistration.getItemCount() == 0)
                        UITheme.warn(this, "Every registration already has a spouse record.\nCreate a new registration first.");
                } else {
                    for (RegistrationDetails r : regs) cbRegistration.addItem(r.getRegistrationId());
                }
            } catch (SQLException ex) {
                UITheme.error(this, "Could not load registration list:\n" + ex.getMessage());
            }
            cbRegistration.setFont(UITheme.F_INPUT);
            cbRegistration.setBackground(UITheme.WHITE);
            // Per schema: one spouse per registration. Locked when editing since the
            // FK identifies which registration this spouse record already belongs to.
            if (existing != null) cbRegistration.setEnabled(false);

            UITheme.formRow(grid, "Spouse ID", spouseIdLabel);
            UITheme.formRow(grid, "Spouse Name *", fName);
            UITheme.formRow(grid, "Employment Status *", cbEmployment);
            UITheme.formRow(grid, "Spouse TIN", fTin);
            UITheme.formRow(grid, "Employer Name", fEmployerName);
            UITheme.formRow(grid, "Employer TIN", fEmployerTin);
            UITheme.formRow(grid, "Registration ID *", cbRegistration);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
            body.add(grid);

            JLabel hint = new JLabel("Spouse ID is assigned automatically. Each registration may have at most one spouse record.");
            hint.setFont(UITheme.F_SMALL);
            hint.setForeground(UITheme.MUTED);
            hint.setBorder(new javax.swing.border.EmptyBorder(10, 0, 0, 0));
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(hint);
        }

        private void populate() {
            if (existing == null) {
                try {
                    spouseIdLabel.setText(spouseDAO.nextSpouseId() + "  (assigned on save)");
                } catch (SQLException ex) {
                    spouseIdLabel.setText("(assigned automatically on save)");
                }
                return;
            }
            spouseIdLabel.setText(existing.getSpouseId() + "  (cannot be changed)");
            fName.setText(existing.getSpouseName());
            cbEmployment.setSelectedItem(existing.getSpouseEmployment());
            fTin.setText(nvl(existing.getSpouseTin()));
            fEmployerName.setText(nvl(existing.getSpouseEmployerName()));
            fEmployerTin.setText(nvl(existing.getSpouseEmployerTin()));
            cbRegistration.setSelectedItem(existing.getRegistrationId());
        }

        @Override
        protected String validateForm() {
            if (fName.getText().trim().isEmpty()) return "Spouse Name is required.";
            if (cbEmployment.getSelectedItem() == null) return "Employment Status is required.";
            if (cbRegistration.getSelectedItem() == null) return "Registration ID is required.";
            return null;
        }

        @Override
        protected void save() throws SQLException {
            if (existing == null) {
                String regId = (String) cbRegistration.getSelectedItem();
                if (spouseDAO.findByRegistrationId(regId) != null)
                    throw new SQLException("Registration '" + regId + "' already has a spouse record.");
                SpouseInformation s = new SpouseInformation(
                    spouseDAO.nextSpouseId(),
                    (String) cbEmployment.getSelectedItem(),
                    fName.getText().trim(),
                    nullableText(fTin),
                    nullableText(fEmployerName),
                    nullableText(fEmployerTin),
                    regId);
                spouseDAO.insert(s);
            } else {
                existing.setSpouseEmployment((String) cbEmployment.getSelectedItem());
                existing.setSpouseName(fName.getText().trim());
                existing.setSpouseTin(nullableText(fTin));
                existing.setSpouseEmployerName(nullableText(fEmployerName));
                existing.setSpouseEmployerTin(nullableText(fEmployerTin));
                spouseDAO.update(existing);
            }
        }
    }
}
