package ru.cwcode.soul_krt.elementcraft.elementgacha.event;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Reward;

import java.util.List;

@Getter
public class CaseOpenEvent extends Event {
    private static final HandlerList handlers = new HandlerList();

    public static HandlerList getHandlerList() {
        return handlers;
    }

    private final Player player;
    private final Case caseImpl;
    private final List<Reward> rewards;

    public CaseOpenEvent(Player player, Case caseImpl, List<Reward> rewards) {
        super(!Bukkit.isPrimaryThread());
        this.player = player;
        this.caseImpl = caseImpl;
        this.rewards = rewards;
    }

    public @NotNull HandlerList getHandlers() {
        return handlers;
    }
}
