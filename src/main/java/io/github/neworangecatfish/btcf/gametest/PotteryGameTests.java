package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.brick.BrickShape;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.HibachiBlock;
import io.github.neworangecatfish.btcf.heat.block.KilnBlock;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Headless tests of the wet pottery (package pottery): placing, support, drops, shapes, turntable chain, kiln firing. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PotteryGameTests {
    private static final String BATCH = "pottery";

    private static Block block(String name) {
        return BtcfBlocks.get(name);
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(1.5));
    }

    private static int count(GameTestHelper h, BlockPos rel, Item item) {
        return drops(h, rel).stream().filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static Item clay() {
        return Items.CLAY_BALL;
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void wetBrickItemsPlaceTheirBlocks(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(new BlockPos(5, 1, 3), Blocks.STONE);
        ItemStack brick = new ItemStack(BtcfItems.get("unfired_brick"), 2);
        ItemStack nether = new ItemStack(BtcfItems.get("unfired_nether_brick"), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, brick);
        InteractionResult r = brick.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(h.absolutePos(new BlockPos(3, 1, 3))), Direction.UP, h.absolutePos(new BlockPos(3, 1, 3)), false)));
        h.assertTrue(r.consumesAction() && brick.getCount() == 1, "wet brick used up one item");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == block("unfired_crude_brick_placed"), () -> "wet brick block placed");
        p.setItemInHand(InteractionHand.MAIN_HAND, nether);
        nether.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(h.absolutePos(new BlockPos(5, 1, 3))), Direction.UP, h.absolutePos(new BlockPos(5, 1, 3)), false)));
        h.assertBlock(new BlockPos(5, 2, 3), b -> b == block("unfired_nether_brick_placed"), () -> "wet nether brick block placed");
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void wetBricksTurnAndHaveBoxShapes(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockState x = block("unfired_crude_brick_placed").defaultBlockState().setValue(BrickShape.AXIS, Direction.Axis.X);
        BlockState z = x.rotate(Rotation.CLOCKWISE_90);
        h.assertTrue(z.getValue(BrickShape.AXIS) == Direction.Axis.Z, "a quarter turn lays the brick along Z");
        h.assertTrue(x.rotate(Rotation.CLOCKWISE_180) == x, "a half turn keeps the axis");
        BlockPos pos = h.absolutePos(new BlockPos(3, 2, 3));
        var level = h.getLevel();
        double xs = x.getShape(level, pos).bounds().getXsize(), zs = x.getShape(level, pos).bounds().getZsize();
        h.assertTrue(Math.abs(xs - 0.75) < 1e-6 && Math.abs(zs - 0.375) < 1e-6 && Math.abs(x.getShape(level, pos).bounds().getYsize() - 0.25) < 1e-6,
                "along X the brick is 12 x 4 x 6 sixteenths");
        h.assertTrue(Math.abs(z.getShape(level, pos).bounds().getXsize() - 0.375) < 1e-6, "along Z it is narrow in X");
        BlockState vase = block("unfired_vase").defaultBlockState(), urn = block("unfired_urn").defaultBlockState(), mould = block("unfired_mould").defaultBlockState();
        h.assertTrue(Math.abs(vase.getShape(level, pos).bounds().getYsize() - 1.0) < 1e-6 && Math.abs(vase.getShape(level, pos).bounds().getXsize() - 0.625) < 1e-6, "vase 10 wide, full height");
        h.assertTrue(Math.abs(urn.getShape(level, pos).bounds().getYsize() - 0.625) < 1e-6, "urn is 10 sixteenths high");
        h.assertTrue(Math.abs(mould.getShape(level, pos).bounds().getYsize() - 0.125) < 1e-6, "mould is 2 sixteenths high");
        h.assertTrue(block("unfired_crucible").defaultBlockState().getShape(level, pos).bounds().getYsize() == 1.0, "crucible is a full box");
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void wetPotteryBreaksWhenTheFloorGoes(GameTestHelper h) {
        String[] names = {"unfired_urn", "unfired_vase", "unfired_mould", "unfired_crucible", "unfired_planter", "unfired_crude_brick_placed"};
        BlockPos floor = new BlockPos(3, 1, 3), pos = new BlockPos(3, 2, 3);
        for (String n : names) {
            h.setBlock(floor, Blocks.STONE);
            h.assertTrue(block(n).defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(pos)), n + " stands on stone");
            h.setBlock(pos, block(n));
            h.setBlock(floor, Blocks.AIR);
            h.assertBlock(pos, b -> b == Blocks.AIR, () -> n + " broke when the floor went");
            h.assertTrue(!block(n).defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(pos)), n + " cannot stand on air");
            h.assertTrue(!drops(h, pos).isEmpty(), n + " dropped something");
            for (ItemEntity e : drops(h, pos)) e.discard();
        }
        h.setBlock(floor, Blocks.OAK_LEAVES);
        h.assertTrue(!block("unfired_urn").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(pos)), "no floor on leaves");
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void wetPotteryDrops(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3), pos = new BlockPos(3, 2, 3);
        h.setBlock(floor, Blocks.STONE);
        h.setBlock(pos, block("unfired_clay"));
        h.getLevel().destroyBlock(h.absolutePos(pos), true);
        h.assertTrue(count(h, pos, clay()) == 9, "a block of unfired clay gives 9 clay, got " + count(h, pos, clay()));
        drops(h, pos).forEach(e -> e.discard());
        h.setBlock(pos, block("unfired_crude_brick_placed"));
        h.getLevel().destroyBlock(h.absolutePos(pos), true);
        h.assertTrue(count(h, pos, BtcfItems.get("unfired_brick")) == 1, "a wet brick gives the wet brick item");
        drops(h, pos).forEach(e -> e.discard());
        h.setBlock(pos, block("unfired_nether_brick_placed"));
        h.getLevel().destroyBlock(h.absolutePos(pos), true);
        h.assertTrue(count(h, pos, BtcfItems.get("nether_sludge")) == 1, "a wet nether brick gives nether sludge");
        drops(h, pos).forEach(e -> e.discard());
        h.setBlock(pos, block("unfired_urn"));
        h.getLevel().destroyBlock(h.absolutePos(pos), true);
        h.assertTrue(count(h, pos, BtcfItems.get("unfired_urn")) == 1, "an unfired urn drops itself");
        h.succeed();
    }

    /** The whole shaping chain on a real turntable: clay block, crucible, planter, vase, urn, brick, gone; 8 turns each. */
    @GameTest(template = "arena", batch = BATCH, timeoutTicks = 100)
    public static void turntableShapesClayStepByStep(GameTestHelper h) {
        BlockPos table = new BlockPos(4, 1, 4), above = new BlockPos(4, 2, 4);
        h.setBlock(table, MachineRegistry.TURNTABLE.get());
        h.setBlock(above, block("unfired_clay"));
        TurntableBlockEntity be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(table), TurntableBlockEntity.class);
        String[] chain = {"unfired_crucible", "unfired_planter", "unfired_vase", "unfired_urn", "unfired_crude_brick_placed"};
        for (String next : chain) {
            for (int i = 0; i < 7; i++) {
                be.turn(h.getLevel(), h.absolutePos(table));
                h.assertTrue(!h.getBlockState(above).is(block(next)), "not " + next + " before the 8th turn (turn " + (i + 1) + ")");
            }
            be.turn(h.getLevel(), h.absolutePos(table));
            h.assertBlock(above, b -> b == block(next), () -> "after 8 turns the block is " + next);
        }
        for (int i = 0; i < 8; i++) be.turn(h.getLevel(), h.absolutePos(table));
        h.assertBlock(above, b -> b == Blocks.AIR, () -> "the last stage shaves the brick away");
        h.assertTrue(count(h, above, clay()) == 9, "clay ejected in all adds up to 9, got " + count(h, above, clay()));
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void kilnRecipesCoverTheWetPottery(GameTestHelper h) {
        Object[][] table = {
                {"unfired_crucible", "crucible", 4}, {"unfired_planter", "planter", 4}, {"unfired_vase", "vase", 4},
                {"unfired_urn", "urn", 4}, {"unfired_nether_brick_placed", "nether_brick", 4}, {"unfired_crude_brick_placed", "brick", 4}};
        for (Object[] row : table) {
            Optional<HeatRecipes.KilnMatch> m = HeatRecipes.findKiln(h.getLevel(), block((String) row[0]).defaultBlockState());
            h.assertTrue(m.isPresent(), "kiln recipe for " + row[0]);
            h.assertTrue(m.get().multiplier() == (int) row[2], row[0] + " multiplier");
            ItemStack out = m.get().outputs().get(0);
            Item want = "brick".equals(row[1]) ? Items.BRICK : ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, (String) row[1]));
            h.assertTrue(out.is(want), row[0] + " fires into " + row[1] + ", got " + out);
        }
        h.succeed();
    }

    private static void tick(GameTestHelper h, BlockPos rel) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        level.getBlockState(abs).tick(level, abs, level.random);
    }

    @GameTest(template = "arena", batch = BATCH, timeoutTicks = 100)
    public static void kilnFiresAWetUrn(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), HeatRegistry.HIBACHI.get().defaultBlockState().setValue(HibachiBlock.LIT, true));
        h.setBlock(new BlockPos(3, 2, 3), HeatRegistry.STOKED_FIRE.get().defaultBlockState());
        BlockPos kiln = new BlockPos(3, 3, 3), cooked = new BlockPos(3, 4, 3);
        h.setBlock(kiln, HeatRegistry.KILN.get().defaultBlockState().setValue(KilnBlock.COOK, 15));
        h.setBlock(cooked, block("unfired_urn"));
        h.setBlock(new BlockPos(2, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(4, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(3, 4, 2), HeatRegistry.LOOSE_BRICK.get());
        tick(h, kiln);
        h.assertBlock(cooked, b -> b == Blocks.AIR, () -> "the wet urn left the kiln top");
        Item urn = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "urn"));
        h.assertTrue(count(h, cooked, urn) == 1, "one fired urn dropped");
        h.succeed();
    }
    // a wet urn is multiplier 4: one step is 640 ticks with no fire ring, so after 700 ticks exactly one step has passed
    @GameTest(template = "arena", batch = "btcf_kiln_pace", timeoutTicks = 800)
    public static void kilnKeepsTheRecipesPace(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK); // keeps the hibachi lit
        h.setBlock(new BlockPos(3, 1, 3), HeatRegistry.HIBACHI.get().defaultBlockState().setValue(HibachiBlock.LIT, true));
        BlockPos fire = new BlockPos(3, 2, 3), kiln = new BlockPos(3, 3, 3), cooked = new BlockPos(3, 4, 3);
        h.setBlock(fire, HeatRegistry.STOKED_FIRE.get().defaultBlockState());
        h.setBlock(new BlockPos(2, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(4, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(3, 4, 2), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(kiln, HeatRegistry.KILN.get().defaultBlockState());
        h.setBlock(cooked, block("unfired_urn"));
        for (int t = 20; t < 700; t += 20) {
            h.runAtTickTime(t, () -> h.setBlock(fire, HeatRegistry.STOKED_FIRE.get().defaultBlockState()));
        }
        h.runAtTickTime(700, () -> {
            BlockState now = h.getBlockState(kiln);
            h.assertTrue(now.is(HeatRegistry.KILN.get()), "still a kiln, got " + now);
            h.assertTrue(now.getValue(KilnBlock.COOK) == 1, "one step after 700 ticks, got " + now.getValue(KilnBlock.COOK));
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void uncookedFoodItemsPlaceDropAndKeepBtwShapes(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        String[][] foods = {{"unbaked_cake", "uncooked_cake_block"}, {"unbaked_pumpkin_pie", "uncooked_pumpkin_pie_block"},
                {"bread_dough", "uncooked_bread_block"}, {"unbaked_cookies", "uncooked_cookies_block"}};
        for (int i = 0; i < foods.length; i++) {
            BlockPos floor = new BlockPos(2 + i, 1, 3), pos = floor.above();
            h.setBlock(floor, Blocks.STONE);
            ItemStack stack = new ItemStack(BtcfItems.get(foods[i][0]), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResult r = stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(h.absolutePos(floor)), Direction.UP, h.absolutePos(floor), false)));
            final String blockName = foods[i][1];
            h.assertTrue(r.consumesAction() && stack.getCount() == 1, foods[i][0] + " is placed");
            h.assertBlock(pos, b -> b == block(blockName), () -> blockName + " stands there");
            h.getLevel().destroyBlock(h.absolutePos(pos), true);
            h.assertTrue(count(h, pos, BtcfItems.get(foods[i][0])) == 1, blockName + " drops its item");
            drops(h, pos).forEach(e -> e.discard());
        }
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 3));
        h.assertTrue(Math.abs(block("uncooked_cake_block").defaultBlockState().getShape(level, at).bounds().getYsize() - 0.5) < 1e-6, "cake is 8 sixteenths high");
        h.assertTrue(Math.abs(block("uncooked_pumpkin_pie_block").defaultBlockState().getShape(level, at).bounds().getXsize() - 0.75) < 1e-6, "pie is 12 wide");
        BlockState cookies = block("uncooked_cookies_block").defaultBlockState().setValue(BrickShape.AXIS, Direction.Axis.X);
        h.assertTrue(Math.abs(cookies.getShape(level, at).bounds().getXsize() - 0.875) < 1e-6 && Math.abs(cookies.getShape(level, at).bounds().getYsize() - 0.0625) < 1e-6, "cookies along X: 14 x 1 x 6");
        h.assertTrue(cookies.rotate(Rotation.CLOCKWISE_90).getValue(BrickShape.AXIS) == Direction.Axis.Z, "cookies turn");
        h.succeed();
    }

    @GameTest(template = "arena", batch = BATCH)
    public static void kilnRecipesCoverTheUncookedFood(GameTestHelper h) {
        Object[][] table = {{"uncooked_cake_block", Items.CAKE, 1}, {"uncooked_pumpkin_pie_block", Items.PUMPKIN_PIE, 1},
                {"uncooked_bread_block", Items.BREAD, 1}, {"uncooked_cookies_block", Items.COOKIE, 8}};
        for (Object[] row : table) {
            Optional<HeatRecipes.KilnMatch> m = HeatRecipes.findKiln(h.getLevel(), block((String) row[0]).defaultBlockState());
            h.assertTrue(m.isPresent(), "kiln recipe for " + row[0]);
            ItemStack out = m.get().outputs().get(0);
            h.assertTrue(out.is((Item) row[1]) && out.getCount() == (int) row[2], row[0] + " bakes into " + row[1] + " x" + row[2] + ", got " + out);
        }
        h.succeed();
    }
}
