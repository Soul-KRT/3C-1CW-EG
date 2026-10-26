package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import ru.cwcode.cwutils.messages.PaperMessage;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram.HologramService;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.SpinMenu;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;
import ru.cwcode.tkach.minedi.annotation.Service;
import ru.cwcode.tkach.refreshmenu.MenuManager;

@Service
public class CaseService implements Listener {
    private CaseRepository caseRepository;
    private HologramService hologramService;
    private MenuManager menuManager;

    private CaseService() {
    }

    @EventHandler(priority = EventPriority.LOWEST)
    void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().equals(Action.RIGHT_CLICK_BLOCK)) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        Case caseImpl = caseRepository.findCase(block.getLocation()).orElse(null);
        if (caseImpl == null) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        if (caseImpl.isLocked(player)) return;

        menuManager.open(new SpinMenu(caseImpl, block), player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    void onBlockBreak(BlockBreakEvent event) {
        Location location = event.getBlock().getLocation();
        Case caseImpl = caseRepository.findCase(location).orElse(null);

        if (caseImpl == null) return;

        Player player = event.getPlayer();

        if (!player.hasPermission("elementgacha.admin")) {
            event.setCancelled(true);
            return;
        }

        caseImpl.removeLocation(location);
        caseRepository.save(true);

        hologramService.removeHologram(caseImpl, location);

        PaperMessage.getInstance("§aЯщик §6" + caseImpl.getName() + "§a успешно убран").send(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> caseRepository.isCase(block.getLocation()));
    }
}
