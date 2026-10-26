package ru.cwcode.soul_krt.elementcraft.elementgacha.menu;

import org.bukkit.block.Block;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view.SpinView;
import ru.cwcode.tkach.refreshmenu.inventory.Menu;

public class SpinMenu extends Menu {
    public SpinMenu(Case caseImpl, Block caseBlock) {
        this.setView("default", new SpinView(caseImpl, caseBlock));
    }
}
