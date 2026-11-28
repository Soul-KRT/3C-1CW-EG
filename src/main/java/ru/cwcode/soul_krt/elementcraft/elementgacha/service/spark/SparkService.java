package ru.cwcode.soul_krt.elementcraft.elementgacha.service.spark;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import ru.cwcode.cwutils.scheduler.annotationRepeatable.Repeat;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;
import ru.cwcode.tkach.minedi.extension.paper.placeholder.Placeholder;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SparkService {
    private SparkSqlService sparkSqlService;
    private SQLService sqlService;

    private volatile Map<String, Integer> sparksCache = new ConcurrentHashMap<>();

    private SparkService() {
    }

    @Repeat(async = true, delay = 20L)
    private void updateCache() {
        if (!sparkSqlService.isConnected()) return;
        sparksCache = new ConcurrentHashMap<>(sparkSqlService.getSparks(Bukkit.getOnlinePlayers()));
    }

    private void updateCachedSparks(String player, int delta) {
        sparksCache.computeIfPresent(player.toLowerCase(), (name, sparks) -> sparks + delta);
    }

    public int getCachedSparks(String player) {
        String key = player.toLowerCase();
        return sparksCache.getOrDefault(key, 0);
    }

    public int getCachedSparks(Player player) {
        return getCachedSparks(player.getName());
    }

    public CompletableFuture<Integer> getSparks(String player) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> sparkSqlService.getSparks(key), sqlService.getExecutor());
    }

    public CompletableFuture<Integer> getSparks(Player player) {
        return getSparks(player.getName());
    }

    public CompletableFuture<Boolean> giveSparks(String player, int amount, String reason) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> {
            boolean isGaven = sparkSqlService.giveSparks(key, amount, reason);
            if (isGaven) updateCachedSparks(player, amount);

            return isGaven;
        }, sqlService.getExecutor());
    }

    public CompletableFuture<Boolean> giveSparks(Player player, int amount, String reason) {
        return giveSparks(player.getName(), amount, reason);
    }

    public CompletableFuture<Boolean> takeSparks(String player, int amount, String reason) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> {
            boolean isTaken = sparkSqlService.takeSparks(key, amount, reason);
            if (isTaken) updateCachedSparks(player, -amount);

            return isTaken;
        }, sqlService.getExecutor());
    }

    public CompletableFuture<Boolean> takeSparks(Player player, int amount, String reason) {
        return takeSparks(player.getName(), amount, reason);
    }

    @Placeholder(name = "sparks")
    private String getSparks(OfflinePlayer offlinePlayer) {
        if (offlinePlayer == null) return "~";

        Player player = offlinePlayer.getPlayer();
        if (player == null) return String.valueOf(0);

        return String.valueOf(getCachedSparks(player));
    }
}
