-- note: spouse_info should be updated. should spouse be optional one?

-- ============================================================
-- BIR FORM 1904 — APPLICATION FOR REGISTRATION
-- Database Schema (Academic Project)
-- ============================================================

CREATE DATABASE IF NOT EXISTS bir_form_1904
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE bir_form_1904;

-- ============================================================
-- TABLE 1: taxpayer_info
-- Stores core personal identity and contact information.
-- ============================================================

CREATE TABLE taxpayer_info (
  tin_id        VARCHAR(15)   NOT NULL,
  full_name     VARCHAR(200)  NOT NULL,
  gender        CHAR(1)       NOT NULL,
  civil_status  VARCHAR(20)   NOT NULL,
  birth_date    DATE          NOT NULL,
  birth_place   VARCHAR(100)  NOT NULL,
  local_address TEXT          NOT NULL,
  contact_no    VARCHAR(20)   NULL,
  email         VARCHAR(100)  NULL,
  mother_name   VARCHAR(150)  NOT NULL,
  father_name   VARCHAR(150)  NOT NULL,

  CONSTRAINT pk_taxpayer     PRIMARY KEY (tin_id),
  CONSTRAINT chk_gender      CHECK (gender IN ('M', 'F')),
  CONSTRAINT chk_civil       CHECK (civil_status IN (
                               'Single', 'Married', 'Widowed', 'Legally Separated'
                             ))
);

-- ============================================================
-- TABLE 2: id_information
-- Stores identification documents provided by the taxpayer.
-- One taxpayer may have multiple ID records.
-- ============================================================

CREATE TABLE id_information (
  id_number     VARCHAR(50)   NOT NULL,
  tin_id        VARCHAR(15)   NOT NULL,
  id_type       VARCHAR(50)   NOT NULL,
  id_effective  DATE          NULL,
  id_expiry     DATE          NULL,

  CONSTRAINT pk_id            PRIMARY KEY (id_number),
  CONSTRAINT fk_id_taxpayer   FOREIGN KEY (tin_id)
                                REFERENCES taxpayer_info (tin_id)
                                ON UPDATE CASCADE
                                ON DELETE RESTRICT
);

-- ============================================================
-- TABLE 3: agent_information
-- Stores details of authorized representatives.
-- Standalone entity — linked to filings via registration_details.
-- ============================================================

CREATE TABLE agent_information (
  agent_tin     VARCHAR(15)   NOT NULL,
  agent_name    VARCHAR(100)  NOT NULL,
  agent_rdo     VARCHAR(10)   NULL,
  agent_address TEXT          NULL,
  agent_contact VARCHAR(20)   NULL,
  agent_email   VARCHAR(100)  NULL,

  CONSTRAINT pk_agent         PRIMARY KEY (agent_tin)
);

-- ============================================================
-- TABLE 4: registration_details
-- Records each Form 1904 filing event.
-- ============================================================

CREATE TABLE registration_details (
  reg_id        INT           NOT NULL AUTO_INCREMENT,
  tin_id        VARCHAR(15)   NOT NULL,
  agent_tin     VARCHAR(15)   NULL,
  reg_date      DATE          NOT NULL,
  rdo_code      VARCHAR(10)   NOT NULL,
  taxpayer_type VARCHAR(50)   NOT NULL,
  purpose       TEXT          NOT NULL,

  CONSTRAINT pk_registration       PRIMARY KEY (reg_id),
  CONSTRAINT fk_reg_taxpayer       FOREIGN KEY (tin_id)
                                     REFERENCES taxpayer_info (tin_id)
                                     ON UPDATE CASCADE
                                     ON DELETE RESTRICT,
  CONSTRAINT fk_reg_agent          FOREIGN KEY (agent_tin)
                                     REFERENCES agent_information (agent_tin)
                                     ON UPDATE CASCADE
                                     ON DELETE SET NULL,
  CONSTRAINT chk_taxpayer_type     CHECK (taxpayer_type IN (
                                     'E.O. 98 (Filipino Citizen)',
                                     'One-Time Transaction',
                                     'Passive Income Earner Only',
                                     'Estate (Non-Business)'
                                   ))
);

-- ============================================================
-- TABLE 5: spouse_information
-- Stores spouse data as declared on the form.
-- Only populated for married registrants.
-- ============================================================

CREATE TABLE spouse_information (
  spouse_tin    VARCHAR(15)   NOT NULL,
  tin_id        VARCHAR(15)   NOT NULL, -- The Foreign Key
  spouse_name   VARCHAR(150)  NOT NULL,
  employment    VARCHAR(50)   NULL,

  CONSTRAINT pk_spouse             PRIMARY KEY (spouse_tin),
  CONSTRAINT uq_taxpayer_spouse    UNIQUE (tin_id), 
  
  CONSTRAINT fk_spouse_taxpayer    FOREIGN KEY (tin_id)
                                     REFERENCES taxpayer_info (tin_id)
                                     ON UPDATE CASCADE
                                     ON DELETE RESTRICT,
  CONSTRAINT chk_employment        CHECK (employment IN (
                                     'Unemployed',
                                     'Employed Locally',
                                     'Employed Abroad',
                                     'Engaged in Business/Practice of Profession'
                                   ))
);
