import java.time.LocalDate;

class User {
    private String username;   // PK  VARCHAR(30)
    private String password;   // VARCHAR(60), plaintext per spec
    private String fullName;   // VARCHAR(70)
    private boolean admin;     // TINYINT(1)

    public User() {}

    public User(String username, String password, String fullName, boolean admin) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.admin = admin;
    }

    public String  getUsername()         { return username; }
    public void    setUsername(String v) { username = v; }
    public String  getPassword()         { return password; }
    public void    setPassword(String v) { password = v; }
    public String  getFullName()         { return fullName; }
    public void    setFullName(String v) { fullName = v; }
    public boolean isAdmin()             { return admin; }
    public void    setAdmin(boolean v)   { admin = v; }

    @Override public String toString() { return username; }
}

class RegistrationDetails {
    private String    registrationId; // PK  VARCHAR(10)
    private String    agentTin;       // FK  VARCHAR(15) nullable
    private LocalDate regDate;        // DATE — always today on insert (read-only)
    private String    taxpayerType;   // CHECK: Filipino Citizen | Foreign National |
                                      //        One-time Filipino | One-time Foreign |
                                      //        Passive Income | Estate
    private String    purpose;        // VARCHAR(20)

    public RegistrationDetails() {}

    public String    getRegistrationId()          { return registrationId; }
    public void      setRegistrationId(String v)  { registrationId = v; }
    public String    getAgentTin()                { return agentTin; }
    public void      setAgentTin(String v)        { agentTin = v; }
    public LocalDate getRegDate()                 { return regDate; }
    public void      setRegDate(LocalDate v)      { regDate = v; }
    public String    getTaxpayerType()            { return taxpayerType; }
    public void      setTaxpayerType(String v)    { taxpayerType = v; }
    public String    getPurpose()                 { return purpose; }
    public void      setPurpose(String v)         { purpose = v; }

    @Override public String toString() { return registrationId; }
}

class AgentInformation {
    private String agentTin;        // PK  VARCHAR(15)
    private String agentName;       // VARCHAR(70)
    private String agentRdo;        // VARCHAR(3)   RDO code 001-126
    private String agentAddress;    // VARCHAR(150)
    private String agentContact;    // VARCHAR(15)
    private String agentEmail;      // VARCHAR(40)
    private String registrationId;  // FK → registration_details VARCHAR(10)

    public AgentInformation() {}

    public AgentInformation(String agentTin, String agentName, String agentRdo,
                             String agentAddress, String agentContact,
                             String agentEmail,   String registrationId) {
        this.agentTin       = agentTin;
        this.agentName      = agentName;
        this.agentRdo       = agentRdo;
        this.agentAddress   = agentAddress;
        this.agentContact   = agentContact;
        this.agentEmail     = agentEmail;
        this.registrationId = registrationId;
    }

    public String getAgentTin()               { return agentTin; }
    public void   setAgentTin(String v)       { agentTin = v; }
    public String getAgentName()              { return agentName; }
    public void   setAgentName(String v)      { agentName = v; }
    public String getAgentRdo()               { return agentRdo; }
    public void   setAgentRdo(String v)       { agentRdo = v; }
    public String getAgentAddress()           { return agentAddress; }
    public void   setAgentAddress(String v)   { agentAddress = v; }
    public String getAgentContact()           { return agentContact; }
    public void   setAgentContact(String v)   { agentContact = v; }
    public String getAgentEmail()             { return agentEmail; }
    public void   setAgentEmail(String v)     { agentEmail = v; }
    public String getRegistrationId()         { return registrationId; }
    public void   setRegistrationId(String v) { registrationId = v; }

    @Override public String toString() { return agentName + " (" + agentTin + ")"; }
}

class TaxpayerInformation {
    private String    registrationId; // PK + FK → registration_details VARCHAR(10)
    private String    philsysNumber;  // VARCHAR(19) UNIQUE nullable
    private String    foreignTin;     // VARCHAR(20) nullable
    private String    residence;      // VARCHAR(150) nullable — foreign applicants only
    private String    taxpayerName;   // VARCHAR(70)
    private String    nameCategory;   // CHECK: Individual | Non-Individual | Estate
    private LocalDate birthDate;      // DATE
    private String    birthPlace;     // VARCHAR(150)
    private String    localAddress;   // VARCHAR(150)
    private String    foreignAddress; // VARCHAR(150) nullable
    private LocalDate arrivalDate;    // DATE nullable — foreign applicants only
    private String    gender;         // CHAR(1) CHECK: M | F | I
    private String    civilStatus;    // CHAR(1) CHECK: S | M | W | L
    private String    contactNo;      // VARCHAR(15)
    private String    email;          // VARCHAR(40)
    private String    motherName;     // VARCHAR(70)
    private String    fatherName;     // VARCHAR(70)

    public TaxpayerInformation() {}

    public String    getRegistrationId()           { return registrationId; }
    public void      setRegistrationId(String v)   { registrationId = v; }
    public String    getPhilsysNumber()            { return philsysNumber; }
    public void      setPhilsysNumber(String v)    { philsysNumber = v; }
    public String    getForeignTin()               { return foreignTin; }
    public void      setForeignTin(String v)       { foreignTin = v; }
    public String    getResidence()                { return residence; }
    public void      setResidence(String v)        { residence = v; }
    public String    getTaxpayerName()             { return taxpayerName; }
    public void      setTaxpayerName(String v)     { taxpayerName = v; }
    public String    getNameCategory()             { return nameCategory; }
    public void      setNameCategory(String v)     { nameCategory = v; }
    public LocalDate getBirthDate()                { return birthDate; }
    public void      setBirthDate(LocalDate v)     { birthDate = v; }
    public String    getBirthPlace()               { return birthPlace; }
    public void      setBirthPlace(String v)       { birthPlace = v; }
    public String    getLocalAddress()             { return localAddress; }
    public void      setLocalAddress(String v)     { localAddress = v; }
    public String    getForeignAddress()           { return foreignAddress; }
    public void      setForeignAddress(String v)   { foreignAddress = v; }
    public LocalDate getArrivalDate()              { return arrivalDate; }
    public void      setArrivalDate(LocalDate v)   { arrivalDate = v; }
    public String    getGender()                   { return gender; }
    public void      setGender(String v)           { gender = v; }
    public String    getCivilStatus()              { return civilStatus; }
    public void      setCivilStatus(String v)      { civilStatus = v; }
    public String    getContactNo()                { return contactNo; }
    public void      setContactNo(String v)        { contactNo = v; }
    public String    getEmail()                    { return email; }
    public void      setEmail(String v)            { email = v; }
    public String    getMotherName()               { return motherName; }
    public void      setMotherName(String v)       { motherName = v; }
    public String    getFatherName()               { return fatherName; }
    public void      setFatherName(String v)       { fatherName = v; }
}

class IdInformation {
    private String    idNumber;       // PK  VARCHAR(20)
    private String    idType;         // VARCHAR(30)
    private LocalDate idEffective;    // DATE
    private LocalDate idExpiry;       // DATE nullable
    private String    registrationId; // FK → registration_details VARCHAR(10)

    public IdInformation() {}

    public IdInformation(String idNumber, String idType,
                          LocalDate idEffective, LocalDate idExpiry,
                          String registrationId) {
        this.idNumber       = idNumber;
        this.idType         = idType;
        this.idEffective    = idEffective;
        this.idExpiry       = idExpiry;
        this.registrationId = registrationId;
    }

    public String    getIdNumber()               { return idNumber; }
    public void      setIdNumber(String v)       { idNumber = v; }
    public String    getIdType()                 { return idType; }
    public void      setIdType(String v)         { idType = v; }
    public LocalDate getIdEffective()            { return idEffective; }
    public void      setIdEffective(LocalDate v) { idEffective = v; }
    public LocalDate getIdExpiry()               { return idExpiry; }
    public void      setIdExpiry(LocalDate v)    { idExpiry = v; }
    public String    getRegistrationId()         { return registrationId; }
    public void      setRegistrationId(String v) { registrationId = v; }

    @Override public String toString() { return idType + " - " + idNumber; }
}

class SpouseInformation {
    private String spouseId;            // PK  VARCHAR(10)  format: SP-XXXXXX
    private String spouseEmployment;    // CHECK: Unemployed | Employed-Locally |
                                        //        Employed-Abroad | Engaged in Business
    private String spouseName;          // VARCHAR(70)
    private String spouseTin;           // VARCHAR(15) nullable
    private String spouseEmployerName;  // VARCHAR(70) nullable
    private String spouseEmployerTin;   // VARCHAR(15) nullable
    private String registrationId;      // FK + identifying → registration_details VARCHAR(10)
                                        // ERD: solid+dashed underline (PK+FK notation)
                                        // Schema: spouse_id is the sole PK; registration_id
                                        // is a mandatory FK (one spouse per registration)

    public SpouseInformation() {}

    public SpouseInformation(String spouseId, String spouseEmployment, String spouseName,
                              String spouseTin, String spouseEmployerName,
                              String spouseEmployerTin, String registrationId) {
        this.spouseId           = spouseId;
        this.spouseEmployment   = spouseEmployment;
        this.spouseName         = spouseName;
        this.spouseTin          = spouseTin;
        this.spouseEmployerName = spouseEmployerName;
        this.spouseEmployerTin  = spouseEmployerTin;
        this.registrationId     = registrationId;
    }

    public String getSpouseId()                   { return spouseId; }
    public void   setSpouseId(String v)           { spouseId = v; }
    public String getSpouseEmployment()           { return spouseEmployment; }
    public void   setSpouseEmployment(String v)   { spouseEmployment = v; }
    public String getSpouseName()                 { return spouseName; }
    public void   setSpouseName(String v)         { spouseName = v; }
    public String getSpouseTin()                  { return spouseTin; }
    public void   setSpouseTin(String v)          { spouseTin = v; }
    public String getSpouseEmployerName()         { return spouseEmployerName; }
    public void   setSpouseEmployerName(String v) { spouseEmployerName = v; }
    public String getSpouseEmployerTin()          { return spouseEmployerTin; }
    public void   setSpouseEmployerTin(String v)  { spouseEmployerTin = v; }
    public String getRegistrationId()             { return registrationId; }
    public void   setRegistrationId(String v)     { registrationId = v; }
}
