package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.storage.LidBlock;
import io.github.neworangecatfish.btcf.storage.StorageBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * BTW's replacement of the bonus chest (BonusBasketGenerator): "bonus chest" in the world options puts an oak bark box
 * holding one golden dung near the spawn point. Goes down to the first block that is neither air nor leaves, then tries
 * 4 spots within 3 blocks sideways and 2 up or down and uses the first free one with a solid top below. Registered as
 * {@code btcf:bonus_basket}; {@code data/minecraft/worldgen/configured_feature/bonus_chest.json} points vanilla's bonus chest here.
 * New code from the idea of BTW's class (read).
 */
public class BonusBasketFeature extends Feature<NoneFeatureConfiguration> {
    public BonusBasketFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The spots a basket may go to, in the order they are tried: pure, so a test can reproduce the draw. */
    public static BlockPos spot(RandomSource random, BlockPos ground) {
        return ground.offset(random.nextInt(4) - random.nextInt(4), random.nextInt(3) - random.nextInt(3), random.nextInt(4) - random.nextInt(4));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos.MutableBlockPos p = ctx.origin().mutable();
        BlockState s = level.getBlockState(p);
        while (p.getY() > level.getMinBuildHeight() + 1 && (s.isAir() || s.is(net.minecraft.tags.BlockTags.LEAVES))) {
            p.move(Direction.DOWN);
            s = level.getBlockState(p);
        }
        BlockPos ground = p.above().immutable();
        for (int i = 0; i < 4; i++) {
            BlockPos at = spot(random, ground);
            if (level.isEmptyBlock(at) && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                level.setBlock(at, BtcfBlocks.get("oak_bark_box").defaultBlockState().setValue(LidBlock.FACING, facing), 2);
                if (level.getBlockEntity(at) instanceof StorageBlockEntity box) {
                    box.set(0, new ItemStack(BtcfItems.get("golden_dung")));
                }
                return true;
            }
        }
        return false;
    }
}
