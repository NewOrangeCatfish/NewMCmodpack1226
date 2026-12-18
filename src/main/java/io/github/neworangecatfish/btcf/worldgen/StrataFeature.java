package io.github.neworangecatfish.btcf.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Post-decoration strata pass for one chunk (BTW CE does the same: after a chunk is decorated, plain stone below a
 * per-column line becomes the strata variant). It is a normal placed feature, added to every overworld biome by a
 * Forge biome modifier in the last decoration step, so no vanilla file is replaced and other mods' ores, caves and
 * structures are untouched. It only swaps blocks of the {@code replaceable} set, so ores, air, water and bedrock stay.
 */
public class StrataFeature extends Feature<StrataConfig> {
    public StrataFeature() {
        super(StrataConfig.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<StrataConfig> ctx) {
        WorldGenLevel level = ctx.level();
        StrataConfig cfg = ctx.config();
        // The origin of a decoration feature is the chunk corner; only this chunk's 16x16 columns are touched.
        int x0 = ctx.origin().getX() & ~15;
        int z0 = ctx.origin().getZ() & ~15;
        int minY = level.getMinBuildHeight();
        int changed = 0;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int roll = cfg.topRandom() > 1 ? ctx.random().nextInt(cfg.topRandom()) : 0;
                changed += fillColumn(level, x0 + dx, z0 + dz, minY, cfg.topY() + roll, cfg.replaceable(), cfg.state());
            }
        }
        return changed > 0;
    }

    /** Replaces every block of {@code replaceable} in the column from {@code minY} to {@code topY} (both inclusive). Returns the count. */
    public static int fillColumn(WorldGenLevel level, int x, int z, int minY, int topY, HolderSet<Block> replaceable,
            BlockState state) {
        int changed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = Math.min(topY, level.getMaxBuildHeight() - 1);
        for (int y = minY; y <= top; y++) {
            pos.set(x, y, z);
            BlockState old = level.getBlockState(pos);
            if (old != state && old.is(replaceable)) {
                level.setBlock(pos, state, 2);
                changed++;
            }
        }
        return changed;
    }
}
