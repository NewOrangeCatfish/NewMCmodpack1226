package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.MillEntity;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.power.PulleyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Rope placed and taken back by hand (BTW rope ladders), how it holds a pulley platform, and placing the mills by item. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RopeAndMillGameTests {
    private static final String ARENA = "power_arena";

    private static InteractionResult useOn(GameTestHelper h, ServerPlayer p, ItemStack stack, BlockPos rel) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = h.absolutePos(rel);
        return p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
    }

    private static boolean rope(GameTestHelper h, BlockPos rel) {
        return h.getBlockState(rel).is(PowerRegistry.ROPE.get());
    }

    private static void clearDrops(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(8, 8, 8))).inflate(12)).forEach(ItemEntity::discard);
    }

    @GameTest(template = ARENA, batch = "rope_ladder", timeoutTicks = 100)
    public static void ropeOnAnAnchorLetsDownARopeLadder(GameTestHelper h) {
        BlockPos anchor = new BlockPos(3, 9, 3);
        h.setBlock(anchor, PowerRegistry.ANCHOR.get());
        h.setBlock(new BlockPos(3, 5, 3), Blocks.STONE);
        ServerPlayer p = join(h, new BlockPos(3, 9, 1));
        ItemStack stack = new ItemStack(PowerRegistry.ROPE_ITEM.get(), 10);
        h.assertTrue(useOn(h, p, stack, anchor).consumesAction(), "rope hung under the anchor");
        h.assertTrue(rope(h, anchor.below()) && stack.getCount() == 9, "one rope block");
        h.assertTrue(useOn(h, p, stack, anchor).consumesAction(), "using it on the anchor again lengthens the rope");
        h.assertTrue(useOn(h, p, stack, anchor.below()).consumesAction(), "so does using it on the rope");
        h.assertTrue(rope(h, anchor.below(2)) && rope(h, anchor.below(3)) && stack.getCount() == 7, "three rope blocks, " + stack.getCount());
        h.assertTrue(!useOn(h, p, stack, anchor).consumesAction() && stack.getCount() == 7, "no room over the floor: nothing used");
        h.assertTrue(h.getBlockState(anchor.below()).isLadder(h.getLevel(), h.absolutePos(anchor.below()), p), "climbable");

        // an empty hand on the anchor takes back the lowest block only
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().clearContent();
        BlockPos abs = h.absolutePos(anchor);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(!rope(h, anchor.below(3)) && rope(h, anchor.below(2)), "the lowest rope came back");
        h.assertTrue(p.getInventory().countItem(PowerRegistry.ROPE_ITEM.get()) == 1, "into the inventory");

        h.setBlock(anchor, Blocks.AIR);
        h.runAfterDelay(2, () -> {
            h.assertTrue(!rope(h, anchor.below()) && !rope(h, anchor.below(2)), "rope falls when its anchor goes");
            int dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(5),
                    e -> e.getItem().is(PowerRegistry.ROPE_ITEM.get())).stream().mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(dropped == 2, "both ropes dropped, got " + dropped);
            clearDrops(h);
            succeed(h, p);
        });
    }

    @GameTest(template = ARENA, batch = "rope_holds", timeoutTicks = 200)
    public static void aRopeLadderUnderTheAnchorHoldsItInPlace(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 9, 3);
        BlockPos anchor = pulley.below(2);
        h.setBlock(pulley, PowerRegistry.PULLEY.get());
        h.setBlock(pulley.below(), PowerRegistry.ROPE.get());
        h.setBlock(anchor, PowerRegistry.ANCHOR.get());
        h.setBlock(anchor.below(), PowerRegistry.ROPE.get());
        for (int x = 2; x <= 4; x++) for (int z = 2; z <= 4; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), PulleyBlockEntity.class).addRope(5);
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(PowerRegistry.ANCHOR.get(), anchor);
            h.assertTrue(rope(h, anchor.below()), "the ladder is untouched");
            h.setBlock(anchor.below(), Blocks.AIR);
            // a neighbour change makes the pulley look again
            h.setBlock(pulley.west(), Blocks.STONE);
            h.setBlock(pulley.west(), Blocks.AIR);
            h.succeedWhen(() -> h.assertTrue(!h.getBlockState(anchor).is(PowerRegistry.ANCHOR.get()), "without the ladder it lowers"));
        });
    }

    @GameTest(template = ARENA, batch = "rope_raise", timeoutTicks = 200)
    public static void raisingTheAnchorBreaksALadderHungFromIt(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 9, 3);
        BlockPos anchor = pulley.below(3);
        h.setBlock(pulley, PowerRegistry.PULLEY.get());
        h.setBlock(pulley.below(), PowerRegistry.ROPE.get());
        h.setBlock(pulley.below(2), PowerRegistry.ROPE.get());
        h.setBlock(anchor, PowerRegistry.ANCHOR.get());
        h.setBlock(anchor.below(), PowerRegistry.ROPE.get());
        h.setBlock(anchor.below(2), PowerRegistry.ROPE.get());
        RealModTestSupport.powerPulleyFromWest(h, pulley, PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.X));
        h.succeedWhen(() -> {
            h.assertBlockPresent(PowerRegistry.ANCHOR.get(), pulley.below());
            h.assertTrue(!rope(h, anchor) && !rope(h, anchor.below()) && !rope(h, anchor.below(2)), "no rope is left floating");
        });
    }

    private static BlockState axle(Direction.Axis axis) {
        return PowerRegistry.AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, axis);
    }

    private static java.util.List<MillEntity> mills(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(MillEntity.class, new AABB(h.absolutePos(rel)).inflate(0.4));
    }

    /** Uses the mill item on a plain axle and checks exactly one mill of the right kind appears there and one item is used. */
    private static void placeMill(GameTestHelper h, ServerPlayer p, Item item, BlockPos clicked, BlockPos centre,
                                  net.minecraft.world.entity.EntityType<?> type) {
        ItemStack stack = new ItemStack(item, 2);
        InteractionResult r = useOn(h, p, stack, clicked);
        h.assertTrue(r.consumesAction(), item + " placed: " + r);
        var found = mills(h, centre);
        h.assertTrue(found.size() == 1 && found.get(0).getType() == type, "one mill at " + centre + ": " + found);
        h.assertTrue(stack.getCount() == 1, "one item used");
        h.assertTrue(!useOn(h, p, stack, clicked).consumesAction() && stack.getCount() == 1, "no second mill on the same axle");
        found.forEach(MillEntity::discard);
    }

    @GameTest(template = ARENA, batch = "mill_wind", timeoutTicks = 100)
    public static void windMillItemHangsAMillOnAHorizontalAxle(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        ServerPlayer p = join(h, new BlockPos(8, 1, 8));
        h.setBlock(c, axle(Direction.Axis.Y));
        ItemStack wrong = new ItemStack(PowerRegistry.WINDMILL.get());
        h.assertTrue(!useOn(h, p, wrong, c).consumesAction() && wrong.getCount() == 1, "not on a vertical axle");
        h.setBlock(c, axle(Direction.Axis.X));
        h.setBlock(c.above(3), Blocks.STONE);
        h.assertTrue(!useOn(h, p, wrong, c).consumesAction() && wrong.getCount() == 1, "not without room for the blades");
        h.setBlock(c.above(3), Blocks.AIR);
        placeMill(h, p, PowerRegistry.WINDMILL.get(), c, c, PowerRegistry.WINDMILL_ENTITY.get());
        succeed(h, p);
    }

    @GameTest(template = ARENA, batch = "mill_water", timeoutTicks = 100)
    public static void waterWheelItemHangsAWheelOnAHorizontalAxle(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        ServerPlayer p = join(h, new BlockPos(8, 1, 8));
        h.setBlock(c, axle(Direction.Axis.Z));
        placeMill(h, p, PowerRegistry.WATER_WHEEL.get(), c, c, PowerRegistry.WATER_WHEEL_ENTITY.get());
        succeed(h, p);
    }

    @GameTest(template = ARENA, batch = "mill_vertical", timeoutTicks = 100)
    public static void verticalMillItemNeedsAColumnOfSevenAxles(GameTestHelper h) {
        BlockPos bottom = new BlockPos(8, 3, 8);
        ServerPlayer p = join(h, new BlockPos(8, 1, 2));
        for (int i = 0; i < 6; i++) h.setBlock(bottom.above(i), axle(Direction.Axis.Y));
        p.setXRot(-30.0F);
        ItemStack short_ = new ItemStack(PowerRegistry.VERTICAL_WINDMILL.get());
        h.assertTrue(!useOn(h, p, short_, bottom).consumesAction() && short_.getCount() == 1, "six axles are not enough");
        h.setBlock(bottom.above(6), axle(Direction.Axis.Y));
        placeMill(h, p, PowerRegistry.VERTICAL_WINDMILL.get(), bottom, bottom.above(3), PowerRegistry.VERTICAL_WINDMILL_ENTITY.get());
        p.setXRot(30.0F); // looking down, the column hangs below the clicked axle
        placeMill(h, p, PowerRegistry.VERTICAL_WINDMILL.get(), bottom.above(6), bottom.above(3), PowerRegistry.VERTICAL_WINDMILL_ENTITY.get());
        succeed(h, p);
    }

    /** Breaking the mill must hand back a plain column: its axles stay, all seven. */
    @GameTest(template = ARENA, batch = "mill_broken", timeoutTicks = 100)
    public static void breakingAVerticalMillKeepsItsColumn(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 6, 8);
        for (int dy = -3; dy <= 3; dy++) h.setBlock(c.above(dy), axle(Direction.Axis.Y));
        var m = PowerRegistry.VERTICAL_WINDMILL_ENTITY.get().create(h.getLevel());
        Vec3 v = h.absoluteVec(Vec3.atCenterOf(c));
        m.setPos(v.x, v.y, v.z);
        m.setMillAxis(Direction.Axis.Y);
        m.setManualUpdateForTests(true);
        m.forceWeatherForTests(true, false);
        h.getLevel().addFreshEntity(m);
        m.fullUpdate();
        h.assertTrue(m.isGivingPower(), "turning");
        m.breakMill(false);
        h.runAfterDelay(10, () -> {
            for (int dy = -3; dy <= 3; dy++) {
                h.assertTrue(h.getBlockState(c.above(dy)).is(PowerRegistry.AXLE.get()), "axle " + dy + " is " + h.getBlockState(c.above(dy)));
            }
            h.succeed();
        });
    }
}
