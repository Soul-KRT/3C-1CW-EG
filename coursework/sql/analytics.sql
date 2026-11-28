-- Set these parameters to the period/player/case selected in the SQL client.
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;
SET @from_ms = 0;
SET @to_ms = 9223372036854775807;
SET @nickname = 'soul_krt';
SET @case_name = 'elements';

-- 1. History in the same order as runtime pity reconstruction.
SELECT ss.nickname, ss.case_name, s.id, ss.id AS session_id,
       ss.date, s.position, s.reward
FROM spin_sessions ss JOIN spins s ON s.session_id = ss.id
WHERE ss.nickname = @nickname AND ss.case_name = @case_name
ORDER BY s.id DESC;

-- 2. Sessions and results are distinct metrics; x10 counts as ONE opening.
SELECT case_name, COUNT(*) AS opening_count, SUM(spin_count) AS result_count
FROM spin_sessions WHERE date >= @from_ms AND date < @to_ms
GROUP BY case_name ORDER BY opening_count DESC;

-- 3. Observed distribution, not configured reward probability.
SELECT case_name, reward, COUNT(*) AS reward_count
FROM v_spin_history WHERE date >= @from_ms AND date < @to_ms
GROUP BY case_name, reward ORDER BY case_name, reward_count DESC;

-- 4. x1 / x10 usage.
SELECT spin_count, COUNT(*) AS opening_count
FROM spin_sessions WHERE date >= @from_ms AND date < @to_ms GROUP BY spin_count;

-- 5. Active players.
SELECT nickname, COUNT(DISTINCT session_id) AS opening_count, COUNT(*) AS result_count
FROM v_spin_history WHERE date >= @from_ms AND date < @to_ms
GROUP BY nickname ORDER BY opening_count DESC;

-- 6. Resource flow in a half-open interval of epoch milliseconds.
SELECT player, operation, SUM(amount) AS total_amount
FROM sparks_history WHERE date >= @from_ms AND date < @to_ms
GROUP BY player, operation;

-- 7. LEFT JOIN with preaggregation avoids multiplying amounts by reward rows.
SELECT b.player, b.amount AS current_sparks,
       COALESCE(a.openings, 0) AS openings, COALESCE(a.results, 0) AS results,
       COALESCE(k.key_count, 0) AS key_count, COALESCE(h.spent_sparks, 0) AS spent_sparks
FROM sparks b
LEFT JOIN (SELECT nickname, COUNT(*) openings, SUM(spin_count) results
           FROM spin_sessions WHERE date >= @from_ms AND date < @to_ms GROUP BY nickname) a
    ON a.nickname = b.player
LEFT JOIN (SELECT nickname, SUM(amount) key_count FROM `keys` GROUP BY nickname) k
    ON k.nickname = b.player
-- Spent = every TAKE minus GachaRollback refunds of failed openings.
LEFT JOIN (SELECT player,
                  SUM(CASE WHEN operation = 'TAKE' THEN amount ELSE -amount END) spent_sparks
           FROM sparks_history
           WHERE (operation = 'TAKE' OR reason LIKE 'GachaRollback:%')
             AND date >= @from_ms AND date < @to_ms GROUP BY player) h
    ON h.player = b.player
ORDER BY openings DESC, b.player;

-- 8. Player timeline: sparks operations and openings from one UNION view.
SELECT date, source, action, case_name, amount, details
FROM v_player_activity WHERE nickname = @nickname ORDER BY date DESC, source;

-- 9. Actual sparks spent per case from the same timeline, net of refunds.
-- Non-NULL case_name comes only from Gacha:<case> and GachaRollback:<case>,
-- so a GIVE here is a refund of a failed opening and is subtracted.
SELECT case_name,
       SUM(CASE WHEN action = 'TAKE' THEN amount
                ELSE -amount END) AS spent_sparks
FROM v_player_activity
WHERE source = 'SPARKS' AND case_name IS NOT NULL
GROUP BY case_name ORDER BY spent_sparks DESC;

-- 10. Every resource of the player in one result.
SELECT resource, case_name, amount FROM v_player_resources
WHERE nickname = @nickname ORDER BY resource, case_name;

-- 11. Must return no rows for complete sessions.
SELECT ss.id, ss.spin_count, COUNT(s.id) AS actual_results
FROM spin_sessions ss LEFT JOIN spins s ON s.session_id = ss.id
GROUP BY ss.id, ss.spin_count HAVING COUNT(s.id) <> ss.spin_count;

-- 12. Inspect real plans. A full scan on a small demo table is not an error.
EXPLAIN SELECT s.reward FROM spin_sessions ss JOIN spins s ON s.session_id=ss.id
WHERE ss.nickname=@nickname AND ss.case_name=@case_name ORDER BY s.id DESC;
EXPLAIN SELECT 1 FROM spin_sessions ss JOIN spins s ON s.session_id=ss.id
WHERE ss.nickname=@nickname AND ss.case_name=@case_name AND s.reward='diamond_kit' LIMIT 1;
EXPLAIN SELECT case_name,reward,COUNT(*) FROM v_spin_history GROUP BY case_name,reward;
