package io.github.neworangecatfish.btcf.placed;

import io.github.neworangecatfish.btcf.item.ArrowItems;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dispenser behaviour of the broadhead and the rotten arrow (BTW BroadheadArrowDispenserBehavior and
 * RottedArrowDispenserBehavior, read: both are plain projectile dispensers). The broadhead arrow can be picked up and hits
 * for 1.5 times the damage; the rotten arrow is slowed like a bow shot (see {@link ArrowItems}) and only a player in creative
 * mode can pick it up.
 */
public final class ArrowDispensers {
    private ArrowDispensers() {}

    public static void register() {
        Item broadhead = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "broadhead_arrow"));
        Item rotten = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "rotten_arrow"));
        if (broadhead != null && broadhead != net.minecraft.world.item.Items.AIR) {
            DispenserBlock.registerBehavior(broadhead, new AbstractProjectileDispenseBehavior() {
                @Override
                protected Projectile getProjectile(Level level, Position pos, ItemStack stack) {
                    return broadheadArrow(level, pos);
                }
            });
        }
        if (rotten != null && rotten != net.minecraft.world.item.Items.AIR) {
            DispenserBlock.registerBehavior(rotten, new AbstractProjectileDispenseBehavior() {
                @Override
                protected Projectile getProjectile(Level level, Position pos, ItemStack stack) {
                    return rottenArrow(level, pos);
                }
            });
        }
    }

    public static Arrow broadheadArrow(Level level, Position pos) {
        Arrow arrow = new Arrow(level, pos.x(), pos.y(), pos.z());
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.setBaseDamage(arrow.getBaseDamage() * ArrowItems.BROADHEAD_DAMAGE);
        arrow.addTag(ArrowItems.BROADHEAD_TAG);
        return arrow;
    }

    public static Arrow rottenArrow(Level level, Position pos) {
        Arrow arrow = new Arrow(level, pos.x(), pos.y(), pos.z());
        arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        arrow.addTag(ArrowItems.ROTTEN_TAG);
        return arrow;
    }
}
