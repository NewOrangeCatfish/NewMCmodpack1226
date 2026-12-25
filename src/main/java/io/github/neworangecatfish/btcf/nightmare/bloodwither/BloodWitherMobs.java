package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity types, spawn eggs and the Blood Bones block of the Bloodwither fight, kept out of the shared mob registry. */
public final class BloodWitherMobs {
    private BloodWitherMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);

    public static final RegistryObject<EntityType<BloodWither>> BLOOD_WITHER = ENTITIES.register("blood_wither",
            () -> EntityType.Builder.of(BloodWither::new, MobCategory.MONSTER).fireImmune().immuneTo(Blocks.WITHER_ROSE)
                    .sized(0.9F, 3.5F).clientTrackingRange(10).build("btcf:blood_wither"));
    public static final RegistryObject<EntityType<WitherMinion>> WITHER_MINION = ENTITIES.register("wither_minion",
            () -> EntityType.Builder.of(WitherMinion::new, MobCategory.MONSTER).sized(1.4F, 2.7F).clientTrackingRange(10).build("btcf:wither_minion"));
    public static final RegistryObject<EntityType<FallingChicken>> FALLING_CHICKEN = ENTITIES.register("falling_chicken",
            () -> EntityType.Builder.of(FallingChicken::new, MobCategory.MISC).sized(0.4F, 0.7F).clientTrackingRange(10).build("btcf:falling_chicken"));

    public static final RegistryObject<Item> BLOOD_WITHER_EGG = ITEMS.register("blood_wither_spawn_egg",
            () -> new ForgeSpawnEggItem(BLOOD_WITHER, 0x2B0000, 0x9B1B1B, new Item.Properties()));
    public static final RegistryObject<Item> WITHER_MINION_EGG = ITEMS.register("wither_minion_spawn_egg",
            () -> new ForgeSpawnEggItem(WITHER_MINION, 0x3A3A3A, 0x8C1C1C, new Item.Properties()));

    /** The body of the ritual (Nightmare Mode "Blood Bones", hardness 4, rock). */
    public static final RegistryObject<Block> BLOOD_BONES = BLOCKS.register("nm_blood_bones",
            () -> new Block(BlockBehaviour.Properties.of().strength(4.0F, 6.0F).sound(SoundType.BONE_BLOCK)));
    public static final RegistryObject<Item> BLOOD_BONES_ITEM = ITEMS.register("nm_blood_bones",
            () -> new BlockItem(BLOOD_BONES.get(), new Item.Properties()));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        bus.addListener(BloodWitherMobs::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(BLOOD_WITHER_EGG);
            event.accept(WITHER_MINION_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(BLOOD_BONES_ITEM);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Events {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(BLOOD_WITHER.get(), BloodWither.createAttributes().build());
            event.put(WITHER_MINION.get(), WitherMinion.createAttributes().build());
            event.put(FALLING_CHICKEN.get(), FallingChicken.createAttributes().build());
        }
    }
}
