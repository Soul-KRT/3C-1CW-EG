package ru.cwcode.soul_krt.elementcraft.elementgacha.event;

import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class ElementRewardAbilityDroppedEvent extends Event {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final String ability;
    private final boolean isRepeat;

    public ElementRewardAbilityDroppedEvent(Player player, String ability, boolean isRepeat) {
        this.player = player;
        this.ability = ability;
        this.isRepeat = isRepeat;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }

    public @NotNull HandlerList getHandlers() {
        return handlers;
    }
}
