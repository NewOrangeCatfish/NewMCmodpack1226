package io.github.neworangecatfish.btcf.endgame.enchant;

import io.github.neworangecatfish.btcf.item.BattleAxeItem;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Which enchantments the infernal enchanter puts on which item, after BTW CE (InfernalEnchanterContainer and the
 * items' isEnchantmentApplicable). It is more generous than a modern anvil: of BTW's own enchantments only Silk Touch
 * and Fortune shut each other out (Nightmare Mode adds the four protections). Enchantments BTW never had keep the
 * game's own compatibility rule.
 */
public final class InfernalFits {
    private InfernalFits() {}

    private static final Set<String> BTW_HAD = Set.of("protection", "fire_protection", "feather_falling", "blast_protection",
            "projectile_protection", "respiration", "aqua_affinity", "thorns", "sharpness", "smite", "bane_of_arthropods",
            "knockback", "fire_aspect", "looting", "efficiency", "silk_touch", "unbreaking", "fortune", "power", "punch",
            "flame", "infinity");

    public static boolean applies(Enchantment e, ItemStack item) {
        if (item.getItem() instanceof ShearsItem && (e == Enchantments.SILK_TOUCH || e == Enchantments.BLOCK_FORTUNE
                || e == Enchantments.MOB_LOOTING || e.category == EnchantmentCategory.DIGGER)) {
            return true;
        }
        // BTW: only the battle axe of the axes takes a weapon's enchantments
        if (item.getItem() instanceof AxeItem && !(item.getItem() instanceof BattleAxeItem) && e.category == EnchantmentCategory.WEAPON) {
            return false;
        }
        return e.canEnchant(item);
    }

    /** True when an item that has {@code other} cannot take {@code e}. */
    public static boolean conflicts(Enchantment e, Enchantment other, boolean nightmare) {
        if (e == other) return true;
        if (e == Enchantments.SILK_TOUCH && other == Enchantments.BLOCK_FORTUNE
                || e == Enchantments.BLOCK_FORTUNE && other == Enchantments.SILK_TOUCH) {
            return true;
        }
        if (btwHad(e) && btwHad(other)) return nightmare && isProtection(e) && isProtection(other);
        return !e.isCompatibleWith(other);
    }

    private static boolean btwHad(Enchantment e) {
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(e);
        return id != null && id.getNamespace().equals("minecraft") && BTW_HAD.contains(id.getPath());
    }

    private static boolean isProtection(Enchantment e) {
        return e instanceof ProtectionEnchantment p && p.type != ProtectionEnchantment.Type.FALL;
    }
}
