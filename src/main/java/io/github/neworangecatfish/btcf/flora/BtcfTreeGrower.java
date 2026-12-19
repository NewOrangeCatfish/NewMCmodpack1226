package io.github.neworangecatfish.btcf.flora;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * The tree a BTW sapling grows (BTW CE sapling growers): the sapling picks one grower by weight, oak 9 to 1 for the big oak,
 * spruce 1 to 1 for taiga and pine, birch always one, jungle 1 to 1 for the small and the big jungle tree. The big jungle tree
 * needs four jungle saplings in a 2x2; without them the small tree grows (BTW {@code needs_2x2}). The features are
 * {@code btcf:sapling/*} (tools/gen_tree_features.py): BTW's trunk heights with vanilla leaf shapes.
 * New code from the ideas (read: data/worldgen.json "trees"), not a translation.
 */
public class BtcfTreeGrower extends AbstractTreeGrower {
    /** One entry of a sapling's grower table. */
    public record Choice(String feature, int weight, boolean needs2x2) {}

    private final List<Choice> choices;

    public BtcfTreeGrower(List<Choice> choices) {
        this.choices = List.copyOf(choices);
    }

    public static BtcfTreeGrower oak() {
        return new BtcfTreeGrower(List.of(new Choice("oak", 9, false), new Choice("big_oak", 1, false)));
    }

    public static BtcfTreeGrower spruce() {
        return new BtcfTreeGrower(List.of(new Choice("taiga", 10, false), new Choice("taiga_pine", 10, false)));
    }

    public static BtcfTreeGrower birch() {
        return new BtcfTreeGrower(List.of(new Choice("birch", 10, false)));
    }

    public static BtcfTreeGrower jungle() {
        return new BtcfTreeGrower(List.of(new Choice("jungle", 10, false), new Choice("big_jungle", 10, true)));
    }

    public List<Choice> choices() {
        return choices;
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> key(String feature) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, new net.minecraft.resources.ResourceLocation("btcf", "sapling/" + feature));
    }

    /** Picks one choice by weight among those allowed (the 2x2 ones only when {@code big} is true). Pure, unit tested. */
    public static String pick(List<Choice> choices, boolean big, RandomSource random) {
        int total = 0;
        for (Choice c : choices) if (big || !c.needs2x2()) total += c.weight();
        int roll = random.nextInt(total);
        for (Choice c : choices) {
            if (!big && c.needs2x2()) continue;
            roll -= c.weight();
            if (roll < 0) return c.feature();
        }
        throw new IllegalStateException("empty grower table");
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean flowers) {
        return key(pick(choices, false, random));
    }

    @Override
    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random) {
        boolean anyBig = choices.stream().anyMatch(Choice::needs2x2);
        if (anyBig) {
            Block sapling = state.getBlock();
            for (int i = 0; i >= -1; i--) {
                for (int j = 0; j >= -1; j--) {
                    if (!twoByTwo(sapling, level, pos, i, j)) continue;
                    String feature = pick(choices, true, random);
                    if (choices.stream().anyMatch(c -> c.feature().equals(feature) && c.needs2x2())) return placeBig(level, generator, pos, state, random, feature, i, j);
                    return super.growTree(level, generator, pos, state, random);
                }
            }
        }
        return super.growTree(level, generator, pos, state, random);
    }

    private static boolean twoByTwo(Block sapling, BlockGetter level, BlockPos pos, int dx, int dz) {
        return level.getBlockState(pos.offset(dx, 0, dz)).is(sapling) && level.getBlockState(pos.offset(dx + 1, 0, dz)).is(sapling)
                && level.getBlockState(pos.offset(dx, 0, dz + 1)).is(sapling) && level.getBlockState(pos.offset(dx + 1, 0, dz + 1)).is(sapling);
    }

    private boolean placeBig(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random, String feature, int dx, int dz) {
        Registry<ConfiguredFeature<?, ?>> reg = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        ConfiguredFeature<?, ?> cf = reg.get(key(feature));
        if (cf == null) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        level.setBlock(pos.offset(dx, 0, dz), air, 4);
        level.setBlock(pos.offset(dx + 1, 0, dz), air, 4);
        level.setBlock(pos.offset(dx, 0, dz + 1), air, 4);
        level.setBlock(pos.offset(dx + 1, 0, dz + 1), air, 4);
        if (cf.place(level, generator, random, pos.offset(dx, 0, dz))) return true;
        level.setBlock(pos.offset(dx, 0, dz), state, 4);
        level.setBlock(pos.offset(dx + 1, 0, dz), state, 4);
        level.setBlock(pos.offset(dx, 0, dz + 1), state, 4);
        level.setBlock(pos.offset(dx + 1, 0, dz + 1), state, 4);
        return false;
    }
}
