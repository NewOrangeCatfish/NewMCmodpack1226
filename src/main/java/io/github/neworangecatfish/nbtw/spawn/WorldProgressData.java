package io.github.neworangecatfish.nbtw.spawn;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World milestones that widen the hardcore spawn ring: Nether reached, Wither summoned, End reached. */
public class WorldProgressData extends SavedData {
    private static final String NAME = "nbtw_progress";
    public boolean netherReached;
    public boolean witherSummoned;
    public boolean endReached;

    public static WorldProgressData load(CompoundTag t) {
        WorldProgressData d = new WorldProgressData();
        d.netherReached = t.getBoolean("Nether");
        d.witherSummoned = t.getBoolean("Wither");
        d.endReached = t.getBoolean("End");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("Nether", netherReached);
        t.putBoolean("Wither", witherSummoned);
        t.putBoolean("End", endReached);
        return t;
    }

    public static WorldProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorldProgressData::load, WorldProgressData::new, NAME);
    }
}
