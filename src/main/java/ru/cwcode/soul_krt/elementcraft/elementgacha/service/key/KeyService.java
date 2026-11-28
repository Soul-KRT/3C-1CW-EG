package ru.cwcode.soul_krt.elementcraft.elementgacha.service.key;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import ru.cwcode.cwutils.scheduler.annotationRepeatable.Repeat;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.SQLService;
import ru.cwcode.tkach.minedi.annotation.Service;
import ru.cwcode.tkach.minedi.extension.paper.placeholder.Placeholder;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class KeyService {
    private KeySqlService keySqlService;
    private SQLService sqlService;

    private volatile Map<String, Map<String, Integer>> keysCache = Map.of();

    private KeyService() {
    }

    @Repeat(async = true, delay = 20L)
    private void updateCache() {
        if (!keySqlService.isConnected()) return;
        keysCache = keySqlService.getKeys(Bukkit.getOnlinePlayers());
    }

    public Map<String, Integer> getCachedKeys(String player) {
        String key = player.toLowerCase();
        return keysCache.getOrDefault(key, Collections.emptyMap());
    }

    public Map<String, Integer> getCachedKeys(Player player) {
        return getCachedKeys(player.getName());
    }

    public CompletableFuture<Map<String, Integer>> getKeys(String player) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> keySqlService.getKeys(key), sqlService.getExecutor());
    }

    public CompletableFuture<Map<String, Integer>> getKeys(Player player) {
        return getKeys(player.getName());
    }

    public CompletableFuture<Boolean> giveKeys(String player, String caseName, int amount) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> keySqlService.addKeys(key, caseName, amount), sqlService.getExecutor());
    }

    public CompletableFuture<Boolean> giveKeys(Player player, Case caseImpl, int amount) {
        return giveKeys(player.getName(), caseImpl.getKey(), amount);
    }

    public CompletableFuture<Boolean> takeKeys(String player, String caseName, int amount) {
        String key = player.toLowerCase();
        return CompletableFuture.supplyAsync(() -> keySqlService.takeKeys(key, caseName, amount), sqlService.getExecutor());
    }

    public CompletableFuture<Boolean> takeKeys(Player player, Case caseImpl, int amount) {
        return takeKeys(player.getName(), caseImpl.getKey(), amount);
    }

    @Placeholder(name = "case")
    private String getKeys(OfflinePlayer offlinePlayer, String caseName) {
        if (offlinePlayer == null) return "~";

        Player player = offlinePlayer.getPlayer();
        if (player == null) return String.valueOf(0);

        return String.valueOf(getCachedKeys(player).getOrDefault(caseName, 0));
    }
}
