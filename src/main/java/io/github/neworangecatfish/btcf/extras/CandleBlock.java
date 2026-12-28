package io.github.neworangecatfish.btcf.extras;

import io.github.neworangecatfish.btcf.fx.BtcfParticles;
import io.github.neworangecatfish.btcf.item.FireStarterItem;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW CandleBlock + ClusterBlock (read from the decompiled BTW CE source): one to four candles of the same colour in a cell
 * (state {@code count}), lit or not. Placing another candle of the same kind on it adds one (up to 4), an empty hand takes one
 * out, breaking it drops all of them. A lit candle gives light 15 * count / 4 (rounded down: 3, 7, 11, 15); each candle has
 * its own small flame. Lit by a fire starter or flint and steel (BTW setOnFireDirectly); a candle has no collision.
 * Not ported: the soulforge variant (bounds and wire models of a candle on a soulforge), lighting from burning neighbours.
 */
public class CandleBlock extends Block {
    public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, 4);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** BTW candleBounds, in sixteenths. */
    private static final VoxelShape[] SHAPES = {
            Block.box(7, 0, 7, 9, 7, 9),
            Block.box(5, 0, 6, 11, 7, 9),
            Block.box(6, 0, 6, 11, 7, 11),
            Block.box(5, 0, 5, 11, 7, 10)};

    public CandleBlock(Properties properties) {
        super(properties.lightLevel(CandleBlock::light).noCollission());
        registerDefaultState(stateDefinition.any().setValue(COUNT, 1).setValue(LIT, false));
    }

    /** BTW getLightValue: the block's light value times count / 4, only while lit. */
    public static int light(BlockState state) {
        return state.getValue(LIT) ? (int) (15 * (state.getValue(COUNT) / 4.0F)) : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COUNT, LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(COUNT) - 1];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return dir == Direction.DOWN && !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : state;
    }

    private boolean sameKind(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() == this;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return !ctx.isSecondaryUseActive() && sameKind(ctx.getItemInHand()) && state.getValue(COUNT) < 4 || super.canBeReplaced(state, ctx);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState existing = ctx.getLevel().getBlockState(ctx.getClickedPos());
        if (existing.is(this)) return existing.setValue(COUNT, Math.min(4, existing.getValue(COUNT) + 1));
        return super.getStateForPlacement(ctx);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level.isClientSide) {
                ItemStack out = new ItemStack(candleItem());
                if (!player.getInventory().add(out)) player.drop(out, false);
                setCount(level, pos, state, state.getValue(COUNT) - 1);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 0.8F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!state.getValue(LIT) && isLighter(held)) {
            if (!level.isClientSide) {
                light(level, pos, state);
                if (held.is(Items.FIRE_CHARGE)) { if (!player.getAbilities().instabuild) held.shrink(1); }
                else if (held.isDamageableItem()) held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    private static boolean isLighter(ItemStack stack) {
        return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE) || stack.getItem() instanceof FireStarterItem;
    }

    /** BTW setOnFireDirectly: lights an unlit candle. */
    public static boolean light(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CandleBlock) || state.getValue(LIT)) return false;
        level.setBlock(pos, state.setValue(LIT, true), 3);
        level.playSound(null, pos, SoundEvents.GHAST_SHOOT, SoundSource.BLOCKS, 0.1F + level.random.nextFloat() * 0.1F, level.random.nextFloat() * 0.25F + 1.25F);
        return true;
    }

    private static void setCount(Level level, BlockPos pos, BlockState state, int count) {
        if (count <= 0) level.removeBlock(pos, false);
        else level.setBlock(pos, state.setValue(COUNT, count), 3);
    }

    private net.minecraft.world.item.Item candleItem() {
        String name = BuiltInRegistries.BLOCK.getKey(this).getPath();
        return BtcfItems.get("plain_candle".equals(name) ? "candle" : name);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(new ItemStack(candleItem(), state.getValue(COUNT)));
    }

    /** BTW candle cluster: centre x, z and top of each candle's wax, in sixteenths, for one to four candles (the block models' candles). */
    private static final int[][][] FLAMES = {
            {{8, 8, 6}},
            {{10, 8, 6}, {6, 7, 5}},
            {{10, 8, 6}, {7, 7, 5}, {8, 10, 3}},
            {{10, 6, 6}, {7, 6, 5}, {9, 9, 3}, {6, 9, 4}}};

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (!state.getValue(LIT)) return;
        for (int[] candle : FLAMES[state.getValue(COUNT) - 1]) {
            double x = pos.getX() + candle[0] / 16.0;
            double y = pos.getY() + candle[2] / 16.0 + 0.125;
            double z = pos.getZ() + candle[1] / 16.0;
            for (int i = 0; i < 3; i++) {
                level.addParticle(BtcfParticles.SMALL_FLAME.get(), x, y, z, 0, 0, 0);
            }
        }
    }
}
