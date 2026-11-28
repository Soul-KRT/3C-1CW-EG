package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.*;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SchemaManager;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletionException;
import static org.junit.jupiter.api.Assertions.*;

class SpinSqlIntegrationTest {
    private HikariDataSource pool;
    private SpinSqlService service;

    @BeforeEach void connect() throws Exception {
        String url = System.getenv("GACHA_TEST_JDBC_URL");
        Assumptions.assumeTrue(url != null && url.contains("gacha_test"), "Use an isolated gacha_test database");
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(System.getenv().getOrDefault("GACHA_TEST_DB_USER", "root"));
        config.setPassword(System.getenv().getOrDefault("GACHA_TEST_DB_PASSWORD", ""));
        pool = new HikariDataSource(config);
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP VIEW IF EXISTS v_spin_history, v_player_activity, v_player_resources");
            for (String name : List.of("spins", "spin_sessions", "sparks_history", "sparks", "`keys`")) s.execute("DROP TABLE IF EXISTS " + name);
            SchemaManager.initialize(c);
        }
        service = new SpinSqlService(pool);
    }
    @AfterEach void close() { if (pool != null) pool.close(); }

    private long count(String table) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement(); ResultSet rows = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rows.next(); return rows.getLong(1);
        }
    }
    private void execute(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) { s.execute(sql); }
    }
    @Test void cleanInstallHasFiveTablesAndCanBeRechecked() throws Exception {
        try (Connection c = pool.getConnection()) { SchemaManager.initialize(c); }
        try (Connection c = pool.getConnection(); Statement s = c.createStatement(); ResultSet rows = s.executeQuery(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE'")) {
            rows.next(); assertEquals(5, rows.getInt(1));
        }
    }
    @Test void x1CreatesParentAndSingleResult() throws Exception {
        service.insertSpinSession("Player", "normal", List.of("diamond"), 1000).join();
        assertEquals(1, count("spin_sessions")); assertEquals(1, count("spins"));
        assertTrue(service.hasReward("PLAYER", "normal", "diamond").join());
        assertFalse(service.hasReward("player", "other", "diamond").join());
    }
    @Test void x10PreservesPositionsAndHistoryUsesInsertionOrderNotClock() throws Exception {
        List<String> rewards = java.util.stream.IntStream.rangeClosed(1, 10).mapToObj(i -> "reward" + i).toList();
        long id = service.insertSpinSession("player", "normal", rewards, 9000).join();
        service.insertSpinSession("player", "normal", List.of("latest"), 1000).join();
        assertEquals(2, count("spin_sessions")); assertEquals(11, count("spins"));
        List<String> expected = new ArrayList<>(rewards); Collections.reverse(expected); expected.add(0, "latest");
        assertEquals(expected, service.getSpins("player", "normal").join());
        assertEquals(expected, new SpinSqlService(pool).getSpinsByCases("player").join().get("normal").stream().map(h -> h.rewardName()).toList());
        service.insertSpinSession("player", "other", List.of("foreign"), 5000).join();
        var history = service.getSpinHistory("PLAYER", "normal").join();
        assertEquals(expected, history.stream().map(h -> h.rewardName()).toList());
        assertEquals(1000, history.get(0).date());
        try (Connection c = pool.getConnection(); PreparedStatement s = c.prepareStatement("SELECT position,reward FROM spins WHERE session_id=? ORDER BY position")) {
            s.setLong(1, id);
            try (ResultSet rows = s.executeQuery()) {
                for (int i = 1; i <= 10; i++) { assertTrue(rows.next()); assertEquals(i, rows.getInt(1)); assertEquals("reward" + i, rows.getString(2)); }
            }
        }
    }
    @Test void childFailureRollsBackParentAndAllBatchEntries() throws Exception {
        execute("CREATE TRIGGER reject_test_reward BEFORE INSERT ON spins FOR EACH ROW BEGIN IF NEW.reward='fail' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected child failure'; END IF; END");
        List<String> rewards = new ArrayList<>(Collections.nCopies(9, "ok")); rewards.add("fail");
        assertThrows(CompletionException.class, () -> service.insertSpinSession("player", "normal", rewards, 1000).join());
        assertEquals(0, count("spin_sessions")); assertEquals(0, count("spins"));
    }
    @Test void constraintsRejectOrphansDuplicatesAndInvalidModes() throws Exception {
        assertThrows(SQLException.class, () -> execute("INSERT INTO spins(session_id,reward,position) VALUES(999,'orphan',1)"));
        assertThrows(SQLException.class, () -> execute("INSERT INTO sparks_history(player,amount,operation,reason,date) VALUES('absent',1,'GIVE','test',1)"));
        long id = service.insertSpinSession("player", "normal", List.of("diamond"), 1000).join();
        assertThrows(SQLException.class, () -> execute("INSERT INTO spins(session_id,reward,position) VALUES(" + id + ",'duplicate',1)"));
        assertThrows(SQLException.class, () -> execute("INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('player','normal',2,1)"));
        execute("DELETE FROM spin_sessions WHERE id=" + id);
        assertEquals(0, count("spins"));
    }
    @Test void viewExposesJoinedData() throws Exception {
        service.insertSpinSession("Player", "normal", List.of("diamond"), 123456).join();
        try (Connection c = pool.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT * FROM v_spin_history")) {
            assertTrue(r.next()); assertEquals("player", r.getString("nickname")); assertEquals("normal", r.getString("case_name"));
            assertEquals(1, r.getInt("spin_count")); assertEquals(123456, r.getLong("date")); assertFalse(r.next());
        }
    }
    @Test void activityAndResourceViewsUnionBothSources() throws Exception {
        var sparks = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkSqlService.class);
        var keys = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeySqlService.class);
        assertTrue(sparks.giveSparks("player", 100, "admin"));
        assertTrue(sparks.takeSparks("player", 40, "Gacha:normal"));
        assertTrue(keys.addKeys("player", "premium", 2));
        service.insertSpinSession("player", "normal", Collections.nCopies(10, "diamond"), 5000).join();
        List<String> activity = new ArrayList<>();
        try (Connection c = pool.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(
                "SELECT source, action, COALESCE(case_name, '-'), amount FROM v_player_activity WHERE nickname='player' ORDER BY source, action")) {
            while (r.next()) activity.add(r.getString(1) + " " + r.getString(2) + " " + r.getString(3) + " " + r.getInt(4));
        }
        assertEquals(List.of("SPARKS GIVE - 100", "SPARKS TAKE normal 40", "SPIN OPEN_X10 normal 10"), activity);
        List<String> resources = new ArrayList<>();
        try (Connection c = pool.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(
                "SELECT resource, COALESCE(case_name, '-'), amount FROM v_player_resources WHERE nickname='player' ORDER BY resource")) {
            while (r.next()) resources.add(r.getString(1) + " " + r.getString(2) + " " + r.getInt(3));
        }
        assertEquals(List.of("KEYS premium 2", "SPARKS - 60"), resources);
    }
    @Test void databaseReadFailureIsNotSilentlyTreatedAsEmptyHistory() throws Exception {
        execute("DROP VIEW v_spin_history"); execute("DROP TABLE spins");
        assertThrows(CompletionException.class, () -> service.getSpins("player", "normal").join());
        assertThrows(CompletionException.class, () -> service.hasReward("player", "normal", "reward").join());
    }
    @Test void legacyStartupIsRejectedWithoutChangingExistingData() throws Exception {
        execute("DROP VIEW v_spin_history"); execute("DROP TABLE spins"); execute("DROP TABLE spin_sessions");
        execute("CREATE TABLE spins(id INT PRIMARY KEY, nickname VARCHAR(32), case_name VARCHAR(128), reward VARCHAR(128), date BIGINT)");
        execute("INSERT INTO spins VALUES(7,'player','normal','legacy',1)");
        try (Connection c = pool.getConnection()) { assertThrows(SQLException.class, () -> SchemaManager.initialize(c)); }
        assertEquals(1, count("spins"));
    }

    private <T> T injectedService(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        T instance = constructor.newInstance();
        var sql = org.mockito.Mockito.mock(ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService.class);
        org.mockito.Mockito.when(sql.getDataSource()).thenReturn(pool);
        var field = type.getDeclaredField("sqlService");
        field.setAccessible(true);
        field.set(instance, sql);
        return instance;
    }
    @Test void sparkBalanceAndAuditCommitTogetherAndRejectOverdraft() throws Exception {
        var sparks = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkSqlService.class);
        assertTrue(sparks.giveSparks("player",100,"test"));
        assertTrue(sparks.takeSparks("player",40,"test"));
        assertFalse(sparks.takeSparks("player",100,"test"));
        assertEquals(60, sparks.getSparks("player"));
        assertEquals(2, count("sparks_history"));
    }
    @Test void failedAuditInsertRollsBackTheBalance() throws Exception {
        var sparks = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkSqlService.class);
        assertTrue(sparks.giveSparks("player",100,"initial"));
        execute("CREATE TRIGGER reject_test_audit BEFORE INSERT ON sparks_history FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected audit failure'");
        assertFalse(sparks.takeSparks("player",40,"test"));
        assertEquals(100, sparks.getSparks("player"));
        assertEquals(1, count("sparks_history"));
    }
    @Test void concurrentSparkDebitsCannotOverspendBalance() throws Exception {
        var sparks = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark.SparkSqlService.class);
        assertTrue(sparks.giveSparks("player",1000,"initial"));
        var attempts = java.util.stream.IntStream.range(0,15)
            .mapToObj(i -> java.util.concurrent.CompletableFuture.supplyAsync(() -> sparks.takeSparks("player",100,"concurrent"))).toList();
        assertEquals(10, attempts.stream().filter(future -> future.join()).count());
        assertEquals(0, sparks.getSparks("player"));
        assertEquals(11, count("sparks_history"));
    }
    @Test void keyBalancesAreSeparatedByCaseAndCannotBecomeNegative() throws Exception {
        var keys = injectedService(ru.cwcode.soul_krt.elementcraft.elementgacha.service.key.KeySqlService.class);
        assertTrue(keys.addKeys("player","normal",3));
        assertTrue(keys.addKeys("player","premium",2));
        assertTrue(keys.takeKeys("player","normal",2));
        assertFalse(keys.takeKeys("player","normal",2));
        assertEquals(1, keys.getKeys("player","normal"));
        assertEquals(2, keys.getKeys("player","premium"));
        assertEquals(2, count("`keys`"));
    }
}
