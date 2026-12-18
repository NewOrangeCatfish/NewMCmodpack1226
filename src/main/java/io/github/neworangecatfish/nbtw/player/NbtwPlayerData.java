package io.github.neworangecatfish.nbtw.player;

import io.github.neworangecatfish.nbtw.NbtwInfo;
import io.github.neworangecatfish.nbtw.core.gloom.GloomModel;
import io.github.neworangecatfish.nbtw.core.hunger.HungerModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Per-player state of the M1 rules: hunger (0 to 60 scale), gloom, status levels and hardcore spawn bookkeeping. */
public class NbtwPlayerData implements INBTSerializable<CompoundTag> {
    public static final Capability<NbtwPlayerData> CAP = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation KEY = new ResourceLocation(NbtwInfo.MOD_ID, "player_data");

    public final HungerModel hunger = new HungerModel();
    public final GloomModel gloom = new GloomModel();
    /** True once the hunger model holds real values (converted from the vanilla food data or loaded from a save). */
    public boolean hungerInitialized;
    /** Levels in {@link io.github.neworangecatfish.nbtw.core.status.StatusCategory} order: gloom, hunger, health, fat. */
    public final int[] levels = new int[4];

    // hardcore spawn bookkeeping
    public long lastAssignTime;
    public boolean hasSpawn;
    public String spawnDimension = "";
    public double spawnX, spawnY, spawnZ;
    /** Food level at the moment of the last death, used by the soft respawn penalty. -1 when unknown. */
    public int foodAtDeath = -1;
    public boolean spawnInitDone;

    @Nullable
    public static NbtwPlayerData get(Player player) {
        return player.getCapability(CAP).resolve().orElse(null);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("HungerInit", hungerInitialized);
        t.putInt("Food", hunger.food());
        t.putFloat("Saturation", hunger.saturation());
        t.putFloat("Exhaustion", hunger.exhaustion());
        t.putInt("RegenTimer", hunger.regenTimer());
        t.putInt("TimeTimer", hunger.timeTimer());
        t.putInt("GloomLevel", gloom.level());
        t.putInt("GloomCounter", gloom.counter());
        t.putLong("LastAssignTime", lastAssignTime);
        t.putBoolean("HasSpawn", hasSpawn);
        t.putString("SpawnDim", spawnDimension);
        t.putDouble("SpawnX", spawnX);
        t.putDouble("SpawnY", spawnY);
        t.putDouble("SpawnZ", spawnZ);
        t.putInt("FoodAtDeath", foodAtDeath);
        t.putBoolean("SpawnInitDone", spawnInitDone);
        return t;
    }

    @Override
    public void deserializeNBT(CompoundTag t) {
        hungerInitialized = t.getBoolean("HungerInit");
        hunger.restore(t.getInt("Food"), t.getFloat("Saturation"), t.getFloat("Exhaustion"),
                t.getInt("RegenTimer"), t.getInt("TimeTimer"));
        gloom.restore(t.getInt("GloomLevel"), t.getInt("GloomCounter"));
        lastAssignTime = t.getLong("LastAssignTime");
        hasSpawn = t.getBoolean("HasSpawn");
        spawnDimension = t.getString("SpawnDim");
        spawnX = t.getDouble("SpawnX");
        spawnY = t.getDouble("SpawnY");
        spawnZ = t.getDouble("SpawnZ");
        foodAtDeath = t.contains("FoodAtDeath") ? t.getInt("FoodAtDeath") : -1;
        spawnInitDone = t.getBoolean("SpawnInitDone");
    }

    /** Copies everything that must survive a death. */
    public void copySpawnFrom(NbtwPlayerData o) {
        lastAssignTime = o.lastAssignTime;
        hasSpawn = o.hasSpawn;
        spawnDimension = o.spawnDimension;
        spawnX = o.spawnX;
        spawnY = o.spawnY;
        spawnZ = o.spawnZ;
        spawnInitDone = o.spawnInitDone;
    }

    /** Copies hunger and gloom (used when the player is cloned without dying). */
    public void copyBodyFrom(NbtwPlayerData o) {
        hunger.restore(o.hunger.food(), o.hunger.saturation(), o.hunger.exhaustion(),
                o.hunger.regenTimer(), o.hunger.timeTimer());
        hungerInitialized = o.hungerInitialized;
        gloom.restore(o.gloom.level(), o.gloom.counter());
    }

    /** Capability provider attached to every player. */
    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final NbtwPlayerData data = new NbtwPlayerData();
        private final LazyOptional<NbtwPlayerData> opt = LazyOptional.of(() -> data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return CAP.orEmpty(cap, opt);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.serializeNBT();
        }

        @Override
        public void deserializeNBT(CompoundTag nbt) {
            data.deserializeNBT(nbt);
        }

        public void invalidate() {
            opt.invalidate();
        }
    }
}
