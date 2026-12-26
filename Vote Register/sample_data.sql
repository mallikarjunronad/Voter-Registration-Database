-- ============================================================================
-- Sample Data for Voter Registration Database
-- Contains: 3 constituencies, 5 polling booths, 10 voters
-- ============================================================================

USE voter_db;

-- Disable FK checks temporarily only if re-running cleanly
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE voters;
TRUNCATE TABLE polling_booths;
TRUNCATE TABLE constituencies;
SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------------------------------------------------------
-- 1. Insert 3 Constituencies
-- ----------------------------------------------------------------------------
INSERT INTO constituencies (name, district, state) VALUES
    ('North Metro Central', 'Bengaluru Urban', 'Karnataka'),
    ('Lakeside East',       'Bengaluru Urban', 'Karnataka'),
    ('Heritage South',      'Mysuru',          'Karnataka');

-- ----------------------------------------------------------------------------
-- 2. Insert 5 Polling Booths
-- ----------------------------------------------------------------------------
INSERT INTO polling_booths (booth_name, location, constituency_id, capacity) VALUES
    ('Govt High School Booth A',    'MG Road, Block 1',         1, 1200),
    ('Community Hall Booth B',      'Indiranagar 2nd Stage',    1, 950),
    ('Lakeview PU College Booth',   'Ulsoor Main Road',         2, 1100),
    ('Municipal Library Booth',     'Koramangala 4th Block',    2, 850),
    ('Town Hall Heritage Booth',    'Sayyaji Rao Road, Mysuru', 3, 1000);

-- ----------------------------------------------------------------------------
-- 3. Insert 10 Voters (all 18+ years old)
-- ----------------------------------------------------------------------------
INSERT INTO voters (
    voter_card_no, full_name, dob, gender, address, phone, constituency_id, booth_id, registered_on, status
) VALUES
    ('IND-KA-1001', 'Aarav Sharma',      '1998-04-12', 'Male',   '14 Residency Road, Bengaluru',    '9845011101', 1, 1, '2025-01-10', 'Active'),
    ('IND-KA-1002', 'Priya Nair',        '1995-09-25', 'Female', '22 Church Street, Bengaluru',     '9845011102', 1, 1, '2025-01-12', 'Active'),
    ('IND-KA-1003', 'Rohan Verma',       '2002-02-18', 'Male',   '88 12th Main, Indiranagar',       '9845011103', 1, 2, '2025-02-04', 'Active'),
    ('IND-KA-1004', 'Ananya Iyer',       '1989-11-03', 'Female', '45 CMH Road, Indiranagar',        '9845011104', 1, 2, '2025-02-15', 'Inactive'),
    ('IND-KA-1005', 'Vikram Rao',        '1992-07-30', 'Male',   '19 Kensington Road, Ulsoor',      '9845011105', 2, 3, '2025-03-01', 'Active'),
    ('IND-KA-1006', 'Meera Krishnan',    '2004-06-14', 'Female', '7 Lakefront Lane, Ulsoor',        '9845011106', 2, 3, '2025-03-20', 'Active'),
    ('IND-KA-1007', 'Samir Kulkarni',    '1985-12-09', 'Other',  '310 80ft Road, Koramangala',      '9845011107', 2, 4, '2025-04-05', 'Active'),
    ('IND-KA-1008', 'Divya Menon',       '1999-01-22', 'Female', '56 5th Cross, Koramangala',       '9845011108', 2, 4, '2025-04-18', 'Active'),
    ('IND-KA-1009', 'Karthik Gowda',     '1991-08-17', 'Male',   '102 Devaraja Mohalla, Mysuru',    '9845011109', 3, 5, '2025-05-02', 'Active'),
    ('IND-KA-1010', 'Sneha Deshmukh',    '2000-03-28', 'Female', '78 Saraswathipuram, Mysuru',      '9845011110', 3, 5, '2025-05-19', 'Inactive');

-- Quick sanity check counts
SELECT 'constituencies' AS table_name, COUNT(*) AS row_count FROM constituencies
UNION ALL
SELECT 'polling_booths', COUNT(*) FROM polling_booths
UNION ALL
SELECT 'voters', COUNT(*) FROM voters;
