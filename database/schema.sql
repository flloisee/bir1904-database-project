CREATE DATABASE IF NOT EXISTS BIR_Form1904;
USE BIR_Form1904;

CREATE TABLE Agent_Information (
    agent_tin VARCHAR(15) PRIMARY KEY,
    agent_name VARCHAR(100) NOT NULL,
    agent_rdo VARCHAR(10),
    agent_address TEXT,
    agent_contact VARCHAR(20),
    agent_email VARCHAR(100)
);

CREATE TABLE Taxpayer_Info (
    tin_id VARCHAR(15) PRIMARY KEY,
    taxpayer_name VARCHAR(50) NOT NULL,
    gender CHAR(1) NOT NULL,
    civil_status VARCHAR(20) NOT NULL,
    birth_date DATE NOT NULL,
    birth_place VARCHAR(100) NOT NULL,
    local_address TEXT NOT NULL,
    contact_no VARCHAR(20),
    email VARCHAR(100),
    mother_name VARCHAR(150) NOT NULL,
    father_name VARCHAR(150) NOT NULL
);

CREATE TABLE ID_Information (
    id_number VARCHAR(50) PRIMARY KEY,
    tin_id VARCHAR(15) NOT NULL,
    id_type VARCHAR(50) NOT NULL,
    id_effective DATE,
    id_expiry DATE,
    CONSTRAINT fk_id_taxpayer FOREIGN KEY (tin_id) 
        REFERENCES Taxpayer_Info(tin_id) ON DELETE CASCADE
);

CREATE TABLE Registration_Details (
    reg_id INT AUTO_INCREMENT PRIMARY KEY,
    tin_id VARCHAR(15) NOT NULL,
    agent_tin VARCHAR(15),
    reg_date DATE NOT NULL,
    rdo_code VARCHAR(10) NOT NULL,
    taxpayer_type VARCHAR(50) NOT NULL,
    purpose TEXT NOT NULL,
    CONSTRAINT fk_reg_taxpayer FOREIGN KEY (tin_id) 
        REFERENCES Taxpayer_Info(tin_id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_agent FOREIGN KEY (agent_tin) 
        REFERENCES Agent_Information(agent_tin) ON DELETE SET NULL
);

CREATE TABLE Spouse_Information (
    spouse_tin VARCHAR(15) PRIMARY KEY,
    tin_id VARCHAR(15) NOT NULL,
    spouse_name VARCHAR(150) NOT NULL,
    employment VARCHAR(50),
    CONSTRAINT fk_spouse_taxpayer FOREIGN KEY (tin_id) 
        REFERENCES Taxpayer_Info(tin_id) ON DELETE CASCADE
);