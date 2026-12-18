package io.github.neworangecatfish.btcf.difficulty;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** World-level difficulty mode, stored once in the overworld's data storage. */
public class DifficultyData extends SavedData {
    private static final String NAME = "btcf_difficulty";
    private String modeId;

    public DifficultyData() {
        this.modeId = DifficultyModes.get().byIdOrDefault(BtcfConfig.DEFAULT_DIFFICULTY.get()).id();
    }

    public static DifficultyData load(CompoundTag tag) {
        DifficultyData d = new DifficultyData();
        d.modeId = DifficultyModes.get().byIdOrDefault(tag.getString("Difficulty")).id();
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("Difficulty", modeId);
        return tag;
    }

    public static DifficultyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(DifficultyData::load, DifficultyData::new, NAME);
    }

    public static DifficultyMode current(MinecraftServer server) {
        if (server == null) {
            return DifficultyModes.get().defaultMode();
        }
        return DifficultyModes.get().byIdOrDefault(get(server).modeId);
    }

    public void set(DifficultyMode mode) {
        this.modeId = mode.id();
        setDirty();
    }
}
