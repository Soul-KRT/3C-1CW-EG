package ru.cwcode.soul_krt.elementcraft.elementgacha.event;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardRarity;

@Getter
@Setter
public class RarityRandomEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    public static HandlerList getHandlerList() {
        return handlers;
    }

    private final Player player;
    private final Case caseImpl;
    private RewardRarity rewardRarity;

    public RarityRandomEvent(Player player, Case caseImpl, RewardRarity rewardRarity) {
        super(!Bukkit.isPrimaryThread());
        this.player = player;
        this.caseImpl = caseImpl;
        this.rewardRarity = rewardRarity;
    }

    public @NotNull HandlerList getHandlers() {
        return handlers;
    }
}
