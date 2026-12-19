package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.AutomationRegistry;
import io.github.neworangecatfish.btcf.automation.LoomBlock;
import io.github.neworangecatfish.btcf.automation.LoomBlockEntity;
import io.github.neworangecatfish.btcf.automation.MiningChargeBlock;
import io.github.neworangecatfish.btcf.automation.MiningChargeEntity;
import io.github.neworangecatfish.btcf.automation.ScrewPumpBlock;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the loom and the screw pump (arena template, 7x7x7). Machines are ticked by hand. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AutomationGameTests {
    private static BlockState loom(Direction facing) {
        return BtcfBlocks.get("loom").defaultBlockState().setValue(LoomBlock.FACING, facing);
    }

    private static LoomBlockEntity loomAt(GameTestHelper h, BlockPos rel) {
        return (LoomBlockEntity) h.getBlockEntity(rel);
    }

    private static void tickLoom(GameTestHelper h, BlockPos rel, int times) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        for (int i = 0; i < times; i++) {
            BlockState s = level.getBlockState(abs);
            LoomBlockEntity.serverTick(level, abs, s, (LoomBlockEntity) level.getBlockEntity(abs));
        }
    }

    private static void power(GameTestHelper h, BlockPos rel, Boolean on) {
        MechPower.force(h.getLevel(), h.absolutePos(rel), on);
    }

    private static int itemsNear(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(10)).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    // ---------------------------------------------------------------- loom
    @GameTest(template = "arena")
    public static void loomRowWeavesAfter200Ticks(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        // a loom that is not the controller does not count time
        tickLoom(h, new BlockPos(3, 2, 3), 300);
        h.assertTrue(loomAt(h, new BlockPos(1, 2, 3)).progress() == 0, "only the controller works");
        // the controller is the row's west end (lowest x) for a loom that faces north or south
        tickLoom(h, new BlockPos(1, 2, 3), 199);
        h.assertTrue(loomAt(h, new BlockPos(4, 2, 3)).progress() == 175, "progress is shared along the row every 25 ticks (BTW updateConnectedLooms)");
        h.assertTrue(loomAt(h, new BlockPos(2, 2, 3)).isProcessing(), "row shows it is working");
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "nothing yet");
        tickLoom(h, new BlockPos(1, 2, 3), 2);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 1, "one wicker pane came out");
        for (int x = 1; x <= 4; x++) h.assertTrue(loomAt(h, new BlockPos(x, 2, 3)).isEmpty(), "every loom gave up its item");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "loomBrokenRow") // own batch: a loom test next door that makes wicker panes would be counted by itemsNear
    public static void loomRowNeedsEveryLoomPowered(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, x != 2); // the second loom is off: two rows of 1 and 2 looms, neither has 4 canes
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        h.assertTrue(LoomBlockEntity.rowOf(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 3)), Direction.SOUTH).size() == 2, "rows split at the unpowered loom");
        tickLoom(h, new BlockPos(3, 2, 3), 400);
        tickLoom(h, new BlockPos(1, 2, 3), 400);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "no recipe fits a broken row");
        h.assertTrue(!loomAt(h, new BlockPos(3, 2, 3)).isEmpty(), "items untouched");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomWrongItemsDoNothing(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) {
            BlockPos p = new BlockPos(x, 2, 3);
            h.setBlock(p, loom(Direction.SOUTH));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.STONE));
        }
        tickLoom(h, new BlockPos(1, 2, 3), 250);
        h.assertTrue(loomAt(h, new BlockPos(1, 2, 3)).progress() == 0 && !loomAt(h, new BlockPos(1, 2, 3)).isEmpty(), "no recipe, no work");
        for (int x = 1; x <= 4; x++) power(h, new BlockPos(x, 2, 3), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomRowAlongZForEastFacing(GameTestHelper h) {
        // facing east: the row runs along z and the controller is the north end (lowest z)
        for (int z = 1; z <= 4; z++) {
            BlockPos p = new BlockPos(3, 2, z);
            h.setBlock(p, loom(Direction.EAST));
            power(h, p, true);
            loomAt(h, p).setItem(0, new ItemStack(Items.SUGAR_CANE));
        }
        tickLoom(h, new BlockPos(3, 2, 4), 250);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 0, "south end is no controller");
        tickLoom(h, new BlockPos(3, 2, 1), 201);
        h.assertTrue(itemsNear(h, BtcfItems.get("wicker_pane")) == 1, "north end controls");
        for (int z = 1; z <= 4; z++) power(h, new BlockPos(3, 2, z), null);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomRightClickStoresOneAndEjects(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, loom(Direction.SOUTH));
        Player pl = h.makeMockPlayer();
        pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 5));
        BlockPos abs = h.absolutePos(p);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        h.getBlockState(p).use(h.getLevel(), pl, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(loomAt(h, p).getItem(0).is(Items.STICK) && loomAt(h, p).getItem(0).getCount() == 1, "one stick went in");
        h.assertTrue(pl.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 4, "four left in the hand");
        h.getBlockState(p).use(h.getLevel(), pl, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(loomAt(h, p).isEmpty() && itemsNear(h, Items.STICK) == 1, "second click throws it out of the front");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void loomAxleSidesAndPower(GameTestHelper h) {
        LoomBlock block = (LoomBlock) BtcfBlocks.get("loom");
        BlockState s = loom(Direction.SOUTH);
        h.assertTrue(!block.acceptsAxleFrom(s, Direction.UP) && !block.acceptsAxleFrom(s, Direction.SOUTH), "no axle from the top or the front");
        h.assertTrue(block.acceptsAxleFrom(s, Direction.NORTH) && block.acceptsAxleFrom(s, Direction.EAST)
                && block.acceptsAxleFrom(s, Direction.WEST) && block.acceptsAxleFrom(s, Direction.DOWN), "axle from the other sides");
        // a real source axle behind the loom powers it, one at the front does not
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, s);
        h.setBlock(p.north(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
        h.setBlock(p.south(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(h.getBlockState(p).getValue(LoomBlock.POWERED), "axle behind powers the loom");
        h.setBlock(p.north(), Blocks.AIR);
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(!h.getBlockState(p).getValue(LoomBlock.POWERED), "axle at the front does not power it");
        h.succeed();
    }

    // ---------------------------------------------------------------- screw pump
    private static BlockState pump(Direction intake) {
        return BtcfBlocks.get("screw_pump").defaultBlockState().setValue(ScrewPumpBlock.FACING, intake);
    }

    private static void tickPump(GameTestHelper h, BlockPos rel) {
        h.getBlockState(rel).tick(h.getLevel(), h.absolutePos(rel), h.getLevel().random);
    }

    private static void sourceAxleBelow(GameTestHelper h, BlockPos pumpRel) {
        h.setBlock(pumpRel.below(), PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Y));
    }

    @GameTest(template = "arena")
    public static void pumpFillsTheBlockAboveFromASource(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.EAST));
        h.setBlock(p.east(), Blocks.WATER);
        sourceAxleBelow(h, p);
        tickPump(h, p);
        BlockState above = h.getBlockState(p.above());
        h.assertTrue(above.is(Blocks.WATER) && above.getValue(LiquidBlock.LEVEL) == 0, "water above the pump");
        h.assertTrue(h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING) && h.getBlockState(p).getValue(ScrewPumpBlock.POWERED), "pump runs");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpJamsWithoutARealSourceAndDrainsWhenStopped(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.WEST));
        sourceAxleBelow(h, p);
        // flowing water with nothing behind it (level 3, no source, no higher neighbour)
        h.setBlock(p.west(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p).getValue(ScrewPumpBlock.JAMMED), "no source, the pump jams");
        h.assertTrue(h.getBlockState(p.above()).isAir(), "nothing pumped");
        // a real source next to it (higher: level 0 < 3) clears the jam when the intake is rechecked
        h.setBlock(p.west().west(), Blocks.WATER);
        h.setBlock(p.west(), Blocks.AIR);
        tickPump(h, p); // intake gone: unjam
        h.assertTrue(!h.getBlockState(p).getValue(ScrewPumpBlock.JAMMED), "intake gone, jam cleared");
        h.setBlock(p.west(), Blocks.WATER);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).is(Blocks.WATER) && h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "working again");
        // the axle goes: the pump stops and takes its water back
        h.setBlock(p.below(), Blocks.AIR);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).isAir() && !h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "stopped pump drains");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpTakesPowerOnlyFromBelow(GameTestHelper h) {
        ScrewPumpBlock b = (ScrewPumpBlock) BtcfBlocks.get("screw_pump");
        BlockState s = pump(Direction.NORTH);
        for (Direction d : Direction.values()) h.assertTrue(b.acceptsAxleFrom(s, d) == (d == Direction.DOWN), "axle side " + d);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void pumpLeavesANaturalSourceAboveAlone(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, pump(Direction.EAST));
        h.setBlock(p.east(), Blocks.WATER);
        h.setBlock(p.above(), Blocks.WATER);
        sourceAxleBelow(h, p);
        tickPump(h, p);
        h.assertTrue(!h.getBlockState(p).getValue(ScrewPumpBlock.FEEDING), "does not claim a source it did not place");
        h.setBlock(p.below(), Blocks.AIR);
        tickPump(h, p);
        h.assertTrue(h.getBlockState(p.above()).is(Blocks.WATER), "that source stays");
        h.succeed();
    }

    // ---------------------------------------------------------------- mining charge
    private static void wall(GameTestHelper h, int x0, int x1, int y0, int y1, int z0, int z1, net.minecraft.world.level.block.Block b) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) h.setBlock(new BlockPos(x, y, z), b);
    }

    private static MiningChargeBlock chargeBlock() {
        return (MiningChargeBlock) BtcfBlocks.get("mining_charge");
    }

    private static BlockState charge(Direction anchor) {
        return chargeBlock().defaultBlockState().setValue(MiningChargeBlock.FACING, anchor);
    }

    @GameTest(template = "arena")
    public static void chargeBlastBreaksACubeAndOneMoreBlockButNotObsidian(GameTestHelper h) {
        // a stone wall x=3..4... along z: the charge at (3,3,1) is stuck to stone at z=2 (facing SOUTH = +z)
        wall(h, 1, 5, 1, 5, 2, 5, Blocks.STONE);
        h.setBlock(new BlockPos(3, 3, 1), Blocks.AIR);
        // an obsidian plate at z=5 must survive
        wall(h, 1, 5, 1, 5, 5, 5, Blocks.OBSIDIAN);
        ServerLevel level = h.getLevel();
        Vec3 at = h.absoluteVec(new Vec3(3.5, 3.5, 1.5));
        MiningChargeEntity.explode(level, at, Direction.SOUTH);
        // centre = (3,3,2): the cube x 2..4, y 2..4, z 1..3 goes
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 2)).isAir() && h.getBlockState(new BlockPos(4, 4, 3)).isAir(), "cube around the anchor block is gone");
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 3)).isAir(), "back of the cube is gone");
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 4)).isAir(), "one block more along the facing is gone");
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 5)).is(Blocks.OBSIDIAN), "obsidian is untouched");
        h.assertTrue(h.getBlockState(new BlockPos(1, 3, 3)).is(Blocks.STONE), "stone outside the cube stays");
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 5)).is(Blocks.OBSIDIAN) && h.getBlockState(new BlockPos(3, 3, 4)).isAir(), "reach stops at the plate");
        h.succeed();
    }

    private static int itemsInArena(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena")
    public static void chargeTurnsCobblestoneIntoGravelAndLeavesOtherDropsAlone(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 3, 2), Blocks.COBBLESTONE);
        h.setBlock(new BlockPos(3, 3, 3), BtcfBlocks.get("loose_cobblestone"));
        h.setBlock(new BlockPos(2, 3, 2), Blocks.IRON_ORE);
        MiningChargeEntity.explode(h.getLevel(), h.absoluteVec(new Vec3(3.5, 3.5, 1.5)), Direction.SOUTH);
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 2)).isAir() && h.getBlockState(new BlockPos(3, 3, 3)).isAir(), "both cobbles destroyed");
        h.assertTrue(itemsInArena(h, Items.GRAVEL) == 2, "two gravel, " + itemsInArena(h, Items.GRAVEL));
        h.assertTrue(itemsInArena(h, Items.COBBLESTONE) == 0, "no cobblestone items");
        h.assertTrue(itemsInArena(h, BtcfItems.get("iron_ore_chunk")) > 0, "iron ore drops an ore chunk, not raw iron");
        h.assertTrue(itemsInArena(h, Items.RAW_IRON) == 0, "no raw iron");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void chargeAgainstObsidianBlastsTheFreeSide(GameTestHelper h) {
        // anchored to obsidian: the centre falls back to the charge's own cell
        wall(h, 1, 5, 1, 5, 4, 4, Blocks.OBSIDIAN);
        wall(h, 1, 5, 1, 5, 1, 3, Blocks.STONE);
        h.setBlock(new BlockPos(3, 3, 3), Blocks.AIR);
        MiningChargeEntity.explode(h.getLevel(), h.absoluteVec(new Vec3(3.5, 3.5, 3.5)), Direction.SOUTH);
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 2)).isAir() && h.getBlockState(new BlockPos(2, 2, 2)).isAir(), "stone around the charge cell is gone");
        h.assertTrue(h.getBlockState(new BlockPos(3, 3, 4)).is(Blocks.OBSIDIAN), "obsidian stays");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void litChargeBlowsAfterItsFuse(GameTestHelper h) {
        wall(h, 1, 5, 1, 5, 2, 3, Blocks.STONE);
        BlockPos at = new BlockPos(3, 3, 1);
        MiningChargeEntity e = new MiningChargeEntity(h.getLevel(), h.absolutePos(at), Direction.SOUTH, 3);
        h.getLevel().addFreshEntity(e);
        h.assertTrue(!h.getBlockState(new BlockPos(3, 3, 2)).isAir(), "not yet");
        h.runAfterDelay(8, () -> {
            h.assertTrue(e.isRemoved(), "the charge is used up");
            h.assertTrue(h.getBlockState(new BlockPos(3, 3, 2)).isAir() && h.getBlockState(new BlockPos(3, 3, 3)).isAir(), "it blew a hole in the wall");
            h.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void chargeBlockLightsFromRedstoneFlintAndExplosion(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, charge(Direction.DOWN));
        h.assertTrue(chargeBlock().canSurvive(h.getBlockState(p), h.getLevel(), h.absolutePos(p)), "anchored on stone");
        // redstone: a powered block next to it
        h.setBlock(p.east(), Blocks.REDSTONE_BLOCK);
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(h.getBlockState(p).isAir(), "block is replaced");
        var lit = h.getLevel().getEntitiesOfClass(MiningChargeEntity.class, new AABB(h.absolutePos(p)).inflate(1));
        h.assertTrue(lit.size() == 1 && lit.get(0).fuse == MiningChargeEntity.DEFAULT_FUSE && lit.get(0).facing() == Direction.DOWN, "one lit charge with fuse 80");
        lit.get(0).discard();
        // flint and steel
        h.setBlock(p.east(), Blocks.AIR);
        h.setBlock(p, charge(Direction.DOWN));
        Player pl = h.makeMockPlayer();
        pl.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos abs = h.absolutePos(p);
        h.getBlockState(p).use(h.getLevel(), pl, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(h.getBlockState(p).isAir(), "flint and steel lights it");
        h.getLevel().getEntitiesOfClass(MiningChargeEntity.class, new AABB(abs).inflate(1)).forEach(Entity::discard);
        // an explosion next to it: fuse 1
        h.setBlock(p, charge(Direction.DOWN));
        chargeBlock().onBlockExploded(h.getBlockState(p), h.getLevel(), abs, null);
        var after = h.getLevel().getEntitiesOfClass(MiningChargeEntity.class, new AABB(abs).inflate(1));
        h.assertTrue(after.size() == 1 && after.get(0).fuse == 1, "explosion starts a 1 tick fuse");
        after.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void chargeComesOffWhenItsBlockGoes(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, charge(Direction.DOWN));
        h.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        h.getBlockState(p).tick(h.getLevel(), h.absolutePos(p), h.getLevel().random);
        h.assertTrue(h.getBlockState(p).isAir() && itemsNear(h, BtcfItems.get("mining_charge")) == 1, "it drops as an item");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void chargeBlastHurtsNearbyCreatures(GameTestHelper h) {
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(3, 2, 3));
        float before = cow.getHealth();
        MiningChargeEntity.explode(h.getLevel(), h.absoluteVec(new Vec3(3.5, 2.5, 4.5)), Direction.DOWN);
        h.assertTrue(cow.getHealth() < before || cow.isRemoved() || cow.isDeadOrDying(), "the cow took damage");
        h.succeed();
    }
}
