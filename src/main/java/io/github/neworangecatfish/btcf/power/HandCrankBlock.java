package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hand crank: a manual source. A click turns it on for 48 ticks (7 stages). It only powers machines that touch it
 * (bellows, hopper, millstone, pulley, vessels): it cannot feed an axle. If more than one such machine touches it,
 * using it breaks it instead (power.json hand_crank.overpower_rule).
 */
public class HandCrankBlock extends Block {
    /** 0 = off, 1..7 = stages of the turn. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 7);
    // BTW CE: base slab 16 x 4 x 16 plus the shaft (handle sweeps along one axis, 2 px thick)
    private static final VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(Block.box(0, 0, 0, 16, 4, 16), Block.box(0, 4, 6, 16, 16, 10));

    public HandCrankBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public static boolean isOn(BlockState state) {
        return state.getValue(STAGE) > 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(s, level, pos)) level.destroyBlock(pos, true);
    }

    /**
     * Number of powered devices around a crank (any side except the top). BTW counts every block that takes mechanical
     * power there, whether or not a crank can drive it, so a gear box or a saw beside the crank also overloads it.
     */
    public static int touchingMachines(Level level, BlockPos pos) {
        int n = 0;
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) continue;
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.getBlock() instanceof MechanicalConsumer) n++;
        }
        return n;
    }

    /** What one turn of a BTW crank costs: 1.0 times the mode's intensive-action number, tripled by Nightmare Mode. */
    public static float turnCost(net.minecraft.server.MinecraftServer server) {
        double intensive = io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(server)
                .getDouble(io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
        return (float) (PowerRules.CRANK_EXHAUSTION * intensive)
                * io.github.neworangecatfish.btcf.nightmare.NightmareActionCosts.crankFactor();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (isOn(state)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (!level.isClientSide) {
            if (touchingMachines(level, pos) > 1) {
                breakOverloaded(level, pos);
                return InteractionResult.CONSUME;
            }
            // BTW food scale is 0 to 60 (1.20.1 scale x 3): needs a food level above 18, creative players are exempt.
            if (!player.getAbilities().instabuild && player.getFoodData().getFoodLevel() * 3 <= PowerRules.CRANK_MIN_FOOD_BTW_SCALE) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("block.btcf.hand_crank.playerExhausted"), false);
                return InteractionResult.CONSUME;
            }
            player.causeFoodExhaustion(turnCost(level.getServer()));
            level.setBlock(pos, state.setValue(STAGE, 1), 3);
            level.scheduleTick(pos, this, PowerRules.CRANK_FIRST_DELAY);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        int s = state.getValue(STAGE);
        if (s == 0) return;
        if (s >= 7) {
            level.setBlock(pos, state.setValue(STAGE, 0), 3);
            return;
        }
        level.setBlock(pos, state.setValue(STAGE, s + 1), 3);
        level.scheduleTick(pos, this, s <= 5 ? 3 + s : 15);
    }

    private static void breakOverloaded(Level level, BlockPos pos) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MECHANICAL_DEVICE_EXPLODE, pos, 0); // BTW effect 2235
        level.destroyBlock(pos, false);
        PowerBreaks.drop(level, pos, Items.STICK, 1);
        PowerBreaks.drop(level, pos, PowerRegistry.GEAR.get(), 1);
        PowerBreaks.stonePieces(level, pos, 12);
    }
}
