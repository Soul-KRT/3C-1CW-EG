package ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view;

import lombok.Getter;
import org.bukkit.block.Block;
import ru.cwcode.soul_krt.elementcraft.elementgacha.data.Case;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;
import ru.cwcode.tkach.refreshmenu.inventory.ingredient.ArtIngredient;
import ru.cwcode.tkach.refreshmenu.inventory.view.ArtExtendedView;

@Getter
public class SpinView extends ArtExtendedView<ArtIngredient, ArtIngredient> {
    private static SpinService spinService;

    private final Case caseImpl;
    private final Block caseBlock;

    public SpinView(Case caseImpl, Block caseBlock) {
        this.caseImpl = caseImpl;
        this.caseBlock = caseBlock;

        placeholders.add("spin1price", caseImpl.getSpin1Price());
        placeholders.add("spin10price", caseImpl.getSpin10Price());

        setShape(caseImpl.getSpinShape());
        setArts(caseImpl.getSpinButtonIngredient());
    }

    public void onSpin1() {
        player.closeInventory();
        spinService.spin1(player, caseImpl, caseBlock);
    }

    public void onSpin10() {
        player.closeInventory();
        spinService.spin10(player, caseImpl, caseBlock);
    }

}
