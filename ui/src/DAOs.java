import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// registration_details and agent_information have a circular FK
// (registration.agent_tin -> agent, agent.registration_id -> registration).
// insertWithAgent() resolves that with FK checks toggled off for one
// transaction. Deletes cascade from registration_details down to taxpayer,
// id, spouse, and agent rows automatically per the schema.

class UserDAO {

    public enum LoginStatus { OK, BAD_CREDENTIALS, LOCKED }

    public static final class LoginResult {
        public final LoginStatus status;
        public final User user;
        public LoginResult(LoginStatus s, User u) { status = s; user = u; }
    }

    private static final int MAX_ATTEMPTS = 5;

    /**
     * Authenticates case-sensitively against the stored PBKDF2 hash and keeps the
     * failure count in the database, so restarting the app does not reset the lockout.
     * Five consecutive failures lock the account for five minutes.
     */
    public LoginResult login(String username, String password) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                LoginResult result = login(c, username, password);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private LoginResult login(Connection c, String username, String password)
            throws SQLException {
        // FOR UPDATE serializes concurrent attempts on the same account.
        String sql =
            "SELECT *, (locked_until IS NOT NULL AND locked_until > NOW()) AS is_locked " +
            "FROM users WHERE BINARY username = ? FOR UPDATE";
        boolean found = false, locked = false, admin = false;
        int failed = 0;
        String stored = null, fullName = null;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    found    = true;
                    locked   = rs.getBoolean("is_locked");
                    stored   = rs.getString("password");
                    fullName = rs.getString("full_name");
                    admin    = rs.getBoolean("is_admin");
                    failed   = rs.getInt("failed_attempts");
                }
            }
        }

        // Unknown username: same answer as a bad password, nothing to increment.
        if (!found) {
            System.err.println("Login failed for user: " + username);
            return new LoginResult(LoginStatus.BAD_CREDENTIALS, null);
        }
        if (locked) {
            System.err.println("Login failed for user: " + username);
            return new LoginResult(LoginStatus.LOCKED, null);
        }
        if (!PasswordHash.verify(password, stored)) {
            System.err.println("Login failed for user: " + username);
            int attempts = failed + 1;
            if (attempts >= MAX_ATTEMPTS) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET failed_attempts=0, " +
                        "locked_until=NOW() + INTERVAL 5 MINUTE WHERE BINARY username=?")) {
                    ps.setString(1, username);
                    ps.executeUpdate();
                }
                return new LoginResult(LoginStatus.LOCKED, null);
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE users SET failed_attempts=? WHERE BINARY username=?")) {
                ps.setInt(1, attempts);
                ps.setString(2, username);
                ps.executeUpdate();
            }
            return new LoginResult(LoginStatus.BAD_CREDENTIALS, null);
        }

        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET failed_attempts=0, locked_until=NULL " +
                "WHERE BINARY username=?")) {
            ps.setString(1, username);
            ps.executeUpdate();
        }
        return new LoginResult(LoginStatus.OK, new User(username, stored, fullName, admin));
    }

    /** Kept for callers that only need the user (LoginDialog is moving to login()). */
    public User findByCredentials(String username, String password) throws SQLException {
        LoginResult result = login(username, password);
        return result.status == LoginStatus.OK ? result.user : null;
    }

    public boolean exists(String username) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE BINARY username = ?";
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
     * Allocates the next registration_id (REG-XXXXXX) from the id_sequence table.
     * A dedicated sequence never reuses a deleted ID and is safe under concurrent submits.
     */
    public String nextRegistrationId() throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            return nextRegistrationId(c);
        }
    }

    String nextRegistrationId(Connection c) throws SQLException {
        return String.format("REG-%06d", nextSequence(c, "registration"));
    }

    /** Atomically bumps seq_name on the caller's connection and returns the new value. */
    static int nextSequence(Connection c, String seqName) throws SQLException {
        String sql =
            "UPDATE id_sequence SET next_val = LAST_INSERT_ID(next_val + 1) " +
            "WHERE seq_name = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, seqName);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("id_sequence row missing for " + seqName);
            }
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT LAST_INSERT_ID()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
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
        try (Connection c = DBConnection.getConnection()) {
            insert(c, r);
        }
    }

    void insert(Connection c, RegistrationDetails r) throws SQLException {
        insertRegistration(c, r, r.getAgentTin());
    }

    private void insertRegistration(Connection c, RegistrationDetails r, String agentTin)
            throws SQLException {
        String sql =
            "INSERT INTO registration_details " +
            "(registration_id, agent_tin, reg_date, taxpayer_type, purpose) " +
            "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, r.getRegistrationId());
            setNullableStr(ps, 2, agentTin);
            // reg_date is always today — read-only from the user's perspective
            ps.setDate(3, Date.valueOf(LocalDate.now()));
            ps.setString(4, r.getTaxpayerType());
            ps.setString(5, r.getPurpose());
            ps.executeUpdate();
        }
    }

    /**
     * Inserts registration_details + agent_information together using one
     * connection with FK checks disabled momentarily (circular FK).
     * Commits on success, rolls back on failure.
     */
    public void insertWithAgent(RegistrationDetails r, AgentInformation a)
            throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                insertWithAgent(c, r, a);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /**
     * Same two inserts on the caller's connection. Does not commit, roll back,
     * close, or change auto-commit: the caller owns the transaction.
     */
    void insertWithAgent(Connection c, RegistrationDetails r, AgentInformation a)
            throws SQLException {
        String sqlAgent =
            "INSERT INTO agent_information " +
            "(agent_tin, agent_name, agent_rdo, agent_address, " +
            " agent_contact, agent_email, registration_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";

        // Disable FK checks for this session only
        try (Statement st = c.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS = 0");
        }
        try {
            insertRegistration(c, r, a.getAgentTin());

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
        } finally {
            try (Statement st = c.createStatement()) {
                st.execute("SET FOREIGN_KEY_CHECKS = 1");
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "registration update affected 0 rows (stale or missing record)");
            }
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "registration delete affected 0 rows (stale or missing record)");
            }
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException("agent update affected 0 rows (stale or missing record)");
            }
        }
    }

    public void delete(String tin) throws SQLException {
        String sql = "DELETE FROM agent_information WHERE agent_tin=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tin);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("agent delete affected 0 rows (stale or missing record)");
            }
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
        try (Connection c = DBConnection.getConnection()) {
            insert(c, t);
        }
    }

    void insert(Connection c, TaxpayerInformation t) throws SQLException {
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
        try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "taxpayer update affected 0 rows (stale or missing record)");
            }
        }
    }

    public void delete(String regId) throws SQLException {
        String sql = "DELETE FROM taxpayer_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "taxpayer delete affected 0 rows (stale or missing record)");
            }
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
        RegistrationDAO.setNullableDate(ps, o + 6,  t.getBirthDate());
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
        try (Connection c = DBConnection.getConnection()) {
            insert(c, id);
        }
    }

    void insert(Connection c, IdInformation id) throws SQLException {
        String sql =
            "INSERT INTO id_information " +
            "(id_number, id_type, id_effective, id_expiry, registration_id) " +
            "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            RegistrationDAO.setNullableDate(ps, 2, id.getIdEffective());
            RegistrationDAO.setNullableDate(ps, 3, id.getIdExpiry());
            ps.setString(4, id.getRegistrationId());
            ps.setString(5, id.getIdNumber());
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "ID update affected 0 rows (stale or missing record)");
            }
        }
    }

    public void delete(String idNumber) throws SQLException {
        String sql = "DELETE FROM id_information WHERE id_number=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, idNumber);
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "ID delete affected 0 rows (stale or missing record)");
            }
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
        RegistrationDAO.setNullableDate(ps, 3, id.getIdEffective());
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "spouse delete affected 0 rows (stale or missing record)");
            }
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
        try (Connection c = DBConnection.getConnection()) {
            insert(c, s);
        }
    }

    void insert(Connection c, SpouseInformation s) throws SQLException {
        String sql =
            "INSERT INTO spouse_information " +
            "(spouse_id, spouse_employment, spouse_name, spouse_tin, " +
            " spouse_employer_name, spouse_employer_tin, registration_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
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
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "spouse update affected 0 rows (stale or missing record)");
            }
        }
    }

    public void delete(String regId) throws SQLException {
        String sql = "DELETE FROM spouse_information WHERE registration_id=?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, regId);
            if (ps.executeUpdate() == 0) {
                throw new SQLException(
                    "spouse delete affected 0 rows (stale or missing record)");
            }
        }
    }

    /**
     * Allocates the next spouse_id (SP-XXXXXX) from the id_sequence table.
     * The sequence never reuses a deleted ID and is safe under concurrent submits.
     */
    public String nextSpouseId() throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            return nextSpouseId(c);
        }
    }

    String nextSpouseId(Connection c) throws SQLException {
        return String.format("SP-%06d", RegistrationDAO.nextSequence(c, "spouse"));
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

/**
 * PBKDF2WithHmacSHA256 password hashing.
 * Stored format: pbkdf2$&lt;iterations&gt;$&lt;base64 salt&gt;$&lt;base64 hash&gt;
 * Plaintext passwords are never accepted.
 */
final class PasswordHash {

    private static final int    ITERATIONS = 210000;
    private static final int    SALT_BYTES = 16;
    private static final int    KEY_BITS   = 256;
    private static final String PREFIX     = "pbkdf2$";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHash() {}

    static String hash(String pw) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(pw, salt, ITERATIONS, KEY_BITS);
        return PREFIX + ITERATIONS + "$" +
               Base64.getEncoder().encodeToString(salt) + "$" +
               Base64.getEncoder().encodeToString(key);
    }

    static boolean verify(String pw, String stored) {
        if (pw == null || stored == null) return false;
        String[] parts = stored.split("\\$");
        if (parts.length != 4 || !"pbkdf2".equals(parts[0])) return false;
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt     = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            if (iterations <= 0 || salt.length == 0 || expected.length == 0) return false;
            byte[] actual = derive(pw, salt, iterations, expected.length * 8);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException ex) {
            return false; // malformed base64 or iteration count
        }
    }

    private static byte[] derive(String pw, byte[] salt, int iterations, int bits) {
        try {
            SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return f.generateSecret(new PBEKeySpec(pw.toCharArray(), salt, iterations, bits))
                    .getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("PBKDF2WithHmacSHA256 unavailable", ex);
        }
    }
}
