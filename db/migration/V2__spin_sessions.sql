-- MySQL 8.0.16+. Stop all writers, make a backup, run on a COPY first.
-- Run without mysql --force. DDL implicitly commits; this is not one transaction.
-- On failure inspect intermediate objects and restore the backup before retrying.
DELIMITER $$
CREATE PROCEDURE migrate_element_gacha_v2()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    IF EXISTS (SELECT 1 FROM information_schema.tables
               WHERE table_schema = DATABASE()
                 AND table_name IN ('spin_sessions', 'spin_sessions_v2', 'spins_v2', 'spins_legacy_v1')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'V2 or partial migration already exists; inspect before retrying';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'spins' AND column_name = 'nickname') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Expected legacy spins schema';
    END IF;
    IF EXISTS (SELECT 1 FROM sparks_history h LEFT JOIN sparks b ON b.player = h.player WHERE b.player IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Orphan sparks_history rows; reconcile balances explicitly first';
    END IF;
    IF EXISTS (SELECT 1 FROM sparks WHERE amount < 0)
       OR EXISTS (SELECT 1 FROM sparks_history WHERE amount < 0 OR id <= 0)
       OR EXISTS (SELECT 1 FROM `keys` WHERE amount < 0)
       OR EXISTS (SELECT 1 FROM spins WHERE id <= 0) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Negative values or nonpositive event IDs require manual reconciliation';
    END IF;
    IF EXISTS (SELECT 1 FROM spins GROUP BY nickname, case_name, date HAVING COUNT(*) NOT IN (1, 10)) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Ambiguous legacy group size; expected x1 or x10';
    END IF;

    CREATE TABLE spin_sessions_v2 (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        nickname VARCHAR(32) NOT NULL,
        case_name VARCHAR(128) NOT NULL,
        spin_count TINYINT UNSIGNED NOT NULL,
        date BIGINT NOT NULL,
        CONSTRAINT ck_spin_sessions_count CHECK (spin_count IN (1,10)),
        KEY idx_spin_sessions_player_case_date (nickname, case_name, date)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
    CREATE TABLE spins_v2 (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
        session_id BIGINT UNSIGNED NOT NULL,
        reward VARCHAR(128) NOT NULL,
        position TINYINT UNSIGNED NOT NULL,
        CONSTRAINT fk_spins_session FOREIGN KEY (session_id) REFERENCES spin_sessions_v2(id) ON DELETE CASCADE,
        CONSTRAINT uq_spins_session_position UNIQUE (session_id, position),
        CONSTRAINT ck_spins_position CHECK (position BETWEEN 1 AND 10),
        KEY idx_spins_session_reward (session_id, reward)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

    START TRANSACTION;
    INSERT INTO spin_sessions_v2 (id, nickname, case_name, spin_count, date)
    SELECT MIN(id), nickname, case_name, COUNT(*), date
    FROM spins GROUP BY nickname, case_name, date;
    INSERT INTO spins_v2 (id, session_id, reward, position)
    SELECT id, MIN(id) OVER (PARTITION BY nickname, case_name, date), reward,
           ROW_NUMBER() OVER (PARTITION BY nickname, case_name, date ORDER BY id)
    FROM spins;
    IF (SELECT COUNT(*) FROM spins) <> (SELECT COUNT(*) FROM spins_v2)
       OR EXISTS (
           SELECT 1 FROM spins old
           LEFT JOIN spins_v2 s ON s.id = old.id
           LEFT JOIN spin_sessions_v2 ss ON ss.id = s.session_id
           WHERE s.id IS NULL OR BINARY s.reward <> BINARY old.reward
              OR BINARY ss.nickname <> BINARY old.nickname
              OR BINARY ss.case_name <> BINARY old.case_name OR ss.date <> old.date)
       OR EXISTS (
           SELECT 1 FROM spin_sessions_v2 ss LEFT JOIN spins_v2 s ON s.session_id = ss.id
           GROUP BY ss.id, ss.spin_count HAVING COUNT(s.id) <> ss.spin_count) THEN
        ROLLBACK;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Migration invariants failed; original spins preserved';
    END IF;
    COMMIT;

    ALTER TABLE sparks ENGINE=InnoDB,
        CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
        MODIFY amount INT UNSIGNED NOT NULL DEFAULT 0;
    ALTER TABLE sparks_history ENGINE=InnoDB,
        CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
        MODIFY id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
        MODIFY amount INT UNSIGNED NOT NULL DEFAULT 0,
        ADD KEY idx_sparks_history_player_date (player, date),
        ADD CONSTRAINT fk_sparks_history_player FOREIGN KEY (player) REFERENCES sparks(player) ON DELETE RESTRICT;
    ALTER TABLE `keys` ENGINE=InnoDB,
        CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci,
        MODIFY amount INT UNSIGNED NOT NULL,
        ADD KEY idx_keys_case_name (case_name);

    RENAME TABLE spins TO spins_legacy_v1,
                 spin_sessions_v2 TO spin_sessions, spins_v2 TO spins;
END$$
DELIMITER ;
CALL migrate_element_gacha_v2();
DROP PROCEDURE migrate_element_gacha_v2;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_spin_history AS
SELECT s.id, ss.id AS session_id, ss.nickname, ss.case_name,
       ss.spin_count, s.position, s.reward, ss.date
FROM spin_sessions ss JOIN spins s ON s.session_id = ss.id;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_player_activity AS
SELECT h.player AS nickname, h.date, _utf8mb4'SPARKS' COLLATE utf8mb4_unicode_ci AS source, h.operation AS action,
       CASE WHEN h.reason LIKE _utf8mb4'Gacha:%' COLLATE utf8mb4_unicode_ci THEN SUBSTRING(h.reason, 7)
            WHEN h.reason LIKE _utf8mb4'GachaRollback:%' COLLATE utf8mb4_unicode_ci THEN SUBSTRING(h.reason, 15) END AS case_name,
       h.amount, h.reason AS details, h.id AS source_id
FROM sparks_history h
UNION ALL
SELECT ss.nickname, ss.date, _utf8mb4'SPIN' COLLATE utf8mb4_unicode_ci,
       CONCAT(_utf8mb4'OPEN_X', ss.spin_count) COLLATE utf8mb4_unicode_ci, ss.case_name,
       ss.spin_count, NULL, ss.id
FROM spin_sessions ss;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_player_resources AS
SELECT player AS nickname, _utf8mb4'SPARKS' COLLATE utf8mb4_unicode_ci AS resource, NULL AS case_name, amount FROM sparks
UNION ALL
SELECT nickname, _utf8mb4'KEYS' COLLATE utf8mb4_unicode_ci, case_name, amount FROM `keys`;

-- Keep spins_legacy_v1 until row-for-row verification and backup are confirmed.
SELECT (SELECT COUNT(*) FROM spins_legacy_v1) AS legacy_rows,
       (SELECT COUNT(*) FROM spins) AS migrated_rows;
