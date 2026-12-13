-- =====================================================================
-- BIR Form 1904 Database  |  Schema
-- Target: MySQL 8.0.13+ (uses DEFAULT (CURRENT_DATE) and CHECK constraints)
-- Run order: schema.sql -> data.sql -> queries.sql
-- Safe to re-run: every statement is guarded (CREATE ... IF NOT EXISTS, procedure guard)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS bir_1904;
USE bir_1904;

-- ---------------------------------------------------------------------
-- TABLE: agent_information
-- Created first because registration_details references it.
-- The FK back to registration_details is added at the bottom (ALTER TABLE)
-- to break the circular dependency between the two tables.
-- registration_id is the optional owning registration: it is nullable and
-- ON DELETE SET NULL so one agent can be shared by many registrations.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS agent_information (
    agent_tin        VARCHAR(15)  NOT NULL,
    agent_name       VARCHAR(70)  NOT NULL,
    agent_rdo        VARCHAR(3)   NOT NULL COMMENT 'RDO code range: 001-126',
    agent_address    VARCHAR(150) NOT NULL,
    agent_contact    VARCHAR(15)  NOT NULL,
    agent_email      VARCHAR(40)  NOT NULL,
    registration_id  VARCHAR(10)  NULL COMMENT 'Owning registration; NULL if detached',
    CONSTRAINT pk_agent_information PRIMARY KEY (agent_tin),
    CONSTRAINT chk_agent_rdo CHECK (
        agent_rdo REGEXP '^[0-9]{3}$'
        AND CAST(agent_rdo AS UNSIGNED) BETWEEN 1 AND 126
    )
);

-- ---------------------------------------------------------------------
-- TABLE: registration_details
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS registration_details (
    registration_id  VARCHAR(10) NOT NULL,
    agent_tin        VARCHAR(15) NULL COMMENT 'TIN of applicant''s agent; nullable if no agent',
    reg_date         DATE        NOT NULL DEFAULT (CURRENT_DATE) COMMENT 'Date of successful registration',
    taxpayer_type    CHAR(40)    NOT NULL,
    purpose          VARCHAR(20) NOT NULL,
    CONSTRAINT pk_registration_details PRIMARY KEY (registration_id),
    CONSTRAINT chk_taxpayer_type CHECK (
        taxpayer_type IN (
            'Filipino Citizen',
            'Foreign National',
            'One-time Filipino',
            'One-time Foreign',
            'Passive Income',
            'Estate'
        )
    ),
    CONSTRAINT fk_registration_agent
        FOREIGN KEY (agent_tin) REFERENCES agent_information (agent_tin)
        ON UPDATE CASCADE
        ON DELETE SET NULL
);

-- ---------------------------------------------------------------------
-- TABLE: taxpayer_information
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS taxpayer_information (
    registration_id  VARCHAR(10)  NOT NULL,
    philsys_number   VARCHAR(19)  NULL UNIQUE COMMENT 'PhilSys card ID number',
    foreign_tin      VARCHAR(20)  NULL,
    residence        VARCHAR(150) NULL COMMENT 'Foreign residence (foreign applicants only)',
    taxpayer_name    VARCHAR(70)  NOT NULL,
    name_category    VARCHAR(15)  NOT NULL,
    birth_date       DATE         NOT NULL,
    birth_place      VARCHAR(150) NOT NULL,
    local_address    VARCHAR(150) NOT NULL,
    foreign_address  VARCHAR(150) NULL,
    arrival_date     DATE         NULL COMMENT 'Date of arrival in PH (foreign applicants only)',
    gender           CHAR(1)      NOT NULL,
    civil_status     CHAR(1)      NOT NULL,
    contact_no       VARCHAR(15)  NOT NULL,
    email            VARCHAR(40)  NOT NULL,
    mother_name      VARCHAR(70)  NOT NULL,
    father_name      VARCHAR(70)  NOT NULL,
    CONSTRAINT pk_taxpayer_information PRIMARY KEY (registration_id),
    CONSTRAINT chk_name_category CHECK (name_category IN ('Individual', 'Non-Individual', 'Estate')),
    CONSTRAINT chk_gender        CHECK (gender IN ('M', 'F', 'I')),
    CONSTRAINT chk_civil_status  CHECK (civil_status IN ('S', 'M', 'W', 'L')),
    CONSTRAINT chk_arrival_after_birth CHECK (arrival_date IS NULL OR arrival_date >= birth_date),
    CONSTRAINT chk_philsys_individual CHECK (philsys_number IS NULL OR name_category = 'Individual'),
    CONSTRAINT fk_taxpayer_registration
        FOREIGN KEY (registration_id) REFERENCES registration_details (registration_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- TABLE: id_information
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS id_information (
    id_number        VARCHAR(20) NOT NULL,
    id_type          VARCHAR(30) NOT NULL,
    id_effective     DATE        NOT NULL,
    id_expiry        DATE        NULL,
    registration_id  VARCHAR(10) NOT NULL,
    CONSTRAINT pk_id_information PRIMARY KEY (id_number),
    CONSTRAINT chk_id_dates CHECK (id_expiry IS NULL OR id_expiry >= id_effective),
    CONSTRAINT fk_id_registration
        FOREIGN KEY (registration_id) REFERENCES registration_details (registration_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- TABLE: spouse_information
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS spouse_information (
    spouse_id             VARCHAR(10) NOT NULL,
    spouse_employment     VARCHAR(40) NOT NULL,
    spouse_name           VARCHAR(70) NOT NULL,
    spouse_tin            VARCHAR(15) NULL,
    spouse_employer_name  VARCHAR(70) NULL,
    spouse_employer_tin   VARCHAR(15) NULL,
    registration_id       VARCHAR(10) NOT NULL,
    CONSTRAINT pk_spouse_information PRIMARY KEY (spouse_id),
    CONSTRAINT chk_spouse_employment CHECK (
        spouse_employment IN (
            'Unemployed',
            'Employed-Locally',
            'Employed-Abroad',
            'Engaged in Business'
        )
    ),
    CONSTRAINT fk_spouse_registration
        FOREIGN KEY (registration_id) REFERENCES registration_details (registration_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- TABLE: id_sequence
-- Monotonic counters for generated business IDs (registration, spouse).
-- Values are seeded in data.sql and never reset, so a deleted highest row
-- does not free its ID for reuse.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS id_sequence (
    seq_name  VARCHAR(20) NOT NULL,
    next_val  INT         NOT NULL,
    CONSTRAINT pk_id_sequence PRIMARY KEY (seq_name)
);

-- ---------------------------------------------------------------------
-- Back-reference FK: agent_information -> registration_details
-- (added after registration_details exists; guarded so schema.sql is
-- re-runnable -- MySQL has no ADD CONSTRAINT IF NOT EXISTS)
-- ---------------------------------------------------------------------
DROP PROCEDURE IF EXISTS add_agent_fk;
DELIMITER $$
CREATE PROCEDURE add_agent_fk()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
                   WHERE CONSTRAINT_SCHEMA = DATABASE()
                     AND TABLE_NAME = 'agent_information'
                     AND CONSTRAINT_NAME = 'fk_agent_registration') THEN
        ALTER TABLE agent_information
            ADD CONSTRAINT fk_agent_registration
            FOREIGN KEY (registration_id) REFERENCES registration_details (registration_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL;
    END IF;
END$$
DELIMITER ;
CALL add_agent_fk();
DROP PROCEDURE add_agent_fk;

-- ---------------------------------------------------------------------
-- TABLE: users
-- Application login accounts used by ui/LoginDialog.
-- Passwords are stored as PBKDF2 hashes (pbkdf2$iterations$salt$hash),
-- never as plaintext.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    username        VARCHAR(30)  NOT NULL,
    password        VARCHAR(255) NOT NULL COMMENT 'PBKDF2 hash: pbkdf2$iter$salt$hash',
    full_name       VARCHAR(70)  NOT NULL,
    is_admin        TINYINT(1)   NOT NULL DEFAULT 0,
    failed_attempts INT          NOT NULL DEFAULT 0,
    locked_until    DATETIME     NULL,
    PRIMARY KEY (username)
);

-- Verify tables were created
SHOW TABLES;
