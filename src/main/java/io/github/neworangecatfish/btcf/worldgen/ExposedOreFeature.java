package io.github.neworangecatfish.btcf.worldgen;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

/**
 * BTW CE's "exposed diamond" vein (air exposure ratio 1.0): a normal ore vein, but only blocks that touch air are
 * turned into ore. Vanilla's {@code discard_chance_on_air_exposure} can only drop exposed blocks, never require them,
 * so this needs its own feature. Reuses vanilla's {@link OreConfiguration} (targets and size) as config; the discard
 * chance field is ignored.
 */
public class ExposedOreFeature extends Feature<OreConfiguration> {
    public ExposedOreFeature() {
        super(OreConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<OreConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        OreConfiguration cfg = ctx.config();
        List<BlockPos> shape = VeinShape.blob(ctx.random(), ctx.origin(), cfg.size);
        int placed = 0;
        for (BlockPos pos : shape) {
            if (!level.ensureCanWrite(pos)) {
                continue;
            }
            BlockState old = level.getBlockState(pos);
            for (OreConfiguration.TargetBlockState target : cfg.targetStates) {
                if (target.target.test(old, ctx.random()) && touchesAir(level, pos)) {
                    level.setBlock(pos, target.state, 2);
                    placed++;
                    break;
                }
            }
        }
        return placed > 0;
    }

    /** True when any of the six neighbours is air (cave air counts). */
    public static boolean touchesAir(WorldGenLevel level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos n = pos.relative(dir);
            if (level.ensureCanWrite(n) && level.getBlockState(n).isAir()) {
                return true;
            }
        }
        return false;
    }
}
