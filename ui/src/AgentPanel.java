import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class AgentPanel extends TablePanelBase {
    private static final long serialVersionUID = 1L;

    private final AgentDAO agentDAO = new AgentDAO();
    private final RegistrationDAO regDAO = new RegistrationDAO();
    private List<AgentInformation> rows;

    public AgentPanel() {
        super("Agent Information",
              "Authorized agents who can file a registration on a taxpayer's behalf.",
              new String[]{"Agent TIN", "Name", "RDO", "Address", "Contact", "Email", "Registration ID"});
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = agentDAO.findAll();
            model.setRowCount(0);
            for (AgentInformation a : rows) {
                model.addRow(new Object[]{
                    a.getAgentTin(), a.getAgentName(), a.getAgentRdo(),
                    a.getAgentAddress(), a.getAgentContact(), a.getAgentEmail(),
                    a.getRegistrationId()
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            handleSQLException(ex, "Load");
        }
    }

    @Override
    protected void onAdd() {
        AgentDialog dlg = new AgentDialog(SwingUtilities.getWindowAncestor(this), null, agentDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onEdit(int modelRow) {
        AgentInformation a = rows.get(modelRow);
        AgentDialog dlg = new AgentDialog(SwingUtilities.getWindowAncestor(this), a, agentDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onDelete(int modelRow) {
        AgentInformation a = rows.get(modelRow);
        if (!UITheme.confirmDelete(this, "agent '" + a.getAgentName() + "' (" + a.getAgentTin() + ")"))
            return;
        try {
            agentDAO.delete(a.getAgentTin());
            reload();
            UITheme.info(this, "Agent deleted.");
        } catch (SQLException ex) {
            handleSQLException(ex, "Delete");
        }
    }

    // Add / Edit dialog
    private static class AgentDialog extends RecordDialog {
        private static final long serialVersionUID = 1L;

        private final AgentInformation existing; // null = Add mode
        private final AgentDAO agentDAO;
        private final RegistrationDAO regDAO;

        private JTextField fTin, fName, fRdo, fAddress, fContact, fEmail;
        private JComboBox<String> cbRegistration;

        AgentDialog(Window owner, AgentInformation existing, AgentDAO agentDAO, RegistrationDAO regDAO) {
            super(owner, existing == null ? "Add Agent" : "Edit Agent - " + existing.getAgentTin());
            this.existing = existing;
            this.agentDAO = agentDAO;
            this.regDAO = regDAO;
            init();
            populate();
            repack();
        }

        @Override
        protected void buildForm(JPanel body) {
            body.add(heading(existing == null ? "New Agent" : "Edit Agent"));
            body.add(UITheme.vgap(UITheme.GAP_M));

            JPanel grid = UITheme.formGrid();
            fTin     = UITheme.field(15);
            fName    = UITheme.field(70);
            fRdo     = UITheme.field(3);
            fAddress = UITheme.field(150);
            fContact = UITheme.field(15);
            fEmail   = UITheme.field(40);

            if (existing != null) {
                fTin.setEditable(false);
                fTin.setBackground(UITheme.DISABLED);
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

            UITheme.formRow(grid, "Agent TIN *", fTin);
            UITheme.formRow(grid, "Agent Name *", fName);
            UITheme.formRow(grid, "RDO Code *", fRdo);
            UITheme.formRow(grid, "Address *", fAddress);
            UITheme.formRow(grid, "Contact No. *", fContact);
            UITheme.formRow(grid, "Email *", fEmail);
            UITheme.formRow(grid, "Registration ID *", cbRegistration);
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            grid.setMaximumSize(new Dimension(Integer.MAX_VALUE, grid.getPreferredSize().height));
            body.add(grid);

            JLabel hint = new JLabel("RDO Code range: 001–126. Agent TIN cannot be changed after creation.");
            hint.setFont(UITheme.F_SMALL);
            hint.setForeground(UITheme.MUTED);
            hint.setBorder(new javax.swing.border.EmptyBorder(10, 0, 0, 0));
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            body.add(hint);
        }

        private void populate() {
            if (existing == null) return;
            fTin.setText(existing.getAgentTin());
            fName.setText(existing.getAgentName());
            fRdo.setText(existing.getAgentRdo());
            fAddress.setText(existing.getAgentAddress());
            fContact.setText(existing.getAgentContact());
            fEmail.setText(existing.getAgentEmail());
            cbRegistration.setSelectedItem(existing.getRegistrationId());
        }

        @Override
        protected String validateForm() {
            if (fTin.getText().trim().isEmpty())     return "Agent TIN is required.";
            if (fName.getText().trim().isEmpty())    return "Agent Name is required.";
            if (fRdo.getText().trim().isEmpty())     return "RDO Code is required.";
            if (fAddress.getText().trim().isEmpty()) return "Address is required.";
            if (fContact.getText().trim().isEmpty()) return "Contact No. is required.";
            if (fEmail.getText().trim().isEmpty())   return "Email is required.";
            if (cbRegistration.getSelectedItem() == null) return "Registration ID is required.";
            return null;
        }

        @Override
        protected void save() throws SQLException {
            AgentInformation a = new AgentInformation(
                fTin.getText().trim(), fName.getText().trim(), fRdo.getText().trim(),
                fAddress.getText().trim(), fContact.getText().trim(), fEmail.getText().trim(),
                (String) cbRegistration.getSelectedItem());
            if (existing == null) agentDAO.insert(a);
            else                   agentDAO.update(a);
        }
    }
}
