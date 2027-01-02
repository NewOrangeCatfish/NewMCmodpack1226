package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * BTW fertilizer (bone meal): applied to farmland or soil planters it makes them fertilized, which doubles the growth
 * chance of the plants on it until one reaches its last stage. Vanilla bone meal growth does not exist for btcf plants.
 * BTW does it by tossing the item onto the block ({@link #tossed}, so a dispenser can fertilize a farm); a right
 * click with bone meal does it here as well (inferred).
 * (read) FarmlandBlockBase.onEntityCollidedWithBlock, PlanterBlock.attemptToApplyFertilizerTo.
 */
public final class Fertilizer {
    Fertilizer() {}

    /** The fertilized version of a soil block, or null when it cannot be fertilized (or already is). Keeps wetness and weeds. */
    public static BlockState fertilize(BlockState soil) {
        if (soil.getBlock() instanceof BtcfFarmlandBlock f && !f.fertilized()) {
            return BtcfBlocks.get("fertilized_farmland").defaultBlockState()
                    .setValue(BtcfFarmlandBlock.HYDRATED, soil.getValue(BtcfFarmlandBlock.HYDRATED))
                    .setValue(BtcfFarmlandBlock.WEEDS, soil.getValue(BtcfFarmlandBlock.WEEDS));
        }
        if (soil.getBlock() instanceof SoilPlanterBlock p && !p.fertilized()) {
            return BtcfBlocks.get("planter_soil_fertilized").defaultBlockState()
                    .setValue(SoilPlanterBlock.HYDRATED, soil.getValue(SoilPlanterBlock.HYDRATED));
        }
        return null;
    }

    /** The plain version of a fertilized soil (after a plant on it was fully grown). */
    public static BlockState exhaust(BlockState soil) {
        if (soil.getBlock() instanceof BtcfFarmlandBlock f && f.fertilized()) {
            return BtcfBlocks.get("farmland").defaultBlockState()
                    .setValue(BtcfFarmlandBlock.HYDRATED, soil.getValue(BtcfFarmlandBlock.HYDRATED))
                    .setValue(BtcfFarmlandBlock.WEEDS, soil.getValue(BtcfFarmlandBlock.WEEDS));
        }
        if (soil.getBlock() instanceof SoilPlanterBlock p && p.fertilized()) {
            return BtcfBlocks.get("planter_soil").defaultBlockState()
                    .setValue(SoilPlanterBlock.HYDRATED, soil.getValue(SoilPlanterBlock.HYDRATED));
        }
        return null;
    }

    /** Apply a stack of bone meal to the soil at pos: shrinks the stack and returns true when it worked. */
    public static boolean apply(Level level, BlockPos pos, ItemStack stack, boolean creative) {
        if (!stack.is(Items.BONE_MEAL)) return false;
        BlockState to = fertilize(level.getBlockState(pos));
        if (to == null) return false;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, to);
            if (!creative) stack.shrink(1);
        }
        return true;
    }

    /** BTW FarmlandBlockBase and PlanterBlockBase: bone meal lying on the soil fertilizes it, one from the stack. */
    static void tossed(Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ItemEntity item) || !item.isAlive()) return;
        ItemStack stack = item.getItem().copy();
        if (!apply(level, pos, stack, false)) return;
        if (stack.isEmpty()) item.discard(); else item.setItem(stack);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F,
                ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!BuildPermission.mayUse(event.getEntity(), event.getPos(), event.getFace(), event.getItemStack())) return;
        if (apply(event.getLevel(), event.getPos(), event.getItemStack(), event.getEntity().isCreative())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }
}
