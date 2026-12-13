# L3: `docs/system-overview.md` describes a different application

[Back to index](README.md)

**Severity:** Low
**Area:** documentation

The overview says the app is Vaadin Flow plus Spring Boot, served at `http://localhost:8080`, with an activity log and `AuditLogService`. The actual app is a Java Swing desktop app run with `run.sh`, and there is no activity log. `ui/README.md` is accurate; `docs/system-overview.md` is not.

**Reproduce:**
1. Run `grep -n "Vaadin\|Spring Boot\|localhost:8080\|AuditLogService" docs/system-overview.md`. Each claim appears.
2. Run `grep -n "Swing\|run.sh" ui/README.md`. The UI README describes a Swing app.
3. Run `ls ui/src/*.java` and open `MainFrame.java`. The entry point creates a `JFrame`, not a Spring context.

**Fix:** Rewrite or remove the stale overview.
