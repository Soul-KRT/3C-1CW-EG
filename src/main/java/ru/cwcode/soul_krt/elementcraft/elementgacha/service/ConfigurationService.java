package ru.cwcode.soul_krt.elementcraft.elementgacha.service;

import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram.DecentHologramServiceIntegration;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram.DefaultHologramServiceIntegration;
import ru.cwcode.soul_krt.elementcraft.elementgacha.integration.hologram.HologramService;
import ru.cwcode.tkach.minedi.annotation.Bean;
import ru.cwcode.tkach.minedi.annotation.Service;

@Service
public class ConfigurationService {
    private ConfigurationService() {
    }

    @Bean(condition = "hasPlugin(DecentHolograms)")
    public HologramService getDecentHologramService() {
        return new DecentHologramServiceIntegration();
    }

    @Bean(condition = "!hasPlugin(DecentHolograms)")
    public HologramService getDefaultHologramService() {
        return new DefaultHologramServiceIntegration();
    }
}
