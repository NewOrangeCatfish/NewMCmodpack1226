package io.github.neworangecatfish.btcf.flora;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * BTW LadderBlockFlaming: a burning ladder. Every 60 to 89 ticks it burns one step (burn 0 to 3), each step has a 1 in 4
 * chance to light the ladder above, after the last step it lights the ladder above and burns away. Rain puts it out and
 * turns it back into a plain ladder. Drops nothing (loot table). (read) LadderBlockFlaming.
 * Not ported: fire damage to entities standing in it, lighting by fire starters (use {@link #ignite}).
 */
public class FlamingLadderBlock extends LadderBlock {
    public static final IntegerProperty BURN = IntegerProperty.create("burn", 0, 3);

    public FlamingLadderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BURN);
    }

    private static int delay(RandomSource random) {
        return 60 + random.nextInt(30);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!old.is(this)) level.scheduleTick(pos, this, delay(level.random));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos)) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("ladder").defaultBlockState().setValue(FACING, state.getValue(FACING)));
            return;
        }
        int burn = state.getValue(BURN);
        if (burn < 3) {
            if (random.nextInt(4) == 0) ignite(level, pos.above());
            level.setBlock(pos, state.setValue(BURN, burn + 1), 2);
            level.scheduleTick(pos, this, delay(random));
        } else {
            ignite(level, pos.above());
            level.removeBlock(pos, false);
        }
    }

    /** Set a plain btcf ladder on fire (same facing). Does nothing for any other block. */
    public static boolean ignite(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (!st.is(BtcfBlocks.get("ladder"))) return false;
        level.setBlockAndUpdate(pos, BtcfBlocks.get("flaming_ladder").defaultBlockState().setValue(FACING, st.getValue(FACING)));
        return true;
    }
}
