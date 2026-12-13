# M5: Saved `db.properties` is world-readable

[Back to index](README.md)

**Severity:** Medium
**Area:** file permissions (`ui/src/DBConnection.java`)

The setup dialog writes `db.properties` with the process umask, observed as `-rw-r--r--`. On a shared machine, other users can read the database password.

**Reproduce:**
1. Move or delete `ui/db.properties`.
2. Start the app from that directory.
3. Complete the Database Setup dialog with any working host, port, database, user, and password.
4. Run `ls -l db.properties`. The permissions are `-rw-r--r--`.
5. Run `cat db.properties`. The password is readable by every local user.

**Fix:** After writing, set POSIX permissions to owner-only.
