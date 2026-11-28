package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/** Creates only an empty schema; migration of existing data is an operator action. */
public final class SchemaManager {
    private static final Map<String, List<String>> COLUMNS = new LinkedHashMap<>();
    static {
        COLUMNS.put("sparks", List.of("player", "amount"));
        COLUMNS.put("sparks_history", List.of("id", "player", "amount", "operation", "reason", "date"));
        COLUMNS.put("keys", List.of("nickname", "case_name", "amount"));
        COLUMNS.put("spin_sessions", List.of("id", "nickname", "case_name", "spin_count", "date"));
        COLUMNS.put("spins", List.of("id", "session_id", "reward", "position"));
    }
    private static final Map<String, String> VIEWS = new LinkedHashMap<>();
    static {
        VIEWS.put("v_spin_history", "id, session_id, nickname, case_name, spin_count, position, reward, date");
        VIEWS.put("v_player_activity", "nickname, date, source, action, case_name, amount, details, source_id");
        VIEWS.put("v_player_resources", "nickname, resource, case_name, amount");
    }
    private SchemaManager() {}

    public static void initialize(Connection connection) throws SQLException, IOException {
        int existing = 0;
        for (String table : COLUMNS.keySet()) {
            if (exists(connection, "SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name=?", table)) existing++;
        }
        if (existing == 0) {
            try (InputStream stream = SchemaManager.class.getResourceAsStream("/db/schema.sql")) {
                if (stream == null) throw new IOException("Missing db/schema.sql");
                try (Statement statement = connection.createStatement()) {
                    for (String sql : new String(stream.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
                        if (!sql.isBlank()) statement.execute(sql);
                    }
                }
            }
        }
        verify(connection);
    }

    public static void verify(Connection connection) throws SQLException {
        for (Map.Entry<String, List<String>> table : COLUMNS.entrySet()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT column_name FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name=? ORDER BY ordinal_position")) {
                statement.setString(1, table.getKey());
                try (ResultSet rows = statement.executeQuery()) {
                    List<String> actual = new ArrayList<>();
                    while (rows.next()) actual.add(rows.getString(1));
                    if (!actual.equals(table.getValue())) incompatible("Columns of " + table.getKey());
                }
            }
            require(connection, "SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name=? AND engine='InnoDB'", table.getKey());
        }
        require(connection, "SELECT 1 FROM information_schema.key_column_usage WHERE table_schema=DATABASE() AND table_name='spins' " +
            "AND column_name='session_id' AND referenced_table_name='spin_sessions' AND referenced_column_name='id'", null);
        require(connection, "SELECT 1 FROM information_schema.key_column_usage WHERE table_schema=DATABASE() AND table_name='sparks_history' " +
            "AND column_name='player' AND referenced_table_name='sparks' AND referenced_column_name='player'", null);
        require(connection, "SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='spins' " +
            "AND index_name='uq_spins_session_position' AND non_unique=0", null);
        for (String index : List.of("idx_spin_sessions_player_case_date", "idx_spins_session_reward", "idx_sparks_history_player_date", "idx_keys_case_name")) {
            require(connection, "SELECT 1 FROM information_schema.statistics WHERE table_schema=DATABASE() AND index_name=?", index);
        }
        for (Map.Entry<String, String> view : VIEWS.entrySet()) {
            require(connection, "SELECT 1 FROM information_schema.views WHERE table_schema=DATABASE() AND table_name=?", view.getKey());
            try (Statement statement = connection.createStatement(); ResultSet ignored = statement.executeQuery(
                    "SELECT " + view.getValue() + " FROM " + view.getKey() + " LIMIT 0")) {
                // Verify the view's public columns without reading the data.
            }
        }
    }

    private static boolean exists(Connection connection, String sql, String parameter) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (parameter != null) statement.setString(1, parameter);
            try (ResultSet rows = statement.executeQuery()) { return rows.next(); }
        }
    }
    private static void require(Connection connection, String sql, String parameter) throws SQLException {
        if (!exists(connection, sql, parameter)) incompatible("Missing constraint, index or view: " + parameter);
    }
    private static void incompatible(String detail) throws SQLException {
        throw new SQLException("Incompatible ElementGacha schema. Back up the database and run db/migration/V2__spin_sessions.sql on a copy first. " + detail);
    }
}
