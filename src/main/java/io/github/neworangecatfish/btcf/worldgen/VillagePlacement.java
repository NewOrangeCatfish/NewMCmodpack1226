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
 * How abandoned the village is that this thread is placing right now. Chunks generate on worker threads, and a template
 * piece does not know its village, so the structure sets it around its pieces.
 */
public final class VillagePlacement {
    private static final ThreadLocal<Integer> LEVEL = new ThreadLocal<>();

    private VillagePlacement() {}

    /** BTW measures from the village's first piece, the town centre. */
    public static void begin(WorldGenLevel level, Structure structure, List<StructurePiece> pieces) {
        LEVEL.remove();
        if (pieces.isEmpty() || !level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .wrapAsHolder(structure).is(StructureTags.VILLAGE)) {
            return;
        }
        BlockPos center = pieces.get(0).getBoundingBox().getCenter();
        int abandoned = Abandonment.villageLevel(level, center);
        if (abandoned > Abandonment.LIVED_IN) LEVEL.set(abandoned);
    }

    public static void end() {
        LEVEL.remove();
    }

    public static void addProcessor(StructurePlaceSettings settings, String template) {
        Integer abandoned = LEVEL.get();
        if (abandoned != null) {
            settings.addProcessor(new AbandonmentProcessor(abandoned, template.contains("farm")));
        }
    }
}
