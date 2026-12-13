# M4: Two schema and seed copies can drift

[Back to index](README.md)

**Severity:** Medium
**Area:** maintainability

`database/schema.sql` and `database/data.sql` are separate copies of `ui/lib/schema.sql` and `ui/lib/data.sql`. They already differ in formatting, constraint defaults (`is_admin` default `0` vs `1`), and seed rows. Both load and both pass the integration suite today, but a change to one will not reach the other. The README and `run.sh` point at `../database`, so the `ui/lib` copies are dead weight that can mislead.

**Reproduce:**
1. Run `diff -u database/schema.sql ui/lib/schema.sql | head -60`. The defaults and formatting differ.
2. Run `diff -u database/data.sql ui/lib/data.sql | head -60`. The seed rows differ.
3. Run `grep -n "is_admin" database/schema.sql ui/lib/schema.sql`. The defaults are `0` and `1`.
4. Run `grep -n "schema.sql" ui/run.sh ui/README.md`. Both point at `../database`.

**Fix:** Delete `ui/lib/*.sql` or replace them with symlinks or relative references to `../database`.
