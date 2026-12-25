package io.github.neworangecatfish.btcf.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.List;

/**
 * The village this thread is placing right now, and how abandoned it is. Chunks generate on worker threads, and a template
 * piece does not know its village, so the structure sets it around its pieces.
 */
public final class VillagePlacement {
    private record Village(int abandoned, long seed) {}

    private static final ThreadLocal<Village> CURRENT = new ThreadLocal<>();

    private VillagePlacement() {}

    /** BTW measures from the village's first piece, the town centre. */
    public static void begin(WorldGenLevel level, Structure structure, List<StructurePiece> pieces) {
        CURRENT.remove();
        if (pieces.isEmpty() || !level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .wrapAsHolder(structure).is(StructureTags.VILLAGE)) {
            return;
        }
        BlockPos center = pieces.get(0).getBoundingBox().getCenter();
        CURRENT.set(new Village(Abandonment.villageLevel(level, center), level.getSeed()));
    }

    public static void end() {
        CURRENT.remove();
    }

    public static void addProcessor(StructurePlaceSettings settings, String template) {
        Village village = CURRENT.get();
        if (village != null) {
            settings.addProcessor(new VillageProcessor(village.abandoned(), template.contains("farm"), village.seed()));
        }
    }
}
