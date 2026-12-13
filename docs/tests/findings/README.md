# BIR Form 1904: Test Findings

**Tested:** Java Swing desktop app (`ui/`), JDBC DAO layer, `database/*.sql`
**Date:** 2026-12-11
**Mode:** black-box UI flows, reflection-driven UI checks, and DAO/SQL integration against a disposable MySQL 9.4.0 instance
**Result:** 145/145 integration checks passed, 16/16 end-to-end UI checks passed, 8/8 setup-dialog checks passed, 0 crashes. 19 defects found (3 critical, 5 high, 6 medium, 5 low), listed worst first.

The passing checks are recorded in `integration-log.txt` and `e2e-log.txt`. The findings below are what breaks or can be abused.

---

## Environment and method

| Item | Value |
|---|---|
| OS | macOS (arm64) |
| JDK | 21 |
| Database | MySQL 9.4.0, disposable instance on port 3307 |
| Seed | `database/schema.sql` + `database/data.sql` (also re-run against `ui/lib/*.sql`) |
| UI | Real `JFrame`/`JDialog` construction on the Event Dispatch Thread, `headless=false` |
| Screenshots | `screenshots/` (new form, registration table, taxpayer table) |

Suites run:

1. Integration harness: 145 assertions over every DAO method, FK/cascade/transaction behaviour, ID generation, and all report queries.
2. End-to-end UI: login lockout, full five-table submit, duplicate-ID partial-failure path.
3. First-run setup dialog: save path and cancel path.
4. UI smoke: opens `MainFrame`, visits all six nav panels, checks table row counts against the DB.
5. Targeted probes: ID-row add/remove, filtered-table row mapping, text-field paste limit.

Seed data was reloaded from scratch before each destructive suite. All test code and the MySQL instance lived in `/tmp`; no application source was modified.

---

## Findings index

| ID | Severity | Finding | File |
|---|---|---|---|
| C1 | Critical | Plaintext database credentials are committed to git | [C1-plaintext-credentials-committed.md](C1-plaintext-credentials-committed.md) |
| C2 | Critical | A multi-table submission is not transactional, so failures leave partial records | [C2-non-transactional-submit.md](C2-non-transactional-submit.md) |
| C3 | Critical | Removing an ID row removes the wrong row, leaving an invisible field that blocks submit | [C3-id-row-removal-wrong-row.md](C3-id-row-removal-wrong-row.md) |
| H1 | High | `is_admin` is stored and loaded but never enforced | [H1-is-admin-never-enforced.md](H1-is-admin-never-enforced.md) |
| H2 | High | Weak authentication: plaintext passwords, case-insensitive usernames, no global throttle | [H2-weak-authentication.md](H2-weak-authentication.md) |
| H3 | High | Missing validation lets impossible and malformed data through | [H3-missing-validation.md](H3-missing-validation.md) |
| H4 | High | Deleting an agent's owner registration silently detaches the agent from other registrations | [H4-shared-agent-detached-on-delete.md](H4-shared-agent-detached-on-delete.md) |
| H5 | High | ID generators reuse IDs after the highest row is deleted | [H5-id-reuse-after-delete.md](H5-id-reuse-after-delete.md) |
| M1 | Medium | DAO updates and deletes silently succeed on zero rows | [M1-zero-row-updates-silent.md](M1-zero-row-updates-silent.md) |
| M2 | Medium | Null dates throw `NullPointerException` instead of a handled error | [M2-null-date-npe.md](M2-null-date-npe.md) |
| M3 | Medium | `schema.sql` is not idempotent | [M3-schema-not-idempotent.md](M3-schema-not-idempotent.md) |
| M4 | Medium | Two schema and seed copies can drift | [M4-schema-copies-drift.md](M4-schema-copies-drift.md) |
| M5 | Medium | Saved `db.properties` is world-readable | [M5-saved-config-world-readable.md](M5-saved-config-world-readable.md) |
| M6 | Medium | No JDBC connect or socket timeout, so an unreachable database can freeze the UI | [M6-no-connect-timeout.md](M6-no-connect-timeout.md) |
| L1 | Low | Query D1 reports `valid_ids = 1` for a registration with no IDs | [L1-d1-valid-ids-wrong.md](L1-d1-valid-ids-wrong.md) |
| L2 | Low | Query D2 excludes "One-time Foreign" registrants | [L2-d2-excludes-one-time-foreign.md](L2-d2-excludes-one-time-foreign.md) |
| L3 | Low | `docs/system-overview.md` describes a different application | [L3-stale-system-overview.md](L3-stale-system-overview.md) |
| L4 | Low | Text-field max length is bypassed by paste | [L4-paste-bypasses-maxlength.md](L4-paste-bypasses-maxlength.md) |
| L5 | Low | One seed record violates the PhilSys rule | [L5-philsys-on-non-individual.md](L5-philsys-on-non-individual.md) |

---

## What passed (positive coverage)

These were exercised and behaved correctly. The full assertions are in the logs.

- Schema loads and all 20 registrations, 20 taxpayers, 39 IDs, 10 spouses, 5 agents, and 1 user are present.
- CRUD works on all five tables, and enum `CHECK` constraints reject bad values.
- `insertWithAgent` is atomic: a duplicate agent TIN rolls back the registration, a duplicate registration rolls back the agent, and neither path leaves an orphan.
- Foreign keys and cascades fire correctly (`ON DELETE CASCADE` removes taxpayer, IDs, spouse, and agent).
- Registration IDs and spouse IDs are generated and assigned correctly in the normal case.
- Login accepts valid credentials and locks after three failures; empty credentials are rejected.
- Full New Form submit writes all five tables, formats the taxpayer name, links the agent both ways, and resets the form.
- Filtered tables map the visible row back to the correct model row (view row 0 to model row 17 to `REG-000003`).
- Report generator counts match the DB, and its "no ID document" warning is accurate.
- `queries.sql` runs end to end; S3 counts sum to the registration total; M1 lists every taxpayer; D1 returns all registrations.
- The Swing UI opens on a real display, all six panels load, and displayed row counts equal the database.

---

## Artifacts

| File | Contents |
|---|---|
| `integration-log.txt` | 145-check DAO/SQL harness output |
| `e2e-log.txt` | 16-check end-to-end UI output |
| `screenshots/01-new-form.png` | New Form panel |
| `screenshots/02-registration-table.png` | Registration list |
| `screenshots/03-taxpayer-table.png` | Taxpayer list |

---

## Suggested fix order

1. C1: rotate and purge the committed credential; add `.gitignore`.
2. C2: one transaction around the whole submit.
3. C3: fix `removeIdRow` component indexing.
4. H1 and H2: enforce roles; hash passwords.
5. H3, H4, H5: validation, agent ownership, sequence-based IDs.
6. M1 to M6, then L1 to L5.
