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
    public static final RegistryObject<EntityType<FireCreeper>> FIRE_CREEPER = ENTITIES.register("fire_creeper",
            () -> EntityType.Builder.of(FireCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).fireImmune().build("btcf:fire_creeper"));
    public static final RegistryObject<EntityType<BloodZombie>> BLOOD_ZOMBIE = ENTITIES.register("blood_zombie",
            () -> EntityType.Builder.of(BloodZombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("btcf:blood_zombie"));
    public static final RegistryObject<EntityType<NitroCreeper>> NITRO_CREEPER = ENTITIES.register("nitro_creeper",
            () -> EntityType.Builder.of(NitroCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:nitro_creeper"));
    public static final RegistryObject<EntityType<ObsidianCreeper>> OBSIDIAN_CREEPER = ENTITIES.register("obsidian_creeper",
            () -> EntityType.Builder.of(ObsidianCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:obsidian_creeper"));
    public static final RegistryObject<EntityType<LightningCreeper>> LIGHTNING_CREEPER = ENTITIES.register("lightning_creeper",
            () -> EntityType.Builder.of(LightningCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:lightning_creeper"));
    public static final RegistryObject<EntityType<GelCreeper>> GEL_CREEPER = ENTITIES.register("gel_creeper",
            () -> EntityType.Builder.of(GelCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:gel_creeper"));
    public static final RegistryObject<EntityType<ShadowZombie>> SHADOW_ZOMBIE = ENTITIES.register("shadow_zombie",
            () -> EntityType.Builder.of(ShadowZombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).fireImmune().build("btcf:shadow_zombie"));
    public static final RegistryObject<EntityType<ZombieImposter>> ZOMBIE_IMPOSTER = ENTITIES.register("zombie_imposter",
            () -> EntityType.Builder.of(ZombieImposter::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).fireImmune().build("btcf:zombie_imposter"));
    public static final RegistryObject<EntityType<FauxVillager>> FAUX_VILLAGER = ENTITIES.register("faux_villager",
            () -> EntityType.Builder.of(FauxVillager::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("btcf:faux_villager"));
    public static final RegistryObject<EntityType<DungCreeper>> DUNG_CREEPER = ENTITIES.register("dung_creeper",
            () -> EntityType.Builder.of(DungCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:dung_creeper"));
    public static final RegistryObject<EntityType<VoidCreeper>> VOID_CREEPER = ENTITIES.register("void_creeper",
            () -> EntityType.Builder.of(VoidCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(8).build("btcf:void_creeper"));
    public static final RegistryObject<EntityType<CreeperGhast>> CREEPER_GHAST = ENTITIES.register("creeper_ghast",
            () -> EntityType.Builder.of(CreeperGhast::new, MobCategory.MONSTER).sized(4.0F, 4.0F).clientTrackingRange(10).fireImmune().build("btcf:creeper_ghast"));
    public static final RegistryObject<EntityType<FireSpider>> FIRE_SPIDER = ENTITIES.register("fire_spider",
            () -> EntityType.Builder.of(FireSpider::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8).fireImmune().build("btcf:fire_spider"));
    public static final RegistryObject<EntityType<BlackWidow>> BLACK_WIDOW = ENTITIES.register("black_widow",
            () -> EntityType.Builder.of(BlackWidow::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8).build("btcf:black_widow"));
    public static final RegistryObject<EntityType<RadioactiveEnderman>> RADIOACTIVE_ENDERMAN = ENTITIES.register("radioactive_enderman",
            () -> EntityType.Builder.of(RadioactiveEnderman::new, MobCategory.MONSTER).sized(0.6F, 2.9F).clientTrackingRange(8).build("btcf:radioactive_enderman"));
    public static final RegistryObject<EntityType<StoneZombie>> STONE_ZOMBIE = ENTITIES.register("stone_zombie",
            () -> EntityType.Builder.of(StoneZombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).fireImmune().build("btcf:stone_zombie"));
    public static final RegistryObject<EntityType<Inferno>> INFERNO = ENTITIES.register("inferno",
            () -> EntityType.Builder.of(Inferno::new, MobCategory.MONSTER).sized(0.6F, 1.99F).clientTrackingRange(8).fireImmune().build("btcf:inferno"));
    public static final RegistryObject<EntityType<DrownedSkeleton>> DROWNED_SKELETON = ENTITIES.register("drowned_skeleton",
            () -> EntityType.Builder.of(DrownedSkeleton::new, MobCategory.MONSTER).sized(0.6F, 1.99F).clientTrackingRange(8).build("btcf:drowned_skeleton"));
    public static final RegistryObject<EntityType<ObsidianFish>> OBSIDIAN_FISH = ENTITIES.register("obsidian_fish",
            () -> EntityType.Builder.of(ObsidianFish::new, MobCategory.MONSTER).sized(0.4F, 0.3F).clientTrackingRange(8).fireImmune().build("btcf:obsidian_fish"));
    public static final RegistryObject<EntityType<MushWorm>> MUSH_WORM = ENTITIES.register("mush_worm",
            () -> EntityType.Builder.of(MushWorm::new, MobCategory.MONSTER).sized(0.4F, 0.3F).clientTrackingRange(8).build("btcf:mush_worm"));
    public static final RegistryObject<EntityType<BlackHole>> BLACK_HOLE = ENTITIES.register("black_hole",
            () -> EntityType.Builder.<BlackHole>of(BlackHole::new, MobCategory.MISC).sized(1.2F, 1.2F).fireImmune()
                    .clientTrackingRange(10).updateInterval(3).build("btcf:black_hole"));
    public static final RegistryObject<EntityType<SpiderWebProjectile>> SPIDER_WEB = ENTITIES.register("spider_web",
            () -> EntityType.Builder.<SpiderWebProjectile>of(SpiderWebProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(10).build("btcf:spider_web"));

    /** The milk and chocolate milk puddles are the spec blocks {@code milk_fluid} and {@code chocolate_milk_fluid} (BTW MilkBlock). */
    public static Block milkPuddle() {
        return io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("milk_fluid");
    }

    public static BlockBehaviour.Properties puddleProperties(BlockBehaviour.Properties p) {
        return p.strength(0.0F, 0.0F).sound(SoundType.SLIME_BLOCK).noOcclusion().replaceable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    // egg colours from data/mobs.json entity_registry (1841177 / 6770483 and 1847581 / 1775889)
    public static final RegistryObject<Item> DIRE_WOLF_EGG = EGGS.register("dire_wolf_spawn_egg",
            () -> new ForgeSpawnEggItem(DIRE_WOLF, 1841177, 6770483, new Item.Properties()));
    public static final RegistryObject<Item> JUNGLE_SPIDER_EGG = EGGS.register("jungle_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(JUNGLE_SPIDER, 1847581, 1775889, new Item.Properties()));

    // Nightmare Mode mobs: egg colours are ours
    public static final RegistryObject<Item> FIRE_CREEPER_EGG = EGGS.register("fire_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(FIRE_CREEPER, 0x8B1A00, 0xFF7B00, new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_ZOMBIE_EGG = EGGS.register("blood_zombie_spawn_egg",
            () -> new ForgeSpawnEggItem(BLOOD_ZOMBIE, 0x4A0000, 0x9B1C1C, new Item.Properties()));

    public static final RegistryObject<Item> NITRO_CREEPER_EGG = EGGS.register("nitro_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(NITRO_CREEPER, 0x2B2B2B, 0xE8E800, new Item.Properties()));
    public static final RegistryObject<Item> OBSIDIAN_CREEPER_EGG = EGGS.register("obsidian_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(OBSIDIAN_CREEPER, 0x1B1033, 0x5B2D8E, new Item.Properties()));
    public static final RegistryObject<Item> LIGHTNING_CREEPER_EGG = EGGS.register("lightning_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(LIGHTNING_CREEPER, 0x1E3A5F, 0x9FD8FF, new Item.Properties()));
    public static final RegistryObject<Item> GEL_CREEPER_EGG = EGGS.register("gel_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(GEL_CREEPER, 0x3FA53F, 0xB6F5B6, new Item.Properties()));

    public static final RegistryObject<Item> SHADOW_ZOMBIE_EGG = EGGS.register("shadow_zombie_spawn_egg",
            () -> new ForgeSpawnEggItem(SHADOW_ZOMBIE, 0x101018, 0x6B3FA0, new Item.Properties()));

    public static final RegistryObject<Item> ZOMBIE_IMPOSTER_EGG = EGGS.register("zombie_imposter_spawn_egg",
            () -> new ForgeSpawnEggItem(ZOMBIE_IMPOSTER, 0x3C5A3A, 0xC9A66B, new Item.Properties()));
    public static final RegistryObject<Item> FAUX_VILLAGER_EGG = EGGS.register("faux_villager_spawn_egg",
            () -> new ForgeSpawnEggItem(FAUX_VILLAGER, 0x4287F5, 0xDDED2D, new Item.Properties()));

    public static final RegistryObject<Item> VOID_CREEPER_EGG = EGGS.register("void_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(VOID_CREEPER, 0x0B0B14, 0x5A2A8C, new Item.Properties()));
    public static final RegistryObject<Item> CREEPER_GHAST_EGG = EGGS.register("creeper_ghast_spawn_egg",
            () -> new ForgeSpawnEggItem(CREEPER_GHAST, 0x5E8C4A, 0x1B1B1B, new Item.Properties()));
    public static final RegistryObject<Item> FIRE_SPIDER_EGG = EGGS.register("fire_spider_spawn_egg",
            () -> new ForgeSpawnEggItem(FIRE_SPIDER, 0x342D27, 0xE5521A, new Item.Properties()));
    public static final RegistryObject<Item> BLACK_WIDOW_EGG = EGGS.register("black_widow_spawn_egg",
            () -> new ForgeSpawnEggItem(BLACK_WIDOW, 0x0A0A0A, 0xB01818, new Item.Properties()));
    public static final RegistryObject<Item> RADIOACTIVE_ENDERMAN_EGG = EGGS.register("radioactive_enderman_spawn_egg",
            () -> new ForgeSpawnEggItem(RADIOACTIVE_ENDERMAN, 0x1C3A1C, 0x6EE05A, new Item.Properties()));
    public static final RegistryObject<Item> OBSIDIAN_FISH_EGG = EGGS.register("obsidian_fish_spawn_egg",
            () -> new ForgeSpawnEggItem(OBSIDIAN_FISH, 0x1B1229, 0x4B2A6E, new Item.Properties()));
    public static final RegistryObject<Item> MUSH_WORM_EGG = EGGS.register("mush_worm_spawn_egg",
            () -> new ForgeSpawnEggItem(MUSH_WORM, 0x8B1A1A, 0xE8D8C0, new Item.Properties()));
    public static final RegistryObject<Item> STONE_ZOMBIE_EGG = EGGS.register("stone_zombie_spawn_egg",
            () -> new ForgeSpawnEggItem(STONE_ZOMBIE, 0x6B6B6B, 0x3A3A3A, new Item.Properties()));
    public static final RegistryObject<Item> DUNG_CREEPER_EGG = EGGS.register("dung_creeper_spawn_egg",
            () -> new ForgeSpawnEggItem(DUNG_CREEPER, 0x4A3520, 0x2A1C0E, new Item.Properties()));

    public static final RegistryObject<Item> INFERNO_EGG = EGGS.register("inferno_spawn_egg",
            () -> new ForgeSpawnEggItem(INFERNO, 0x3B1A0B, 0xFF8A1F, new Item.Properties()));
    public static final RegistryObject<Item> DROWNED_SKELETON_EGG = EGGS.register("drowned_skeleton_spawn_egg",
            () -> new ForgeSpawnEggItem(DROWNED_SKELETON, 0x6E8A8C, 0x2F4B52, new Item.Properties()));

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
            event.accept(FIRE_CREEPER_EGG);
            event.accept(BLOOD_ZOMBIE_EGG);
            event.accept(SHADOW_ZOMBIE_EGG);
            event.accept(ZOMBIE_IMPOSTER_EGG);
            event.accept(FAUX_VILLAGER_EGG);
            event.accept(DUNG_CREEPER_EGG);
            event.accept(VOID_CREEPER_EGG);
            event.accept(CREEPER_GHAST_EGG);
            event.accept(FIRE_SPIDER_EGG);
            event.accept(BLACK_WIDOW_EGG);
            event.accept(RADIOACTIVE_ENDERMAN_EGG);
            event.accept(STONE_ZOMBIE_EGG);
            event.accept(INFERNO_EGG);
            event.accept(DROWNED_SKELETON_EGG);
            event.accept(OBSIDIAN_FISH_EGG);
            event.accept(MUSH_WORM_EGG);
            event.accept(NITRO_CREEPER_EGG);
            event.accept(OBSIDIAN_CREEPER_EGG);
            event.accept(LIGHTNING_CREEPER_EGG);
            event.accept(GEL_CREEPER_EGG);
        }
    }
}
