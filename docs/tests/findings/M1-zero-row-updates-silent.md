# M1: DAO updates and deletes silently succeed on zero rows

[Back to index](README.md)

**Severity:** Medium
**Area:** DAO contract (`ui/src/DAOs.java`)

`executeUpdate()` results are never inspected. Editing or deleting a row that no longer exists reports success to the caller:

```
NOTE  reg update of a nonexistent row reports no error (0 rows affected ignored)
```

`TaxpayerDAO.update` also takes the primary key from the model, so a caller that changes `registrationId` in memory updates zero rows with no error:

```
NOTE  TaxpayerDAO.update uses model.registrationId as WHERE; changing it client-side silently matches no row
```

**Reproduce (code):**
1. Load a registration: `RegistrationDetails r = new RegistrationDAO().findById("REG-000001");`.
2. Delete it: `new RegistrationDAO().delete("REG-000001");`.
3. Change the detached object: `r.setPurpose("edited after delete");`.
4. Call `new RegistrationDAO().update(r);`. No exception is thrown, and `SELECT purpose FROM registration_details WHERE registration_id = 'REG-000001';` returns no row.
5. For the taxpayer key, load `TaxpayerInformation t = new TaxpayerDAO().findByRegistrationId("REG-000002");`, set `t.setRegistrationId("REG-000001")`, call `new TaxpayerDAO().update(t)`, and confirm no row changes.

**Reproduce (UI):** Open two app instances. Delete `REG-000001` in the first. In the second, open the stale detail dialog, edit the purpose, and save. The save reports success.

**Fix:** Return `boolean` (or throw) when `executeUpdate() == 0` for update and delete.
