# M2: Null dates throw `NullPointerException` instead of a handled error

[Back to index](README.md)

**Severity:** Medium
**Area:** DAO (`ui/src/DAOs.java:419`)

`Date.valueOf(t.getBirthDate())` throws NPE when the model's date is null. The UI validates required dates, so normal flows avoid it, but the DAO API promises `SQLException` and callers only catch that. A malformed or partial model produces an unhandled runtime exception.

**Reproduce:**
1. In a Java test class on the app classpath, create `TaxpayerInformation t = new TaxpayerInformation();`.
2. Leave `birthDate` null and call `new TaxpayerDAO().insert(t);`.
3. Catch `SQLException` only, as the UI does. The call throws `NullPointerException` from `Date.valueOf(null)` instead.
4. Repeat with `new TaxpayerDAO().update(t);` against an existing registration. It throws the same NPE.

**Fix:** Use the `nullableDate` helper that already exists for arrival and expiry, or fail fast with `IllegalArgumentException` naming the field.
