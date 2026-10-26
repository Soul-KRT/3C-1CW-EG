package ru.cwcode.soul_krt.elementcraft.elementgacha.data;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonCreator;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonSubTypes;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonTypeInfo;
import ru.cwcode.tkach.config.repository.RepositoryEntry;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.paper.data.ItemData;
import ru.cwcode.tkach.locale.platform.MiniLocale;

import java.util.List;
import java.util.Objects;

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = Reward.class, name = "Reward"),
    @JsonSubTypes.Type(value = ElementReward.class, name = "ElementReward")
})

@Getter
public class Reward implements RepositoryEntry<String> {
    private final String name;

    private final RewardRarity type;

    @JsonProperty("rewarded-permission")
    private final String rewardedPermission;

    @JsonProperty("view-item")
    private final ItemData viewItem;

    @JsonProperty("repeat-compensation")
    private final int repeatCompensation;

    @JsonProperty("give-commands")
    private final List<String> giveCommands;

    @JsonProperty("give-commands-on-repeat")
    private final List<String> giveCommandsOnRepeat;

    @JsonProperty("allow-duplicates")
    private final boolean allowDuplicates;

    @JsonCreator
    public Reward(
        @JsonProperty("name") String name,
        @JsonProperty("rarity") RewardRarity rarity,
        @JsonProperty("rewarded-permission") String rewardedPermission,
        @JsonProperty("view-item") ItemData viewItem,
        @JsonProperty("repeat-compensation") int repeatCompensation,
        @JsonProperty("give-commands") List<String> giveCommands,
        @JsonProperty("give-commands-on-repeat") List<String> giveCommandsOnRepeat,
        @JsonProperty("allow-duplicates") boolean allowDuplicates
    ) {
        this.name = name;
        this.type = rarity;
        this.rewardedPermission = rewardedPermission;
        this.viewItem = viewItem;
        this.repeatCompensation = repeatCompensation;
        this.giveCommands = giveCommands;
        this.giveCommandsOnRepeat = giveCommandsOnRepeat;
        this.allowDuplicates = allowDuplicates;
    }

    public boolean canTake(Player player) {
        if (rewardedPermission.isEmpty()) return true;
        return allowDuplicates || !player.hasPermission(rewardedPermission);
    }

    public void give(Player player, boolean isRepeat) {
        List<String> commands = isRepeat ? getGiveCommandsOnRepeat() : getGiveCommands();
        commands.forEach(command -> {
            command = command.replaceAll("<player>", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        });
    }

    public Placeholders placeholders(Player player) {
        return MiniLocale.getInstance().emptyPlaceholders();
    }

    @Override
    public String getKey() {
        return getName();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Reward reward)) return false;
        return Objects.equals(name, reward.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    public ItemData getViewItem(Player player) {
        return viewItem;
    }
}
