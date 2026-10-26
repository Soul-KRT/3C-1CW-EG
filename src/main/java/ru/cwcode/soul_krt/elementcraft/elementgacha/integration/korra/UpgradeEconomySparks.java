package ru.cwcode.soul_krt.elementcraft.elementgacha.integration.korra;

import com.projectkorra.projectkorra.upgrade.UpgradeEconomy;
import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.ElementGachaAPI;

import java.util.concurrent.CompletableFuture;

public class UpgradeEconomySparks implements UpgradeEconomy {
    @Override
    public int getCached(Player player) {
        return ElementGachaAPI.getSparkService().getCachedSparks(player);
    }

    @Override
    public CompletableFuture<Integer> get(Player player) {
        return ElementGachaAPI.getSparkService().getSparks(player);
    }

    @Override
    public CompletableFuture<Boolean> take(Player player, int amount, String reason) {
        return ElementGachaAPI.getSparkService().takeSparks(player, amount, reason);
    }
}
