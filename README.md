# bir1904-database-project

```
bir1904-database-project/
│
├── README.md                  # Overview, instructions, team roles
├── LICENSE                    # Optional
│
├── docs/                      # Documentation and reports
│   ├── form-analysis.md       # 1: raw attribute extraction
│   ├── normalization.md       # 1: normalization steps (1NF → 3NF)
|   ├── data-dictionary.md     # 1: table + column details, types, PK/FK
│   ├── conceptual-erd.png     # 1: ERD diagram
│   ├── physical-erd.png       # 2: reverse-engineered ERD
│   ├── system-overview.md     # 2: brief overview of system
│   └── report.pdf             # 2: final compiled project report
│
├── database/                  # SQL scripts
│   ├── schema.sql             # 2: CREATE TABLE statements
│   ├── seed.sql               # 2: seed data
│   └── queries.sql            # 2: 10 queries
│
├── ui/                        # Python application
│   ├── app.py                 # 3: Main Python UI
│   ├── db_connection.py       # 3: DB connection module
│   └── utils.py               # 3: Optional: helper functions
│
├── screenshots/               # 3: For documentation
│   ├── ui_insert.png
│   ├── ui_search.png
│   └── ui_update.png
│
└── .gitignore                 # Ignore unnecessary files (e.g., __pycache__, .DS_Store)

```