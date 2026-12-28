package io.github.neworangecatfish.btcf.spawn;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World milestones that widen the hardcore spawn ring: Nether reached, Wither summoned, End reached. */
public class WorldProgressData extends SavedData {
    private static final String NAME = "btcf_progress";
    public boolean netherReached;
    public boolean witherSummoned;
    public boolean endReached;
    /** The Ender Dragon has been killed (Nightmare Mode post-dragon stage). */
    public boolean dragonDefeated;
    /** A donkey has been in the End (see {@code endfight.DonkeyEgg}). */
    public boolean donkeyReachedEnd;
    /** The one extra dragon egg that the donkey earns has been laid. */
    public boolean donkeyEggLaid;
    /** Overworld day time at which the hardmode begins, set when the first Nether portal is lit; -1 while no portal was lit. */
    public long hardmodeAt = -1L;
    /** Days left that were last announced in chat (so a reload does not repeat a warning); 0 none yet. */
    public int hardmodeWarned;

    public static WorldProgressData load(CompoundTag t) {
        WorldProgressData d = new WorldProgressData();
        d.netherReached = t.getBoolean("Nether");
        d.witherSummoned = t.getBoolean("Wither");
        d.endReached = t.getBoolean("End");
        d.dragonDefeated = t.getBoolean("DragonDefeated");
        d.donkeyReachedEnd = t.getBoolean("DonkeyInEnd");
        d.donkeyEggLaid = t.getBoolean("DonkeyEggLaid");
        d.hardmodeAt = t.contains("HardmodeAt") ? t.getLong("HardmodeAt") : -1L;
        d.hardmodeWarned = t.getInt("HardmodeWarned");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putBoolean("Nether", netherReached);
        t.putBoolean("Wither", witherSummoned);
        t.putBoolean("End", endReached);
        t.putBoolean("DragonDefeated", dragonDefeated);
        t.putBoolean("DonkeyInEnd", donkeyReachedEnd);
        t.putBoolean("DonkeyEggLaid", donkeyEggLaid);
        t.putLong("HardmodeAt", hardmodeAt);
        t.putInt("HardmodeWarned", hardmodeWarned);
        return t;
    }

    public static WorldProgressData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(WorldProgressData::load, WorldProgressData::new, NAME);
    }
}
