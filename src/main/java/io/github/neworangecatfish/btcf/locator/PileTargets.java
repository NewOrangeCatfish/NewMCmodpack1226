package io.github.neworangecatfish.btcf.locator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Where the piles look: the nearest village, temples, witch hut and nether fortress (radius 128 chunks, like BTW). */
public class PileTargets {
    public static final int RADIUS_CHUNKS = 128;
    /** Replaced by the GameTests, which have no generated structures. */
    private static PileTargets instance = new PileTargets();

    public static PileTargets get() {
        return instance;
    }

    public static void set(PileTargets targets) {
        instance = targets == null ? new PileTargets() : targets;
    }

    /** Nearest village (the emerald pile). One entry, empty when nothing within range. */
    public List<BlockPos> villages(ServerLevel level, BlockPos origin) {
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return nearest(level, origin, reg.getOrCreateTag(StructureTags.VILLAGE));
    }

    /** Nearest desert temple, jungle temple and witch hut, each on its own (the diamond pile). */
    public List<BlockPos> temples(ServerLevel level, BlockPos origin) {
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<BlockPos> out = new ArrayList<>();
        for (ResourceKey<Structure> key : List.of(BuiltinStructures.DESERT_PYRAMID, BuiltinStructures.JUNGLE_TEMPLE, BuiltinStructures.SWAMP_HUT)) {
            reg.getHolder(key).ifPresent(h -> out.addAll(nearest(level, origin, HolderSet.direct(h))));
        }
        return out;
    }

    /** Nearest nether fortress (the soul sand pile). */
    public Optional<BlockPos> fortress(ServerLevel level, BlockPos origin) {
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return reg.getHolder(BuiltinStructures.FORTRESS).flatMap(h -> nearest(level, origin, HolderSet.direct(h)).stream().findFirst());
    }

    /** Bounding box of the fortress whose start lies in the chunk of {@code found}, if the fortress is within 128 blocks of the origin. */
    public Optional<BoundingBox> fortressBounds(ServerLevel level, BlockPos origin, BlockPos found) {
        Registry<Structure> reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> fortress = reg.getHolder(BuiltinStructures.FORTRESS);
        if (fortress.isEmpty()) return Optional.empty();
        ChunkAccess chunk = level.getChunk(found.getX() >> 4, found.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = chunk.getStartForStructure(fortress.get().value());
        if (start == null || !start.isValid()) return Optional.empty();
        BoundingBox box = start.getBoundingBox();
        double dx = box.getCenter().getX() - origin.getX();
        double dz = box.getCenter().getZ() - origin.getZ();
        return dx * dx + dz * dz <= 16384.0 ? Optional.of(box) : Optional.empty();
    }

    private static List<BlockPos> nearest(ServerLevel level, BlockPos origin, HolderSet<Structure> set) {
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set, origin, RADIUS_CHUNKS, false);
        return found == null ? List.of() : List.of(found.getFirst());
    }
}
