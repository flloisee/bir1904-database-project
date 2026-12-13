# H1: `is_admin` is stored and loaded but never enforced

[Back to index](README.md)

**Severity:** High
**Area:** authorization

`users.is_admin` is selected into `User.admin` (`ui/src/DAOs.java:25`, `ui/src/Models.java:24`) and never read anywhere. Every authenticated user can create, edit, and delete every row, including agents, taxpayers, and the only admin account.

**Reproduce:**
1. Run `SELECT username, is_admin FROM users;`. The seed has one admin.
2. Insert a non-admin user: `INSERT INTO users (username, password, full_name, is_admin) VALUES ('clerk', 'clerk123', 'Front Desk', 0);`.
3. Start the app and log in as `clerk` with `clerk123`.
4. Open Registration, select `REG-000020`, and delete it.
5. Run `SELECT COUNT(*) FROM registration_details WHERE registration_id = 'REG-000020';`. The count is 0, so the non-admin delete succeeded.
6. Run `grep -rn "isAdmin" ui/src`. The only match is the getter in `Models.java`.

**Fix:** Either drop `is_admin` or gate destructive actions (delete, user management) behind `user.isAdmin()`. Right now the column gives a false sense of role separation.
