package ru.cwcode.soul_krt.elementcraft.elementgacha.data;

import com.projectkorra.projectkorra.BendingPlayer;
import com.projectkorra.projectkorra.Element;
import com.projectkorra.projectkorra.ProjectKorra;
import com.projectkorra.projectkorra.upgrade.data.AbilityData;
import com.projectkorra.projectkorra.upgrade.data.PlayerAbilityUpgrades;
import com.projectkorra.projectkorra.upgrade.data.PlayerSkillData;
import com.projectkorra.projectkorra.upgrade.data.SkillLevelCost;
import com.projectkorra.projectkorra.upgrade.skill.SkillUpgradeService;
import lombok.Getter;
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

@Getter
public class ElementReward extends Reward {
    private static final Set<String> defaultElements = Set.of(
        "Water",
        "Earth",
        "Fire",
        "Air"
    );

    @JsonProperty("need-elements")
    private final Set<String> needElements;

    @JsonProperty("new-view-item")
    private final ItemData newViewItem;

    @JsonProperty("upgrade-allowed-view-item")
    private final ItemData upgradeAllowedViewItem;


    @JsonCreator
    public ElementReward(
        @JsonProperty("name") String name,
        @JsonProperty("rarity") RewardRarity rarity,
        @JsonProperty("rewarded-permission") String rewardedPermission,
        @JsonProperty("need-elements") Set<String> needElements,
        @JsonProperty("view-item") ItemData viewItem,
        @JsonProperty("new-view-item") ItemData newViewItem,
        @JsonProperty("upgrade-allowed-view-item") ItemData upgradeAllowedViewItem,
        @JsonProperty("repeat-compensation") int repeatCompensation,
        @JsonProperty("give-commands") List<String> giveCommands,
        @JsonProperty("give-commands-on-repeat") List<String> giveCommandsOnRepeat,
        @JsonProperty("allow-duplicates") boolean allowDuplicates
    ) {
        super(name, rarity, rewardedPermission, viewItem, repeatCompensation, giveCommands, giveCommandsOnRepeat, allowDuplicates);
        this.needElements = needElements;
        this.newViewItem = newViewItem;
        this.upgradeAllowedViewItem = upgradeAllowedViewItem;
    }

    @Override
    public void give(Player player, boolean isRepeat) {
        boolean isAbility = false;
        boolean isCanUpgrade = false;

        if (getRewardedPermission().startsWith("bending.ability.")) {
            isAbility = true;

            String abilityName = getRewardedPermission().substring("bending.ability.".length());

            new ElementRewardAbilityDroppedEvent(player, abilityName, isRepeat).callEvent();

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

            if (player.hasPermission(getRewardedPermission())) {
                if (skillUpgradeService.canUpgradeDuplicatesOnly(player, abilityName)) {
                    isCanUpgrade = true;
                }
            }
        }

        super.give(player, isRepeat);

        if (isAbility) {
            if (isCanUpgrade) return;

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

            if (player.hasPermission(getRewardedPermission())) {
                String abilityName = getRewardedPermission().substring("bending.ability.".length());
                if (skillUpgradeService.canUpgradeDuplicatesOnly(player,abilityName)) {
                    int levelRaw = skillUpgradeService.getLevelRaw(player, abilityName);
                    new ElementRewardAbilityCanUpgradeEvent(player, abilityName, levelRaw + 1).callEvent();
                }
            }
        }
    }

    @Override
    public boolean canTake(Player player) {
        BendingPlayer bendingPlayer = BendingPlayer.getBendingPlayer(player);
        if (bendingPlayer == null) return false;

        for (String elementName : needElements) {
            Element element = Element.getElement(elementName);
            if (element == null) continue;

            boolean hasPermission = player.hasPermission("bending.%s.bypass".formatted(elementName.toLowerCase()));
            boolean hasElement = bendingPlayer.hasElement(element);

            boolean canTake = defaultElements.contains(elementName) ? hasElement || hasPermission : hasPermission;
            if (!canTake) return false;
        }


        SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();

        String permission = getRewardedPermission();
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

        return super.canTake(player);
    }

    @Override
    public ItemData getViewItem(Player player) {
        String permission = getRewardedPermission();

        if (permission.startsWith("bending.ability.")) {
            if (!player.hasPermission(permission)) {
                return getNewViewItem();
            }

            SkillUpgradeService skillUpgradeService = ProjectKorra.getSkillUpgradeService();
            String abilityName = permission.substring("bending.ability.".length());

            if (skillUpgradeService.canUpgradeDuplicatesOnly(player, abilityName)) {
                return getUpgradeAllowedViewItem();
            }
        }

        return super.getViewItem(player);
    }

    @Override
    public Placeholders placeholders(Player player) {
        String permission = getRewardedPermission();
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
