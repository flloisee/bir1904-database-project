# L5: One seed record violates the PhilSys rule

[Back to index](README.md)

**Severity:** Low
**Area:** seed data

`REG-000017` (`AGUILAR REALTY CORP`, a `Non-Individual`) has a `philsys_number`. PhilSys is an individual identifier. This is the only consistency anomaly found in the seed. All other cross-table checks came back clean: 0 married-without-spouse, 0 spouse-for-unmarried, 0 agent-link mismatches, 0 foreign-field bleed, 0 malformed formats.

**Reproduce:**
1. Run `SELECT registration_id, name_category, philsys_number FROM taxpayer_information WHERE name_category <> 'Individual' AND philsys_number IS NOT NULL;`.
2. The result is `REG-000017`, `Non-Individual`, with a PhilSys number.
3. Run `SELECT taxpayer_type FROM registration_details WHERE registration_id = 'REG-000017';`. The type is `Filipino Citizen`, so the record is a company, not a person.

**Fix:** Null the PhilSys number for `REG-000017`, or add a `CHECK` tying PhilSys to `name_category = 'Individual'`.
