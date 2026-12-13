# H5: ID generators reuse IDs after the highest row is deleted

[Back to index](README.md)

**Severity:** High
**Area:** identity generation (`ui/src/DAOs.java:52`, `ui/src/DAOs.java:653`)

`nextRegistrationId()` and `nextSpouseId()` compute `MAX(...) + 1`. Deleting the highest-numbered row frees its ID for reuse:

```
PASS  idgen: registration id is reused after deleting the max row
PASS  idgen: spouse id is reused after deleting the max row
```

**Reproduce:**
1. Run `SELECT registration_id FROM registration_details ORDER BY CAST(SUBSTRING(registration_id, 5) AS UNSIGNED) DESC LIMIT 1;`. The result is `REG-000020`.
2. Delete it with `DELETE FROM registration_details WHERE registration_id = 'REG-000020';`.
3. Submit a new registration through New Form.
4. Run the query from step 1 again. The new row is `REG-000020`, the same ID as the deleted record.
5. For spouses, run `SELECT spouse_id FROM spouse_information ORDER BY CAST(SUBSTRING(spouse_id, 4) AS UNSIGNED) DESC LIMIT 1;`. The result is `SP-000010`.
6. Delete `SP-000010`, then add a spouse through New Form. The new spouse gets `SP-000010`.

**Impact:** A reused registration number can be mistaken for the deleted record, and any external reference to it now points at a different person.

**Fix:** Use `AUTO_INCREMENT` (or a dedicated sequence table) so IDs are never reused. `MAX+1` is also racy under concurrent submits.
