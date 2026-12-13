# C2: A multi-table submission is not transactional, so failures leave partial records

[Back to index](README.md)

**Severity:** Critical
**Area:** data integrity (`NewFormPanel.submit`, `ui/src/NewFormPanel.java:504`)

A registration spans five tables (registration, taxpayer, IDs, spouse). Each `insert` runs in its own autocommit connection. Only the registration and agent pair is atomic (`insertWithAgent`); the rest is not.

Verified: submitting a form whose second ID duplicates an existing primary key creates the registration and the taxpayer, then fails on the ID insert. Nothing rolls back:

```
PASS  partial submit: registration was committed before ID failure
PASS  partial submit: taxpayer also committed
PASS  partial submit: no ID row saved
```

**Reproduce:**
1. Load the seed with `mysql ... < database/schema.sql` and `mysql ... < database/data.sql`.
2. Start the app and log in.
3. Open New Form and fill every required field.
4. Add a second ID row and set its number to `PH-PSN-2019-001234`, which already exists in the seed.
5. Submit. The error dialog appears.
6. Run `SELECT registration_id, purpose FROM registration_details WHERE purpose = 'your purpose text';`. The registration row exists.
7. Run `SELECT * FROM taxpayer_information WHERE registration_id = 'that id';`. The taxpayer row exists.
8. Run `SELECT * FROM id_information WHERE registration_id = 'that id';`. No ID row exists.

**Impact:** A failed submission leaves orphan data that needs manual cleanup. A crash mid-submit leaves the same orphans.

**Fix:** Wrap the whole submit in one `Connection` with `setAutoCommit(false)` and commit or roll back once. The DAOs already accept a connection in the agent path; extend that pattern to the other inserts.
