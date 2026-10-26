package ru.cwcode.soul_krt.elementcraft.elementgacha.event;

import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

@Getter
public class ElementRewardAbilityCanUpgradeEvent extends Event {
  private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final String ability;
    private final int level;

    public ElementRewardAbilityCanUpgradeEvent(Player player, String ability, int level) {
        this.player = player;
        this.ability = ability;
        this.level = level;
    }

    public static HandlerList getHandlerList() {
      return handlers;
    }

    public @NotNull HandlerList getHandlers() {
      return handlers;
    }
}
