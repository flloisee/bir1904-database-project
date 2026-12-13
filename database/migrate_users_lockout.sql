-- Adds lockout columns and PBKDF2-sized password to an existing users table.
-- Run once against databases created from an older schema.sql.
USE bir_1904;

ALTER TABLE users
    MODIFY password VARCHAR(255) NOT NULL COMMENT 'PBKDF2 hash: pbkdf2$iter$salt$hash',
    ADD COLUMN failed_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN locked_until DATETIME NULL;

-- Reset admin to the seeded password 'admin123' (PBKDF2, same as database/data.sql).
UPDATE users
   SET password = 'pbkdf2$210000$0qIF/bUzMLTVgREsyg92kg==$bmas8beC346IfJxHsa0T+F/n64xth/hLCO7/fkfp+Wc=',
       failed_attempts = 0,
       locked_until = NULL
 WHERE username = 'admin';

SELECT username, full_name, is_admin, failed_attempts, locked_until FROM users;
