package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin;

import lombok.extern.java.Log;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.SpinHistory;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Log
@Service
public class SpinSqlService {
    private SQLService sqlService;

    private SpinSqlService() {
    }

    public boolean isConnected() {
        return sqlService.isConnected();
    }

    public CompletableFuture<Boolean> hasReward(String nickname, String caseImpl, String reward) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM `spins` WHERE `nickname` = ? AND `case_name` = ? AND `reward` = ? LIMIT 1;";
            try (Connection connection = sqlService.getDataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, nickname.toLowerCase());
                statement.setString(2, caseImpl);
                statement.setString(3, reward);

                ResultSet keysEntries = statement.executeQuery();

                return keysEntries.next();
            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о наличии награды игрока §4" + nickname);
                Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
                Bukkit.getConsoleSender().sendMessage(e.getMessage());
            }

            return false;
        });
    }

    public CompletableFuture<Boolean> hasReward(String nickname, Case caseImpl, Reward reward) {
        return hasReward(nickname, caseImpl.getKey(), reward.getKey());
    }

    public CompletableFuture<Boolean> hasReward(Player player, Case caseImpl, Reward reward) {
        return hasReward(player.getName(), caseImpl, reward);
    }

    public CompletableFuture<List<String>> getSpins(String nickname, String caseImpl) {
        return CompletableFuture.supplyAsync(() -> {
            List<String> spins = new ArrayList<>();

            String sql = "SELECT * FROM `spins` WHERE `nickname` = ? AND `case_name` = ? ORDER BY `id` DESC;";
            try (Connection connection = sqlService.getDataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, nickname.toLowerCase());
                statement.setString(2, caseImpl);

                ResultSet spinsSet = statement.executeQuery();

                while (spinsSet.next()) {
                    String reward = spinsSet.getString("reward");
                    spins.add(reward);
                }
            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о крутках игрока §4" + nickname);
                Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
                Bukkit.getConsoleSender().sendMessage(e.getMessage());
            }

            return spins;
        });
    }

    public CompletableFuture<Map<String, List<SpinHistory>>> getSpinsByCases(String nickname) {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, List<SpinHistory>> result = new LinkedHashMap<>();

            String sql = "SELECT `case_name`, `reward`, `date` " +
                         "FROM `spins` " +
                         "WHERE `nickname` = ? " +
                         "ORDER BY `id` DESC;";

            try (Connection connection = sqlService.getDataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, nickname.toLowerCase());

                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        String caseName = rs.getString("case_name");
                        String reward = rs.getString("reward");
                        long date = rs.getLong("date");

                        SpinHistory spinHistory = new SpinHistory(caseName, reward, date);
                        result.computeIfAbsent(caseName, k -> new ArrayList<>()).add(spinHistory);
                    }
                }

            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§cНе удалось получить данные о крутках игрока §4" + nickname);
                Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
                Bukkit.getConsoleSender().sendMessage(String.valueOf(e.getMessage()));
            }

            return result;
        });
    }


    public CompletableFuture<List<String>> getSpins(Player player, Case caseImpl) {
        return getSpins(player.getName(), caseImpl.getKey());
    }

    public void insertSpins(String nickname, String caseImpl, List<String> rewards, long date) {
        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO `spins` (`nickname`, `case_name`, `reward`, `date`) VALUES (?,?,?,?);";
            try (Connection connection = sqlService.getDataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                for (String reward : rewards) {
                    statement.setString(1, nickname.toLowerCase());
                    statement.setString(2, caseImpl);
                    statement.setString(3, reward);
                    statement.setLong(4, date);
                    statement.addBatch();
                }

                statement.executeBatch();
            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§cНе удалось занести данные о крутках игрока §4" + nickname);
                Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
                Bukkit.getConsoleSender().sendMessage(e.getMessage());
            }
        });
    }

    public void insertSpins(String nickname, Case caseImpl, List<Reward> rewards, long date) {
        insertSpins(nickname, caseImpl.getKey(), rewards.stream().map(Reward::getKey).toList(), date);
    }

    public void insertSpins(Player player, Case caseImpl, List<Reward> rewards, long date) {
        insertSpins(player.getName(), caseImpl, rewards, date);
    }

    public void insertSpins(Player player, Case caseImpl, List<Reward> rewards) {
        insertSpins(player, caseImpl, rewards, System.currentTimeMillis());
    }

    public void insertSpin(String nickname, String caseImpl, String reward, long date) {
        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO `spins` (`nickname`, `case_name`, `reward`, `date`) VALUES (?,?,?,?);";
            try (Connection connection = sqlService.getDataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, nickname.toLowerCase());
                statement.setString(2, caseImpl);
                statement.setString(3, reward);
                statement.setLong(4, date);

                statement.executeUpdate();
            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§cНе удалось занести данные о крутке игрока §4" + nickname);
                Bukkit.getConsoleSender().sendMessage("§c----------------------------------------------------------------");
                Bukkit.getConsoleSender().sendMessage(e.getMessage());
            }
        });
    }

    public void insertSpin(String nickname, Case caseImpl, Reward reward, long date) {
        insertSpin(nickname, caseImpl.getKey(), reward.getKey(), date);
    }

    public void insertSpin(Player player, Case caseImpl, Reward reward, long date) {
        insertSpin(player.getName(), caseImpl, reward, date);
    }

    public void insertSpin(Player player, Case caseImpl, Reward reward) {
        insertSpin(player, caseImpl, reward, System.currentTimeMillis());
    }
}
