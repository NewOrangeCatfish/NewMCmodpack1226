package io.github.neworangecatfish.btcf.endgame.enchant;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Arcane scroll: carries one enchantment in the stack tag {@code BtcfEnchantment} (the mob drop rules write the same
 * tag; a bare name like "smite" means {@code minecraft:smite}). It has no use on its own: the infernal enchanter
 * spends it. Always shows the enchantment glint.
 */
public class ArcaneScrollItem extends Item {
    public static final String TAG = "BtcfEnchantment";

    public ArcaneScrollItem(Properties props) {
        super(props);
    }

    public static ItemStack of(Item scroll, Enchantment e) {
        ItemStack s = new ItemStack(scroll);
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(e);
        s.getOrCreateTag().putString(TAG, id.toString());
        return s;
    }

    @Nullable
    public static Enchantment enchantmentOf(ItemStack stack) {
        if (stack.getTag() == null || !stack.getTag().contains(TAG)) return null;
        String raw = stack.getTag().getString(TAG);
        ResourceLocation id = raw.contains(":") ? new ResourceLocation(raw) : new ResourceLocation("minecraft", raw);
        return ForgeRegistries.ENCHANTMENTS.getValue(id);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Enchantment e = enchantmentOf(stack);
        if (e != null) tooltip.add(Component.translatable(e.getDescriptionId()));
    }
}
