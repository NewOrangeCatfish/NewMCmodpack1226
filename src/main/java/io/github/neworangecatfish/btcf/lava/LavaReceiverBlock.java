package io.github.neworangecatfish.btcf.lava;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Loose cobblestone and loose stone bricks (BTW LavaReceiverBlock): lava poured on top runs into the cracks (state
 * {@code lava_cracks}); when water or rain then reaches the lava-filled block, it fuses into solid stone of the same layer.
 * New code from the ideas of BTW's class; timings are BTW's (lava takes 20 ticks to fill the cracks, water 2 ticks to harden).
 */
public class LavaReceiverBlock extends FallingBlock {
    public static final BooleanProperty LAVA_CRACKS = BooleanProperty.create("lava_cracks");
    public static final int FILL_TICKS = 20;
    public static final int HARDEN_TICKS = 2;
    private final ResourceLocation solid;

    public LavaReceiverBlock(Properties props, String solidId) {
        super(props.randomTicks());
        this.solid = new ResourceLocation(solidId);
        registerDefaultState(stateDefinition.any().setValue(LAVA_CRACKS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAVA_CRACKS);
    }

    /** The stone this block fuses into. */
    public Block solidBlock() {
        Block b = ForgeRegistries.BLOCKS.getValue(solid);
        return b == null || b == net.minecraft.world.level.block.Blocks.AIR ? net.minecraft.world.level.block.Blocks.STONE : b;
    }

    private static boolean lavaAbove(Level level, BlockPos pos) {
        return level.getFluidState(pos.above()).is(FluidTags.LAVA);
    }

    private static boolean waterAbove(Level level, BlockPos pos) {
        return level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    /** Schedules the tick that fills the cracks with lava or hardens the block, when the neighbours call for it. */
    private void scheduleForContact(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(LAVA_CRACKS)) {
            if (waterAbove(level, pos)) level.scheduleTick(pos, this, HARDEN_TICKS);
        } else if (lavaAbove(level, pos)) {
            level.scheduleTick(pos, this, FILL_TICKS);
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        scheduleForContact(state, level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, block, from, moving);
        scheduleForContact(state, level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // A StairBlock built on this block forwards tick and randomTick here with its own state, which has no lava_cracks.
        // Reading the property then throws, and an exception in a random tick stops the server. Stairs just do nothing.
        if (!state.hasProperty(LAVA_CRACKS)) return;
        super.tick(state, level, pos, random); // falls when nothing holds it
        BlockState now = level.getBlockState(pos);
        if (!now.is(this)) return;
        if (now.getValue(LAVA_CRACKS)) {
            if (waterAbove(level, pos)) solidify(level, pos);
        } else if (lavaAbove(level, pos)) {
            level.setBlock(pos, now.setValue(LAVA_CRACKS, true), 3);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.hasProperty(LAVA_CRACKS)) return; // see tick
        if (state.getValue(LAVA_CRACKS) && level.isRainingAt(pos.above())) solidify(level, pos);
    }

    /** Fuses into stone with the fizz of lava meeting water. */
    public void solidify(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, solidBlock().defaultBlockState());
        level.levelEvent(1501, pos, 0); // lava extinguish: fizz and smoke
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 0;
    }
}
