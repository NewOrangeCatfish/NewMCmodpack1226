package io.github.neworangecatfish.btcf.locator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
import net.minecraft.world.level.biome.Biome;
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
        return firstInRings(level, origin, reg.getOrCreateTag(StructureTags.VILLAGE), RADIUS_CHUNKS).map(List::of).orElse(List.of());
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
        record Place(RandomSpreadStructurePlacement spread, ChunkPos chunk, BlockPos at, double distanceSqr) {}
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
                        places.add(new Place(spread, chunk, at, distanceSqr));
                    }
                }
            }
        }
        places.sort(Comparator.comparingDouble(Place::distanceSqr));
        for (Place place : places) {
            if (standsIn(level, structure.value(), place.spread(), place.chunk())) return Optional.of(place.at());
        }
        return Optional.empty();
    }

    /**
     * The village the game's own search gives, found without freezing: ring by ring outwards, the first one met in a ring.
     * The game is only asked about a place when the biomes around it fit. A village starts a few blocks off the chunk's
     * corner, so the look covers a wider patch than for a temple.
     */
    private static Optional<BlockPos> firstInRings(ServerLevel level, BlockPos origin, HolderSet<Structure> set, int rings) {
        Map<RandomSpreadStructurePlacement, List<Structure>> placements = new LinkedHashMap<>();
        for (Holder<Structure> holder : set) {
            for (var placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(holder)) {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    placements.computeIfAbsent(spread, k -> new ArrayList<>()).add(holder.value());
                }
            }
        }
        if (placements.isEmpty()) return Optional.empty();
        for (int ring = 0; ring <= rings; ring++) {
            BlockPos best = null;
            for (var entry : placements.entrySet()) {
                BlockPos at = firstInRing(level, origin, entry.getKey(), entry.getValue(), ring);
                if (at != null && (best == null || origin.distSqr(at) < origin.distSqr(best))) best = at;
            }
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    /** The first place on the edge of one ring of regions that has one of the structures, in the game's order. */
    private static BlockPos firstInRing(ServerLevel level, BlockPos origin, RandomSpreadStructurePlacement spread,
            List<Structure> structures, int ring) {
        int spacing = spread.spacing();
        for (int i = -ring; i <= ring; i++) {
            for (int j = -ring; j <= ring; j += Math.abs(i) == ring ? 1 : 2 * ring) {
                ChunkPos chunk = spread.getPotentialStructureChunk(level.getSeed(),
                        (origin.getX() >> 4) + spacing * i, (origin.getZ() >> 4) + spacing * j);
                Set<Holder<Biome>> near = biomesAround(level, chunk);
                for (Structure structure : structures) {
                    if (near.stream().anyMatch(structure.biomes()::contains) && standsIn(level, structure, spread, chunk)) {
                        return spread.getLocatePos(chunk);
                    }
                }
            }
        }
        return null;
    }

    private static Set<Holder<Biome>> biomesAround(ServerLevel level, ChunkPos chunk) {
        Set<Holder<Biome>> biomes = new HashSet<>();
        for (int dx = -16; dx <= 16; dx += 8) {
            for (int dz = -16; dz <= 16; dz += 8) {
                for (int y : new int[] {64, 96, 128}) {
                    biomes.add(level.getUncachedNoiseBiome(QuartPos.fromBlock(chunk.getMinBlockX() + dx),
                            QuartPos.fromBlock(y), QuartPos.fromBlock(chunk.getMinBlockZ() + dz)));
                }
            }
        }
        return biomes;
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

    /**
     * The game's own answer for one chunk, without making the chunk. "Load needed" means the placement, ground and biome
     * are right; the game's search then builds the whole structure, which for a village froze the server for half a
     * second, and a pile only needs the place.
     */
    private static boolean standsIn(ServerLevel level, Structure structure, RandomSpreadStructurePlacement spread, ChunkPos chunk) {
        return spread.isStructureChunk(level.getChunkSource().getGeneratorState(), chunk.x, chunk.z)
                && level.structureManager().checkStructurePresence(chunk, structure, false) != StructureCheckResult.START_NOT_PRESENT;
    }

    private static List<BlockPos> nearest(ServerLevel level, BlockPos origin, HolderSet<Structure> set) {
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set, origin, RADIUS_CHUNKS, false);
        return found == null ? List.of() : List.of(found.getFirst());
    }
}
