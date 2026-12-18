package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.worldgen.BtcfWorldgen;
import io.github.neworangecatfish.btcf.worldgen.StrataConfig;
import io.github.neworangecatfish.btcf.worldgen.StrataLayers;
import io.github.neworangecatfish.btcf.worldgen.WorldgenIds;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Headless worldgen tests (strata, exposed diamond, biome modifiers, spawn rules). No EULA needed. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorldgenGameTests {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static ResourceLocation id(String path) {
        return new ResourceLocation(BtcfInfo.MOD_ID, path);
    }

    private static List<MobSpawnSettings.SpawnerData> spawns(Biome biome, MobCategory category) {
        return new ArrayList<>(biome.getMobSettings().getMobs(category).unwrap());
    }

    private static Biome biome(ServerLevel level, ResourceKey<Biome> key) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key);
    }

    @GameTest(template = "empty")
    public static void worldgenDataAndBlockAreRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ForgeRegistries.BLOCKS.containsKey(WorldgenIds.DEEP_STRATA_STONE), "deep strata block registered");
        helper.assertTrue(ForgeRegistries.ITEMS.containsKey(WorldgenIds.DEEP_STRATA_STONE), "deep strata item registered");
        for (String name : new String[] {"strata_deep", "diamond_exposed", "deep_brown_mushrooms"}) {
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).containsKey(id(name)),
                    "configured feature " + name + " loaded from data");
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(id(name)),
                    "placed feature " + name + " loaded from data");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomeModifiersAddFeaturesToOverworldOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var placedRegistry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        PlacedFeature strata = placedRegistry.get(id("strata_deep"));
        PlacedFeature diamond = placedRegistry.get(id("diamond_exposed"));
        PlacedFeature mushrooms = placedRegistry.get(id("deep_brown_mushrooms"));
        for (ResourceKey<Biome> key : List.of(Biomes.PLAINS, Biomes.DESERT, Biomes.DEEP_DARK, Biomes.LUSH_CAVES)) {
            Biome b = biome(level, key);
            helper.assertTrue(has(b, GenerationStep.Decoration.TOP_LAYER_MODIFICATION, strata), key.location() + " has strata in the last step");
            helper.assertTrue(has(b, GenerationStep.Decoration.UNDERGROUND_ORES, diamond), key.location() + " has exposed diamond in the ore step");
            helper.assertTrue(has(b, GenerationStep.Decoration.UNDERGROUND_DECORATION, mushrooms), key.location() + " has deep mushrooms");
        }
        Biome nether = biome(level, Biomes.NETHER_WASTES);
        helper.assertTrue(!has(nether, GenerationStep.Decoration.TOP_LAYER_MODIFICATION, strata), "nether has no strata");
        helper.assertTrue(!has(nether, GenerationStep.Decoration.UNDERGROUND_ORES, diamond), "nether has no exposed diamond");
        helper.succeed();
    }

    private static boolean has(Biome biome, GenerationStep.Decoration step, PlacedFeature feature) {
        List<HolderSet<PlacedFeature>> steps = biome.getGenerationSettings().features();
        if (step.ordinal() >= steps.size()) {
            return false;
        }
        return steps.get(step.ordinal()).stream().anyMatch(h -> h.value() == feature);
    }

    @GameTest(template = "empty")
    public static void spawnRulesFollowBtw(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Desert, beach, river: no passive animals (BTW clears the creature list).
        for (ResourceKey<Biome> key : List.of(Biomes.DESERT, Biomes.BEACH, Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.SNOWY_BEACH)) {
            List<MobSpawnSettings.SpawnerData> creatures = spawns(biome(level, key), MobCategory.CREATURE);
            for (MobSpawnSettings.SpawnerData d : creatures) {
                helper.assertTrue(d.type == EntityType.BAT, key.location() + " still spawns creature " + EntityType.getKey(d.type));
            }
        }
        // Swamp: no sheep or cows (witch weight cannot be set data-only, see docs/threads/port-worldgen.md).
        Biome swamp = biome(level, Biomes.SWAMP);
        for (MobSpawnSettings.SpawnerData d : spawns(swamp, MobCategory.CREATURE)) {
            helper.assertTrue(d.type != EntityType.SHEEP && d.type != EntityType.COW, "swamp has no sheep or cows");
        }
        // Hills get horses 5 / 2-6.
        boolean horse = false;
        for (MobSpawnSettings.SpawnerData d : spawns(biome(level, Biomes.WINDSWEPT_HILLS), MobCategory.CREATURE)) {
            if (d.type == EntityType.HORSE) {
                horse = true;
                helper.assertTrue(d.getWeight().asInt() == 5 && d.minCount == 2 && d.maxCount == 6, "horse row is 5 / 2-6");
            }
        }
        helper.assertTrue(horse, "windswept hills spawn horses");
        helper.succeed();
    }

    /** One column: only blocks of the replaceable set at or below the line change; ore, air and bedrock stay. */
    @GameTest(template = "empty")
    public static void strataColumnReplacesOnlyBaseStoneBelowTheLine(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StrataConfig cfg = (StrataConfig) level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(id("strata_deep")).config();
        BlockPos base = helper.absolutePos(new BlockPos(0, 30, 0));
        Block[] column = {Blocks.STONE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.DIAMOND_ORE, Blocks.AIR, Blocks.BEDROCK, Blocks.STONE, Blocks.STONE};
        for (int i = 0; i < column.length; i++) {
            level.setBlock(base.above(i), column[i].defaultBlockState(), 2);
        }
        // Line at offset 5 (inclusive): offsets 0..5 may change, 6 and 7 must not.
        int changed = io.github.neworangecatfish.btcf.worldgen.StrataFeature.fillColumn(level, base.getX(), base.getZ(),
                base.getY(), base.getY() + 5, cfg.replaceable(), cfg.state());
        Block deep = BtcfWorldgen.DEEP_STRATA_STONE;
        Block[] expected = {deep, deep, deep, Blocks.DIAMOND_ORE, Blocks.AIR, Blocks.BEDROCK, Blocks.STONE, Blocks.STONE};
        for (int i = 0; i < column.length; i++) {
            Block actual = level.getBlockState(base.above(i)).getBlock();
            helper.assertTrue(actual == expected[i], "offset " + i + " expected " + ForgeRegistries.BLOCKS.getKey(expected[i]) + " but was " + ForgeRegistries.BLOCKS.getKey(actual));
        }
        helper.assertTrue(changed == 3, "3 blocks changed, was " + changed);
        for (int i = 0; i < column.length; i++) {
            level.setBlock(base.above(i), AIR, 2);
        }
        helper.succeed();
    }

    /** The real placed feature, run over a whole chunk with the data-pack config: line at y -40 or -39 per column. */
    @GameTest(template = "empty")
    public static void strataFeatureSwapsStoneBelowMinus40AndKeepsTheRest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("strata_deep"));
        BlockPos chunkMin = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX() & ~15, level.getMinBuildHeight(), helper.absolutePos(BlockPos.ZERO).getZ() & ~15);
        // Use a column far from the test box so no other test is touched: chunk corner plus (7, ., 9).
        int x = chunkMin.getX() + 7;
        int z = chunkMin.getZ() + 9;
        int[] ys = {-58, -45, -41, -40, StrataLayers.DEEP_TOP_Y + 2, -20, 10};
        List<BlockState> before = new ArrayList<>();
        for (int y : ys) {
            BlockPos p = new BlockPos(x, y, z);
            before.add(level.getBlockState(p));
            level.setBlock(p, y < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
        }
        BlockPos ore = new BlockPos(x, -50, z);
        BlockState oreBefore = level.getBlockState(ore);
        level.setBlock(ore, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(), 2);

        boolean ran = configured.place(level, level.getChunkSource().getGenerator(),
                RandomSource.create(1218L), chunkMin);
        helper.assertTrue(ran, "strata feature reported a change");

        Block deep = BtcfWorldgen.DEEP_STRATA_STONE;
        helper.assertTrue(level.getBlockState(new BlockPos(x, -58, z)).getBlock() == deep, "y -58 is deep strata");
        helper.assertTrue(level.getBlockState(new BlockPos(x, -45, z)).getBlock() == deep, "y -45 is deep strata");
        helper.assertTrue(level.getBlockState(new BlockPos(x, -41, z)).getBlock() == deep, "y -41 is deep strata");
        helper.assertTrue(level.getBlockState(new BlockPos(x, -40, z)).getBlock() == deep, "y -40 is deep strata (line is at least -40)");
        helper.assertTrue(level.getBlockState(new BlockPos(x, StrataLayers.DEEP_TOP_Y + 2, z)).getBlock() == Blocks.DEEPSLATE, "y -38 stays deepslate");
        helper.assertTrue(level.getBlockState(new BlockPos(x, -20, z)).getBlock() == Blocks.DEEPSLATE, "y -20 stays vanilla deepslate");
        helper.assertTrue(level.getBlockState(new BlockPos(x, 10, z)).getBlock() == Blocks.STONE, "y 10 stays stone");
        helper.assertTrue(level.getBlockState(ore).getBlock() == Blocks.DEEPSLATE_DIAMOND_ORE, "ore in the deep layer stays ore");
        // Bedrock row of the flat test world is untouched.
        helper.assertTrue(level.getBlockState(new BlockPos(x, level.getMinBuildHeight(), z)).getBlock() == Blocks.BEDROCK, "bedrock stays");

        for (int i = 0; i < ys.length; i++) {
            level.setBlock(new BlockPos(x, ys[i], z), before.get(i), 2);
        }
        level.setBlock(ore, oreBefore, 2);
        helper.succeed();
    }

    /** Exposed ore: every placed ore touches air; a vein deep inside solid stone places nothing; a vein at a cave places some. */
    @GameTest(template = "empty")
    public static void exposedOreOnlyPlacesBlocksThatTouchAir(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ExposedFixture solid = new ExposedFixture(level, helper.absolutePos(new BlockPos(0, 30, 0)), false);
        ExposedFixture cave = new ExposedFixture(level, helper.absolutePos(new BlockPos(30, 30, 0)), true);
        try {
            int solidPlaced = solid.runVeins(40);
            helper.assertTrue(solidPlaced == 0, "no ore inside sealed stone, but " + solidPlaced + " placed");
            int cavePlaced = cave.runVeins(40);
            helper.assertTrue(cavePlaced > 0, "ore placed at the cave wall");
            int unexposed = cave.countOreWithoutAirNeighbour();
            helper.assertTrue(unexposed == 0, unexposed + " ore blocks have no air neighbour");
        } finally {
            solid.clear();
            cave.clear();
        }
        helper.succeed();
    }

    /** A 11x11x11 stone cube, optionally with a 3x3x3 air cave in the middle. */
    private static final class ExposedFixture {
        private static final int HALF = 5;
        private final ServerLevel level;
        private final BlockPos centre;
        private final OreConfiguration cfg = new OreConfiguration(
                List.of(OreConfiguration.target(new BlockMatchTest(Blocks.STONE), Blocks.DIAMOND_ORE.defaultBlockState())), 7);

        ExposedFixture(ServerLevel level, BlockPos centre, boolean cave) {
            this.level = level;
            this.centre = centre;
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(-HALF, -HALF, -HALF), centre.offset(HALF, HALF, HALF))) {
                level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            if (cave) {
                for (BlockPos p : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
                    level.setBlock(p, AIR, 2);
                }
            }
        }

        int runVeins(int count) {
            int placed = 0;
            for (int seed = 0; seed < count; seed++) {
                BlockPos origin = centre.offset(seed % 3 - 1, 0, seed % 2);
                FeaturePlaceContext<OreConfiguration> ctx = new FeaturePlaceContext<>(Optional.empty(), level,
                        level.getChunkSource().getGenerator(), RandomSource.create(seed), origin, cfg);
                BtcfWorldgen.EXPOSED_ORE_FEATURE.place(ctx);
            }
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(-HALF, -HALF, -HALF), centre.offset(HALF, HALF, HALF))) {
                if (level.getBlockState(p).is(Blocks.DIAMOND_ORE)) {
                    placed++;
                }
            }
            return placed;
        }

        int countOreWithoutAirNeighbour() {
            int bad = 0;
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(-HALF, -HALF, -HALF), centre.offset(HALF, HALF, HALF))) {
                if (level.getBlockState(p).is(Blocks.DIAMOND_ORE)) {
                    boolean air = false;
                    for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                        air |= level.getBlockState(p.relative(d)).isAir();
                    }
                    if (!air) {
                        bad++;
                    }
                }
            }
            return bad;
        }

        void clear() {
            for (BlockPos p : BlockPos.betweenClosed(centre.offset(-HALF, -HALF, -HALF), centre.offset(HALF, HALF, HALF))) {
                level.setBlock(p, AIR, 2);
            }
        }
    }
}
