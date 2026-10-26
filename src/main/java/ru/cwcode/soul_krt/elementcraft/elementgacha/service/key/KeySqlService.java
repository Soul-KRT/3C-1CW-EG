package ru.cwcode.soul_krt.elementcraft.elementgacha.service.key;

import lombok.extern.java.Log;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

@Log
@Service
public class KeySqlService {
    private SQLService sqlService;

    private KeySqlService() {
    }

    public boolean isConnected() {
        return sqlService.isConnected();
    }

    public int getKeys(String nickname, String caseName) {
        int amount = 0;
        String sql = "SELECT `amount` FROM `keys` WHERE `nickname` = ? AND `case_name` = ?;";
        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nickname);
            statement.setString(2, caseName);
            ResultSet keysEntries = statement.executeQuery();

            if (keysEntries.next()) {
                amount = keysEntries.getInt("amount");
            }
        } catch (Exception e) {
            Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о ключах игрока §4" + nickname);
            Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
            Bukkit.getConsoleSender().sendMessage(e.getMessage());
        }

        return amount;
    }

    public Map<String, Integer> getKeys(String nickname) {
        Map<String, Integer> keys = new HashMap<>();
        String sql = "SELECT * FROM `keys` WHERE `nickname` = ?;";
        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, nickname);

            ResultSet keysEntries = statement.executeQuery();

            while (keysEntries.next()) {
                String caseName = keysEntries.getString("case_name");
                int amount = keysEntries.getInt("amount");

                keys.put(caseName, amount);
            }
        } catch (Exception e) {
            Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о ключах игрока §4" + nickname);
            Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
            Bukkit.getConsoleSender().sendMessage(e.getMessage());
        }

        return keys;
    }

    public Map<String, Map<String, Integer>> getKeys(Collection<? extends Player> players) {
        Map<String, Map<String, Integer>> keys = new HashMap<>();

        List<String> playerNames = players.stream()
                                          .filter(Objects::nonNull)
                                          .map(Player::getName)
                                          .map(String::toLowerCase)
                                          .toList();

        if (playerNames.isEmpty()) return keys;

        String placeholders = "?" + ",?".repeat(playerNames.size() - 1);
        String sql = "SELECT `nickname`, `case_name`, `amount` FROM `keys` WHERE `nickname` IN (%s)".formatted(placeholders);

        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            int index = 1;

            for (String playerName : playerNames) {
                statement.setString(index++, playerName);
            }

            ResultSet keysEntries = statement.executeQuery();

            while (keysEntries.next()) {
                String playerName = keysEntries.getString("nickname").toLowerCase();
                String caseName = keysEntries.getString("case_name");
                int amount = keysEntries.getInt("amount");

                keys.computeIfAbsent(playerName, k -> new HashMap<>()).put(caseName, amount);
            }
        } catch (Exception e) {
            log.severe("Не удалось получить данные о ключах игроков");
            log.severe("----------------------------------------------------------------");
            log.severe(e.getMessage());
        }

        return keys;
    }

    public boolean addKeys(String nickname, String caseName, final int amount) {
        if (amount <= 0) return true;

        String sql = "INSERT INTO `keys` (`nickname`, `case_name`, `amount`) VALUES (?,?,?) ON DUPLICATE KEY UPDATE `amount` = `amount` + ?;";
        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nickname);
            statement.setString(2, caseName);
            statement.setInt(3, amount);
            statement.setInt(4, amount);
            statement.executeUpdate();

            return true;
        } catch (Exception e) {
            Bukkit.getConsoleSender().sendMessage("§cНе удалось обновить данные о ключах игрока §4" + nickname);
            Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
            Bukkit.getConsoleSender().sendMessage(e.getMessage());
        }

        return false;
    }

    public boolean takeKeys(String nickname, String caseName, final int amount) {
        if (amount <= 0) return true;

        String sql = "UPDATE `keys` SET amount = amount - ? WHERE `nickname` = ? AND `case_name` = ? AND `amount` >= ?;";
        try (Connection connection = sqlService.getDataSource().getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, amount);
            statement.setString(2, nickname);
            statement.setString(3, caseName);
            statement.setInt(4, amount);

            return statement.executeUpdate() != 0;
        } catch (Exception e) {
            Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о ключах игрока §4" + nickname);
            Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
            Bukkit.getConsoleSender().sendMessage(e.getMessage());
        }

        return false;
    }
}
