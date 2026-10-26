package ru.cwcode.soul_krt.elementcraft.elementgacha.menu;

import ru.cwcode.soul_krt.elementcraft.elementgacha.data.RewardIngredient;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view.Rewards10View;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view.Rewards1View;
import ru.cwcode.tkach.refreshmenu.inventory.Menu;
import ru.cwcode.tkach.refreshmenu.inventory.view.View;

import java.util.List;

public class RewardsMenu extends Menu {
    public RewardsMenu(List<RewardIngredient> rewards) {
        View view = rewards.size() == 1 ? new Rewards1View(rewards) : new Rewards10View(rewards);
        this.setView("default", view);
    }
}
