package io.github.neworangecatfish.btcf.worldgen_gate;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Registers the world-gen gate placement modifier type {@code btcf:dragon_defeated}. */
public final class Registration {
    private Registration() {}

    public static final DeferredRegister<PlacementModifierType<?>> TYPES =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, BtcfInfo.MOD_ID);
    public static final RegistryObject<PlacementModifierType<DragonDefeatedFilter>> TYPE =
            TYPES.register("dragon_defeated", () -> () -> DragonDefeatedFilter.CODEC);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }
}
