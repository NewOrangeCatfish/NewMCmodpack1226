package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import javax.annotation.Nullable;
import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW campfire. LEVEL 0 unlit or smouldering, 1 small, 2 medium, 3 large (blaze). The burn logic lives in
 * {@link io.github.neworangecatfish.btcf.heat.logic.CampfireState}, the block entity drives it.
 */
public class CampfireBlock extends BaseEntityBlock {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 3);
    /** Set once the fire has been lit: BTW draws a fresh campfire as wood and a used one as ash. */
    public static final BooleanProperty BURNED = BooleanProperty.create("burned");
    /** BTW: food cooks on a spit, a pointy stick put across the fire on two forked supports. */
    public static final BooleanProperty SPIT = BooleanProperty.create("spit");
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7, 16);

    public CampfireBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(BURNED, false).setValue(SPIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LEVEL, BURNED, SPIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    /** BTW: a campfire needs something solid under its middle. */
    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), net.minecraft.core.Direction.UP);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CampfireBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != HeatRegistry.CAMPFIRE_BE.get()) return null;
        return (lvl, pos, st, be) -> CampfireBlockEntity.serverTick(lvl, pos, st, (CampfireBlockEntity) be);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof CampfireBlockEntity be) {
            return be.interact(player, hand) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        int lvl = state.getValue(LEVEL);
        // BTW ShouldCampfiresBeTrampled (Hostile): walking into a fire sets you alight and stamps it out
        if (ModeRules.campfiresTrampled && lvl > 0 && !level.isClientSide && entity instanceof LivingEntity living && living.isAlive()
                && !(entity instanceof Player p && p.getAbilities().instabuild)
                && level.getBlockEntity(pos) instanceof CampfireBlockEntity be) {
            entity.setSecondsOnFire((lvl + 1) * 2);
            be.stampOut();
            return;
        }
        if (lvl >= 2 && entity instanceof LivingEntity && !entity.fireImmune()) {
            entity.setSecondsOnFire(4);
            entity.hurt(level.damageSources().inFire(), lvl == 3 ? 2.0F : 1.0F);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CampfireBlockEntity be) {
            for (ItemStack stack : new ItemStack[] {be.spit(), be.held()}) {
                if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
