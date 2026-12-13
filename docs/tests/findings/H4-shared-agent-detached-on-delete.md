# H4: Deleting an agent's owner registration silently detaches the agent from other registrations

[Back to index](README.md)

**Severity:** High
**Area:** data model (`database/schema.sql:130`, `RegistrationDAO`)

`agent_information` has one `registration_id` with `ON DELETE CASCADE`, while `registration_details.agent_tin` points back at the agent. One agent can be referenced by many registrations, but the agent row belongs to exactly one. Verified:

```
PASS  cross-link: deleting owner registration cascades agent away
PASS  cross-link: other registration survives but loses agent
```

**Reproduce:**
1. Run `SELECT agent_tin, registration_id FROM agent_information WHERE agent_tin = '123-456-789-000';`. The owner is `REG-000003`.
2. Link a second registration to the same agent: `UPDATE registration_details SET agent_tin = '123-456-789-000' WHERE registration_id = 'REG-000006';`.
3. Delete the owner: `DELETE FROM registration_details WHERE registration_id = 'REG-000003';`.
4. Run `SELECT * FROM agent_information WHERE agent_tin = '123-456-789-000';`. The agent row is gone.
5. Run `SELECT registration_id, agent_tin FROM registration_details WHERE registration_id = 'REG-000006';`. `agent_tin` is now NULL.

The same happens from the UI: open Registration, delete `REG-000003`, then open `REG-000006`. Its agent is blank.

**Fix:** Make the agent the owning side only (drop `registration_id` from `agent_information`, keep `registration_details.agent_tin`), or use `ON DELETE SET NULL` plus a join table for the many-to-many. At minimum, warn before deleting a registration whose agent is shared.
