package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW CE spawn weights that data files cannot express in Forge 47: a row of one entity replaced by another weight.
 * Biome modifiers are applied in an order we cannot control, and Forge 47 has no structure spawn modifiers, so these
 * two rows are patched when the game asks for the potential spawns of a spot.
 * <ul>
 * <li>Swamp: witch weight 1 (vanilla 1.20.1: 5), group 1 to 1. Idea from BTW CE's swamp biome constructor.</li>
 * <li>Nether fortress: skeleton weight 10, group 4 (vanilla 1.20.1: 2, group 5). BTW CE's fortress list.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SpawnRules {
    public static final int SWAMP_WITCH_WEIGHT = 1;
    public static final int FORTRESS_SKELETON_WEIGHT = 10;
    public static final int FORTRESS_SKELETON_GROUP = 4;

    private SpawnRules() {}

    @SubscribeEvent
    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.dimension() == net.minecraft.world.level.Level.NETHER) {
            GhastSpawns.boost(event, io.github.neworangecatfish.btcf.config.BtcfConfig.increaseGhastSpawns());
        }
        boolean swamp = level.getBiome(event.getPos()).is(Biomes.SWAMP);
        boolean fortress = level.dimension() == net.minecraft.world.level.Level.NETHER
                && level.structureManager().getStructureWithPieceAt(event.getPos(), BuiltinStructures.FORTRESS).isValid();
        apply(event, swamp, fortress);
    }

    /** Pure part, used by the GameTest: rewrites the witch row when {@code inSwamp} and the skeleton row when {@code inFortress}. */
    public static void apply(LevelEvent.PotentialSpawns event, boolean inSwamp, boolean inFortress) {
        if (inSwamp) {
            replace(event, EntityType.WITCH, SWAMP_WITCH_WEIGHT, 1, 1);
        }
        if (inFortress) {
            replace(event, EntityType.SKELETON, FORTRESS_SKELETON_WEIGHT, FORTRESS_SKELETON_GROUP, FORTRESS_SKELETON_GROUP);
        }
    }

    private static void replace(LevelEvent.PotentialSpawns event, EntityType<?> type, int weight, int min, int max) {
        for (SpawnerData row : new ArrayList<>(event.getSpawnerDataList())) {
            if (row.type == type) {
                if (row.getWeight().asInt() == weight && row.minCount == min && row.maxCount == max) {
                    return;
                }
                event.removeSpawnerData(row);
                event.addSpawnerData(new SpawnerData(type, weight, min, max));
                return;
            }
        }
    }

    /** Test helper: the rows of one entity type in an event. */
    public static List<SpawnerData> rows(LevelEvent.PotentialSpawns event, EntityType<?> type) {
        return event.getSpawnerDataList().stream().filter(r -> r.type == type).toList();
    }
}
