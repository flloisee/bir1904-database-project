====================================================
DATABASE STRUCTURE: BIR FORM 1904 (ACADEMIC PROJECT)
===

1. TABLE: Taxpayer\_Info

\---

Primary Key: tin\_id
Description: Stores core personal identity and contact information.

* tin\_id (PK): VARCHAR(15) | No Null | Unique Taxpayer Identification Number.
* taxpayer\_name: VARCHAR(50) | No Null | Legal full name.
* gender: CHAR(1) | No Null | M or F.
* civil\_status: VARCHAR(20) | No Null | Single, Married, Widowed, etc.
* birth\_date: DATE | No Null | Full date of birth.
* birth\_place: VARCHAR(100) | No Null | City or Province of birth.
* local\_address: TEXT | No Null | Current residential address.
* contact\_no: VARCHAR(20) | Nullable | Primary phone/mobile number.
* email: VARCHAR(100) | Nullable | Notification email address.
* mother\_name: VARCHAR(150) | No Null | Full maiden name of the mother.
* father\_name: VARCHAR(150) | No Null | Full name of the father.



2. TABLE: ID\_Information

\---

Primary Key: id\_number
Foreign Key: tin\_id
Description: Stores various identification documents provided by the taxpayer.

* id\_number (PK): VARCHAR(50) | No Null | Unique number on the ID card.
* tin\_id (FK): VARCHAR(15) | No Null | Links to Taxpayer\_Info.
* id\_type: VARCHAR(50) | No Null | Type of ID (Passport, UMID, PhilSys).
* id\_effective: DATE | Nullable | Issue date.
* id\_expiry: DATE | Nullable | Expiration date.



3. TABLE: Registration\_Details

\---

Primary Key: reg\_id
Foreign Keys: tin\_id, agent\_tin
Description: Records specific instances/events of Form 1904 filing.

* reg\_id (PK): INT (Auto) | No Null | System-generated unique ID.
* tin\_id (FK): VARCHAR(15) | No Null | Taxpayer submitting the form.
* agent\_tin (FK): VARCHAR(15) | Nullable | Representative for this filing.
* reg\_date: DATE | No Null | Date form was filed.
* rdo\_code: VARCHAR(10) | No Null | Revenue District Office code.
* taxpayer\_type: VARCHAR(50) | No Null | 'E.O. 98 (Filipino Citizen)', 'One-Time Transaction', 'Passive Income Earner Only', 'Estate (Non-Business)'.
* purpose: TEXT | No Null | Reason for registration.



4. TABLE: Agent\_Information

\---

Primary Key: agent\_tin
Description: Stores details of authorized representatives.

* agent\_tin (PK): VARCHAR(15) | No Null | Unique TIN of the Agent.
* agent\_name: VARCHAR(100) | No Null | Full name or Firm name.
* agent\_address: TEXT | Nullable | Office address.
* agent\_rdo: VARCHAR(10) | Nullable | Agent's RDO office code.
* agent\_contact: VARCHAR(20) | Nullable | Business contact number.
* agent\_email: VARCHAR(100) | Nullable | Business email address.



5. TABLE: Spouse\_Information

\---

Primary Key: spouse\_tin
Foreign Key: tin\_id
Description: Stores data of the taxpayer's spouse.

* spouse\_tin (PK): VARCHAR(15) | No Null | Unique TIN of the spouse.
* tin\_id (FK): VARCHAR(15) | No Null | Links to Taxpayer\_Info.
* spouse\_name: VARCHAR(150) | No Null | Full name of the spouse.
* employment: VARCHAR(50) | Nullable | Spouse's employment status.

================================================================================

