-- =====================================================================
-- BIR Form 1904 Database  |  Queries (10 total)
-- 3 Simple, 4 Moderate, 3 Difficult
-- Note: expiry-based queries use CURDATE(), so results change over time.
-- =====================================================================
USE bir_1904;

-- =====================================================================
-- SIMPLE QUERIES
-- =====================================================================

-- S1. List all taxpayers with their registration date and type,
--     sorted from most recent to oldest.
SELECT
    registration_id,
    taxpayer_type,
    reg_date,
    purpose
FROM registration_details
ORDER BY reg_date DESC;

-- S2. Show all taxpayers who have expired IDs to flag registrations
--     backed by outdated documents that may need re-submission.
SELECT
    registration_id,
    id_type,
    id_number,
    id_expiry
FROM id_information
WHERE id_expiry IS NOT NULL
  AND id_expiry < CURDATE()
ORDER BY id_expiry ASC;

-- S3. Count registrations by taxpayer type.
SELECT
    taxpayer_type,
    COUNT(*) AS total_registrations
FROM registration_details
GROUP BY taxpayer_type
ORDER BY total_registrations DESC;

-- =====================================================================
-- MODERATE QUERIES
-- =====================================================================

-- M1. Count how many IDs each taxpayer submitted.
SELECT
    ti.taxpayer_name,
    rd.taxpayer_type,
    COUNT(ii.id_number) AS total_ids_submitted
FROM taxpayer_information AS ti
JOIN registration_details AS rd
    ON ti.registration_id = rd.registration_id
LEFT JOIN id_information AS ii
    ON ti.registration_id = ii.registration_id
GROUP BY
    ti.taxpayer_name,
    rd.taxpayer_type
ORDER BY total_ids_submitted ASC;

-- M2. For each taxpayer, list all IDs submitted and label each one
--     as valid or expired.
SELECT
    ti.taxpayer_name,
    ii.id_type,
    ii.id_number,
    ii.id_expiry,
    CASE
        WHEN ii.id_expiry IS NULL        THEN 'Valid (No Expiry)'
        WHEN ii.id_expiry >= CURDATE()   THEN 'Valid'
        ELSE 'Expired'
    END AS id_status
FROM taxpayer_information AS ti
JOIN id_information AS ii
    ON ti.registration_id = ii.registration_id
ORDER BY ti.taxpayer_name, ii.id_expiry;

-- M3. Show all registrations that are not assisted by an agent.
SELECT
    ti.taxpayer_name,
    rd.registration_id,
    rd.taxpayer_type,
    rd.reg_date,
    rd.purpose
FROM registration_details AS rd
JOIN taxpayer_information AS ti
    ON rd.registration_id = ti.registration_id
WHERE rd.agent_tin IS NULL
ORDER BY rd.reg_date DESC;

-- M4. Show all agent-assisted registrations with the agent's name, RDO,
--     and their client's taxpayer type.
SELECT
    ai.agent_name,
    ai.agent_rdo,
    ai.agent_tin,
    ti.taxpayer_name,
    rd.taxpayer_type,
    rd.reg_date,
    rd.purpose
FROM registration_details AS rd
JOIN agent_information AS ai
    ON rd.agent_tin = ai.agent_tin
JOIN taxpayer_information AS ti
    ON rd.registration_id = ti.registration_id
ORDER BY ai.agent_name, rd.reg_date;

-- =====================================================================
-- DIFFICULT QUERIES
-- =====================================================================

-- D1. For each taxpayer registrant, show the total number of IDs submitted,
--     how many are still valid, and how many have already expired.
SELECT
    ti.taxpayer_name,
    rd.registration_id,
    rd.taxpayer_type,
    COUNT(ii.id_number) AS total_ids,
    SUM(CASE WHEN ii.id_number IS NULL THEN 0
             WHEN ii.id_expiry IS NULL
              OR ii.id_expiry >= CURDATE() THEN 1 ELSE 0 END) AS valid_ids,
    SUM(CASE WHEN ii.id_expiry IS NOT NULL
             AND ii.id_expiry <  CURDATE() THEN 1 ELSE 0 END) AS expired_ids
FROM taxpayer_information AS ti
JOIN registration_details AS rd
    ON ti.registration_id = rd.registration_id
LEFT JOIN id_information AS ii
    ON ti.registration_id = ii.registration_id
GROUP BY
    ti.taxpayer_name,
    rd.registration_id,
    rd.taxpayer_type
ORDER BY expired_ids DESC, total_ids DESC;

-- D2. Show all foreign national registrants with their foreign residence,
--     local address, arrival date, and how many IDs they submitted.
SELECT
    ti.taxpayer_name,
    ti.foreign_tin,
    ti.residence,
    ti.local_address,
    ti.arrival_date,
    DATEDIFF(CURDATE(), ti.arrival_date) AS days_since_arrival,
    COUNT(ii.id_number)                  AS id_count
FROM taxpayer_information AS ti
JOIN registration_details AS rd
    ON ti.registration_id = rd.registration_id
LEFT JOIN id_information AS ii
    ON ti.registration_id = ii.registration_id
WHERE rd.taxpayer_type IN ('Foreign National', 'One-time Foreign')
GROUP BY
    ti.registration_id,
    ti.taxpayer_name,
    ti.foreign_tin,
    ti.residence,
    ti.local_address,
    ti.arrival_date
ORDER BY ti.arrival_date;

-- D3. Score each registration on how complete its profile is across all
--     five tables (registration, taxpayer, IDs, spouse, agent).
--     Pinpoints registrations with data gaps that may cause processing issues.
SELECT
    rd.registration_id,
    ti.taxpayer_name,
    rd.taxpayer_type,
    CASE WHEN ti.philsys_number IS NOT NULL THEN 1 ELSE 0 END AS has_philsys,
    CASE WHEN rd.agent_tin      IS NOT NULL THEN 1 ELSE 0 END AS has_agent,
    CASE WHEN ti.civil_status = 'M' AND si.spouse_id IS NOT NULL THEN 1
         WHEN ti.civil_status != 'M' THEN 1
         ELSE 0
    END AS spouse_record_ok,
    COALESCE(ic.total_ids, 0) AS total_ids,
    COALESCE(ic.valid_ids, 0) AS valid_ids,
    (
          CASE WHEN ti.philsys_number IS NOT NULL THEN 1 ELSE 0 END
        + CASE WHEN rd.agent_tin      IS NOT NULL THEN 1 ELSE 0 END
        + CASE WHEN ti.civil_status = 'M' AND si.spouse_id IS NOT NULL THEN 1
               WHEN ti.civil_status != 'M' THEN 1 ELSE 0 END
        + CASE WHEN COALESCE(ic.total_ids, 0) > 0 THEN 1 ELSE 0 END
        + CASE WHEN COALESCE(ic.valid_ids, 0) > 0 THEN 1 ELSE 0 END
    ) AS completeness_score
FROM registration_details rd
JOIN taxpayer_information ti ON rd.registration_id = ti.registration_id
LEFT JOIN spouse_information si ON rd.registration_id = si.registration_id
LEFT JOIN (
    SELECT
        registration_id,
        COUNT(*) AS total_ids,
        SUM(CASE WHEN id_expiry IS NULL
                  OR id_expiry >= CURDATE() THEN 1 ELSE 0 END) AS valid_ids
    FROM id_information
    GROUP BY registration_id
) ic ON rd.registration_id = ic.registration_id
ORDER BY completeness_score ASC, rd.registration_id;
