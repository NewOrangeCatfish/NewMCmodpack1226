package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * BTW finite (crude) torch rules. A burning crude torch lasts one day (24000 ticks), sputters during the last 600 ticks and
 * then goes out and becomes the unlit torch; rain puts it out too. Instead of BTW's block entity counter this uses
 * scheduled ticks (they are saved with the world): one at 23400 ticks that starts the sputtering, one 600 ticks later that
 * puts it out. (read) FiniteBurningTorchBlock, FiniteTorchTileEntity. Differences: the remaining time is not kept on the
 * item when the torch is picked up (a placed torch always gets a full day), rain uses random ticks (about 50 percent per
 * random tick instead of 1 percent per tick), fire spread from the torch is not ported.
 */
public final class FiniteTorch {
    public static final int BURN_TICKS = 24000;
    public static final int SPUTTER_TICKS = 600;
    public static final BooleanProperty SPUTTERING = BooleanProperty.create("sputtering");

    private FiniteTorch() {}

    public static void onPlace(Level level, BlockPos pos, BlockState state, BlockState old) {
        if (!old.is(state.getBlock())) level.scheduleTick(pos, state.getBlock(), BURN_TICKS - SPUTTER_TICKS);
    }

    public static void tick(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.getValue(SPUTTERING)) {
            level.setBlock(pos, state.setValue(SPUTTERING, true), 2);
            level.scheduleTick(pos, state.getBlock(), SPUTTER_TICKS);
        } else {
            extinguish(level, pos, state);
        }
    }

    public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos) && random.nextBoolean()) extinguish(level, pos, state);
    }

    /** Burning to unlit, same direction. */
    public static void extinguish(Level level, BlockPos pos, BlockState burning) {
        BlockState out;
        if (burning.hasProperty(WallTorchBlock.FACING)) {
            out = BtcfBlocks.wallTorch("finite_unlit_torch").defaultBlockState().setValue(WallTorchBlock.FACING, burning.getValue(WallTorchBlock.FACING));
        } else {
            out = BtcfBlocks.get("finite_unlit_torch").defaultBlockState();
        }
        level.setBlockAndUpdate(pos, out);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
    }

    /** Light an unlit finite torch (full burn time). Returns whether it changed. */
    public static boolean light(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        BlockState lit;
        if (st.is(BtcfBlocks.get("finite_unlit_torch"))) {
            lit = BtcfBlocks.get("finite_burning_torch").defaultBlockState();
        } else if (st.is(BtcfBlocks.wallTorch("finite_unlit_torch"))) {
            lit = BtcfBlocks.wallTorch("finite_burning_torch").defaultBlockState().setValue(WallTorchBlock.FACING, st.getValue(WallTorchBlock.FACING));
        } else {
            return false;
        }
        level.setBlockAndUpdate(pos, lit);
        return true;
    }

    public static void animate(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.7, z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
        if (state.getValue(SPUTTERING) && random.nextInt(3) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.1, z, 0.0, 0.02, 0.0);
    }
}
