# C1: Plaintext database credentials are committed to git

[Back to index](README.md)

**Severity:** Critical
**Area:** secrets management

`ui/db.properties` is tracked in git with a real-looking password in clear text. It appears in commits `87cddb4` and `e95255a`, so deleting the file now does not remove it from history. `db.properties` is also missing from `.gitignore`.

Separately, the first-run setup dialog writes the same file with default permissions (`-rw-r--r--`, world-readable), and the seed data ships a hardcoded login.

**Reproduce:**
1. Run `git ls-files -s ui/db.properties`. It prints a tracked entry with mode `100644`.
2. Run `git log --oneline --all -- ui/db.properties`. It lists commits `87cddb4` and `e95255a`.
3. Run `grep -n "db.properties" .gitignore`. There is no match.
4. Open `ui/db.properties`. The `db.password` line holds the password as plain text.
5. In a scratch directory with no `db.properties`, start the app, complete the Database Setup dialog, then run `ls -l db.properties`. The file is `-rw-r--r--`.
6. Run `grep -n "admin" database/data.sql`. Line 179 seeds `('admin', 'admin123', 'System Administrator', 1)`.

**Impact:** Anyone with repository access has the database password and an admin login. Rotating the password does not help until history is rewritten.

**Fix:** Add `ui/db.properties` to `.gitignore`, purge it from history (`git filter-repo`), ship a `db.properties.example`, keep the password out of the repo, and stop seeding a default credential. Write the saved file with `Files.setPosixFilePermissions(..., rw-------)`.
