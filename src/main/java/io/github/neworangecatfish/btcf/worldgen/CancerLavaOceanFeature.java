package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.core.nightmare.CancerRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;

/**
 * Cancer Mode lava oceans (Nightmare Mode 1.1.6, MIT, ChunkProviderGenerateMixin.funnyLavaOcean; new code): in chunks made while
 * the mode is on, one water block in eight of the open water below sea level is lava.
 */
public class CancerLavaOceanFeature extends Feature<NoneFeatureConfiguration> {
    public CancerLavaOceanFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (!NightmareToggles.cancer()) {
            return false;
        }
        BlockPos o = ctx.origin();
        flood(ctx.level(), new BlockPos(o.getX() & ~15, 0, o.getZ() & ~15), 16, ctx.level().getSeaLevel() - 1, ctx.random());
        return true;
    }

    /** Goes down every column of a {@code size} square from {@code topY} while there is water, and returns the blocks made lava. */
    public static int flood(WorldGenLevel level, BlockPos corner, int size, int topY, RandomSource random) {
        int made = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                pos.set(corner.getX() + x, topY, corner.getZ() + z);
                FluidState fluid = level.getFluidState(pos);
                while (fluid.is(FluidTags.WATER) && pos.getY() > level.getMinBuildHeight()) {
                    if (level.getBlockState(pos).is(Blocks.WATER) && fluid.isSource()
                            && random.nextInt(CancerRules.LAVA_OCEAN_ODDS) == 0) {
                        level.setBlock(pos, Blocks.LAVA.defaultBlockState(), 2);
                        made++;
                    }
                    pos.move(0, -1, 0);
                    fluid = level.getFluidState(pos);
                }
            }
        }
        return made;
    }
}
