package ru.cwcode.soul_krt.elementcraft.elementgacha.config.animation;

import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;

@Getter
@Config(path = "config/animation")
public class AnimationConfig extends ReloadableYmlConfig {
    private ItemStack bomb = new ItemStack(Material.TNT, 1);

    @JsonProperty("fly-time")
    private int flyTime = 1500;

    private AnimationConfig() {
    }

    public void setBomb(ItemStack bomb) {
        this.bomb = bomb.clone();
        save(true);
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }
}
