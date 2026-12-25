package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfCreativeTabs;
import io.github.neworangecatfish.btcf.registry.BtcfFlammability;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.registry.BtcfSounds;
import io.github.neworangecatfish.btcf.registry.BtcfTags;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Registration and stat tests for the BTW blocks and items. Headless, no EULA: `tools/run_gametests.sh`. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RegistryGameTests {

    private static long count(Iterable<net.minecraft.resources.ResourceLocation> keys) {
        long n = 0;
        for (var k : keys) if (BtcfInfo.MOD_ID.equals(k.getNamespace())) n++;
        return n;
    }

    @GameTest(template = "empty")
    public static void registrationCounts(GameTestHelper helper) {
        var blocks = RegistrySpec.blocks().blocks;
        List<String> missing = new ArrayList<>();
        for (var b : blocks) {
            if (!ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, b.name))) missing.add("block " + b.name);
            if (b.kind.equals("torch") && !ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, b.name + "_wall"))) missing.add("block " + b.name + "_wall");
            if (b.blockItem == null && !ForgeRegistries.ITEMS.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, b.name))) missing.add("item " + b.name);
        }
        for (var i : RegistrySpec.items().items) {
            if (!ForgeRegistries.ITEMS.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, i.name))) missing.add("item " + i.name);
        }
        helper.assertTrue(missing.isEmpty(), "not registered: " + missing);
        // other threads' blocks live in the same namespace, so the namespace holds at least ours
        helper.assertTrue(count(ForgeRegistries.BLOCKS.getKeys()) >= blocks.size(), "btcf block count");
        // blocks owned by other threads must not be in our spec (a duplicate id would crash the game)
        for (var e : RegistrySpec.external().blocks) {
            helper.assertTrue(blocks.stream().noneMatch(b -> b.name.equals(e.id)), "external block also in spec: " + e.id);
        }
        helper.assertTrue(count(ForgeRegistries.SOUND_EVENTS.getKeys()) == BtcfSounds.eventCount(), "sound events");
        helper.assertTrue(count(BuiltInRegistries.CREATIVE_MODE_TAB.keySet()) >= BtcfCreativeTabs.TABS.size(), "creative tabs");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockStatsMatchSpec(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        for (var s : RegistrySpec.blocks().blocks) {
            Block b = BtcfBlocks.get(s.name);
            BlockState st = b.defaultBlockState();
            float hard = st.getDestroySpeed(helper.getLevel(), BlockPos.ZERO);
            if (Math.abs(hard - s.hardness) > 1e-4) bad.add(s.name + " hardness " + hard + " vs " + s.hardness);
            // StairBlock reports its base block's blast resistance, so stairs are skipped here
            if (!s.kind.equals("stairs") && Math.abs(b.getExplosionResistance() - s.resistance) > 1e-4 && s.hardness >= 0) bad.add(s.name + " resistance " + b.getExplosionResistance() + " vs " + s.resistance);
            if (st.getLightEmission() != s.light && !(b instanceof io.github.neworangecatfish.btcf.extras.CandleBlock) /* the lit state gives 15 * count / 4 */) bad.add(s.name + " light " + st.getLightEmission() + " vs " + s.light);
            if (s.level != null && s.badBreak == null && !s.noDrops && !st.requiresCorrectToolForDrops()) bad.add(s.name + " should need a tool");
        }
        helper.assertTrue(bad.isEmpty(), "block stat mismatches: " + bad.stream().limit(5).toList() + " (" + bad.size() + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlockCanBePlaced(GameTestHelper helper) {
        BlockPos pos = new BlockPos(0, 1, 0);
        List<String> bad = new ArrayList<>();
        for (var s : RegistrySpec.blocks().blocks) {
            Block b = BtcfBlocks.get(s.name);
            helper.setBlock(pos, b);
            if (!helper.getBlockState(pos).is(b)) bad.add(s.name);
        }
        helper.setBlock(pos, Blocks.AIR);
        helper.assertTrue(bad.isEmpty(), "blocks that did not place: " + bad);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lootTablesAndTagsLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        List<String> bad = new ArrayList<>();
        for (var s : RegistrySpec.blocks().blocks) {
            Block b = BtcfBlocks.get(s.name);
            if (server.getLootData().getLootTable(b.getLootTable()) == LootTable.EMPTY) bad.add(s.name);
        }
        helper.assertTrue(bad.isEmpty(), "blocks without a loot table: " + bad.stream().limit(5).toList());
        BlockState anyPick = null;
        for (var s : RegistrySpec.blocks().blocks) {
            if ("pickaxe".equals(s.tool)) { anyPick = BtcfBlocks.get(s.name).defaultBlockState(); break; }
        }
        helper.assertTrue(anyPick != null && anyPick.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "mineable/pickaxe tag has btcf blocks");
        BlockState chiselable = null;
        for (var s : RegistrySpec.blocks().blocks) {
            if (s.chisel) { chiselable = BtcfBlocks.get(s.name).defaultBlockState(); break; }
        }
        helper.assertTrue(chiselable != null && chiselable.is(BtcfTags.MINEABLE_WITH_CHISEL), "mineable/chisel tag has btcf blocks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itemStatsMatchSpec(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        for (var s : RegistrySpec.items().items) {
            Item it = BtcfItems.get(s.name);
            ItemStack st = new ItemStack(it);
            if (s.kind.equals("armor")) {
                ArmorItem a = (ArmorItem) it;
                if (a.getDefense() != s.armor.points) bad.add(s.name + " defense " + a.getDefense());
                if (st.getMaxDamage() != s.armor.durability) bad.add(s.name + " durability " + st.getMaxDamage());
            } else if (s.durability != null && st.getMaxDamage() != s.durability) {
                bad.add(s.name + " durability " + st.getMaxDamage() + " vs " + s.durability);
            }
            if (s.food != null) {
                var f = it.getFoodProperties(st, null);
                // The BTW food table (port-food-death) owns nutrition: foods of the "raw points" classes show 1 shank for 1 to 3 points.
                var btw = io.github.neworangecatfish.btcf.core.food.FoodTable.get().food("btcf:" + s.name);
                int wantNutrition = btw != null ? btw.vanillaNutrition() : s.food.nutrition;
                if (f == null || f.getNutrition() != wantNutrition || Math.abs(f.getSaturationModifier() - s.food.saturation) > 1e-4) bad.add(s.name + " food");
            } else if (it.isEdible()) {
                bad.add(s.name + " is edible but the spec has no food");
            }
        }
        helper.assertTrue(bad.isEmpty(), "item stat mismatches: " + bad.stream().limit(5).toList() + " (" + bad.size() + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelPickaxeNumbers(GameTestHelper helper) {
        Item pick = BtcfItems.get("steel_pickaxe");
        helper.assertTrue(pick instanceof PickaxeItem p && p.getTier().getLevel() == 4, "steel pickaxe is tier 4");
        helper.assertTrue(new ItemStack(pick).getMaxDamage() == 2250, "steel pickaxe has 2250 uses");
        helper.assertTrue(((PickaxeItem) pick).getTier().getSpeed() == 12.0F, "steel speed 12");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelAndFire(GameTestHelper helper) {
        // BTW nethercoal burns 3200 (data/items.json furnace_burn_time); BTW furnaces double it, here x1 (heat package), campfire and oven ask raw
        int raw = ForgeHooks.getBurnTime(new ItemStack(BtcfItems.get("nethercoal")), null);
        helper.assertTrue(raw == 3200, "nethercoal raw burn time " + raw);
        int burn = ForgeHooks.getBurnTime(new ItemStack(BtcfItems.get("nethercoal")), RecipeType.SMELTING);
        helper.assertTrue(burn == 3200, "nethercoal burn time in a furnace (BTW doubled it, halved again with the cook times) " + burn);
        helper.assertTrue(ForgeHooks.getBurnTime(new ItemStack(Items.STONE), RecipeType.SMELTING) == 0, "vanilla stone does not burn");
        long flammable = RegistrySpec.blocks().blocks.stream().filter(b -> b.flammable != null).count();
        helper.assertTrue(flammable > 0, "spec has flammable blocks");
        helper.assertTrue(BtcfFlammability.apply() == flammable, "all flammable blocks got fire chances");
        var first = RegistrySpec.blocks().blocks.stream().filter(b -> b.flammable != null).findFirst().orElseThrow();
        BlockState st = BtcfBlocks.get(first.name).defaultBlockState();
        int odds = ((FireBlock) Blocks.FIRE).getIgniteOdds(st);
        helper.assertTrue(odds == first.flammable[0], "ignite odds of " + first.name + " = " + odds + " expected " + first.flammable[0]);
        helper.succeed();
    }

    /** Parts: the collision box of a placed corner and siding follows their facing. */
    @GameTest(template = "empty")
    public static void partShapes(GameTestHelper helper) {
        var level = helper.getLevel();
        Block corner = BtcfBlocks.get("oak_corner");
        BlockState ne = corner.defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.block.PartBlock.Quad8.FACING, net.minecraft.core.Direction.EAST)
                .setValue(io.github.neworangecatfish.btcf.block.PartBlock.Quad8.HALF, net.minecraft.world.level.block.state.properties.Half.BOTTOM);
        var b = ne.getShape(level, BlockPos.ZERO).bounds();
        helper.assertTrue(Math.abs(b.minX - 0.5) < 1e-6 && Math.abs(b.maxX - 1.0) < 1e-6 && Math.abs(b.maxY - 0.5) < 1e-6 && Math.abs(b.maxZ - 0.5) < 1e-6,
                "north-east bottom corner box: " + b);
        Block siding = BtcfBlocks.get("stone_siding");
        BlockState up = siding.defaultBlockState().setValue(io.github.neworangecatfish.btcf.block.PartBlock.Dir6.FACING, net.minecraft.core.Direction.UP);
        var s = up.getShape(level, BlockPos.ZERO).bounds();
        helper.assertTrue(Math.abs(s.minY - 0.5) < 1e-6 && Math.abs(s.maxY - 1.0) < 1e-6, "siding facing up is the top half: " + s);
        BlockState column = BtcfBlocks.get("oak_column").defaultBlockState();
        var c = column.getShape(level, BlockPos.ZERO).bounds();
        helper.assertTrue(Math.abs(c.getXsize() - 0.625) < 1e-6 && Math.abs(c.getYsize() - 1.0) < 1e-6, "column is 10 wide and full height: " + c);
        helper.succeed();
    }

    /** BTW shapes of the decorative parts: fence arms connect and reach 1.5 high, a hanging pedestal is narrow at the bottom, bench and table heights. */
    @GameTest(template = "empty", batch = "part_decor")
    public static void partDecor(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos a = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos b = a.east();
        level.setBlock(a, BtcfBlocks.get("oak_wall").defaultBlockState(), 3);
        level.setBlock(b, BtcfBlocks.get("oak_wall").defaultBlockState(), 3);
        BlockState sa = level.getBlockState(a);
        helper.assertTrue(sa.getValue(io.github.neworangecatfish.btcf.block.PartBlock.Fence4.EAST), "oak_wall connects to a neighbouring decorative wall");
        helper.assertFalse(sa.getValue(io.github.neworangecatfish.btcf.block.PartBlock.Fence4.NORTH), "no connection toward air");
        var col = sa.getCollisionShape(level, a).bounds();
        helper.assertTrue(Math.abs(col.maxY - 1.5) < 1e-6 && Math.abs(col.maxX - 1.0) < 1e-6 && Math.abs(col.minX - 0.375) < 1e-6, "fence collision: " + col);
        var vis = sa.getShape(level, a).bounds();
        helper.assertTrue(Math.abs(vis.maxY - 1.0) < 1e-6, "fence outline is one block tall: " + vis);
        var stone = BtcfBlocks.get("stone_wall").defaultBlockState().getShape(level, a).bounds();
        helper.assertTrue(Math.abs(stone.getXsize() - 0.5) < 1e-6, "stone decorative wall post is 8 wide: " + stone);
        BlockState top = BtcfBlocks.get("oak_pedestal").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.block.PartBlock.Half2.HALF, net.minecraft.world.level.block.state.properties.Half.TOP);
        var corner = net.minecraft.world.phys.shapes.Shapes.box(0, 0, 0, 0.1, 0.1, 0.1);
        helper.assertTrue(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(BtcfBlocks.get("oak_pedestal").defaultBlockState().getShape(level, a), corner,
                net.minecraft.world.phys.shapes.BooleanOp.AND), "standing pedestal has its wide base at the bottom");
        helper.assertFalse(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(top.getShape(level, a), corner,
                net.minecraft.world.phys.shapes.BooleanOp.AND), "hanging pedestal is narrow at the bottom");
        var bench = BtcfBlocks.get("oak_bench").defaultBlockState().getShape(level, a).bounds();
        helper.assertTrue(Math.abs(bench.maxY - 0.5) < 1e-6 && Math.abs(bench.minY) < 1e-6, "bench is 8 high with a leg: " + bench);
        var table = BtcfBlocks.get("oak_table").defaultBlockState().getShape(level, a).bounds();
        helper.assertTrue(Math.abs(table.maxY - 1.0) < 1e-6, "table is full height: " + table);
        BlockState vm = BtcfBlocks.get("oak_moulding").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.block.PartBlock.Edge12.EDGE, io.github.neworangecatfish.btcf.block.PartBlock.Edge.VERTICAL)
                .setValue(io.github.neworangecatfish.btcf.block.PartBlock.Edge12.FACING, net.minecraft.core.Direction.EAST);
        var vb = vm.getShape(level, a).bounds();
        helper.assertTrue(Math.abs(vb.getYsize() - 1.0) < 1e-6 && Math.abs(vb.getXsize() - 0.5) < 1e-6 && Math.abs(vb.minX - 0.5) < 1e-6 && Math.abs(vb.maxZ - 0.5) < 1e-6,
                "vertical moulding on the north-east edge: " + vb);
        level.removeBlock(a, false);
        level.removeBlock(b, false);
        helper.succeed();
    }

    private static int dropCount(GameTestHelper helper, String block, ItemStack tool, String item) {
        BlockState st = BtcfBlocks.get(block).defaultBlockState();
        int n = 0;
        for (ItemStack d : Block.getDrops(st, helper.getLevel(), helper.absolutePos(BlockPos.ZERO), null, null, tool)) {
            var key = ForgeRegistries.ITEMS.getKey(d.getItem());
            if (key != null && key.toString().equals(item)) n += d.getCount();
        }
        return n;
    }

    /** BTW drop rules: the wrong tool breaks a block into its components (data/blocks.json dropComponentItemsOnBadBreak). */
    @GameTest(template = "empty")
    public static void dropRules(GameTestHelper h) {
        ItemStack hand = ItemStack.EMPTY;
        ItemStack ironAxe = new ItemStack(net.minecraft.world.item.Items.IRON_AXE);
        ItemStack stoneAxe = new ItemStack(net.minecraft.world.item.Items.STONE_AXE);
        ItemStack shovel = new ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL);
        h.assertTrue(dropCount(h, "wicker_block", hand, "btcf:wicker_pane") == 3 && dropCount(h, "wicker_block", hand, "btcf:saw_dust") == 6,
                "wicker block by hand drops 3 wicker panes and 6 saw dust");
        h.assertTrue(dropCount(h, "wicker_block", hand, "btcf:wicker_block") == 0, "wicker block by hand does not drop itself");
        h.assertTrue(dropCount(h, "wicker_block", ironAxe, "btcf:wicker_block") == 1 && dropCount(h, "wicker_block", ironAxe, "btcf:saw_dust") == 0,
                "wicker block with an axe drops itself");
        h.assertTrue(dropCount(h, "hopper", stoneAxe, "btcf:hopper") == 0 && dropCount(h, "hopper", stoneAxe, "btcf:gear") == 1,
                "hopper needs an iron axe, a stone axe breaks it into parts");
        h.assertTrue(dropCount(h, "hopper", ironAxe, "btcf:hopper") == 1, "hopper with an iron axe drops itself");
        h.assertTrue(dropCount(h, "farmland", hand, "btcf:dirt_pile") == 6 && dropCount(h, "farmland", shovel, "btcf:loose_dirt") == 1,
                "farmland: dirt piles by hand, loose dirt with a shovel");
        h.assertTrue(dropCount(h, "oak_siding", hand, "btcf:saw_dust") == 2 && dropCount(h, "oak_siding", ironAxe, "btcf:oak_siding") == 1,
                "wood parts: saw dust by hand, themselves with an axe");
        h.assertTrue(dropCount(h, "upper_strata_rough_stone", hand, "btcf:stone_piece") == 8, "rough stone breaks into 8 stone pieces");
        h.assertTrue(dropCount(h, "infested_stone", ironAxe, "btcf:infested_stone") == 0, "infested stone drops nothing");
        h.assertTrue(dropCount(h, "stone_brick_slab", hand, "btcf:loose_stone_brick_slab") == 1, "stone brick slab by hand drops a loose slab");
        h.succeed();
    }
}
