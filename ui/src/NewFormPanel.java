import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// One scrollable form covering a whole registration in a single submit:
// registration + optional agent + taxpayer + one-or-more IDs + optional
// spouse. ID documents are repeatable because id_information's primary
// key is id_number, not registration_id, so a registration can hold more
// than one. Doesn't replace the five per-table tabs — those still handle
// browsing, editing, and deleting individual rows after the fact.
public class NewFormPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final RegistrationDAO regDAO   = new RegistrationDAO();
    private final AgentDAO        agentDAO = new AgentDAO();
    private final TaxpayerDAO     tpDAO     = new TaxpayerDAO();
    private final IdInformationDAO idDAO    = new IdInformationDAO();
    private final SpouseDAO       spouseDAO = new SpouseDAO();

    private JLabel regIdPreview;
    private JComboBox<String> cbTaxpayerType;
    private JTextField fPurpose;

    private JCheckBox chkHasAgent;
    private JPanel agentFieldsPanel;
    private JTextField fAgentTin, fAgentName, fAgentRdo, fAgentAddress, fAgentContact, fAgentEmail;

    private JComboBox<String> cbNameCategory;
    private CardLayout nameCardLayout;
    private JPanel nameCardPanel;
    private JTextField fLastName, fFirstName, fMiddleName;
    private JTextField fEntityName;
    private JTextField fPhilsys, fTpBirthDate, fTpBirthPlace, fTpLocalAddr,
                        fTpContactNo, fTpEmail, fMotherName, fFatherName;
    private JComboBox<String> cbGender, cbCivilStatus;
    private JTextField fForeignTin, fResidence, fForeignAddr, fArrivalDate;

    // Repeatable: at least one is required, but a registration can hold more than one.
    private JPanel idRowsContainer;
    private final java.util.List<IdRow> idRows = new java.util.ArrayList<>();

    private JCheckBox chkHasSpouse;
    private JPanel spouseFieldsPanel;
    private JTextField fSpouseName, fSpouseTin, fSpouseEmployerName, fSpouseEmployerTin;
    private JComboBox<String> cbSpouseEmployment;

    private JLabel statusLabel;
    private JScrollPane formScrollPane;

    public NewFormPanel() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BG);
        setBorder(new EmptyBorder(UITheme.PAD, UITheme.PAD, UITheme.PAD, UITheme.PAD));

        add(buildHeading(), BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(UITheme.WHITE);
        form.setBorder(new EmptyBorder(UITheme.GAP_L, UITheme.GAP_L, UITheme.GAP_L, UITheme.GAP_L));
        buildForm(form);

        formScrollPane = new JScrollPane(form,
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScrollPane.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        formScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(formScrollPane, BorderLayout.CENTER);

        add(buildFooter(), BorderLayout.SOUTH);

        refreshRegistrationIdPreview();
    }

    /** Called by MainFrame whenever the user navigates to this tab, to keep the previewed ID current. */
    public void onShown() {
        refreshRegistrationIdPreview();
    }

    private void refreshRegistrationIdPreview() {
        try {
            regIdPreview.setText(regDAO.nextRegistrationId() + "  (assigned on submit)");
        } catch (SQLException ex) {
            regIdPreview.setText("(assigned automatically on submit)");
        }
    }

    private JPanel buildHeading() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, UITheme.GAP_M, 0));

        JLabel title = new JLabel("New Form - Complete Registration");
        title.setFont(UITheme.F_TITLE);
        title.setForeground(UITheme.HEADER);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Fill out the entire BIR Form 1904 in one pass - registration, agent, taxpayer, ID, and spouse details are saved together.");
        sub.setFont(UITheme.F_SUB);
        sub.setForeground(UITheme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setBorder(new EmptyBorder(2, 0, 0, 0));

        p.add(title);
        p.add(sub);
        return p;
    }

    private void buildForm(JPanel body) {
        body.add(sectionHeader("1 · Registration Details"));
        JPanel g1 = UITheme.formGrid();
        regIdPreview = new JLabel();
        regIdPreview.setFont(UITheme.F_MONO);
        regIdPreview.setForeground(UITheme.MUTED);
        cbTaxpayerType = UITheme.combo("Filipino Citizen", "Foreign National", "One-time Filipino",
                                        "One-time Foreign", "Passive Income", "Estate");
        fPurpose = UITheme.field(20);
        UITheme.formRow(g1, "Registration ID", regIdPreview);
        UITheme.formRow(g1, "Taxpayer Type *", cbTaxpayerType);
        UITheme.formRow(g1, "Purpose *", fPurpose);
        sizeToPreferred(g1);
        body.add(g1);
        body.add(UITheme.vgap(UITheme.GAP_L));

        JPanel agentHeaderRow = new JPanel(new BorderLayout());
        agentHeaderRow.setOpaque(false);
        agentHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        agentHeaderRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        agentHeaderRow.add(sectionHeader("2 · Agent Information (optional)"), BorderLayout.WEST);
        chkHasAgent = new JCheckBox("This registration has an authorized agent");
        chkHasAgent.setOpaque(false);
        chkHasAgent.setFont(UITheme.F_LABEL);
        chkHasAgent.setForeground(UITheme.TEXT);
        chkHasAgent.setFocusPainted(false);
        agentHeaderRow.add(chkHasAgent, BorderLayout.EAST);
        body.add(agentHeaderRow);
        body.add(UITheme.vgap(UITheme.GAP_S));

        agentFieldsPanel = UITheme.formGrid();
        fAgentTin     = UITheme.field(15);
        fAgentName    = UITheme.field(70);
        fAgentRdo     = UITheme.field(3);
        fAgentAddress = UITheme.field(150);
        fAgentContact = UITheme.field(15);
        fAgentEmail   = UITheme.field(40);
        UITheme.formRow(agentFieldsPanel, "Agent TIN *",   fAgentTin);
        UITheme.formRow(agentFieldsPanel, "Agent Name *",  fAgentName);
        UITheme.formRow(agentFieldsPanel, "RDO Code *",    fAgentRdo);
        UITheme.formRow(agentFieldsPanel, "Address *",     fAgentAddress);
        UITheme.formRow(agentFieldsPanel, "Contact No. *", fAgentContact);
        UITheme.formRow(agentFieldsPanel, "Email *",       fAgentEmail);
        sizeToPreferred(agentFieldsPanel);
        setFieldsEnabled(agentFieldsPanel, false);
        body.add(agentFieldsPanel);
        body.add(UITheme.vgap(UITheme.GAP_L));

        chkHasAgent.addActionListener(e -> setFieldsEnabled(agentFieldsPanel, chkHasAgent.isSelected()));

        body.add(sectionHeader("3 · Taxpayer Information"));
        body.add(UITheme.vgap(UITheme.GAP_S));

        JPanel catRow = UITheme.formGrid();
        cbNameCategory = UITheme.combo("Individual", "Non-Individual", "Estate");
        UITheme.formRow(catRow, "Name Category *", cbNameCategory);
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
        cbNameCategory.addActionListener(e -> {
            String cat = (String) cbNameCategory.getSelectedItem();
            nameCardLayout.show(nameCardPanel, "Individual".equals(cat) ? "INDIVIDUAL" : "ENTITY");
        });

        body.add(UITheme.vgap(UITheme.GAP_M));
        JPanel g3 = UITheme.formGrid();
        fPhilsys      = UITheme.field(19);
        fTpBirthDate  = UITheme.field(10);  fTpBirthDate.setToolTipText("yyyy-MM-dd");
        fTpBirthPlace = UITheme.field(150);
        cbGender      = UITheme.combo("M", "F", "I");
        cbCivilStatus = UITheme.combo("S", "M", "W", "L");
        fTpContactNo  = UITheme.field(15);
        fTpEmail      = UITheme.field(40);
        fMotherName   = UITheme.field(70);
        fFatherName   = UITheme.field(70);
        fTpLocalAddr  = UITheme.field(150);
        UITheme.formRow(g3, "PhilSys No.",                fPhilsys);
        UITheme.formRow(g3, "Birth Date * (yyyy-MM-dd)",  fTpBirthDate);
        UITheme.formRow(g3, "Birth Place *",              fTpBirthPlace);
        UITheme.formRow(g3, "Gender *",                   cbGender);
        UITheme.formRow(g3, "Civil Status *",              cbCivilStatus);
        UITheme.formRow(g3, "Contact No. *",               fTpContactNo);
        UITheme.formRow(g3, "Email *",                     fTpEmail);
        UITheme.formRow(g3, "Local Address *",             fTpLocalAddr);
        UITheme.formRow(g3, "Mother's Name *",             fMotherName);
        UITheme.formRow(g3, "Father's Name *",             fFatherName);
        sizeToPreferred(g3);
        body.add(g3);
        body.add(UITheme.vgap(UITheme.GAP_M));

        body.add(sectionHeader("Foreign National Fields (used for Foreign National / One-time Foreign)"));
        JPanel g3f = UITheme.formGrid();
        fForeignTin  = UITheme.field(20);
        fResidence   = UITheme.field(150);
        fForeignAddr = UITheme.field(150);
        fArrivalDate = UITheme.field(10); fArrivalDate.setToolTipText("yyyy-MM-dd");
        UITheme.formRow(g3f, "Foreign TIN",               fForeignTin);
        UITheme.formRow(g3f, "Foreign Residence",         fResidence);
        UITheme.formRow(g3f, "Foreign Address",           fForeignAddr);
        UITheme.formRow(g3f, "Arrival Date (yyyy-MM-dd)", fArrivalDate);
        sizeToPreferred(g3f);
        body.add(g3f);
        body.add(UITheme.vgap(UITheme.GAP_L));

        body.add(sectionHeader("4 · ID Document(s)"));
        JLabel idHint = new JLabel("At least one ID is required. A registration may have more than one - add as many as needed.");
        idHint.setFont(UITheme.F_SMALL);
        idHint.setForeground(UITheme.MUTED);
        idHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        idHint.setBorder(new EmptyBorder(0, 0, UITheme.GAP_S, 0));
        body.add(idHint);

        idRowsContainer = new JPanel();
        idRowsContainer.setLayout(new BoxLayout(idRowsContainer, BoxLayout.Y_AXIS));
        idRowsContainer.setOpaque(false);
        idRowsContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        idRowsContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        body.add(idRowsContainer);
        addIdRow(); // every form starts with exactly one (removable only once a 2nd exists)

        JButton bAddId = UITheme.secondaryButton("+ Add another ID");
        bAddId.setAlignmentX(Component.LEFT_ALIGNMENT);
        bAddId.addActionListener(e -> {
            addIdRow();
            revalidate();
            repaint();
        });
        JPanel addIdWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        addIdWrap.setOpaque(false);
        addIdWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        addIdWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        addIdWrap.add(bAddId);
        body.add(addIdWrap);
        body.add(UITheme.vgap(UITheme.GAP_L));

        JPanel spouseHeaderRow = new JPanel(new BorderLayout());
        spouseHeaderRow.setOpaque(false);
        spouseHeaderRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        spouseHeaderRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        spouseHeaderRow.add(sectionHeader("5 · Spouse Information (optional)"), BorderLayout.WEST);
        chkHasSpouse = new JCheckBox("Applicant is married / has a spouse to declare");
        chkHasSpouse.setOpaque(false);
        chkHasSpouse.setFont(UITheme.F_LABEL);
        chkHasSpouse.setForeground(UITheme.TEXT);
        chkHasSpouse.setFocusPainted(false);
        spouseHeaderRow.add(chkHasSpouse, BorderLayout.EAST);
        body.add(spouseHeaderRow);
        body.add(UITheme.vgap(UITheme.GAP_S));

        spouseFieldsPanel = UITheme.formGrid();
        fSpouseName         = UITheme.field(70);
        cbSpouseEmployment  = UITheme.combo("Unemployed", "Employed-Locally", "Employed-Abroad", "Engaged in Business");
        fSpouseTin          = UITheme.field(15);
        fSpouseEmployerName = UITheme.field(70);
        fSpouseEmployerTin  = UITheme.field(15);
        UITheme.formRow(spouseFieldsPanel, "Spouse Name *",       fSpouseName);
        UITheme.formRow(spouseFieldsPanel, "Employment Status *", cbSpouseEmployment);
        UITheme.formRow(spouseFieldsPanel, "Spouse TIN",          fSpouseTin);
        UITheme.formRow(spouseFieldsPanel, "Employer Name",       fSpouseEmployerName);
        UITheme.formRow(spouseFieldsPanel, "Employer TIN",        fSpouseEmployerTin);
        sizeToPreferred(spouseFieldsPanel);
        setFieldsEnabled(spouseFieldsPanel, false);
        body.add(spouseFieldsPanel);

        chkHasSpouse.addActionListener(e -> setFieldsEnabled(spouseFieldsPanel, chkHasSpouse.isSelected()));
    }

    private JLabel sectionHeader(String text) {
        JLabel l = UITheme.sectionLabel(text);
        l.setFont(new Font(UITheme.FACE, Font.BOLD, 14));
        l.setForeground(UITheme.HEADER);
        return l;
    }

    private void sizeToPreferred(JPanel p) {
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
    }

    /** Greys out / re-enables every JTextField and JComboBox inside a formGrid panel. */
    private void setFieldsEnabled(JPanel grid, boolean enabled) {
        for (Component c : grid.getComponents()) {
            if (c instanceof JTextField tf) {
                tf.setEnabled(enabled);
                tf.setBackground(enabled ? UITheme.WHITE : UITheme.DISABLED);
            } else if (c instanceof JComboBox<?> cb) {
                cb.setEnabled(enabled);
            }
        }
    }


    // ID document rows — repeatable, at least one required.

    /** One ID-document entry: its own 4 fields plus a Remove button, laid out as a bordered card. */
    private class IdRow {
        final JPanel card;
        Component spacer;
        final JTextField fNumber, fType, fEffective, fExpiry;
        final JButton bRemove;

        IdRow() {
            card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setOpaque(false);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                new EmptyBorder(UITheme.GAP_M, UITheme.GAP_M, UITheme.GAP_M, UITheme.GAP_M)));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

            JPanel headerRow = new JPanel(new BorderLayout());
            headerRow.setOpaque(false);
            headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            headerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
            JLabel label = new JLabel("ID Document");
            label.setFont(new Font(UITheme.FACE, Font.BOLD, 13));
            label.setForeground(UITheme.MUTED);
            headerRow.add(label, BorderLayout.WEST);
            bRemove = UITheme.dangerButton("Remove");
            bRemove.setFont(UITheme.F_SMALL);
            bRemove.setBorder(new EmptyBorder(3, 10, 3, 10));
            headerRow.add(bRemove, BorderLayout.EAST);
            card.add(headerRow);
            card.add(UITheme.vgap(UITheme.GAP_S));

            JPanel grid = UITheme.formGrid();
            fNumber    = UITheme.field(20);
            fType      = UITheme.field(30);
            fEffective = UITheme.field(10); fEffective.setToolTipText("yyyy-MM-dd");
            fExpiry    = UITheme.field(10); fExpiry.setToolTipText("yyyy-MM-dd (leave blank if none)");
            UITheme.formRow(grid, "ID Number *",                   fNumber);
            UITheme.formRow(grid, "ID Type *",                     fType);
            UITheme.formRow(grid, "Effective Date * (yyyy-MM-dd)", fEffective);
            UITheme.formRow(grid, "Expiry Date (yyyy-MM-dd)",      fExpiry);
            sizeToPreferred(grid);
            card.add(grid);
        }

        void clear() {
            fNumber.setText(""); fType.setText(""); fEffective.setText(""); fExpiry.setText("");
        }
    }

    private void addIdRow() {
        IdRow row = new IdRow();
        idRows.add(row);
        row.bRemove.addActionListener(e -> removeIdRow(row));
        idRowsContainer.add(row.card);
        row.spacer = UITheme.vgap(UITheme.GAP_S);
        idRowsContainer.add(row.spacer);
        updateIdRowRemoveButtons();
    }

    private void removeIdRow(IdRow row) {
        if (idRows.size() <= 1) return; // at least one ID is always required — nothing to remove down to zero
        idRows.remove(row);
        // Remove by real container index: the card, then the spacer that follows it.
        int cardIndex = idRowsContainer.getComponentZOrder(row.card);
        if (cardIndex >= 0) {
            idRowsContainer.remove(cardIndex);
            if (cardIndex < idRowsContainer.getComponentCount()
                    && idRowsContainer.getComponent(cardIndex) == row.spacer)
                idRowsContainer.remove(cardIndex);
        }
        updateIdRowRemoveButtons();
        revalidate();
        repaint();
    }

    /** Only show "Remove" once there's a 2nd row, since at least one ID is mandatory. */
    private void updateIdRowRemoveButtons() {
        boolean canRemove = idRows.size() > 1;
        for (IdRow row : idRows) row.bRemove.setVisible(canRemove);
    }

    private void resetIdRows() {
        // Clear every row's fields, then drop down to exactly one row.
        while (idRows.size() > 1) removeIdRow(idRows.get(idRows.size() - 1));
        idRows.get(0).clear();
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(UITheme.GAP_M, 0, 0, 0));

        statusLabel = new JLabel(" ");
        statusLabel.setFont(UITheme.F_SMALL);
        statusLabel.setForeground(UITheme.MUTED);
        p.add(statusLabel, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton bReset  = UITheme.neutralButton("Reset Form");
        JButton bSubmit = UITheme.successButton("Submit Registration");
        buttons.add(bReset);
        buttons.add(bSubmit);
        p.add(buttons, BorderLayout.EAST);

        bReset.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(this,
                "Clear all fields on this form?", "Reset Form",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (c == JOptionPane.YES_OPTION) resetForm();
        });
        bSubmit.addActionListener(e -> submit());

        return p;
    }

    private String validateFormFields() {
        if (fPurpose.getText().trim().isEmpty()) return "Purpose is required.";

        if (chkHasAgent.isSelected()) {
            if (fAgentTin.getText().trim().isEmpty())     return "Agent TIN is required.";
            if (fAgentName.getText().trim().isEmpty())    return "Agent Name is required.";
            if (fAgentRdo.getText().trim().isEmpty())     return "Agent RDO Code is required.";
            if (fAgentAddress.getText().trim().isEmpty()) return "Agent Address is required.";
            if (fAgentContact.getText().trim().isEmpty()) return "Agent Contact No. is required.";
            if (fAgentEmail.getText().trim().isEmpty())   return "Agent Email is required.";
            String rdo = fAgentRdo.getText().trim();
            if (!rdo.matches("\\d{3}") || Integer.parseInt(rdo) < 1 || Integer.parseInt(rdo) > 126)
                return "Agent RDO Code must be a 3-digit number from 001 to 126.";
            if (!fAgentTin.getText().trim().matches("\\d{3}-\\d{3}-\\d{3}-\\d{4}"))
                return "Agent TIN must be in ###-###-###-### format.";
            if (!fAgentContact.getText().trim().matches("09\\d{9}"))
                return "Agent Contact No. must be an 11-digit PH mobile number (09XXXXXXXXX).";
            if (!isEmail(fAgentEmail.getText().trim()))
                return "Agent Email is not a valid email address.";
        }

        if ("Individual".equals(cbNameCategory.getSelectedItem())) {
            if (fLastName.getText().trim().isEmpty())  return "Taxpayer Last Name is required.";
            if (fFirstName.getText().trim().isEmpty()) return "Taxpayer First Name is required.";
        } else {
            if (fEntityName.getText().trim().isEmpty()) return "Organization/Estate Name is required.";
            if (!fPhilsys.getText().trim().isEmpty())
                return "PhilSys No. applies only to individual taxpayers; clear it for a Non-Individual or Estate.";
        }
        if (fTpBirthDate.getText().trim().isEmpty()) return "Taxpayer Birth Date is required.";
        if (!parseDate(fTpBirthDate.getText()))      return "Taxpayer Birth Date must be in yyyy-MM-dd format.";
        LocalDate birthDate = LocalDate.parse(fTpBirthDate.getText().trim());
        if (birthDate.isAfter(LocalDate.now()))      return "Taxpayer Birth Date cannot be in the future.";
        if (fTpBirthPlace.getText().trim().isEmpty()) return "Taxpayer Birth Place is required.";
        if (fTpLocalAddr.getText().trim().isEmpty())  return "Taxpayer Local Address is required.";
        if (fTpContactNo.getText().trim().isEmpty())  return "Taxpayer Contact No. is required.";
        if (fTpEmail.getText().trim().isEmpty())      return "Taxpayer Email is required.";
        if (!isEmail(fTpEmail.getText().trim()))      return "Taxpayer Email is not a valid email address.";
        if (fMotherName.getText().trim().isEmpty())   return "Taxpayer Mother's Name is required.";
        if (fFatherName.getText().trim().isEmpty())   return "Taxpayer Father's Name is required.";
        String arr = fArrivalDate.getText().trim();
        if (!arr.isEmpty()) {
            if (!parseDate(arr)) return "Arrival Date must be in yyyy-MM-dd format, or left blank.";
            if (LocalDate.parse(arr).isBefore(birthDate))
                return "Arrival Date cannot be earlier than Taxpayer Birth Date.";
        }

        for (int i = 0; i < idRows.size(); i++) {
            IdRow row = idRows.get(i);
            String label = idRows.size() > 1 ? " (ID #" + (i + 1) + ")" : "";
            if (row.fNumber.getText().trim().isEmpty())    return "ID Number is required" + label + ".";
            if (row.fType.getText().trim().isEmpty())      return "ID Type is required" + label + ".";
            if (row.fEffective.getText().trim().isEmpty()) return "ID Effective Date is required" + label + ".";
            if (!parseDate(row.fEffective.getText()))      return "ID Effective Date must be in yyyy-MM-dd format" + label + ".";
            String idExp = row.fExpiry.getText().trim();
            if (!idExp.isEmpty() && !parseDate(idExp))     return "ID Expiry Date must be in yyyy-MM-dd format, or left blank" + label + ".";
            if (!idExp.isEmpty() && LocalDate.parse(idExp).isBefore(LocalDate.parse(row.fEffective.getText().trim())))
                return "ID Expiry Date cannot be earlier than ID Effective Date" + label + ".";
        }
        // Duplicate ID numbers within this submission would violate the id_information PK.
        java.util.Set<String> seenIds = new java.util.HashSet<>();
        for (IdRow row : idRows) {
            String num = row.fNumber.getText().trim();
            if (!seenIds.add(num)) return "ID Number '" + num + "' is entered more than once - each ID must be unique.";
        }

        if (chkHasSpouse.isSelected()) {
            if (fSpouseName.getText().trim().isEmpty()) return "Spouse Name is required.";
        }

        return null;
    }

    private boolean parseDate(String s) {
        try { LocalDate.parse(s.trim()); return true; }
        catch (DateTimeParseException e) { return false; }
    }

    private boolean isEmail(String s) {
        return s.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }


    // Inserts across all 5 tables in one transaction: either the whole
    // registration is saved or nothing is.
    private void submit() {
        String error = validateFormFields();
        if (error != null) { UITheme.warn(this, error); return; }

        String regId = null;
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                regId = regDAO.nextRegistrationId(c);

                RegistrationDetails reg = new RegistrationDetails();
                reg.setRegistrationId(regId);
                reg.setTaxpayerType((String) cbTaxpayerType.getSelectedItem());
                reg.setPurpose(fPurpose.getText().trim());

                if (chkHasAgent.isSelected()) {
                    AgentInformation agent = new AgentInformation(
                        fAgentTin.getText().trim(), fAgentName.getText().trim(), fAgentRdo.getText().trim(),
                        fAgentAddress.getText().trim(), fAgentContact.getText().trim(), fAgentEmail.getText().trim(),
                        regId);
                    if (agentDAO.findByTin(agent.getAgentTin()) != null) {
                        UITheme.warn(this, "An agent with TIN '" + agent.getAgentTin() + "' already exists.\nUse a different TIN, or leave the agent section unchecked.");
                        c.rollback();
                        return;
                    }
                    reg.setAgentTin(agent.getAgentTin());
                    // Resolves the registration_details <-> agent_information
                    // circular FK inside the caller's transaction.
                    regDAO.insertWithAgent(c, reg, agent);
                } else {
                    regDAO.insert(c, reg);
                }

                TaxpayerInformation t = new TaxpayerInformation();
                t.setRegistrationId(regId);
                t.setNameCategory((String) cbNameCategory.getSelectedItem());
                t.setTaxpayerName(buildTaxpayerName());
                t.setPhilsysNumber(nullableText(fPhilsys));
                t.setBirthDate(LocalDate.parse(fTpBirthDate.getText().trim()));
                t.setBirthPlace(fTpBirthPlace.getText().trim());
                t.setLocalAddress(fTpLocalAddr.getText().trim());
                t.setGender((String) cbGender.getSelectedItem());
                t.setCivilStatus((String) cbCivilStatus.getSelectedItem());
                t.setContactNo(fTpContactNo.getText().trim());
                t.setEmail(fTpEmail.getText().trim());
                t.setMotherName(fMotherName.getText().trim());
                t.setFatherName(fFatherName.getText().trim());
                t.setForeignTin(nullableText(fForeignTin));
                t.setResidence(nullableText(fResidence));
                t.setForeignAddress(nullableText(fForeignAddr));
                String arr = fArrivalDate.getText().trim();
                t.setArrivalDate(arr.isEmpty() ? null : LocalDate.parse(arr));
                tpDAO.insert(c, t);

                for (IdRow row : idRows) {
                    String idExp = row.fExpiry.getText().trim();
                    IdInformation id = new IdInformation(
                        row.fNumber.getText().trim(), row.fType.getText().trim(),
                        LocalDate.parse(row.fEffective.getText().trim()),
                        idExp.isEmpty() ? null : LocalDate.parse(idExp),
                        regId);
                    idDAO.insert(c, id);
                }

                if (chkHasSpouse.isSelected()) {
                    String spouseId = spouseDAO.nextSpouseId(c);
                    SpouseInformation s = new SpouseInformation(
                        spouseId, (String) cbSpouseEmployment.getSelectedItem(), fSpouseName.getText().trim(),
                        nullableText(fSpouseTin), nullableText(fSpouseEmployerName), nullableText(fSpouseEmployerTin),
                        regId);
                    spouseDAO.insert(c, s);
                }

                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (Exception ex) {
            UITheme.error(this, "Could not save this registration:\n" + ex.getMessage() +
                "\n\nNothing was saved.");
            return;
        }

        UITheme.info(this, "Registration " + regId + " saved successfully.");
        resetForm();
    }

    private String buildTaxpayerName() {
        if ("Individual".equals(cbNameCategory.getSelectedItem())) {
            String last   = fLastName.getText().trim().toUpperCase();
            String first  = fFirstName.getText().trim().toUpperCase();
            String middle = fMiddleName.getText().trim().toUpperCase();
            return middle.isEmpty() ? last + ", " + first : last + ", " + first + " " + middle;
        }
        return fEntityName.getText().trim().toUpperCase();
    }

    private String nullableText(JTextField f) {
        String s = f.getText().trim();
        return s.isEmpty() ? null : s;
    }

    private void resetForm() {
        cbTaxpayerType.setSelectedIndex(0);
        fPurpose.setText("");

        chkHasAgent.setSelected(false);
        setFieldsEnabled(agentFieldsPanel, false);
        fAgentTin.setText(""); fAgentName.setText(""); fAgentRdo.setText("");
        fAgentAddress.setText(""); fAgentContact.setText(""); fAgentEmail.setText("");

        cbNameCategory.setSelectedIndex(0);
        nameCardLayout.show(nameCardPanel, "INDIVIDUAL");
        fLastName.setText(""); fFirstName.setText(""); fMiddleName.setText("");
        fEntityName.setText("");
        fPhilsys.setText(""); fTpBirthDate.setText(""); fTpBirthPlace.setText("");
        fTpLocalAddr.setText(""); fTpContactNo.setText(""); fTpEmail.setText("");
        fMotherName.setText(""); fFatherName.setText("");
        cbGender.setSelectedIndex(0); cbCivilStatus.setSelectedIndex(0);
        fForeignTin.setText(""); fResidence.setText(""); fForeignAddr.setText(""); fArrivalDate.setText("");

        resetIdRows();

        chkHasSpouse.setSelected(false);
        setFieldsEnabled(spouseFieldsPanel, false);
        fSpouseName.setText(""); cbSpouseEmployment.setSelectedIndex(0);
        fSpouseTin.setText(""); fSpouseEmployerName.setText(""); fSpouseEmployerTin.setText("");

        refreshRegistrationIdPreview();
        statusLabel.setText(" ");

        // Scroll back to the top of the form.
        SwingUtilities.invokeLater(() ->
            formScrollPane.getViewport().setViewPosition(new Point(0, 0)));
    }
}
