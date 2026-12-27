package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.ai.BreakBarricadeGoal;
import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import io.github.neworangecatfish.btcf.nightmare.HeldWeapons;
import io.github.neworangecatfish.btcf.nightmare.MobRemainders;
import io.github.neworangecatfish.btcf.nightmare.MoonSpawns;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareWitches;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** The smaller Nightmare Mode mob rules: spawning on a Blood Moon, wall breaking, reach, auras and special attacks. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareRemainderGameTests {
    /** Nightmare on at a given night, without the random swaps that would replace a spawned mob with another kind. */
    private static void on(boolean bloodMoon, boolean eclipse) {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.zombieVariantsEnabled = false; // or a zombie under test is at random swapped for a Shadow Zombie
        NightmareState.force(NightmareStage.POST_WITHER, bloodMoon, eclipse);
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        NightmareState.forceEnabled(null);
    }

    private static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    @GameTest(template = "empty", batch = "nmMoonLight")
    public static void bloodMoonSpawnsInTorchlightAndOnGlass(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.GLASS);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.GLOWSTONE); // light 14 where the monster would stand
        // the light needs a moment; the state is forced inside, or the server would have put the real time's back
        helper.runAfterDelay(10, () -> {
            var level = helper.getLevel();
            BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
            var zombie = EntityType.ZOMBIE.create(level);
            zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            try {
                helper.assertTrue(level.getMaxLocalRawBrightness(at) >= 13, "not lit: " + level.getMaxLocalRawBrightness(at));
                for (boolean bloodMoon : new boolean[] {true, false}) { // a Blood Moon, then an eclipse
                    on(bloodMoon, !bloodMoon);
                    String when = bloodMoon ? " on a Blood Moon" : " in an eclipse";
                    helper.assertTrue(NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, at, EntityType.ZOMBIE),
                            "glass position" + when);
                    helper.assertTrue(Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.NATURAL, at, level.random),
                            "the monster's own rules refuse glass" + when);
                    helper.assertTrue(zombie.checkSpawnRules(level, MobSpawnType.NATURAL), "the last check refuses the light" + when);
                }
                on(true, false);
                helper.assertTrue(Boolean.TRUE.equals(MoonSpawns.darkEnough(level, at, level.random)), "any light");
                helper.assertTrue(Monster.isDarkEnoughToSpawn(level, at, level.random), "the game asks us");
                on(false, false);
                helper.assertTrue(MoonSpawns.darkEnough(level, at, level.random) == null, "an ordinary night is left alone");
                helper.assertTrue(!NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, at, EntityType.ZOMBIE),
                        "glass will not do otherwise");
                helper.assertTrue(!Mob.checkMobSpawnRules(EntityType.ZOMBIE, level, MobSpawnType.NATURAL, at, level.random),
                        "the monster's own rules take glass on an ordinary night");
                helper.assertTrue(!zombie.checkSpawnRules(level, MobSpawnType.NATURAL), "bright light will not do otherwise");
            } finally {
                off();
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "nmMoonDespawn")
    public static void bloodMoonClearsMonstersNobodyIsNear(GameTestHelper helper) {
        try {
            on(true, false);
            var zombie = EntityType.ZOMBIE.create(helper.getLevel());
            zombie.moveTo(helper.absolutePos(new BlockPos(1, 1, 1)).getX() + 0.5, helper.absolutePos(new BlockPos(1, 1, 1)).getY(),
                    helper.absolutePos(new BlockPos(1, 1, 1)).getZ() + 0.5);
            zombie.setPersistenceRequired();
            helper.assertTrue(!MoonSpawns.despawnStep(zombie, 0) && !zombie.isRemoved(), "a persistent one stays");
            var other = EntityType.ZOMBIE.create(helper.getLevel());
            other.moveTo(zombie.getX(), zombie.getY(), zombie.getZ());
            boolean playerNear = helper.getLevel().getNearestPlayer(other.getX(), other.getY(), other.getZ(), 128.0, true) != null;
            helper.assertTrue(MoonSpawns.despawnStep(other, 0) != playerNear, "one with nobody near is removed");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWallBreak")
    public static void bloodMoonZombieBreaksStoneFast(GameTestHelper helper) {
        try {
            floor(helper, 3);
            helper.setBlock(new BlockPos(1, 1, 2), Blocks.STONE);
            helper.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
            on(false, false);
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            BreakBarricadeGoal goal = new BreakBarricadeGoal(zombie);
            BlockPos wall = helper.absolutePos(new BlockPos(1, 1, 2));
            helper.assertTrue(!goal.canBreak(helper.getLevel().getBlockState(wall), wall), "stone holds on an ordinary night");
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_PICKAXE));
            helper.assertTrue(goal.canBreak(helper.getLevel().getBlockState(wall), wall), "not against a pickaxe");
            zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            on(true, false);
            helper.assertTrue(goal.canBreak(helper.getLevel().getBlockState(wall), wall), "nor on a Blood Moon");
            helper.assertTrue(!goal.canBreak(Blocks.OBSIDIAN.defaultBlockState(), wall), "obsidian holds");
            helper.assertTrue(!goal.canBreak(Blocks.BEDROCK.defaultBlockState(), wall), "bedrock holds");
            zombie.setTarget(helper.makeMockPlayer());
            zombie.getTarget().moveTo(wall.getX() + 0.5, wall.getY(), wall.getZ() + 2.5);
            zombie.moveTo(wall.getX() + 0.5, wall.getY(), wall.getZ() - 0.4);
            zombie.horizontalCollision = true;
            helper.assertTrue(goal.canUse(), "it goes for the wall in the way");
            goal.start();
            goal.tick();
            helper.assertTrue(goal.progress() == 9, "nine times the work of a plain tick, got " + goal.progress());
            goal.stop();
            zombie.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmReach")
    public static void swordsReachFurther(GameTestHelper helper) {
        try {
            floor(helper, 3);
            on(false, false);
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 1, 1));
            var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 1));
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            zombie.setBaby(false);
            helper.assertTrue(HeldWeapons.reachSq(zombie, target) == 10.0, "a long weapon");
            zombie.setBaby(true);
            helper.assertTrue(HeldWeapons.reachSq(zombie, target) == 5.0, "a baby reaches less");
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            helper.assertTrue(HeldWeapons.reachSq(zombie, target) == 0.0, "a stick is not one");
            zombie.discard();
            target.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitchStrike")
    public static void witchThrowsAndCallsLightningOnACreeper(GameTestHelper helper) {
        try {
            floor(helper, 3);
            on(false, false);
            var witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(0, 1, 1));
            var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 1, 1));
            creeper.getEntityData().set(io.github.neworangecatfish.btcf.mixin.CreeperAccessor.btcf$dataIsPowered(), false);
            Player player = helper.makeMockPlayer();
            player.moveTo(witch.getX() + 20, witch.getY(), witch.getZ());
            witch.setTarget(player);
            witch.performRangedAttack(player, 1.0F);
            witch.tickCount = 20;
            helper.assertTrue(!NightmareWitches.strikeStep(witch), "not before the counter is full");
            witch.getPersistentData().putInt("btcf_nm_witch_strike", NightmareWitches.STRIKE_COOLDOWN);
            helper.assertTrue(NightmareWitches.strikeStep(witch), "lightning falls");
            helper.assertTrue(creeper.hasEffect(MobEffects.FIRE_RESISTANCE), "and the creeper will not burn");
            helper.getLevel().getEntitiesOfClass(Entity.class, witch.getBoundingBox().inflate(4)).forEach(Entity::discard);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmCreeperSurvives")
    public static void eclipsedCreeperOutlivesItsBlast(GameTestHelper helper) {
        GameRules.BooleanValue griefing = helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = griefing.get();
        try {
            floor(helper, 3);
            griefing.set(false, helper.getLevel().getServer());
            on(false, true);
            Creeper creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 1, 1));
            creeper.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 1));
            creeper.setTarget(target);
            var explode = Creeper.class.getDeclaredMethod("explodeCreeper");
            explode.setAccessible(true);
            // the blast kills this target; the creeper lives all the same
            target.setHealth(1.0F);
            explode.invoke(creeper);
            helper.assertTrue(!target.isAlive(), "the target died");
            helper.assertTrue(creeper.isAlive(), "it lives");
            NightmareEvents.shearExplode(creeper);
            helper.assertTrue(creeper.isAlive(), "shears do not finish it either");
            creeper.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, false);
            explode.invoke(creeper);
            helper.assertTrue(creeper.isRemoved(), "a plain one does not");
            target.discard();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } finally {
            griefing.set(before, helper.getLevel().getServer());
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmChargedDrops")
    public static void chargedCreeperDropsAGhastTear(GameTestHelper helper) {
        try {
            on(false, false);
            Creeper creeper = EntityType.CREEPER.create(helper.getLevel());
            creeper.getEntityData().set(io.github.neworangecatfish.btcf.mixin.CreeperAccessor.btcf$dataIsPowered(), true);
            List<ItemEntity> drops = new ArrayList<>();
            MobRemainders.onDrops(new LivingDropsEvent(creeper, creeper.damageSources().generic(), drops, 0, false));
            helper.assertTrue(drops.stream().anyMatch(d -> d.getItem().is(Items.GHAST_TEAR)), "a tear");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmAura")
    public static void calmEndermanWearsPlayersDown(GameTestHelper helper) {
        try {
            floor(helper, 3);
            on(false, false);
            var enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(1, 1, 1));
            Player player = helper.makeMockPlayer();
            MobRemainders.auraOn(enderman, player);
            helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS) && player.hasEffect(MobEffects.DIG_SLOWDOWN)
                    && player.hasEffect(MobEffects.WEAKNESS) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "four effects");
            enderman.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGhastBack")
    public static void ghastBacksAwayAndBlazeSeesFurther(GameTestHelper helper) {
        try {
            on(false, false);
            var ghast = EntityType.GHAST.create(helper.getLevel());
            BlockPos at = helper.absolutePos(new BlockPos(1, 3, 1));
            ghast.moveTo(at.getX(), at.getY(), at.getZ());
            var target = EntityType.ZOMBIE.create(helper.getLevel());
            target.moveTo(at.getX() + 5, at.getY(), at.getZ());
            ghast.setTarget(target);
            helper.assertTrue(GhastRules.backOff(ghast), "too close");
            helper.assertTrue(ghast.getMoveControl().getWantedX() < ghast.getX() - 20, "it heads the other way");
            target.moveTo(at.getX() + 30, at.getY(), at.getZ());
            helper.assertTrue(!GhastRules.backOff(ghast), "far enough");
            var blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(1, 1, 1));
            helper.assertTrue(blaze.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue() == 30.0, "a blaze notices from 30 blocks");
            blaze.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitherBreaks")
    public static void witherClearsStoneButNotObsidian(GameTestHelper helper) {
        try {
            on(false, false);
            helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
            helper.setBlock(new BlockPos(1, 2, 1), Blocks.OBSIDIAN);
            WitherBoss wither = EntityType.WITHER.create(helper.getLevel());
            BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
            wither.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            MobRemainders.witherBreaks(wither);
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(1, 1, 1));
            helper.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(1, 2, 1));
            MobRemainders.witherBlink(wither);
            helper.assertTrue(Math.abs(wither.getX() - at.getX() - 0.5) >= 2.0, "it blinks");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmShadowEclipse")
    public static void eclipsedShadowZombieGetsBehind(GameTestHelper helper) {
        try {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(1, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(1, 1, z), Blocks.AIR);
                helper.setBlock(new BlockPos(1, 2, z), Blocks.AIR);
            }
            on(false, true);
            var shadow = helper.spawnWithNoFreeWill(BtcfMobs.SHADOW_ZOMBIE.get(), new BlockPos(1, 1, 7));
            shadow.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            Player player = helper.makeMockPlayer();
            BlockPos at = helper.absolutePos(new BlockPos(1, 1, 6));
            player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            player.setYRot(0.0F);
            helper.assertTrue(shadow.teleportBehind(player, 5), "there is room");
            helper.assertTrue(shadow.getZ() < player.getZ() - 4, "behind a player facing south");
            shadow.doHurtTarget(player);
            shadow.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBloodZombie")
    public static void bloodZombieStaysOutsideTheCapAndWormsLeavePollen(GameTestHelper helper) {
        try {
            floor(helper, 3);
            on(false, false);
            var zombie = BtcfMobs.BLOOD_ZOMBIE.get().create(helper.getLevel());
            helper.assertTrue(zombie.getClassification(true) == MobCategory.MISC, "not counted");
            helper.assertTrue(zombie.getClassification(false) == MobCategory.MONSTER, "still a monster");
            helper.assertTrue(zombie.mayBreakNow(), "with no target it may break");
            var worm = helper.spawnWithNoFreeWill(BtcfMobs.MUSH_WORM.get(), new BlockPos(1, 1, 1));
            worm.hurt(worm.damageSources().generic(), 1000.0F);
            var clouds = helper.getLevel().getEntitiesOfClass(AreaEffectCloud.class, worm.getBoundingBox().inflate(3));
            helper.assertTrue(clouds.size() == 1, "one cloud, found " + clouds.size());
            clouds.forEach(Entity::discard);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmMeleeRate")
    public static void zombiesStrikeAgainSooner(GameTestHelper helper) {
        try {
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            var goal = new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(zombie, 1.0, false);
            var reset = goal.getClass().getDeclaredMethod("resetAttackCooldown");
            reset.setAccessible(true);
            var wait = goal.getClass().getDeclaredMethod("getTicksUntilNextAttack");
            wait.setAccessible(true);
            NightmareState.forceEnabled(false);
            reset.invoke(goal);
            helper.assertTrue((int) wait.invoke(goal) == 20, "vanilla rate without Nightmare, got " + wait.invoke(goal));
            on(false, false);
            reset.invoke(goal);
            helper.assertTrue((int) wait.invoke(goal) == 9, "9 ticks after the Wither, got " + wait.invoke(goal));
            zombie.discard();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGhastOverworld")
    public static void ghastsComeToTheOverworldOnABloodMoon(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 0, 1));
        BlockPos at = new BlockPos(base.getX(), 120, base.getZ());
        try {
            level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 2);
            on(false, false);
            helper.assertTrue(tries(helper, at) == 0, "none on an ordinary night");
            on(true, false);
            helper.assertTrue(tries(helper, at) > 0, "some on a Blood Moon");
            BlockPos low = new BlockPos(at.getX(), 40, at.getZ());
            helper.assertTrue(tries(helper, low) == 0, "none below height 63");
        } finally {
            level.setBlock(at.below(), Blocks.AIR.defaultBlockState(), 2);
            off();
        }
        helper.succeed();
    }

    private static int tries(GameTestHelper helper, BlockPos at) {
        int ok = 0;
        for (int i = 0; i < 200; i++) {
            if (SpawnPlacements.checkSpawnRules(EntityType.GHAST, helper.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL, at,
                    helper.getLevel().random)) {
                ok++;
            }
        }
        return ok;
    }
}
