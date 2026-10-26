package ru.cwcode.soul_krt.elementcraft.elementgacha.event;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class RewardRandomEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    public static HandlerList getHandlerList() {
        return handlers;
    }

    private final Player player;
    private final Case caseImpl;
    private final Map<RewardRarity, List<Reward>> availableRewards;
    private Reward reward;

    public RewardRandomEvent(Player player, Case caseImpl, Map<RewardRarity, List<Reward>> availableRewards, Reward reward) {
        super(!Bukkit.isPrimaryThread());
        this.player = player;
        this.caseImpl = caseImpl;
        this.availableRewards = availableRewards;
        this.reward = reward;
    }

    public @NotNull HandlerList getHandlers() {
        return handlers;
    }
}
