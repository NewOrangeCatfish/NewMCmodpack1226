package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.MetalSpikeBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Metal spike and lightning rod (arena template, 7x7x7). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpikeGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);

    private static Block block(String name) {
        return BtcfBlocks.get(name);
    }

    private static BlockState spike(String name, Direction facing) {
        return block(name).defaultBlockState().setValue(MetalSpikeBlock.FACING, facing);
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void spikeStaysOnASolidBlockAndBreaksWhenItGoes(GameTestHelper h) {
        h.setBlock(P.below(), Blocks.STONE);
        h.setBlock(P, spike("iron_spike", Direction.DOWN));
        h.runAfterDelay(2, () -> {
            h.assertBlockPresent(block("iron_spike"), P);
            h.setBlock(P.below(), Blocks.AIR);
            h.runAfterDelay(2, () -> {
                h.assertBlockPresent(Blocks.AIR, P);
                h.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void spikesChainOffEachOther(GameTestHelper h) {
        h.setBlock(P.below(), Blocks.STONE);
        h.setBlock(P, spike("iron_spike", Direction.DOWN));
        h.setBlock(P.above(), spike("iron_spike", Direction.DOWN));
        h.runAfterDelay(2, () -> {
            h.assertBlockPresent(block("iron_spike"), P.above());
            h.setBlock(P.below(), Blocks.AIR);
            h.runAfterDelay(4, () -> {
                h.assertBlockPresent(Blocks.AIR, P);
                h.assertBlockPresent(Blocks.AIR, P.above());
                h.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aSpikeAgainstAnAirBlockCannotSurvive(GameTestHelper h) {
        h.setBlock(P, Blocks.AIR);
        h.assertTrue(!spike("iron_spike", Direction.WEST).canSurvive(h.getLevel(), h.absolutePos(P)), "no support on the west side");
        h.setBlock(P.west(), Blocks.STONE);
        h.assertTrue(spike("iron_spike", Direction.WEST).canSurvive(h.getLevel(), h.absolutePos(P)), "stone on the west side holds it");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aHorizontalSpikeHasAStrutTowardItsSupportAndNeighbourSpikes(GameTestHelper h) {
        h.setBlock(P.west(), Blocks.STONE);
        h.setBlock(P, spike("iron_spike", Direction.WEST));
        h.setBlock(P.east(), spike("iron_spike", Direction.WEST));
        h.runAfterDelay(2, () -> {
            BlockState a = h.getBlockState(P);
            BlockState b = h.getBlockState(P.east());
            h.assertTrue(b.getBlock() == block("iron_spike"), "second spike survives on the first");
            h.assertTrue(a.getValue(MetalSpikeBlock.WEST), "strut toward the stone");
            h.assertTrue(a.getValue(MetalSpikeBlock.EAST), "strut toward the spike pointing back");
            h.assertTrue(!a.getValue(MetalSpikeBlock.NORTH) && !a.getValue(MetalSpikeBlock.SOUTH), "no strut on the other sides");
            h.assertTrue(b.getValue(MetalSpikeBlock.WEST) && !b.getValue(MetalSpikeBlock.EAST), "end spike only has its own strut");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aLightningRodDoesNotHoldAnIronSpike(GameTestHelper h) {
        h.setBlock(P.below(), spike("lightning_rod", Direction.WEST));
        BlockState iron = spike("iron_spike", Direction.DOWN);
        h.assertTrue(!iron.canSurvive(h.getLevel(), h.absolutePos(P)), "different kind: no connection");
        h.assertTrue(spike("lightning_rod", Direction.DOWN).canSurvive(h.getLevel(), h.absolutePos(P)), "same kind connects");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void spikeShapesAreTheThinColumnAndTheStrutCollision(GameTestHelper h) {
        BlockState up = spike("iron_spike", Direction.DOWN).setValue(MetalSpikeBlock.NORTH, false);
        double w = up.getShape(h.getLevel(), h.absolutePos(P)).bounds().getXsize();
        h.assertTrue(Math.abs(w - 0.25) < 1e-6, "column is 4/16 wide, was " + w);
        BlockState side = spike("iron_spike", Direction.NORTH).setValue(MetalSpikeBlock.NORTH, true);
        var collide = side.getCollisionShape(h.getLevel(), h.absolutePos(P)).bounds();
        h.assertTrue(Math.abs(collide.minZ) < 1e-6 && Math.abs(collide.maxZ - 0.625) < 1e-6, "collision reaches 10/16 toward the support, was " + collide);
        var sel = side.getShape(h.getLevel(), h.absolutePos(P)).bounds();
        h.assertTrue(Math.abs(sel.minZ) < 1e-6 && Math.abs(sel.maxZ - 0.625) < 1e-6, "selection includes the strut, was " + sel);
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void usingTheItemOnAWallSetsFacingToTheWall(GameTestHelper h) {
        h.setBlock(P.west(), Blocks.STONE);
        Player player = h.makeMockPlayer();
        ItemStack stack = new ItemStack(BtcfItems.get("iron_spike"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos wall = h.absolutePos(P.west());
        // click the east face of the stone block: the spike goes into P and is fixed to the west
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(wall).add(0.5, 0, 0), Direction.EAST, wall, false);
        stack.useOn(new UseOnContext(h.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
        BlockState placed = h.getBlockState(P);
        h.assertTrue(placed.getBlock() == block("iron_spike"), "spike placed");
        h.assertTrue(placed.getValue(MetalSpikeBlock.FACING) == Direction.WEST, "fixed to the west, was " + placed.getValue(MetalSpikeBlock.FACING));
        h.succeed();
    }

    // ---------------------------------------------------------------- lightning redirection
    private static final BlockPos ROD = new BlockPos(5, 2, 5);

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aLightningRodIsRememberedAndForgotten(GameTestHelper h) {
        var level = h.getLevel();
        h.setBlock(ROD.below(), Blocks.STONE);
        h.setBlock(ROD, spike("lightning_rod", Direction.DOWN));
        var reg = io.github.neworangecatfish.btcf.automation.LightningRods.get(level);
        boolean old = io.github.neworangecatfish.btcf.automation.LightningRods.requireSky;
        io.github.neworangecatfish.btcf.automation.LightningRods.requireSky = false;
        try {
            h.assertTrue(reg.find(level, h.absolutePos(P)).filter(p -> p.equals(h.absolutePos(ROD))).isPresent(), "strike near it finds it");
            h.setBlock(ROD, Blocks.AIR);
            h.assertTrue(reg.find(level, h.absolutePos(P)).filter(p -> p.equals(h.absolutePos(ROD))).isEmpty(), "gone once the rod is gone");
        } finally {
            io.github.neworangecatfish.btcf.automation.LightningRods.requireSky = old;
        }
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aBoltIsMovedToTheNearestRod(GameTestHelper h) {
        var level = h.getLevel();
        h.setBlock(ROD.below(), Blocks.STONE);
        h.setBlock(ROD, spike("lightning_rod", Direction.DOWN));
        boolean old = io.github.neworangecatfish.btcf.automation.LightningRods.requireSky;
        io.github.neworangecatfish.btcf.automation.LightningRods.requireSky = false;
        try {
            net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
            bolt.setVisualOnly(true);
            bolt.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1))));
            level.addFreshEntity(bolt);
            BlockPos at = bolt.blockPosition();
            h.assertTrue(at.equals(h.absolutePos(ROD.above())), "bolt moved above the rod, was " + at + " rod " + h.absolutePos(ROD));
            bolt.discard();
            h.setBlock(ROD, Blocks.AIR); // a rod left standing pulls the bolts of later tests
        } finally {
            io.github.neworangecatfish.btcf.automation.LightningRods.requireSky = old;
        }
        h.succeed();
    }

    /** A batch of its own: the rod tests above run together and their rods reach across arenas. */
    @GameTest(template = "arena", batch = "lightningNoRod", timeoutTicks = 60)
    public static void withoutARodABoltStaysWhereItStruck(GameTestHelper h) {
        var level = h.getLevel();
        net.minecraft.world.entity.LightningBolt bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(level);
        bolt.setVisualOnly(true);
        BlockPos start = h.absolutePos(new BlockPos(1, 2, 1));
        bolt.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(start));
        level.addFreshEntity(bolt);
        h.assertTrue(bolt.blockPosition().equals(start), "bolt stayed");
        bolt.discard();
        h.succeed();
    }
}
