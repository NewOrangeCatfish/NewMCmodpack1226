package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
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

/**
 * The mobs after MITE: entity types, spawn eggs and where they appear. They spawn in every world (owner, 2027-01-02) while the
 * server config {@code mite.enabled} is on. How often is in data/btcf/forge/biome_modifier/mite_*.json.
 */
public final class MiteMobs {
    private MiteMobs() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> EGGS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    private static final List<RegistryObject<Item>> ALL_EGGS = new ArrayList<>();

    private static <T extends Entity> RegistryObject<EntityType<T>> mob(String name, EntityType.EntityFactory<T> factory,
                                                                        float width, float height, boolean fireImmune) {
        return ENTITIES.register(name, () -> {
            EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height)
                    .clientTrackingRange(8);
            if (fireImmune) {
                builder.fireImmune();
            }
            return builder.build(BtcfInfo.MOD_ID + ":" + name);
        });
    }

    private static <T extends Mob> void egg(String name, RegistryObject<EntityType<T>> type, int base, int spots) {
        ALL_EGGS.add(EGGS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties())));
    }

    public static final RegistryObject<EntityType<Ghoul>> GHOUL = mob("ghoul", Ghoul::new, 0.6F, 1.95F, false);
    public static final RegistryObject<EntityType<Wight>> WIGHT = mob("wight", Wight::new, 0.6F, 1.95F, false);
    public static final RegistryObject<EntityType<Revenant>> REVENANT = mob("revenant", Revenant::new, 0.6F, 1.95F, false);
    public static final RegistryObject<EntityType<Shadow>> SHADOW = mob("shadow", Shadow::new, 0.6F, 1.95F, false);
    public static final RegistryObject<EntityType<InvisibleStalker>> INVISIBLE_STALKER =
            mob("invisible_stalker", InvisibleStalker::new, 0.6F, 1.95F, false);
    public static final RegistryObject<EntityType<Hellhound>> HELLHOUND = mob("hellhound", Hellhound::new, 0.7F, 0.85F, true);
    public static final RegistryObject<EntityType<WoodSpider>> WOOD_SPIDER = mob("wood_spider", WoodSpider::new, 0.7F, 0.5F, false);
    public static final RegistryObject<EntityType<PhaseSpider>> PHASE_SPIDER = mob("phase_spider", PhaseSpider::new, 1.4F, 0.9F, false);
    public static final RegistryObject<EntityType<VampireBat>> VAMPIRE_BAT = mob("vampire_bat", VampireBat::new, 0.5F, 0.9F, false);
    public static final RegistryObject<EntityType<VampireBat>> GIANT_VAMPIRE_BAT =
            mob("giant_vampire_bat", VampireBat::new, 0.9F, 1.3F, false);
    public static final RegistryObject<EntityType<VampireBat>> NIGHTWING = mob("nightwing", VampireBat::new, 0.6F, 1.0F, false);
    public static final RegistryObject<EntityType<FireElemental>> FIRE_ELEMENTAL =
            mob("fire_elemental", FireElemental::new, 0.6F, 1.95F, true);
    public static final RegistryObject<EntityType<EarthElemental>> EARTH_ELEMENTAL =
            mob("earth_elemental", EarthElemental::new, 0.7F, 2.2F, true);
    public static final RegistryObject<EntityType<BoneLord>> BONE_LORD = mob("bone_lord", BoneLord::new, 0.7F, 2.3F, false);
    public static final RegistryObject<EntityType<AcidCube>> JELLY = mob("jelly", AcidCube::new, 2.04F, 2.04F, false);
    public static final RegistryObject<EntityType<AcidCube>> BLOB = mob("blob", AcidCube::new, 2.04F, 2.04F, false);
    public static final RegistryObject<EntityType<AcidCube>> OOZE = mob("ooze", AcidCube::new, 2.04F, 2.04F, false);
    public static final RegistryObject<EntityType<AcidCube>> PUDDING = mob("pudding", AcidCube::new, 2.04F, 2.04F, false);

    static {
        egg("ghoul", GHOUL, 0x8A9A80, 0x9A1C1C);
        egg("wight", WIGHT, 0xB8CCE0, 0x2A3A55);
        egg("revenant", REVENANT, 0x59684C, 0x9A9A9A);
        egg("shadow", SHADOW, 0x06060A, 0x3A2A50);
        egg("invisible_stalker", INVISIBLE_STALKER, 0xE8F4FF, 0xB8C8D8);
        egg("hellhound", HELLHOUND, 0x4A1808, 0xFF9A20);
        egg("wood_spider", WOOD_SPIDER, 0x6A4A26, 0x2A1A0A);
        egg("phase_spider", PHASE_SPIDER, 0x4A2A6C, 0xC8A0FF);
        egg("vampire_bat", VAMPIRE_BAT, 0x4A1010, 0xC03030);
        egg("giant_vampire_bat", GIANT_VAMPIRE_BAT, 0x300808, 0x902020);
        egg("nightwing", NIGHTWING, 0x0A0A10, 0x404050);
        egg("fire_elemental", FIRE_ELEMENTAL, 0xD85A10, 0xFFE070);
        egg("earth_elemental", EARTH_ELEMENTAL, 0x7D7D7D, 0x4A3A2A);
        egg("bone_lord", BONE_LORD, 0xD8C898, 0x8A1010);
        egg("jelly", JELLY, 0xC89828, 0xF0D878);
        egg("blob", BLOB, 0x901818, 0xE06050);
        egg("ooze", OOZE, 0x606864, 0xA0A8A4);
        egg("pudding", PUDDING, 0x141014, 0x4A3A4A);
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        EGGS.register(bus);
        bus.addListener(MiteMobs::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            ALL_EGGS.forEach(egg -> event.accept(egg));
        }
    }

    // ---- where they may appear ----

    /** The switch, and none on mushroom islands, in the deep dark or in the warped forest, the game's own quiet places. */
    private static boolean allowed(ServerLevelAccessor level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return BtcfConfig.miteEnabled() && level.getDifficulty() != Difficulty.PEACEFUL
                && !biome.is(Biomes.MUSHROOM_FIELDS) && !biome.is(Biomes.DEEP_DARK)
                && !biome.is(Biomes.WARPED_FOREST);
    }

    /** In the overworld, only below {@code maxY} and under a roof; elsewhere anywhere. */
    public static boolean deepEnough(ServerLevelAccessor level, BlockPos pos, int maxY) {
        return level.getLevel().dimension() != Level.OVERWORLD || pos.getY() < maxY && !level.canSeeSky(pos);
    }

    /** The usual monster rule (dark, solid ground), below {@code maxY} in the overworld. */
    private static <T extends Mob> SpawnPlacements.SpawnPredicate<T> dark(int maxY) {
        return (type, level, reason, pos, random) -> allowed(level, pos) && deepEnough(level, pos, maxY)
                && Monster.isDarkEnoughToSpawn(level, pos, random) && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    /** Wood spiders: on forest ground out of reach of torches, in the shade by day as well as at night. */
    private static <T extends Mob> boolean woods(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
                                                 RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return allowed(level, pos) && (ground.is(BlockTags.DIRT) || ground.is(BlockTags.LEAVES) || ground.is(BlockTags.LOGS))
                && level.getBrightness(LightLayer.BLOCK, pos) == 0
                && (!level.canSeeSky(pos) || Monster.isDarkEnoughToSpawn(level, pos, random))
                && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    /** Fire elementals rise out of lava: anywhere in the Nether, only below height 0 in the overworld. */
    private static <T extends Mob> boolean inLava(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
                                                  RandomSource random) {
        return allowed(level, pos) && level.getFluidState(pos).is(FluidTags.LAVA)
                && (level.getLevel().dimension() != Level.OVERWORLD || pos.getY() < 0);
    }

    private static <T extends Mob> boolean rock(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
                                                RandomSource random) {
        return level.getBlockState(pos.below()).is(EarthElemental.DIGS) && MiteMobs.<T>dark(20).test(type, level, reason, pos, random);
    }

    /** One Bone Lord to a neighbourhood. */
    private static <T extends Mob> boolean lord(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos,
                                                RandomSource random) {
        return MiteMobs.<T>dark(30).test(type, level, reason, pos, random)
                // chunk generation runs off the server thread, where entities must not be looked up
                && (reason != MobSpawnType.NATURAL
                || level.getLevel().getEntitiesOfClass(BoneLord.class, new AABB(pos).inflate(64.0D)).isEmpty());
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Events {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(GHOUL.get(), Ghoul.createAttributes().build());
            event.put(WIGHT.get(), Wight.createAttributes().build());
            event.put(REVENANT.get(), Revenant.createAttributes().build());
            event.put(SHADOW.get(), Shadow.createAttributes().build());
            event.put(INVISIBLE_STALKER.get(), InvisibleStalker.createAttributes().build());
            event.put(HELLHOUND.get(), Hellhound.createAttributes().build());
            event.put(WOOD_SPIDER.get(), WoodSpider.createAttributes().build());
            event.put(PHASE_SPIDER.get(), PhaseSpider.createAttributes().build());
            event.put(VAMPIRE_BAT.get(), VampireBat.createAttributes(6.0D, 2.0D).build());
            event.put(GIANT_VAMPIRE_BAT.get(), VampireBat.createAttributes(18.0D, 4.0D).build());
            event.put(NIGHTWING.get(), VampireBat.createAttributes(10.0D, 3.0D).build());
            event.put(FIRE_ELEMENTAL.get(), FireElemental.createAttributes().build());
            event.put(EARTH_ELEMENTAL.get(), EarthElemental.createAttributes().build());
            event.put(BONE_LORD.get(), BoneLord.createAttributes().build());
            event.put(JELLY.get(), AcidCube.createAttributes().build());
            event.put(BLOB.get(), AcidCube.createAttributes().build());
            event.put(OOZE.get(), AcidCube.createAttributes().build());
            event.put(PUDDING.get(), AcidCube.createAttributes().build());
        }

        @SubscribeEvent
        public static void placements(SpawnPlacementRegisterEvent event) {
            ground(event, GHOUL.get(), dark(Integer.MAX_VALUE));
            ground(event, WIGHT.get(), dark(40));
            ground(event, REVENANT.get(), dark(Integer.MAX_VALUE));
            ground(event, SHADOW.get(), dark(30));
            ground(event, INVISIBLE_STALKER.get(), dark(40));
            ground(event, HELLHOUND.get(), dark(Integer.MAX_VALUE));
            // not ON_GROUND: that would turn leaves away before the rule is asked
            event.register(WOOD_SPIDER.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                    MiteMobs::woods, SpawnPlacementRegisterEvent.Operation.REPLACE);
            ground(event, PHASE_SPIDER.get(), dark(40));
            ground(event, VAMPIRE_BAT.get(), dark(50));
            ground(event, GIANT_VAMPIRE_BAT.get(), dark(20));
            ground(event, NIGHTWING.get(), dark(0));
            event.register(FIRE_ELEMENTAL.get(), SpawnPlacements.Type.IN_LAVA, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    MiteMobs::inLava, SpawnPlacementRegisterEvent.Operation.REPLACE);
            ground(event, EARTH_ELEMENTAL.get(), MiteMobs::rock);
            ground(event, BONE_LORD.get(), MiteMobs::lord);
            ground(event, JELLY.get(), dark(40));
            ground(event, BLOB.get(), dark(10));
            ground(event, OOZE.get(), dark(0));
            ground(event, PUDDING.get(), dark(-20));
        }

        private static <T extends Entity> void ground(SpawnPlacementRegisterEvent event, EntityType<T> type,
                                                       SpawnPlacements.SpawnPredicate<T> rule) {
            event.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rule,
                    SpawnPlacementRegisterEvent.Operation.REPLACE);
        }
    }
}
