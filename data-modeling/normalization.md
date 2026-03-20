# Normalization: BIR Form 1904

---

## 1NF

| COMPOSITE KEY | | | | | | | | | | | | | | | | | | | | | | | | | | | | | |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| tin_id | id_number | reg_date | rdo_code | taxpayer_type | last_name | first_name | middle_name | suffix | birth_date | birth_place | local_address | gender | civil_status | contact_no | email | mother_name | father_name | id_type | id_effective | id_expiry | spouse_employment | spouse_name | spouse_tin | purpose | agent_tin | agent_rdo | agent_address | agent_contact | agent_email |

---

## Partial Dependencies

| tin_id → | reg_date | rdo_code | taxpayer_type | last_name | first_name | middle_name | suffix | birth_date | birth_place | local_address | gender | civil_status | contact_no | email | mother_name | father_name | spouse_employment | spouse_name | spouse_tin | purpose | agent_tin | agent_rdo | agent_address | agent_contact | agent_email |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |

| id_number → | id_type | id_effective | id_expiry |
| --- | --- | --- | --- |

---

## 2NF

### Relation A — keyed on `tin_id`

| tin_id | reg_date | rdo_code | taxpayer_type | last_name | first_name | middle_name | suffix | birth_date | birth_place | local_address | gender | civil_status | contact_no | email | mother_name | father_name | spouse_employment | spouse_name | spouse_tin | purpose | agent_tin | agent_rdo | agent_address | agent_contact | agent_email |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |

### Relation B — keyed on `id_number`

| id_number | id_type | id_effective | id_expiry | tin_id |
| --- | --- | --- | --- | --- |

---

## Transitive Dependencies

| tin_id → spouse_tin → | spouse_name | spouse_employment |
| --- | --- | --- |

| tin_id → agent_tin → | agent_name | agent_rdo | agent_address | agent_contact | agent_email |
| --- | --- | --- | --- | --- | --- |

| tin_id → reg_date, rdo_code, taxpayer_type, purpose | *(registration event — not a permanent taxpayer attribute)* |
| --- | --- |

---

## 3NF

### taxpayer_information

| tin_id (PK) | last_name | first_name | middle_name | suffix | birth_date | birth_place | local_address | gender | civil_status | contact_no | email | mother_name | father_name |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |

### id_information

| id_number (PK) | id_type | id_effective | id_expiry | tin_id (FK) |
| --- | --- | --- | --- | --- |

### spouse_information

| spouse_tin (PK) | spouse_name | spouse_employment | tin_id (FK) |
| --- | --- | --- | --- |

### agent_information

| agent_tin (PK) | agent_name | agent_rdo | agent_address | agent_contact | agent_email |
| --- | --- | --- | --- | --- | --- |

### registration_details

| reg_id (PK) | tin_id (FK) | agent_tin (FK) | reg_date | rdo_code | taxpayer_type | purpose |
| --- | --- | --- | --- | --- | --- | --- |