# DATABASE STRUCTURE: BIR FORM 1904 

## 1. Taxpayer_Info

**Primary Key:** `tin_id`  
**Description:** Stores core personal identity and contact information.

| Column | Data Type | Nullable | Description |
| --- | --- | --- | --- |
| tin_id (PK) | VARCHAR(15) | No | Unique Taxpayer Identification Number. |
| last_name | VARCHAR(50) | No | Legal surname. |
| first_name | VARCHAR(50) | No | Legal given name. |
| middle_name | VARCHAR(50) | Yes | Legal middle name. |
| suffix | VARCHAR(10) | Yes | Name extensions (Jr., III). |
| gender | CHAR(1) | No | M or F. |
| civil_status | VARCHAR(20) | No | Single, Married, Widowed, etc. |
| birth_date | DATE | No | Full date of birth. |
| birth_place | VARCHAR(100) | No | City or Province of birth. |
| local_address | TEXT | No | Current residential address. |
| contact_no | VARCHAR(20) | Yes | Primary phone/mobile number. |
| email | VARCHAR(100) | Yes | Notification email address. |
| mother_name | VARCHAR(150) | No | Full maiden name of the mother. |
| father_name | VARCHAR(150) | No | Full name of the father. |

---

## 2. ID_Information

**Primary Key:** `id_number`  
**Foreign Key:** `tin_id`  
**Description:** Stores various identification documents provided by the taxpayer.

| Column | Data Type | Nullable | Description |
| --- | --- | --- | --- |
| id_number (PK) | VARCHAR(50) | No | Unique number on the ID card. |
| tin_id (FK) | VARCHAR(15) | No | Links to Taxpayer_Info. |
| id_type | VARCHAR(50) | No | Type of ID (Passport, UMID, PhilSys). |
| id_effective | DATE | Yes | Issue date. |
| id_expiry | DATE | Yes | Expiration date. |

---

## 3. Registration_Details

**Primary Key:** `reg_id`  
**Foreign Keys:** `tin_id`, `agent_tin`  
**Description:** Records specific instances/events of Form 1904 filing.

| Column | Data Type | Nullable | Description |
| --- | --- | --- | --- |
| reg_id (PK) | INT AUTO_INCREMENT | No | System-generated unique ID. |
| tin_id (FK) | VARCHAR(15) | No | Taxpayer submitting the form. |
| agent_tin (FK) | VARCHAR(15) | Yes | Representative for this filing. |
| reg_date | DATE | No | Date form was filed. |
| rdo_code | VARCHAR(10) | No | Revenue District Office code. |
| taxpayer_type | VARCHAR(50) | No | Individual, Estate, etc. |
| purpose | TEXT | No | Reason for registration. |

---

## 4. Agent_Information

**Primary Key:** `agent_tin`  
**Description:** Stores details of authorized representatives. Standalone entity — its relationship to a taxpayer filing is expressed through agent_tin as a nullable FK on Registration_Details.

| Column | Data Type | Nullable | Description |
| --- | --- | --- | --- |
| agent_tin (PK) | VARCHAR(15) | No | Unique TIN of the Agent. |
| agent_name | VARCHAR(100) | No | Full name or Firm name. |
| agent_rdo | VARCHAR(10) | Yes | Agent's Revenue District Office code. |
| agent_address | TEXT | Yes | Office address. |
| agent_contact | VARCHAR(20) | Yes | Business contact number. |
| agent_email | VARCHAR(100) | Yes | Business email address. |

---

## 5. Spouse_Information

**Primary Key:** `spouse_tin`  
**Foreign Key:** `tin_id`  
**Description:** Stores data of the taxpayer's spouse.

| Column | Data Type | Nullable | Description |
| --- | --- | --- | --- |
| spouse_tin (PK) | VARCHAR(15) | No | Unique TIN of the spouse. |
| tin_id (FK) | VARCHAR(15) | No | Links to Taxpayer_Info. |
| spouse_name | VARCHAR(150) | No | Full name of the spouse. |
| employment | VARCHAR(50) | Yes | Spouse's employment status. |

---