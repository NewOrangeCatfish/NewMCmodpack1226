package io.github.neworangecatfish.btcf.nightmare.glitch;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity type, spawn egg and wiring of the Glitch Creeper, kept out of the shared mob registry. */
public final class GlitchMobs {
    private GlitchMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    public static final RegistryObject<EntityType<GlitchCreeper>> GLITCH_CREEPER = ENTITIES.register("glitch_creeper",
            () -> EntityType.Builder.of(GlitchCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:glitch_creeper"));
    public static final RegistryObject<Item> GLITCH_CREEPER_EGG = EGGS.register("glitch_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(GLITCH_CREEPER, 0x27BA40, 0xFF00DD, new Item.Properties()));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        EGGS.register(bus);
        bus.addListener(GlitchMobs::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(GLITCH_CREEPER_EGG);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Events {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(GLITCH_CREEPER.get(), GlitchCreeper.createAttributes().build());
        }

        @SubscribeEvent
        public static void placement(SpawnPlacementRegisterEvent event) {
            event.register(GLITCH_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    GlitchCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }
}
