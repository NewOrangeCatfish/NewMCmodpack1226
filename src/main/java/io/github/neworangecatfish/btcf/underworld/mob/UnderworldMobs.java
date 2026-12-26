package io.github.neworangecatfish.btcf.underworld.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.BossTrophyItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Underworld's own creatures, what they drop, and their eggs. */
public final class UnderworldMobs {
    private UnderworldMobs() {
    }

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    public static final RegistryObject<EntityType<FlowerZombie>> FLOWER_ZOMBIE = ENTITIES.register("nm_flower_zombie",
            () -> EntityType.Builder.<FlowerZombie>of(FlowerZombie::new, MobCategory.MONSTER).sized(0.6F, 1.95F).fireImmune()
                    .clientTrackingRange(8).build("btcf:nm_flower_zombie"));
    public static final RegistryObject<EntityType<FlowerSkeleton>> FLOWER_SKELETON = ENTITIES.register("nm_flower_skeleton",
            () -> EntityType.Builder.<FlowerSkeleton>of(FlowerSkeleton::new, MobCategory.MONSTER).sized(0.6F, 1.99F)
                    .clientTrackingRange(8).build("btcf:nm_flower_skeleton"));
    public static final RegistryObject<EntityType<FlowerCreeper>> FLOWER_CREEPER = ENTITIES.register("nm_flower_creeper",
            () -> EntityType.Builder.<FlowerCreeper>of(FlowerCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F)
                    .clientTrackingRange(8).build("btcf:nm_flower_creeper"));
    public static final RegistryObject<EntityType<BlightGrub>> BLIGHT_GRUB = ENTITIES.register("nm_blight_grub",
            () -> EntityType.Builder.<BlightGrub>of(BlightGrub::new, MobCategory.MONSTER).sized(1.1F, 0.5F)
                    .clientTrackingRange(8).build("btcf:nm_blight_grub"));
    public static final RegistryObject<EntityType<VoidSquid>> VOID_SQUID = ENTITIES.register("nm_void_squid",
            () -> EntityType.Builder.<VoidSquid>of(VoidSquid::new, MobCategory.MONSTER).sized(0.95F, 0.95F)
                    .clientTrackingRange(8).build("btcf:nm_void_squid"));
    public static final RegistryObject<EntityType<AwakenedWither>> AWAKENED_WITHER = ENTITIES.register("nm_awakened_wither",
            () -> EntityType.Builder.<AwakenedWither>of(AwakenedWither::new, MobCategory.MONSTER).sized(0.9F, 3.5F).fireImmune()
                    .clientTrackingRange(10).build("btcf:nm_awakened_wither"));
    public static final RegistryObject<Item> AWAKENED_STAR = ITEMS.register("nm_awakened_star",
            () -> new BossTrophyItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON).fireResistant()) {
                @Override
                public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                    return true;
                }
            });
    public static final RegistryObject<EntityType<PollenCloud>> POLLEN_CLOUD = ENTITIES.register("nm_pollen_cloud",
            () -> EntityType.Builder.<PollenCloud>of(PollenCloud::new, MobCategory.MISC).sized(0.1F, 0.1F).fireImmune()
                    .clientTrackingRange(5).updateInterval(20).build("btcf:nm_pollen_cloud"));
    public static final RegistryObject<EntityType<SporeArrow>> SPORE_ARROW = ENTITIES.register("nm_spore_arrow",
            () -> EntityType.Builder.<SporeArrow>of(SporeArrow::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).updateInterval(20).build("btcf:nm_spore_arrow"));

    public static final RegistryObject<Item> BLOOM_POLLEN = ITEMS.register("nm_bloom_pollen", () -> new Item(new Item.Properties()));
    // hunger in half shanks as BTW counts them; the food rules triple it like any other food
    public static final RegistryObject<Item> RAW_GRUB_MEAT = ITEMS.register("nm_raw_grub_meat", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(2).saturationMod(0.1F).meat()
                    .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 1200, 0), 0.5F).build())));
    public static final RegistryObject<Item> COOKED_GRUB_MEAT = ITEMS.register("nm_cooked_grub_meat", () -> new Item(
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationMod(0.5F).meat().build())));

    public static final RegistryObject<Item> FLOWER_ZOMBIE_EGG = egg("nm_flower_zombie_spawn_egg", FLOWER_ZOMBIE, 0x3F7A3A, 0xE5D54A);
    public static final RegistryObject<Item> FLOWER_SKELETON_EGG = egg("nm_flower_skeleton_spawn_egg", FLOWER_SKELETON, 0xBDBDBD, 0xE5D54A);
    public static final RegistryObject<Item> FLOWER_CREEPER_EGG = egg("nm_flower_creeper_spawn_egg", FLOWER_CREEPER, 0xA9C83C, 0xF2F0A0);
    public static final RegistryObject<Item> BLIGHT_GRUB_EGG = egg("nm_blight_grub_spawn_egg", BLIGHT_GRUB, 0x777063, 0x463F38);

    public static final RegistryObject<Item> VOID_SQUID_EGG = egg("nm_void_squid_spawn_egg", VOID_SQUID, 0x1B1024, 0x8A4FD0);

    private static <T extends net.minecraft.world.entity.Mob> RegistryObject<Item> egg(String name, RegistryObject<EntityType<T>> type,
            int back, int spots) {
        return ITEMS.register(name, () -> new ForgeSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener(UnderworldMobs::attributes);
        bus.addListener(UnderworldMobs::placements);
        bus.addListener(UnderworldMobs::creativeTabs);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(FLOWER_ZOMBIE.get(), FlowerZombie.createAttributes().build());
        event.put(FLOWER_SKELETON.get(), FlowerSkeleton.createAttributes().build());
        event.put(FLOWER_CREEPER.get(), FlowerCreeper.createAttributes().build());
        event.put(BLIGHT_GRUB.get(), BlightGrub.createAttributes().build());
        event.put(AWAKENED_WITHER.get(), AwakenedWither.createAttributes().build());
        event.put(VOID_SQUID.get(), net.minecraft.world.entity.animal.Squid.createAttributes().build());
    }

    private static void placements(SpawnPlacementRegisterEvent event) {
        ground(event, FLOWER_ZOMBIE.get(), Monster::checkMonsterSpawnRules);
        ground(event, FLOWER_SKELETON.get(), Monster::checkMonsterSpawnRules);
        ground(event, FLOWER_CREEPER.get(), Monster::checkMonsterSpawnRules);
        ground(event, BLIGHT_GRUB.get(), BlightGrub::checkSpawnRules);
        event.register(VOID_SQUID.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                VoidSquid::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static <T extends net.minecraft.world.entity.Mob> void ground(SpawnPlacementRegisterEvent event, EntityType<T> type,
            SpawnPlacements.SpawnPredicate<T> rule) {
        event.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rule,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(FLOWER_ZOMBIE_EGG);
            event.accept(FLOWER_SKELETON_EGG);
            event.accept(FLOWER_CREEPER_EGG);
            event.accept(BLIGHT_GRUB_EGG);
            event.accept(VOID_SQUID_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(RAW_GRUB_MEAT);
            event.accept(COOKED_GRUB_MEAT);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BLOOM_POLLEN);
            event.accept(AWAKENED_STAR);
        }
    }
}
