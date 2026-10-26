package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark;

import lombok.extern.java.Log;
import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

@Log
@Service
public class SparkSqlService {
    private SQLService sqlService;

    private SparkSqlService() {
    }

    public boolean isConnected() {
        return sqlService.isConnected();
    }

    public int getSparks(String player) {
        int amount = 0;

        String sql = "SELECT `amount` FROM `sparks` WHERE `player` = ? LIMIT 1;";
        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, player);
            ResultSet sparksEntries = statement.executeQuery();

            if (sparksEntries.next()) {
                amount = sparksEntries.getInt("amount");
            }
        } catch (Exception e) {
            log.severe("Не удалось получить данные об искрах игрока " + player);
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return amount;
    }

    public Map<String, Integer> getSparks(Collection<? extends Player> players) {
        Map<String, Integer> sparks = new HashMap<>();

        List<String> playerNames = players.stream()
                                          .filter(Objects::nonNull)
                                          .map(Player::getName)
                                          .map(String::toLowerCase)
                                          .toList();

        if (playerNames.isEmpty()) return sparks;

        String placeholders = "?" + ",?".repeat(playerNames.size() - 1);
        String sql = "SELECT `player`, `amount` FROM `sparks` WHERE `player` IN (%s)".formatted(placeholders);

        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            int index = 1;
            for (String playerName : playerNames) {
                statement.setString(index++, playerName);
            }

            ResultSet sparksEntries = statement.executeQuery();

            while (sparksEntries.next()) {
                String playerName = sparksEntries.getString("player").toLowerCase();
                int amount = sparksEntries.getInt("amount");
                sparks.put(playerName, amount);
            }
        } catch (Exception e) {
            log.severe("Не удалось получить данные об искрах игроков");
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return sparks;
    }

    public boolean giveSparks(String player, int amount, String reason) {
        if (amount <= 0) return true;

        String sql = "INSERT INTO `sparks` (`player`, `amount`) VALUES (?,?) ON DUPLICATE KEY UPDATE `amount` = `amount` + ?;";
        try (Connection connection = sqlService.getDataSource().getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, player);
                statement.setInt(2, amount);
                statement.setInt(3, amount);

                boolean isUpdated = statement.executeUpdate() != 0;
                if (isUpdated) saveToHistory(connection, player, amount, "GIVE", reason);

                connection.commit();
                return isUpdated;
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            log.severe("Не удалось выдать искры игроку " + player);
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return false;
    }

    public boolean takeSparks(String player, int amount, String reason) {
        if (amount <= 0) return true;

        String sql = "UPDATE `sparks` SET amount = amount - ? WHERE `player` = ? AND `amount` >= ? LIMIT 1;";
        try (Connection connection = sqlService.getDataSource().getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, amount);
                statement.setString(2, player);
                statement.setInt(3, amount);

                boolean isUpdated = statement.executeUpdate() != 0;
                if (isUpdated) saveToHistory(connection, player, amount, "TAKE", reason);

                connection.commit();
                return isUpdated;
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(true);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            log.severe("Не удалось списать искры у игрока " + player);
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return false;
    }

    private void saveToHistory(Connection connection, String player, int amount, String operation, String reason) throws Exception {
        String sql = "INSERT INTO `sparks_history` (`player`, `amount`, `operation`, `reason`, `date`) VALUES (?,?,?,?,?)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            final long date = System.currentTimeMillis();

            statement.setString(1, player);
            statement.setInt(2, amount);
            statement.setString(3, operation);
            statement.setString(4, reason);
            statement.setLong(5, date);

            statement.executeUpdate();
        }
    }
}
