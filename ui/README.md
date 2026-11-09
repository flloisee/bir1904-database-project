# UI: Vaadin Flow + Spring Boot

Web front end for the BIR Form 1904 database. Source is an Eclipse-style Java project.

## Contents

```
ui/
├── src/            # Java source (views, entities, repositories, services) and resources
├── lib/            # Third-party JARs
├── bin/            # Compiled output (generated, safe to delete; excluded by .gitignore)
├── .settings/      # Eclipse settings
├── .classpath      # Eclipse classpath
├── .project        # Eclipse project descriptor
└── <db properties> # Database connection settings (see below)
```

Main classes, as described in the report:

| Class | Role |
|---|---|
| `MainLayout` | Shared shell: header + side navigation drawer |
| `DatabaseSchemaView` | Dashboard / home page |
| `RegistrationDetailsView`, `AgentInformationView`, `TaxpayerInformationView`, `IdInformationView`, `SpouseInformationView` | CRUD screens, one per table |
| `DatabaseRecordsView` | Read-only snapshot of all tables + activity log |
| `AuditLogService` | In-memory activity log (max 500 entries, resets on restart) |

## Prerequisites

- JDK 17 or newer (use the version your Spring Boot / Vaadin release requires)
- MySQL 8.0.13+ with the database loaded from [`../database`](../database)
- An IDE that can open the Eclipse project (Eclipse, or IntelliJ/VS Code with Eclipse import)

## Configure the database connection

Set the datasource in your Spring configuration file (for example `src/main/resources/application.properties`). Use your own credentials and **do not commit real passwords**:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/bir_1904
spring.datasource.username=YOUR_USER
spring.datasource.password=YOUR_PASSWORD
```

If the project currently has the password in a tracked file, move it to a local, git-ignored file (for example `application-local.properties`) and run with `--spring.profiles.active=local`. A ready-to-copy template is below.

```properties
# application-local.properties  (git-ignored)
spring.datasource.url=jdbc:mysql://localhost:3306/bir_1904
spring.datasource.username=root
spring.datasource.password=change-me
```

## Run

1. Load the database: run `database/schema.sql`, then `database/data.sql`.
2. Import `ui/` as a Java project in your IDE.
3. Run the Spring Boot application class (the one annotated with `@SpringBootApplication`).
4. Open <http://localhost:8080>.

## Screens

See [`../docs/system-overview.md`](../docs/system-overview.md) for a description of every page and the Java → SQL mapping in [`../docs/java-sql-translation.md`](../docs/java-sql-translation.md).
