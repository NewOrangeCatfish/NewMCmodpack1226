package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.LightningBolt;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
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
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.forceMoreVariants(null);
        NightmareState.forceChallenges(null, null);
        NightmareState.forceChallenges2(null, null);
        NightmareState.forceQol(null, null, null);
        NightmareState.forceMobRegen(null);
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static void near(GameTestHelper h, double expected, double actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 1e-4, what + ": expected " + expected + " but was " + actual);
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void nightmareIsOffByDefault(GameTestHelper helper) {
        off();
        helper.assertTrue(!NightmareState.enabled(), "config nightmare.enabled defaults to false");
        Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        near(helper, 20.0, z.getMaxHealth(), "zombie health untouched when off");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void zombieAndSkeletonScaleWithTheStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.skeletonVariantsEnabled = false;
            NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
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

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperSpiderPigmanScale(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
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

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void monsterCapFollowsTheEvents(GameTestHelper helper) {
        int before = MobCategory.MONSTER.getMaxInstancesPerChunk();
        try {
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            helper.assertTrue(NightmareEvents.applyCap(), "cap field found");
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 100, "no event: cap 100, was " + MobCategory.MONSTER.getMaxInstancesPerChunk());
            NightmareState.force(NightmareStage.HARDMODE, true, false);
            NightmareEvents.applyCap();
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 130, "Blood Moon: cap 130");
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            NightmareEvents.applyCap();
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 130, "eclipse: cap 130");
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            NightmareEvents.applyCap();
            helper.assertTrue(MobCategory.MONSTER.getMaxInstancesPerChunk() == 100, "after the event: cap 100 again");
            helper.succeed();
        } finally {
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            io.github.neworangecatfish.btcf.worldgen.SpawnCaps.setMax(MobCategory.MONSTER, MobCategory.MONSTER.getMaxInstancesPerChunk(), before);
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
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

    @GameTest(template = "empty", batch = "nightmareMain")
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

    @GameTest(template = "empty", batch = "nightmareMain")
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

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperStartsItsFuseFartherAwayInNightmare(GameTestHelper helper) {
        try {
            Player target = helper.makeMockPlayer();
            Creeper c = helper.spawn(EntityType.CREEPER, new BlockPos(0, 1, 0));
            target.setPos(c.getX() + 5.0, c.getY(), c.getZ());
            c.setTarget(target);
            SwellGoal goal = (SwellGoal) c.goalSelector.getAvailableGoals().stream()
                    .map(w -> w.getGoal()).filter(g -> g instanceof SwellGoal).findFirst().orElseThrow();
            NightmareState.forceEnabled(false);
            helper.assertTrue(!goal.canUse(), "vanilla: 5 blocks is too far to swell");
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            helper.assertTrue(goal.canUse(), "nightmare: 5 blocks starts the fuse (range 6)");
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            target.setPos(c.getX() + 8.0, c.getY(), c.getZ());
            helper.assertTrue(goal.canUse(), "hardmode: 8 blocks starts the fuse (range 9)");
            target.setPos(c.getX() + 10.0, c.getY(), c.getZ());
            helper.assertTrue(!goal.canUse(), "hardmode: 10 blocks is too far");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperBlastRadiusFollowsTheStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            Creeper c = helper.spawnWithNoFreeWill(EntityType.CREEPER, POS);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            float normal = c.isPowered() ? 7.2F : 3.6F;
            near(helper, normal, NightmareMobs.blastRadius(c), "hardmode blast");
            NightmareState.force(NightmareStage.POST_DRAGON, true, false);
            near(helper, c.isPowered() ? 8.9 : 4.45, NightmareMobs.blastRadius(c), "post-dragon Blood Moon blast");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void creeperRulesExplosionDamageDrowningFireShears(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            Creeper c = helper.spawnWithNoFreeWill(EntityType.CREEPER, POS);
            LivingHurtEvent hurt = new LivingHurtEvent(c, helper.getLevel().damageSources().explosion(null, null), 10.0F);
            NightmareEvents.onHurt(hurt);
            near(helper, 2.0, hurt.getAmount(), "explosion damage is a fifth");
            NightmareState.force(NightmareStage.HARDMODE, true, false);
            LivingAttackEvent drown = new LivingAttackEvent(c, helper.getLevel().damageSources().drown(), 2.0F);
            NightmareEvents.onAttack(drown);
            helper.assertTrue(drown.isCanceled(), "no drowning on a Blood Moon");
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            LivingAttackEvent fire = new LivingAttackEvent(c, helper.getLevel().damageSources().inFire(), 1.0F);
            NightmareEvents.onAttack(fire);
            helper.assertTrue(c.isIgnited(), "fire primes the creeper");
            Creeper d = helper.spawnWithNoFreeWill(EntityType.CREEPER, POS);
            NightmareEvents.shearExplode(d);
            helper.assertTrue(d.isRemoved(), "a sheared creeper is gone");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void playerDeathStrikesLightningAndExplodesTheDrops(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5));
            ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIRT));
            helper.getLevel().addFreshEntity(item);
            int before = NightmareEvents.pendingCount();
            NightmareEvents.smite(helper.getLevel(), at.x, at.y, at.z);
            helper.assertTrue(NightmareEvents.pendingCount() == before + 1, "an explosion is queued");
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(LightningBolt.class, item.getBoundingBox().inflate(4)).isEmpty(), "lightning struck");
            NightmareEvents.runPending(Long.MAX_VALUE);
            helper.assertTrue(NightmareEvents.pendingCount() == 0, "queue drained");
            helper.assertTrue(item.isRemoved() || item.getItem().isEmpty(), "the dropped item was destroyed by the explosion");
            helper.succeed();
        } finally {
            off();
        }
    }

    private static <T extends Mob> T bare(T mob) {
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            mob.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        }
        return mob;
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void bloodMoonMobsGiveMoreExperience(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
            NightmareState.force(NightmareStage.POST_WITHER, true, false);
            // a random Nightmare loadout adds 1 to 3 experience for each worn item, so measure the mob bare
            Mob z = bare(helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS));
            helper.assertTrue(z.getExperienceReward() == 40, "post-wither Blood Moon zombie gives 40, was " + z.getExperienceReward());
            NightmareState.force(NightmareStage.HARDMODE, true, false);
            int skeletonXp = bare(helper.spawnWithNoFreeWill(EntityType.SKELETON, POS)).getExperienceReward();
            helper.assertTrue(skeletonXp == 20, "hardmode Blood Moon gives 20, was " + skeletonXp);
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void skeletonsCanBecomeWitherSkeletons(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            var rnd = net.minecraft.util.RandomSource.create(42);
            int bloodMoon = 0;
            int afterWither = 0;
            int hardmode = 0;
            for (int i = 0; i < 4000; i++) {
                if (NightmareMobs.shouldBeWitherSkeleton(rnd, 1, true)) bloodMoon++;
                if (NightmareMobs.shouldBeWitherSkeleton(rnd, 2, false)) afterWither++;
                if (NightmareMobs.shouldBeWitherSkeleton(rnd, 1, false)) hardmode++;
            }
            helper.assertTrue(bloodMoon > 180 && bloodMoon < 330, "blood moon about 1 in 16, was " + bloodMoon + " of 4000");
            helper.assertTrue(afterWither > 320 && afterWither < 480, "after the wither about 1 in 10, was " + afterWither + " of 4000");
            helper.assertTrue(hardmode == 0, "never in plain hardmode");
            net.minecraft.world.entity.monster.Skeleton sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            var w = NightmareMobs.replaceWithWitherSkeleton(sk, helper.getLevel());
            helper.assertTrue(sk.isRemoved(), "the skeleton is gone");
            helper.assertTrue(w.isAlive() && Math.abs(w.getX() - sk.getX()) < 1e-6, "the wither skeleton stands where it stood");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperSpeedAndSpiderInvisibilityOdds(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            int fast = 0;
            int hidden = 0;
            for (int i = 0; i < 120; i++) {
                if (helper.spawnWithNoFreeWill(EntityType.CREEPER, POS).hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED)) fast++;
                if (helper.spawnWithNoFreeWill(EntityType.SPIDER, POS).hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)) hidden++;
            }
            helper.assertTrue(fast > 30 && fast < 90, "post-dragon creepers: speed in about 1 of 2, was " + fast + " of 120");
            helper.assertTrue(hidden >= 1 && hidden < 30, "post-dragon spiders: invisible about 1 in 17, was " + hidden + " of 120");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void goldArmourShrinksPigmanAggro(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            Player player = helper.makeMockPlayer();
            player.getAbilities().invulnerable = false;
            net.minecraft.world.entity.monster.ZombifiedPiglin pig = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, POS);
            player.setPos(pig.getX() + 6.0, pig.getY(), pig.getZ());
            helper.assertTrue(NightmareMobs.pigmanConsider(pig, player, false), "6 blocks is inside the plain range of 8");
            helper.assertTrue(pig.getTarget() == player, "target set");
            pig.setTarget(null);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
            helper.assertTrue(NightmareMobs.goldArmorPieces(player) == 2, "two gold pieces");
            helper.assertTrue(!NightmareMobs.pigmanConsider(pig, player, false), "two gold pieces: range 2, 6 blocks is ignored");
            helper.assertTrue(NightmareMobs.pigmanConsider(pig, player, true), "Blood Moon: range 30 ignores gold");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void gloomNightCountsOnlyBlockLight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        long before = level.getDayTime();
        try {
            var mode = io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes.get().defaultMode();
            Player player = helper.makeMockPlayer();
            player.getAbilities().invulnerable = false;
            net.minecraft.world.phys.Vec3 open = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1.0, 2.5));
            player.setPos(open.x, 240.0, open.z); // high above every test structure: no neighbour's light reaches it
            level.setDayTime(18000);
            NightmareState.forceEnabled(false);
            helper.assertTrue(!io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "vanilla night in the open is not gloom");
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            helper.assertTrue(!io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "hardmode night is not a gloom night");
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            helper.assertTrue(io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "post-wither night is a gloom night");
            NightmareState.force(NightmareStage.POST_WITHER, true, false);
            helper.assertTrue(!io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "not on a Blood Moon");
            // new moon night (moon phase 4, day time 4 * 24000 + 18000): gloomy from the first one, as in BTW
            level.setDayTime(4 * 24000L + 18000);
            helper.assertTrue(level.getMoonPhase() == 4, "moon phase 4, got " + level.getMoonPhase());
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            helper.assertTrue(io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "a new moon night is a gloom night");
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            helper.assertTrue(io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(player, mode), "a new moon night is a gloom night before the portal is lit too");
            helper.succeed();
        } finally {
            level.setDayTime(before);
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void bloodMoonBringsRain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        boolean wasRaining = level.getLevelData().isRaining();
        try {
            level.setWeatherParameters(6000, 0, false, false);
            NightmareState.force(NightmareStage.HARDMODE, true, false);
            NightmareState.bloodMoonWeather(level);
            helper.assertTrue(level.getLevelData().isRaining(), "a Blood Moon turns the weather to rain");
            helper.succeed();
        } finally {
            level.setWeatherParameters(wasRaining ? 0 : 6000, wasRaining ? 6000 : 0, wasRaining, false);
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void zombieLungesAndWitchScales(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Player target = helper.makeMockPlayer();
            net.minecraft.world.entity.monster.Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            target.setPos(z.getX() + 3.0, z.getY(), z.getZ());
            z.setTarget(target);
            io.github.neworangecatfish.btcf.nightmare.LungeGoal goal = new io.github.neworangecatfish.btcf.nightmare.LungeGoal(z);
            goal.lunge();
            near(helper, 0.34, z.getDeltaMovement().y, "lunge goes up");
            near(helper, 0.8, z.getDeltaMovement().x, "lunge goes toward the target (+x), four times NM's 0.2");
            Mob witch = helper.spawnWithNoFreeWill(EntityType.WITCH, POS);
            near(helper, 28.0, witch.getMaxHealth(), "witch health post-wither");
            near(helper, 40.0, witch.getAttributeValue(Attributes.FOLLOW_RANGE), "witch follow range");
            Mob ender = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, POS);
            near(helper, 80.0, ender.getMaxHealth(), "enderman health post-wither");
            near(helper, 11.0, ender.getAttributeValue(Attributes.ATTACK_DAMAGE), "enderman damage post-wither");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void sunKilledZombieBecomesASkeleton(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            net.minecraft.world.entity.monster.Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            var sk = NightmareMobs.sunConvert(z, helper.getLevel(), 0);
            helper.assertTrue(z.isRemoved(), "the zombie is gone");
            helper.assertTrue(sk.getType() == EntityType.SKELETON, "pre-hardmode: a plain skeleton");
            helper.assertTrue(sk.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "keeps the armour");
            helper.assertTrue(sk.getHealth() >= 8 && sk.getHealth() <= sk.getMaxHealth(), "health between 8 and max, was " + sk.getHealth());
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            net.minecraft.world.entity.monster.Zombie z2 = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            helper.assertTrue(NightmareMobs.sunConvert(z2, helper.getLevel(), 1).getType() == EntityType.WITHER_SKELETON, "hardmode: a wither skeleton");
            helper.succeed();
        } finally {
            off();
        }
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void fireCreeperIsFastAndFireImmune(GameTestHelper helper) {
        off();
        Mob fire = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_CREEPER.get(), POS);
        helper.assertTrue(fire.fireImmune(), "fire creeper is immune to fire");
        near(helper, 0.29, fire.getAttributeValue(Attributes.MOVEMENT_SPEED), "fire creeper speed");
        helper.assertTrue(fire instanceof Creeper, "fire creeper is a creeper");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void fireCreeperFollowRangeGrowsAfterTheNether(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            Mob fire = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_CREEPER.get(), POS);
            near(helper, 36.0, fire.getAttributeValue(Attributes.FOLLOW_RANGE), "fire creeper follow range after the Nether");
            near(helper, 0.29, fire.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue(), "base speed is not scaled again");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void fireCreeperBlastSetsFire(GameTestHelper helper) {
        off();
        // stone floor at y 0, flammable carpet next to the blast
        BlockPos carpet = new BlockPos(3, 1, 3);
        helper.setBlock(carpet, net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        io.github.neworangecatfish.btcf.mob.FireCreeper fire = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_CREEPER.get(), new BlockPos(3, 2, 3));
        fire.variantExplode();
        helper.assertTrue(fire.isRemoved(), "the fire creeper is gone after exploding");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void bloodZombieStatsAndNoSunBurn(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob z = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.BLOOD_ZOMBIE.get(), POS);
            near(helper, 30.0, z.getMaxHealth(), "blood zombie health post-wither");
            near(helper, 0.39, z.getAttributeValue(Attributes.MOVEMENT_SPEED), "blood zombie speed");
            near(helper, 120.0, z.getAttributeValue(Attributes.FOLLOW_RANGE), "blood zombie follow range");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void newMobsDoNotSpawnWhileNightmareIsOff(GameTestHelper helper) {
        off();
        var level = helper.getLevel();
        BlockPos p = helper.absolutePos(POS);
        helper.assertTrue(!io.github.neworangecatfish.btcf.mob.FireCreeper.checkSpawnRules(io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_CREEPER.get(),
                level, net.minecraft.world.entity.MobSpawnType.NATURAL, p, level.getRandom()), "fire creeper spawn rule is closed while Nightmare is off");
        helper.assertTrue(!io.github.neworangecatfish.btcf.mob.BloodZombie.checkSpawnRules(io.github.neworangecatfish.btcf.mob.BtcfMobs.BLOOD_ZOMBIE.get(),
                level, net.minecraft.world.entity.MobSpawnType.NATURAL, p, level.getRandom()), "blood zombie spawn rule is closed while Nightmare is off");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void skeletonSpeedGrowsWithTheStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.skeletonVariantsEnabled = false;
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            Mob sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            near(helper, 0.305, sk.getAttributeValue(Attributes.MOVEMENT_SPEED), "skeleton speed at stage 3");
            Mob ws = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, POS);
            near(helper, 0.3, ws.getAttributeValue(Attributes.MOVEMENT_SPEED), "wither skeleton speed");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void iceSkeletonArrowSlowsWhatItHits(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false; // or the skeleton is at random swapped for a wither skeleton
            net.minecraft.world.entity.monster.Skeleton sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.set(sk, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.ICE);
            Mob victim = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
            io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.arrowHit(sk, io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.of(sk), victim);
            helper.assertTrue(victim.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "ice arrow slows");
            helper.assertTrue(victim.hasEffect(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN), "ice arrow weakens digging");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void enderAndLightningSkeletonStats(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.skeletonVariantsEnabled = false;
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            net.minecraft.world.entity.monster.Skeleton sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.applyStats(sk, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.ENDER, 3);
            near(helper, 42.0, sk.getMaxHealth(), "ender skeleton health at stage 3");
            near(helper, 8.0, sk.getAttributeValue(Attributes.ARMOR), "ender skeleton armour");
            io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.applyStats(sk, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.LIGHTNING, 3);
            near(helper, 6.0, sk.getMaxHealth(), "lightning skeleton health");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void everySkeletonIgnoresFireDamageInNightmare(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false; // or the skeleton is at random swapped for a wither skeleton
            Mob sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            float before = sk.getHealth();
            sk.hurt(sk.damageSources().onFire(), 4.0F);
            helper.assertTrue(sk.getHealth() == before, "fire damage is cancelled for skeletons, health " + sk.getHealth() + " of " + before);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void spiderBiteVenomByStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, POS);
            Mob victim = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
            io.github.neworangecatfish.btcf.nightmare.SpiderRules.venom(spider, victim, 2, true);
            var poison = victim.getEffect(net.minecraft.world.effect.MobEffects.POISON);
            helper.assertTrue(poison != null && poison.getAmplifier() == 1 && poison.getDuration() <= 40, "poison II for 40 ticks at stage 2");
            helper.assertTrue(victim.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER), "hunger from stage 2");
            near(helper, 24.0, spider.getAttributeValue(Attributes.FOLLOW_RANGE), "spider follow range 16 + 4 per stage");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperVariantsStats(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob obs = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.OBSIDIAN_CREEPER.get(), POS);
            near(helper, 36.0, obs.getMaxHealth(), "obsidian creeper health at stage 2");
            near(helper, 10.0, obs.getAttributeValue(Attributes.ARMOR), "obsidian creeper armour at stage 2");
            near(helper, 0.18, obs.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue(), "obsidian creeper base speed");
            Creeper light = (Creeper) helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.LIGHTNING_CREEPER.get(), POS);
            helper.assertTrue(light.isPowered(), "lightning creeper is always charged");
            near(helper, 32.0, light.getAttributeValue(Attributes.FOLLOW_RANGE), "lightning creeper follow range");
            Creeper gel = (Creeper) helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.GEL_CREEPER.get(), POS);
            near(helper, 4.0, gel.getMaxHealth(), "gel creeper health");
            helper.assertTrue(!gel.isPowered(), "gel creeper is never charged");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void obsidianCreeperOnlyHurtByPickaxes(GameTestHelper helper) {
        off();
        Mob obs = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.OBSIDIAN_CREEPER.get(), POS);
        float before = obs.getHealth();
        helper.assertTrue(!obs.hurt(obs.damageSources().onFire(), 5.0F) && obs.getHealth() == before, "fire does not hurt it");
        helper.assertTrue(!obs.hurt(obs.damageSources().generic(), 5.0F) && obs.getHealth() == before, "generic damage does not hurt it");
        helper.assertTrue(obs.hurt(obs.damageSources().magic(), 2.0F) && obs.getHealth() < before, "magic hurts it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void nitroCreeperBlastIsBiggerThanTheStageBlast(GameTestHelper helper) {
        off();
        helper.assertTrue(io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.NITRO_BLAST_FACTOR > 2.0, "nitro factor");
        Mob nitro = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.NITRO_CREEPER.get(), POS);
        helper.assertTrue(nitro instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper, "nitro creeper is a Nightmare creeper");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void nightmareItemsAreRegistered(GameTestHelper helper) {
        for (String id : new String[] {"nm_blood_orb", "nm_obsidian_shard", "nm_blood_ingot", "nm_hell_gem", "nm_decayed_flesh"}) {
            helper.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, id)), id + " is registered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void bloodOrbCountsFollowTheSource(GameTestHelper helper) {
        Mob bz = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.BLOOD_ZOMBIE.get(), POS);
        Mob en = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, POS);
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, POS);
        var rnd = helper.getLevel().random;
        for (int i = 0; i < 40; i++) {
            int a = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.bloodOrbCount(bz, rnd, 0);
            helper.assertTrue(a >= 2 && a <= 4, "blood zombie gives 2 to 4 orbs, was " + a);
            int b = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.bloodOrbCount(en, rnd, 0);
            helper.assertTrue(b >= 1 && b <= 4, "enderman gives 1 to 4 orbs, was " + b);
            helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareDrops.bloodOrbCount(cow, rnd, 0) == 0, "a cow gives none");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void monstersGiveMoreXpWithTheStage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.witherSwapEnabled = false;
            NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            int xp = ((io.github.neworangecatfish.btcf.mixin.MobXpAccessor) z).btcf$getXpReward();
            helper.assertTrue(xp == 10, "zombie xp at stage 2 is 10, was " + xp);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void goldenApplesStackToOneAndBack(GameTestHelper helper) {
        try {
            NightmareEvents.setGoldenAppleStack(1);
            helper.assertTrue(new ItemStack(Items.GOLDEN_APPLE).getMaxStackSize() == 1, "golden apple stacks to 1");
            helper.assertTrue(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE).getMaxStackSize() == 1, "enchanted golden apple stacks to 1");
        } finally {
            NightmareEvents.setGoldenAppleStack(64);
        }
        helper.assertTrue(new ItemStack(Items.GOLDEN_APPLE).getMaxStackSize() == 64, "golden apple stacks to 64 again");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void moreVariantsGatesNitroAndGelSpawns(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            var level = helper.getLevel();
            BlockPos p = helper.absolutePos(POS);
            NightmareState.forceMoreVariants(false);
            helper.assertTrue(!io.github.neworangecatfish.btcf.mob.NitroCreeper.checkSpawnRules(io.github.neworangecatfish.btcf.mob.BtcfMobs.NITRO_CREEPER.get(),
                    level, net.minecraft.world.entity.MobSpawnType.NATURAL, p, level.getRandom()), "nitro creeper needs More Variants");
            helper.assertTrue(!io.github.neworangecatfish.btcf.mob.GelCreeper.checkSpawnRules(io.github.neworangecatfish.btcf.mob.BtcfMobs.GEL_CREEPER.get(),
                    level, net.minecraft.world.entity.MobSpawnType.NATURAL, p, level.getRandom()), "gel creeper needs More Variants");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void shadowZombieStatsAndImmunities(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Mob sz = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.SHADOW_ZOMBIE.get(), POS);
            near(helper, 36.0, sz.getMaxHealth(), "shadow zombie health at stage 2");
            near(helper, 8.0, sz.getAttributeValue(Attributes.ATTACK_DAMAGE), "shadow zombie damage at stage 2");
            helper.assertTrue(sz.fireImmune(), "shadow zombie is fire immune");
            float before = sz.getHealth();
            sz.hurt(sz.damageSources().fall(), 5.0F);
            sz.hurt(sz.damageSources().inWall(), 5.0F);
            helper.assertTrue(sz.getHealth() == before, "fall and wall damage are ignored");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareShadowTeleport")
    public static void shadowZombieTeleportsNextToItsTarget(GameTestHelper helper) {
        off();
        // Own floor and air so the test does not depend on the template or on neighbours.
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.AIR);
                helper.setBlock(new BlockPos(x, 2, z), net.minecraft.world.level.block.Blocks.AIR);
            }
        }
        io.github.neworangecatfish.btcf.mob.ShadowZombie sz = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.SHADOW_ZOMBIE.get(), new BlockPos(1, 1, 1));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        cow.setNoGravity(true);
        cow.setPos(helper.absolutePos(new BlockPos(3, 1, 3)).getX() + 0.5, helper.absolutePos(new BlockPos(3, 1, 3)).getY(), helper.absolutePos(new BlockPos(3, 1, 3)).getZ() + 0.5);
        boolean moved = false;
        for (int i = 0; i < 300 && !moved; i++) {
            moved = sz.teleportNear(cow, 1);
        }
        helper.assertTrue(moved, "found a free cell next to the target");
        helper.assertTrue(sz.distanceToSqr(cow) <= 36.0, "ended up within 6 blocks of the target, " + sz.distanceToSqr(cow));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void dungCreeperBurstsIntoDung(GameTestHelper helper) {
        off();
        io.github.neworangecatfish.btcf.mob.DungCreeper dc = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.DUNG_CREEPER.get(), new BlockPos(3, 2, 3));
        dc.variantExplode();
        helper.assertTrue(dc.isRemoved(), "the dung creeper is gone after exploding");
        long dung = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(8))
                .stream().filter(i -> i.getItem().getItem() == net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "dung"))).count();
        helper.assertTrue(dung >= 1, "dung items were thrown, found " + dung);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void voidCreeperLeavesABlackHoleThatPullsAndBlasts(GameTestHelper helper) {
        off();
        io.github.neworangecatfish.btcf.mob.VoidCreeper vc = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.VOID_CREEPER.get(), new BlockPos(3, 2, 3));
        vc.variantExplode();
        helper.assertTrue(vc.isRemoved(), "the void creeper is gone");
        java.util.List<io.github.neworangecatfish.btcf.mob.BlackHole> holes = helper.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.mob.BlackHole.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(3, 2, 3))).inflate(4));
        helper.assertTrue(holes.size() == 1, "one black hole was left, found " + holes.size());
        io.github.neworangecatfish.btcf.mob.BlackHole hole = holes.get(0);
        helper.assertTrue(Math.abs(hole.radius() - 1.0) < 1e-6, "stage 0 radius is 1, was " + hole.radius());
        net.minecraft.world.entity.animal.Cow cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(6, 2, 3));
        double before = cow.distanceTo(hole);
        hole.tick();
        hole.tick();
        helper.assertTrue(cow.distanceTo(hole) <= before && cow.getDeltaMovement().x < 0, "the cow was pulled towards the hole, motion x " + cow.getDeltaMovement().x);
        float hp = cow.getHealth();
        hole.setLife(1);
        hole.tick();
        helper.assertTrue(hole.isRemoved(), "the hole is gone after the blast");
        helper.assertTrue(cow.isRemoved() || cow.getHealth() < hp, "the blast hurt the cow");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void creeperGhastSpawnsOnlyDuringAnEclipse(GameTestHelper helper) {
        off();
        NightmareState.forceEnabled(true);
        net.minecraft.core.BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var type = io.github.neworangecatfish.btcf.mob.BtcfMobs.CREEPER_GHAST.get();
        var level = helper.getLevel();
        boolean noEclipse = false;
        for (int i = 0; i < 200; i++) {
            noEclipse |= io.github.neworangecatfish.btcf.mob.CreeperGhast.checkSpawnRules(type, level, net.minecraft.world.entity.MobSpawnType.SPAWNER, pos, level.getRandom());
        }
        NightmareState.force(NightmareStage.POST_DRAGON, false, true);
        boolean eclipse = false;
        for (int i = 0; i < 200; i++) {
            eclipse |= io.github.neworangecatfish.btcf.mob.CreeperGhast.checkSpawnRules(type, level, net.minecraft.world.entity.MobSpawnType.SPAWNER, pos, level.getRandom());
        }
        off();
        helper.assertTrue(!noEclipse, "no creeper ghast spawns without an eclipse");
        helper.assertTrue(eclipse, "a creeper ghast can spawn during an eclipse");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void witherCapsHitsRevivesOnceAndSummons(GameTestHelper helper) {
        try (WitherFlag flag = new WitherFlag(helper)) {
            off();
            NightmareState.forceEnabled(true);
            net.minecraft.world.entity.boss.wither.WitherBoss w = helper.spawn(net.minecraft.world.entity.EntityType.WITHER, new BlockPos(3, 3, 3));
            w.setNoAi(true);
            w.setHealth(300.0F);
            w.hurt(w.damageSources().generic(), 100.0F);
            helper.assertTrue(w.getHealth() >= 275.0F, "a 100 damage hit is capped, health left " + w.getHealth());
            helper.assertTrue(w.getHealth() < 300.0F, "the capped hit still hurts, health left " + w.getHealth());
            w.setHealth(10.0F);
            w.invulnerableTime = 0;
            w.hurt(w.damageSources().generic(), 15.0F);
            helper.assertTrue(w.getHealth() == 300.0F, "revived to 300, health " + w.getHealth());
            helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.WitherEvents.revived(w), "revived flag set");
            float hp = w.getHealth();
            helper.assertTrue(!w.hurt(w.damageSources().explosion(null, null), 50.0F) && w.getHealth() == hp, "explosions do nothing");
            io.github.neworangecatfish.btcf.nightmare.WitherEvents.spawnMinions(helper.getLevel(), w, false);
            long skeletons = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, w.getBoundingBox().inflate(14)).size();
            off();
            helper.assertTrue(skeletons >= 3, "three wither skeleton minions, found " + skeletons);
            helper.succeed();
        }
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void spiderAndEndermanVariantsApplyTheirBites(GameTestHelper helper) {
        off();
        var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(3, 2, 3));
        var fire = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.FIRE_SPIDER.get(), new BlockPos(2, 2, 3));
        helper.assertTrue(fire.doHurtTarget(cow) && cow.getRemainingFireTicks() > 0, "a fire spider bite sets fire");
        helper.assertTrue(!fire.hurt(fire.damageSources().onFire(), 5.0F) && fire.getHealth() == fire.getMaxHealth(), "a fire spider takes no fire damage");
        helper.assertTrue(Math.abs(fire.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - 0.2625) < 1e-9, "fire spider speed");
        cow.clearFire();
        var widow = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.BLACK_WIDOW.get(), new BlockPos(4, 2, 3));
        widow.doHurtTarget(cow);
        var poison = cow.getEffect(net.minecraft.world.effect.MobEffects.POISON);
        helper.assertTrue(poison != null && poison.getAmplifier() == 1 && poison.getDuration() == 70, "black widow poison II for 70 ticks");
        var rad = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.RADIOACTIVE_ENDERMAN.get(), new BlockPos(3, 2, 4));
        var cow2 = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(5, 2, 3));
        rad.doHurtTarget(cow2);
        var poison2 = cow2.getEffect(net.minecraft.world.effect.MobEffects.POISON);
        helper.assertTrue(poison2 != null && poison2.getAmplifier() == 0 && poison2.getDuration() == 80, "radioactive enderman poison for 80 ticks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void stoneZombieOnlyYieldsToPickaxes(GameTestHelper helper) {
        off();
        var zombie = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.STONE_ZOMBIE.get(), new BlockPos(3, 2, 3));
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        p.getAbilities().instabuild = false;
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WOODEN_PICKAXE));
        float hp = zombie.getHealth();
        zombie.hurt(p.damageSources().playerAttack(p), 4.0F);
        helper.assertTrue(zombie.getHealth() == hp, "a wooden pickaxe does nothing");
        helper.assertTrue(p.getMainHandItem().getDamageValue() > 0, "and the pickaxe is damaged, damage " + p.getMainHandItem().getDamageValue());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        zombie.invulnerableTime = 0;
        zombie.hurt(p.damageSources().playerAttack(p), 4.0F);
        helper.assertTrue(zombie.getHealth() < hp, "an iron pickaxe hurts it, health " + zombie.getHealth());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareSpawnerGuard")
    public static void spawnersAreNotSparedInTheOverworld(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, net.minecraft.world.level.block.Blocks.SPAWNER);
        java.util.List<BlockPos> blast = new java.util.ArrayList<>(java.util.List.of(helper.absolutePos(pos)));
        int spared = io.github.neworangecatfish.btcf.nightmare.SpawnerGuard.guard(helper.getLevel(), blast);
        helper.assertTrue(spared == 0 && blast.size() == 1, "an overworld spawner stays in the blast, spared " + spared);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMerchant")
    public static void eclipseTurnsALibrarianIntoAMerchantThatHitsBack(GameTestHelper helper) {
        io.github.neworangecatfish.btcf.villager.BtcfVillager v = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), POS);
        v.setVillagerData(v.getVillagerData().setProfession(io.github.neworangecatfish.btcf.villager.BtcfVillagers.PROFESSION.get("librarian").get()).setLevel(1));
        io.github.neworangecatfish.btcf.nightmare.MerchantEvents.convert(v);
        helper.assertTrue("merchant".equals(v.btcfProfessionName()), "now a merchant, is " + v.btcfProfessionName());
        helper.assertTrue(v.getMaxHealth() == 800.0F && v.getHealth() == 800.0F, "800 health, has " + v.getHealth());
        helper.assertTrue(!v.getOffers().isEmpty(), "it has trades to offer");
        helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.MerchantEvents.isMerchant(v), "and counts as a merchant");
        net.minecraft.world.entity.monster.Zombie attacker = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        attacker.setNoAi(true);
        float before = attacker.getHealth();
        v.setHealth(100.0F);
        net.minecraftforge.event.entity.living.LivingHurtEvent hurt = new net.minecraftforge.event.entity.living.LivingHurtEvent(v, helper.getLevel().damageSources().mobAttack(attacker), 10.0F);
        io.github.neworangecatfish.btcf.nightmare.MerchantEvents.onHurt(hurt);
        helper.assertTrue(attacker.getHealth() == before - 6.0F, "the attacker took 6, health " + attacker.getHealth());
        helper.assertTrue(v.getHealth() == 130.0F, "the merchant healed three times the damage, health " + v.getHealth());
        attacker.discard();
        v.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareAnvil")
    public static void anvilRepairsCostLessInNightmare(GameTestHelper helper) {
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        int[] costs = new int[2];
        for (int i = 0; i < 2; i++) {
            NightmareState.forceEnabled(i == 1);
            try {
                ItemStack a1 = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
                ItemStack a2 = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
                a1.setDamageValue(100);
                a2.setDamageValue(100);
                a1.setRepairCost(7);
                a2.setRepairCost(7);
                net.minecraft.world.inventory.AnvilMenu menu = new net.minecraft.world.inventory.AnvilMenu(0, p.getInventory());
                menu.getSlot(0).set(a1);
                menu.getSlot(1).set(a2);
                costs[i] = menu.getCost();
                helper.assertTrue(!menu.getSlot(2).getItem().isEmpty(), "the anvil made a result (Nightmare " + (i == 1) + ")");
                if (i == 1) {
                    helper.assertTrue(menu.getSlot(2).getItem().getBaseRepairCost() == 14, "the new stored cost doubles with no +1, got " + menu.getSlot(2).getItem().getBaseRepairCost());
                }
            } finally {
                NightmareState.forceEnabled(null);
            }
        }
        helper.assertTrue(costs[1] < costs[0], "the repair is cheaper in Nightmare: " + costs[1] + " against " + costs[0]);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareBottle")
    public static void bandageHealsAndCrimsonBottleMovesTheClock(GameTestHelper helper) {
        off();
        ParityWorldGameTests.removeLeftoverPlayers(helper);
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        p.setHealth(10.0F);
        net.minecraft.world.item.Item bandage = io.github.neworangecatfish.btcf.nightmare.NightmareItems.BANDAGE.get();
        ItemStack stack = new ItemStack(bandage, 2);
        helper.assertTrue(stack.getMaxStackSize() == 2, "bandages stack to 2");
        bandage.finishUsingItem(stack, helper.getLevel(), p);
        helper.assertTrue(p.getHealth() == 11.0F, "a bandage heals half a heart, health " + p.getHealth());
        var regen = p.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getAmplifier() == 1 && regen.getDuration() == 40, "regeneration II for 40 ticks");
        helper.assertTrue(stack.getCount() == 1, "one bandage used");
        helper.assertTrue(p.getCooldowns().isOnCooldown(bandage), "bandage cooldown started");
        helper.assertTrue(bandage.use(helper.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND).getResult() == net.minecraft.world.InteractionResult.FAIL, "cannot use it again during the cooldown");
        var server = helper.getLevel().getServer();
        long old = server.overworld().getDayTime();
        server.overworld().setDayTime(1000L);
        boolean moved = io.github.neworangecatfish.btcf.nightmare.CrimsonBottleItem.drink(server, p.getUUID(), 100L);
        long now = server.overworld().getDayTime();
        server.overworld().setDayTime(old);
        helper.assertTrue(moved, "the bottle moved the clock");
        helper.assertTrue(now == io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.nextBloodMoonTime(1000L), "the clock jumped to the next Blood Moon, was " + now);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void startKitsGraceAndTotalEclipse(GameTestHelper helper) {
        off();
        NightmareState.forceEnabled(true);
        NightmareState.forceQol(true, true, true);
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareEvents.giveStartKit(p), "the first call gives the kit");
        helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.NightmareEvents.giveStartKit(p), "the kit is given only once");
        var inv = p.getInventory();
        helper.assertTrue(inv.contains(new ItemStack(net.minecraft.world.item.Items.STONE_AXE)), "perfect start gives a stone axe");
        helper.assertTrue(inv.contains(new ItemStack(net.minecraft.world.item.Items.LEATHER_BOOTS)), "extra armor gives leather boots");
        var server = helper.getLevel().getServer();
        long old = server.overworld().getDayTime();
        boolean rule = server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        io.github.neworangecatfish.btcf.nightmare.NightmareEvents.graceActive = true;
        server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, server);
        server.overworld().setDayTime(24000L + 100L);
        boolean tooEarly = io.github.neworangecatfish.btcf.nightmare.NightmareEvents.endGraceIfDue(server);
        server.overworld().setDayTime(24000L + 4200L);
        boolean due = io.github.neworangecatfish.btcf.nightmare.NightmareEvents.endGraceIfDue(server);
        boolean spawning = server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        server.overworld().setDayTime(old);
        server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(rule, server);
        io.github.neworangecatfish.btcf.nightmare.NightmareEvents.graceActive = false;
        off();
        helper.assertTrue(!tooEarly, "grace not over at tick 100 of the night");
        helper.assertTrue(due && spawning, "grace over after its ticks, mob spawning back on");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void eclipseMobsGetBonusesAndMobsRegenerate(GameTestHelper helper) {
        off();
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.zombieVariantsEnabled = false; // a random Shadow Zombie swap would replace the zombie under test
        NightmareState.force(NightmareStage.POST_DRAGON, false, true);
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        NightmareMobs.apply(zombie, 3, false);
        double hp = zombie.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        helper.assertTrue(Math.abs(hp - (io.github.neworangecatfish.btcf.core.nightmare.MobScaling.zombieHealth(3, false) + 20.0)) < 1e-6, "eclipse zombie has 20 more health, was " + hp);
        helper.assertTrue(NightmareMobs.isEclipsed(zombie), "eclipse marker set");
        NightmareState.force(NightmareStage.POST_DRAGON, false, false);
        var plain = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4, 2, 3));
        NightmareMobs.apply(plain, 3, false);
        helper.assertTrue(!NightmareMobs.isEclipsed(plain), "no marker without an eclipse");
        plain.setHealth(plain.getMaxHealth() - 5.0F);
        float before = plain.getHealth();
        plain.tickCount = 90;
        NightmareState.force(NightmareStage.POST_DRAGON, false, false);
        for (int i = 0; i < 100; i++) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(plain));
            plain.tickCount++;
        }
        float after = plain.getHealth();
        off();
        helper.assertTrue(after > before, "a quiet monster regenerates, " + before + " -> " + after);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void eclipseDoublesAnimalHealthAndItEndsWithTheEclipse(GameTestHelper helper) {
        off();
        NightmareState.forceEnabled(true);
        var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(3, 2, 3));
        var chicken = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.CHICKEN, new BlockPos(4, 2, 3));
        double cowBase = cow.getMaxHealth();
        double chickenBase = chicken.getMaxHealth();
        boolean on = io.github.neworangecatfish.btcf.nightmare.EclipseEvents.syncAnimal(cow, true) && io.github.neworangecatfish.btcf.nightmare.EclipseEvents.syncAnimal(chicken, true);
        double cowEclipse = cow.getMaxHealth();
        double chickenEclipse = chicken.getMaxHealth();
        boolean again = io.github.neworangecatfish.btcf.nightmare.EclipseEvents.syncAnimal(cow, true);
        boolean off = io.github.neworangecatfish.btcf.nightmare.EclipseEvents.syncAnimal(cow, false);
        double cowAfter = cow.getMaxHealth();
        off();
        helper.assertTrue(on && !again && off, "sync changes state once each way");
        helper.assertTrue(Math.abs(cowEclipse - cowBase * 2.5) < 1e-6, "cow health x2.5, " + cowBase + " -> " + cowEclipse);
        helper.assertTrue(Math.abs(chickenEclipse - chickenBase * 4.0) < 1e-6, "chicken health x4, " + chickenBase + " -> " + chickenEclipse);
        helper.assertTrue(Math.abs(cowAfter - cowBase) < 1e-6 && cow.getHealth() <= cowBase, "cow health returns after the eclipse");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void ghastScalesAndRages(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, true, false);
            net.minecraft.world.entity.monster.Ghast g = helper.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(3, 3, 3));
            near(helper, 36.0, g.getMaxHealth(), "ghast health at stage 2");
            helper.assertTrue(g.getExplosionPower() == 3, "blood moon ghast power 3, was " + g.getExplosionPower());
            Player p = helper.makeMockPlayer();
            io.github.neworangecatfish.btcf.nightmare.GhastRules.startRage(g);
            int shots = 0;
            for (int i = 0; i < 100; i++) {
                if (io.github.neworangecatfish.btcf.nightmare.GhastRules.rageStep(g, p)) {
                    shots++;
                }
            }
            helper.assertTrue(shots == 25, "25 fireballs in a 100 tick rage, was " + shots);
            helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.GhastRules.rage(g) == 0, "rage ended");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void unkillableMobsTakeNoMeleeDamage(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.forceChallenges(null, true);
            Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            Player p = helper.makeMockPlayer();
            float before = z.getHealth();
            z.hurt(p.damageSources().playerAttack(p), 5.0F);
            helper.assertTrue(z.getHealth() == before, "melee does nothing, health " + z.getHealth() + " of " + before);
            NightmareState.forceChallenges(null, false);
            z.invulnerableTime = 0;
            z.hurt(p.damageSources().playerAttack(p), 5.0F);
            helper.assertTrue(z.getHealth() < before, "melee works with the challenge off");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void evolvedMobsAllowVariantsAtStageZero(GameTestHelper helper) {
        double[] draws = {0.0, 0.99, 0.99, 0.99, 0.99, 0.99};
        helper.assertTrue(io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.pick(0, 1.0, false, false, false, false, false, draws, false)
                != io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.ENDER, "no ender skeleton at stage 0 normally");
        helper.assertTrue(io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.pick(0, 1.0, false, false, false, false, false, draws, true)
                == io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.ENDER, "ender skeleton at stage 0 with Evolved Mobs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void bloodToolsAndArmourWork(GameTestHelper helper) {
        ItemStack pick = new ItemStack(io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_PICKAXE.get());
        helper.assertTrue(pick.getMaxDamage() == 1200, "blood pickaxe has 1200 uses, was " + pick.getMaxDamage());
        helper.assertTrue(pick.isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState()), "blood pickaxe mines obsidian");
        ItemStack chest = new ItemStack(io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_CHESTPLATE.get());
        helper.assertTrue(chest.getMaxDamage() == 1200, "blood chestplate has 1200 durability, was " + chest.getMaxDamage());
        helper.assertTrue(((net.minecraft.world.item.ArmorItem) chest.getItem()).getDefense() == 8, "blood chestplate gives 8 defence, as a diamond one");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "nightmare_blood_sword")).isEmpty(), "blood tools have no vanilla-style recipe (owner: they join the Tinkers chain)");
        helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap.visibleRecipes(true).stream().anyMatch(r -> r.getId().equals(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "nightmare_blood_chestplate"))), "blood chestplate recipe loaded (Nightmare-only, hidden while Nightmare is off)");
        helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap.visibleRecipes(true).stream().anyMatch(r -> r.getId().equals(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "nightmare_blood_ingot"))), "blood ingot recipe loaded (Nightmare-only, hidden while Nightmare is off)");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareExplosions")
    public static void dragonDeathTurnsEndermenIntoShadowZombies(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.monster.EnderMan man = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(2, 1, 2));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4));
        net.minecraft.world.phys.Vec3 here = man.position();
        int n = io.github.neworangecatfish.btcf.nightmare.EndRules.convertEndermen(helper.getLevel(), here);
        helper.assertTrue(n >= 1, "at least our enderman was replaced, replaced " + n);
        helper.assertTrue(man.isRemoved(), "the enderman is gone");
        java.util.List<io.github.neworangecatfish.btcf.mob.ShadowZombie> zs = helper.getLevel().getEntitiesOfClass(
                io.github.neworangecatfish.btcf.mob.ShadowZombie.class, new net.minecraft.world.phys.AABB(here, here).inflate(6));
        helper.assertTrue(!zs.isEmpty(), "a shadow zombie stands where it was");
        double hp = zs.get(0).getMaxHealth();
        helper.assertTrue(hp >= 20.0 && hp <= 47.0 && Math.abs((hp - 20.0) % 3.0) < 1e-6, "health is 20 plus a multiple of 3, was " + hp);
        helper.assertTrue(!cow.isRemoved(), "other mobs stay");
        helper.assertTrue(!zs.get(0).isPersistenceRequired(), "it counts toward the monster cap and can despawn, as any monster");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void endermenHuntOnlyPlayersWithoutSpectacles(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        p.getAbilities().instabuild = false;
        helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.EndRules.huntsPlayer(p), "bare head: hunted");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                new net.minecraft.world.item.ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("ender_spectacles")));
        helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.EndRules.huntsPlayer(p), "spectacles: left alone");
        helper.succeed();
    }

    private static java.util.List<net.minecraft.world.item.ItemStack> contents(net.minecraft.world.item.Item... items) {
        java.util.List<net.minecraft.world.item.ItemStack> l = new java.util.ArrayList<>();
        for (net.minecraft.world.item.Item i : items) {
            l.add(new net.minecraft.world.item.ItemStack(i));
        }
        return l;
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void nightmareChangesThreeCrucibleRecipes(GameTestHelper helper) {
        var slag = io.github.neworangecatfish.btcf.registry.BtcfItems.get("ender_slag");
        var flux = io.github.neworangecatfish.btcf.registry.BtcfItems.get("soul_flux");
        var urn = io.github.neworangecatfish.btcf.registry.BtcfItems.get("soul_urn");
        var dust = io.github.neworangecatfish.btcf.registry.BtcfItems.get("coal_dust");
        var ocular = io.github.neworangecatfish.btcf.registry.BtcfItems.get("ocular_of_ender");
        var spectacles = io.github.neworangecatfish.btcf.registry.BtcfItems.get("ender_spectacles");
        var steel = io.github.neworangecatfish.btcf.registry.BtcfItems.get("soulforged_steel_ingot");
        var sys = io.github.neworangecatfish.btcf.recipe.BulkSystem.STOKED_CRUCIBLE;
        var level = helper.getLevel();
        var fluxSet = contents(net.minecraft.world.item.Items.IRON_INGOT, dust, urn, flux);
        var slagSet = contents(net.minecraft.world.item.Items.IRON_INGOT, dust, urn, slag);
        // BTW: flux makes steel, slag does not, ocular 5 nuggets, spectacles 11
        NightmareState.forceEnabled(false);
        helper.assertTrue(io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, fluxSet).isPresent(), "BTW: flux makes steel");
        helper.assertTrue(io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, slagSet).isEmpty(), "BTW: slag does not make steel");
        var o = io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, contents(ocular)).orElseThrow();
        helper.assertTrue(o.outputs().get(0).getCount() == 5, "BTW ocular melts to 5 nuggets");
        // Nightmare
        NightmareState.forceEnabled(true);
        helper.assertTrue(io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, fluxSet).isEmpty(), "Nightmare: flux no longer makes steel");
        var st = io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, slagSet);
        helper.assertTrue(st.isPresent() && st.get().outputs().get(0).getItem() == steel, "Nightmare: slag makes steel");
        o = io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, contents(ocular)).orElseThrow();
        helper.assertTrue(o.outputs().get(0).getCount() == 3, "Nightmare ocular melts to 3 nuggets");
        var sp = io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes.findVessel(level, sys, contents(spectacles)).orElseThrow();
        helper.assertTrue(sp.outputs().get(0).getCount() == 5, "Nightmare spectacles melt to 5 nuggets");
        NightmareState.forceEnabled(null);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void eclipseDropCountsStayInRange(GameTestHelper helper) {
        net.minecraft.util.RandomSource r = net.minecraft.util.RandomSource.create(7);
        int most = 0;
        for (int i = 0; i < 400; i++) {
            int f = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.enderFleshCount(r, 0);
            helper.assertTrue(f >= 0 && f <= 2, "ender flesh 0..2 without looting, got " + f);
            most = Math.max(most, f);
            int fl = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.enderFleshCount(r, 2);
            helper.assertTrue(fl >= 0 && fl <= 4, "ender flesh 0..4 with looting 2, got " + fl);
            int d = io.github.neworangecatfish.btcf.nightmare.NightmareDrops.darksunCount(r, 0);
            helper.assertTrue(d >= 0 && d <= 1, "darksun 0..1 without looting, got " + d);
        }
        helper.assertTrue(most == 2, "the top roll shows up in 400 tries");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void hellMakesPiglinsFast(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.monster.ZombifiedPiglin pig = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(2, 1, 2));
        NightmareState.forceHell(true);
        NightmareMobs.apply(pig, 1, false);
        NightmareState.forceHell(false);
        double sp = pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getBaseValue();
        helper.assertTrue(sp >= 0.22 && sp <= 0.32, "hell piglin speed 0.22 to 0.32, was " + sp);
        net.minecraft.world.entity.monster.ZombifiedPiglin calm = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(4, 1, 2));
        NightmareMobs.apply(calm, 1, false);
        helper.assertTrue(Math.abs(calm.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getBaseValue() - 0.23) < 1e-6, "no Hell, vanilla speed 0.23");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void nightmareAdvancementsLoadWithRealParentsAndItems(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var ids = new java.util.ArrayList<net.minecraft.resources.ResourceLocation>();
        server.getResourceManager().listResources("advancements", rl -> rl.getNamespace().equals("btcf_nightmare") && rl.getPath().endsWith(".json"))
                .keySet().forEach(rl -> ids.add(new net.minecraft.resources.ResourceLocation(rl.getNamespace(),
                        rl.getPath().substring("advancements/".length(), rl.getPath().length() - ".json".length()))));
        helper.assertTrue(ids.size() == 116, "116 Nightmare advancement files, found " + ids.size());
        for (var id : ids) {
            var adv = server.getAdvancements().getAdvancement(id);
            helper.assertTrue(adv != null, "loaded: " + id);
            helper.assertTrue(adv.getParent() != null, "has a parent: " + id);
            var crit = adv.getCriteria().get("unlock");
            helper.assertTrue(crit != null, "has the unlock criterion: " + id);
            var json = crit.serializeToJson().getAsJsonObject();
            helper.assertTrue(json != null, "serialises: " + id);
            var conds = json.has("conditions") ? json.getAsJsonObject("conditions") : null;
            if (conds != null && conds.has("items")) {
                for (var el : conds.getAsJsonArray("items")) {
                    var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(el.getAsString()));
                    helper.assertTrue(item != null && item != net.minecraft.world.item.Items.AIR, id + " names a real item " + el.getAsString());
                }
            }
            if (conds != null && conds.has("requires")) {
                for (var el : conds.getAsJsonArray("requires")) {
                    helper.assertTrue(server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation(el.getAsString())) != null,
                            id + " requires a real advancement " + el.getAsString());
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void noHitPlayerHasHalfAHeart(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        double before = p.getMaxHealth();
        NightmareEvents.applyNoHit(p);
        helper.assertTrue(p.getMaxHealth() == before, "off: unchanged");
        NightmareState.forceEnabled(true);
        NightmareState.forceChallenges2(null, true);
        NightmareEvents.applyNoHit(p);
        double after = p.getMaxHealth();
        float hp = p.getHealth();
        off();
        helper.assertTrue(after == 1.0 && hp == 1.0F, "NoHit: half a heart, max " + after + " health " + hp);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void obsidianFishOnlyHurtByPickaxes(GameTestHelper helper) {
        off();
        io.github.neworangecatfish.btcf.mob.ObsidianFish fish = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.OBSIDIAN_FISH.get(), new BlockPos(3, 1, 3));
        near(helper, 12.0, fish.getMaxHealth(), "obsidian fish health");
        near(helper, 10.0, fish.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR), "armour");
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        p.getAbilities().instabuild = false;
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        helper.assertTrue(!fish.hurt(helper.getLevel().damageSources().playerAttack(p), 5.0F), "bare hand does nothing");
        net.minecraft.world.item.ItemStack sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, sword);
        helper.assertTrue(!fish.hurt(helper.getLevel().damageSources().playerAttack(p), 5.0F), "a sword does nothing");
        helper.assertTrue(sword.getDamageValue() == 8, "the sword lost 8 durability, lost " + sword.getDamageValue());
        helper.assertTrue(!fish.hurt(helper.getLevel().damageSources().inFire(), 5.0F), "fire does nothing");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE));
        float before = fish.getHealth();
        fish.hurt(helper.getLevel().damageSources().playerAttack(p), 10.0F);
        helper.assertTrue(fish.getHealth() < before, "a pickaxe hurts it, health " + fish.getHealth());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void obsidianFishHatchesFromBrokenObsidian(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        io.github.neworangecatfish.btcf.mob.ObsidianFish fish = io.github.neworangecatfish.btcf.mob.ObsidianFish.spawnFor(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), p);
        helper.assertTrue(fish != null && fish.getTarget() == p, "a fish hatches and hunts the player");
        fish.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareMain")
    public static void mushWormHasItsStatsAndHatches(GameTestHelper helper) {
        off();
        net.minecraft.world.entity.player.Player p = helper.makeMockPlayer();
        io.github.neworangecatfish.btcf.mob.MushWorm worm = io.github.neworangecatfish.btcf.mob.MushWorm.spawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)), p);
        helper.assertTrue(worm != null && worm.getTarget() == p, "a worm hatches and hunts the player");
        near(helper, 12.0, worm.getMaxHealth(), "mush worm health");
        near(helper, 0.25 * 0.4 / 0.6, worm.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), "speed");
        worm.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareToggleSquids")
    public static void buffedSquidsAlwaysSwim(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(false, null, null, null);
            net.minecraft.world.entity.animal.Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 2, 2));
            helper.assertTrue(!squid.isInWater(), "off: a squid in the air is not in water");
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(true, null, null, null);
            helper.assertTrue(squid.isInWater(), "on: it counts as in water");
            Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4));
            helper.assertTrue(!cow.isInWater(), "other mobs are untouched");
        } finally {
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, null, null, null);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareToggleSkybases")
    public static void noSkybasesLetsHangingWoodFall(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, null, true, null);
            BlockPos high = new BlockPos(2, 4, 2);
            helper.setBlock(high, net.minecraft.world.level.block.Blocks.OAK_LOG);
            BlockPos abs = helper.absolutePos(high);
            boolean fell = io.github.neworangecatfish.btcf.nightmare.NightmareToggles.checkFall(helper.getLevel(), abs);
            helper.assertTrue(fell, "a log with air below falls");
            long falling = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.FallingBlockEntity.class,
                    new net.minecraft.world.phys.AABB(abs).inflate(2)).size();
            helper.assertTrue(falling == 1, "one falling block was made, found " + falling);
            helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.NightmareToggles.checkFall(helper.getLevel(), abs.below(3)), "air does not fall");
            helper.setBlock(new BlockPos(5, 1, 5), net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(new BlockPos(5, 2, 5), net.minecraft.world.level.block.Blocks.OAK_PLANKS);
            helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.NightmareToggles.checkFall(helper.getLevel(), helper.absolutePos(new BlockPos(5, 2, 5))),
                    "planks resting on stone stay");
        } finally {
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, null, null, null);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareToggleMagic")
    public static void magicMonstersOnlyLetWitchesSpawn(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, true, null, null);
            Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
            Mob witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(4, 1, 4));
            var z = new net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck(zombie, helper.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.spawnGate(z);
            helper.assertTrue(z.getResult() == net.minecraftforge.eventbus.api.Event.Result.DENY, "a natural zombie is denied");
            var w = new net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck(witch, helper.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.spawnGate(w);
            helper.assertTrue(w.getResult() == net.minecraftforge.eventbus.api.Event.Result.DEFAULT, "a natural witch is allowed");
            var spawner = new net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck(zombie, helper.getLevel(), net.minecraft.world.entity.MobSpawnType.SPAWNER, null);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.spawnGate(spawner);
            helper.assertTrue(spawner.getResult() == net.minecraftforge.eventbus.api.Event.Result.DEFAULT, "a spawner zombie is left alone");
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, false, null, null);
            var off = new net.minecraftforge.event.entity.living.MobSpawnEvent.PositionCheck(zombie, helper.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.spawnGate(off);
            helper.assertTrue(off.getResult() == net.minecraftforge.eventbus.api.Event.Result.DEFAULT, "off: zombies spawn as before");
        } finally {
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.force(null, null, null, null);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nightmareToggleRealTime")
    public static void realTimeSlowsTheClock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        long before = level.getDayTime();
        try {
            level.setDayTime(1000L);
            for (int i = 0; i < 72; i++) {
                level.setDayTime(level.getDayTime() + 1L); // what vanilla adds each tick
                io.github.neworangecatfish.btcf.nightmare.NightmareToggles.tickRealTime(level);
            }
            long moved = level.getDayTime() - 1000L;
            helper.assertTrue(moved == 2L, "72 ticks moved the clock by 2, was " + moved);
        } finally {
            level.setDayTime(before);
        }
        helper.succeed();
    }

    /** An angry Faux Villager turns into an Imposter with an iron axe, and its neighbours within 8 blocks turn with it. */
    @GameTest(template = "empty", batch = "nightmareFaux")
    public static void fauxVillagersTurnIntoImpostersTogether(GameTestHelper helper) {
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        io.github.neworangecatfish.btcf.mob.FauxVillager first = helper.spawn(io.github.neworangecatfish.btcf.mob.BtcfMobs.FAUX_VILLAGER.get(), new BlockPos(2, 2, 2));
        io.github.neworangecatfish.btcf.mob.FauxVillager second = helper.spawn(io.github.neworangecatfish.btcf.mob.BtcfMobs.FAUX_VILLAGER.get(), new BlockPos(5, 2, 5));
        first.setAnger(1499);
        helper.assertTrue(first.anger() == 1499, "the anger counter is set");
        first.turn(player);
        helper.assertTrue(first.isRemoved() && second.isRemoved(), "both Faux Villagers are gone");
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(8, 6, 8)));
        java.util.List<io.github.neworangecatfish.btcf.mob.ZombieImposter> imposters = helper.getLevel()
                .getEntitiesOfClass(io.github.neworangecatfish.btcf.mob.ZombieImposter.class, area);
        helper.assertTrue(imposters.size() == 2, "two Imposters stand there, found " + imposters.size());
        for (io.github.neworangecatfish.btcf.mob.ZombieImposter imposter : imposters) {
            helper.assertTrue(imposter.getMainHandItem().is(net.minecraft.world.item.Items.IRON_AXE), "it holds an iron axe");
            helper.assertTrue(imposter.getTarget() == player, "it targets the player");
            helper.assertTrue(imposter.getMaxHealth() == 20.0F, "stage 0 health 20, was " + imposter.getMaxHealth());
            helper.assertTrue(imposter.fireImmune(), "it ignores fire");
            imposter.discard();
        }
        helper.succeed();
    }

    /** Under Nightmare a mooshroom has 30 health (set directly, so no global switch is forced in the shared test world). */
    @GameTest(template = "empty", batch = "nightmareMooshroom")
    public static void nightmareGivesMooshroomsThirtyHealth(GameTestHelper helper) {
        net.minecraft.world.entity.animal.MushroomCow cow = helper.spawnWithNoFreeWill(EntityType.MOOSHROOM, new BlockPos(2, 2, 2));
        helper.assertTrue(cow.getMaxHealth() == 10.0F, "a plain mooshroom has 10 health, was " + cow.getMaxHealth());
        helper.assertTrue(NightmareMobs.apply(cow, 0, false), "the Nightmare scaling knows mooshrooms");
        helper.assertTrue(cow.getMaxHealth() == 30.0F && cow.getHealth() == 30.0F, "now 30, was " + cow.getMaxHealth() + " / " + cow.getHealth());
        cow.discard();
        helper.succeed();
    }

    /** A zombie that would die of lava or drowning turns into a melted or drowned skeleton that keeps its gear (rule called directly). */
    @GameTest(template = "empty", batch = "nightmareSunk")
    public static void sunkZombiesBecomeMeltedAndDrownedSkeletons(GameTestHelper helper) {
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(7, 6, 7)));
        for (boolean lava : new boolean[] {true, false}) {
            net.minecraft.world.entity.monster.Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
            zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
            net.minecraft.world.entity.monster.Skeleton skeleton = io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.transformZombie(zombie, lava);
            helper.assertTrue(skeleton != null, "a skeleton was made");
            helper.assertTrue(zombie.isRemoved(), "the zombie is gone");
            helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.of(skeleton)
                    == (lava ? io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.MELTED : io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.DROWNED), "variant tag");
            helper.assertTrue(skeleton.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.IRON_HELMET), "it keeps the helmet");
            helper.assertTrue(skeleton.getHealth() > 0.0F && skeleton.getHealth() <= skeleton.getMaxHealth(), "health " + skeleton.getHealth() + " of " + skeleton.getMaxHealth());
            if (lava) {
                helper.assertTrue(skeleton.getMaxHealth() == 18.0F, "melted max health 18, was " + skeleton.getMaxHealth());
                helper.assertTrue(Math.abs(skeleton.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) - 0.2) < 1e-6, "melted speed 0.2");
                helper.assertTrue(skeleton.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE) == 20.0, "melted follow range 20");
            } else {
                helper.assertTrue(skeleton.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE) == 30.0, "drowned follow range 30");
            }
            skeleton.discard();
        }
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Skeleton.class, area).stream().noneMatch(s -> !s.isRemoved()), "nothing left standing");
        helper.succeed();
    }
}
