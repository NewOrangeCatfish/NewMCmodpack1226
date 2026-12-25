package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import org.jetbrains.annotations.NotNull;

/**
 * Create's kinetic block entity that carries a BTW machine's own block entity ({@code inner}). The BTW hopper, turntable
 * and pulley keep their tested logic and their save format (the inner entity's tag is merged into this one, so a world
 * moves between "with Create" and "without Create" without losing contents); this class only adds the rotation: the
 * machine counts as powered while it turns at {@link CreateNumbers#MIN_RPM} or more and its network is not overstressed.
 * The inner entity never joins the level, this host forwards the level, the block state, the tick, the save and the capabilities.
 */
public abstract class KineticHostBlockEntity<T extends BlockEntity> extends KineticBlockEntity implements BlockEntityHost {
    protected final T inner;

    protected KineticHostBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.inner = createInner(pos, state);
    }

    /** Builds the hosted BTW entity. Called from the constructor: use the arguments only. */
    protected abstract T createInner(BlockPos pos, BlockState state);

    /** Runs the BTW logic of one server tick on the inner entity. */
    protected abstract void tickInner(Level level, BlockPos pos, BlockState state);

    @Override
    public BlockEntity inner() {
        return inner;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    /** True while the machine counts as powered (a turning, not overstressed network; getSpeed() is 0 when overstressed). */
    public boolean isRunning() {
        return CreateNumbers.machineRuns(getSpeed());
    }

    /** The chunk tells the host when its block state changes; the hosted entity reads the state too (POWERED), so it hears it at once. */
    @SuppressWarnings("deprecation")
    @Override
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        inner.setBlockState(state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        inner.setLevel(level);
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        inner.setBlockState(getBlockState());
        tickInner(level, worldPosition, getBlockState());
    }

    /** The block state follows the speed within a tick: ask the block to re-read its power. */
    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        Level level = getLevel();
        if (level != null && !level.isClientSide) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        if (!clientPacket) {
            CompoundTag own = inner.saveWithoutMetadata();
            own.remove("ForgeCaps");
            own.remove("ForgeData");
            tag.merge(own);
        }
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (!clientPacket) {
            inner.load(tag);
        }
    }

    @Override
    public <C> @NotNull LazyOptional<C> getCapability(@NotNull Capability<C> cap, Direction side) {
        LazyOptional<C> hosted = inner.getCapability(cap, side);
        return hosted.isPresent() ? hosted : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inner.invalidateCaps();
    }
}
