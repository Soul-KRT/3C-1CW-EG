package ru.cwcode.soul_krt.elementcraft.elementgacha.command.executor;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import ru.cwcode.commands.paperplatform.executor.Executor;
import ru.cwcode.cwutils.messages.PaperMessage;

public class TeleportCommand extends Executor {
    @Override
    public void executeForPlayer() {
        double x = ((int) argD(0)) + 0.5;
        double y = ((int) argD(1));
        double z = ((int) argD(2)) + 0.5;

        World world = Bukkit.getWorld(argS(3));

        if (world == null) return;

        player().teleport(new Location(world, x, y, z));
    }

    @Override
    public void executeForNonPlayer() {
        PaperMessage.getInstance("§cНельзя вызвать из консоли!").send(sender());
    }
}
