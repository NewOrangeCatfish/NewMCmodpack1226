package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.mob.KickBack;
import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.nightmare.CreeperJump;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.SpiderChickenGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

/** Tests for the mob items of the owner's second playtest (2026-12-20). Every test has a batch of its own. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlaytestTwoGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static Player survivalPlayer(GameTestHelper h, int x) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        Vec3 at = h.absoluteVec(new Vec3(x + 0.5, 1.0, 1.5));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    private static void nightmareOn(NightmareStage stage) {
        NightmareState.forceEnabled(true);
        NightmareState.force(stage, false, false);
    }

    private static void nightmareOff() {
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    /** The creeper must stay on the ground until the last 8 ticks of its fuse, then hop toward the player. */
    @GameTest(template = "empty", batch = "playtestTwoCreeperJump", timeoutTicks = 200)
    public static void creeperHopsOnlyRightBeforeTheBlast(GameTestHelper h) {
        nightmareOn(NightmareStage.PRE_HARDMODE);
        Player p = survivalPlayer(h, 5);
        Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, POS);
        CreeperAccessor acc = (CreeperAccessor) c;
        acc.btcf$setMaxSwell(40);
        c.setTarget(p);
        double startY = c.getY();
        boolean[] early = {false};
        boolean[] seenTrigger = {false};
        h.startSequence()
                .thenWaitUntil(() -> {
                    c.ignite();
                    int swell = acc.btcf$getSwell();
                    if (swell > 0 && swell < 32 && c.getY() > startY + 0.1) {
                        early[0] = true;
                    }
                    if (swell >= 32) {
                        seenTrigger[0] = true;
                    }
                    h.assertTrue(c.getY() > startY + 0.15 && swell >= 32, "the creeper hopped, y " + c.getY() + ", swell " + swell);
                })
                .thenExecute(() -> {
                    c.discard();
                    nightmareOff();
                    h.assertTrue(!early[0], "no hop before the last 8 ticks of the fuse");
                    h.assertTrue(seenTrigger[0], "the fuse reached the hop tick");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "playtestTwoCreeperJumpNumbers")
    public static void creeperHopNumbers(GameTestHelper h) {
        Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, POS);
        Player p = survivalPlayer(h, 4);
        CreeperJump.jump(c, p);
        Vec3 v = c.getDeltaMovement();
        h.assertTrue(Math.abs(v.x - 0.54) < 1e-6 && Math.abs(v.y - 0.6) < 1e-6, "hop toward +x with 3x NM's 0.18, got " + v);
        // not lit, not swelling toward the end: no hop
        c.setDeltaMovement(Vec3.ZERO);
        h.assertTrue(!CreeperJump.onTick(c, 5, 30, 1), "no hop early in the fuse");
        h.succeed();
    }

    /** The real LivingHurtEvent path: a zombie the sun finishes gets up as a skeleton, every time. */
    @GameTest(template = "empty", batch = "playtestTwoSunZombie", timeoutTicks = 100)
    public static void sunKilledZombieBecomesASkeletonThroughTheHook(GameTestHelper h) {
        long oldTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        h.getLevel().setWeatherParameters(6000, 0, false, false);
        h.getLevel().setRainLevel(0.0F); // the rain fades 0.01 a tick after the weather is cleared; other tests may have left it raining
        h.getLevel().setThunderLevel(0.0F);
        nightmareOn(NightmareStage.PRE_HARDMODE);
        // the level only refreshes isDay() (sky darkness) on its next tick
        h.startSequence()
                .thenExecuteAfter(3, () -> {
                    try {
                        int converted = 0;
                        for (int i = 0; i < 12; i++) {
                            // the test structure has a roof, so the zombies hang in the air 200 blocks above it
                            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1 + (i % 4) * 2, 200, 1 + (i / 4) * 2));
                            z.setNoGravity(true);
                            z.setBaby(false);
                            z.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                            var fire = h.getLevel().damageSources().onFire();
                            h.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareMobs.sunConvertible(z, fire, 1000.0F),
                                    "convertible: day " + h.getLevel().isDay() + ", sky " + h.getLevel().canSeeSky(z.blockPosition())
                                            + ", rain " + z.isInWaterOrRain() + ", type " + z.getType() + ", baby " + z.isBaby());
                            z.hurt(fire, 1000.0F);
                            AABB box = z.getBoundingBox().inflate(1.5);
                            var skeletons = h.getLevel().getEntitiesOfClass(AbstractSkeleton.class, box);
                            h.assertTrue(!skeletons.isEmpty(), "zombie " + i + " got up as a skeleton, removed " + z.isRemoved());
                            skeletons.forEach(net.minecraft.world.entity.Entity::discard);
                            z.discard();
                            converted++;
                        }
                        h.assertTrue(converted == 12, "all 12 converted, " + converted);
                    } finally {
                        h.getLevel().setDayTime(oldTime);
                        nightmareOff();
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = "arena", batch = "playtestTwoSquidZombie")
    public static void squidsGoForZombiesAndZombiesLeaveSquidsAlone(GameTestHelper h) {
        for (int x = 0; x <= 7; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 0; z <= 4; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 3; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
        Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 3, 2));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 2));
        zombie.setNoAi(true);
        zombie.setBaby(false);
        h.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, true) == zombie, "a free adult zombie in clear sight at night is a squid target");
        zombie.setBaby(true);
        h.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, true) != zombie, "a baby zombie is not");
        zombie.setBaby(false);
        h.assertTrue(!io.github.neworangecatfish.btcf.mob.ai.ZombieSecondaryTargetGoal.isValidSecondaryTarget(zombie, squid), "a zombie never hunts a squid");
        h.assertTrue(SquidEvents.canBeHeadCrabbed(zombie, false), "a zombie on land takes a squid on the head");
        h.succeed();
    }

    // "arena" (7x7x7), not "empty" (3x3x3): a chicken outside the test's own area stands in a neighbour test's blocks
    @GameTest(template = "arena", batch = "playtestTwoSpiderChicken", timeoutTicks = 200)
    public static void nightmareSpiderHuntsAChicken(GameTestHelper h) {
        nightmareOn(NightmareStage.PRE_HARDMODE);
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        Spider spider = h.spawn(EntityType.SPIDER, POS);
        Chicken chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(5, 1, 5));
        chicken.setNoAi(true);
        h.assertTrue(spider.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof SpiderChickenGoal), "the spider has the chicken goal");
        // other tests leave mock players around that the spider would rather hunt: keep only the goal under test
        spider.targetSelector.removeAllGoals(g -> !(g instanceof SpiderChickenGoal));
        h.succeedWhen(() -> {
            h.assertTrue(spider.getTarget() == chicken, "the spider targets the chicken");
            nightmareOff();
        });
    }

    @GameTest(template = "empty", batch = "playtestTwoSpiderWeb")
    public static void spiderWebTimerFollowsNightmare(GameTestHelper h) {
        Spider spider = h.spawnWithNoFreeWill(EntityType.SPIDER, POS);
        nightmareOff();
        h.assertTrue(SpiderWebGoal.delayAfterSpit(spider) == SpiderWebGoal.WEB_DELAY, "off: 24000");
        nightmareOn(NightmareStage.HARDMODE);
        try {
            int fast = 0;
            for (int i = 0; i < 400; i++) {
                int d = SpiderWebGoal.delayAfterSpit(spider);
                h.assertTrue(d == 10 || d == 13000, "hardmode wait is 10 or 13000, was " + d);
                if (d == 10) {
                    fast++;
                }
            }
            h.assertTrue(fast > 10 && fast < 90, "about one in ten spits is quick, " + fast + " of 400");
        } finally {
            nightmareOff();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "playtestTwoSpiderInvisible")
    public static void someNightmareSpidersSpawnInvisible(GameTestHelper h) {
        nightmareOn(NightmareStage.PRE_HARDMODE);
        try {
            int hidden = 0;
            for (int i = 0; i < 300; i++) {
                Spider s = h.spawnWithNoFreeWill(EntityType.SPIDER, POS);
                if (s.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)) {
                    hidden++;
                }
                s.discard();
            }
            h.assertTrue(hidden >= 1 && hidden < 60, "pre-hardmode spiders: invisible about 1 in 20, was " + hidden + " of 300");
        } finally {
            nightmareOff();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "playtestTwoKick")
    public static void cowKickIsThreeAndAHalfHearts(GameTestHelper h) {
        Player p = survivalPlayer(h, 2);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, POS);
        float before = p.getHealth();
        h.assertTrue(KickBack.kick(cow, p), "the cow kicks");
        h.assertTrue(Math.abs(before - p.getHealth() - GameTestSupport.mobDamageOnPlayer(h, 7.0F)) < 0.01F, "7 damage (3.5 hearts on Normal), health went " + before + " to " + p.getHealth());
        h.succeed();
    }

    /** Killed creepers drop nitre, and creeper oysters one time in three (plus the head and the rest of BTW's table). */
    @GameTest(template = "empty", batch = "playtestTwoCreeperDrops", timeoutTicks = 100)
    public static void killedCreepersDropNitreAndOysters(GameTestHelper h) {
        var nitre = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "nitre"));
        var oysters = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "creeper_oysters"));
        h.assertTrue(nitre != null && nitre != net.minecraft.world.item.Items.AIR, "nitre is registered");
        h.assertTrue(oysters != null && oysters != net.minecraft.world.item.Items.AIR, "creeper oysters are registered");
        Player p = survivalPlayer(h, 3);
        for (int i = 0; i < 40; i++) {
            Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1 + (i % 5), 1, 1 + (i / 5) % 4));
            c.hurt(h.getLevel().damageSources().playerAttack(p), 1000.0F);
        }
        int[] counts = new int[2];
        h.startSequence()
                .thenExecuteAfter(2, () -> {
                    for (ItemEntity ie : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(-2, 0, -2))).inflate(12))) {
                        if (ie.getItem().is(nitre)) counts[0] += ie.getItem().getCount();
                        if (ie.getItem().is(oysters)) counts[1] += ie.getItem().getCount();
                    }
                    h.assertTrue(counts[0] > 0, "40 dead creepers dropped nitre, " + counts[0]);
                    h.assertTrue(counts[1] > 0, "40 dead creepers dropped creeper oysters (1 in 3 each), " + counts[1]);
                })
                .thenSucceed();
    }
}
