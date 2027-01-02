package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Where a rift lands: safe ground, and a small platform of undercobble for a first arrival in the Underworld. */
public final class UnderworldTravel {
    private UnderworldTravel() {}

    public static final ResourceKey<Level> UNDERWORLD =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(BtcfInfo.MOD_ID, "underworld"));

    /** Blightlands at the spot and 3 blocks each way. Asking for a biome never generates terrain. */
    public static boolean inBlightlands(ServerLevel level, int x, int z) {
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                if (!blightlandsAt(level, x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean blightlandsAt(ServerLevel level, int x, int z) {
        return level.getBiome(new BlockPos(x, 64, z)).unwrapKey()
                .map(k -> k.location().getPath().equals("underworld_blightlands")).orElse(false);
    }

    /**
     * Where a rift from above comes out (Nightmare Mode's {@code UWUtils.findBlightlandsLanding}, elmi2305, MIT): the nearest
     * Blightlands ground, searched in rings of 64 blocks out to 4096, or null.
     */
    public static BlockPos blightlandsLanding(ServerLevel level, int originX, int originZ) {
        int centreX = (originX & ~15) + 8;
        int centreZ = (originZ & ~15) + 8;
        int tried = 0;
        for (int radius = 0; radius <= 4096; radius += 64) {
            for (int dx = -radius; dx <= radius; dx += 64) {
                for (int dz = -radius; dz <= radius; dz += 64) {
                    int x = centreX + dx;
                    int z = centreZ + dz;
                    if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius || !inBlightlands(level, x, z)) {
                        continue;
                    }
                    if (++tried > 64) {
                        return null;
                    }
                    BlockPos found = ground(level, x, z);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos ground(ServerLevel level, int x, int z) {
        for (BlockPos feet = surface(level, x, z); feet.getY() > level.getMinBuildHeight() + 1; feet = feet.below()) {
            BlockState floor = level.getBlockState(feet.below());
            if ((floor.is(UnderworldBlocks.UNDER_GRASS.get()) || floor.is(UnderworldBlocks.FLOWER_DIRT.get())
                    || floor.is(UnderworldBlocks.UNDERCOBBLE.get()) || floor.is(UnderworldBlocks.UNDERSTONE.get()))
                    && safe(level, feet)) {
                return feet;
            }
        }
        return null;
    }

    /** The surface above this column (the chunk is generated if it has to be). */
    public static BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** Solid ground below, two free blocks, no liquid. */
    public static boolean safe(ServerLevel level, BlockPos feet) {
        if (feet.getY() <= level.getMinBuildHeight() || feet.getY() >= level.getMaxBuildHeight() - 1) {
            return false;
        }
        BlockState ground = level.getBlockState(feet.below());
        return ground.blocksMotion() && ground.getFluidState().isEmpty() && free(level, feet) && free(level, feet.above());
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.blocksMotion() && state.getFluidState().isEmpty();
    }

    /**
     * A 5x5 floor with five free blocks above it, as the source builds for a new landing. Unlike the source it leaves
     * blocks that hold something (chests, shulker boxes, furnaces): a second rift from the same altar lands on the same spot.
     */
    public static void buildLanding(ServerLevel level, BlockPos at) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                lay(level, at.offset(dx, -1, dz), UnderworldBlocks.UNDERCOBBLE.get().defaultBlockState());
                for (int dy = 0; dy < 5; dy++) {
                    lay(level, at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void lay(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) == null) {
            level.setBlock(pos, state, 2);
        }
    }

    private static boolean exitSafe(ServerLevel level, BlockPos feet) {
        return safe(level, feet) && (level.dimension() != UNDERWORLD || blightlandsAt(level, feet.getX(), feet.getZ()));
    }

    /** A safe place to step out beside a rift, or null when it is walled in. */
    public static BlockPos exit(ServerLevel level, BlockPos rift) {
        if (exitSafe(level, rift.offset(2, 0, 0))) {
            return rift.offset(2, 0, 0);
        }
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if ((dx != 0 || dz != 0) && exitSafe(level, rift.offset(dx, dy, dz))) {
                        return rift.offset(dx, dy, dz);
                    }
                }
            }
        }
        return null;
    }
}
