================================================================================
DATABASE STRUCTURE: BIR FORM 1904 (ACADEMIC PROJECT)
================================================================================

1. TABLE: Taxpayer_Info
--------------------------------------------------------------------------------
Primary Key: tin_id
Description: Stores core personal identity and contact information.

- tin_id (PK): VARCHAR(15) | No Null | Unique Taxpayer Identification Number.
- last_name: VARCHAR(50) | No Null | Legal surname.
- first_name: VARCHAR(50) | No Null | Legal given name.
- middle_name: VARCHAR(50) | Nullable | Legal middle name.
- suffix: VARCHAR(10) | Nullable | Name extensions (Jr., III).
- gender: CHAR(1) | No Null | M or F.
- civil_status: VARCHAR(20) | No Null | Single, Married, Widowed, etc.
- birth_date: DATE | No Null | Full date of birth.
- birth_place: VARCHAR(100) | No Null | City or Province of birth.
- local_address: TEXT | No Null | Current residential address.
- contact_no: VARCHAR(20) | Nullable | Primary phone/mobile number.
- email: VARCHAR(100) | Nullable | Notification email address.


2. TABLE: ID_Information
--------------------------------------------------------------------------------
Primary Key: id_number
Foreign Key: tin_id
Description: Stores various identification documents provided by the taxpayer.

- id_number (PK): VARCHAR(50) | No Null | Unique number on the ID card.
- tin_id (FK): VARCHAR(15) | No Null | Links to Taxpayer_Info.
- id_type: VARCHAR(50) | No Null | Type of ID (Passport, UMID, PhilSys).
- id_effective: DATE | Nullable | Issue date.
- id_expiry: DATE | Nullable | Expiration date.


3. TABLE: Registration_Details
--------------------------------------------------------------------------------
Primary Key: reg_id
Foreign Keys: tin_id, agent_tin
Description: Records specific instances/events of Form 1904 filing.

- reg_id (PK): INT (Auto) | No Null | System-generated unique ID.
- tin_id (FK): VARCHAR(15) | No Null | Taxpayer submitting the form.
- agent_tin (FK): VARCHAR(15) | Nullable | Representative for this filing.
- reg_date: DATE | No Null | Date form was filed.
- rdo_code: VARCHAR(10) | No Null | Revenue District Office code.
- taxpayer_type: VARCHAR(50) | No Null | Individual, Estate, etc.
- purpose: TEXT | No Null | Reason for registration.


4. TABLE: Agent_Information
--------------------------------------------------------------------------------
Primary Key: agent_tin
Description: Stores details of authorized representatives.

- agent_tin (PK): VARCHAR(15) | No Null | Unique TIN of the Agent.
- agent_name: VARCHAR(100) | No Null | Full name or Firm name.
- agent_address: TEXT | Nullable | Office address.
- agent_contact: VARCHAR(20) | Nullable | Business contact number.


5. TABLE: Spouse_Information
--------------------------------------------------------------------------------
Primary Key: spouse_tin
Foreign Key: tin_id
Description: Stores data of the taxpayer's spouse.

- spouse_tin (PK): VARCHAR(15) | No Null | Unique TIN of the spouse.
- tin_id (FK): VARCHAR(15) | No Null | Links to Taxpayer_Info.
- spouse_name: VARCHAR(150) | No Null | Full name of the spouse.
- employment: VARCHAR(50) | Nullable | Spouse's employment status.

================================================================================