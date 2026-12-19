package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of Nightmare Mode (config off by default; tests force it on and always restore). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareGameTests {
    private static final BlockPos POS = new BlockPos(0, 1, 0);

    private static void off() {
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static void near(GameTestHelper h, double expected, double actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 1e-4, what + ": expected " + expected + " but was " + actual);
    }

    @GameTest(template = "empty")
    public static void nightmareIsOffByDefault(GameTestHelper helper) {
        off();
        helper.assertTrue(!NightmareState.enabled(), "config nightmare.enabled defaults to false");
        Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        near(helper, 20.0, z.getMaxHealth(), "zombie health untouched when off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zombieAndSkeletonScaleWithTheStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            near(helper, 32.0, z.getMaxHealth(), "zombie health post-wither");
            near(helper, 32.0, z.getHealth(), "zombie spawns at full scaled health");
            near(helper, 4.0, z.getAttributeValue(Attributes.ATTACK_DAMAGE), "zombie damage");
            near(helper, 0.2, z.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), "zombie knockback resistance");
            Mob sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            near(helper, 30.0, sk.getMaxHealth(), "skeleton health post-wither");
            near(helper, 23.0, sk.getAttributeValue(Attributes.FOLLOW_RANGE), "skeleton follow range");
            Mob ws = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, POS);
            near(helper, 32.0, ws.getMaxHealth(), "wither skeleton health post-wither");
            NightmareState.force(NightmareStage.POST_DRAGON, true, false);
            Mob bz = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            near(helper, 48.0, bz.getMaxHealth(), "blood moon zombie health post-dragon");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty")
    public static void creeperSpiderPigmanScale(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            near(helper, 26.0, helper.spawnWithNoFreeWill(EntityType.CREEPER, POS).getMaxHealth(), "creeper hardmode");
            Mob sp = helper.spawnWithNoFreeWill(EntityType.SPIDER, POS);
            near(helper, 20.0, sp.getMaxHealth(), "spider hardmode");
            near(helper, 6.0, sp.getAttributeValue(Attributes.ATTACK_DAMAGE), "spider damage hardmode");
            near(helper, 20.0, helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, POS).getMaxHealth(), "pigman hardmode");
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            near(helper, 16.0, helper.spawnWithNoFreeWill(EntityType.SPIDER, POS).getMaxHealth(), "spider pre-hardmode");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty")
    public static void monsterCapFollowsTheStage(GameTestHelper helper) {
        int before = MobCategory.MONSTER.getMaxInstancesPerChunk();
        try {
            helper.assertTrue(NightmareEvents.applyCap(NightmareStage.POST_WITHER), "cap field found");
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 120, "post-wither cap 120, was " + MobCategory.MONSTER.getMaxInstancesPerChunk());
            NightmareEvents.applyCap(NightmareStage.HARDMODE);
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 110, "hardmode cap 110");
            helper.succeed();
        } finally {
            io.github.neworangecatfish.btcf.worldgen.SpawnCaps.setMax(MobCategory.MONSTER, MobCategory.MONSTER.getMaxInstancesPerChunk(), before);
        }
    }

    @GameTest(template = "empty")
    public static void dragonKillAndMilestonesSetTheStage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WorldProgressData w = WorldProgressData.get(level.getServer());
        boolean n = w.netherReached, wi = w.witherSummoned, e = w.endReached, d = w.dragonDefeated;
        try {
            w.netherReached = false; w.witherSummoned = false; w.endReached = false; w.dragonDefeated = false;
            helper.assertTrue(NightmareState.stageOf(level.getServer()) == NightmareStage.PRE_HARDMODE, "fresh world is pre-hardmode");
            w.netherReached = true;
            helper.assertTrue(NightmareState.stageOf(level.getServer()) == NightmareStage.HARDMODE, "nether makes hardmode");
            w.witherSummoned = true;
            helper.assertTrue(NightmareState.stageOf(level.getServer()) == NightmareStage.POST_WITHER, "wither makes post-wither");
            NightmareEvents.markDragonDefeated(level.getServer());
            helper.assertTrue(w.dragonDefeated, "dragon kill stored");
            helper.assertTrue(NightmareState.stageOf(level.getServer()) == NightmareStage.POST_DRAGON, "dragon makes post-dragon");
            helper.succeed();
        } finally {
            w.netherReached = n; w.witherSummoned = wi; w.endReached = e; w.dragonDefeated = d;
        }
    }

    @GameTest(template = "empty")
    public static void newWorldStartsAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        long before = level.getDayTime();
        try {
            level.setDayTime(100);
            NightmareEvents.startAtNight(level);
            helper.assertTrue(level.getDayTime() == NightmareRules.START_TIME, "day time is 18000, was " + level.getDayTime());
            helper.assertTrue(NightmareRules.isNight(level.getDayTime()), "18000 is night");
            helper.succeed();
        } finally {
            level.setDayTime(before);
        }
    }

    @GameTest(template = "empty")
    public static void refreshReadsTheWorldClock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        long before = level.getDayTime();
        WorldProgressData w = WorldProgressData.get(level.getServer());
        boolean n = w.netherReached;
        try {
            w.netherReached = true;
            level.setDayTime(8 * 24000L + 18000L);
            NightmareState.refresh(level.getServer());
            helper.assertTrue(NightmareState.stage() == NightmareStage.HARDMODE || NightmareState.stage().progress() >= 1, "stage at least hardmode");
            boolean fullMoon = level.getMoonPhase() == 0;
            helper.assertTrue(NightmareState.bloodMoon() == fullMoon, "blood moon on day 9 exactly when the moon is full (phase " + level.getMoonPhase() + ")");
            helper.succeed();
        } finally {
            w.netherReached = n;
            level.setDayTime(before);
            off();
        }
    }
}
