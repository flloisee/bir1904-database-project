# L2: Query D2 excludes "One-time Foreign" registrants

[Back to index](README.md)

**Severity:** Low
**Area:** `database/queries.sql:149`

`WHERE rd.taxpayer_type = 'Foreign National'` drops the `One-time Foreign` type, so seed registration `REG-000015` never appears in the foreign-national report.

**Reproduce:**
1. Run `SELECT registration_id FROM registration_details WHERE taxpayer_type = 'One-time Foreign';`. It returns `REG-000015`.
2. Run the D2 query from `database/queries.sql`.
3. Search the result for `REG-000015`. It is absent.

**Fix:** `WHERE rd.taxpayer_type IN ('Foreign National', 'One-time Foreign')`.
