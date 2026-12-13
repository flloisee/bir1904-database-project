# System Overview

A Java Swing desktop application for managing the BIR Form 1904 data model in MySQL. It provides login, full CRUD over the five tables, a combined registration form, and a plain-text report.

## Technology

| Layer | Technology |
|---|---|
| UI | Java Swing (`JFrame`, `JTable`, `CardLayout`), system look and feel |
| Data access | Plain JDBC through DAO classes (`DAOs.java`) |
| Driver | `mysql-connector-j-9.7.0.jar` in `ui/lib` |
| Database | MySQL, schema `bir_1904` |
| Build / launch | `ui/run.sh` — `javac` all of `ui/src/*.java`, then run `MainFrame` |

The sources are in the default package under `ui/src`; there is no Maven, Gradle, Spring, or web server.

## Launch

`ui/run.sh` compiles the sources into `ui/bin` and starts `MainFrame`. `main()` calls `LoginDialog.authenticate()` against the `users` table, then opens the connection through `DBConnection` and shows the main window. If `db.properties` is missing or unreachable, `DBConnection` shows a setup dialog and writes the file.

## Navigation

`MainFrame` holds a header, a fixed sidebar (`JList`), and a `CardLayout` content area. Panels are created on first use and cached.

| Entry | Class | Purpose |
|---|---|---|
| + New Form | `NewFormPanel` | One form that creates linked records across the tables |
| Registration Details | `RegistrationPanel` | CRUD for `registration_details` |
| Agent Information | `AgentPanel` | CRUD for `agent_information` |
| Taxpayer Information | `TaxpayerPanel` | CRUD for `taxpayer_information` |
| ID Documents | `IdPanel` | CRUD for `id_information` |
| Spouse Information | `SpousePanel` | CRUD for `spouse_information` |

A **Generate Report** button in the sidebar opens `ReportGenerator`.

## CRUD panels

The five table panels extend `TablePanelBase`, which supplies a search field, a sortable `JTable` (`TableRowSorter`), a toolbar, and a status bar. Search filters the loaded rows in memory. Add, edit, and delete actions open `RecordDialog` for the record; each panel delegates to its DAO.

## New Form

`NewFormPanel` combines registration, taxpayer, and optional ID, spouse, and agent sections. Saving writes all related rows in one transaction, so a failure leaves nothing behind. Registration and spouse IDs come from the `id_sequence` table, which never reuses an ID.

## Data access

`DAOs.java` holds one DAO per table (`UserDAO`, `RegistrationDAO`, `AgentDAO`, `TaxpayerDAO`, `IdInformationDAO`, `SpouseDAO`) using `PreparedStatement` and `ResultSet`. `Models.java` holds the row classes returned by the DAOs.

## Database

`database/schema.sql` creates `bir_1904` with the five tables, `users`, and `id_sequence`; it is safe to re-run. `database/data.sql` seeds the sample rows, the sequence counters, and the initial login (password stored as a PBKDF2 hash). Load them in that order.

## Reports

`ReportGenerator` reads every table through the DAOs and builds a plain-text summary: record counts, registrations by taxpayer type, taxpayers by name category, relationship coverage, and a warning for registrations without an ID. The user can view it or save it to a `.txt` file.

The `database/queries.sql` file holds the ten assignment queries (3 simple, 4 moderate, 3 difficult) and runs as standalone SQL.
