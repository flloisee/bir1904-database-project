# Data Dictionary

Reflects the **3NF** structure. Column names match `database/schema.sql`, which is the canonical source (see [`design-notes.md`](design-notes.md) for naming differences from the original report).

## registration_details

| Column | Type | Size | Allowed values | Constraints | Description |
|---|---|---|---|---|---|
| `registration_id` | VARCHAR | 10 | `REG-######` | PK, NOT NULL | Unique identifier for each registration |
| `agent_tin` | VARCHAR | 15 | | FK → `agent_information`, NULL | TIN of the applicant's agent, if any |
| `reg_date` | DATE | | | NOT NULL, default current date | Date of successful registration |
| `taxpayer_type` | CHAR | 40 | Filipino Citizen, Foreign National, One-time Filipino, One-time Foreign, Passive Income, Estate | NOT NULL, CHECK | Taxpayer type of the applicant |
| `purpose` | VARCHAR | 20 | | NOT NULL | Purpose of the applicant's registration |

## taxpayer_information

| Column | Type | Size | Allowed values | Constraints | Description |
|---|---|---|---|---|---|
| `registration_id` | VARCHAR | 10 | | PK, FK → `registration_details`, NOT NULL | Links the taxpayer to a registration |
| `philsys_number` | VARCHAR | 19 | | NULL, UNIQUE | PhilSys card number |
| `foreign_tin` | VARCHAR | 20 | | NULL | Foreign TIN (foreign applicants) |
| `residence` | VARCHAR | 150 | | NULL | Foreign residence (foreign applicants) |
| `taxpayer_name` | VARCHAR | 70 | | NOT NULL | Full legal name of applicant |
| `name_category` | VARCHAR | 15 | Individual, Non-Individual, Estate | NOT NULL, CHECK | Category of applicant |
| `birth_date` | DATE | | | NOT NULL | Date of birth |
| `birth_place` | VARCHAR | 150 | | NOT NULL | Place of birth |
| `local_address` | VARCHAR | 150 | | NOT NULL | Local address |
| `foreign_address` | VARCHAR | 150 | | NULL | Foreign address (foreign applicants) |
| `arrival_date` | DATE | | | NULL | Date of arrival in the Philippines (foreign applicants) |
| `gender` | CHAR | 1 | M, F, I | NOT NULL, CHECK | Gender |
| `civil_status` | CHAR | 1 | S, M, W, L | NOT NULL, CHECK | Single, Married, Widow/er, Legally Separated |
| `contact_no` | VARCHAR | 15 | | NOT NULL | Primary contact number |
| `email` | VARCHAR | 40 | | NOT NULL | Primary email address |
| `mother_name` | VARCHAR | 70 | | NOT NULL | Mother's full maiden name |
| `father_name` | VARCHAR | 70 | | NOT NULL | Father's full name |

## id_information

| Column | Type | Size | Allowed values | Constraints | Description |
|---|---|---|---|---|---|
| `id_number` | VARCHAR | 20 | | PK, NOT NULL | ID number |
| `id_type` | VARCHAR | 30 | | NOT NULL | Type of ID (Passport, UMID, ...) |
| `id_effective` | DATE | | | NOT NULL | Effectivity date |
| `id_expiry` | DATE | | | NULL | Expiry date (NULL = does not expire) |
| `registration_id` | VARCHAR | 10 | | FK → `registration_details`, NOT NULL | Owning registration |

## spouse_information

| Column | Type | Size | Allowed values | Constraints | Description |
|---|---|---|---|---|---|
| `spouse_id` | VARCHAR | 10 | `SP-######` | PK, NOT NULL | Unique identifier for each spouse record |
| `spouse_employment` | VARCHAR | 40 | Unemployed, Employed-Locally, Employed-Abroad, Engaged in Business | NOT NULL, CHECK | Employment status of spouse |
| `spouse_name` | VARCHAR | 70 | | NOT NULL | Full legal name of spouse |
| `spouse_tin` | VARCHAR | 15 | | NULL | Spouse's TIN |
| `spouse_employer_name` | VARCHAR | 70 | | NULL | Spouse's current employer |
| `spouse_employer_tin` | VARCHAR | 15 | | NULL | Spouse's employer's TIN |
| `registration_id` | VARCHAR | 10 | | FK → `registration_details`, NOT NULL | Owning registration |

## agent_information

| Column | Type | Size | Allowed values | Constraints | Description |
|---|---|---|---|---|---|
| `agent_tin` | VARCHAR | 15 | | PK, NOT NULL | Agent's TIN |
| `agent_name` | VARCHAR | 70 | | NOT NULL | Agent's full legal name |
| `agent_rdo` | VARCHAR | 3 | 001–126 | NOT NULL | Agent's RDO code |
| `agent_address` | VARCHAR | 150 | | NOT NULL | Agent's registered address |
| `agent_contact` | VARCHAR | 15 | | NOT NULL | Agent's contact number |
| `agent_email` | VARCHAR | 40 | | NOT NULL | Agent's email address |
| `registration_id` | VARCHAR | 10 | | FK → `registration_details`, NOT NULL | See design note #1 |

## Referential actions

| Foreign key | ON UPDATE | ON DELETE |
|---|---|---|
| `registration_details.agent_tin` → `agent_information` | CASCADE | SET NULL |
| `taxpayer_information.registration_id` → `registration_details` | CASCADE | CASCADE |
| `id_information.registration_id` → `registration_details` | CASCADE | CASCADE |
| `spouse_information.registration_id` → `registration_details` | CASCADE | CASCADE |
| `agent_information.registration_id` → `registration_details` | CASCADE | CASCADE |
