package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Config {@code general.increase-ghast-spawns}: about three times as many ghasts in the Nether. The factor 3 is inferred
 * (BTW's number was not extracted): the ghast row of a spot's spawn list gets three times the weight, and the one in 20
 * roll of vanilla's ghast spawn rule becomes one in 7. With the option off nothing changes.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GhastSpawns {
    public static final int WEIGHT_FACTOR = 3;
    public static final int VANILLA_CHANCE_BOUND = 20;
    public static final int INCREASED_CHANCE_BOUND = 7;

    private GhastSpawns() {}

    public static int weight(int vanillaWeight, boolean increased) {
        return increased ? vanillaWeight * WEIGHT_FACTOR : vanillaWeight;
    }

    public static int chanceBound(boolean increased) {
        return increased ? INCREASED_CHANCE_BOUND : VANILLA_CHANCE_BOUND;
    }

    /** Vanilla's Ghast.checkGhastSpawnRules with the roll made configurable. */
    public static boolean canSpawn(EntityType<Ghast> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random, boolean increased) {
        return level.getDifficulty() != Difficulty.PEACEFUL && random.nextInt(chanceBound(increased)) == 0
                && Mob.checkMobSpawnRules(type, level, reason, pos, random);
    }

    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(EntityType.GHAST, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> canSpawn(type, level, reason, pos, random, BtcfConfig.increaseGhastSpawns()),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    /** Multiplies the weight of the ghast row in a potential spawn list (called by {@link SpawnRules} in the Nether). */
    public static void boost(LevelEvent.PotentialSpawns event, boolean increased) {
        if (!increased) return;
        for (SpawnerData row : new ArrayList<>(event.getSpawnerDataList())) {
            if (row.type == EntityType.GHAST) {
                event.removeSpawnerData(row);
                event.addSpawnerData(new SpawnerData(EntityType.GHAST, weight(row.getWeight().asInt(), true), row.minCount, row.maxCount));
            }
        }
    }
}
