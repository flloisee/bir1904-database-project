import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class TaxpayerPanel extends TablePanelBase {
    private static final long serialVersionUID = 1L;

    private final TaxpayerDAO tpDAO = new TaxpayerDAO();
    private final RegistrationDAO regDAO = new RegistrationDAO();
    private List<TaxpayerInformation> rows;

    public TaxpayerPanel() {
        super("Taxpayer Information",
              "Personal details for each taxpayer, linked to a registration on file.",
              new String[]{"Registration ID", "Taxpayer Name", "Category", "Gender", "Civil Status", "Contact No.", "Email"});
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = tpDAO.findAll();
            model.setRowCount(0);
            for (TaxpayerInformation t : rows) {
                model.addRow(new Object[]{
                    t.getRegistrationId(), t.getTaxpayerName(), t.getNameCategory(),
                    t.getGender(), t.getCivilStatus(), t.getContactNo(), t.getEmail()
                });
            }
            updateStatus();
        } catch (SQLException ex) {
            handleSQLException(ex, "Load");
        }
    }

    @Override
    protected void onAdd() {
        TaxpayerDialog dlg = new TaxpayerDialog(SwingUtilities.getWindowAncestor(this), null, tpDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onEdit(int modelRow) {
        TaxpayerInformation t = rows.get(modelRow);
        TaxpayerDialog dlg = new TaxpayerDialog(SwingUtilities.getWindowAncestor(this), t, tpDAO, regDAO);
        dlg.setVisible(true);
        if (dlg.wasSaved()) reload();
    }

    @Override
    protected void onDelete(int modelRow) {
        TaxpayerInformation t = rows.get(modelRow);
        if (!UITheme.confirmDelete(this, "taxpayer record '" + t.getTaxpayerName() + "'"))
            return;
        try {
            tpDAO.delete(t.getRegistrationId());
            reload();
            UITheme.info(this, "Taxpayer record deleted.");
        } catch (SQLException ex) {
            handleSQLException(ex, "Delete");
        }
    }

    // Add / Edit dialog
    private static class TaxpayerDialog extends RecordDialog {
        private static final long serialVersionUID = 1L;

        private final TaxpayerInformation existing; // null = Add mode
        private final TaxpayerDAO tpDAO;
        private final RegistrationDAO regDAO;

        private JComboBox<String> cbRegistration; // disabled when editing (PK)
        private JComboBox<String> cbNameCat;
        private CardLayout nameCardLayout;
        private JPanel nameCardPanel;
        private JTextField fLastName, fFirstName, fMiddleName; // Individual
        private JTextField fEntityName;                        // Non-Individual / Estate

        private JTextField fPhilsys, fBirthDate, fBirthPlace, fLocalAddr,
                            fContactNo, fEmail, fMotherName, fFatherName;
        private JComboBox<String> cbGender, cbCivilStatus;
        private JPanel pnlForeign;
        private JTextField fForeignTin, fResidence, fForeignAddr, fArrivalDate;

        TaxpayerDialog(Window owner, TaxpayerInformation existing,
                        TaxpayerDAO tpDAO, RegistrationDAO regDAO) {
            super(owner, existing == null ? "Add Taxpayer" : "Edit Taxpayer - " + existing.getRegistrationId());
            this.existing = existing;
            this.tpDAO = tpDAO;
            this.regDAO = regDAO;
            init();
            populate();
            repack();
        }

        @Override
        protected void buildForm(JPanel body) {
            body.add(heading(existing == null ? "New Taxpayer Record" : "Edit Taxpayer Record"));
            body.add(UITheme.vgap(UITheme.GAP_M));

            body.add(UITheme.sectionLabel("Linked Registration"));
            JPanel regGrid = UITheme.formGrid();
            cbRegistration = new JComboBox<>();
            try {
                List<RegistrationDetails> regs = regDAO.findAll();
                if (existing == null) {
                    // Add mode: only offer registrations that don't already have a taxpayer record.
                    for (RegistrationDetails r : regs) {
                        if (tpDAO.findByRegistrationId(r.getRegistrationId()) == null)
                            cbRegistration.addItem(r.getRegistrationId());
                    }
                    if (cbRegistration.getItemCount() == 0)
                        UITheme.warn(this, "Every registration already has a taxpayer record.\nCreate a new registration first.");
                } else {
                    for (RegistrationDetails r : regs) cbRegistration.addItem(r.getRegistrationId());
                }
            } catch (SQLException ex) {
                UITheme.error(this, "Could not load registration list:\n" + ex.getMessage());
            }
            cbRegistration.setFont(UITheme.F_INPUT);
            cbRegistration.setBackground(UITheme.WHITE);
            if (existing != null) cbRegistration.setEnabled(false);
            UITheme.formRow(regGrid, "Registration ID *", cbRegistration);
            sizeToPreferred(regGrid);
            body.add(regGrid);
            body.add(UITheme.vgap(UITheme.GAP_M));

            body.add(UITheme.sectionLabel("Name & Category"));
            JPanel catRow = UITheme.formGrid();
            cbNameCat = UITheme.combo("Individual", "Non-Individual", "Estate");
            UITheme.formRow(catRow, "Name Category *", cbNameCat);
            sizeToPreferred(catRow);
            body.add(catRow);
            body.add(UITheme.vgap(UITheme.GAP_S));

            nameCardLayout = new CardLayout();
            nameCardPanel = new JPanel(nameCardLayout);
            nameCardPanel.setOpaque(false);
            nameCardPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            nameCardPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

            JPanel cardIndividual = new JPanel(new GridLayout(0, 2, 10, 8));
            cardIndividual.setOpaque(false);
            fLastName   = UITheme.field(35);
            fFirstName  = UITheme.field(30);
            fMiddleName = UITheme.field(20);
            UITheme.formRow(cardIndividual, "Last Name *", fLastName);
            UITheme.formRow(cardIndividual, "First Name *", fFirstName);
            UITheme.formRow(cardIndividual, "Middle Name (optional)", fMiddleName);
            nameCardPanel.add(cardIndividual, "INDIVIDUAL");

            JPanel cardEntity = new JPanel(new GridLayout(0, 2, 10, 8));
            cardEntity.setOpaque(false);
            fEntityName = UITheme.field(70);
            UITheme.formRow(cardEntity, "Organization / Estate Name *", fEntityName);
            nameCardPanel.add(cardEntity, "ENTITY");

            body.add(nameCardPanel);
            nameCardLayout.show(nameCardPanel, "INDIVIDUAL");
            cbNameCat.addActionListener(e -> {
                String cat = (String) cbNameCat.getSelectedItem();
                nameCardLayout.show(nameCardPanel, "Individual".equals(cat) ? "INDIVIDUAL" : "ENTITY");
            });

            body.add(UITheme.vgap(UITheme.GAP_M));
            body.add(UITheme.sectionLabel("Identity & Contact"));
            JPanel g = UITheme.formGrid();
            fPhilsys     = UITheme.field(19);
            fBirthDate   = UITheme.field(10);
            fBirthDate.setToolTipText("yyyy-MM-dd");
            fBirthPlace  = UITheme.field(150);
            cbGender     = UITheme.combo("M", "F", "I");
            cbCivilStatus = UITheme.combo("S", "M", "W", "L");
            fContactNo   = UITheme.field(15);
            fEmail       = UITheme.field(40);
            fMotherName  = UITheme.field(70);
            fFatherName  = UITheme.field(70);
            fLocalAddr   = UITheme.field(150);

            UITheme.formRow(g, "PhilSys No.", fPhilsys);
            UITheme.formRow(g, "Birth Date * (yyyy-MM-dd)", fBirthDate);
            UITheme.formRow(g, "Birth Place *", fBirthPlace);
            UITheme.formRow(g, "Gender *", cbGender);
            UITheme.formRow(g, "Civil Status *", cbCivilStatus);
            UITheme.formRow(g, "Contact No. *", fContactNo);
            UITheme.formRow(g, "Email *", fEmail);
            UITheme.formRow(g, "Local Address *", fLocalAddr);
            UITheme.formRow(g, "Mother's Name *", fMotherName);
            UITheme.formRow(g, "Father's Name *", fFatherName);
            sizeToPreferred(g);
            body.add(g);

            body.add(UITheme.vgap(UITheme.GAP_M));
            body.add(UITheme.sectionLabel("Foreign National Fields (used for Foreign National / One-time Foreign)"));
            pnlForeign = UITheme.formGrid();
            fForeignTin  = UITheme.field(20);
            fResidence   = UITheme.field(150);
            fForeignAddr = UITheme.field(150);
            fArrivalDate = UITheme.field(10);
            fArrivalDate.setToolTipText("yyyy-MM-dd");
            UITheme.formRow(pnlForeign, "Foreign TIN", fForeignTin);
            UITheme.formRow(pnlForeign, "Foreign Residence", fResidence);
            UITheme.formRow(pnlForeign, "Foreign Address", fForeignAddr);
            UITheme.formRow(pnlForeign, "Arrival Date (yyyy-MM-dd)", fArrivalDate);
            sizeToPreferred(pnlForeign);
            body.add(pnlForeign);
        }

        private void sizeToPreferred(JPanel p) {
            p.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        }

        private void populate() {
            if (existing == null) return;
            cbRegistration.setSelectedItem(existing.getRegistrationId());
            cbNameCat.setSelectedItem(existing.getNameCategory());
            populateNameFields(existing.getTaxpayerName(), existing.getNameCategory());
            fPhilsys.setText(nvl(existing.getPhilsysNumber()));
            fBirthDate.setText(existing.getBirthDate() != null ? existing.getBirthDate().toString() : "");
            fBirthPlace.setText(existing.getBirthPlace());
            fLocalAddr.setText(existing.getLocalAddress());
            cbGender.setSelectedItem(existing.getGender());
            cbCivilStatus.setSelectedItem(existing.getCivilStatus());
            fContactNo.setText(existing.getContactNo());
            fEmail.setText(existing.getEmail());
            fMotherName.setText(existing.getMotherName());
            fFatherName.setText(existing.getFatherName());
            fForeignTin.setText(nvl(existing.getForeignTin()));
            fResidence.setText(nvl(existing.getResidence()));
            fForeignAddr.setText(nvl(existing.getForeignAddress()));
            fArrivalDate.setText(existing.getArrivalDate() != null ? existing.getArrivalDate().toString() : "");
        }

        private void populateNameFields(String storedName, String nameCategory) {
            if ("Individual".equals(nameCategory)) {
                int comma = storedName.indexOf(',');
                if (comma >= 0) {
                    fLastName.setText(storedName.substring(0, comma).trim());
                    String rest = storedName.substring(comma + 1).trim();
                    int space = rest.indexOf(' ');
                    if (space >= 0) {
                        fFirstName.setText(rest.substring(0, space).trim());
                        fMiddleName.setText(rest.substring(space + 1).trim());
                    } else {
                        fFirstName.setText(rest);
                    }
                } else {
                    fLastName.setText(storedName);
                }
                nameCardLayout.show(nameCardPanel, "INDIVIDUAL");
            } else {
                fEntityName.setText(storedName);
                nameCardLayout.show(nameCardPanel, "ENTITY");
            }
        }

        private String buildTaxpayerName() {
            if ("Individual".equals(cbNameCat.getSelectedItem())) {
                String last   = fLastName.getText().trim().toUpperCase();
                String first  = fFirstName.getText().trim().toUpperCase();
                String middle = fMiddleName.getText().trim().toUpperCase();
                return middle.isEmpty() ? last + ", " + first : last + ", " + first + " " + middle;
            }
            return fEntityName.getText().trim().toUpperCase();
        }

        @Override
        protected String validateForm() {
            if (cbRegistration.getSelectedItem() == null) return "Registration ID is required.";
            if ("Individual".equals(cbNameCat.getSelectedItem())) {
                if (fLastName.getText().trim().isEmpty())  return "Last Name is required.";
                if (fFirstName.getText().trim().isEmpty()) return "First Name is required.";
            } else {
                if (fEntityName.getText().trim().isEmpty()) return "Organization/Estate Name is required.";
            }
            if (fBirthDate.getText().trim().isEmpty()) return "Birth Date is required.";
            if (!parseDate(fBirthDate.getText())) return "Birth Date must be in yyyy-MM-dd format.";
            if (fBirthPlace.getText().trim().isEmpty())  return "Birth Place is required.";
            if (fLocalAddr.getText().trim().isEmpty())   return "Local Address is required.";
            if (fContactNo.getText().trim().isEmpty())   return "Contact No. is required.";
            if (fEmail.getText().trim().isEmpty())       return "Email is required.";
            if (fMotherName.getText().trim().isEmpty())  return "Mother's Name is required.";
            if (fFatherName.getText().trim().isEmpty())  return "Father's Name is required.";
            if (!fArrivalDate.getText().trim().isEmpty() && !parseDate(fArrivalDate.getText()))
                return "Arrival Date must be in yyyy-MM-dd format.";
            return null;
        }

        private boolean parseDate(String s) {
            try { LocalDate.parse(s.trim()); return true; }
            catch (DateTimeParseException e) { return false; }
        }

        @Override
        protected void save() throws SQLException {
            TaxpayerInformation t = existing == null ? new TaxpayerInformation() : existing;
            t.setRegistrationId((String) cbRegistration.getSelectedItem());
            t.setTaxpayerName(buildTaxpayerName());
            t.setNameCategory((String) cbNameCat.getSelectedItem());
            t.setPhilsysNumber(nullableText(fPhilsys));
            t.setBirthDate(LocalDate.parse(fBirthDate.getText().trim()));
            t.setBirthPlace(fBirthPlace.getText().trim());
            t.setLocalAddress(fLocalAddr.getText().trim());
            t.setGender((String) cbGender.getSelectedItem());
            t.setCivilStatus((String) cbCivilStatus.getSelectedItem());
            t.setContactNo(fContactNo.getText().trim());
            t.setEmail(fEmail.getText().trim());
            t.setMotherName(fMotherName.getText().trim());
            t.setFatherName(fFatherName.getText().trim());
            t.setForeignTin(nullableText(fForeignTin));
            t.setResidence(nullableText(fResidence));
            t.setForeignAddress(nullableText(fForeignAddr));
            String arr = fArrivalDate.getText().trim();
            t.setArrivalDate(arr.isEmpty() ? null : LocalDate.parse(arr));

            if (existing == null) {
                if (tpDAO.findByRegistrationId(t.getRegistrationId()) != null)
                    throw new SQLException("A taxpayer record already exists for '" + t.getRegistrationId() + "'.");
                tpDAO.insert(t);
            } else {
                tpDAO.update(t);
            }
        }
    }
}
