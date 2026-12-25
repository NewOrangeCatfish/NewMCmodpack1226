package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.underworld.PlantShapes;
import io.github.neworangecatfish.btcf.flora.BloodWoodLogBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Underworld's trees: the giant flowers of the Flower Fields, void trees and the hell trees of blood wood. */
public final class UnderworldFeatures {
    private UnderworldFeatures() {}

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, BtcfInfo.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> TULIP = FEATURES.register("nm_giant_tulip",
            () -> tree(UnderworldFeatures::tulip));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BULB = FEATURES.register("nm_giant_bulb",
            () -> tree(UnderworldFeatures::bulb));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> VOID_TREE = FEATURES.register("nm_void_tree",
            () -> tree(UnderworldFeatures::voidTree));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> HELL_TREE = FEATURES.register("nm_hell_tree",
            () -> tree(UnderworldFeatures::hellTree));

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }

    private interface Grower {
        boolean grow(WorldGenLevel level, BlockPos pos, RandomSource random);
    }

    private static Feature<NoneFeatureConfiguration> tree(Grower grower) {
        return new Feature<>(NoneFeatureConfiguration.CODEC) {
            @Override
            public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
                return grower.grow(context.level(), context.origin(), context.random());
            }
        };
    }

    private static boolean flowerGround(WorldGenLevel level, BlockPos below) {
        BlockState ground = level.getBlockState(below);
        return ground.is(UnderworldBlocks.FLOWER_GRASS.get()) || ground.is(UnderworldBlocks.FLOWER_DIRT.get());
    }

    private static boolean replaceable(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() || state.is(UnderworldBlocks.GOLD_LEAVES.get())
                || state.is(UnderworldBlocks.PLANT_MATTER.get());
    }

    private static boolean clear(WorldGenLevel level, BlockPos base, Iterable<int[]> offsets) {
        for (int[] o : offsets) {
            if (!replaceable(level, base.offset(o[0], o[1], o[2]))) return false;
        }
        return true;
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), 3);
    }

    private static void leaf(WorldGenLevel level, BlockPos pos, Block leaves) {
        if (replaceable(level, pos)) set(level, pos, leaves);
    }

    /** A stem of plant matter, leaves low on it, and a cup-shaped head. */
    private static boolean tulip(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int stem = 7 + random.nextInt(3);
        if (!flowerGround(level, pos.below()) || pos.getY() + stem + 4 >= level.getMaxBuildHeight()) return false;
        for (int i = 0; i < stem; i++) {
            if (!replaceable(level, pos.above(i))) return false;
        }
        BlockPos tip = pos.above(stem);
        if (!clear(level, tip, PlantShapes.TULIP_HEAD) || !clear(level, tip, PlantShapes.TULIP_LIP)) return false;
        Block leaves = UnderworldBlocks.GOLD_LEAVES.get();
        set(level, pos.below(), UnderworldBlocks.FLOWER_DIRT.get());
        int low = Math.min(3, stem / 3);
        for (int i = 0; i < stem; i++) {
            BlockPos at = pos.above(i);
            set(level, at, UnderworldBlocks.PLANT_MATTER.get());
            if (i > 0 && i <= low) {
                leaf(level, at.east(), leaves);
                leaf(level, at.west(), leaves);
                leaf(level, at.south(), leaves);
                leaf(level, at.north(), leaves);
                if (random.nextInt(3) == 0) {
                    leaf(level, at.offset(random.nextBoolean() ? 1 : -1, 0, random.nextBoolean() ? 1 : -1), leaves);
                }
            }
            if (i > 2 && random.nextInt(4) == 0) {
                int dx = random.nextInt(3) - 1;
                int dz = random.nextInt(3) - 1;
                if (dx != 0 || dz != 0) {
                    int length = 1 + random.nextInt(2);
                    for (int k = 1; k <= length; k++) leaf(level, at.offset(dx * k, 0, dz * k), leaves);
                }
            }
        }
        for (int[] o : PlantShapes.TULIP_HEAD) leaf(level, tip.offset(o[0], o[1], o[2]), leaves);
        for (int[] o : PlantShapes.TULIP_LIP) leaf(level, tip.offset(o[0], o[1], o[2]), leaves);
        leaf(level, tip.above(3), leaves);
        return true;
    }

    /** A bare stem with a ball of leaves on top. */
    private static boolean bulb(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int stem = 12 + random.nextInt(3);
        if (!flowerGround(level, pos.below()) || pos.getY() + stem + 5 >= level.getMaxBuildHeight()) return false;
        for (int i = 0; i < stem; i++) {
            if (!replaceable(level, pos.above(i))) return false;
        }
        java.util.List<int[]> ball = random.nextBoolean() ? PlantShapes.BULB_LARGE : PlantShapes.BULB_SMALL;
        BlockPos centre = pos.above(stem + 1);
        if (!clear(level, centre, ball)) return false;
        set(level, pos.below(), UnderworldBlocks.FLOWER_DIRT.get());
        for (int i = 0; i < stem; i++) set(level, pos.above(i), UnderworldBlocks.PLANT_MATTER.get());
        for (int[] o : ball) set(level, centre.offset(o[0], o[1], o[2]), UnderworldBlocks.GOLD_LEAVES.get());
        return true;
    }

    /** A thin trunk with a few short branches, each ending in a tuft of shadow leaves. */
    private static boolean voidTree(WorldGenLevel level, BlockPos pos, RandomSource random) {
        int trunk = 8 + random.nextInt(4);
        BlockState ground = level.getBlockState(pos.below());
        if (!(ground.is(UnderworldBlocks.VOID_STONE.get()) || ground.is(UnderworldBlocks.UNDER_GRASS.get()))) return false;
        if (pos.getY() + trunk + 2 >= level.getMaxBuildHeight()) return false;
        for (int i = 0; i < trunk; i++) {
            if (!level.isEmptyBlock(pos.above(i))) return false;
        }
        Block log = UnderworldBlocks.VOID_LOG.get();
        Block leaves = UnderworldBlocks.SHADOW_LEAVES.get();
        set(level, pos.below(), UnderworldBlocks.VOID_STONE.get());
        for (int i = 0; i < trunk; i++) set(level, pos.above(i), log);
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        boolean[] used = new boolean[ways.length];
        int branches = 3 + random.nextInt(2);
        for (int b = 0; b < branches; b++) {
            int way;
            do {
                way = random.nextInt(ways.length);
            } while (used[way]);
            used[way] = true;
            int from = 3 + random.nextInt(trunk - 4);
            int length = 2 + random.nextInt(2);
            BlockPos end = pos;
            for (int s = 1; s <= length; s++) {
                end = pos.offset(ways[way][0] * s, from + (s == length ? 1 : 0), ways[way][1] * s);
                set(level, end, log);
            }
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos at = end.offset(x, 1 + y, z);
                        if (random.nextInt(2) == 0 && level.isEmptyBlock(at)) set(level, at, leaves);
                    }
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (level.isEmptyBlock(pos.offset(x, trunk, z))) set(level, pos.offset(x, trunk, z), leaves);
            }
        }
        return true;
    }

    /** A young blood wood tree on hellstone, grown on the spot by the logs' own rules. */
    private static boolean hellTree(WorldGenLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).is(UnderworldBlocks.HELLSTONE.get())) return false;
        for (int i = 0; i < 4; i++) {
            if (!level.isEmptyBlock(pos.above(i))) return false;
        }
        BloodWoodLogBlock log = (BloodWoodLogBlock) BtcfBlocks.get("blood_wood_log");
        for (int i = 0; i < 3; i++) set(level, pos.above(i), log);
        BlockPos top = pos.above(3);
        level.setBlock(top, log.defaultBlockState().setValue(BloodWoodLogBlock.GROW, 1)
                .setValue(BloodWoodLogBlock.CAN_GROW, true), 3);
        BloodWoodLogBlock.growLeaves(level, top);
        log.grow(level, top, random);
        // The source then ripens the tree twice over a widening box, so it spreads a few blocks.
        for (int pass = 0; pass < 2; pass++) {
            int wide = 2 + pass;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-wide, 0, -wide), top.offset(wide, 2 + pass, wide))) {
                BlockState s = level.getBlockState(p);
                if (s.is(log) && s.getValue(BloodWoodLogBlock.GROW) != 0) log.grow(level, p.immutable(), random);
            }
        }
        return true;
    }
}
