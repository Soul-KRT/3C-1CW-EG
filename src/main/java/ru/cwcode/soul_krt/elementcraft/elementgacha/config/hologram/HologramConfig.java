package ru.cwcode.soul_krt.elementcraft.elementgacha.config.hologram;

import lombok.Getter;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;

@Getter
@Config(path = "config/hologram")
public class HologramConfig extends ReloadableYmlConfig {
    @JsonProperty("hologram-offset")
    private double hologramOffset = 1.25;

    @JsonProperty("line-offset")
    private double lineOffset = 0.25;

    private HologramConfig() {
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
