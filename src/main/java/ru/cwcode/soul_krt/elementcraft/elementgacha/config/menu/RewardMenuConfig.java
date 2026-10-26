package ru.cwcode.soul_krt.elementcraft.elementgacha.config.menu;

import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryType;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.ingredient.SpinButtonIngredient;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.locale.Message;
import ru.cwcode.tkach.locale.MessageArr;
import ru.cwcode.tkach.locale.paper.data.ItemData;
import ru.cwcode.tkach.minedi.common.cwcode.config.Config;
import ru.cwcode.tkach.minedi.common.cwcode.config.ReloadableYmlConfig;
import ru.cwcode.tkach.refreshmenu.inventory.shape.InventoryShape;

@Getter
@Config(path = "config/menu/reward")
public class RewardMenuConfig extends ReloadableYmlConfig {
    @JsonProperty("menu-shape-1-reward")
    private InventoryShape menuShape1Reward = getDefaultShape1();

    @JsonProperty("menu-shape-10-reward")
    private InventoryShape menuShape10Reward = getDefaultShape10();


    private RewardMenuConfig() {
    }

    public InventoryShape getMenuShape1Reward() {
        return menuShape1Reward.clone();
    }

    public InventoryShape getMenuShape10Reward() {
        return menuShape10Reward.clone();
    }

    @Override
    public boolean saveAllEnabled() {
        return false;
    }

    public static InventoryShape getDefaultShape1() {
        return InventoryShape.builder()
                             .name("<green>Результат крутки")
                             .type(InventoryType.DISPENSER)
                             .shape(
                                 "...",
                                 ".I.",
                                 "..."
                             )
                             .build();
    }

    public static InventoryShape getDefaultShape10() {
        return InventoryShape.builder()
                             .name("<green>Результаты круток")
                             .chest(36)
                             .shape(
                                 "#########",
                                 "##XXXXX##",
                                 "##XXXXX##",
                                 "#########"
                             )
                             .build();
    }
}
