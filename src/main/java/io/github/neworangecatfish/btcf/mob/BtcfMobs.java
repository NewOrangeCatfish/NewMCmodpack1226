package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Entity types and spawn eggs of the BTW mobs. */
public final class BtcfMobs {
    private BtcfMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    public static final RegistryObject<EntityType<DireWolf>> DIRE_WOLF = ENTITIES.register("dire_wolf",
            () -> EntityType.Builder.of(DireWolf::new, MobCategory.MONSTER).sized(0.9F, 1.2F).clientTrackingRange(8).build("btcf:dire_wolf"));
    public static final RegistryObject<EntityType<JungleSpider>> JUNGLE_SPIDER = ENTITIES.register("jungle_spider",
            () -> EntityType.Builder.of(JungleSpider::new, MobCategory.MONSTER).sized(0.7F, 0.5F).clientTrackingRange(8).build("btcf:jungle_spider"));
    public static final RegistryObject<EntityType<SpiderWebProjectile>> SPIDER_WEB = ENTITIES.register("spider_web",
            () -> EntityType.Builder.<SpiderWebProjectile>of(SpiderWebProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(10).build("btcf:spider_web"));

    private static BlockBehaviour.Properties puddle() {
        return BlockBehaviour.Properties.of().strength(0.0F, 0.0F).sound(SoundType.SLIME_BLOCK).noOcclusion().replaceable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    public static final RegistryObject<Block> MILK_PUDDLE = BLOCKS.register("milk_puddle", () -> new MilkPuddleBlock(puddle()));
    public static final RegistryObject<Block> CHOCOLATE_MILK_PUDDLE = BLOCKS.register("chocolate_milk_puddle", () -> new MilkPuddleBlock(puddle()));

    // egg colours from data/mobs.json entity_registry (1841177 / 6770483 and 1847581 / 1775889)
    public static final RegistryObject<Item> DIRE_WOLF_EGG = EGGS.register("dire_wolf_spawn_egg",
            () -> new ForgeSpawnEggItem(DIRE_WOLF, 1841177, 6770483, new Item.Properties()));
    public static final RegistryObject<Item> JUNGLE_SPIDER_EGG = EGGS.register("jungle_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(JUNGLE_SPIDER, 1847581, 1775889, new Item.Properties()));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        EGGS.register(bus);
        bus.addListener(BtcfMobs::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(DIRE_WOLF_EGG);
            event.accept(JUNGLE_SPIDER_EGG);
        }
    }
}
