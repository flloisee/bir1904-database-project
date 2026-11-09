# System Overview

A web-based database management system for the BIR Form 1904 data model, with full CRUD over all five tables, a combined registration form, and an in-session activity log.

## Technology

| Layer | Technology |
|---|---|
| UI | Vaadin Flow (server-side Java components, Lumo theme, light and dark mode) |
| Application | Spring Boot, Spring Data JPA |
| Database | MySQL (`bir_1904`) |
| Access | Browser at `http://localhost:8080` |

Vaadin Flow lets the interface (layouts, forms, grids, buttons, navigation) be written in Java. Spring Boot manages configuration, the application lifecycle, and the connection between UI, logic, and database.

## Navigation

`MainLayout.java` provides the shared shell (header + side drawer built with `AppLayout` and `SideNav`). Drawer entries, in order:

| Entry | View class | Purpose |
|---|---|---|
| Database | `DatabaseSchemaView` | Dashboard: row count per table, quick links, short table descriptions |
| New Form | New form view | One combined form that creates linked records across tables |
| Registrations | `RegistrationDetailsView` | CRUD for `registration_details` |
| Agents | `AgentInformationView` | CRUD for `agent_information` |
| Taxpayers | `TaxpayerInformationView` | CRUD for `taxpayer_information` |
| IDs | `IdInformationView` | CRUD for `id_information` |
| Spouses | `SpouseInformationView` | CRUD for `spouse_information` (also reachable from the dashboard) |
| Database Records | `DatabaseRecordsView` | Read-only snapshot of all five tables, plus the activity log |

## Pages

### Database (dashboard)
First screen on launch. Three sections: record counts per table, an "Open a Table" row of six quick links, and "Seeded Tables" summaries showing how the tables relate.

### New Form
Blank registration form. **Registration Details** and **Taxpayer Information** are required. **ID**, **Spouse**, and **Agent** sections are optional and toggled with checkboxes. **Save Form** creates the records; **Reset** clears all fields. The registration ID is generated on save. Built with `FormLayout` (two columns on wide screens, one on narrow). Required fields are marked with `*`, and every field has helper text.

### CRUD pages
Each page has a search box, a grid of records (top), and an editor form (bottom).

- **Search:** loads all rows with `repository.findAll()` and filters in memory with `String.toLowerCase().contains(...)` across every visible column.
- **Editor actions:** Create, Update, Delete, Clear, New. To update or delete, select a row first so the form fills in. Generated keys (`registration_id`, `spouse_id`) cannot be edited after creation.
- **Field types:** `TextField` for strings, `DatePicker` for dates, `ComboBox` for fixed value sets.
- **Validation:** a Vaadin `Binder` runs before any save. Failures show a red message under the field and block the save. Checks cover required fields, string length, email format, format patterns, and foreign keys.

### Database Records
`DatabaseRecordsView` stacks all five tables as read-only grid cards, each labeled with its SQL table name, row count, and a refresh button, plus a global **Refresh All**.

At the bottom is the **Activity Log** (`AuditLogService`): a timestamped grid of every Create, Update and Delete in the current session with the table, record ID and a description. It keeps up to 500 entries, can be cleared, and lives in memory, so it **resets when the app restarts**.

## Registration ID generation

IDs are produced from a one-row counter table (`registration_id_counter`) so concurrent saves do not collide. See [`java-sql-translation.md`](java-sql-translation.md).
