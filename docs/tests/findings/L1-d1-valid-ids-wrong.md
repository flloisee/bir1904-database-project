# L1: Query D1 reports `valid_ids = 1` for a registration with no IDs

[Back to index](README.md)

**Severity:** Low
**Area:** `database/queries.sql:118`

With a `LEFT JOIN`, a registration with zero IDs still produces one row where `id_expiry IS NULL`, and the `CASE` counts that as valid:

```sql
SUM(CASE WHEN ii.id_expiry IS NULL OR ii.id_expiry >= CURDATE() THEN 1 ELSE 0 END)
```

**Reproduce:**
1. Load the seed.
2. Run `DELETE FROM id_information WHERE registration_id = 'REG-000001';`.
3. Run the D1 query from `database/queries.sql`.
4. Find the `REG-000001` row. `total_ids` is 0 and `valid_ids` is 1.
5. Because D3 uses `valid_ids`, the completeness score also counts that registration as having a valid ID.

**Fix:** `SUM(CASE WHEN ii.id_number IS NULL THEN 0 WHEN ii.id_expiry IS NULL OR ii.id_expiry >= CURDATE() THEN 1 ELSE 0 END)`.
