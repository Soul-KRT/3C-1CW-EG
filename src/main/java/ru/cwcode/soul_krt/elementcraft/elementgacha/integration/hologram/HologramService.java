package ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram;

import org.bukkit.Location;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.hologram.HologramConfig;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;

public interface HologramService {
    void createHologram(Case caseImpl, Location location);

    void showHologram(Case caseImpl, Location location);

    void hideHologram(Case caseImpl, Location location);

    void updateHologram(Case caseImpl, Location location);

    void removeHologram(Case caseImpl, Location location);

    default Location getHologramLocation(HologramConfig config, Location location) {
        return getHologramLocation(config, location, 1);
    }

    default Location getHologramLocation(HologramConfig config, Location location, int linesCount) {
        return location.toCenterLocation().add(
            0,
            config.getHologramOffset() + config.getLineOffset() * (linesCount - 1),
            0
        );
    }

    void updateHolograms();

    default void updateHolograms(Case caseImpl) {
        for (Location location : caseImpl.getLocations()) {
            this.updateHologram(caseImpl, location);
        }
    }
}
