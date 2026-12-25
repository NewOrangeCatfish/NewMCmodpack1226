package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mea.MeaState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A skeleton whose M.E.A. bow breaks while it is shooting: this crashed the server ("Ticking entity"). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BowBreakGameTests {
    @GameTest(template = "empty", batch = "meaBowBreak", timeoutTicks = 300)
    public static void skeletonBowBreaksMidShotWithoutCrashing(GameTestHelper helper) {
        MeaState.forceEnabled(true);
        BlockPos floor = new BlockPos(1, 1, 1);
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled = false; // the test world is below Y 32, where M.E.A. swaps 1 skeleton in 4 for a wither skeleton
        Skeleton skeleton = helper.spawn(EntityType.SKELETON, floor);
        io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled = true;
        ItemStack bow = new ItemStack(Items.BOW);
        bow.setDamageValue(bow.getMaxDamage() - 1); // one shot left
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, bow);
        // A naturally spawned skeleton has goals registered after its bow goal (M.E.A. adds them when it joins the world).
        // Without one behind it, rebuilding the bow goal mid tick happens to go unnoticed.
        skeleton.goalSelector.addGoal(8, new net.minecraft.world.entity.ai.goal.RandomLookAroundGoal(skeleton));
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 1, 5));
        skeleton.setTarget(target);
        helper.succeedWhen(() -> {
            helper.assertTrue(skeleton.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty(), "the bow has not broken yet");
            helper.assertTrue(skeleton.isAlive(), "the skeleton died");
            MeaState.forceEnabled(null);
            skeleton.discard();
            target.discard();
        });
    }
}
