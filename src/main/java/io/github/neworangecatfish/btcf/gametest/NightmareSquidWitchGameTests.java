package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareSquids;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareWitches;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nightmare Mode squids (nm054) and witches (nm055). Every test has its own batch: they force the global Nightmare state,
 * and tests that share a batch run together (see docs/threads/nightmare-mobs-bosses.md).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareSquidWitchGameTests {
    private static void off() {
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        NightmareState.forceChallenges(null, null);
    }

    private static void on(NightmareStage stage) {
        NightmareState.forceEnabled(true);
        NightmareState.force(stage, false, false);
    }

    @GameTest(template = "empty", batch = "nmSquidHealth")
    public static void squidHealthFollowsTheStage(GameTestHelper helper) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            Squid a = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 2, 2));
            helper.assertTrue(Math.abs(a.getMaxHealth() - 18.0) < 1e-4, "before hardmode 18, was " + a.getMaxHealth());
            on(NightmareStage.POST_WITHER);
            Squid b = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 2, 4));
            helper.assertTrue(Math.abs(b.getMaxHealth() - 36.0) < 1e-4, "after the Wither 36, was " + b.getMaxHealth());
            helper.assertTrue(b.getHealth() == b.getMaxHealth(), "starts at full health");
            off();
            Squid c = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(6, 2, 6));
            helper.assertTrue(Math.abs(c.getMaxHealth() - 20.0) < 1e-4, "off: BTW squid keeps 20, was " + c.getMaxHealth());
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSquidTeleport")
    public static void squidTentaclePullsPreyToItself(GameTestHelper helper) {
        try {
            on(NightmareStage.HARDMODE);
            Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 2, 2));
            Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 6));
            helper.assertTrue(NightmareSquids.teleportInstead(squid, cow), "Nightmare on: teleports");
            helper.assertTrue(cow.distanceToSqr(squid) < 0.25, "the cow now stands at the squid");
            off();
            helper.assertTrue(!NightmareSquids.teleportInstead(squid, cow), "off: leaves the flinging to the BTW rule");
            helper.assertTrue(NightmareSquids.cooldown() == 100, "off: BTW cooldown 100");
            on(NightmareStage.POST_DRAGON);
            helper.assertTrue(NightmareSquids.cooldown() == 70, "post dragon cooldown 70, was " + NightmareSquids.cooldown());
            helper.assertTrue(NightmareSquids.startRangeSq(squid) == 64.0, "starts a tentacle from 8 blocks");
            helper.assertTrue(NightmareSquids.seesThroughWalls(), "sees through walls");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitchSummon")
    public static void witchCallsSilverfishThenStops(GameTestHelper helper) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            Witch witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(2, 1, 2));
            Player player = helper.makeMockPlayer();
            player.getAbilities().instabuild = false;
            witch.setTarget(player);
            AABB box = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(10);
            helper.assertTrue(!NightmareWitches.tickWitch(witch, 10), "a small gain does not summon");
            helper.assertTrue(NightmareWitches.tickWitch(witch, 1000), "a full counter summons");
            long fish = helper.getLevel().getEntitiesOfClass(Silverfish.class, box).size();
            helper.assertTrue(fish == 3, "three silverfish before the Nether, found " + fish);
            for (int i = 0; i < 6; i++) {
                NightmareWitches.tickWitch(witch, 1000);
            }
            helper.assertTrue(NightmareWitches.summons(witch) == 4, "at most 4 summons, was " + NightmareWitches.summons(witch));
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitchPearl")
    public static void witchThrowsAPearlAtFarPlayers(GameTestHelper helper) {
        try {
            on(NightmareStage.HARDMODE);
            Witch witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(2, 1, 2));
            Player player = helper.makeMockPlayer();
            player.getAbilities().instabuild = false;
            player.setPos(witch.getX() + 20, witch.getY(), witch.getZ());
            witch.setTarget(player);
            AABB box = witch.getBoundingBox().inflate(6);
            helper.getLevel().addFreshEntity(new ThrownPotion(helper.getLevel(), witch));
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, box).isEmpty(), "a pearl follows the potion");
            for (ThrownEnderpearl p : helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, box)) {
                p.discard();
            }
            player.setPos(witch.getX() + 5, witch.getY(), witch.getZ());
            helper.getLevel().addFreshEntity(new ThrownPotion(helper.getLevel(), witch));
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, box).isEmpty(), "no pearl at 5 blocks");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitchDrops")
    public static void witchDropsBloodOrbsAndHops(GameTestHelper helper) {
        try {
            on(NightmareStage.HARDMODE);
            Witch witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(2, 1, 2));
            for (int i = 0; i < 20; i++) {
                int n = NightmareDrops.bloodOrbCount(witch, witch.getRandom(), 0);
                helper.assertTrue(n >= 6 && n <= 14, "6 to 14 blood orbs, was " + n);
            }
            witch.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            double x = witch.getX();
            double z = witch.getZ();
            boolean moved = false;
            for (int i = 0; i < 10 && !moved; i++) {
                moved = NightmareWitches.hop(witch);
            }
            helper.assertTrue(moved, "an eclipsed witch finds a spot to hop to");
            helper.assertTrue(Math.abs(witch.getX() - x) >= 3 && Math.abs(witch.getZ() - z) >= 3, "hops 3 to 5 blocks on each axis");
        } finally {
            off();
        }
        helper.succeed();
    }
}
