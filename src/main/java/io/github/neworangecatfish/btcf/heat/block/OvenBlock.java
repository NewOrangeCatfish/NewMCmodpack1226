package io.github.neworangecatfish.btcf.heat.block;

import net.minecraftforge.common.ForgeHooks;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import io.github.neworangecatfish.btcf.storage.BasketBlock;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.item.FireStarterItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Brick oven block. It has no screen (BTW CE OvenBlock, CC BY 4.0, rules only): on its front face, a click on the upper part
 * puts one thing to cook in or takes out what is there, and a click on the lower part adds fuel from the hand. Flint and
 * steel, a fire charge or a fire starter lights it when there is fuel.
 */
public class OvenBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** BTW clickYTopPortion: a click on the front above this height is for the food, below it for the fuel. */
    public static final double DOOR_HEIGHT = 0.375;

    /** BTW has a loose oven (from loose brick slabs, needs a solid floor) and the mortared brick oven it becomes. */
    private final boolean mortared;

    public OvenBlock(Properties props) { this(props, true); }

    public OvenBlock(Properties props, boolean mortared) {
        super(props);
        this.mortared = mortared;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new OvenBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != HeatRegistry.OVEN_BE.get()) return null;
        return (lvl, pos, st, be) -> OvenBlockEntity.serverTick(lvl, pos, st, (OvenBlockEntity) be);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof OvenBlockEntity be)) return InteractionResult.PASS;
        ItemStack in = player.getItemInHand(hand);
        if (in.is(Items.FLINT_AND_STEEL) || in.is(Items.FIRE_CHARGE)) {
            if (be.ignite()) {
                if (in.is(Items.FLINT_AND_STEEL)) in.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand)); else in.shrink(1);
                return InteractionResult.CONSUME;
            }
        }
        // a fire starter is a tool here, never food or fuel for the oven
        if (in.getItem() instanceof FireStarterItem) return InteractionResult.PASS;
        Direction front = state.getValue(FACING);
        if (hit.getDirection() != front) return InteractionResult.PASS;
        if (hit.getLocation().y - pos.getY() > DOOR_HEIGHT) {
            if (!be.cookStack().isEmpty()) {
                be.giveContents(player, front);
                return InteractionResult.CONSUME;
            }
            if (!in.isEmpty() && HeatRecipes.findSmeltingRecipe(level, in).isPresent()) {
                be.setItem(OvenBlockEntity.INPUT, in.copyWithCount(1));
                if (!player.getAbilities().instabuild) in.shrink(1);
                return InteractionResult.CONSUME;
            }
        } else if (!in.isEmpty() && OvenBlockEntity.acceptsAsFuel(in) && ForgeHooks.getBurnTime(in, null) > 0) {
            int taken = be.addFuelFromHand(in);
            if (taken > 0) {
                boolean burning = be.lit();
                level.playSound(null, pos, burning ? SoundEvents.GHAST_SHOOT : SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS,
                        burning ? 0.2F + level.random.nextFloat() * 0.1F : 0.25F,
                        burning ? level.random.nextFloat() * 0.25F + 1.25F
                                : ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
                ItemStack left = in.getCraftingRemainingItem(); // the bucket of a lava bucket
                if (!player.getAbilities().instabuild) {
                    in.shrink(taken);
                    if (!left.isEmpty()) BasketBlock.giveOrEject(level, pos, front, player, left);
                }
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof OvenBlockEntity be) Containers.dropContents(level, pos, be);
        super.onRemove(state, level, pos, newState, moving);
    }

    public boolean isMortared() { return mortared; }

    /** A loose oven needs a solid top face below (BTW canPlaceBlockAt); the mortared one does not. */
    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return mortared || net.minecraft.world.level.block.Block.canSupportCenter(level, pos.below(), Direction.UP)
                || level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (!mortared && dir == Direction.DOWN && !canSurvive(state, level, pos)) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    /**
     * Mortar was applied to a loose oven: it becomes the mortared brick oven and keeps its fuel, contents, facing and
     * fire (BTW OvenBlock.onMortarApplied / OvenTileEntity.applyMortar). Returns false when it already is mortared.
     */
    public boolean applyMortar(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (mortared || !st.is(this)) return false;
        net.minecraft.nbt.CompoundTag data = level.getBlockEntity(pos) != null ? level.getBlockEntity(pos).saveWithoutMetadata() : null;
        // Emptied before the swap: onRemove of the loose oven would otherwise drop the contents that load() puts back (dupe).
        if (data != null && level.getBlockEntity(pos) instanceof OvenBlockEntity old) old.clearContent();
        level.setBlock(pos, HeatRegistry.OVEN.get().defaultBlockState().setValue(FACING, st.getValue(FACING)).setValue(LIT, st.getValue(LIT)), 3);
        if (data != null && level.getBlockEntity(pos) != null) level.getBlockEntity(pos).load(data);
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return state.getValue(LIT) ? 13 : 0;
    }

    // BTW calcRedstoneFromOven: 15 while something is in the oven
    @SuppressWarnings("deprecation")
    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getAnalogOutputSignal(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return level.getBlockEntity(pos) instanceof OvenBlockEntity be && !be.cookStack().isEmpty() ? 15 : 0;
    }
}
