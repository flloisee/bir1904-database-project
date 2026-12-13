# M3: `schema.sql` is not idempotent

[Back to index](README.md)

**Severity:** Medium
**Area:** database setup (`database/schema.sql:130`)

Re-running `schema.sql` fails:

```
ERROR 1826 (HY000): Duplicate foreign key constraint name 'fk_agent_registration'
```

`CREATE TABLE IF NOT EXISTS` is used, but the closing `ALTER TABLE ... ADD CONSTRAINT` is not guarded. Setup instructions that say "run schema.sql" break on a second run.

**Reproduce:**
1. Run `mysql --no-defaults -uroot -p -h127.0.0.1 -P3306 < database/schema.sql`. It succeeds.
2. Run the same command again.
3. The second run stops with `ERROR 1826 (HY000): Duplicate foreign key constraint name 'fk_agent_registration'`.

**Fix:** Drop the constraint first, or create both tables without the circular FK and add it only when absent (check `information_schema`). MySQL 8+ has no `ADD CONSTRAINT IF NOT EXISTS`, so use a stored-procedure guard or `DROP FOREIGN KEY` before the add.
