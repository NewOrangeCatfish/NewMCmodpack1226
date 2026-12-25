package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import io.github.neworangecatfish.btcf.create.CreateConfig;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import io.github.neworangecatfish.btcf.create.DynamoWorldCap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;

/**
 * Kinetic dynamo: takes {@link CreateNumbers#DYNAMO_IMPACT} stress per RPM from the Create network and turns a share of it
 * (config, 5 to 50 percent, default 50) into Forge Energy, which Mekanism machines and every other FE mod accept. The
 * energy is pushed to the six neighbours every tick and can also be pulled through the capability. Output only.
 */
public class KineticDynamoBlockEntity extends KineticBlockEntity {
    private int energy;
    /** Fraction of an FE not yet handed to the buffer (the rate is rarely a whole number). */
    private double carry;
    private final IEnergyStorage storage = new OutputOnly();
    private final LazyOptional<IEnergyStorage> storageCap = LazyOptional.of(() -> storage);

    public KineticDynamoBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    public int energy() {
        return energy;
    }

    /** FE a tick at the current speed (0 when stopped or overstressed). */
    public double fePerTick() {
        return CreateNumbers.dynamoFePerTick(getSpeed(), CreateConfig.dynamoEfficiencyPercent()) * DynamoWorldCap.share();
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        DynamoWorldCap.update(this, getSpeed() != 0 && !isRemoved());
        double rate = fePerTick();
        if (rate > 0) {
            carry += rate;
            int whole = (int) carry;
            carry -= whole;
            energy = Math.min(CreateNumbers.DYNAMO_BUFFER_FE, energy + whole);
        } else {
            carry = 0;
        }
        if (energy > 0) {
            push(level);
        }
    }

    private void push(Level level) {
        for (Direction side : Direction.values()) {
            if (energy <= 0) {
                return;
            }
            BlockEntity neighbour = level.getBlockEntity(worldPosition.relative(side));
            if (neighbour == null || neighbour instanceof KineticDynamoBlockEntity) {
                continue;
            }
            neighbour.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).ifPresent(target -> {
                if (target.canReceive()) {
                    int sent = target.receiveEnergy(Math.min(energy, CreateNumbers.DYNAMO_PUSH_FE), false);
                    energy -= sent;
                }
            });
        }
        setChanged();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.btcf.dynamo.rate",
                String.format("%.1f", fePerTick()), CreateConfig.dynamoEfficiencyPercent()).withStyle(ChatFormatting.AQUA)));
        tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.btcf.dynamo.buffer", energy,
                CreateNumbers.DYNAMO_BUFFER_FE).withStyle(ChatFormatting.GRAY)));
        return true | added;
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.putInt("Energy", energy);
        tag.putDouble("Carry", carry);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        energy = tag.getInt("Energy");
        carry = tag.getDouble("Carry");
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return storageCap.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        DynamoWorldCap.remove(this); // Forge calls this on removal and on chunk unload, so a gone dynamo leaves the world count
        storageCap.invalidate();
    }

    private final class OutputOnly implements IEnergyStorage {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int out = Math.min(energy, maxExtract);
            if (!simulate && out > 0) {
                energy -= out;
                setChanged();
            }
            return out;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return CreateNumbers.DYNAMO_BUFFER_FE;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }
}
