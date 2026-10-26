package ru.cwcode.soul_krt.elementcraft.elementgacha.data;

import lombok.Getter;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.RewardIntegration;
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
    public boolean canTake(Player player) {
        return RewardIntegration.isAvailable() && RewardIntegration.get().canTake(this, player);
    }

    @Override
    public void give(Player player, boolean isRepeat) {
        RewardIntegration.get().give(this, player, isRepeat);
    }

    @Override
    public ItemData getViewItem(Player player) {
        return RewardIntegration.isAvailable() ? RewardIntegration.get().getViewItem(this, player) : super.getViewItem(player);
    }

    @Override
    public Placeholders placeholders(Player player) {
        return RewardIntegration.isAvailable() ? RewardIntegration.get().placeholders(this, player) : super.placeholders(player);
    }

    public void giveConfiguredCommands(Player player, boolean repeat) { super.give(player, repeat); }
    public boolean canTakeConfigured(Player player) { return super.canTake(player); }
}
