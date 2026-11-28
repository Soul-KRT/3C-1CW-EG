package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.SpinHistory;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

@Service
public class SpinSqlService {
    private SQLService sqlService;
    private final DataSource suppliedDataSource;
    private SpinSqlService() { suppliedDataSource = null; }
    SpinSqlService(DataSource dataSource) { suppliedDataSource = Objects.requireNonNull(dataSource); }
    private DataSource dataSource() { return suppliedDataSource != null ? suppliedDataSource : sqlService.getDataSource(); }
    private Executor executor() { return suppliedDataSource != null ? ForkJoinPool.commonPool() : sqlService.getExecutor(); }
    public boolean isConnected() { return suppliedDataSource != null || sqlService.isConnected(); }

    public CompletableFuture<Boolean> hasReward(String nickname, String caseName, String reward) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT 1 FROM spin_sessions ss JOIN spins s ON s.session_id=ss.id " +
                         "WHERE ss.nickname=? AND ss.case_name=? AND s.reward=? LIMIT 1";
            try (Connection connection = dataSource().getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, nickname.toLowerCase(Locale.ROOT));
                statement.setString(2, caseName);
                statement.setString(3, reward);
                try (ResultSet rows = statement.executeQuery()) { return rows.next(); }
            } catch (SQLException exception) { throw new CompletionException(exception); }
        }, executor());
    }
    public CompletableFuture<Boolean> hasReward(String nickname, Case caseImpl, Reward reward) {
        return hasReward(nickname, caseImpl.getKey(), reward.getKey());
    }
    public CompletableFuture<Boolean> hasReward(Player player, Case caseImpl, Reward reward) {
        return hasReward(player.getName(), caseImpl, reward);
    }
    /** History of one case, newest result first: the order used for pity reconstruction. */
    public CompletableFuture<List<SpinHistory>> getSpinHistory(String nickname, String caseName) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT s.reward, ss.date FROM spin_sessions ss JOIN spins s ON s.session_id=ss.id " +
                         "WHERE ss.nickname=? AND ss.case_name=? ORDER BY s.id DESC";
            try (Connection connection = dataSource().getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, nickname.toLowerCase(Locale.ROOT));
                statement.setString(2, caseName);
                List<SpinHistory> history = new ArrayList<>();
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) history.add(new SpinHistory(caseName, rows.getString("reward"), rows.getLong("date")));
                }
                return history;
            } catch (SQLException exception) { throw new CompletionException(exception); }
        }, executor());
    }
    public CompletableFuture<List<String>> getSpins(String nickname, String caseName) {
        return getSpinHistory(nickname, caseName).thenApply(history -> history.stream().map(SpinHistory::rewardName).toList());
    }
    public CompletableFuture<List<String>> getSpins(Player player, Case caseImpl) {
        return getSpins(player.getName(), caseImpl.getKey());
    }
    public CompletableFuture<Map<String, List<SpinHistory>>> getSpinsByCases(String nickname) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT ss.case_name, s.reward, ss.date FROM spin_sessions ss " +
                         "JOIN spins s ON s.session_id=ss.id WHERE ss.nickname=? ORDER BY s.id DESC";
            try (Connection connection = dataSource().getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, nickname.toLowerCase(Locale.ROOT));
                Map<String, List<SpinHistory>> result = new LinkedHashMap<>();
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        String caseName = rows.getString("case_name");
                        result.computeIfAbsent(caseName, ignored -> new ArrayList<>())
                            .add(new SpinHistory(caseName, rows.getString("reward"), rows.getLong("date")));
                    }
                }
                return result;
            } catch (SQLException exception) { throw new CompletionException(exception); }
        }, executor());
    }

    public CompletableFuture<Long> insertSpinSession(String nickname, String caseName, List<String> rewards, long date) {
        List<String> snapshot = List.copyOf(rewards);
        if (snapshot.size() != 1 && snapshot.size() != 10) throw new IllegalArgumentException("Expected x1 or x10");
        if (nickname == null || nickname.isBlank() || nickname.length() > 32 || caseName == null || caseName.isBlank() || caseName.length() > 128)
            throw new IllegalArgumentException("Invalid player or case key");
        if (snapshot.stream().anyMatch(reward -> reward.isBlank() || reward.length() > 128))
            throw new IllegalArgumentException("Invalid reward key");
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = dataSource().getConnection()) {
                connection.setAutoCommit(false);
                try {
                    long sessionId;
                    try (PreparedStatement session = connection.prepareStatement(
                            "INSERT INTO spin_sessions (nickname,case_name,spin_count,date) VALUES (?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                        session.setString(1, nickname.toLowerCase(Locale.ROOT));
                        session.setString(2, caseName);
                        session.setInt(3, snapshot.size());
                        session.setLong(4, date);
                        if (session.executeUpdate() != 1) throw new SQLException("Session was not inserted");
                        try (ResultSet keys = session.getGeneratedKeys()) {
                            if (!keys.next()) throw new SQLException("Missing generated session ID");
                            sessionId = keys.getLong(1);
                        }
                    }
                    try (PreparedStatement spin = connection.prepareStatement(
                            "INSERT INTO spins (session_id,reward,position) VALUES (?,?,?)")) {
                        for (int i = 0; i < snapshot.size(); i++) {
                            spin.setLong(1, sessionId);
                            spin.setString(2, snapshot.get(i));
                            spin.setInt(3, i + 1);
                            spin.addBatch();
                        }
                        int[] inserted = spin.executeBatch();
                        if (inserted.length != snapshot.size()) throw new SQLException("Incomplete spin batch");
                        for (int count : inserted) {
                            if (count != 1 && count != Statement.SUCCESS_NO_INFO) throw new SQLException("Failed spin batch entry");
                        }
                    }
                    connection.commit();
                    return sessionId;
                } catch (SQLException | RuntimeException exception) {
                    try { connection.rollback(); } catch (SQLException rollback) { exception.addSuppressed(rollback); }
                    throw exception;
                }
            } catch (SQLException exception) { throw new CompletionException(exception); }
        }, executor());
    }
    public CompletableFuture<Long> insertSpinSession(Player player, Case caseImpl, List<Reward> rewards, long date) {
        return insertSpinSession(player.getName(), caseImpl.getKey(), rewards.stream().map(Reward::getKey).toList(), date);
    }
    /** Compatibility entry points still create a complete session and expose its completion. */
    public CompletableFuture<Long> insertSpins(String nickname, String caseName, List<String> rewards, long date) {
        return insertSpinSession(nickname, caseName, rewards, date);
    }
    public CompletableFuture<Long> insertSpins(String nickname, Case caseImpl, List<Reward> rewards, long date) {
        return insertSpinSession(nickname, caseImpl.getKey(), rewards.stream().map(Reward::getKey).toList(), date);
    }
    public CompletableFuture<Long> insertSpins(Player player, Case caseImpl, List<Reward> rewards, long date) {
        return insertSpinSession(player, caseImpl, rewards, date);
    }
    public CompletableFuture<Long> insertSpins(Player player, Case caseImpl, List<Reward> rewards) {
        return insertSpinSession(player, caseImpl, rewards, System.currentTimeMillis());
    }
    public CompletableFuture<Long> insertSpin(String nickname, String caseName, String reward, long date) {
        return insertSpinSession(nickname, caseName, List.of(reward), date);
    }
    public CompletableFuture<Long> insertSpin(String nickname, Case caseImpl, Reward reward, long date) {
        return insertSpin(nickname, caseImpl.getKey(), reward.getKey(), date);
    }
    public CompletableFuture<Long> insertSpin(Player player, Case caseImpl, Reward reward, long date) {
        return insertSpin(player.getName(), caseImpl, reward, date);
    }
    public CompletableFuture<Long> insertSpin(Player player, Case caseImpl, Reward reward) {
        return insertSpin(player, caseImpl, reward, System.currentTimeMillis());
    }
}
