package ru.cwcode.soul_krt.elementcraft.elementgacha.integration.korra;

import com.projectkorra.projectkorra.BendingPlayer;
import com.projectkorra.projectkorra.Element;
import com.projectkorra.projectkorra.ProjectKorra;
import com.projectkorra.projectkorra.upgrade.data.AbilityData;
import com.projectkorra.projectkorra.upgrade.data.PlayerAbilityUpgrades;
import com.projectkorra.projectkorra.upgrade.data.PlayerSkillData;
import com.projectkorra.projectkorra.upgrade.data.SkillLevelCost;
import com.projectkorra.projectkorra.upgrade.skill.SkillUpgradeService;
import org.bukkit.entity.Player;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.ElementRewardAbilityCanUpgradeEvent;
import ru.cwcode.soul_krt.elementcraft.elementgacha.event.ElementRewardAbilityDroppedEvent;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonCreator;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.locale.Placeholder;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.paper.data.ItemData;

import java.util.List;
import java.util.Map;
import java.util.Set;

import ru.cwcode.soul_krt.elementcraft.elementgacha.data.ElementReward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.RewardIntegration;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import com.projectkorra.projectkorra.upgrade.UpgradeEconomy;

public final class KorraRewardSupport implements RewardIntegration.Support {
    private static final Set<String> defaultElements = Set.of("Water", "Earth", "Fire", "Air");

    @Override
    public void registerEconomy(Plugin plugin) {
        Bukkit.getServicesManager().register(UpgradeEconomy.class, new UpgradeEconomySparks(), plugin, ServicePriority.Normal);
    }

    @Override
    public void give(ElementReward reward, Player player, boolean isRepeat) {
        boolean isAbility = false;
        boolean isCanUpgrade = false;

        if (reward.getRewardedPermission().startsWith("bending.ability.")) {
            isAbility = true;

            String abilityName = reward.getRewardedPermission().substring("bending.ability.".length());

            new ElementRewardAbilityDroppedEvent(player, abilityName, isRepeat).callEvent();

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

            if (player.hasPermission(reward.getRewardedPermission())) {
                if (skillUpgradeService.canUpgradeDuplicatesOnly(player, abilityName)) {
                    isCanUpgrade = true;
                }
            }
        }

        reward.giveConfiguredCommands(player, isRepeat);

        if (isAbility) {
            if (isCanUpgrade) return;

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

            if (player.hasPermission(reward.getRewardedPermission())) {
                String abilityName = reward.getRewardedPermission().substring("bending.ability.".length());
                if (skillUpgradeService.canUpgradeDuplicatesOnly(player,abilityName)) {
                    int levelRaw = skillUpgradeService.getLevelRaw(player, abilityName);
                    new ElementRewardAbilityCanUpgradeEvent(player, abilityName, levelRaw + 1).callEvent();
                }
            }
        }
    }

    @Override
    public boolean canTake(ElementReward reward, Player player) {
        BendingPlayer bendingPlayer = BendingPlayer.getBendingPlayer(player);
        if (bendingPlayer == null) return false;

        for (String elementName : reward.getNeedElements()) {
            Element element = Element.getElement(elementName);
            if (element == null) continue;

            boolean hasPermission = player.hasPermission("bending.%s.bypass".formatted(elementName.toLowerCase()));
            boolean hasElement = bendingPlayer.hasElement(element);

            boolean canTake = defaultElements.contains(elementName) ? hasElement || hasPermission : hasPermission;
            if (!canTake) return false;
        }


        SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

        String permission = reward.getRewardedPermission();
        if (permission.startsWith("bending.ability.") && player.hasPermission(permission)) {
            String abilityName = permission.substring("bending.ability.".length());
            AbilityData abilityData = skillUpgradeService.getSkillData(abilityName).orElse(null);

            if (abilityData != null) {
                PlayerAbilityUpgrades abilityUpgrades = skillUpgradeService.getAbilityUpgrades(player);
                PlayerSkillData playerAbilityData = abilityUpgrades.getAbilityData(abilityName);

                int currentLevel = playerAbilityData.level();
                if (currentLevel >= abilityData.getLevels().maxLevel()) return false;

                int maxDuplicates = 0;
                for (Map.Entry<Integer, SkillLevelCost> entry : abilityData.getLevels().getLevels().entrySet()) {
                    if (entry.getKey() > currentLevel) {
                        maxDuplicates += entry.getValue().duplicates();
                    }
                }

                if (playerAbilityData.duplicates() >= maxDuplicates) return false;
            }
        }

        return reward.canTakeConfigured(player);
    }

    @Override
    public ItemData getViewItem(ElementReward reward, Player player) {
        String permission = reward.getRewardedPermission();

        if (permission.startsWith("bending.ability.")) {
            if (!player.hasPermission(permission)) {
                return reward.getNewViewItem();
            }

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();
            String abilityName = permission.substring("bending.ability.".length());

            if (skillUpgradeService.canUpgradeDuplicatesOnly(player, abilityName)) {
                return reward.getUpgradeAllowedViewItem();
            }
        }

        return reward.getViewItem();
    }

    @Override
    public Placeholders placeholders(ElementReward reward, Player player) {
        String permission = reward.getRewardedPermission();
        int duplicatesRequired = 0;

        if (permission.startsWith("bending.ability.")) {
            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();
            String abilityName = permission.substring("bending.ability.".length());

            if (!player.hasPermission(permission)) {
                duplicatesRequired = skillUpgradeService.getSkillData(abilityName)
                                                        .flatMap(x -> x.getLevels().getLevels().values().stream().findFirst())
                                                        .map(SkillLevelCost::duplicates)
                                                        .orElse(0);
            } else {
                AbilityData abilityData = skillUpgradeService.getSkillData(abilityName).orElse(null);

                if (abilityData != null) {
                    PlayerAbilityUpgrades abilityUpgrades = skillUpgradeService.getAbilityUpgrades(player);
                    PlayerSkillData playerAbilityData = abilityUpgrades.getAbilityData(abilityName);

                    int currentLevel = playerAbilityData.level();
                    if (currentLevel < abilityData.getLevels().maxLevel()) {
                        SkillLevelCost nextLevelCost = abilityData.getLevels().getLevels().get(currentLevel + 1);
                        int currentDuplicates = playerAbilityData.duplicates();

                        duplicatesRequired = Math.max(0, nextLevelCost.duplicates() - currentDuplicates);
                    }
                }
            }
        }

        return Placeholder.add("duplicates", duplicatesRequired);
    }
}
