package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Two of BTW's own item entity classes, as rules on vanilla item entities (called from {@code ItemEntityMixin}). (read)
 * FloatingItemEntity (dynamite fishing): an item marked floating hovers at the water surface and is pushed out of lava.
 * BloodWoodSaplingItemEntity: a blood wood sapling item never burns, and plants itself where it lands on soul sand or a
 * soul sand planter with room above.
 */
public final class SpecialItemEntities {
    private SpecialItemEntities() {}

    public static final String FLOATING_TAG = "btcf_floating";
    private static final int DEPTH_CHECKS = 5;

    public static void markFloating(ItemEntity e) {
        e.getPersistentData().putBoolean(FLOATING_TAG, true);
    }

    public static boolean isFloating(ItemEntity e) {
        return e.getPersistentData().getBoolean(FLOATING_TAG);
    }

    private static volatile net.minecraft.world.item.Item saplingItem;

    /** The registry lookup by name used to run for every grounded item entity on every tick; it is looked up once. */
    private static net.minecraft.world.item.Item saplingItem() {
        net.minecraft.world.item.Item i = saplingItem;
        if (i == null) saplingItem = i = BtcfBlocks.get("blood_wood_sapling").asItem();
        return i;
    }

    public static boolean isBloodWoodSapling(ItemEntity e) {
        return e.getItem().getItem() == saplingItem();
    }

    /** Runs at the end of each server tick of an item entity. */
    public static void afterTick(ItemEntity e) {
        if (isFloating(e)) floatTick(e);
        ItemBuoyancy.afterTick(e);
        if (e.onGround() && isBloodWoodSapling(e)) tryPlant(e);
    }

    /** BTW FloatingItemEntity.tick: upward push by the submerged share of the item, a fizz and a hop out of lava. */
    static void floatTick(ItemEntity e) {
        Level level = e.level();
        Vec3 v = e.getDeltaMovement();
        if (level.getFluidState(e.blockPosition()).is(FluidTags.LAVA)) {
            var r = level.getRandom();
            e.setDeltaMovement((r.nextFloat() - r.nextFloat()) * 0.2, 0.2, (r.nextFloat() - r.nextFloat()) * 0.2);
            e.playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.4F, 2.0F + r.nextFloat() * 0.4F);
            return;
        }
        double depth = submergedShare(e);
        double vy = v.y;
        if (depth < 1.0) {
            vy += 0.04 * (depth * 2.0 - 1.0);
        } else {
            if (vy < 0.0) vy /= 2.0;
            vy += 0.007;
        }
        e.setDeltaMovement(v.x, vy, v.z);
    }

    /**
     * BTW's depth check: five boxes of the item's height, the first starting 0.1 above its feet and each one stacked on the
     * one before (so the five reach about five heights up); the share of boxes that touch water. (read)
     */
    static double submergedShare(ItemEntity e) {
        double depth = 0.0;
        double h = e.getBoundingBox().maxY - e.getBoundingBox().minY;
        for (int j = 0; j < DEPTH_CHECKS; j++) {
            double y0 = e.getBoundingBox().minY + h * j + 0.1;
            double y1 = e.getBoundingBox().minY + h * (j + 1) + 0.1;
            boolean wet = false;
            for (int by = (int) Math.floor(y0); by <= (int) Math.floor(y1) && !wet; by++) {
                wet = e.level().getFluidState(BlockPos.containing(e.getX(), by, e.getZ())).is(FluidTags.WATER);
            }
            if (wet) depth += 1.0 / DEPTH_CHECKS;
        }
        return depth;
    }

    /** BTW checkForBloodWoodPlant: the block below must be soul sand or a soul sand planter, the space above air or replaceable. */
    static void tryPlant(ItemEntity e) {
        Level level = e.level();
        BlockPos below = BlockPos.containing(e.getX(), e.getBoundingBox().minY - 0.1, e.getZ());
        BlockPos above = below.above();
        BlockState up = level.getBlockState(above);
        if (!(up.isAir() || up.canBeReplaced())) return;
        BlockState ground = level.getBlockState(below);
        if (!(ground.is(Blocks.SOUL_SAND) || ground.is(BtcfBlocks.get("planter_soul_sand")))) return;
        Block sapling = BtcfBlocks.get("blood_wood_sapling");
        BlockState place = sapling.defaultBlockState();
        if (!place.canSurvive(level, above)) return;
        level.setBlockAndUpdate(above, place);
        level.playSound(null, above, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        e.getItem().shrink(1);
        if (e.getItem().isEmpty()) e.discard();
    }
}
