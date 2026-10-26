package ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram;

import eu.decentsoftware.holograms.api.DHAPI;
import eu.decentsoftware.holograms.api.holograms.Hologram;
import org.bukkit.Location;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.hologram.HologramConfig;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.repository.CaseRepository;
import ru.cwcode.tkach.minedi.annotation.EventListener;
import ru.cwcode.tkach.minedi.extension.paper.event.PluginEnableEvent;

import java.util.List;

public class DecentHologramServiceIntegration implements HologramService {
    private HologramConfig hologramConfig;
    private CaseRepository caseRepository;

    @EventListener
    private void onEnable(PluginEnableEvent event) {
        updateHolograms();
    }

    @Override
    public void createHologram(Case caseImpl, Location location) {
        List<String> lines = caseImpl.getHologramLines();

        Hologram hologram = DHAPI.createHologram(
            getHologramKey(location),
            getHologramLocation(hologramConfig, location, lines.size()),
            false,
            lines
        );

        hologram.enable();
    }

    @Override
    public void showHologram(Case caseImpl, Location location) {
        Hologram hologram = DHAPI.getHologram(getHologramKey(location));
        if (hologram == null || hologram.isEnabled()) return;

        updateHologram(caseImpl, location);
    }

    @Override
    public void hideHologram(Case caseImpl, Location location) {
        Hologram hologram = DHAPI.getHologram(getHologramKey(location));
        if (hologram == null || hologram.isDisabled()) return;

        hologram.disable();
    }

    @Override
    public void updateHologram(Case caseImpl, Location location) {
        Hologram hologram = DHAPI.getHologram(getHologramKey(location));
        if (hologram == null) {
            createHologram(caseImpl, location);
            return;
        }

        List<String> lines = caseImpl.getHologramLines();
        DHAPI.setHologramLines(hologram, lines);
        DHAPI.moveHologram(hologram, getHologramLocation(hologramConfig, location, lines.size()));

        if (!hologram.isEnabled()) hologram.enable();
    }

    @Override
    public void removeHologram(Case caseImpl, Location location) {
        DHAPI.removeHologram(getHologramKey(location));
    }

    @Override
    public void updateHolograms() {
        caseRepository.copyOf().forEach(this::updateHolograms);
    }

    private String getHologramKey(Location location) {
        location = location.toBlockLocation();
        return "case_"
               + location.getWorld().getName().toLowerCase() + "_"
               + location.getBlockX() + "_"
               + location.getBlockY() + "_"
               + location.getBlockZ();
    }
}
