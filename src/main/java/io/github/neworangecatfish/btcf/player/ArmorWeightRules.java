package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.core.hunger.ArmorWeight;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Worn armor weight for a player (used by the exhaustion mixin and the tooltip). */
public final class ArmorWeightRules {
    private ArmorWeightRules() {}

    public static int weightOf(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) return 0;
        if ("btcf".equals(key.getNamespace())) return ArmorWeight.weightOf(key.getPath());
        return "minecraft".equals(key.getNamespace()) ? ArmorWeight.vanillaWeightOf(key.getPath()) : 0;
    }

    public static int totalWeight(Player p) {
        int total = 0;
        for (EquipmentSlot s : EquipmentSlot.values()) {
            if (s.getType() == EquipmentSlot.Type.ARMOR) total += weightOf(p.getItemBySlot(s));
        }
        return total;
    }

    /** BTW: every exhaustion call is multiplied by the hunger cost attribute (1.0 plus each worn piece's modifier). */
    public static float exhaustionMultiplier(Player p) {
        double m = 1.0;
        for (EquipmentSlot s : EquipmentSlot.values()) {
            if (s.getType() == EquipmentSlot.Type.ARMOR) {
                int w = weightOf(p.getItemBySlot(s));
                if (w > 0) m += ArmorWeight.hungerCostModifier(w);
            }
        }
        return (float) m;
    }
}
