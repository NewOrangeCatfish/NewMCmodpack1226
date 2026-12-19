package io.github.neworangecatfish.btcf.endgame.vessel;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Vessel of the Dragon (BTW "arcane vessel", id {@code btcf:dragon_vessel}). Takes mechanical power from its sides. */
public class ArcaneVesselBlock extends BaseEntityBlock implements MechanicalConsumer {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public ArcaneVesselBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) { }

    @Override
    public int powerTickRate(BlockState state) {
        return 1;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcaneVesselBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, EndgameRegistry.VESSEL_BE.get(), ArcaneVesselBlockEntity::serverTick);
    }

    /** Orbs swallowed through the open top (a thin zone just above the block). */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof ExperienceOrb orb) || orb.isRemoved()) return;
        if (io.github.neworangecatfish.btcf.power.MechPower.isPowered(level, pos, state)) return;
        absorb(level, pos, orb);
    }

    public static boolean absorb(Level level, BlockPos pos, ExperienceOrb orb) {
        AABB zone = new AABB(pos.getX(), pos.getY() + 0.5, pos.getZ(), pos.getX() + 1, pos.getY() + 1.05, pos.getZ() + 1);
        if (!orb.getBoundingBox().intersects(zone)) return false;
        if (level.getBlockEntity(pos) instanceof ArcaneVesselBlockEntity be && be.swallow(orb, DragonXp.isDragonOrb(orb))) {
            level.levelEvent(2231, pos, 0);
            return true;
        }
        return false;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof ArcaneVesselBlockEntity be) {
            be.ejectAll(sl);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ArcaneVesselBlockEntity be ? be.comparatorSignal() : 0;
    }
}
