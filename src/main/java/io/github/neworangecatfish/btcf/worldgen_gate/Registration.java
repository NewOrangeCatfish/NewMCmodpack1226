package io.github.neworangecatfish.btcf.worldgen_gate;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Registers the structure placement type {@code btcf:dragon_defeated_spread} and the placement modifier {@code btcf:dragon_defeated}. */
public final class Registration {
    private Registration() {}

    public static final DeferredRegister<StructurePlacementType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, BtcfInfo.MOD_ID);
    public static final RegistryObject<StructurePlacementType<DragonLairPlacement>> TYPE =
            TYPES.register("dragon_defeated_spread", () -> () -> DragonLairPlacement.CODEC);

    public static final DeferredRegister<PlacementModifierType<?>> FILTER_TYPES =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, BtcfInfo.MOD_ID);
    public static final RegistryObject<PlacementModifierType<DragonDefeatedFilter>> FILTER_TYPE =
            FILTER_TYPES.register("dragon_defeated", () -> () -> DragonDefeatedFilter.CODEC);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FILTER_TYPES.register(bus);
    }
}
