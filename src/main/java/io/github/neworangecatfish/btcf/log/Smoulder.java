package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fire logic of BTW smouldering logs (read from {@code FireBlock.checkForSmoulderingSpreadFromLocation},
 * {@code hasFlammableNeighborsWithinSmoulderRange}, {@code checkForFireSpreadToOneBlockLocation} and
 * {@code LogBlock.convertToSmouldering}): a smouldering log lights air blocks around it and one block above (3 x 2 x 3 box) when
 * they touch something flammable, with chance (neighbour odds + 61) / 30 out of 50, halved in jungles and swamps, never in rain.
 */
public final class Smoulder {
    private Smoulder() {}

    public static final int RAIN_OUT_CHANCE = 5;
    public static final int DECAY_CHANCE = 5;
    public static final int SPREAD_TOP_BOUND = 50;

    /** Chance in percent-like units for spread into an air block, given the best neighbour fire odds (BTW formula, fire age 0). */
    public static int spreadChance(int neighborOdds, boolean humid) {
        if (neighborOdds <= 0) return 0;
        int chance = (neighborOdds + 61) / 30;
        return humid ? chance / 2 : chance;
    }

    /**
     * BTW {@code SmolderingLogBlock.onFinishedFalling}: {@code d = ceil(fall - 5)}; the log explodes when {@code d >= 0}, it did not
     * land in water and {@code roll} (a random 0..4) is below {@code d}. A fall of 10 or more always explodes.
     */
    public static boolean landingExplodes(int fallDistance, int roll, boolean inWater) {
        int d = fallDistance - 5;
        return d >= 0 && !inWater && roll < d;
    }

    public static boolean hasWaterToSidesOrTop(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN && level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    public static void toCinders(Level level, BlockPos pos, boolean stump) {
        level.setBlock(pos, BtcfBlocks.get("wood_cinders").defaultBlockState().setValue(WoodCindersBlock.STUMP, stump), 3);
    }

    /** BTW {@code convertToSmouldering}: a burnt log becomes a smouldering log (the stump flag is kept). */
    public static void toSmouldering(Level level, BlockPos pos, boolean stump) {
        level.setBlock(pos, BtcfBlocks.get("smoldering_log").defaultBlockState().setValue(SmolderingLogBlock.STUMP, stump), 3);
    }

    private static boolean flammable(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        for (Direction d : Direction.values()) if (s.getFlammability(level, pos, d) > 0) return true;
        return false;
    }

    private static boolean flammableOrHasFlammableNeighbors(Level level, BlockPos pos) {
        if (flammable(level, pos)) return true;
        for (Direction d : Direction.values()) if (flammable(level, pos.relative(d))) return true;
        return false;
    }

    public static boolean hasFlammableNeighborsInRange(Level level, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if ((dx != 0 || dy != 0 || dz != 0) && flammableOrHasFlammableNeighbors(level, pos.offset(dx, dy, dz))) return true;
                }
            }
        }
        return false;
    }

    private static int neighborOdds(Level level, BlockPos pos) {
        if (!level.isEmptyBlock(pos)) return 0;
        int best = 0;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            best = Math.max(best, level.getBlockState(n).getFireSpreadSpeed(level, n, d.getOpposite()));
        }
        return best;
    }

    private static boolean rainingNear(Level level, BlockPos p) {
        return level.isRainingAt(p) || level.isRainingAt(p.west()) || level.isRainingAt(p.east()) || level.isRainingAt(p.north()) || level.isRainingAt(p.south());
    }

    /** Try to light the blocks around a smouldering log. */
    public static void spreadFrom(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        boolean humid = level.getBiome(pos).is(BiomeTags.IS_JUNGLE) || level.getBiome(pos).is(net.minecraftforge.common.Tags.Biomes.IS_SWAMP);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos p = pos.offset(dx, dy, dz);
                    int chance = spreadChance(neighborOdds(level, p), humid);
                    if (chance > 0 && random.nextInt(SPREAD_TOP_BOUND) <= chance && !(level.isRaining() && rainingNear(level, p))) {
                        BlockState fire = net.minecraft.world.level.block.BaseFireBlock.getState(level, p);
                        if (fire.canSurvive(level, p) && fire.is(Blocks.FIRE)) level.setBlock(p, fire.setValue(FireBlock.AGE, random.nextInt(5) / 4), 3);
                    }
                }
            }
        }
    }
}
