package ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.executor;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Location;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;

import java.util.Collection;

public class CaseLocationListCommand extends AutowiredExecutor {
    private static CaseRepository caseRepository;

    public void onExecute(Case caseImpl) {
        PaperMessage.getInstance("").send(sender());
        PaperMessage.getInstance("").send(sender());
        PaperMessage.getInstance("").send(sender());

        Collection<Location> locations = caseImpl.getLocations();
        if (locations.isEmpty()) {
            PaperMessage.getInstance("§eЯщик §6%s§e пока нигде не установлен".formatted(caseImpl.getKey())).send(sender());
            return;
        }

        PaperMessage.getInstance("§aРасположение ящиков §6%s§a:".formatted(caseImpl.getKey())).send(sender());

        for (final Location location : locations) {
            Component teleportButton = getTeleportButton(location);

            PaperMessage.getInstance("§f- <teleport>")
                        .placeholder("teleport", teleportButton)
                        .send(sender());
        }
        PaperMessage.getInstance("").send(sender());
    }

    private Component getTeleportButton(Location location) {
        return PaperMessage.getInstance("§fworld:§e<world>§f, x:§e<x>§f, y:§e<y>§f, z:§e<z>")
                           .placeholder("world", location.getWorld().getName())
                           .placeholder("x", location.getBlockX())
                           .placeholder("y", location.getBlockY())
                           .placeholder("z", location.getBlockZ())
                           .get()
                           .hoverEvent(
                               HoverEvent.showText(Component.text("§7Нажмите, чтобы телепортироваться"))
                           )
                           .clickEvent(
                               ClickEvent.runCommand(
                                   PaperMessage.getInstance("/elementgacha admin teleport <x> <y> <z> <world>")
                                               .placeholder("world", location.getWorld().getName())
                                               .placeholder("x", location.getBlockX())
                                               .placeholder("y", location.getBlockY() + 1)
                                               .placeholder("z", location.getBlockZ())
                                               .toString()
                               )
                           );
    }
}
