package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.gloom.GloomModel;
import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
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
public class BtcfPlayerData implements INBTSerializable<CompoundTag> {
    public static final Capability<BtcfPlayerData> CAP = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation KEY = new ResourceLocation(BtcfInfo.MOD_ID, "player_data");

    public final HungerModel hunger = new HungerModel();
    public final GloomModel gloom = new GloomModel();
    /** True once the hunger model holds real values (converted from the vanilla food data or loaded from a save). */
    public boolean hungerInitialized;
    /** Levels in {@link io.github.neworangecatfish.btcf.core.status.StatusCategory} order: gloom, hunger, health, fat. */
    public final int[] levels = new int[4];
    /** Server side, not saved: the fat steps last sent for the hunger bar; -1 so a new or cloned player is always told. */
    public int sentFatSteps = -1;
    /** The same for the food points on that bar. */
    public int sentBarFood = -1;

    // hardcore spawn bookkeeping
    public long lastAssignTime;
    public boolean hasSpawn;
    public String spawnDimension = "";
    public double spawnX, spawnY, spawnZ;
    /** Food level at the moment of the last death, used by the soft respawn penalty. -1 when unknown. */
    public int foodAtDeath = -1;
    public boolean spawnInitDone;

    /** The book in the guide slot (left of the inventory). It is not part of the inventory, so a death does not drop it. */
    public net.minecraft.world.item.ItemStack guideBook = net.minecraft.world.item.ItemStack.EMPTY;
    /** The starter guide was handed out once (so a player who removes it does not get another at every login). */
    public boolean guideGiven;

    @Nullable
    public static BtcfPlayerData get(Player player) {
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
        t.putBoolean("GuideGiven", guideGiven);
        if (!guideBook.isEmpty()) {
            t.put("GuideBook", guideBook.save(new CompoundTag()));
        }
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
        guideGiven = t.getBoolean("GuideGiven");
        guideBook = t.contains("GuideBook") ? net.minecraft.world.item.ItemStack.of(t.getCompound("GuideBook")) : net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** Copies everything that must survive a death. */
    public void copySpawnFrom(BtcfPlayerData o) {
        lastAssignTime = o.lastAssignTime;
        hasSpawn = o.hasSpawn;
        spawnDimension = o.spawnDimension;
        spawnX = o.spawnX;
        spawnY = o.spawnY;
        spawnZ = o.spawnZ;
        spawnInitDone = o.spawnInitDone;
    }

    /** Copies the guide slot and the "given" flag. Runs on every clone, death included: the guide book is never lost. */
    public void copyGuideFrom(BtcfPlayerData o) {
        guideBook = o.guideBook.copy();
        guideGiven = o.guideGiven;
    }

    /** Copies hunger and gloom (used when the player is cloned without dying). */
    public void copyBodyFrom(BtcfPlayerData o) {
        hunger.restore(o.hunger.food(), o.hunger.saturation(), o.hunger.exhaustion(),
                o.hunger.regenTimer(), o.hunger.timeTimer());
        hungerInitialized = o.hungerInitialized;
        gloom.restore(o.gloom.level(), o.gloom.counter());
    }

    /** Capability provider attached to every player. */
    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final BtcfPlayerData data = new BtcfPlayerData();
        private final LazyOptional<BtcfPlayerData> opt = LazyOptional.of(() -> data);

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
