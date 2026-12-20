package io.github.neworangecatfish.btcf.endfight;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.SpikeConfiguration;

/**
 * Extra End crystal towers (Nightmare Mode's End has about 20 crystals, not only the 10 on the pillars). Each one is a
 * real vanilla spike: an obsidian cylinder with a bedrock cap and an End crystal on top, placed by the game's own
 * {@code SpikeFeature}. Random place within 24 to 96 blocks of the island centre, height 70 to 100 (docs/NIGHTMARE_DATA.md).
 */
public final class EndTowers {
    /** One placed tower. */
    public record Tower(int x, int z, int radius, int height) {
        /** Takes the tower away again (tests): the cylinder, the cap and the crystal. */
        public void remove(ServerLevel end) {
            for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x - radius, end.getMinBuildHeight(), z - radius),
                    new BlockPos(x + radius, height + 1, z + radius))) {
                if (end.getBlockState(q).is(Blocks.OBSIDIAN) || end.getBlockState(q).is(Blocks.BEDROCK)) {
                    end.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            for (EndCrystal c : end.getEntitiesOfClass(EndCrystal.class, new net.minecraft.world.phys.AABB(x - 1, height, z - 1, x + 2, height + 3, z + 2))) {
                c.discard();
            }
        }
    }

    public static final int MIN_RADIUS = 24;
    public static final int MAX_RADIUS = 96;
    /** Closest allowed distance (blocks, horizontal) between two towers' centres. */
    public static final int MIN_GAP = 14;

    private EndTowers() {}

    /**
     * Places up to {@code count} towers on loaded, entity-ticking ground and returns them. Fewer than {@code count} come
     * back when no suitable spot was found in this call (chunks not loaded yet): call again later.
     */
    public static List<Tower> place(ServerLevel end, int count) {
        List<Tower> placed = new ArrayList<>();
        List<int[]> taken = new ArrayList<>();
        for (SpikeFeature.EndSpike s : SpikeFeature.getSpikesForLevel(end)) {
            taken.add(new int[] {s.getCenterX(), s.getCenterZ()});
        }
        for (EndCrystal c : end.getEntities(EntityType.END_CRYSTAL, x -> true)) {
            taken.add(new int[] {(int) Math.floor(c.getX()), (int) Math.floor(c.getZ())});
        }
        for (int attempt = 0; attempt < count * 40 && placed.size() < count; attempt++) {
            double a = end.random.nextDouble() * Math.PI * 2;
            double r = MIN_RADIUS + end.random.nextDouble() * (MAX_RADIUS - MIN_RADIUS);
            int x = (int) Math.floor(Math.cos(a) * r);
            int z = (int) Math.floor(Math.sin(a) * r);
            int radius = 2 + end.random.nextInt(2);
            int height = 70 + end.random.nextInt(31);
            if (!free(taken, x, z) || !ready(end, x, z, radius, height)) {
                continue;
            }
            SpikeFeature.EndSpike spike = new SpikeFeature.EndSpike(x, z, radius, height, false);
            SpikeConfiguration config = new SpikeConfiguration(false, List.of(spike), null);
            Feature.END_SPIKE.place(config, end, end.getChunkSource().getGenerator(), end.random, new BlockPos(x, height, z));
            taken.add(new int[] {x, z});
            placed.add(new Tower(x, z, radius, height));
        }
        return placed;
    }

    private static boolean free(List<int[]> taken, int x, int z) {
        for (int[] t : taken) {
            int dx = t[0] - x;
            int dz = t[1] - z;
            if (dx * dx + dz * dz < MIN_GAP * MIN_GAP) {
                return false;
            }
        }
        return true;
    }

    /** Chunks around the tower are loaded, the top ticks entities (a crystal added elsewhere vanishes), there is ground below. */
    private static boolean ready(ServerLevel end, int x, int z, int radius, int height) {
        BlockPos lo = new BlockPos(x - radius - 1, end.getMinBuildHeight(), z - radius - 1);
        BlockPos hi = new BlockPos(x + radius + 1, height + 11, z + radius + 1);
        if (!end.hasChunksAt(lo, hi) || !end.isPositionEntityTicking(new BlockPos(x, height + 1, z))) {
            return false;
        }
        int ground = end.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        return ground > 35 && ground + 6 < height;
    }
}
