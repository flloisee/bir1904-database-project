# H2: Weak authentication: plaintext passwords, case-insensitive usernames, no global throttle

[Back to index](README.md)

**Severity:** High
**Area:** authentication (`ui/src/DAOs.java:15`, `ui/src/LoginDialog.java:95`)

Passwords are stored and compared in plaintext. The username lookup relies on the table's `utf8mb4_unicode_ci` collation, so `ADMIN` logs in as `admin`. The three-attempt limit lives in the dialog instance, not the account or the app, so reopening the app resets it. Failed attempts are not logged.

**Reproduce:**
1. Run `SELECT username, password FROM users;`. The password column shows `admin123` as plain text.
2. Start the app and log in with `admin` / `admin123`. It succeeds.
3. Restart the app and log in with `ADMIN` / `admin123`. It also succeeds.
4. Restart the app and enter a wrong password three times. The dialog reports "Too many failed login attempts" and exits the app.
5. Restart the app. The three attempts are available again.
6. Run `grep -n "equals" ui/src/DAOs.java`. Line 23 compares the stored string directly with `storedPassword.equals(password)`.

**Fix:** Hash with bcrypt, Argon2, or PBKDF2, compare hashes, make the username comparison case-sensitive unless you deliberately normalize it, and log failed attempts.
