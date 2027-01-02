package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Stoked fire: made by a bellows blowing on a fire above a lit hibachi. A counter in the block state goes up on every
 * update (about 42 to 51 ticks) and at 3 the block turns back into plain fire. It needs a lit hibachi below; under an
 * unlit one it goes out, and with none it is plain fire again. It turns a loose brick block above it into a kiln. (data/machines.json "stoked_fire")
 */
public class StokedFireBlock extends BaseFireBlock {
    public static final int MAX_COUNTER = 3;
    public static final IntegerProperty COUNTER = IntegerProperty.create("counter", 0, MAX_COUNTER - 1);
    public static final int TICK_RATE = 42;
    public static final int RANDOM_EXTRA = 10;

    public StokedFireBlock(Properties props) {
        super(props, 2.0F);
        registerDefaultState(stateDefinition.any().setValue(COUNTER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(COUNTER);
    }

    @Override
    protected boolean canBurn(BlockState state) {
        return false;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(HeatRegistry.HIBACHI.get()) && below.getValue(HibachiBlock.LIT);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState from, LevelAccessor level, BlockPos pos, BlockPos fromPos) {
        return canSurvive(state, level, pos) ? state : whatIsLeft(level, pos);
    }

    /** BTW validateState: without its hibachi it is plain fire where fire can stand, and nothing otherwise. */
    private static BlockState whatIsLeft(LevelReader level, BlockPos pos) {
        BlockState fire = Blocks.FIRE.defaultBlockState();
        return !level.getBlockState(pos.below()).is(HeatRegistry.HIBACHI.get()) && fire.canSurvive(level, pos)
                ? fire : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, TICK_RATE + level.random.nextInt(RANDOM_EXTRA));
            convertBrickAbove(level, pos);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rand) {
        if (!canSurvive(state, level, pos)) {
            level.setBlock(pos, whatIsLeft(level, pos), 3);
            return;
        }
        convertBrickAbove(level, pos);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            burnAround(level, pos, rand);
        }
        int next = state.getValue(COUNTER) + 1;
        if (next >= MAX_COUNTER) {
            level.setBlock(pos, Blocks.FIRE.defaultBlockState(), 3);
        } else {
            level.setBlock(pos, state.setValue(COUNTER, next), 3);
            level.scheduleTick(pos, this, TICK_RATE + rand.nextInt(RANDOM_EXTRA));
        }
    }

    /**
     * Stoked fire burns what is around it and spreads like any fire (BTW CE StokedFireBlock, CC BY 4.0: 1 in 300 per point
     * of flammability to the sides, 1 in 250 above and below; the spreading part follows vanilla fire).
     */
    private static void burnAround(ServerLevel level, BlockPos pos, RandomSource rand) {
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            BlockState s = level.getBlockState(p);
            if (rand.nextInt(d.getAxis().isHorizontal() ? 300 : 250) < s.getFlammability(level, p, d.getOpposite())) {
                s.onCaughtFire(level, p, d.getOpposite(), null);
                if (rand.nextInt(10) < 5 && !level.isRainingAt(p)) {
                    level.setBlock(p, BaseFireBlock.getState(level, p), 3);
                } else {
                    level.removeBlock(p, false);
                }
            }
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = -1; y <= 4; y++) {
                    p.setWithOffset(pos, x, y, z);
                    if ((x == 0 && y == 0 && z == 0) || !level.isEmptyBlock(p)) continue;
                    int speed = 0;
                    for (Direction d : Direction.values()) {
                        BlockPos n = p.relative(d);
                        speed = Math.max(speed, level.getBlockState(n).getFireSpreadSpeed(level, n, d.getOpposite()));
                    }
                    int odds = speed > 0 ? (speed + 40 + level.getDifficulty().getId() * 7) / 30 : 0;
                    if (odds > 0 && rand.nextInt(y > 1 ? 100 + (y - 1) * 100 : 100) <= odds && !level.isRainingAt(p)) {
                        level.setBlock(p, BaseFireBlock.getState(level, p), 3);
                    }
                }
            }
        }
    }

    /** Loose brick block above becomes a kiln block. */
    public static void convertBrickAbove(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        if (level.getBlockState(above).is(HeatRegistry.LOOSE_BRICK.get())) {
            level.setBlock(above, HeatRegistry.KILN.get().defaultBlockState(), 3);
        }
    }

    @Override
    public boolean isFireSource(BlockState state, LevelReader level, BlockPos pos, Direction side) {
        return false;
    }

    public static boolean isStokedFire(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(HeatRegistry.STOKED_FIRE.get());
    }
}
