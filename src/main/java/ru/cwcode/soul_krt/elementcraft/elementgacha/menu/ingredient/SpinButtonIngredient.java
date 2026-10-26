package ru.cwcode.soul_krt.elementcraft.elementgacha.menu.ingredient;

import lombok.NoArgsConstructor;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view.SpinView;
import ru.cwcode.soul_krt.elementcraft.elementgacha.service.spin.SpinService;
import ru.cwcode.tkach.config.relocate.com.fasterxml.jackson.annotation.JsonProperty;
import ru.cwcode.tkach.refreshmenu.MenuContext;
import ru.cwcode.tkach.refreshmenu.inventory.ingredient.ArtIngredient;
import ru.cwcode.tkach.refreshmenu.inventory.ingredient.Ingredient;

@NoArgsConstructor
public final class SpinButtonIngredient implements ArtIngredient, Cloneable {
    private static SpinService spinService;

    @JsonProperty("menu-char")
    private Character menuChar;
    @JsonProperty("max-draws")
    private byte maxDraws;
    private Ingredient item1;
    private Ingredient item10;

    private transient boolean one = true;

    public SpinButtonIngredient(Character menuChar, byte maxDraws, Ingredient item1, Ingredient item10) {
        this.menuChar = menuChar;
        this.maxDraws = maxDraws;
        this.item1 = item1;
        this.item10 = item10;
    }

    @Override
    public SpinButtonIngredient clone() {
        try {
            return (SpinButtonIngredient) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    @Override
    public char getChar() {
        return menuChar;
    }

    @Override
    public byte getMaxDraws() {
        return maxDraws;
    }

    @Override
    public ItemStack getItem(MenuContext context) {
        return (one ? item1 : item10).getItem(context);
    }

    @Override
    public void onClick(MenuContext context, ClickType clickType) {
        switch (clickType) {
            case LEFT -> {
                SpinView view = (SpinView) context.view();
                if (one) {
                    view.onSpin1();
                } else {
                    view.onSpin10();
                }
            }
            case RIGHT -> one = !one;
        }
    }
}

