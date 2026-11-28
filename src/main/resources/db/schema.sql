CREATE TABLE IF NOT EXISTS sparks (
    player VARCHAR(32) NOT NULL PRIMARY KEY,
    amount INT UNSIGNED NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sparks_history (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    player VARCHAR(32) NOT NULL,
    amount INT UNSIGNED NOT NULL DEFAULT 0,
    operation VARCHAR(16) NOT NULL,
    reason VARCHAR(256) NOT NULL,
    date BIGINT NOT NULL,
    CONSTRAINT fk_sparks_history_player FOREIGN KEY (player)
        REFERENCES sparks(player) ON DELETE RESTRICT,
    KEY idx_sparks_history_player_date (player, date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `keys` (
    nickname VARCHAR(32) NOT NULL,
    case_name VARCHAR(128) NOT NULL,
    amount INT UNSIGNED NOT NULL,
    PRIMARY KEY (nickname, case_name),
    KEY idx_keys_case_name (case_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS spin_sessions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nickname VARCHAR(32) NOT NULL,
    case_name VARCHAR(128) NOT NULL,
    spin_count TINYINT UNSIGNED NOT NULL,
    date BIGINT NOT NULL,
    CONSTRAINT ck_spin_sessions_count CHECK (spin_count IN (1, 10)),
    KEY idx_spin_sessions_player_case_date (nickname, case_name, date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS spins (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT UNSIGNED NOT NULL,
    reward VARCHAR(128) NOT NULL,
    position TINYINT UNSIGNED NOT NULL,
    CONSTRAINT fk_spins_session FOREIGN KEY (session_id)
        REFERENCES spin_sessions(id) ON DELETE CASCADE,
    CONSTRAINT uq_spins_session_position UNIQUE (session_id, position),
    CONSTRAINT ck_spins_position CHECK (position BETWEEN 1 AND 10),
    KEY idx_spins_session_reward (session_id, reward)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_spin_history AS
SELECT s.id, ss.id AS session_id, ss.nickname, ss.case_name,
       ss.spin_count, s.position, s.reward, ss.date
FROM spin_sessions ss
JOIN spins s ON s.session_id = ss.id;

-- One timeline per player: sparks operations and case openings.
-- For SPIN rows amount is the number of results in the session.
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

-- All current resources of a player: the sparks balance and keys of every case.
CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_player_resources AS
SELECT player AS nickname, _utf8mb4'SPARKS' COLLATE utf8mb4_unicode_ci AS resource, NULL AS case_name, amount
FROM sparks
UNION ALL
SELECT nickname, _utf8mb4'KEYS' COLLATE utf8mb4_unicode_ci, case_name, amount
FROM `keys`;
