import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class RegistrationPanel extends TablePanelBase {
    private static final long serialVersionUID = 1L;

    private final RegistrationDAO regDAO = new RegistrationDAO();
    private final AgentDAO        agentDAO = new AgentDAO();
    private List<RegistrationDetails> rows;

    public RegistrationPanel() {
        super("Registration Details",
              "Every registration on file, with its date, taxpayer type, and purpose.",
              new String[]{"Registration ID", "Agent TIN", "Taxpayer Type", "Purpose", "Reg. Date"});
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = regDAO.findAll();
            model.setRowCount(0);
            for (RegistrationDetails r : rows) {
                model.addRow(new Object[]{
                    r.getRegistrationId(),
                    nvl(r.getAgentTin()).isEmpty() ? "—" : r.getAgentTin(),
                    r.getTaxpayerType(),
                    r.getPurpose(),
                    r.getRegDate() != null ? r.getRegDate().toString() : ""
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            handleSQLException(ex, "Load");
        }
    }

    @Override
    protected void onAdd() {
        RegistrationDialog dlg = new RegistrationDialog(
            SwingUtilities.getWindowAncestor(this), null, regDAO, agentDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onEdit(int modelRow) {
        RegistrationDetails r = rows.get(modelRow);
        RegistrationDialog dlg = new RegistrationDialog(
            SwingUtilities.getWindowAncestor(this), r, regDAO, agentDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onDelete(int modelRow) {
        RegistrationDetails r = rows.get(modelRow);
        if (!UITheme.confirmDelete(this,
                "registration '" + r.getRegistrationId() + "'\n" +
                "(taxpayer, ID, spouse and agent-link rows for it will also be removed)"))
            return;
        try {
            regDAO.delete(r.getRegistrationId());
            reload();
            UITheme.info(this, "Registration deleted.");
        } catch (SQLException ex) {
            handleSQLException(ex, "Delete");
        }
    }

    // Add / Edit dialog
    private static class RegistrationDialog extends RecordDialog {
        private static final long serialVersionUID = 1L;

        private final RegistrationDetails existing; // null = Add mode
        private final RegistrationDAO regDAO;
        private final AgentDAO agentDAO;

        private JLabel regIdLabel;
        private JComboBox<String> cbTaxType;
        private JTextField fPurpose;
        private JComboBox<String> cbAgent; // "(none)" + agent TINs

        RegistrationDialog(Window owner, RegistrationDetails existing,
                            RegistrationDAO regDAO, AgentDAO agentDAO) {
            super(owner, existing == null ? "Add Registration" : "Edit Registration - " + existing.getRegistrationId());
            this.existing = existing;
            this.regDAO = regDAO;
            this.agentDAO = agentDAO;
            init();
            populate();
            repack();
        }

        @Override
        protected void buildForm(JPanel body) {
            body.add(heading(existing == null ? "New Registration" : "Edit Registration"));
            body.add(UITheme.vgap(UITheme.GAP_M));

            JPanel grid = UITheme.formGrid();
            regIdLabel = new JLabel();
            regIdLabel.setFont(UITheme.F_MONO);
            regIdLabel.setForeground(UITheme.MUTED);

            cbTaxType = UITheme.combo("Filipino Citizen", "Foreign National", "One-time Filipino",
                                       "One-time Foreign", "Passive Income", "Estate");
            fPurpose = UITheme.field(20);

            // Agent dropdown: "(none)" plus every existing agent TIN/name
            cbAgent = new JComboBox<>();
            cbAgent.addItem("(none)");
            try {
                for (AgentInformation a : agentDAO.findAll())
                    cbAgent.addItem(a.getAgentTin() + " - " + a.getAgentName());
            } catch (SQLException ex) {
                UITheme.error(this, "Could not load agent list:\n" + ex.getMessage());
            }
            cbAgent.setFont(UITheme.F_INPUT);
            cbAgent.setBackground(UITheme.WHITE);

            UITheme.formRow(grid, "Registration ID", regIdLabel);
            UITheme.formRow(grid, "Taxpayer Type *", cbTaxType);
            UITheme.formRow(grid, "Purpose *", fPurpose);
            UITheme.formRow(grid, "Agent (optional)", cbAgent);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
            body.add(grid);

            JLabel hint = new JLabel("Registration ID and Reg. Date are assigned automatically and cannot be edited.");
            hint.setFont(UITheme.F_SMALL);
            hint.setForeground(UITheme.MUTED);
            hint.setBorder(new javax.swing.border.EmptyBorder(10, 0, 0, 0));
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(hint);
        }

        private void populate() {
            if (existing == null) {
                try {
                    regIdLabel.setText(regDAO.nextRegistrationId() + "  (assigned on save)");
                } catch (SQLException ex) {
                    regIdLabel.setText("(assigned automatically on save)");
                }
                return;
            }
            regIdLabel.setText(existing.getRegistrationId() + "  (cannot be changed)");
            cbTaxType.setSelectedItem(existing.getTaxpayerType());
            fPurpose.setText(existing.getPurpose());
            if (existing.getAgentTin() != null) {
                for (int i = 0; i < cbAgent.getItemCount(); i++) {
                    String item = cbAgent.getItemAt(i);
                    if (item.startsWith(existing.getAgentTin() + " -")) {
                        cbAgent.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }

        @Override
        protected String validateForm() {
            if (fPurpose.getText().trim().isEmpty()) return "Purpose is required.";
            return null;
        }

        private String selectedAgentTin() {
            String sel = (String) cbAgent.getSelectedItem();
            if (sel == null || sel.equals("(none)")) return null;
            return sel.substring(0, sel.indexOf(" -"));
        }

        @Override
        protected void save() throws SQLException {
            if (existing == null) {
                String newId = regDAO.nextRegistrationId();
                RegistrationDetails r = new RegistrationDetails();
                r.setRegistrationId(newId);
                r.setTaxpayerType((String) cbTaxType.getSelectedItem());
                r.setPurpose(fPurpose.getText().trim());
                r.setAgentTin(selectedAgentTin());
                regDAO.insert(r);
            } else {
                existing.setTaxpayerType((String) cbTaxType.getSelectedItem());
                existing.setPurpose(fPurpose.getText().trim());
                existing.setAgentTin(selectedAgentTin());
                regDAO.update(existing);
            }
        }
    }
}
