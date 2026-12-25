package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import io.github.neworangecatfish.btcf.core.nightmare.HellRules;
import io.github.neworangecatfish.btcf.lamp.GloomLampBlock;
import io.github.neworangecatfish.btcf.lamp.GloomLampBlockEntity;
import io.github.neworangecatfish.btcf.lamp.GloomLampRegistry;
import io.github.neworangecatfish.btcf.lamp.GloomLampWards;
import io.github.neworangecatfish.btcf.nightmare.HellEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the bug hunt over the code merged after the playtest zip e3aa8b48 (docs/threads/bug-hunt-2.md). Every test sits in a batch of its
 * own, because the default batch runs about a hundred tests at once and new ones shift the timing of unrelated mob and clock tests.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt2GameTests {
    private static final BlockPos LAMP = new BlockPos(2, 1, 2);

    /** A lamp that is saved and loaded (chunk save, server restart) comes back with its energy and its upgrades, and no more of them. */
    @GameTest(template = "empty", batch = "bugHunt2LampSave")
    public static void gloomLampKeepsEnergyAndUpgradesThroughSaveAndLoad(GameTestHelper h) {
        h.setBlock(LAMP, GloomLampRegistry.GLOOM_LAMP.get().defaultBlockState());
        GloomLampBlockEntity be = (GloomLampBlockEntity) h.getBlockEntity(LAMP);
        be.setEnergy(1234);
        be.addSpeedUpgrade();
        be.addSpeedUpgrade();
        be.addEnergyUpgrade();
        CompoundTag saved = be.saveWithFullMetadata();
        BlockEntity again = BlockEntity.loadStatic(h.absolutePos(LAMP), h.getBlockState(LAMP), saved);
        h.assertTrue(again instanceof GloomLampBlockEntity, "the saved lamp loads as a lamp");
        GloomLampBlockEntity loaded = (GloomLampBlockEntity) again;
        h.assertTrue(loaded.energy() == 1234, "energy kept, was " + loaded.energy());
        h.assertTrue(loaded.speedUpgrades() == 2 && loaded.energyUpgrades() == 1, "upgrades kept");
        h.assertTrue(loaded.radius() == GloomLampRules.radius(2), "radius follows the loaded upgrades");
        // a hand edited or damaged file must not give more than the maximum
        CompoundTag greedy = saved.copy();
        greedy.putInt("SpeedUpgrades", 99);
        greedy.putInt("EnergyUpgrades", -5);
        greedy.putInt("Energy", Integer.MAX_VALUE);
        GloomLampBlockEntity clamped = (GloomLampBlockEntity) BlockEntity.loadStatic(h.absolutePos(LAMP), h.getBlockState(LAMP), greedy);
        h.assertTrue(clamped.speedUpgrades() == GloomLampRules.MAX_UPGRADES, "too many upgrades are cut to the maximum");
        h.assertTrue(clamped.energyUpgrades() == 0, "a negative count becomes 0");
        h.assertTrue(clamped.energy() == GloomLampRules.CAPACITY, "energy is cut to the buffer size");
        h.setBlock(LAMP, Blocks.AIR);
        h.succeed();
    }

    /** A lit lamp whose chunk unloads (its block entity is removed without the block being broken) must not keep warding the spot. */
    @GameTest(template = "empty", batch = "bugHunt2LampUnload")
    public static void unloadedLampLeavesNoGhostWard(GameTestHelper h) {
        h.setBlock(LAMP, GloomLampRegistry.GLOOM_LAMP.get().defaultBlockState());
        GloomLampBlockEntity be = (GloomLampBlockEntity) h.getBlockEntity(LAMP);
        be.setEnergy(5000);
        h.runAfterDelay(4, () -> {
            BlockPos abs = h.absolutePos(LAMP);
            h.assertTrue(be.lit() && h.getBlockState(LAMP).getValue(GloomLampBlock.LIT), "the lamp is lit first");
            h.assertTrue(GloomLampWards.covers(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5), "its ward holds the spot");
            be.setRemoved(); // what a chunk unload does to every block entity in it
            h.assertTrue(!GloomLampWards.covers(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5), "no ward after the unload");
            h.assertTrue(!GloomLampWards.blocksSpawns(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5), "no spawn block after the unload");
            h.setBlock(LAMP, Blocks.AIR);
            h.succeed();
        });
    }

    private static void fill(GameTestHelper h, BlockPos center, int r, net.minecraft.world.level.block.Block block) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            h.getLevel().setBlock(p, block.defaultBlockState(), 2);
        }
    }

    /** A Hell ghast appears 60 blocks above the spawn spot. In solid rock it would only suffocate, so the swap is refused there. */
    @GameTest(template = "empty", batch = "bugHunt2HellGhast")
    public static void hellGhastIsNotBornInsideRock(GameTestHelper h) {
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        BlockPos spot = h.absolutePos(new BlockPos(1, 1, 1)).above(HellRules.GHAST_LIFT);
        AABB near = new AABB(spot).inflate(12.0);
        var before = h.getLevel().getEntitiesOfClass(Ghast.class, near);

        fill(h, spot, 13, Blocks.AIR); // the liquid check reaches 12 blocks above and 10 to the sides: clear past it, so only a player could refuse
        boolean inAir = HellEvents.swap(h.getLevel(), zombie, HellRules.Replacement.GHAST);
        boolean playerNear = h.getLevel().getNearestPlayer(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 16.0, false) != null;
        h.assertTrue(inAir || playerNear, "in open air the ghast swap works (no player is within 16 blocks)");
        h.getLevel().getEntitiesOfClass(Ghast.class, near, g -> !before.contains(g)).forEach(g -> g.discard());

        fill(h, spot, 5, Blocks.STONE);
        boolean inRock = HellEvents.swap(h.getLevel(), zombie, HellRules.Replacement.GHAST);
        h.assertTrue(!inRock, "no ghast is spawned inside solid rock");
        h.assertTrue(h.getLevel().getEntitiesOfClass(Ghast.class, near, g -> !before.contains(g)).isEmpty(), "and none was added");
        fill(h, spot, 9, Blocks.AIR);
        zombie.discard();
        h.succeed();
    }
}
