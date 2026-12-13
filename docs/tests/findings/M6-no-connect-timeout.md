# M6: No JDBC connect or socket timeout, so an unreachable database can freeze the UI

[Back to index](README.md)

**Severity:** Medium
**Area:** connection handling (`ui/src/DBConnection.java`)

No `connectTimeout` or `socketTimeout` is set on the URL or driver, and calls run on the EDT in several paths. A firewall-dropped host or a hung server blocks the UI for the OS TCP timeout.

**Reproduce:**
1. Set `db.url` to an address that drops packets, for example `jdbc:mysql://10.255.255.1:3306/bir_1904?useSSL=false&serverTimezone=Asia/Manila&allowPublicKeyRetrieval=true`.
2. Start the app and log in.
3. The login dialog stops responding. It stays frozen until the OS TCP timeout expires.
4. Run `grep -rn "connectTimeout\|socketTimeout" ui/src ui/db.properties`. There is no match.

**Fix:** Add `connectTimeout=5000&socketTimeout=10000` to the URL defaults, and keep DB calls off the EDT.
