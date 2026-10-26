package ru.cwcode.soul_krt.elementcraft.elementgacha.config.ftue;

import ru.cwcode.soul_krt.elementcraft.elementgacha.service.FTUEService;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Config(path = "config/ftue")
public class FTUEConfig extends ReloadableYmlConfig {
    @JsonProperty("guarants")
    private Map<FTUEService.GuarantMode, Boolean> guarants = new LinkedHashMap<>() {{
        Arrays.stream(FTUEService.GuarantMode.values())
              .filter(mode -> mode != FTUEService.GuarantMode.NOTHING)
              .forEach(mode -> put(mode, true));
    }};

    private FTUEConfig() {
    }

    public boolean isEnabled(FTUEService.GuarantMode mode) {
        return guarants.getOrDefault(mode, false);
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
