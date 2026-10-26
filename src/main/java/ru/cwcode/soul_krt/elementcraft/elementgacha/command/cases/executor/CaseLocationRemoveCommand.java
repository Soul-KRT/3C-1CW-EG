package ru.cwcode.soul_krt.elementcraft.elementgacha.command.cases.executor;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Chest;
import org.bukkit.block.data.type.EnderChest;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import ru.cwcode.commands.paperplatform.executor.AutowiredExecutor;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram.HologramService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;

public class CaseLocationRemoveCommand extends AutowiredExecutor {
    private static HologramService hologramService;
    private static CaseRepository caseRepository;

    public void onExecute() {
        if (!(sender() instanceof Player player)) return;

        Block block = player.getTargetBlock(10);
        if (!isChest(block)) {
            PaperMessage.getInstance("§cВы не смотрите на сундук")
                        .send(player);
            return;
        }

        Location location = block.getLocation();

        Case caseImpl = caseRepository.findCase(location).orElse(null);
        if (caseImpl == null) {
            PaperMessage.getInstance("§cЭтот сундук не является ящиком")
                        .send(player);
            return;
        }

        caseImpl.removeLocation(location);
        caseRepository.save(true);

        hologramService.removeHologram(caseImpl, location);

        PaperMessage.getInstance("§aЯщик §6%s§a успешно убран".formatted(caseImpl.getKey())).send(player);
    }

    private boolean isChest(@Nullable Block block) {
        return block != null && (block.getBlockData() instanceof Chest || block.getBlockData() instanceof EnderChest);
    }
}
