package io.github.neworangecatfish.btcf.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeHooks;

/**
 * BTW bow rules. (read) {@code BowItem}: arrows come from the hotbar only ({@code getFirstArrowStackInHotbar}), pull strength
 * is (s^2 + 2s) / 3 over 20 ticks, arrow speed is pull x 2 (composite bow x 3), the bow has no table enchantability, and
 * Infinity fires without an arrow in the hotbar. The vanilla bow and the composite bow follow these rules; other mods' bows
 * keep vanilla behaviour.
 */
public final class BowRules {
    private BowRules() {}

    public static boolean isBtwBow(Item item) {
        return item == Items.BOW || item instanceof CompositeBowItem;
    }

    public static float velocityMultiplier(BowItem bow) {
        return bow instanceof CompositeBowItem ? 3.0F : 2.0F;
    }

    /** Broadhead arrows only leave a composite bow. */
    public static boolean allowed(BowItem bow, ItemStack stack) {
        if (stack.isEmpty() || !bow.getAllSupportedProjectiles().test(stack)) return false;
        return !(stack.getItem() instanceof ArrowItems.Broadhead) || bow instanceof CompositeBowItem;
    }

    public static ItemStack firstArrowInHotbar(Player player, BowItem bow) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (allowed(bow, s)) return s;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack projectile(Player player, ItemStack weapon) {
        BowItem bow = (BowItem) weapon.getItem();
        ItemStack found = firstArrowInHotbar(player, bow);
        if (found.isEmpty() && player.getAbilities().instabuild) found = new ItemStack(Items.ARROW);
        return ForgeHooks.getProjectile(player, weapon, found);
    }
}
