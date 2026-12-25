package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * The weapons Nightmare Mode (1.1.6 by elmi2305, MIT; new code) lets a mob use from further off (nm051) and that a zombie breaks
 * blocks faster with. BTW's steel sword and bone club are btcf items.
 */
public final class HeldWeapons {
    private HeldWeapons() {}

    private static final Set<String> LONG = Set.of("minecraft:stone_sword", "minecraft:iron_sword", "minecraft:golden_sword",
            BtcfInfo.MOD_ID + ":steel_sword", "minecraft:netherite_sword", "minecraft:stone_axe", "minecraft:diamond_axe",
            "minecraft:iron_axe", "minecraft:iron_shovel", "minecraft:stone_shovel", "minecraft:golden_shovel",
            "minecraft:diamond_shovel", BtcfInfo.MOD_ID + ":bone_club", "minecraft:wooden_sword", "minecraft:diamond_sword",
            "minecraft:golden_axe", "minecraft:stone_pickaxe");
    private static final Set<String> LESSER = Set.of(BtcfInfo.MOD_ID + ":bone_club", "minecraft:wooden_sword",
            "minecraft:diamond_sword", "minecraft:golden_axe");

    private static String id(ItemStack stack) {
        ResourceLocation key = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }

    /** True for a weapon a zombie also breaks blocks faster with. */
    public static boolean isFast(ItemStack held) {
        return LONG.contains(id(held));
    }

    /** Squared reach the held weapon gives against a target the mob can see, or 0 when it gives none. */
    public static double reachSq(Mob mob, LivingEntity target) {
        if (!NightmareState.enabled()) {
            return 0.0;
        }
        String held = id(mob.getMainHandItem());
        double reach = MoonSpawnRules.heldReachSq(LONG.contains(held), LESSER.contains(held), mob.isBaby());
        return reach > 0.0 && mob.getSensing().hasLineOfSight(target) ? reach : 0.0;
    }
}
