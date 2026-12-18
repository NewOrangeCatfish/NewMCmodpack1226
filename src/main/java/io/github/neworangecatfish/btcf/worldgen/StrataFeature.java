package io.github.neworangecatfish.btcf.worldgen;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Post-decoration strata pass for one chunk (BTW CE does the same: after a chunk is decorated, plain stone below a
 * per-column line becomes the strata variant). It is a normal placed feature, added to every overworld biome by a
 * Forge biome modifier in the last decoration step, so no vanilla file is replaced and other mods' ores, caves and
 * structures are untouched. It swaps base stone for the third strata block and vanilla ores for the matching deep strata ore; air, water and bedrock stay.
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
                changed += fillColumn(level, x0 + dx, z0 + dz, minY, cfg.topY() + roll, cfg.rules());
            }
        }
        return changed > 0;
    }

    /**
     * Applies the rules to the column from {@code minY} to {@code topY} (both inclusive); the first rule whose set
     * contains the block wins, and a block that already is the target block is left alone. Returns the count.
     */
    public static int fillColumn(WorldGenLevel level, int x, int z, int minY, int topY, List<StrataConfig.Rule> rules) {
        int changed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = Math.min(topY, level.getMaxBuildHeight() - 1);
        for (int y = minY; y <= top; y++) {
            pos.set(x, y, z);
            BlockState old = level.getBlockState(pos);
            for (StrataConfig.Rule rule : rules) {
                if (old.is(rule.from())) {
                    if (old.getBlock() != rule.to().getBlock()) {
                        level.setBlock(pos, rule.to(), 2);
                        changed++;
                    }
                    break;
                }
            }
        }
        return changed;
    }
}
