package io.github.neworangecatfish.btcf.endgame.vessel;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.power.MechPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vessel of the Dragon: stores experience (up to 1000, or 100000 while Nightmare Mode runs). Regular and dragon experience are kept apart; dragon
 * experience spills first. Orbs that fall into the open top are swallowed. With mechanical power the vessel tips
 * over and spills orbs of up to 20 points toward the tilt side. Breaking it drops everything as 20 point orbs.
 */
public class ArcaneVesselBlockEntity extends BlockEntity {
    public static final int MAX_XP = 1000;
    /** Nightmare Mode: the vessel holds 100000 points and a broken one drops orbs of up to 1000 points. */
    public static final int NIGHTMARE_MAX_XP = 100000;
    public static final int NIGHTMARE_SPILL_UNIT = 1000;
    public static final int SPILL_UNIT = 20;
    public static final int MIN_TEMPLE_XP = 200;
    public static final int TEMPLE_XP_SPREAD = 56;
    public static final int MAX_VISUAL_LEVEL = 10;

    private int regularXp;
    private int dragonXp;
    /** Server decides, the client reads the synced value (the client has no server config). */
    private int capacity = MAX_XP;

    public ArcaneVesselBlockEntity(BlockPos pos, BlockState state) {
        super(EndgameRegistry.VESSEL_BE.get(), pos, state);
    }

    public int regularXp() { return regularXp; }
    public int dragonXp() { return dragonXp; }
    public int totalXp() { return regularXp + dragonXp; }
    public int capacity() { return capacity; }

    private boolean capacityForced;

    /** Test hook: pins the capacity so a parallel test that forces Nightmare Mode cannot change it. */
    public void forceCapacity(int value) {
        capacity = value;
        capacityForced = true;
    }

    /** The server config decides (not the test force flag): 100000 points while Nightmare Mode runs, else 1000. */
    private void refreshCapacity() {
        if (!capacityForced && level != null && !level.isClientSide) {
            capacity = io.github.neworangecatfish.btcf.config.BtcfConfig.nightmareEnabled() ? NIGHTMARE_MAX_XP : MAX_XP;
        }
    }

    public void setRegularXp(int v) { regularXp = v; changed(); }
    public void setDragonXp(int v) { dragonXp = v; changed(); }

    /** 0 to 10, at least 1 when anything is inside. Drives the model's fill height. */
    public static int visualLevel(int total) {
        return visualLevel(total, MAX_XP);
    }

    public static int visualLevel(int total, int capacity) {
        int v = (int) (MAX_VISUAL_LEVEL * (total / (float) capacity));
        return total > 0 && v == 0 ? 1 : v;
    }

    /** Comparator signal: 0 to 15. */
    public int comparatorSignal() {
        int total = totalXp();
        return (int) Math.floor(total / (float) capacity * 14.0F) + (total > 0 ? 1 : 0);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /**
     * The hopper path (BTW attemptToEjectXPIntoArcaneVessel): a hopper above pushes up to 20 points of regular experience per
     * step. Nothing goes in while the vessel is mechanically powered (it is tipping). Returns how many points were taken.
     * Dragon experience never comes through a hopper.
     */
    public int insertRegularXp(int amount, boolean mechanicallyPowered) {
        if (mechanicallyPowered || amount <= 0) return 0;
        refreshCapacity();
        int take = Math.min(Math.min(amount, SPILL_UNIT), capacity - totalXp());
        if (take <= 0) return 0;
        regularXp += take;
        changed();
        return take;
    }

    /** Takes up to the free room from an orb; removes the orb when it fit completely. Returns true when anything went in. */
    public boolean swallow(ExperienceOrb orb, boolean dragonOrb) {
        refreshCapacity();
        int room = capacity - totalXp();
        if (room <= 0) return false;
        int value = orb.getValue();
        // Orbs that merged carry a count (private field, saved as "Count"): the whole pile is worth value * count.
        net.minecraft.nbt.CompoundTag orbTag = orb.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        int count = Math.max(1, orbTag.getInt("Count"));
        int total = value * count;
        int add = Math.min(room, total);
        if (count > 1 && add < total) {
            add = (add / value) * value;   // only whole orbs of the pile go in
            if (add <= 0) return false;
            orbTag.putInt("Count", count - add / value);
            orb.load(orbTag);
        } else if (add >= total) {
            orb.discard();
        } else {
            setOrbValue(orb, total - add);
        }
        if (dragonOrb) dragonXp += add; else regularXp += add;
        changed();
        return true;
    }

    private static void setOrbValue(ExperienceOrb orb, int v) {
        orb.value = v;
    }

    /** One tilt step (powered): spills one orb of up to 20 points. Dragon experience first. */
    public void spillOne(ServerLevel level, Direction facing) {
        if (totalXp() <= 0) return;
        boolean dragon = dragonXp > 0;
        int n = Math.min(SPILL_UNIT, dragon ? dragonXp : regularXp);
        if (!dragon && isOutputBlocked(level, facing)) return;
        if (dragon) dragonXp -= n; else regularXp -= n;
        changed();
        BlockPos p = worldPosition;
        ExperienceOrb orb = new ExperienceOrb(level, p.getX() + 0.5 + facing.getStepX() * 0.5, p.getY() + 0.25, p.getZ() + 0.5 + facing.getStepZ() * 0.5, n);
        orb.setDeltaMovement(facing.getStepX() * 0.1, 0, facing.getStepZ() * 0.1);
        if (dragon) DragonXp.mark(orb);
        level.addFreshEntity(orb);
    }

    private boolean isOutputBlocked(ServerLevel level, Direction facing) {
        BlockState s = level.getBlockState(worldPosition.relative(facing));
        return !(s.isAir() || s.canBeReplaced()) && s.isSolid();
    }

    /** Drops everything as 20 point orbs (block broken). */
    public void ejectAll(ServerLevel level) {
        BlockPos p = worldPosition;
        int unit = capacity > MAX_XP ? NIGHTMARE_SPILL_UNIT : SPILL_UNIT;
        while (regularXp > 0) {
            int n = Math.min(unit, regularXp);
            regularXp -= n;
            level.addFreshEntity(new ExperienceOrb(level, p.getX() + 0.15 + level.random.nextDouble() * 0.7, p.getY() + 0.15 + level.random.nextDouble() * 0.7, p.getZ() + 0.15 + level.random.nextDouble() * 0.7, n));
        }
        while (dragonXp > 0) {
            int n = Math.min(unit, dragonXp);
            dragonXp -= n;
            ExperienceOrb orb = new ExperienceOrb(level, p.getX() + 0.15 + level.random.nextDouble() * 0.7, p.getY() + 0.15 + level.random.nextDouble() * 0.7, p.getZ() + 0.15 + level.random.nextDouble() * 0.7, n);
            DragonXp.mark(orb);
            level.addFreshEntity(orb);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcaneVesselBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || be.totalXp() <= 0) return;
        if (MechPower.isPowered(level, pos, state)) {
            Direction tilt = Direction.NORTH; // the vessel tips away from the side it is powered from
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (MechPower.isPoweredByAxleToSide(level, pos, d)) { tilt = d.getOpposite(); break; }
            }
            be.spillOne(sl, tilt);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("regXP", regularXp);
        tag.putInt("dragXP", dragonXp);
        tag.putInt("capXP", capacity);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        regularXp = tag.getInt("regXP");
        dragonXp = tag.getInt("dragXP");
        capacity = tag.contains("capXP") ? Math.max(MAX_XP, tag.getInt("capXP")) : MAX_XP;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        saveAdditional(t);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
