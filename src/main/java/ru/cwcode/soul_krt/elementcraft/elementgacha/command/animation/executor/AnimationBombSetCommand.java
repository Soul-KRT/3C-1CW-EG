package ru.cwcode.soul_krt.elementcraft.elementgacha.command.animation.executor;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.animation.AnimationConfig;

public class AnimationBombSetCommand extends AutowiredExecutor {
    private static AnimationConfig animationConfig;

    public void onExecute() {
        if (!(sender() instanceof Player player)) return;

        ItemStack bomb = player.getInventory().getItemInMainHand();
        animationConfig.setBomb(bomb);

        PaperMessage.getInstance("§aПредмет успешно установлен в качестве бомбы").send(player);
    }
}
