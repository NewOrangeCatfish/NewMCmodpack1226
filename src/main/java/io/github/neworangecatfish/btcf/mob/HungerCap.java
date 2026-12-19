package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Per-animal state: hunger and the wolf infection countdown (-1 = not infected). Saved with the entity. */
public final class HungerCap {
    public static final Capability<HungerCap> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});
    public static final ResourceLocation ID = new ResourceLocation(BtcfInfo.MOD_ID, "animal_state");

    public final AnimalHunger hunger = new AnimalHunger();
    public int infection = -1;
    /** False until the first tick gives the countdown its random start. */
    public boolean initialized;
    /** Hunger level whose speed modifier is currently applied, -1 = none applied yet (so a loaded animal gets it re-applied). */
    public int appliedLevel = -1;
    /** Level last sent to clients for the skin (a hunting wild wolf shows the starving skin), -1 = none sent yet. Not saved. */
    public int visualLevel = -1;

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Level", hunger.level());
        t.putInt("Countdown", hunger.countdown());
        t.putInt("Healing", hunger.healing());
        t.putInt("Infection", infection);
        t.putBoolean("Init", initialized);
        return t;
    }

    void load(CompoundTag t) {
        hunger.load(t.getInt("Level"), t.contains("Countdown") ? t.getInt("Countdown") : AnimalHunger.FULL_HUNGER_COUNT,
                t.contains("Healing") ? t.getInt("Healing") : AnimalHunger.HEALING_PERIOD);
        infection = t.contains("Infection") ? t.getInt("Infection") : -1;
        initialized = t.getBoolean("Init");
    }

    public static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final HungerCap cap = new HungerCap();
        private final LazyOptional<HungerCap> optional = LazyOptional.of(() -> cap);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> c, @Nullable Direction side) {
            return CAPABILITY.orEmpty(c, optional);
        }

        @Override
        public CompoundTag serializeNBT() { return cap.save(); }

        @Override
        public void deserializeNBT(CompoundTag nbt) { cap.load(nbt); }
    }
}
