package ru.cwcode.soul_krt.elementcraft.elementgacha.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.ElementReward;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.paper.data.ItemData;

public final class RewardIntegration {
    private static Support support;
    private RewardIntegration() {}

    public static void initialize(Plugin plugin) {
        support = null;
        if (!Bukkit.getPluginManager().isPluginEnabled("ProjectKorra")) return;
        try {
            Class.forName("com.projectkorra.projectkorra.upgrade.UpgradeEconomy", false, plugin.getClass().getClassLoader());
            Class.forName("com.projectkorra.projectkorra.ProjectKorra", false, plugin.getClass().getClassLoader())
                .getMethod("getSkillUpgradeService");
            support = (Support) Class.forName(
                "ru.cwcode.soul_krt.elementcraft.elementgacha.integration.korra.KorraRewardSupport",
                true, plugin.getClass().getClassLoader()).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException | LinkageError error) {
            plugin.getLogger().warning("ProjectKorra integration is unavailable; ordinary rewards remain enabled: " + error);
        }
    }

    public static boolean isAvailable() { return support != null; }
    public static Support get() {
        if (support == null) throw new IllegalStateException("ElementReward requires the compatible ProjectKorra integration");
        return support;
    }
    public static void registerEconomy(Plugin plugin) {
        if (support == null) return;
        try { support.registerEconomy(plugin); }
        catch (RuntimeException | LinkageError error) {
            support = null;
            plugin.getLogger().warning("ProjectKorra economy integration was disabled: " + error);
        }
    }
    public static void clear() { support = null; }

    public interface Support {
        void registerEconomy(Plugin plugin);
        void give(ElementReward reward, Player player, boolean repeat);
        boolean canTake(ElementReward reward, Player player);
        ItemData getViewItem(ElementReward reward, Player player);
        Placeholders placeholders(ElementReward reward, Player player);
    }
}
