package io.github.neworangecatfish.btcf.flora;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;

/**
 * BTW BloodWoodLogBlock: the logs of a blood wood tree keep growing in the Nether. Each log remembers a growth direction
 * ({@code grow}: 0 none, 1 up, 2 to 5 north, south, west, east, the same numbers as {@link Direction#get3DDataValue})
 * and a one-shot {@code can_grow} flag; on a random tick in the Nether a flagged log grows into its neighbours with BTW's
 * odds and clears the flag, so the tree spreads one step per random tick. A log never grows into a block that would leave
 * it touching two other blood wood logs (soul sand below counts as one). New logs wrap themselves in blood wood leaves.
 */
public class BloodWoodLogBlock extends RotatedPillarBlock {
    public static final IntegerProperty GROW = IntegerProperty.create("grow", 0, 5);
    public static final BooleanProperty CAN_GROW = BooleanProperty.create("can_grow");

    public BloodWoodLogBlock(Properties properties) {
        super(properties.randomTicks());
        registerDefaultState(defaultBlockState().setValue(GROW, 0).setValue(CAN_GROW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(GROW, CAN_GROW);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(CAN_GROW)) return;
        if (state.getValue(GROW) != 0 && level.dimension() == Level.NETHER) grow(level, pos, random);
        BlockState now = level.getBlockState(pos);
        if (now.is(this)) level.setBlock(pos, now.setValue(CAN_GROW, false), 2);
    }

    private static int growOf(LevelAccessor level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof BloodWoodLogBlock ? s.getValue(GROW) : 0;
    }

    private void setGrow(LevelAccessor level, BlockPos pos, int dir) {
        BlockState s = level.getBlockState(pos);
        if (s.is(this)) level.setBlock(pos, s.setValue(GROW, dir), 2);
    }

    /** BTW grow: the odds are BTW's (read from BloodWoodLogBlock), one growth attempt of one log. */
    public void grow(LevelAccessor level, BlockPos pos, RandomSource random) {
        if (neighbourLogs(level, pos) >= 2) return;
        int dir = growOf(level, pos);
        if (dir == 1) {
            int r = random.nextInt(100);
            if (r < 25) {
                growInto(level, pos.above(), 1);
            } else if (r < 90) {
                int side = random.nextInt(4) + 2;
                growInto(level, pos.relative(Direction.from3DDataValue(side)), side);
                growInto(level, pos.above(), 1);
            } else {
                for (int i = 0; i < 2; i++) {
                    int side = random.nextInt(4) + 2;
                    growInto(level, pos.relative(Direction.from3DDataValue(side)), side);
                }
            }
            return;
        }
        int r = random.nextInt(100);
        Direction ahead = Direction.from3DDataValue(dir);
        if (r < 40) {
            growInto(level, pos.above(), dir);
            setGrow(level, pos, 1);
        } else if (r < 65) {
            growInto(level, pos.relative(ahead), dir);
        } else if (r < 90) {
            int target = random.nextInt(4) + 2;
            if (target == dir) target = 1;
            growInto(level, pos.relative(Direction.from3DDataValue(target)), target >= 2 ? target : dir);
            if (!growInto(level, pos.relative(ahead), dir) && target == 1) setGrow(level, pos, 1);
        } else {
            int[] got = new int[2];
            for (int i = 0; i < 2; i++) {
                int target = random.nextInt(4) + 2;
                if (target == dir) target = 1;
                if (growInto(level, pos.relative(Direction.from3DDataValue(target)), target >= 2 ? target : dir)) got[i] = target;
            }
            if (got[0] == 1 && got[1] <= 1 || got[1] == 1 && got[0] == 0) setGrow(level, pos, 1);
        }
    }

    /** BTW attemptToGrowIntoBlock. */
    public boolean growInto(LevelAccessor level, BlockPos pos, int dir) {
        BlockState there = level.getBlockState(pos);
        if (!(there.isAir() || there.is(BtcfBlocks.get("blood_wood_leaves"))) || neighbourLogs(level, pos) >= 2) return false;
        Direction.Axis axis = dir <= 1 ? Direction.Axis.Y : Direction.from3DDataValue(dir).getAxis();
        level.setBlock(pos, defaultBlockState().setValue(AXIS, axis).setValue(GROW, dir).setValue(CAN_GROW, true), 3);
        growLeaves(level, pos);
        return true;
    }

    /** BTW growLeaves: air in the 3x3x3 around a new log becomes blood wood leaves. */
    public static void growLeaves(LevelAccessor level, BlockPos pos) {
        Block leaves = BtcfBlocks.get("blood_wood_leaves");
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getBlockState(p).isAir()) level.setBlock(p.immutable(), leaves.defaultBlockState(), 2);
        }
    }

    /** blood wood logs in the six neighbours, plus one when soul sand is below (BTW countBloodWoodNeighboringOnBlockWithSoulSand). */
    public static int neighbourLogs(LevelAccessor level, BlockPos pos) {
        int n = 0;
        for (Direction d : Direction.values()) if (level.getBlockState(pos.relative(d)).getBlock() instanceof BloodWoodLogBlock) n++;
        if (level.getBlockState(pos.below()).is(Blocks.SOUL_SAND)) n++;
        return n;
    }
}
