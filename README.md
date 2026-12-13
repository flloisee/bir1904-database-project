# BIR Form 1904 Database

A relational database and web interface modeled on **BIR Form 1904: Application for Registration for One-time Taxpayer and Person Registering under E.O. 98** (Bureau of Internal Revenue, Philippines).

> **Academic project.** Produced for *COMP 018 – Database Administration* (BSIT 3-4), College of Computer and Information Science, Polytechnic University of the Philippines. It is not affiliated with, endorsed by, or submitted to the BIR or any government agency. Field definitions, design decisions, and exclusion rationale reflect course objectives only and are not official BIR policy.

## What it covers

BIR Form 1904 is used by one-time taxpayers and persons registering under E.O. 98: recipients of one-time income, heirs settling estate taxes, and individuals who need a TIN for government transactions such as passport or business permit applications.

Business rules the design enforces or assumes:

- A registrant must provide at least one valid ID.
- A taxpayer record exists only when there is a registration filing.
- Spouse information is recorded only for married taxpayers.
- An authorized agent is optional, and one agent may represent many registrations.

Fields the BIR fills in (TIN, RDO code, municipality code) are intentionally excluded. See [`docs/form-analysis.md`](docs/form-analysis.md).

## Data model

Five tables in 3NF:

```
registration_details ──1:1── taxpayer_information ──1:N── id_information
        │                              │
        │ N:0..1                       └──1:0..1── spouse_information
        ▼
  agent_information
```

![Conceptual ERD](docs/conceptual-erd.png)

Full diagram (including a GitHub-rendered Mermaid version): [`docs/erd.md`](docs/erd.md).

## Repository structure

```
.
├── README.md
├── .gitignore
├── database/
│   ├── schema.sql              # CREATE DATABASE / CREATE TABLE statements
│   ├── data.sql                # Seed data (5 agents, 20 registrations, 39 IDs, 10 spouses)
│   └── queries.sql             # 10 queries: 3 simple, 4 moderate, 3 difficult
├── ui/                         # Vaadin Flow + Spring Boot application (Eclipse project)
│   ├── src/
│   ├── lib/
│   ├── bin/
│   ├── .settings/
│   ├── .classpath
│   ├── .project
│   └── README.md               # Setup and run instructions
└── docs/
    ├── form-analysis.md        # Raw attribute extraction from the form
    ├── normalization.md        # 1NF → 3NF walkthrough
    ├── data-dictionary.md      # Tables, columns, types, PK/FK, constraints
    ├── erd.md                  # ERD (image + Mermaid)
    ├── conceptual-erd.png      # Conceptual ERD
    ├── physical-erd.png        # Reverse-engineered ERD (add from MySQL Workbench)
    ├── system-overview.md      # UI pages and behavior
    ├── java-sql-translation.md # Java repository calls → SQL
    ├── design-notes.md         # Known issues and suggested improvements
    ├── bir-form-1904-page1.png # Reference image of the form
    └── report.pdf              # Final compiled project report
```

## Quick start

**1. Create and load the database** (MySQL 8.0.13 or newer):

```bash
mysql -u <user> -p < database/schema.sql
mysql -u <user> -p < database/data.sql
```

Row counts printed at the end of `data.sql` should be `5, 20, 20, 39, 10, 1`.

The UI logs in against the `users` table; the seed account is `admin` / `admin123`.

**2. Try the queries:**

```bash
mysql -u <user> -p < database/queries.sql
```

**3. Run the web app:** follow [`ui/README.md`](ui/README.md), then open <http://localhost:8080>.

## Sample queries

| # | Level | Question |
|---|---|---|
| S1 | Simple | All registrations by date, newest first |
| S2 | Simple | IDs that have expired |
| S3 | Simple | Registrations per taxpayer type |
| M1 | Moderate | Number of IDs per taxpayer |
| M2 | Moderate | Every ID labeled Valid / Valid (No Expiry) / Expired |
| M3 | Moderate | Registrations without an agent |
| M4 | Moderate | Agent-assisted registrations with agent name and RDO |
| D1 | Difficult | Per taxpayer: total, valid and expired ID counts |
| D2 | Difficult | Foreign nationals with address, arrival date and ID count |
| D3 | Difficult | Profile completeness score across all five tables |

Several queries depend on `CURDATE()`, so results change over time.

## Tech stack

MySQL · Java · Swing (JFrame/JTable) · JDBC

## Documentation

| Document | Description |
|---|---|
| [Form analysis](docs/form-analysis.md) | Every form field and where it lands in the schema |
| [Normalization](docs/normalization.md) | UNF → 1NF → 2NF → 3NF |
| [Data dictionary](docs/data-dictionary.md) | Column-level reference |
| [ERD](docs/erd.md) | Entity relationship diagrams |
| [System overview](docs/system-overview.md) | Pages, navigation, validation, activity log |
| [Java → SQL](docs/java-sql-translation.md) | What each repository call executes |
| [Design notes](docs/design-notes.md) | Known issues and suggested fixes |
| [Full report (PDF)](docs/report.pdf) | The original compiled report |

## Team

Proponents, COMP 018 – Database Administration (BSIT 3-4):

| Name |
|---|
| Llego, Francis Loise |
| Lumaque, Nash Gieniel |
| Lumbes, John Cedrick |
| Lureñana, Christelle Janine |
| Manuel, Ezekiel Matthew |

## Original authors

This project builds on the earlier COMP 010 – Information Management version. Credit for that original work goes to:

| Name | Role |
|---|---|
| Gilera, Ian Paulo & Miciano, Yasmine | UI/UX Designers & Front-End Developers |
| Lim, Juan Carlos & Mauring, Yumee Lena | Data Modeling & Normalization |
| Lureñana, Christelle Janine | Project Manager & Database Developer |

Polytechnic University of the Philippines · College of Computer and Information Science
