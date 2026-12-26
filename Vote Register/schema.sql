-- ============================================================================
-- Voter Registration Database Schema (MySQL 8.0+)
-- Domain: Government and Public Services
-- ============================================================================

CREATE DATABASE IF NOT EXISTS voter_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE voter_db;

-- Drop tables in dependency order for clean re-initialization (demo convenience)
DROP TABLE IF EXISTS voters;
DROP TABLE IF EXISTS polling_booths;
DROP TABLE IF EXISTS constituencies;

-- ----------------------------------------------------------------------------
-- 1. Constituencies Table
-- ----------------------------------------------------------------------------
CREATE TABLE constituencies (
    constituency_id INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    district        VARCHAR(100) NOT NULL,
    state           VARCHAR(100) NOT NULL,
    CONSTRAINT chk_constituency_name_nonempty CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. Polling Booths Table
--    FK: constituency_id -> constituencies(constituency_id) ON DELETE RESTRICT
-- ----------------------------------------------------------------------------
CREATE TABLE polling_booths (
    booth_id        INT AUTO_INCREMENT PRIMARY KEY,
    booth_name      VARCHAR(120) NOT NULL,
    location        VARCHAR(200) NOT NULL,
    constituency_id INT NOT NULL,
    capacity        INT NOT NULL,
    CONSTRAINT chk_booth_capacity_positive CHECK (capacity > 0),
    CONSTRAINT fk_booth_constituency
        FOREIGN KEY (constituency_id)
        REFERENCES constituencies (constituency_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. Voters Table
--    FK: constituency_id -> constituencies(constituency_id) ON DELETE RESTRICT
--    FK: booth_id        -> polling_booths(booth_id)        ON DELETE SET NULL
--    NOTE: MySQL 8 requires parentheses for expression defaults: DEFAULT (CURRENT_DATE).
-- ----------------------------------------------------------------------------
CREATE TABLE voters (
    voter_id        INT AUTO_INCREMENT PRIMARY KEY,
    voter_card_no   VARCHAR(30) NOT NULL UNIQUE,
    full_name       VARCHAR(120) NOT NULL,
    dob             DATE NOT NULL,
    gender          ENUM('Male', 'Female', 'Other') NOT NULL,
    address         VARCHAR(255) NOT NULL,
    phone           VARCHAR(15),
    constituency_id INT NOT NULL,
    booth_id        INT NULL,
    registered_on   DATE NOT NULL DEFAULT (CURRENT_DATE),
    status          ENUM('Active', 'Inactive') NOT NULL DEFAULT 'Active',
    CONSTRAINT chk_voter_card_nonempty CHECK (CHAR_LENGTH(TRIM(voter_card_no)) > 0),
    CONSTRAINT chk_voter_name_nonempty CHECK (CHAR_LENGTH(TRIM(full_name)) > 0),
    CONSTRAINT fk_voter_constituency
        FOREIGN KEY (constituency_id)
        REFERENCES constituencies (constituency_id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    CONSTRAINT fk_voter_booth
        FOREIGN KEY (booth_id)
        REFERENCES polling_booths (booth_id)
        ON DELETE SET NULL
        ON UPDATE CASCADE
) ENGINE=InnoDB;

-- Helpful indexes for fast lookup & reporting
CREATE INDEX idx_voters_constituency ON voters (constituency_id);
CREATE INDEX idx_voters_booth ON voters (booth_id);
CREATE INDEX idx_voters_status ON voters (status);
CREATE INDEX idx_booths_constituency ON polling_booths (constituency_id);

-- ----------------------------------------------------------------------------
-- Age Verification Triggers (18+ rule)
-- MySQL 8 forbids non-deterministic functions like CURDATE() inside CHECK
-- constraints (ERROR 3814), so we enforce the 18+ rule dynamically using
-- BEFORE INSERT and BEFORE UPDATE triggers in addition to Java validation.
-- ----------------------------------------------------------------------------
DELIMITER //

CREATE TRIGGER trg_voters_age_check_insert
BEFORE INSERT ON voters
FOR EACH ROW
BEGIN
    IF TIMESTAMPDIFF(YEAR, NEW.dob, CURDATE()) < 18 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Age restriction violated: Voter must be at least 18 years old.';
    END IF;
END //

CREATE TRIGGER trg_voters_age_check_update
BEFORE UPDATE ON voters
FOR EACH ROW
BEGIN
    IF TIMESTAMPDIFF(YEAR, NEW.dob, CURDATE()) < 18 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Age restriction violated: Voter must be at least 18 years old.';
    END IF;
END //

DELIMITER ;
