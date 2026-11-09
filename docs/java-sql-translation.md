# Java Method → SQL Translation

Every data operation in the application ends up as SQL. This table lists the repository/service calls used in the code and the statement Spring Data JPA (or the service's native SQL) executes for each. `registration_details` is used as the example table.

## Repository operations

| Operation | Java call | Generated SQL |
|---|---|---|
| Read | `repository.findAll(Sort.by("registrationId"))` | `SELECT * FROM registration_details ORDER BY registration_id ASC` |
| Exists | `repository.existsById(registrationId)` | `SELECT COUNT(*) FROM registration_details WHERE registration_id = ?` |
| Create | `repository.save(entity)` (new) | `INSERT INTO registration_details (registration_id, agent_tin, reg_date, taxpayer_type, purpose) VALUES (?, ?, ?, ?, ?)` |
| Update | `repository.save(entity)` (existing) | `UPDATE registration_details SET agent_tin = ?, reg_date = ?, taxpayer_type = ?, purpose = ? WHERE registration_id = ?` |
| Delete | `repository.delete(entity)` | `DELETE FROM registration_details WHERE registration_id = ?` |

`existsById` is used before saving and to enable or disable the Delete button. The same pattern applies to the other four repositories with their own primary keys.

## Dashboard counts

| Java call | SQL |
|---|---|
| `registrationDetailsRepository.count()` | `SELECT COUNT(*) FROM registration_details` |
| `agentInformationRepository.count()` | `SELECT COUNT(*) FROM agent_information` |
| `taxpayerInformationRepository.count()` | `SELECT COUNT(*) FROM taxpayer_information` |
| `idInformationRepository.count()` | `SELECT COUNT(*) FROM id_information` |
| `spouseInformationRepository.count()` | `SELECT COUNT(*) FROM spouse_information` |

## Registration ID generation

| Method | When | SQL |
|---|---|---|
| `initializeCounter()` | On startup, create table | `CREATE TABLE IF NOT EXISTS registration_id_counter (counter_name VARCHAR(64) PRIMARY KEY, last_value INT NOT NULL);` |
| `initializeCounter()` | Check if seeded | `SELECT COUNT(*) FROM registration_id_counter WHERE counter_name = 'REGISTRATION';` |
| `initializeCounter()` | Seed initial value | `INSERT INTO registration_id_counter (counter_name, last_value) VALUES ('REGISTRATION', ?);` |
| `peekNextRegistrationId()` | Preview on New Form (no increment) | `SELECT last_value FROM registration_id_counter WHERE counter_name = 'REGISTRATION';` |
| `consumeNextRegistrationId()` | On save, lock the row | `SELECT last_value FROM registration_id_counter WHERE counter_name = 'REGISTRATION' FOR UPDATE;` |
| `consumeNextRegistrationId()` | On save, increment | `UPDATE registration_id_counter SET last_value = ? WHERE counter_name = 'REGISTRATION';` |

The `FOR UPDATE` lock prevents two simultaneous saves from receiving the same ID.
