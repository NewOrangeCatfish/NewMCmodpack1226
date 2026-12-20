package io.github.neworangecatfish.btcf.lamp;

import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;

/**
 * Power, upgrades and the ward of a Gloom Lamp. It takes Forge Energy from any side (Mekanism cables, solar panels, the
 * Create dynamo), burns {@link GloomLampRules#draw} FE every tick and is lit while it can pay. A redstone signal
 * switches it off. While lit it keeps its radius in {@link GloomLampWards}.
 */
public class GloomLampBlockEntity extends BlockEntity {
    private int energy;
    private int speedUpgrades;
    private int energyUpgrades;
    private boolean lit;
    private boolean off; // redstone
    private final IEnergyStorage storage = new InputOnly();
    private final LazyOptional<IEnergyStorage> storageCap = LazyOptional.of(() -> storage);

    public GloomLampBlockEntity(BlockPos pos, BlockState state) {
        super(GloomLampRegistry.LAMP_BE.get(), pos, state);
    }

    public int energy() {
        return energy;
    }

    public int speedUpgrades() {
        return speedUpgrades;
    }

    public int energyUpgrades() {
        return energyUpgrades;
    }

    public boolean lit() {
        return lit;
    }

    public int radius() {
        return GloomLampRules.radius(speedUpgrades);
    }

    public boolean strained() {
        Level level = getLevel();
        return level != null && (level.dimension() != Level.OVERWORLD || NightmareRules.isNight(level.getDayTime()));
    }

    public int draw() {
        return GloomLampRules.draw(strained(), energyUpgrades);
    }

    /** Test seam and creative fill: put FE in directly. */
    public void setEnergy(int fe) {
        energy = Math.max(0, Math.min(GloomLampRules.CAPACITY, fe));
        setChanged();
    }

    public boolean addSpeedUpgrade() {
        if (speedUpgrades >= GloomLampRules.MAX_UPGRADES) {
            return false;
        }
        speedUpgrades++;
        refreshWard();
        setChanged();
        return true;
    }

    public boolean addEnergyUpgrade() {
        if (energyUpgrades >= GloomLampRules.MAX_UPGRADES) {
            return false;
        }
        energyUpgrades++;
        setChanged();
        return true;
    }

    /** Hands every installed upgrade back as items at the lamp's feet (or into the player's hands via the caller). */
    public void dropUpgrades() {
        Level level = getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        drop(level, GloomLampBlock.speedUpgradeItem(), speedUpgrades);
        drop(level, GloomLampBlock.energyUpgradeItem(), energyUpgrades);
        speedUpgrades = 0;
        energyUpgrades = 0;
        refreshWard();
        setChanged();
    }

    private void drop(Level level, Item item, int count) {
        if (count > 0 && item != null) {
            level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                    new ItemStack(item, count)));
        }
    }

    private void refreshWard() {
        if (level != null && lit) {
            GloomLampWards.set(level, worldPosition, radius());
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GloomLampBlockEntity be) {
        if (level.getGameTime() % 10 == (pos.asLong() & 7)) {
            be.off = level.hasNeighborSignal(pos);
        }
        int draw = be.draw();
        boolean nowLit = !be.off && be.energy >= draw;
        if (nowLit) {
            be.energy -= draw;
            if (level.getGameTime() % 20 == 0) {
                be.setChanged();
            }
        }
        if (nowLit != be.lit) {
            be.lit = nowLit;
            be.setChanged();
            if (state.getValue(GloomLampBlock.LIT) != nowLit) {
                level.setBlock(pos, state.setValue(GloomLampBlock.LIT, nowLit), 3);
            }
        }
        if (be.lit) {
            GloomLampWards.set(level, pos, be.radius()); // cheap map put, also covers a lamp loaded in a lit state
        } else {
            GloomLampWards.remove(level, pos);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null) {
            GloomLampWards.remove(level, worldPosition);
        }
        super.setRemoved();
        storageCap.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energy);
        tag.putInt("SpeedUpgrades", speedUpgrades);
        tag.putInt("EnergyUpgrades", energyUpgrades);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy = Math.max(0, Math.min(GloomLampRules.CAPACITY, tag.getInt("Energy")));
        speedUpgrades = GloomLampRules.clampUpgrades(tag.getInt("SpeedUpgrades"));
        energyUpgrades = GloomLampRules.clampUpgrades(tag.getInt("EnergyUpgrades"));
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) {
            return storageCap.cast();
        }
        return super.getCapability(cap, side);
    }

    private final class InputOnly implements IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            int taken = Math.max(0, Math.min(Math.min(max, GloomLampRules.MAX_RECEIVE), GloomLampRules.CAPACITY - energy));
            if (!simulate && taken > 0) {
                energy += taken;
                setChanged();
            }
            return taken;
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return GloomLampRules.CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
