# Normalization (1NF → 3NF)

> The original report links to an Excel workbook for the normalization worksheets. That workbook is not included in this repository. Add it as `docs/normalization.xlsx` and link it here. The walkthrough below is reconstructed from the final 3NF schema so it can be read on GitHub without the workbook. Compare it against your worksheet before submitting.

## Starting point: unnormalized form (UNF)

Every field on BIR Form 1904 captured into one wide record, keyed by a registration identifier:

```
REGISTRATION(
  registration_id, reg_date, taxpayer_type, purpose,
  philsys_number, foreign_tin, residence, taxpayer_name, name_category,
  birth_date, birth_place, local_address, foreign_address, arrival_date,
  gender, civil_status, contact_no, email, mother_name, father_name,
  { id_type, id_number, id_effective, id_expiry },                 -- repeating group
  spouse_employment, spouse_name, spouse_tin,
  spouse_employer_name, spouse_employer_tin,                       -- only if married
  agent_tin, agent_name, agent_rdo, agent_address,
  agent_contact, agent_email                                       -- only if agent used
)
```

## First Normal Form (1NF)

**Rule:** all attributes atomic, no repeating groups.

Problems found:
- A registrant can submit **several IDs** (the form has a table for item 20). This is a repeating group.
- Address and name parts are kept as single strings by design decision (see `data-dictionary.md`), so they are treated as atomic for this project.

Fix: remove the repeating group so each ID becomes its own row.

```
REGISTRATION_1NF(registration_id, id_number, id_type, id_effective, id_expiry, ...all other attributes...)
PK = (registration_id, id_number)
```

The earlier single-table data dictionary in the report corresponds to this stage.

## Second Normal Form (2NF)

**Rule:** 1NF, and no non-key attribute depends on only part of a composite key.

With the composite key `(registration_id, id_number)`:

| Depends on | Attributes |
|---|---|
| `id_number` only | `id_type`, `id_effective`, `id_expiry` |
| `registration_id` only | everything else (registration, taxpayer, spouse, agent attributes) |

These are partial dependencies. Fix: split into two relations.

```
REGISTRATION(registration_id, ...all non-ID attributes...)           PK = registration_id
ID_INFORMATION(id_number, id_type, id_effective, id_expiry, registration_id)   PK = id_number, FK = registration_id
```

## Third Normal Form (3NF)

**Rule:** 2NF, and no non-key attribute depends on another non-key attribute.

Transitive dependencies in `REGISTRATION`:

| Determinant | Determines | Resulting table |
|---|---|---|
| `agent_tin` | `agent_name`, `agent_rdo`, `agent_address`, `agent_contact`, `agent_email` | `agent_information` |
| spouse identity | `spouse_employment`, `spouse_name`, `spouse_tin`, `spouse_employer_name`, `spouse_employer_tin` | `spouse_information` |
| `registration_id` | applicant personal data (name, birth, address, contacts, parents) | `taxpayer_information` |
| `registration_id` | filing metadata (`reg_date`, `taxpayer_type`, `purpose`, `agent_tin`) | `registration_details` |

Splitting these out also encodes the business rules:
- Spouse rows exist **only** for married taxpayers (optional 0..1 relationship).
- Agent rows are optional, and `registration_details.agent_tin` is nullable.
- A taxpayer row cannot exist without a registration row (FK with `ON DELETE CASCADE`).

## Final 3NF schema

```
registration_details (registration_id PK, agent_tin FK→agent_information NULL, reg_date, taxpayer_type, purpose)
taxpayer_information (registration_id PK/FK→registration_details, philsys_number, foreign_tin, residence,
                      taxpayer_name, name_category, birth_date, birth_place, local_address, foreign_address,
                      arrival_date, gender, civil_status, contact_no, email, mother_name, father_name)
id_information       (id_number PK, id_type, id_effective, id_expiry, registration_id FK→registration_details)
spouse_information   (spouse_id PK, spouse_employment, spouse_name, spouse_tin,
                      spouse_employer_name, spouse_employer_tin, registration_id FK→registration_details)
agent_information    (agent_tin PK, agent_name, agent_rdo, agent_address, agent_contact, agent_email,
                      registration_id FK→registration_details)
```

See [`erd.md`](erd.md) for the diagram and [`design-notes.md`](design-notes.md) for a known issue with the agent ↔ registration link.
