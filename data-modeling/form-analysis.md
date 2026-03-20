# Form Analysis: BIR Form 1904

This document traces every field on BIR Form 1904 (January 2024, ENCS) to a decision — either included in the schema or explicitly excluded. All architectural decisions are justified below.

---

## I. Included Variables (Logical Schema)

The system is organized around five entities in Third Normal Form (3NF):

**1. Taxpayer_Info**
`tin_id`, `last_name`, `first_name`, `middle_name`, `suffix`, `mother_name`, `father_name`, `gender`, `civil_status`, `birth_date`, `birth_place`, `local_address`, `contact_no`, `email`

**2. ID_Information**
`id_number`, `tin_id` (FK), `id_type`, `id_effective`, `id_expiry`

**3. Registration_Details**
`reg_id`, `tin_id` (FK), `agent_tin` (FK), `reg_date`, `rdo_code`, `taxpayer_type`, `purpose`

**4. Agent_Information**
`agent_tin`, `agent_name`, `agent_rdo`, `agent_address`, `agent_contact`, `agent_email`

**5. Spouse_Information**
`spouse_tin`, `tin_id` (FK), `spouse_name`, `employment`

---

## II. Full Field Coverage Table

| Field # | BIR Form Label | Decision | Schema Mapping / Justification |
| --- | --- | --- | --- |
| 1 | Date of Registration | **Included** | `reg_date` in `Registration_Details` |
| 2 | PhilSys Card Number (PCN) | **Excluded** | See Section III.1 |
| 3 | RDO Code | **Included** | `rdo_code` in `Registration_Details` |
| 4 | Taxpayer Type | **Included** | `taxpayer_type` in `Registration_Details` |
| 5 | Foreign TIN | **Excluded** | See Section III.2 |
| 6 | Country of Residence | **Excluded** | See Section III.3 |
| 7A–7C | Taxpayer's Name | **Included** | `last_name`, `first_name`, `middle_name`, `suffix` in `Taxpayer_Info` |
| 8 | Date of Birth / Organization | **Included** | `birth_date` in `Taxpayer_Info` |
| 9 | Place of Birth | **Included** | `birth_place` in `Taxpayer_Info` |
| 10 | Local Residence Address | **Included** | `local_address` in `Taxpayer_Info` (see Section IV.2) |
| 11 | Principal Foreign Address | **Excluded** | See Section III.4 |
| 12 | Municipality Code | **Excluded** | See Section III.6 |
| 13 | Date of Arrival in the Philippines | **Excluded** | See Section III.5 |
| 14 | Gender | **Included** | `gender` in `Taxpayer_Info` |
| 15 | Civil Status | **Included** | `civil_status` in `Taxpayer_Info` |
| 16 | Contact Number | **Included** | `contact_no` in `Taxpayer_Info` |
| 17 | Official Email Address | **Included** | `email` in `Taxpayer_Info` |
| 18 | Mother's Maiden Name | **Included** | `mother_name` in `Taxpayer_Info` (see Section III.7) |
| 19 | Father's Name | **Included** | `father_name` in `Taxpayer_Info` (see Section III.7) |
| 20 | Identification Details | **Included** | `id_type`, `id_number`, `id_effective`, `id_expiry` in `ID_Information`. Separated into a child table to handle the multi-valued repeating group (one taxpayer may present multiple IDs). |
| 21 | Spouse Employment Status | **Included** | `employment` in `Spouse_Information` |
| 22 | Spouse Name | **Included** | `spouse_name` in `Spouse_Information` |
| 23 | Spouse TIN | **Included** | `spouse_tin` (PK) in `Spouse_Information` |
| 24 | Spouse Employer's Name | **Excluded** | See Section III.8 |
| 25 | Spouse Employer's TIN | **Excluded** | See Section III.8 |
| 26 | Purpose of TIN Application | **Included** | `purpose` in `Registration_Details` |
| 27 | Agent / Withholding Agent TIN | **Included** | `agent_tin` in `Agent_Information`; FK on `Registration_Details` |
| 28 | Agent RDO Code | **Included** | `agent_rdo` in `Agent_Information` |
| 29 | Agent Name and Address | **Included** | `agent_name`, `agent_address` in `Agent_Information` |
| 30–32 | Agent Registered Address, Contact, Email | **Included** | `agent_address`, `agent_contact`, `agent_email` in `Agent_Information` |
| 33 | BIR Receiving Stamp / Declaration | **Excluded** | Physical/procedural field completed by BIR staff at the receiving window. Not part of applicant-submitted data and not persisted in the system. |

---

## III. Excluded Attributes — Detailed Justification

### 1. PhilSys Card Number (Field 2)
Rejected because the `ID_Information` table already captures the National ID (PhilID/ePhilID) as a generic entry under `id_type`. Creating a dedicated column would produce excessive null values for all registrants using other ID types, violating the principle of data minimization.

### 2. Foreign TIN (Field 5)
Excluded because the system scope covers domestic BIR registration only. A Foreign TIN is relevant only when a foreign national is establishing tax treaty relief or cross-border obligations — use cases outside the scope of this Form 1904 registration database. Storing it would produce near-universal null values for the majority of registrant types (E.O. 98, One-Time Taxpayer, Estate) and introduces no administrative utility within local RDO jurisdiction.

### 3. Country of Residence (Field 6)
Excluded because the system assumes local tax residency for RDO jurisdiction assignment. This field is only relevant for non-resident foreign nationals, making it inapplicable to the majority of registrant types in scope.

### 4. Principal Foreign Address (Field 11)
Identified as a transitive dependency relative to Country of Residence, which is itself excluded. It does not affect local tax liability, RDO assignment, or BIR administrative processing.

### 5. Date of Arrival in the Philippines (Field 13)
Rejected as a transactional immigration detail rather than a permanent identity attribute. It is not used in BIR registration processing for the taxpayer types in scope and would produce null values for all local registrants.

### 6. Municipality Code (Field 12)
This is a BIR-internal operational code filled out by BIR staff at the receiving office, not by the applicant. It is an administrative routing code used for internal BIR processes and is out of scope for the applicant data model.

### 7. Mother's Maiden Name and Father's Name (Fields 18–19)
Both fields are **included**. While not directly required for TIN issuance, they serve as secondary identity verification attributes used by the BIR to disambiguate registrants with identical names. This is particularly relevant in the Philippine context given the prevalence of shared family names. Storing them supports identity integrity for the registrant's lifetime record.

### 8. Spouse Employer's Name and Spouse Employer's TIN (Fields 24–25)
Both fields are omitted to reduce the collection of non-essential third-party data. The spouse's employer details do not affect the registrant's TIN eligibility, RDO assignment, or any BIR administrative outcome captured in this system. Including them adds complexity to a one-time registration process without corresponding analytical or operational benefit.

---

## IV. Technical Design Decisions

### 1. Date Compression (DATE data type)
All date fields — `birth_date`, `reg_date`, `id_effective`, `id_expiry` — use the SQL `DATE` data type rather than splitting into separate Day, Month, and Year columns. A single `DATE` field enforces data integrity by rejecting invalid entries (e.g., February 30) and enables built-in SQL date functions for age calculation, date arithmetic, and range queries without manual string parsing.

### 2. Address Compression (TEXT data type)
`local_address` and `agent_address` use the `TEXT` type to consolidate house number, street, barangay, municipality, and ZIP code into a single field. This accommodates the high variability of Philippine addresses. Since address components are used purely as descriptive contact information in this system and are not subject to independent filtering or calculation, a single high-capacity field prevents data truncation and reduces interface complexity.