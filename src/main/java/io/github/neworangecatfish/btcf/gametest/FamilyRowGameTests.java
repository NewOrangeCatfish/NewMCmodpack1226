package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.flora.BtcfTreeGrower;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import io.github.neworangecatfish.btcf.mob.AnimalFoods;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import io.github.neworangecatfish.btcf.placed.CraftedSounds;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Evidence for the feature rows the audit used to list as work in progress (tools/audit_features.py reads the method names
 * of this class): falling sand and gravel slabs, the block families BTW packs into one id, the BTW sapling trees, the
 * placed urn under a hopper, and the items whose BTW class only sets data.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FamilyRowGameTests {
    private static Block block(String n) {
        return BtcfBlocks.get(n);
    }

    private static Item item(String n) {
        return BtcfItems.get(n);
    }

    // ---------------------------------------------------------------- falling slabs

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void aSandSlabWithNothingUnderItFallsAndKeepsBeingASlab(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos start = new BlockPos(3, 5, 3), landed = new BlockPos(3, 2, 3);
        h.setBlock(start, block("sand_slab").defaultBlockState());
        h.succeedWhen(() -> {
            h.assertBlockPresent(block("sand_slab"), landed);
            h.assertTrue(h.getBlockState(landed).getValue(SlabBlock.TYPE) == SlabType.BOTTOM, "it is still a single slab");
            h.assertBlockNotPresent(block("sand_slab"), start);
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void twoGravelSlabsJoinIntoADoubleSlab(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos floor = new BlockPos(3, 2, 3);
        h.setBlock(floor, block("gravel_slab").defaultBlockState());
        h.setBlock(new BlockPos(3, 6, 3), block("gravel_slab").defaultBlockState());
        h.succeedWhen(() -> {
            h.assertBlockPresent(block("gravel_slab"), floor);
            h.assertTrue(h.getBlockState(floor).getValue(SlabBlock.TYPE) == SlabType.DOUBLE, "the two slabs joined into a double slab; floor " + h.getBlockState(floor) + ", above " + h.getBlockState(floor.above()) + ", items "
                    + h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(floor)).inflate(3)).size());
            h.assertBlockNotPresent(block("gravel_slab"), new BlockPos(3, 3, 3));
        });
    }


    private static int drops(GameTestHelper h, BlockState state, ItemStack tool, String id) {
        int n = 0;
        for (ItemStack d : Block.getDrops(state, h.getLevel(), h.absolutePos(BlockPos.ZERO), null, null, tool)) {
            var key = ForgeRegistries.ITEMS.getKey(d.getItem());
            if (key != null && key.toString().equals(id)) n += d.getCount();
        }
        return n;
    }

    @GameTest(template = "empty")
    public static void sandAndGravelSlabsDropPilesWithoutAShovel(GameTestHelper h) {
        for (String[] s : new String[][] {{"sand_slab", "btcf:sand_pile"}, {"gravel_slab", "btcf:gravel_pile"}, {"sand_and_gravel_slab", "btcf:gravel_pile"}}) {
            BlockState st = block(s[0]).defaultBlockState();
            h.assertTrue(drops(h, st, ItemStack.EMPTY, s[1]) == 3, s[0] + " by hand drops 3 piles");
            h.assertTrue(drops(h, st, ItemStack.EMPTY, "btcf:" + s[0]) == 0, s[0] + " by hand does not drop itself");
            h.assertTrue(drops(h, st, new ItemStack(Items.IRON_SHOVEL), "btcf:" + s[0]) == 1, s[0] + " with a shovel drops itself");
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- block families (BTW metadata subtypes)

    /** Every BTW subtype of a metadata block is its own registered block here (the audit's variants_todo list). */
    private static final Map<String, List<String>> FAMILIES = Map.ofEntries(
            Map.entry("sand_and_gravel_slab", List.of("sand_slab", "gravel_slab")),
            Map.entry("loose_white_cobble", List.of("loose_white_cobble", "loose_white_cobble_stairs", "loose_white_cobble_slab")),
            Map.entry("white_cobble_wall", List.of("white_cobble_wall", "white_cobblestone_wall", "mossy_white_cobble_wall")),
            Map.entry("white_stone_brick_block", List.of("white_stone_brick_block", "white_stone_brick_mossy", "white_stone_brick_cracked", "white_stone_brick_chiseled")),
            Map.entry("white_stone_stairs", List.of("white_stone_stairs", "white_cobble_stairs")),
            Map.entry("dirt_slab", List.of("dirt_slab", "grass_slab", "dirt_slab_packed", "loose_dirt_slab")),
            Map.entry("aesthetic_non_opaque", List.of("urn_block", "lightning_rod", "wicker_slab", "white_cobblestone_slab", "stone_moulding", "stone_column", "stone_pedestal", "stone_table")),
            Map.entry("unfired_pottery", List.of("unfired_clay", "unfired_crucible", "unfired_mould", "unfired_planter", "unfired_urn", "unfired_vase")),
            Map.entry("planter", List.of("planter", "planter_soil", "planter_soil_fertilized", "planter_soul_sand")),
            Map.entry("companion_cube", List.of("companion_cube", "companion_slab")),
            Map.entry("loose_cobblestone", List.of("loose_cobblestone", "loose_cobbled_deepslate", "loose_deep_strata_cobblestone")),
            Map.entry("loose_cobblestone_slab", List.of("loose_cobblestone_slab", "loose_cobbled_deepslate_slab", "loose_deep_strata_cobblestone_slab")),
            Map.entry("loose_stone_brick", List.of("loose_stone_brick", "loose_deepslate_brick", "loose_deep_strata_stone_brick")),
            Map.entry("loose_stone_brick_slab", List.of("loose_stone_brick_slab", "loose_deepslate_brick_slab", "loose_deep_strata_stone_brick_slab")),
            Map.entry("cobblestone_slab", List.of("cobblestone_slab", "deep_strata_cobblestone_slab")),
            Map.entry("stone_brick_slab", List.of("stone_brick_slab", "deep_strata_stone_brick_slab")),
            Map.entry("stone_slab", List.of("stone_slab", "deep_strata_stone_slab")),
            Map.entry("saplings", List.of("oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling")));

    @GameTest(template = "empty")
    public static void everyBtwSubtypeOfAPackedBlockIsItsOwnRegisteredBlock(GameTestHelper h) {
        for (var family : FAMILIES.entrySet()) {
            for (String name : family.getValue()) {
                var key = new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, name);
                h.assertTrue(ForgeRegistries.BLOCKS.containsKey(key), family.getKey() + ": no block btcf:" + name);
            }
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- BTW sapling trees

    private static TreeConfiguration config(GameTestHelper h, String feature) {
        ConfiguredFeature<?, ?> cf = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(BtcfTreeGrower.key(feature));
        if (cf == null || !(cf.feature() instanceof TreeFeature)) throw new IllegalStateException("no tree feature btcf:sapling/" + feature);
        return (TreeConfiguration) cf.config();
    }

    @GameTest(template = "empty")
    public static void saplingTreeHeightsAreBtwsMinAndMaxAndNothingOutside(GameTestHelper h) {
        Object[][] expected = {{"oak", 4, 6}, {"big_oak", 5, 16}, {"taiga", 6, 9}, {"taiga_pine", 7, 11}, {"birch", 5, 7}, {"jungle", 4, 10}, {"big_jungle", 10, 30}};
        RandomSource r = RandomSource.create(99L);
        for (Object[] e : expected) {
            TreeConfiguration c = config(h, (String) e[0]);
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
            for (int i = 0; i < 6000; i++) {
                int t = c.trunkPlacer.getTreeHeight(r);
                lo = Math.min(lo, t);
                hi = Math.max(hi, t);
            }
            h.assertTrue(lo == (int) e[1] && hi == (int) e[2], e[0] + " trunk heights " + lo + ".." + hi + ", BTW says " + e[1] + ".." + e[2]);
        }
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void aFullGrownOakSaplingGrowsATrunkOfBtwHeight(GameTestHelper h) {
        BlockPos soil = new BlockPos(3, 1, 3), at = soil.above();
        h.setBlock(soil, Blocks.DIRT);
        BlockState sapling = block("oak_sapling").defaultBlockState();
        h.setBlock(at, sapling);
        var grower = new BtcfTreeGrower(List.of(new BtcfTreeGrower.Choice("oak", 1, false)));
        boolean grown = grower.growTree(h.getLevel(), h.getLevel().getChunkSource().getGenerator(), h.absolutePos(at), sapling, h.getLevel().random);
        h.assertTrue(grown, "the grower placed a tree");
        int trunk = 0;
        for (int dy = 0; dy < 12; dy++) {
            BlockState s = h.getBlockState(at.above(dy));
            var id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
            if (s.is(net.minecraft.tags.BlockTags.LOGS) || (id != null && id.getPath().endsWith("_stump"))) trunk++;
            else break;
        }
        h.assertTrue(trunk >= 4 && trunk <= 6, "an oak trunk is 4 to 6 blocks, was " + trunk);
        h.succeed();
    }


    // ---------------------------------------------------------------- pumpkins

    private static int itemsAround(GameTestHelper h, BlockPos rel, Item item) {
        AABB box = new AABB(h.absolutePos(rel)).inflate(2);
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, box, x -> x.getItem().is(item))) n += e.getItem().getCount();
        return n;
    }

    @GameTest(template = "arena")
    public static void aCarvedPumpkinBurstsIntoNothingAndAJackOLanternIntoOneCandle(GameTestHelper h) {
        BlockPos carved = new BlockPos(2, 2, 2), jack = new BlockPos(5, 2, 5);
        h.setBlock(carved, block("carved_pumpkin"));
        h.setBlock(jack, block("jack_o_lantern"));
        ((io.github.neworangecatfish.btcf.farm.GourdBlock) block("carved_pumpkin")).burst(h.getLevel(), h.absolutePos(carved));
        ((io.github.neworangecatfish.btcf.farm.GourdBlock) block("jack_o_lantern")).burst(h.getLevel(), h.absolutePos(jack));
        h.assertTrue(h.getBlockState(carved).isAir() && h.getBlockState(jack).isAir(), "both burst");
        h.assertTrue(itemsAround(h, carved, Items.PUMPKIN_SEEDS) == 0, "a carved pumpkin drops no seeds");
        h.assertTrue(itemsAround(h, jack, item("candle")) == 1, "a jack o'lantern drops one candle");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void waterPutsAJackOLanternOutAndReturnsTheCandle(GameTestHelper h) {
        BlockPos jack = new BlockPos(3, 2, 3);
        h.setBlock(jack.below(), Blocks.STONE);
        h.setBlock(jack, block("jack_o_lantern").defaultBlockState().setValue(io.github.neworangecatfish.btcf.farm.CarvedPumpkinBlock.FACING, Direction.EAST));
        h.setBlock(jack.above(), Blocks.WATER);
        BlockPos abs = h.absolutePos(jack);
        h.getBlockState(jack).randomTick(h.getLevel(), abs, h.getLevel().random);
        BlockState now = h.getBlockState(jack);
        h.assertTrue(now.is(block("carved_pumpkin")), "the lantern turned into a carved pumpkin");
        h.assertTrue(now.getValue(io.github.neworangecatfish.btcf.farm.CarvedPumpkinBlock.FACING) == Direction.EAST, "it keeps its facing");
        h.assertTrue(itemsAround(h, jack, item("candle")) == 1, "the candle was spat out");
        h.succeed();
    }

    // ---------------------------------------------------------------- placed urn and the soul hopper

    private static void floorRoom(GameTestHelper h) {
        MachineTestSupport.floor(h);
    }

    @GameTest(template = "arena")
    public static void theUrnItemPlacesAnUrnBlockThatDropsTheUrnAgain(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        Player p = h.makeMockPlayer();
        ItemStack st = new ItemStack(item("urn"));
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        BlockPos abs = h.absolutePos(new BlockPos(3, 1, 3));
        st.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, st, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        h.assertBlockPresent(block("urn_block"), new BlockPos(3, 2, 3));
        h.assertTrue(drops(h, block("urn_block").defaultBlockState(), ItemStack.EMPTY, "btcf:urn") == 1, "a broken urn block drops the urn item");
        h.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        h.succeedWhen(() -> h.assertBlockNotPresent(block("urn_block"), new BlockPos(3, 2, 3)));
    }

    private static MechanicalHopperBlockEntity soulHopper(GameTestHelper h, BlockPos pos) {
        MachineTestSupport.clean(h);
        h.setBlock(pos, MachineRegistry.HOPPER.get());
        MechanicalHopperBlockEntity be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pos), MechanicalHopperBlockEntity.class);
        be.setItem(MechanicalHopperBlockEntity.FILTER_SLOT, new ItemStack(Items.SOUL_SAND));
        return be;
    }

    @GameTest(template = "machine_room", timeoutTicks = 100)
    public static void aPoweredSoulHopperTurnsAnUrnBelowIntoASoulUrnAtEightSouls(GameTestHelper h) {
        floorRoom(h);
        BlockPos hopper = new BlockPos(4, 2, 4), urn = new BlockPos(4, 1, 4);
        h.setBlock(urn, block("urn_block"));
        MechanicalHopperBlockEntity be = soulHopper(h, hopper);
        MachineTestSupport.power(h, hopper, true);
        be.addSouls(h.getLevel(), h.absolutePos(hopper), 8);
        h.assertBlockNotPresent(block("urn_block"), urn);
        h.assertTrue(h.getBlockState(hopper).is(MachineRegistry.HOPPER.get()), "the hopper did not blow up");
        h.assertTrue(be.souls() == 0, "the souls went into the urn");
        AABB box = new AABB(h.absolutePos(urn)).inflate(1.5);
        int soulUrns = h.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(item("soul_urn"))).size();
        h.assertTrue(soulUrns == 1, "one soul urn item was ejected, saw " + soulUrns);
        h.succeed();
    }

    @GameTest(template = "machine_room", timeoutTicks = 100)
    public static void aSoulHopperWithoutAnUrnOverloadsAtEightSouls(GameTestHelper h) {
        floorRoom(h);
        BlockPos hopper = new BlockPos(4, 2, 4);
        MechanicalHopperBlockEntity be = soulHopper(h, hopper);
        MachineTestSupport.power(h, hopper, true);
        be.addSouls(h.getLevel(), h.absolutePos(hopper), 8);
        h.assertBlockPresent(MachineRegistry.HOPPER.get(), hopper); // BTW: a turning hopper lets its souls out instead
        MachineTestSupport.power(h, hopper, false);
        be.addSouls(h.getLevel(), h.absolutePos(hopper), 8);
        h.assertBlockNotPresent(MachineRegistry.HOPPER.get(), hopper);
        h.succeed();
    }


    @GameTest(template = "arena", timeoutTicks = 60)
    public static void theBonusChestIsReplacedByABarkBoxWithGoldenDung(GameTestHelper h) {
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        BlockPos origin = h.absolutePos(new BlockPos(3, 5, 3));
        var level = h.getLevel();
        boolean placed = false;
        for (long seed = 1; seed <= 40 && !placed; seed++) {
            placed = io.github.neworangecatfish.btcf.worldgen.BtcfWorldgen.BONUS_BASKET_FEATURE.place(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE, level,
                    level.getChunkSource().getGenerator(), RandomSource.create(seed), origin);
        }
        h.assertTrue(placed, "the feature found a free spot on the floor");
        AABB around = new AABB(origin).inflate(5, 6, 5);
        boolean found = false;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(around.minX, around.minY, around.minZ), BlockPos.containing(around.maxX, around.maxY, around.maxZ))) {
            if (level.getBlockState(p).is(block("oak_bark_box"))) {
                var be = level.getBlockEntity(p);
                found = be instanceof io.github.neworangecatfish.btcf.storage.StorageBlockEntity box && box.get(0).is(item("golden_dung"));
            }
        }
        h.assertTrue(found, "an oak bark box holds one golden dung");
        h.assertTrue(ForgeRegistries.FEATURES.containsKey(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "bonus_basket")), "the feature is registered");
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(net.minecraft.data.worldgen.features.MiscOverworldFeatures.BONUS_CHEST);
        h.assertTrue(configured != null && configured.feature() == io.github.neworangecatfish.btcf.worldgen.BtcfWorldgen.BONUS_BASKET_FEATURE, "vanilla's bonus chest points at the basket");
        h.succeed();
    }

    // ---------------------------------------------------------------- items whose BTW class only sets data

    @GameTest(template = "empty")
    public static void dataItemsKeepTheirBtwBurnTimesAndFoodEffects(GameTestHelper h) {
        h.assertTrue(BtcfItems.burnTime(item("straw")) == 25, "straw is kindling (25)");
        h.assertTrue(BtcfItems.burnTime(item("white_wool_piece")) == 25, "a wool piece is kindling (25)");
        h.assertTrue(BtcfItems.burnTime(item("white_knit_wool")) == 50, "knit wool burns 50");
        h.assertTrue(BtcfItems.burnTime(item("knitting_needles")) == 50, "knitting needles burn 50 (shaft)");
        var food = item("creeper_oysters").getFoodProperties(new ItemStack(item("creeper_oysters")), null);
        h.assertTrue(food != null, "creeper oysters are food");
        boolean poison = food.getEffects().stream().anyMatch(p -> p.getFirst().getEffect() == MobEffects.POISON && p.getFirst().getDuration() == 100 && p.getSecond() == 1.0F);
        h.assertTrue(poison, "creeper oysters always poison for 5 seconds");
        for (String s : new String[] {"soap", "mysterious_gland", "ancient_prophecy", "wheat", "straw", "knitting_needles"}) {
            h.assertTrue(ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, s)), "item " + s + " is registered");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theHarvestedWheatItemFeedsHerbivoresAndPigs(GameTestHelper h) {
        ItemStack wheat = new ItemStack(item("wheat"));
        h.assertTrue(AnimalFoods.foodValue(AnimalSpecies.COW, wheat) == 12800, "cow btcf:wheat 6400 x 2");
        h.assertTrue(AnimalFoods.foodValue(AnimalSpecies.SHEEP, wheat) == 19200, "sheep btcf:wheat 6400 x 3");
        h.assertTrue(AnimalFoods.foodValue(AnimalSpecies.PIG, wheat) == 19200, "pig btcf:wheat 6400 x 3");
        h.assertTrue(AnimalFoods.foodValue(AnimalSpecies.CHICKEN, wheat) == 0, "a chicken does not eat wheat");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void creeperOystersSquelchOncePerCraftTick(GameTestHelper h) {
        SimpleContainer grid = new SimpleContainer(9);
        h.assertTrue(!CraftedSounds.usesOysters(grid), "an empty grid has no oysters");
        grid.setItem(4, new ItemStack(item("creeper_oysters")));
        h.assertTrue(CraftedSounds.usesOysters(grid), "oysters in the grid");
        java.util.UUID who = java.util.UUID.randomUUID();
        h.assertTrue(CraftedSounds.oysterSoundDue(who, 100L), "the first craft of a tick plays the sound");
        h.assertTrue(!CraftedSounds.oysterSoundDue(who, 100L), "a second craft in the same tick does not");
        h.assertTrue(CraftedSounds.oysterSoundDue(who, 101L), "the next tick does again");
        h.succeed();
    }
}
