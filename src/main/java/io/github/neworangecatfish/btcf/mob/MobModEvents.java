package io.github.neworangecatfish.btcf.mob;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Mod-bus wiring of the mob port: attributes of new and changed mobs, spawn placement, capability registration. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MobModEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile int appliedAttributes;

    private MobModEvents() {}

    @SubscribeEvent
    public static void newAttributes(EntityAttributeCreationEvent event) {
        event.put(BtcfMobs.DIRE_WOLF.get(), DireWolf.createAttributes().build());
        event.put(BtcfMobs.JUNGLE_SPIDER.get(), JungleSpider.createAttributes().build());
        event.put(BtcfMobs.FIRE_CREEPER.get(), FireCreeper.createAttributes().build());
        event.put(BtcfMobs.BLOOD_ZOMBIE.get(), BloodZombie.createAttributes().build());
        event.put(BtcfMobs.SHADOW_ZOMBIE.get(), ShadowZombie.createAttributes().build());
        event.put(BtcfMobs.ZOMBIE_IMPOSTER.get(), ZombieImposter.createAttributes().build());
        event.put(BtcfMobs.FAUX_VILLAGER.get(), FauxVillager.createAttributes().build());
        event.put(BtcfMobs.DUNG_CREEPER.get(), DungCreeper.createAttributes().build());
        event.put(BtcfMobs.VOID_CREEPER.get(), VoidCreeper.createAttributes().build());
        event.put(BtcfMobs.CREEPER_GHAST.get(), CreeperGhast.createAttributes().build());
        event.put(BtcfMobs.FIRE_SPIDER.get(), FireSpider.createAttributes().build());
        event.put(BtcfMobs.BLACK_WIDOW.get(), BlackWidow.createAttributes().build());
        event.put(BtcfMobs.RADIOACTIVE_ENDERMAN.get(), RadioactiveEnderman.createAttributes().build());
        event.put(BtcfMobs.STONE_ZOMBIE.get(), StoneZombie.createAttributes().build());
        event.put(BtcfMobs.INFERNO.get(), Inferno.createAttributes().build());
        event.put(BtcfMobs.DROWNED_SKELETON.get(), DrownedSkeleton.createAttributes().build());
        event.put(BtcfMobs.OBSIDIAN_FISH.get(), ObsidianFish.createAttributes().build());
        event.put(BtcfMobs.MUSH_WORM.get(), MushWorm.createAttributes().build());
        event.put(BtcfMobs.NITRO_CREEPER.get(), NitroCreeper.createAttributes().build());
        event.put(BtcfMobs.OBSIDIAN_CREEPER.get(), ObsidianCreeper.createAttributes().build());
        event.put(BtcfMobs.LIGHTNING_CREEPER.get(), LightningCreeper.createAttributes().build());
        event.put(BtcfMobs.GEL_CREEPER.get(), GelCreeper.createAttributes().build());
    }

    /** Applies data/btcf attribute values (btcf_data/mob_attributes.json, from data/mobs.json) to the vanilla mobs BTW changes. */
    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void changedAttributes(EntityAttributeModificationEvent event) {
        JsonObject root;
        try (InputStream in = MobModEvents.class.getResourceAsStream("/btcf_data/mob_attributes.json")) {
            if (in == null) {
                throw new IllegalStateException("btcf_data/mob_attributes.json missing from the jar");
            }
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        int n = 0;
        for (Map.Entry<String, com.google.gson.JsonElement> mob : root.getAsJsonObject("attributes").entrySet()) {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(mob.getKey()));
            if (type == null || !ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(mob.getKey()))) {
                LOGGER.warn("attribute data for unknown entity {}", mob.getKey());
                continue;
            }
            for (Map.Entry<String, com.google.gson.JsonElement> a : mob.getValue().getAsJsonObject().entrySet()) {
                Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation(a.getKey()));
                if (attr == null) {
                    LOGGER.warn("unknown attribute {}", a.getKey());
                    continue;
                }
                event.add((EntityType<? extends LivingEntity>) type, attr, a.getValue().getAsDouble());
                n++;
            }
        }
        appliedAttributes = n;
        LOGGER.info("btcf: applied {} attribute values to vanilla mobs", n);
    }

    public static int appliedAttributes() {
        return appliedAttributes;
    }

    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(BtcfMobs.JUNGLE_SPIDER.get(), SpawnPlacements.Type.NO_RESTRICTIONS, // ON_GROUND would reject leaves (isValidSpawn) before our rule runs
                 Heightmap.Types.MOTION_BLOCKING,
                JungleSpider::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.FIRE_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FireCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.BLOOD_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BloodZombie::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.SHADOW_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ShadowZombie::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.ZOMBIE_IMPOSTER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ZombieImposter::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.FAUX_VILLAGER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FauxVillager::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.DUNG_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                DungCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.VOID_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                VoidCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.CREEPER_GHAST.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CreeperGhast::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.FIRE_SPIDER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FireSpider::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.BLACK_WIDOW.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlackWidow::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.RADIOACTIVE_ENDERMAN.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                RadioactiveEnderman::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.MUSH_WORM.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> reason == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || reason == net.minecraft.world.entity.MobSpawnType.COMMAND
                        // the Underworld's flower fields have them of their own
                        || level.getLevel().dimension() == io.github.neworangecatfish.btcf.underworld.UnderworldTravel.UNDERWORLD
                        && net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.OBSIDIAN_FISH.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> reason == net.minecraft.world.entity.MobSpawnType.SPAWN_EGG || reason == net.minecraft.world.entity.MobSpawnType.COMMAND,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.STONE_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                StoneZombie::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.INFERNO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Inferno::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.DROWNED_SKELETON.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                DrownedSkeleton::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.NITRO_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                NitroCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.OBSIDIAN_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ObsidianCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.LIGHTNING_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LightningCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(BtcfMobs.GEL_CREEPER.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                GelCreeper::checkSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        event.register(HungerCap.class);
    }
}
