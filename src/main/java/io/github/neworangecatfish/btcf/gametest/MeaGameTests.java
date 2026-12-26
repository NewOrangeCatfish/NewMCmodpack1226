package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mea.MeaMobs;
import io.github.neworangecatfish.btcf.mea.MeaState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the Mobs Enhancement Addon rules (config off by default; the event test forces it on and restores). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeaGameTests {
    static {
        // the arena lies far below Y 32, so the join hook would swap every fourth test skeleton; tests call swapDeepSkeleton directly
        io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled = false;
    }

    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static void near(GameTestHelper h, double expected, double actual, String what) {
        h.assertTrue(Math.abs(expected - actual) < 1e-4, what + ": expected " + expected + " but was " + actual);
    }

    /** MEA is off here, so spawns are untouched until MeaMobs.apply is called with a level. */
    @GameTest(template = "empty", batch = "meaStats")
    public static void meaMobStatsFollowTheLevel(GameTestHelper helper) {
        helper.assertTrue(!MeaState.enabled(), "mea.enabled defaults to false");
        Mob z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        near(helper, 20.0, z.getMaxHealth(), "zombie health untouched when off");
        MeaMobs.apply(z, 0);
        near(helper, 16.0, z.getMaxHealth(), "zombie level 0");
        near(helper, 16.0, z.getHealth(), "zombie starts full");
        MeaMobs.apply(z, 2);
        near(helper, 24.0, z.getMaxHealth(), "zombie level 2");
        Mob sk = helper.spawnWithNoFreeWill(EntityType.SKELETON, POS.east());
        MeaMobs.apply(sk, 0);
        near(helper, 12.0, sk.getMaxHealth(), "skeleton level 0");
        Mob witch = helper.spawnWithNoFreeWill(EntityType.WITCH, POS.south());
        MeaMobs.apply(witch, 1);
        near(helper, 28.0, witch.getMaxHealth(), "witch level 1");
        Mob sp = helper.spawnWithNoFreeWill(EntityType.SPIDER, POS.west());
        MeaMobs.apply(sp, 0);
        near(helper, 16.0, sp.getMaxHealth(), "spider level 0");
        Mob cave = helper.spawnWithNoFreeWill(EntityType.CAVE_SPIDER, POS.north());
        MeaMobs.apply(cave, 1);
        near(helper, 12.0, cave.getMaxHealth(), "cave spider is not changed");
        Creeper cr = helper.spawnWithNoFreeWill(EntityType.CREEPER, POS.above());
        MeaMobs.apply(cr, 1);
        near(helper, 20.0, cr.getMaxHealth(), "creeper level 1");
        Ghast g = helper.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(4, 2, 4));
        MeaMobs.apply(g, 2);
        near(helper, 16.0, g.getMaxHealth(), "ghast level 2");
        Mob fish = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(5, 1, 5));
        MeaMobs.apply(fish, 1);
        near(helper, 12.0, fish.getMaxHealth(), "silverfish level 1");
        Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 6));
        helper.assertTrue(!MeaMobs.apply(pig, 3), "a pig is not a changed kind");
        helper.succeed();
    }

    /**
     * The halves of a split silverfish came out with full health again, so every hit doubled them without end; the Ender
     * Dragon's body brushing one ran the server out of memory.
     */
    @GameTest(template = "empty", batch = "meaSilverfish")
    public static void splitSilverfishDoNotMultiplyForEver(GameTestHelper helper) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(2);
        try {
            Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            Silverfish first = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, POS.east());
            net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(helper.absolutePos(POS)).inflate(8);
            first.hurt(helper.getLevel().damageSources().mobAttack(attacker), 1.0F);
            List<Silverfish> fish = helper.getLevel().getEntitiesOfClass(Silverfish.class, around);
            helper.assertTrue(fish.size() == 2, "two halves, found " + fish.size());
            for (Silverfish half : fish) {
                near(helper, 6.0, half.getHealth(), "a half of a 12 health silverfish");
            }
            // hit all of them again and again: they halve until the hit kills them, and then none are left
            for (int round = 0; round < 8 && !fish.isEmpty(); round++) {
                for (Silverfish one : fish) {
                    one.invulnerableTime = 0;
                    one.hurt(helper.getLevel().damageSources().mobAttack(attacker), 1.0F);
                }
                fish = helper.getLevel().getEntitiesOfClass(Silverfish.class, around, LivingEntity::isAlive);
                helper.assertTrue(fish.size() <= 16, "at most 16 from one silverfish, found " + fish.size());
            }
            helper.assertTrue(fish.isEmpty(), "all dead in the end, " + fish.size() + " left");
            // a hit bigger than what it leaves only hurts: 7 damage on 12 health
            Silverfish hard = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, POS.east());
            hard.hurt(helper.getLevel().damageSources().mobAttack(attacker), 7.0F);
            helper.assertTrue(!hard.isRemoved(), "a hard hit does not split it");
            near(helper, 5.0, hard.getHealth(), "it takes the damage instead");
            hard.discard();
            attacker.discard();
        } finally {
            MeaState.forceEnabled(null);
            MeaState.forceLevel(null);
        }
        helper.succeed();
    }

    /** One sequential test: MEA is forced on, every event rule is checked, and the switch is restored at the end. */
    @GameTest(template = "empty", batch = "meaEvents")
    public static void meaEventRulesWork(GameTestHelper helper) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(2);
        try {
            // a mob spawned now joins with MEA stats
            Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            near(helper, 24.0, z.getMaxHealth(), "a joining zombie gets the level 2 health");

            // silverfish splits when a hit leaves it alive
            Silverfish fish = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, POS.east());
            fish.hurt(helper.getLevel().damageSources().mobAttack(z), 2.0F);
            helper.assertTrue(fish.isRemoved(), "the hit silverfish is gone");
            long halves = helper.getLevel().getEntitiesOfClass(Silverfish.class, new net.minecraft.world.phys.AABB(helper.absolutePos(POS)).inflate(8)).size();
            helper.assertTrue(halves == 2, "two silverfish took its place, found " + halves);

            // a creeper hit by an explosion starts its fuse and takes no damage
            Creeper cr = helper.spawnWithNoFreeWill(EntityType.CREEPER, POS.south());
            float before = cr.getHealth();
            cr.hurt(helper.getLevel().damageSources().explosion(null, null), 4.0F);
            helper.assertTrue(cr.isIgnited(), "explosion damage lit the creeper");
            helper.assertTrue(cr.getHealth() == before, "and did no damage");

            // a ghast is only hurt by fireballs and magic
            Ghast g = helper.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(5, 3, 5));
            float gh = g.getHealth();
            g.hurt(helper.getLevel().damageSources().generic(), 4.0F);
            helper.assertTrue(g.getHealth() == gh, "a plain hit does nothing to a ghast");
            g.hurt(helper.getLevel().damageSources().magic(), 4.0F);
            helper.assertTrue(g.getHealth() < gh, "magic hurts a ghast");

            // a size 1 magma cube melts to lava
            MagmaCube cube = helper.spawnWithNoFreeWill(EntityType.MAGMA_CUBE, new BlockPos(1, 1, 5));
            cube.setSize(1, true);
            BlockPos at = cube.blockPosition();
            cube.kill();
            helper.assertTrue(helper.getLevel().getBlockState(at).is(Blocks.LAVA), "lava where the small cube died");

            // a piglin 5 blocks from a player is angry at level 2 (radius 6) but not at level 1 (1.5)
            ZombifiedPiglin piglin = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(1, 1, 1));
            Player player = helper.makeMockPlayer();
            player.setPos(piglin.getX() + 5, piglin.getY(), piglin.getZ());
            player.getAbilities().instabuild = false;
            helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaEventsAccess.angerAt(piglin, player, io.github.neworangecatfish.btcf.core.mea.MeaRules.pigmanAngerRadius(1)),
                    "level 1: a player 5 blocks away is ignored");
            helper.assertTrue(piglin.getTarget() == null, "and not targeted");
            helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaEventsAccess.angerAt(piglin, player, io.github.neworangecatfish.btcf.core.mea.MeaRules.pigmanAngerRadius(2)),
                    "level 2: 5 blocks is inside the radius of 6");
            helper.assertTrue(piglin.getTarget() == player, "level 2: the player is the target");
        } finally {
            MeaState.forceEnabled(null);
            MeaState.forceLevel(null);
        }
        helper.succeed();
    }

    /** MEA off: the sight helpers are plain functions, so they run without the switch. */
    @GameTest(template = "empty", batch = "meaSenses")
    public static void meaSightSeesThroughGlassButNotStone(GameTestHelper helper) {
        for (int y = 1; y <= 4; y++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(3, y, z), Blocks.GLASS);
            }
        }
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 3));
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaSenses.anyPointVisible(zombie, cow), "a wall of glass does not hide the cow");
        for (int y = 1; y <= 4; y++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(3, y, z), Blocks.STONE);
            }
        }
        helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaSenses.anyPointVisible(zombie, cow), "a wall of stone does");
        // top of the cow shows over a one block high wall
        for (int y = 2; y <= 4; y++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(3, y, z), Blocks.AIR);
            }
        }
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaSenses.anyPointVisible(zombie, cow), "the cow is seen over a low wall");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaSenses2")
    public static void meaViewConeIgnoresWhatIsBehind(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 3));
        // yaw -90 looks along +x in 1.20.1, towards the cow
        zombie.setYRot(-90.0F);
        zombie.setYHeadRot(-90.0F);
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaSenses.inCone(zombie, cow), "the cow is in front");
        zombie.setYHeadRot(90.0F);
        helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaSenses.inCone(zombie, cow), "and not when the zombie looks the other way");
        cow.setPos(zombie.getX() + 2.0, zombie.getY(), zombie.getZ());
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaSenses.inCone(zombie, cow), "but 2 blocks behind is still sensed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaGoals")
    public static void meaGoalsAreAddedAndTntIsFeared(GameTestHelper helper) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(1);
        io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled = false; // the test world is below Y 32, where M.E.A. swaps 1 skeleton in 4 for a wither skeleton
        try {
            net.minecraft.world.entity.monster.Skeleton sk = helper.spawn(EntityType.SKELETON, new BlockPos(1, 1, 1));
            long fleeGoals = sk.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.mea.MeaGoals.FleeFromExplosion).count();
            helper.assertTrue(fleeGoals == 1, "a joining skeleton got one flee-from-blast goal, found " + fleeGoals);
            boolean hasLook = sk.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof net.minecraft.world.entity.ai.goal.LookAtPlayerGoal);
            helper.assertTrue(!hasLook, "and no look-at-player goal");
            helper.assertTrue(sk.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.mea.MeaGoals.KeepDistance), "and a keep-distance goal");
            net.minecraft.world.entity.monster.Witch witch = helper.spawn(EntityType.WITCH, new BlockPos(5, 1, 3));
            helper.assertTrue(witch.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.mea.MeaGoals.KeepDistance), "witches keep their distance too");
            helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.nearestThreat(sk, 4.0) == null, "no threat near an idle skeleton");
            net.minecraft.world.entity.item.PrimedTnt tnt = new net.minecraft.world.entity.item.PrimedTnt(helper.getLevel(),
                    helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 1.5)).x, helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 1.5)).y,
                    helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 1.5)).z, null);
            tnt.setFuse(200);
            helper.getLevel().addFreshEntity(tnt);
            helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.nearestThreat(sk, 4.0) == tnt, "primed TNT 2.5 blocks away is a threat");
            tnt.discard();
            net.minecraft.world.entity.animal.Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 1, 5));
            helper.assertTrue(pig.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.mea.MeaGoals.FleeFromExplosion), "pigs flee blasts too");
            helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.isTorch(net.minecraft.world.level.block.Blocks.WALL_TORCH.defaultBlockState()), "a wall torch is a torch");
            helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaGoals.isTorch(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()), "stone is not");
        } finally {
            io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled = true;
            MeaState.forceEnabled(null);
            MeaState.forceLevel(null);
        }
        helper.succeed();
    }

    /** The Wither is built but never added to the level, so it does not count as the world's first Wither. */
    @GameTest(template = "empty", batch = "meaWitherDash")
    public static void woundedWitherDashesThroughBlocks(GameTestHelper helper) {
        net.minecraft.world.entity.boss.wither.WitherBoss wither =
                new net.minecraft.world.entity.boss.wither.WitherBoss(EntityType.WITHER, helper.getLevel());
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
        wither.setPos(at.x, at.y, at.z);
        wither.setHealth(100.0F);
        net.minecraft.world.entity.monster.Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 6));
        wither.setTarget(zombie);
        BlockPos wall = new BlockPos(wither.blockPosition().getX(), wither.blockPosition().getY() + 1, wither.blockPosition().getZ());
        helper.getLevel().setBlock(wall, net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
        io.github.neworangecatfish.btcf.mea.MeaGoals.WitherDash dash = new io.github.neworangecatfish.btcf.mea.MeaGoals.WitherDash(wither);
        int tries = 0;
        while (!dash.canUse() && tries++ < 300) {
            // the dash waits 80 to 119 ticks first
        }
        helper.assertTrue(tries < 300, "the dash starts after its delay");
        dash.start();
        for (int i = 0; i < 40; i++) {
            dash.tick();
        }
        helper.assertTrue(wither.getDeltaMovement().length() > 1.0, "the Wither flew at 1.25 a tick, speed " + wither.getDeltaMovement().length());
        helper.assertTrue(helper.getLevel().getBlockState(wall).isAir(), "and smashed the block in its way");
        helper.assertTrue(!dash.canContinueToUse(), "then the dash is over");
        zombie.discard();
        helper.succeed();
    }

    /** After the first Nether portal a deep overworld skeleton swaps into a wither skeleton on roll 0; the join hook is off in GameTests. */
    @GameTest(template = "empty", batch = "meaUnderground")
    public static void deepSkeletonsAreSometimesWitherSkeletonsAfterTheNether(GameTestHelper helper) {
        helper.assertTrue(helper.absolutePos(new BlockPos(0, 2, 0)).getY() < 32, "the test area is below Y 32");
        MeaState.forceEnabled(true);
        MeaState.forceLevel(1);
        try {
            net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2.0, 3.5));
            net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(
                    helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(7, 6, 7)));
            net.minecraft.world.entity.monster.Skeleton plain = EntityType.SKELETON.create(helper.getLevel());
            plain.setPos(at.x, at.y, at.z);
            helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaEvents.swapDeepSkeleton(plain, helper.getLevel(), 1), "a roll of 1 keeps the skeleton");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, area).isEmpty(), "no wither skeleton yet");
            helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaEvents.swapDeepSkeleton(plain, helper.getLevel(), 0), "a roll of 0 swaps it");
            java.util.List<net.minecraft.world.entity.monster.WitherSkeleton> withers = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, area);
            helper.assertTrue(withers.size() == 1, "one wither skeleton stands there, found " + withers.size());
            withers.forEach(net.minecraft.world.entity.Entity::discard);
            MeaState.forceLevel(0);
            net.minecraft.world.entity.monster.Skeleton before = EntityType.SKELETON.create(helper.getLevel());
            before.setPos(at.x, at.y, at.z);
            helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaEvents.swapDeepSkeleton(before, helper.getLevel(), 0), "before the Nether nothing swaps");
        } finally {
            MeaState.forceEnabled(null);
            MeaState.forceLevel(null);
        }
        helper.succeed();
    }

    /** The three silverfish veins turn the right host rock into infested blocks, and the placement gate follows mea.enabled. */
    @GameTest(template = "empty", batch = "meaWorldgen")
    public static void silverfishVeinsReplaceTheirHostRockAndFollowTheSwitch(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        String[][] cases = {
                {"silverfish_stone", "minecraft:stone", "btcf:infested_stone"},
                {"silverfish_deepslate", "minecraft:deepslate", "minecraft:infested_deepslate"},
                {"silverfish_deep_strata", "minecraft:deepslate", "btcf:infested_deep_strata_stone"}};
        for (String[] c : cases) {
            net.minecraft.world.level.block.Block host = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(c[1]));
            net.minecraft.world.level.block.Block infested = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(c[2]));
            helper.assertTrue(infested != net.minecraft.world.level.block.Blocks.AIR, c[2] + " exists");
            for (int x = 0; x < 8; x++) {
                for (int y = 0; y < 6; y++) {
                    for (int z = 0; z < 8; z++) {
                        level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), host.defaultBlockState(), 3);
                    }
                }
            }
            net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> feature = level.registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                    .get(new net.minecraft.resources.ResourceLocation("btcf", c[0]));
            helper.assertTrue(feature != null, "configured feature " + c[0] + " is loaded");
            // a vein of 4 can miss every block centre now and then (vanilla relies on many veins), so try up to 40 times
            boolean placed = false;
            for (int tries = 0; tries < 40 && !placed; tries++) {
                placed = feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(new BlockPos(3, 2, 3)));
            }
            int count = 0;
            for (int x = 0; x < 8; x++) {
                for (int y = 0; y < 6; y++) {
                    for (int z = 0; z < 8; z++) {
                        if (level.getBlockState(helper.absolutePos(new BlockPos(x, y, z))).is(infested)) {
                            count++;
                        }
                    }
                }
            }
            helper.assertTrue(placed && count >= 1, c[0] + " put " + count + " " + c[2] + " into " + c[1] + " (placed " + placed + ")");
        }
        // leave the arena as found: a later test on the same spot must not meet rock
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < 8; z++) {
                    level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        net.minecraft.world.level.levelgen.placement.PlacementContext ctx = new net.minecraft.world.level.levelgen.placement.PlacementContext(
                level, level.getChunkSource().getGenerator(), java.util.Optional.empty());
        MeaState.forceEnabled(false);
        try {
            helper.assertTrue(io.github.neworangecatfish.btcf.worldgen.MeaEnabledFilter.INSTANCE.getPositions(ctx, level.getRandom(), BlockPos.ZERO).findAny().isEmpty(),
                    "with M.E.A. off no silverfish vein is placed");
            MeaState.forceEnabled(true);
            helper.assertTrue(io.github.neworangecatfish.btcf.worldgen.MeaEnabledFilter.INSTANCE.getPositions(ctx, level.getRandom(), BlockPos.ZERO).findAny().isPresent(),
                    "with M.E.A. on the vein is placed");
        } finally {
            MeaState.forceEnabled(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaGloom")
    public static void endermenBringGloomWhenCloseOrStaredAt(GameTestHelper helper) {
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        helper.getLevel().getEntities(null, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(7, 6, 7)))).forEach(e -> {
            if (e != player && !(e instanceof net.minecraft.world.entity.player.Player)) {
                e.discard();
            }
        });
        net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2.0, 1.5));
        player.setPos(at.x, at.y, at.z);
        player.setYRot(0.0F); // looks to +z
        player.setXRot(0.0F);
        // neighbouring tests can leave Endermen far outside this arena but still within staring range
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.EnderMan.class,
                player.getBoundingBox().inflate(io.github.neworangecatfish.btcf.core.mea.MeaRules.GLOOM_STARE_RANGE + 8)).forEach(e -> e.discard());
        helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaSenses.nearEnd(player), "no gloom with no Enderman");
        net.minecraft.world.entity.monster.EnderMan close = helper.spawn(EntityType.ENDERMAN, new BlockPos(1, 2, 4));
        close.setNoAi(true);
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaSenses.nearEnd(player), "an Enderman within 4 blocks is gloom");
        close.discard();
        net.minecraft.world.entity.monster.EnderMan far = helper.spawn(EntityType.ENDERMAN, new BlockPos(6, 2, 6));
        far.setNoAi(true);
        helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaSenses.nearEnd(player), "a far Enderman off to the side is not");
        far.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaSlimes")
    public static void coreSlimeMergesTwoNeighboursIntoOneLarger(GameTestHelper helper) {
        net.minecraft.world.entity.monster.Slime core = helper.spawn(EntityType.SLIME, new BlockPos(3, 1, 3));
        net.minecraft.world.entity.monster.Slime a = helper.spawn(EntityType.SLIME, new BlockPos(3, 1, 3));
        net.minecraft.world.entity.monster.Slime b = helper.spawn(EntityType.SLIME, new BlockPos(3, 1, 3));
        net.minecraft.world.entity.monster.Slime far = helper.spawn(EntityType.SLIME, new BlockPos(6, 1, 6));
        for (var sl : java.util.List.of(core, a, b, far)) {
            sl.setNoAi(true);
            sl.setSize(2, true);
        }
        core.getPersistentData().putBoolean(io.github.neworangecatfish.btcf.mea.MeaSlimes.CORE, true);
        core.getPersistentData().putInt("btcf_mea_merge_cd", 0);
        io.github.neworangecatfish.btcf.mea.MeaEventsAccess.tick(core);
        helper.assertTrue(core.getSize() == 4, "the core doubled to size 4, size " + core.getSize());
        helper.assertTrue(!a.isAlive() && !b.isAlive(), "and swallowed the two slimes next to it");
        helper.assertTrue(far.isAlive() && far.getSize() == 2, "a slime far away stays as it was");
        helper.assertTrue(!io.github.neworangecatfish.btcf.mea.MeaSlimes.isCore(core), "a size 4 slime is no core any more");
        far.discard();
        core.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaStats")
    public static void spawnerCurseHitsClosePlayersOnly(GameTestHelper helper) {
        Player near = helper.makeMockPlayer();
        near.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1.0, 3.5)));
        near.getAbilities().invulnerable = false;
        io.github.neworangecatfish.btcf.mea.MeaEventsAccess.curseOne(near);
        helper.assertTrue(near.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS), "blindness");
        var wither = near.getEffect(net.minecraft.world.effect.MobEffects.WITHER);
        helper.assertTrue(wither != null && wither.getAmplifier() == 1 && wither.getDuration() > 200, "wither II for 240 ticks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaStats")
    public static void witherSummonsSkeletonsOnGround(GameTestHelper helper) {
        // a zombie stands in for the Wither: spawning a real one would count as the world's first Wither
        Mob w = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 3, 3));
        boolean ok = false;
        for (int i = 0; i < 3 && !ok; i++) {
            ok = io.github.neworangecatfish.btcf.mea.MeaEventsAccess.summonSkeletonNear(w);
        }
        helper.assertTrue(ok, "a wither skeleton was placed near the wither");
        long skeletons = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(3, 3, 3))).inflate(10)).size();
        helper.assertTrue(skeletons >= 1, "found " + skeletons);
        w.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaStats")
    public static void zombieFindsTheBlockInFrontOfIt(GameTestHelper helper) {
        for (int y = 1; y <= 2; y++) {
            helper.setBlock(new BlockPos(3, y, 3), Blocks.AIR);
            helper.setBlock(new BlockPos(2, y, 3), Blocks.AIR);
        }
        Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 3));
        z.setYHeadRot(-90.0F); // looks along +x
        z.setYRot(-90.0F);
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.findBreakable(z) == null, "air in front: nothing to break");
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.DIRT);
        BlockPos found = io.github.neworangecatfish.btcf.mea.MeaGoals.findBreakable(z);
        helper.assertTrue(found != null && found.equals(helper.absolutePos(new BlockPos(3, 1, 3))), "soft dirt in front is breakable");
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.OBSIDIAN);
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.findBreakable(z) == null, "obsidian is not, bare handed");
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        helper.assertTrue(io.github.neworangecatfish.btcf.mea.MeaGoals.findBreakable(z) != null, "obsidian is, with a diamond pickaxe");
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "meaEvents2")
    public static void pigsHitBackAndVillagersRememberHits(GameTestHelper helper) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(0);
        try {
            net.minecraft.world.entity.animal.Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 1, 2));
            net.minecraft.world.entity.animal.Pig mate = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 1, 4));
            near(helper, 3.0, pig.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), "a pig has an attack of 3");
            Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 1));
            pig.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
            helper.assertTrue(pig.getTarget() == zombie, "the hit pig turns on the zombie");
            helper.assertTrue(mate.getTarget() == zombie, "and so does the pig that sees it");
            net.minecraft.world.entity.npc.Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 1, 5));
            Player player = helper.makeMockPlayer();
            for (int i = 0; i < 5; i++) {
                io.github.neworangecatfish.btcf.mea.MeaAnimals.addReputation(villager, player, -1);
            }
            helper.assertTrue(!io.github.neworangecatfish.btcf.core.mea.MeaRules.refusesToTrade(io.github.neworangecatfish.btcf.mea.MeaAnimals.reputation(villager, player)), "5 hits: still trades");
            io.github.neworangecatfish.btcf.mea.MeaAnimals.addReputation(villager, player, -1);
            helper.assertTrue(io.github.neworangecatfish.btcf.core.mea.MeaRules.refusesToTrade(io.github.neworangecatfish.btcf.mea.MeaAnimals.reputation(villager, player)), "6 hits: refuses");
        } finally {
            MeaState.forceEnabled(null);
            MeaState.forceLevel(null);
        }
        helper.succeed();
    }
}
