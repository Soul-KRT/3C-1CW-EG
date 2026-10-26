package ru.cwcode.soul_krt.elementcraft.elementgacha.data;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import ru.cwcode.cwutils.collections.CollectionUtils;
import ru.cwcode.cwutils.items.ItemBuilder;
import ru.cwcode.soul_krt.elementcraft.elementgacha.config.Messages;
import ru.cwcode.soul_krt.elementcraft.elementgacha.menu.view.Rewards10View;
import ru.cwcode.tkach.locale.Placeholder;
import ru.cwcode.tkach.locale.Placeholders;
import ru.cwcode.tkach.locale.paper.data.ItemData;
import ru.cwcode.tkach.refreshmenu.MenuContext;
import ru.cwcode.tkach.refreshmenu.inventory.ingredient.Ingredient;

import java.util.List;
import java.util.Objects;

public final class RewardIngredient implements Ingredient {
    private static Messages messages;
    private final Reward reward;
    private final boolean repeat;
    private final ItemData template;

    public RewardIngredient(Player player, Reward reward, boolean repeat) {
        this.reward = reward;
        this.repeat = repeat;
        this.template = reward.getViewItem(player);
    }

    @Override
    public ItemStack getItem(MenuContext context) {
        Placeholders placeholders = reward.placeholders(context.player())
                                          .merge(context.view().getPlaceholders());

        ItemBuilder itemBuilder = (repeat ? reward.getViewItem(context.player()) : template).getItemBuilder(placeholders);

        if (repeat && reward.getRepeatCompensation() != 0) {
            itemBuilder.description(List.copyOf(CollectionUtils.combine(itemBuilder.description(),
                                                                        messages.repeat_compensation.get(Placeholder.add("compensation", reward.getRepeatCompensation())))));
        }

        if (context.view() instanceof Rewards10View view) {
            int amount = view.getRewards().indexOf(this);
            itemBuilder.amount(amount + 1);
        }

        if (reward.getType() != RewardRarity.COMMON) {
            itemBuilder.enchantment(Enchantment.LUCK, 10);
            itemBuilder.flags(ItemFlag.HIDE_ENCHANTS);
        }

        itemBuilder.flags(ItemFlag.HIDE_POTION_EFFECTS);

        return itemBuilder.build();
    }

    public Reward reward() {
        return reward;
    }

    public boolean repeat() {
        return repeat;
    }
}
