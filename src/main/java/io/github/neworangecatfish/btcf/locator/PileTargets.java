package io.github.neworangecatfish.btcf.locator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Where the piles look: the nearest village, temples, witch hut and nether fortress. Temples within 128 chunks. */
public class PileTargets {
    /** The villages' and fortress's search radius. The game counts it in structure regions, so it reaches far past 128 chunks. */
    public static final int RADIUS_CHUNKS = 128;
    /** How far the diamond pile looks, in chunks: searching farther froze the server for seconds. */
    public static final int TEMPLE_RADIUS_CHUNKS = 128;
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
            reg.getHolder(key).ifPresent(h -> nearestWithin(level, origin, h, TEMPLE_RADIUS_CHUNKS).ifPresent(out::add));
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

    /**
     * The nearest place within {@code chunks} of the origin that has the structure. The game's own search works out the
     * ground height of every possible place before it looks at the biome, which froze the server; here the biome is looked
     * at first, and the places are tried nearest first.
     */
    private static Optional<BlockPos> nearestWithin(ServerLevel level, BlockPos origin, Holder<Structure> structure, int chunks) {
        record Place(ChunkPos chunk, BlockPos at, double distanceSqr) {}
        double reachSqr = chunks * 16.0 * (chunks * 16.0);
        List<Place> places = new ArrayList<>();
        for (var placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(structure)) {
            if (!(placement instanceof RandomSpreadStructurePlacement spread)) continue;
            int spacing = spread.spacing();
            int regions = Mth.positiveCeilDiv(chunks, spacing);
            for (int i = -regions; i <= regions; i++) {
                for (int j = -regions; j <= regions; j++) {
                    ChunkPos chunk = spread.getPotentialStructureChunk(level.getSeed(),
                            (origin.getX() >> 4) + spacing * i, (origin.getZ() >> 4) + spacing * j);
                    BlockPos at = spread.getLocatePos(chunk);
                    double dx = at.getX() - origin.getX();
                    double dz = at.getZ() - origin.getZ();
                    double distanceSqr = dx * dx + dz * dz;
                    if (distanceSqr <= reachSqr && biomeFits(level, structure.value(), chunk)) {
                        places.add(new Place(chunk, at, distanceSqr));
                    }
                }
            }
        }
        places.sort(Comparator.comparingDouble(Place::distanceSqr));
        for (Place place : places) {
            if (standsIn(level, structure.value(), place.chunk())) return Optional.of(place.at());
        }
        return Optional.empty();
    }

    /** A cheap first look: is one of the structure's biomes up this column? The game's own check still decides. */
    private static boolean biomeFits(ServerLevel level, Structure structure, ChunkPos chunk) {
        for (int y : new int[] {64, 80, 96, 128}) {
            if (structure.biomes().contains(level.getUncachedNoiseBiome(QuartPos.fromBlock(chunk.getMiddleBlockX()),
                    QuartPos.fromBlock(y), QuartPos.fromBlock(chunk.getMiddleBlockZ())))) {
                return true;
            }
        }
        return false;
    }

    /** The game's own answer for one chunk, as its structure search gets it. */
    private static boolean standsIn(ServerLevel level, Structure structure, ChunkPos chunk) {
        StructureCheckResult check = level.structureManager().checkStructurePresence(chunk, structure, false);
        if (check != StructureCheckResult.CHUNK_LOAD_NEEDED) return check == StructureCheckResult.START_PRESENT;
        ChunkAccess access = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(access), structure, access);
        return start != null && start.isValid();
    }

    private static List<BlockPos> nearest(ServerLevel level, BlockPos origin, HolderSet<Structure> set) {
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set, origin, RADIUS_CHUNKS, false);
        return found == null ? List.of() : List.of(found.getFirst());
    }
}
