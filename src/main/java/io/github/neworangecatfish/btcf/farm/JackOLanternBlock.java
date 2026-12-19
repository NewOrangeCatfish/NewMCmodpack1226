package io.github.neworangecatfish.btcf.farm;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;

/**
 * The jack o'lantern (BTW JackOLanternBlock): a carved pumpkin with a candle in it. It falls and bursts like a gourd but
 * drops one candle instead of seeds, and water on its top or sides puts the candle out: the block turns back into a
 * carved pumpkin facing the same way and spits the candle out. Checked on random ticks and neighbour changes.
 * New code from the idea of BTW's class (read).
 */
public class JackOLanternBlock extends CarvedPumpkinBlock {
    public JackOLanternBlock(Properties props, Supplier<Item> burstItem, int burstCount) {
        super(props, burstItem, burstCount);
    }

    /** True when water touches the top or a side (BTW hasWaterToSidesOrTop). */
    public static boolean waterToSidesOrTop(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** Turns the lantern into a carved pumpkin and throws the candle out. */
    public static void extinguish(Level level, BlockPos pos, BlockState state) {
        level.setBlock(pos, BtcfBlocks.get("carved_pumpkin").defaultBlockState().setValue(FACING, state.getValue(FACING)), Block.UPDATE_ALL);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 2.6F);
        ItemEntity candle = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, new ItemStack(BtcfItems.get("candle")));
        candle.setDeltaMovement((level.random.nextDouble() - 0.2) * 0.1, 0.2 + level.random.nextDouble() * 0.1, (level.random.nextDouble() - 0.2) * 0.1);
        candle.setPickUpDelay(10);
        level.addFreshEntity(candle);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (waterToSidesOrTop(level, pos)) extinguish(level, pos, state);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        if (!level.isClientSide && waterToSidesOrTop(level, pos)) extinguish(level, pos, state);
    }
}
