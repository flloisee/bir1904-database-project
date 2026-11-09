import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class IdPanel extends TablePanelBase {
    private static final long serialVersionUID = 1L;

    private final IdInformationDAO idDAO = new IdInformationDAO();
    private final RegistrationDAO regDAO = new RegistrationDAO();
    private List<IdInformation> rows;

    public IdPanel() {
        super("ID Documents",
              "Government-issued IDs submitted to support each registration.",
              new String[]{"ID Number", "Type", "Effective Date", "Expiry Date", "Registration ID"});
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = idDAO.findAll();
            model.setRowCount(0);
            for (IdInformation id : rows) {
                model.addRow(new Object[]{
                    id.getIdNumber(), id.getIdType(),
                    id.getIdEffective() != null ? id.getIdEffective().toString() : "",
                    id.getIdExpiry() != null ? id.getIdExpiry().toString() : "—",
                    id.getRegistrationId()
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            handleSQLException(ex, "Load");
        }
    }

    @Override
    protected void onAdd() {
        IdDialog dlg = new IdDialog(SwingUtilities.getWindowAncestor(this), null, idDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onEdit(int modelRow) {
        IdInformation id = rows.get(modelRow);
        IdDialog dlg = new IdDialog(SwingUtilities.getWindowAncestor(this), id, idDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onDelete(int modelRow) {
        IdInformation id = rows.get(modelRow);
        if (!UITheme.confirmDelete(this, "ID document '" + id.getIdNumber() + "' (" + id.getIdType() + ")"))
            return;
        try {
            idDAO.delete(id.getIdNumber());
            reload();
            UITheme.info(this, "ID document deleted.");
        } catch (SQLException ex) {
            handleSQLException(ex, "Delete");
        }
    }

    // Add / Edit dialog
    private static class IdDialog extends RecordDialog {
        private static final long serialVersionUID = 1L;

        private final IdInformation existing; // null = Add mode
        private final IdInformationDAO idDAO;
        private final RegistrationDAO regDAO;

        private JTextField fIdNum, fIdType, fIdEff, fIdExp;
        private JComboBox<String> cbRegistration;

        IdDialog(Window owner, IdInformation existing, IdInformationDAO idDAO, RegistrationDAO regDAO) {
            super(owner, existing == null ? "Add ID Document" : "Edit ID Document - " + existing.getIdNumber());
            this.existing = existing;
            this.idDAO = idDAO;
            this.regDAO = regDAO;
            init();
            populate();
            repack();
        }

        @Override
        protected void buildForm(JPanel body) {
            body.add(heading(existing == null ? "New ID Document" : "Edit ID Document"));
            body.add(UITheme.vgap(UITheme.GAP_M));

            JPanel grid = UITheme.formGrid();
            fIdNum  = UITheme.field(20);
            fIdType = UITheme.field(30);
            fIdEff  = UITheme.field(10); fIdEff.setToolTipText("yyyy-MM-dd");
            fIdExp  = UITheme.field(10); fIdExp.setToolTipText("yyyy-MM-dd (leave blank if none)");

            if (existing != null) {
                fIdNum.setEditable(false);
                fIdNum.setBackground(UITheme.DISABLED);
            }

            cbRegistration = new JComboBox<>();
            try {
                for (RegistrationDetails r : regDAO.findAll())
                    cbRegistration.addItem(r.getRegistrationId());
            } catch (SQLException ex) {
                UITheme.error(this, "Could not load registration list:\n" + ex.getMessage());
            }
            cbRegistration.setFont(UITheme.F_INPUT);
            cbRegistration.setBackground(UITheme.WHITE);

            UITheme.formRow(grid, "ID Number *", fIdNum);
            UITheme.formRow(grid, "ID Type *", fIdType);
            UITheme.formRow(grid, "Effective Date * (yyyy-MM-dd)", fIdEff);
            UITheme.formRow(grid, "Expiry Date (yyyy-MM-dd)", fIdExp);
            UITheme.formRow(grid, "Registration ID *", cbRegistration);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
            body.add(grid);
        }

        private void populate() {
            if (existing == null) return;
            fIdNum.setText(existing.getIdNumber());
            fIdType.setText(existing.getIdType());
            fIdEff.setText(existing.getIdEffective() != null ? existing.getIdEffective().toString() : "");
            fIdExp.setText(existing.getIdExpiry() != null ? existing.getIdExpiry().toString() : "");
            cbRegistration.setSelectedItem(existing.getRegistrationId());
        }

        @Override
        protected String validateForm() {
            if (fIdNum.getText().trim().isEmpty())  return "ID Number is required.";
            if (fIdType.getText().trim().isEmpty()) return "ID Type is required.";
            if (fIdEff.getText().trim().isEmpty())   return "Effective Date is required.";
            if (!parseDate(fIdEff.getText())) return "Effective Date must be in yyyy-MM-dd format.";
            String exp = fIdExp.getText().trim();
            if (!exp.isEmpty() && !parseDate(exp)) return "Expiry Date must be in yyyy-MM-dd format or left blank.";
            if (cbRegistration.getSelectedItem() == null) return "Registration ID is required.";
            return null;
        }

        private boolean parseDate(String s) {
            try { LocalDate.parse(s.trim()); return true; }
            catch (DateTimeParseException e) { return false; }
        }

        @Override
        protected void save() throws SQLException {
            String exp = fIdExp.getText().trim();
            IdInformation id = new IdInformation(
                fIdNum.getText().trim(),
                fIdType.getText().trim(),
                LocalDate.parse(fIdEff.getText().trim()),
                exp.isEmpty() ? null : LocalDate.parse(exp),
                (String) cbRegistration.getSelectedItem());
            if (existing == null) idDAO.insert(id);
            else                   idDAO.update(id);
        }
    }
}
