# Entity Relationship Diagrams

## Conceptual ERD

![Conceptual ERD](conceptual-erd.png)

## Physical ERD (Mermaid, rendered natively by GitHub)

```mermaid
erDiagram
    registration_details ||--|| taxpayer_information : "files / is_filed_by"
    taxpayer_information ||--|{ id_information : "holds / is_held_by"
    taxpayer_information ||--o| spouse_information : "is_married_to / is_spouse_of"
    agent_information |o--o{ registration_details : "represents / is_represented_by"

    registration_details {
        VARCHAR10 registration_id PK
        VARCHAR15 agent_tin FK "nullable"
        DATE reg_date
        CHAR40 taxpayer_type
        VARCHAR20 purpose
    }
    taxpayer_information {
        VARCHAR10 registration_id PK, FK
        VARCHAR19 philsys_number UK "nullable"
        VARCHAR20 foreign_tin "nullable"
        VARCHAR150 residence "nullable"
        VARCHAR70 taxpayer_name
        VARCHAR15 name_category
        DATE birth_date
        VARCHAR150 birth_place
        VARCHAR150 local_address
        VARCHAR150 foreign_address "nullable"
        DATE arrival_date "nullable"
        CHAR1 gender
        CHAR1 civil_status
        VARCHAR15 contact_no
        VARCHAR40 email
        VARCHAR70 mother_name
        VARCHAR70 father_name
    }
    id_information {
        VARCHAR20 id_number PK
        VARCHAR30 id_type
        DATE id_effective
        DATE id_expiry "nullable"
        VARCHAR10 registration_id FK
    }
    spouse_information {
        VARCHAR10 spouse_id PK
        VARCHAR40 spouse_employment
        VARCHAR70 spouse_name
        VARCHAR15 spouse_tin "nullable"
        VARCHAR70 spouse_employer_name "nullable"
        VARCHAR15 spouse_employer_tin "nullable"
        VARCHAR10 registration_id FK
    }
    agent_information {
        VARCHAR15 agent_tin PK
        VARCHAR70 agent_name
        VARCHAR3 agent_rdo
        VARCHAR150 agent_address
        VARCHAR15 agent_contact
        VARCHAR40 agent_email
        VARCHAR10 registration_id FK
    }
```

## Relationship summary

| Relationship | Cardinality | Rule |
|---|---|---|
| registration_details ↔ taxpayer_information | 1 : 1 | A taxpayer record exists only with a registration filing |
| taxpayer_information → id_information | 1 : many (min 1) | At least one valid ID is required |
| taxpayer_information → spouse_information | 1 : 0..1 | Only for married taxpayers |
| agent_information → registration_details | 0..1 : many | An agent is optional; one agent can handle many registrations |

## Reverse-engineered ERD

To produce `physical-erd.png` from a live database: in MySQL Workbench choose **Database → Reverse Engineer…**, select `bir_1904`, then **File → Export → Export as PNG**.
