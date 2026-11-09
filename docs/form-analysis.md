# Form Analysis: BIR Form 1904

Raw attribute extraction from **BIR Form 1904 – Application for Registration for One-time Taxpayer and Person Registering under E.O. 98** (January 2024 ENCS version).

![BIR Form 1904, page 1](bir-form-1904-page1.png)

## Business rules

- A registrant must provide **at least one** valid identification document.
- A taxpayer record exists **only** when there is a corresponding registration filing.
- Spouse information is recorded **only** for married taxpayers.
- An authorized agent **may optionally** represent a registrant, and **one agent may represent many** registrations.

## Field inventory

| Item | Form field | Part | Stored as | Notes |
|---|---|---|---|---|
| 1 | Date of Registration | Header | `registration_details.reg_date` | Defaults to system date |
| 2 | PhilSys Card Number (PCN) | Header | `taxpayer_information.philsys_number` | Optional, unique |
| 3 | RDO Code | Header | **excluded** | BIR use |
| — | TIN to be issued | Header | **excluded** | BIR use |
| 4 | Taxpayer Type | I | `registration_details.taxpayer_type` | Six checkbox options, see below |
| 5 | Foreign TIN | I | `taxpayer_information.foreign_tin` | Foreign applicants |
| 6 | Country of Residence | I | `taxpayer_information.residence` | Foreign applicants |
| 7A | Name (Individual): last, first, middle, suffix, nickname | I | `taxpayer_information.taxpayer_name` | Stored as one string |
| 7B | Registered Name (Non-Individual) | I | `taxpayer_information.taxpayer_name` | Same column |
| 7C | Estate of / FAO (Trust) | I | `taxpayer_information.taxpayer_name` | Same column |
| 7 | (which of 7A/7B/7C applies) | I | `taxpayer_information.name_category` | Derived: Individual / Non-Individual / Estate |
| 8 | Date of Birth / Organization | I | `taxpayer_information.birth_date` | |
| 9 | Place of Birth | I | `taxpayer_information.birth_place` | |
| 10 | Local Residence Address (unit, building, lot, street, subdivision, barangay, town, municipality, province, ZIP) | I | `taxpayer_information.local_address` | Components collapsed into one string |
| 11 | Principal Foreign Address | I | `taxpayer_information.foreign_address` | Foreign applicants |
| 12 | Municipality Code | I | **excluded** | BIR use |
| 13 | Date of Arrival in the Philippines | I | `taxpayer_information.arrival_date` | Foreign applicants |
| 14 | Gender | I | `taxpayer_information.gender` | M / F / I |
| 15 | Civil Status | I | `taxpayer_information.civil_status` | S / M / W / L |
| 16 | Contact Number | I | `taxpayer_information.contact_no` | |
| 17 | Official Email Address | I | `taxpayer_information.email` | |
| 18 | Mother's Maiden Name | I | `taxpayer_information.mother_name` | |
| 19 | Father's Name | I | `taxpayer_information.father_name` | |
| 20 | Identification Details: type, number, effectivity date, expiry date | I | `id_information.*` | Repeating group, one row per ID |
| 21 | Employment Status of Spouse | II | `spouse_information.spouse_employment` | |
| 22 | Spouse Name | II | `spouse_information.spouse_name` | |
| 23 | Spouse TIN | II | `spouse_information.spouse_tin` | Optional |
| 24 | Spouse Employer's Name | II | `spouse_information.spouse_employer_name` | Optional |
| 25 | Spouse Employer's TIN | II | `spouse_information.spouse_employer_tin` | Optional |
| 26 | Purpose of TIN Application (A to J) | III | `registration_details.purpose` | |
| 27 | Agent TIN | IV | `agent_information.agent_tin` | |
| 28 | Agent RDO Code | IV | `agent_information.agent_rdo` | |
| 29 | Agent Name | IV | `agent_information.agent_name` | |
| 30 / 30A | Registered Address / ZIP Code | IV | `agent_information.agent_address` | ZIP folded into address |
| 31 | Contact Number | IV | `agent_information.agent_contact` | |
| 32 | Official Email Address | IV | `agent_information.agent_email` | |
| 33 | Declaration, signature, BIR receiving stamp | IV | **not stored** | Paper-only attestation |

### Item 4: Taxpayer Type options on the form

1. E.O. 98 (Filipino Citizen)
2. E.O. 98 (Foreign National)
3. One-Time Transaction – Filipino Citizen
4. One-Time Transaction – Foreign National
5. Passive Income Earner Only
6. Estate (Non-Business)

### Item 26: Purpose of TIN Application options on the form

| Code | Purpose |
|---|---|
| A | Dealings with Banks |
| B | Dealings with Government Agencies |
| C | Tax Treaty Relief |
| D | Sale, Assignment and/or Disposal of Shares of Stock |
| E | Sale, Assignment and/or Disposal of Real Properties classified as Capital Asset |
| F | Sale, Assignment and/or Disposal of Real Properties classified as Ordinary Asset |
| G | Donation of Properties |
| H | Transfer of Properties by Succession (Death) |
| I | First Time Job Seeker |
| J | Others (specify) |

## Exclusions

These items fall under the "To Be Filled Out by BIR" portion of the form. They are assigned administratively by the bureau and are not supplied by the registrant, so they are **not** in the schema.

| Excluded field | Reason |
|---|---|
| Registrant's TIN | Issued by the BIR upon approval |
| RDO Code (item 3) | Assigned by the BIR based on jurisdiction |
| Municipality Code (item 12) | Determined and encoded by the BIR during processing |
