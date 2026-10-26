package ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view;

import lombok.Getter;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.menu.RewardMenuConfig;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardIngredient;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;
import ru.cwcode.tkach.refreshmenu.inventory.view.PagedView;

import java.util.List;

@Getter
public class Rewards10View extends PagedView<RewardIngredient> {
    private static RewardMenuConfig rewardMenuConfig;
    private static SpinService spinService;

    private final List<RewardIngredient> rewards;

    public Rewards10View(List<RewardIngredient> rewards) {
        this.rewards = rewards;

        setShape(rewardMenuConfig.getMenuShape10Reward());
        setDynamicChar('X');
        setDynamic(rewards);
    }
}
