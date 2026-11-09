import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// registration_details and agent_information have a circular FK
// (registration.agent_tin -> agent, agent.registration_id -> registration).
// insertWithAgent() resolves that with FK checks toggled off for one
// transaction. Deletes cascade from registration_details down to taxpayer,
// id, spouse, and agent rows automatically per the schema.

class UserDAO {

    /** Looks up a user by username and checks the password match in Java rather than in SQL. */
    public User findByCredentials(String username, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                String storedPassword = rs.getString("password");
                if (!storedPassword.equals(password)) return null;
                return new User(rs.getString("username"), storedPassword,
                                 rs.getString("full_name"), rs.getBoolean("is_admin"));
            }
        }
    }

    public boolean exists(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}

class RegistrationDAO {

    /**
     * Generates the next registration_id in the format REG-XXXXXX.
     * Matches the data file pattern: REG-000001 … REG-000020.
     * SUBSTRING(registration_id, 5) extracts the numeric part
     * (MySQL is 1-indexed → position 5 is after "REG-").
     */
    public String nextRegistrationId() throws SQLException {
        String sql =
            "SELECT MAX(CAST(SUBSTRING(registration_id, 5) AS UNSIGNED)) " +
            "FROM registration_details";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int max = (rs.next() && rs.getObject(1) != null) ? rs.getInt(1) : 0;
            return String.format("REG-%06d", max + 1);
        }
    }

    /** All registrations, newest first. */
    public List<RegistrationDetails> findAll() throws SQLException {
        List<RegistrationDetails> list = new ArrayList<>();
        String sql = "SELECT * FROM registration_details ORDER BY reg_date DESC, registration_id";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapReg(rs));
        }
        return list;
    }

    public RegistrationDetails findById(String id) throws SQLException {
        String sql = "SELECT * FROM registration_details WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapReg(rs) : null;
            }
        }
    }

    public boolean existsById(String id) throws SQLException {
        String sql = "SELECT 1 FROM registration_details WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Plain insert — agent_tin must be NULL or the agent row must already exist.
     * For a new registration WITH an agent, use insertWithAgent() instead.
     */
    public void insert(RegistrationDetails r) throws SQLException {
        String sql =
            "INSERT INTO registration_details " +
            "(registration_id, agent_tin, reg_date, taxpayer_type, purpose) " +
            "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.getRegistrationId());
            setNullableStr(ps, 2, r.getAgentTin());
            // reg_date is always today — read-only from the user's perspective
            ps.setDate(3, Date.valueOf(LocalDate.now()));
            ps.setString(4, r.getTaxpayerType());
            ps.setString(5, r.getPurpose());
            ps.executeUpdate();
        }
    }

    /**
     * Atomically inserts registration_details + agent_information together
     * using a single connection with FK checks disabled momentarily.
     * This safely resolves the circular FK between the two tables.
     *
     * Insert order inside the transaction:
     *   1. Disable FK checks on this session
     *   2. INSERT registration_details  (agent_tin = agent's TIN)
     *   3. INSERT agent_information     (registration_id = reg ID)
     *   4. Re-enable FK checks
     *   5. Commit
     */
    public void insertWithAgent(RegistrationDetails r, AgentInformation a)
            throws SQLException {
        String sqlReg =
            "INSERT INTO registration_details " +
            "(registration_id, agent_tin, reg_date, taxpayer_type, purpose) " +
            "VALUES (?, ?, ?, ?, ?)";
        String sqlAgent =
            "INSERT INTO agent_information " +
            "(agent_tin, agent_name, agent_rdo, agent_address, " +
            " agent_contact, agent_email, registration_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Disable FK checks for this session only
                try (Statement st = c.createStatement()) {
                    st.execute("SET FOREIGN_KEY_CHECKS = 0");
                }

                try (PreparedStatement ps = c.prepareStatement(sqlReg)) {
                    ps.setString(1, r.getRegistrationId());
                    ps.setString(2, a.getAgentTin());   // store agent TIN immediately
                    ps.setDate  (3, Date.valueOf(LocalDate.now()));
                    ps.setString(4, r.getTaxpayerType());
                    ps.setString(5, r.getPurpose());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = c.prepareStatement(sqlAgent)) {
                    ps.setString(1, a.getAgentTin());
                    ps.setString(2, a.getAgentName());
                    ps.setString(3, a.getAgentRdo());
                    ps.setString(4, a.getAgentAddress());
                    ps.setString(5, a.getAgentContact());
                    ps.setString(6, a.getAgentEmail());
                    ps.setString(7, r.getRegistrationId());
                    ps.executeUpdate();
                }

                // Re-enable FK checks before committing
                try (Statement st = c.createStatement()) {
                    st.execute("SET FOREIGN_KEY_CHECKS = 1");
                }

                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void update(RegistrationDetails r) throws SQLException {
        // reg_date is intentionally excluded — it is read-only after creation
        String sql =
            "UPDATE registration_details " +
            "SET agent_tin=?, taxpayer_type=?, purpose=? " +
            "WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            setNullableStr(ps, 1, r.getAgentTin());
            ps.setString(2, r.getTaxpayerType());
            ps.setString(3, r.getPurpose());
            ps.setString(4, r.getRegistrationId());
            ps.executeUpdate();
        }
    }

    /**
     * Deletes a registration. Due to CASCADE rules in the schema, this also
     * removes all related: taxpayer_information, id_information,
     * spouse_information, and agent_information rows automatically.
     */
    public void delete(String id) throws SQLException {
        String sql = "DELETE FROM registration_details WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.executeUpdate();
        }
    }

    private RegistrationDetails mapReg(ResultSet rs) throws SQLException {
        RegistrationDetails r = new RegistrationDetails();
        r.setRegistrationId(rs.getString("registration_id"));
        r.setAgentTin(rs.getString("agent_tin"));
        Date d = rs.getDate("reg_date");
        r.setRegDate(d != null ? d.toLocalDate() : null);
        r.setTaxpayerType(rs.getString("taxpayer_type"));
        r.setPurpose(rs.getString("purpose"));
        return r;
    }

    static void setNullableStr(PreparedStatement ps, int i, String v) throws SQLException {
        if (v == null || v.isBlank()) ps.setNull(i, Types.VARCHAR);
        else ps.setString(i, v);
    }

    static void setNullableDate(PreparedStatement ps, int i, LocalDate d) throws SQLException {
        if (d == null) ps.setNull(i, Types.DATE);
        else ps.setDate(i, Date.valueOf(d));
    }
}

class AgentDAO {

    /** All agents, alphabetical by name — used by the standalone Agents table view. */
    public List<AgentInformation> findAll() throws SQLException {
        List<AgentInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM agent_information ORDER BY agent_name";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapAgent(rs));
        }
        return list;
    }

    public AgentInformation findByTin(String tin) throws SQLException {
        String sql = "SELECT * FROM agent_information WHERE agent_tin=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAgent(rs) : null;
            }
        }
    }

    public AgentInformation findByRegistrationId(String regId) throws SQLException {
        String sql = "SELECT * FROM agent_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapAgent(rs) : null;
            }
        }
    }

    /** Stand-alone insert — only call this when the registration row already exists. */
    public void insert(AgentInformation a) throws SQLException {
        String sql =
            "INSERT INTO agent_information " +
            "(agent_tin, agent_name, agent_rdo, agent_address, " +
            " agent_contact, agent_email, registration_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindAgent(ps, a);
            ps.executeUpdate();
        }
    }

    public void update(AgentInformation a) throws SQLException {
        String sql =
            "UPDATE agent_information " +
            "SET agent_name=?, agent_rdo=?, agent_address=?, " +
            "    agent_contact=?, agent_email=?, registration_id=? " +
            "WHERE agent_tin=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getAgentName());
            ps.setString(2, a.getAgentRdo());
            ps.setString(3, a.getAgentAddress());
            ps.setString(4, a.getAgentContact());
            ps.setString(5, a.getAgentEmail());
            ps.setString(6, a.getRegistrationId());
            ps.setString(7, a.getAgentTin());
            ps.executeUpdate();
        }
    }

    public void delete(String tin) throws SQLException {
        String sql = "DELETE FROM agent_information WHERE agent_tin=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tin);
            ps.executeUpdate();
        }
    }

    private void bindAgent(PreparedStatement ps, AgentInformation a) throws SQLException {
        ps.setString(1, a.getAgentTin());
        ps.setString(2, a.getAgentName());
        ps.setString(3, a.getAgentRdo());
        ps.setString(4, a.getAgentAddress());
        ps.setString(5, a.getAgentContact());
        ps.setString(6, a.getAgentEmail());
        ps.setString(7, a.getRegistrationId());
    }

    private AgentInformation mapAgent(ResultSet rs) throws SQLException {
        return new AgentInformation(
            rs.getString("agent_tin"),
            rs.getString("agent_name"),
            rs.getString("agent_rdo"),
            rs.getString("agent_address"),
            rs.getString("agent_contact"),
            rs.getString("agent_email"),
            rs.getString("registration_id")
        );
    }
}

class TaxpayerDAO {

    /** All taxpayers, alphabetical by name — used by the standalone Taxpayers table view. */
    public List<TaxpayerInformation> findAll() throws SQLException {
        List<TaxpayerInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM taxpayer_information ORDER BY taxpayer_name";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapTaxpayer(rs));
        }
        return list;
    }

    public TaxpayerInformation findByRegistrationId(String regId) throws SQLException {
        String sql = "SELECT * FROM taxpayer_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapTaxpayer(rs) : null;
            }
        }
    }

    public void insert(TaxpayerInformation t) throws SQLException {
        // Column order matches schema definition exactly:
        // registration_id, philsys_number, foreign_tin, residence, taxpayer_name,
        // name_category, birth_date, birth_place, local_address, foreign_address,
        // arrival_date, gender, civil_status, contact_no, email, mother_name, father_name
        String sql =
            "INSERT INTO taxpayer_information " +
            "(registration_id, philsys_number, foreign_tin, residence, taxpayer_name, " +
            " name_category, birth_date, birth_place, local_address, foreign_address, " +
            " arrival_date, gender, civil_status, contact_no, email, mother_name, father_name) " +
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindTaxpayer(ps, t, false);
            ps.executeUpdate();
        }
    }

    public void update(TaxpayerInformation t) throws SQLException {
        // registration_id is the PK/FK — it cannot change (edit mode locks it in UI)
        String sql =
            "UPDATE taxpayer_information SET " +
            " philsys_number=?, foreign_tin=?, residence=?, taxpayer_name=?, " +
            " name_category=?, birth_date=?, birth_place=?, local_address=?, " +
            " foreign_address=?, arrival_date=?, gender=?, civil_status=?, " +
            " contact_no=?, email=?, mother_name=?, father_name=? " +
            "WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindTaxpayer(ps, t, true);
            ps.executeUpdate();
        }
    }

    public void delete(String regId) throws SQLException {
        String sql = "DELETE FROM taxpayer_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            ps.executeUpdate();
        }
    }

    /**
     * Shared binder for INSERT and UPDATE.
     * forUpdate=false → registration_id at param 1  (INSERT order)
     * forUpdate=true  → registration_id at param 17 (WHERE clause)
     */
    private void bindTaxpayer(PreparedStatement ps, TaxpayerInformation t,
                               boolean forUpdate) throws SQLException {
        int o = forUpdate ? 0 : 1; // offset so shared params line up

        if (!forUpdate) ps.setString(1, t.getRegistrationId()); // INSERT: reg_id first

        RegistrationDAO.setNullableStr (ps, o + 1,  t.getPhilsysNumber());
        RegistrationDAO.setNullableStr (ps, o + 2,  t.getForeignTin());
        RegistrationDAO.setNullableStr (ps, o + 3,  t.getResidence());
        ps.setString                   (     o + 4,  t.getTaxpayerName());
        ps.setString                   (     o + 5,  t.getNameCategory());
        ps.setDate                     (     o + 6,  Date.valueOf(t.getBirthDate()));
        ps.setString                   (     o + 7,  t.getBirthPlace());
        ps.setString                   (     o + 8,  t.getLocalAddress());
        RegistrationDAO.setNullableStr (ps, o + 9,  t.getForeignAddress());
        RegistrationDAO.setNullableDate(ps, o + 10, t.getArrivalDate());
        ps.setString                   (     o + 11, t.getGender());
        ps.setString                   (     o + 12, t.getCivilStatus());
        ps.setString                   (     o + 13, t.getContactNo());
        ps.setString                   (     o + 14, t.getEmail());
        ps.setString                   (     o + 15, t.getMotherName());
        ps.setString                   (     o + 16, t.getFatherName());

        if (forUpdate) ps.setString(17, t.getRegistrationId()); // UPDATE: reg_id last (WHERE)
    }

    private TaxpayerInformation mapTaxpayer(ResultSet rs) throws SQLException {
        TaxpayerInformation t = new TaxpayerInformation();
        t.setRegistrationId(rs.getString("registration_id"));
        t.setPhilsysNumber (rs.getString("philsys_number"));
        t.setForeignTin    (rs.getString("foreign_tin"));
        t.setResidence     (rs.getString("residence"));
        t.setTaxpayerName  (rs.getString("taxpayer_name"));
        t.setNameCategory  (rs.getString("name_category"));
        Date bd = rs.getDate("birth_date");
        t.setBirthDate     (bd != null ? bd.toLocalDate() : null);
        t.setBirthPlace    (rs.getString("birth_place"));
        t.setLocalAddress  (rs.getString("local_address"));
        t.setForeignAddress(rs.getString("foreign_address"));
        Date ad = rs.getDate("arrival_date");
        t.setArrivalDate   (ad != null ? ad.toLocalDate() : null);
        t.setGender        (rs.getString("gender"));
        t.setCivilStatus   (rs.getString("civil_status"));
        t.setContactNo     (rs.getString("contact_no"));
        t.setEmail         (rs.getString("email"));
        t.setMotherName    (rs.getString("mother_name"));
        t.setFatherName    (rs.getString("father_name"));
        return t;
    }
}

class IdInformationDAO {

    /** All ID documents, newest effective date first — used by the standalone IDs table view. */
    public List<IdInformation> findAll() throws SQLException {
        List<IdInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM id_information ORDER BY id_effective DESC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapId(rs));
        }
        return list;
    }

    public List<IdInformation> findByRegistrationId(String regId) throws SQLException {
        List<IdInformation> list = new ArrayList<>();
        String sql =
            "SELECT * FROM id_information " +
            "WHERE registration_id=? ORDER BY id_effective DESC";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapId(rs));
            }
        }
        return list;
    }

    public void insert(IdInformation id) throws SQLException {
        String sql =
            "INSERT INTO id_information " +
            "(id_number, id_type, id_effective, id_expiry, registration_id) " +
            "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindId(ps, id);
            ps.executeUpdate();
        }
    }

    public void update(IdInformation id) throws SQLException {
        String sql =
            "UPDATE id_information " +
            "SET id_type=?, id_effective=?, id_expiry=?, registration_id=? " +
            "WHERE id_number=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id.getIdType());
            ps.setDate  (2, Date.valueOf(id.getIdEffective()));
            RegistrationDAO.setNullableDate(ps, 3, id.getIdExpiry());
            ps.setString(4, id.getRegistrationId());
            ps.setString(5, id.getIdNumber());
            ps.executeUpdate();
        }
    }

    public void delete(String idNumber) throws SQLException {
        String sql = "DELETE FROM id_information WHERE id_number=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, idNumber);
            ps.executeUpdate();
        }
    }

    /** Removes all IDs for a registration — used before re-inserting on update. */
    public void deleteByRegistrationId(String regId) throws SQLException {
        String sql = "DELETE FROM id_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            ps.executeUpdate();
        }
    }

    private void bindId(PreparedStatement ps, IdInformation id) throws SQLException {
        ps.setString(1, id.getIdNumber());
        ps.setString(2, id.getIdType());
        ps.setDate  (3, Date.valueOf(id.getIdEffective()));
        RegistrationDAO.setNullableDate(ps, 4, id.getIdExpiry());
        ps.setString(5, id.getRegistrationId());
    }

    private IdInformation mapId(ResultSet rs) throws SQLException {
        IdInformation id = new IdInformation();
        id.setIdNumber      (rs.getString("id_number"));
        id.setIdType        (rs.getString("id_type"));
        Date ef = rs.getDate("id_effective");
        id.setIdEffective   (ef != null ? ef.toLocalDate() : null);
        Date ex = rs.getDate("id_expiry");
        id.setIdExpiry      (ex != null ? ex.toLocalDate() : null);
        id.setRegistrationId(rs.getString("registration_id"));
        return id;
    }
}

class SpouseDAO {

    /** All spouse records, alphabetical by name — used by the standalone Spouses table view. */
    public List<SpouseInformation> findAll() throws SQLException {
        List<SpouseInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM spouse_information ORDER BY spouse_name";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapSpouse(rs));
        }
        return list;
    }

    /** Lookup by the true primary key (spouse_id) — used by the standalone table's Edit dialog. */
    public SpouseInformation findBySpouseId(String spouseId) throws SQLException {
        String sql = "SELECT * FROM spouse_information WHERE spouse_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, spouseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSpouse(rs) : null;
            }
        }
    }

    /** Deletes a single spouse record by its primary key (spouse_id). */
    public void deleteBySpouseId(String spouseId) throws SQLException {
        String sql = "DELETE FROM spouse_information WHERE spouse_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, spouseId);
            ps.executeUpdate();
        }
    }

    public SpouseInformation findByRegistrationId(String regId) throws SQLException {
        String sql = "SELECT * FROM spouse_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapSpouse(rs) : null;
            }
        }
    }

    public void insert(SpouseInformation s) throws SQLException {
        String sql =
            "INSERT INTO spouse_information " +
            "(spouse_id, spouse_employment, spouse_name, spouse_tin, " +
            " spouse_employer_name, spouse_employer_tin, registration_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindSpouse(ps, s);
            ps.executeUpdate();
        }
    }

    public void update(SpouseInformation s) throws SQLException {
        // Always UPDATE using the true PK (spouse_id), never the FK.
        // registration_id is a FK and is intentionally excluded from SET —
        // a spouse record cannot be re-assigned to a different registration.
        String sql =
            "UPDATE spouse_information " +
            "SET spouse_employment=?, spouse_name=?, spouse_tin=?, " +
            "    spouse_employer_name=?, spouse_employer_tin=? " +
            "WHERE spouse_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getSpouseEmployment());
            ps.setString(2, s.getSpouseName());
            RegistrationDAO.setNullableStr(ps, 3, s.getSpouseTin());
            RegistrationDAO.setNullableStr(ps, 4, s.getSpouseEmployerName());
            RegistrationDAO.setNullableStr(ps, 5, s.getSpouseEmployerTin());
            ps.setString(6, s.getSpouseId());   // WHERE uses PK, not FK
            ps.executeUpdate();
        }
    }

    public void delete(String regId) throws SQLException {
        String sql = "DELETE FROM spouse_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            ps.executeUpdate();
        }
    }

    /**
     * Generates the next spouse_id in the format SP-XXXXXX.
     * Data sample: SP-000001 … SP-000010, so SUBSTRING(spouse_id, 4) extracts
     * the numeric part (1-indexed in MySQL → position 4 = after "SP-").
     */
    public String nextSpouseId() throws SQLException {
        String sql =
            "SELECT MAX(CAST(SUBSTRING(spouse_id, 4) AS UNSIGNED)) " +
            "FROM spouse_information";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int max = (rs.next() && rs.getObject(1) != null) ? rs.getInt(1) : 0;
            return String.format("SP-%06d", max + 1);
        }
    }

    private void bindSpouse(PreparedStatement ps, SpouseInformation s) throws SQLException {
        ps.setString(1, s.getSpouseId());
        ps.setString(2, s.getSpouseEmployment());
        ps.setString(3, s.getSpouseName());
        RegistrationDAO.setNullableStr(ps, 4, s.getSpouseTin());
        RegistrationDAO.setNullableStr(ps, 5, s.getSpouseEmployerName());
        RegistrationDAO.setNullableStr(ps, 6, s.getSpouseEmployerTin());
        ps.setString(7, s.getRegistrationId());
    }

    private SpouseInformation mapSpouse(ResultSet rs) throws SQLException {
        return new SpouseInformation(
            rs.getString("spouse_id"),
            rs.getString("spouse_employment"),
            rs.getString("spouse_name"),
            rs.getString("spouse_tin"),
            rs.getString("spouse_employer_name"),
            rs.getString("spouse_employer_tin"),
            rs.getString("registration_id")
        );
    }
}
