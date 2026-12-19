package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.PlacedShaftBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Placed shaft: a stick pushed into soft ground (arena template, 7x7x7). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlacedShaftGameTests {
    private static final BlockPos GROUND = new BlockPos(3, 1, 3);

    private static Block shaft() {
        return BtcfBlocks.get("placed_shaft");
    }

    private static Player holding(GameTestHelper h, ItemStack s, boolean survival) {
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = !survival;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return p;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aStickGoesIntoTheTopOfDirtAndIsUsedUp(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.DIRT);
        ItemStack stick = new ItemStack(Items.STICK, 2);
        Player p = holding(h, stick, true);
        boolean placed = PlacedShaftBlock.tryPlace(p, h.getLevel(), h.absolutePos(GROUND), Direction.UP, stick);
        h.assertTrue(placed, "placed");
        BlockState s = h.getBlockState(GROUND.above());
        h.assertTrue(s.getBlock() == shaft() && s.getValue(PlacedShaftBlock.FACING) == Direction.DOWN, "shaft stuck in the block below");
        h.assertTrue(stick.getCount() == 1, "one stick used");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aStickDoesNotGoIntoStone(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.STONE);
        ItemStack stick = new ItemStack(Items.STICK);
        Player p = holding(h, stick, true);
        h.assertTrue(!PlacedShaftBlock.tryPlace(p, h.getLevel(), h.absolutePos(GROUND), Direction.UP, stick), "refused");
        h.assertBlockPresent(Blocks.AIR, GROUND.above());
        h.assertTrue(stick.getCount() == 1, "stick kept");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aStickCanGoIntoTheSideOfSand(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.SAND);
        ItemStack stick = new ItemStack(Items.STICK);
        Player p = holding(h, stick, false);
        h.assertTrue(PlacedShaftBlock.tryPlace(p, h.getLevel(), h.absolutePos(GROUND), Direction.EAST, stick), "placed");
        BlockState s = h.getBlockState(GROUND.east());
        h.assertTrue(s.getBlock() == shaft() && s.getValue(PlacedShaftBlock.FACING) == Direction.WEST, "stuck into the sand on its west");
        h.assertTrue(stick.getCount() == 1, "creative keeps the stick");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void theRightClickEventPlacesTheShaft(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.GRASS_BLOCK);
        ItemStack stick = new ItemStack(Items.STICK);
        Player p = holding(h, stick, true);
        BlockPos abs = h.absolutePos(GROUND);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        PlayerInteractEvent.RightClickBlock ev = new PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, abs, hit);
        MinecraftForge.EVENT_BUS.post(ev);
        h.assertTrue(ev.isCanceled(), "event handled");
        h.assertBlockPresent(shaft(), GROUND.above());
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void theShaftFallsOutWhenTheGroundGoesAndDropsAStick(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.DIRT);
        h.setBlock(GROUND.above(), shaft().defaultBlockState().setValue(PlacedShaftBlock.FACING, Direction.DOWN));
        h.runAfterDelay(2, () -> {
            h.assertBlockPresent(shaft(), GROUND.above());
            h.setBlock(GROUND, Blocks.AIR);
            h.runAfterDelay(2, () -> {
                h.assertBlockPresent(Blocks.AIR, GROUND.above());
                int sticks = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                        .filter(e -> e.getItem().is(Items.STICK)).mapToInt(e -> e.getItem().getCount()).sum();
                h.assertTrue(sticks == 1, "one stick dropped, " + sticks);
                h.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void onlyAShaftStuckInTheBlockBelowCarriesThingsOnItsTip(GameTestHelper h) {
        h.setBlock(GROUND, Blocks.DIRT);
        BlockState down = shaft().defaultBlockState().setValue(PlacedShaftBlock.FACING, Direction.DOWN);
        h.setBlock(GROUND.above(), down);
        h.assertTrue(Block.canSupportCenter(h.getLevel(), h.absolutePos(GROUND.above()), Direction.UP), "supports its tip");
        h.setBlock(GROUND.above(), shaft().defaultBlockState().setValue(PlacedShaftBlock.FACING, Direction.DOWN));
        BlockState side = shaft().defaultBlockState().setValue(PlacedShaftBlock.FACING, Direction.WEST);
        h.assertTrue(side.getBlockSupportShape(h.getLevel(), h.absolutePos(GROUND)).isEmpty(), "a sideways shaft carries nothing");
        h.assertTrue(down.getCollisionShape(h.getLevel(), h.absolutePos(GROUND)).isEmpty(), "no collision");
        h.succeed();
    }
}
