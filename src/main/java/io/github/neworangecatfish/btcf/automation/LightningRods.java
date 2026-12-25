package io.github.neworangecatfish.btcf.automation;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/**
 * Lightning is drawn to the nearest BTW lightning rod that sees the sky (within 128 blocks sideways), like the vanilla rod.
 * Each level keeps the positions of its rods in saved data, so a strike needs no world scan. The idea is vanilla's; BTW CE
 * does this in patched vanilla code that is not in the sources, so the range is a guess. (inferred)
 */
public final class LightningRods extends SavedData {
    public static final int RANGE = 128;
    /** Tests run underground and cannot see the sky; they switch this off. */
    public static volatile boolean requireSky = true;

    private static final String KEY = "btcf_lightning_rods";
    private static final String REDIRECTED = "btcf_rod_redirected";

    private final Set<Long> rods = new HashSet<>();

    public static LightningRods get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(LightningRods::load, LightningRods::new, KEY);
    }

    private static LightningRods load(CompoundTag tag) {
        LightningRods r = new LightningRods();
        for (Tag t : tag.getList("rods", Tag.TAG_LONG)) r.rods.add(((LongTag) t).getAsLong());
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (long l : rods) list.add(LongTag.valueOf(l));
        tag.put("rods", list);
        return tag;
    }

    public void add(BlockPos pos) {
        if (rods.add(pos.asLong())) setDirty();
    }

    public void remove(BlockPos pos) {
        if (rods.remove(pos.asLong())) setDirty();
    }

    public int size() {
        return rods.size();
    }

    /** The rod the strike near {@code strike} is drawn to: nearest sideways, must still be a lightning rod, and see the sky. */
    public Optional<BlockPos> find(ServerLevel level, BlockPos strike) {
        BlockPos best = null;
        double bestDist = (double) RANGE * RANGE;
        Set<Long> gone = new HashSet<>();
        for (long l : rods) {
            BlockPos p = BlockPos.of(l);
            double dx = p.getX() - strike.getX(), dz = p.getZ() - strike.getZ();
            double d = dx * dx + dz * dz;
            if (d > bestDist || !level.isLoaded(p)) continue;
            if (!(level.getBlockState(p).getBlock() instanceof LightningRodBlock)) {
                gone.add(l);
                continue;
            }
            if (requireSky && !level.canSeeSky(p.above())) continue;
            best = p;
            bestDist = d;
        }
        if (!gone.isEmpty()) {
            rods.removeAll(gone);
            setDirty();
        }
        return Optional.ofNullable(best);
    }

    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof LightningBolt bolt)) return;
        if (bolt.getPersistentData().getBoolean(REDIRECTED)) return;
        bolt.getPersistentData().putBoolean(REDIRECTED, true);
        get(level).find(level, bolt.blockPosition()).ifPresent(rod -> bolt.setPos(Vec3.atBottomCenterOf(rod.above())));
    }
}
