package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.brick.BrickPlacement;
import io.github.neworangecatfish.btcf.brick.BrickRegistry;
import io.github.neworangecatfish.btcf.brick.BrickShape;
import io.github.neworangecatfish.btcf.brick.CrudeBrickBlock;
import io.github.neworangecatfish.btcf.brick.CrudeBrickBlockEntity;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the sun-baked bricks (Getting Started: craft_wet_bricks, dry_bricks). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BrickGameTests {
    private static BlockState crude() {
        return BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get().defaultBlockState();
    }

    private static CrudeBrickBlockEntity be(GameTestHelper h, BlockPos rel) {
        return (CrudeBrickBlockEntity) h.getBlockEntity(rel);
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(1.5));
    }

    @GameTest(template = "arena", batch = "brick")
    public static void crudeBrickDriesInSunAndTurnsIntoBrick(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(pos, crude().setValue(BrickShape.AXIS, Direction.Axis.Z));
        CrudeBrickBlockEntity be = be(h, pos);
        be.setCounter(CrudeBrickBlockEntity.TIME_TO_COOK / 2);
        CrudeBrickBlockEntity.tick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), be, true);
        h.assertBlockState(pos, s -> s.getValue(CrudeBrickBlock.COOK) == 4, () -> "half dry shows stage 4");
        be.setCounter(CrudeBrickBlockEntity.TIME_TO_COOK - 1);
        CrudeBrickBlockEntity.tick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), be, true);
        h.assertBlock(pos, b -> b == BrickRegistry.PLACED_BRICK.get(), () -> "baked after 11900 sunny ticks");
        h.assertBlockState(pos, s -> s.getValue(BrickShape.AXIS) == Direction.Axis.Z, () -> "the brick keeps its direction");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "brick")
    public static void shadeKeepsProgressAndNoSkyIsNotSunny(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(pos, crude());
        CrudeBrickBlockEntity be = be(h, pos);
        be.setCounter(500);
        CrudeBrickBlockEntity.tick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), be, false);
        h.assertTrue(be.counter() == 500, "dry shade keeps the counter, got " + be.counter());
        h.setBlock(new BlockPos(3, 3, 3), Blocks.STONE);
        h.setBlock(new BlockPos(3, 4, 3), Blocks.STONE);
        // sky light is updated a few ticks after the roof goes up
        h.succeedWhen(() -> h.assertTrue(!CrudeBrickBlockEntity.isSunny(h.getLevel(), h.absolutePos(pos)), "a stone roof blocks the sun"));
    }

    @GameTest(template = "arena", batch = "brick")
    public static void bricksBreakWithoutFloorAndDrop(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3);
        h.setBlock(floor, Blocks.STONE);
        h.setBlock(new BlockPos(3, 2, 3), crude());
        h.setBlock(new BlockPos(5, 1, 5), Blocks.STONE);
        h.setBlock(new BlockPos(5, 2, 5), BrickRegistry.PLACED_BRICK.get().defaultBlockState());
        h.setBlock(floor, Blocks.AIR);
        h.setBlock(new BlockPos(5, 1, 5), Blocks.AIR);
        // waits on the blocks and the drops themselves (a fixed 3 ticks was flaky: the drop entity can arrive a tick later)
        h.startSequence().thenWaitUntil(() -> {
            h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "crude brick falls off");
            h.assertBlock(new BlockPos(5, 2, 5), b -> b == Blocks.AIR, () -> "fired brick falls off");
            boolean clay = drops(h, new BlockPos(3, 2, 3)).stream().anyMatch(e -> e.getItem().is(Items.CLAY_BALL));
            boolean brick = drops(h, new BlockPos(5, 2, 5)).stream().anyMatch(e -> e.getItem().is(Items.BRICK));
            h.assertTrue(clay, "the unfired brick drops its clay");
            h.assertTrue(brick, "the fired brick drops a brick");
        }).thenSucceed();
    }

    @GameTest(template = "arena", batch = "brick")
    public static void walkingCreatureTramplesCrudeBrickWhenTheModeSaysSo(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(pos, crude());
        boolean tramples = DifficultyData.current(h.getLevel().getServer()).getBool("ShouldCrudeClayBricksBeTrampled");
        Zombie pig = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        pig.setNoAi(true);
        pig.setPersistenceRequired();
        BlockPos abs = h.absolutePos(pos);
        h.getBlockState(pos).entityInside(h.getLevel(), abs, pig);
        boolean gone = h.getBlockState(pos).isAir();
        h.assertTrue(gone == tramples, "mode trample setting " + tramples + " but brick gone = " + gone);
        h.succeed();
    }

    private static InteractionResult useItem(GameTestHelper h, Player p, ItemStack stack, BlockPos rel, Direction face) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(rel)), face, h.absolutePos(rel), false);
        return stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest(template = "arena", batch = "brick")
    public static void crudeBrickItemPlacesTheBlock(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        ItemStack stack = new ItemStack(BtcfItems.get("unfired_crude_brick"), 2);
        InteractionResult r = useItem(h, p, stack, new BlockPos(3, 1, 3), Direction.UP);
        h.assertTrue(r.consumesAction(), "item use is consumed");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get(), () -> "crude brick placed on top");
        h.assertTrue(stack.getCount() == 1, "one brick used");
        h.assertTrue(be(h, new BlockPos(3, 2, 3)) != null, "block entity exists");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "brick")
    public static void brickItemPlacesFiredBrickViaPlacementHelper(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        ItemStack stack = new ItemStack(Items.BRICK, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(new BlockPos(3, 1, 3))), Direction.UP, h.absolutePos(new BlockPos(3, 1, 3)), false);
        BlockPlaceContext ctx = new BlockPlaceContext(p, InteractionHand.MAIN_HAND, stack, hit);
        InteractionResult r = BrickPlacement.place(ctx, stack, p);
        h.assertTrue(r.consumesAction(), "placed");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == BrickRegistry.PLACED_BRICK.get(), () -> "fired brick placed");
        h.assertTrue(stack.getCount() == 2, "one brick used (mock player is not creative), count " + stack.getCount());
        // no floor: refuses
        BlockHitResult hit2 = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(new BlockPos(5, 3, 5))), Direction.UP, h.absolutePos(new BlockPos(5, 3, 5)), false);
        h.assertTrue(!BrickPlacement.place(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, stack, hit2), stack, p).consumesAction(), "no floor, no brick");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "brick")
    public static void sideClickLaysBrickAlongTheWallAxis(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 3), Blocks.STONE);
        ItemStack stack = new ItemStack(BtcfItems.get("unfired_crude_brick"));
        // click the east face of the stone at (2,1,3): the brick goes to (3,1,3)? that is stone; use a floor at y=0 instead
        h.setBlock(new BlockPos(4, 1, 3), Blocks.AIR);
        h.setBlock(new BlockPos(4, 0, 3), Blocks.STONE);
        useItem(h, p, stack, new BlockPos(3, 1, 3), Direction.EAST);
        h.assertBlock(new BlockPos(4, 1, 3), b -> b == BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get(), () -> "placed beside the stone");
        h.assertBlockState(new BlockPos(4, 1, 3), s -> s.getValue(BrickShape.AXIS) == Direction.Axis.X, () -> "east face click lays it along X");
        h.succeed();
    }
}
