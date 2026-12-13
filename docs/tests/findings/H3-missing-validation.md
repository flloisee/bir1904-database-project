# H3: Missing validation lets impossible and malformed data through

[Back to index](README.md)

**Severity:** High
**Area:** validation (`ui/src/NewFormPanel.java:432`)

`validateFormFields` only checks presence and `yyyy-MM-dd` parseability. All of the following were accepted by the UI and saved:

| Input | Accepted | Should be rejected |
|---|---|---|
| Birth date in the future | yes | yes |
| Arrival date before birth date | yes | yes |
| ID expiry earlier than effective date | yes | yes |
| Email `not-an-email` | yes | yes |
| Agent RDO `999` | yes | range is 001-126 |
| 1-digit or 20-digit contact number | yes | PH mobile `09XXXXXXXXX` |
| Any TIN format | yes | `###-###-###-###` |

The database does not backstop most of these either. The only `CHECK`s are on enums (gender, civil status, taxpayer type, spouse employment, name category) plus PhilSys uniqueness and length.

**Reproduce:**
1. Open New Form and fill every required field with valid values.
2. Set Birth Date to `2999-01-01` and submit. The registration saves.
3. Submit again with Birth Date `1991-01-01` and Arrival Date `1990-01-01`. It saves.
4. Submit again with ID Effective Date `2025-01-01` and ID Expiry Date `2020-01-01`. It saves.
5. Submit again with Taxpayer Email `not-an-email`. It saves.
6. Submit again with Agent RDO `999`, Agent Contact `1`, and Agent TIN `x`. It saves.
7. Confirm each row with `SELECT ... FROM taxpayer_information WHERE registration_id = '...';` or the matching table.

**Fix:** Add range and cross-field checks in the UI and mirror the cheap ones as `CHECK` constraints. At minimum: `birth_date <= CURDATE()`, `arrival_date >= birth_date`, `id_expiry >= id_effective`, `agent_rdo BETWEEN 1 AND 126`, and an email shape check.
