package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.leave;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mea.MeaAnimals;
import io.github.neworangecatfish.btcf.mea.MeaEvents;
import io.github.neworangecatfish.btcf.mea.MeaEventsAccess;
import io.github.neworangecatfish.btcf.mea.MeaGoals;
import io.github.neworangecatfish.btcf.mea.MeaMobs;
import io.github.neworangecatfish.btcf.mea.MeaSenses;
import io.github.neworangecatfish.btcf.mea.MeaState;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.ShadowZombie;
import io.github.neworangecatfish.btcf.nightmare.HellEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One test for each M.E.A. rule (and the mob rules Nightmare Mode shares with it) in docs/features/nightmare.tsv that had
 * none. Every test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeaProofGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);

    private static void mea(int level) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(level);
        NightmareState.undergroundWitherEnabled = false; // the test world is below Y 32, where M.E.A. swaps 1 skeleton in 4 for a wither skeleton
    }

    private static void nightmare(NightmareStage stage, boolean bloodMoon) {
        NightmareState.forceEnabled(true);
        NightmareState.forceChallenges2(false, false);
        NightmareState.forceQol(false, false, false);
        NightmareState.force(stage, bloodMoon, false);
        NightmareState.witherSwapEnabled = false;
        NightmareState.skeletonVariantsEnabled = false;
        NightmareState.zombieVariantsEnabled = false;
    }

    private static void off() {
        MeaState.forceEnabled(null);
        MeaState.forceLevel(null);
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.undergroundWitherEnabled = true;
        NightmareState.forceChallenges2(null, null);
        NightmareState.forceQol(null, null, null);
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static void floor(GameTestHelper h, BlockPos from, BlockPos to) {
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            h.setBlock(p, Blocks.STONE);
        }
    }

    /** nm008: mobs look further than vanilla's 16 blocks, and some see through walls. */
    @GameTest(template = "arena", batch = "meapSight", timeoutTicks = 60)
    public static void mobsSeeFurtherAndSomeSeeThroughWalls(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        for (int z = 0; z < 9; z++) {
            for (int y = 1; y < 5; y++) {
                h.setBlock(new BlockPos(4, y, z), Blocks.STONE);
            }
        }
        try {
            nightmare(NightmareStage.PRE_HARDMODE, true);
            double blood = follow(h.spawnWithNoFreeWill(EntityType.SKELETON, POS));
            h.assertTrue(blood == 24.0, "a Blood Moon skeleton sees 24, " + blood);
            nightmare(NightmareStage.PRE_HARDMODE, false);
            double witch = follow(h.spawnWithNoFreeWill(EntityType.WITCH, POS));
            h.assertTrue(witch == 40.0, "a Nightmare witch sees 40, " + witch);
            off();
            mea(0);
            Zombie seer = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            double creeper = follow(h.spawnWithNoFreeWill(EntityType.CREEPER, POS));
            h.assertTrue(creeper == 32.0, "an M.E.A. creeper sees 32, " + creeper);
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 1, 1));
            var sight = net.minecraft.world.entity.ai.targeting.TargetingConditions.forCombat();
            seer.setYRot(-90.0F);
            seer.setYHeadRot(-90.0F);
            seer.getPersistentData().remove(MeaSenses.XRAY);
            h.assertTrue(!sight.test(seer, cow), "a wall hides the cow from an ordinary zombie");
            seer.getPersistentData().putBoolean(MeaSenses.XRAY, true);
            h.assertTrue(sight.test(seer, cow), "but not from one that senses through walls");
            int xray = 0;
            for (int i = 0; i < 100; i++) {
                Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 5));
                xray += z.getPersistentData().getBoolean(MeaSenses.XRAY) ? 1 : 0;
                z.discard();
            }
            h.assertTrue(xray > 5 && xray < 55, "about 1 zombie in 4 gets that sense, " + xray);
        } finally {
            off();
        }
        h.succeed();
    }

    private static double follow(Mob mob) {
        return mob.getAttributeValue(Attributes.FOLLOW_RANGE);
    }

    /** nm010: a mob holding a tool reaches further. */
    @GameTest(template = "empty", batch = "meapReach")
    public static void aMobWithAToolReachesFurther(GameTestHelper h) {
        try {
            mea(0);
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            var cow = h.spawnWithNoFreeWill(EntityType.COW, POS.east());
            z.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            double bare = new Reach(z).of(cow);
            z.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
            double armed = new Reach(z).of(cow);
            double side = z.getBbWidth() + cow.getBbWidth() + 2.0;
            h.assertTrue(armed >= side * side - 1e-6 && armed > bare, "2 blocks further with a tool: " + bare + " then " + armed);
        } finally {
            off();
        }
        h.succeed();
    }

    private static final class Reach extends MeleeAttackGoal {
        Reach(Zombie z) {
            super(z, 1.0, false);
        }

        double of(LivingEntity target) {
            return getAttackReachSqr(target);
        }
    }

    /** nm011: monsters give more experience as the world goes on, and the Infernal Enchanter asks less in Nightmare Mode. */
    @GameTest(template = "endgame_arena", batch = "meapXp")
    public static void experienceGrowsAndEnchantingGetsCheaper(GameTestHelper h) {
        try {
            nightmare(NightmareStage.PRE_HARDMODE, false);
            int early = xpOf(h);
            nightmare(NightmareStage.POST_DRAGON, false);
            int late = xpOf(h);
            h.assertTrue(early >= 5 && late >= 13 && late > early, "more experience later: " + early + " then " + late);
            BlockPos table = new BlockPos(6, 1, 6);
            h.setBlock(table, io.github.neworangecatfish.btcf.endgame.EndgameRegistry.infernalEnchanterBlock());
            ServerPlayer p = EndgameGameTests.newPlayer(h);
            var menu = new io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu(1, p.getInventory(),
                    net.minecraft.world.inventory.ContainerLevelAccess.create(h.getLevel(), h.absolutePos(table)));
            menu.table().setItem(0, io.github.neworangecatfish.btcf.endgame.enchant.ArcaneScrollItem.of(
                    io.github.neworangecatfish.btcf.endgame.EndgameRegistry.arcaneScroll(),
                    net.minecraft.world.item.enchantment.Enchantments.SHARPNESS));
            menu.table().setItem(1, new ItemStack(ForgeRegistries.ITEMS.getValue(
                    new net.minecraft.resources.ResourceLocation("btcf", "steel_sword"))));
            h.assertTrue(menu.costOf(0) == 6 && menu.costOf(2) == 10 && menu.costOf(4) == 20,
                    "6/8/10/15/20 instead of 6/12/18/24/30, got " + menu.costOf(0) + "," + menu.costOf(2) + "," + menu.costOf(4));
        } finally {
            off();
        }
        h.succeed();
    }

    private static int xpOf(GameTestHelper h) {
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        int xp = ((io.github.neworangecatfish.btcf.mixin.MobXpAccessor) z).btcf$getXpReward();
        z.discard();
        return xp;
    }

    /** nm019, nm020: during Hell a skeleton that stays a skeleton is a wither skeleton about 1 time in 3. */
    @GameTest(template = "empty", batch = "meapHellSkeletons")
    public static void hellSkeletonsAreSometimesWitherSkeletons(GameTestHelper h) {
        AABB area = new AABB(h.absolutePos(POS)).inflate(8.0, 4.0, 8.0);
        try {
            nightmare(NightmareStage.POST_WITHER, false);
            NightmareState.undergroundWitherEnabled = false;
            NightmareState.forceHell(true);
            for (int i = 0; i < 160; i++) {
                Skeleton s = EntityType.SKELETON.create(h.getLevel());
                s.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(POS)));
                h.getLevel().addFreshEntity(s);
            }
            int wither = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, area).size();
            int plain = h.getLevel().getEntitiesOfClass(Skeleton.class, area).size();
            h.assertTrue(plain > 0 && wither > 0 && wither < plain + 25, "some stay, some wither: " + plain + " and " + wither);
        } finally {
            NightmareState.forceHell(false);
            NightmareState.undergroundWitherEnabled = true;
            off();
            h.getLevel().getEntitiesOfClass(Mob.class, area).forEach(Entity::discard);
        }
        h.succeed();
    }

    /** nm050: later creepers start their fuse from farther off, through walls, and blow a bigger hole. */
    @GameTest(template = "arena", batch = "meapCreeperRange")
    public static void laterCreepersStartFromFartherAndBlowBigger(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        try {
            nightmare(NightmareStage.PRE_HARDMODE, false);
            Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 1));
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 1));
            c.setTarget(cow);
            h.assertTrue(!new SwellGoal(c).canUse(), "8 blocks is too far at the start");
            float early = NightmareMobs.blastRadius(c);
            nightmare(NightmareStage.POST_WITHER, false);
            h.assertTrue(new SwellGoal(c).canUse(), "but not after the Wither");
            float late = NightmareMobs.blastRadius(c);
            h.assertTrue(late > early, "a bigger blast: " + early + " then " + late);
        } finally {
            off();
        }
        h.succeed();
    }

    /** nm069: the Bloodwither leaves the Star of the Blood God behind. */
    @GameTest(template = "empty", batch = "meapBloodStar")
    public static void theBloodwitherDropsItsStar(GameTestHelper h) {
        var wither = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.BLOOD_WITHER.get(), POS);
        wither.die(h.getLevel().damageSources().generic());
        wither.discard();
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(4.0));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(NightmareItems.BLOOD_STAR.get())), "the star is on the ground: " + drops.size());
        drops.forEach(Entity::discard);
        h.succeed();
    }

    /** nm095: with Fast Villagers on, trades come back every quarter day; without it, once a day. */
    @GameTest(template = "empty", batch = "meapRestock", timeoutTicks = 100)
    public static void fastVillagersRestockFourTimesADay(GameTestHelper h) throws Exception {
        var field = BtcfConfig.class.getDeclaredField("NIGHTMARE_FAST_VILLAGERS");
        field.setAccessible(true);
        var fast = (ForgeConfigSpec.BooleanValue) field.get(null);
        h.setBlock(POS.below(), Blocks.STONE);
        var villager = h.spawn(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), POS);
        h.startSequence().thenIdle(3).thenExecute(() -> {
            var saved = new net.minecraft.nbt.CompoundTag();
            villager.addAdditionalSaveData(saved);
            h.assertTrue(saved.getLong("BtcfRestockDay") >= 0, "the villager watches the clock by itself");
            h.assertTrue(!villager.getOffers().isEmpty(), "the villager has a trade");
            // The times are handed over in one go: the world clock belongs to the whole run, and a test that moved it and
            // then waited failed once on CI.
            boolean was = fast.get();
            try {
                fast.set(true);
                villager.restockAt(1000L);
                villager.getOffers().get(0).increaseUses();
                villager.restockAt(7000L);
                int fastUses = villager.getOffers().get(0).getUses();
                h.assertTrue(fastUses == 0, "Fast Villagers restock within the same day, uses " + fastUses);
                fast.set(false);
                villager.restockAt(7100L);
                villager.getOffers().get(0).increaseUses();
                villager.restockAt(13000L);
                int slowUses = villager.getOffers().get(0).getUses();
                h.assertTrue(slowUses == 1, "without Fast Villagers the trade stays used the same day, uses " + slowUses);
                villager.restockAt(24000L);
                h.assertTrue(villager.getOffers().get(0).getUses() == 0, "the next day restocks");
            } finally {
                fast.set(was);
                villager.discard();
            }
        }).thenSucceed();
    }

    /**
     * nm101, nm108: a zombie and a zombified piglin with a target behind a wall dig through it, with a shovel through dirt in
     * about 85 ticks (hardness 0.5 times 2560, divided by 15).
     */
    @GameTest(template = "arena", batch = "meapDig", timeoutTicks = 160)
    public static void zombiesAndPiglinsDigThroughToTheirTarget(GameTestHelper h) {
        mea(0);
        List<Mob> diggers = new ArrayList<>();
        BlockPos[] walls = new BlockPos[2];
        for (int i = 0; i < 2; i++) {
            int z = 1 + i * 4;
            for (int x = 0; x < 5; x++) {
                for (int y = 0; y < 4; y++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        h.setBlock(new BlockPos(x, y, z + dz), Blocks.OBSIDIAN);
                    }
                }
            }
            h.setBlock(new BlockPos(1, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(1, 2, z), Blocks.AIR);
            h.setBlock(new BlockPos(2, 1, z), Blocks.DIRT);
            h.setBlock(new BlockPos(2, 2, z), Blocks.DIRT);
            h.setBlock(new BlockPos(3, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(3, 2, z), Blocks.AIR);
            walls[i] = new BlockPos(2, 2, z);
            Zombie digger = i == 0 ? h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, z)) : h.spawn(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(1, 1, z));
            digger.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
            digger.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            digger.setBaby(false);
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, z));
            cow.setInvulnerable(true);
            digger.setTarget(cow);
            digger.setYRot(-90.0F);
            digger.setYHeadRot(-90.0F);
            diggers.add(digger);
        }
        h.runAfterDelay(60, () -> {
            for (BlockPos wall : walls) {
                h.assertTrue(!h.getBlockState(wall).isAir(), "not yet through after 60 ticks");
            }
        });
        h.succeedWhen(() -> {
            for (BlockPos wall : walls) {
                boolean head = h.getBlockState(wall).isAir(), feet = h.getBlockState(wall.below()).isAir();
                h.assertTrue(head || feet, "still a wall at " + wall);
            }
            diggers.forEach(Entity::discard);
            off();
        });
    }

    /** nm102: an M.E.A. skeleton aims ahead of a walking target and its bow wears out. */
    @GameTest(template = "arena", batch = "meapAim", timeoutTicks = 60)
    public static void skeletonsLeadTheirTargetAndWearTheirBows(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        Skeleton sk = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 1, 2));
        try {
            mea(0);
            var cow = walking(h);
            sk.setTarget(cow);
            sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            Arrow arrow = new Arrow(h.getLevel(), sk);
            h.getLevel().addFreshEntity(arrow);
            double lead = arrow.getDeltaMovement().z / arrow.getDeltaMovement().x;
            h.assertTrue(lead > 0.12, "aimed ahead of the walking cow, " + lead);
            h.assertTrue(sk.getMainHandItem().getDamageValue() == 1, "a shot wears the bow");
            sk.getMainHandItem().setDamageValue(sk.getMainHandItem().getMaxDamage() - 1);
            Arrow last = new Arrow(h.getLevel(), sk);
            h.getLevel().addFreshEntity(last);
            arrow.discard();
            last.discard();
        } finally {
            off();
        }
        h.succeedWhen(() -> {
            h.assertTrue(sk.getMainHandItem().isEmpty(), "the worn out bow is gone");
            sk.discard();
        });
    }

    /** A cow 6 blocks east that moved half a block towards +z in the last tick. */
    private static LivingEntity walking(GameTestHelper h) {
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 1, 2));
        cow.xo = cow.getX();
        cow.yo = cow.getY();
        cow.zo = cow.getZ() - 0.4;
        return cow;
    }

    /** nm104: a witch throws its potion where the target will be. */
    @GameTest(template = "arena", batch = "meapPotion")
    public static void witchesLeadTheirPotions(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        try {
            mea(0);
            var witch = h.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(1, 1, 2));
            var cow = walking(h);
            witch.setTarget(cow);
            ThrownPotion potion = new ThrownPotion(h.getLevel(), witch);
            potion.setItem(new ItemStack(Items.SPLASH_POTION));
            h.getLevel().addFreshEntity(potion);
            double lead = potion.getDeltaMovement().z / potion.getDeltaMovement().x;
            h.assertTrue(lead > 0.2, "thrown ahead of the walking cow, " + lead);
            potion.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    /** nm102: with nobody to shoot, a skeleton walks to a torch and breaks it. */
    @GameTest(template = "arena", batch = "meapTorch", timeoutTicks = 1200)
    public static void skeletonsBreakTorches(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        // walls two high: an idle skeleton strolls, and once off the floor the torch is out of its search range
        for (BlockPos at : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(8, 2, 8))) {
            if (at.getX() == 0 || at.getX() == 8 || at.getZ() == 0 || at.getZ() == 8) {
                h.setBlock(at, Blocks.STONE);
            }
        }
        mea(0);
        BlockPos torch = new BlockPos(5, 1, 5);
        h.setBlock(torch, Blocks.TORCH);
        Skeleton sk = h.spawn(EntityType.SKELETON, new BlockPos(2, 1, 2));
        sk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(torch).isAir(), "the torch still stands " + h.getBlockState(torch) + " at " + h.relativePos(sk.blockPosition())
                    + " target " + sk.getTarget() + " goals " + sk.goalSelector.getRunningGoals().map(g -> g.getGoal().getClass().getSimpleName()).toList()
                    + " alive " + sk.isAlive() + " removed " + sk.isRemoved() + " noai " + sk.isNoAi()
                    + " torchgoal " + sk.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof MeaGoals.BreakTorch));
            sk.discard();
            off();
        });
    }

    /** nm102: a skeleton with 5 health or less runs from a player. */
    @GameTest(template = "arena", batch = "meapFlee", timeoutTicks = 200)
    public static void hurtSkeletonsRunAway(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        mea(0);
        ServerPlayer p = join(h, new BlockPos(2, 1, 4));
        Skeleton sk = h.spawn(EntityType.SKELETON, new BlockPos(4, 1, 4));
        sk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        var flee = new MeaGoals.FleeFromWeakness(sk, 1.3, MeaRules.SKELETON_FLEE_DISTANCE, MeaRules.SKELETON_FLEE_HEALTH);
        sk.setHealth(12.0F);
        h.assertTrue(!flee.canUse(), "a healthy skeleton stays");
        sk.setHealth(4.0F);
        double before = sk.distanceTo(p);
        h.succeedWhen(() -> {
            sk.setHealth(4.0F);
            h.assertTrue(sk.distanceTo(p) > before + 1.5, "it gets away, " + before + " then " + sk.distanceTo(p));
            sk.discard();
            leave(p);
            off();
        });
    }

    /** nm102, nm104: a skeleton or witch that has watched a close player for 10 ticks backs away. */
    @GameTest(template = "arena", batch = "meapKeep")
    public static void skeletonsAndWitchesKeepTheirDistance(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        ServerPlayer p = join(h, new BlockPos(2, 1, 4));
        try {
            mea(0);
            Skeleton sk = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(5, 1, 4));
            sk.setOnGround(true);
            var keep = new MeaGoals.KeepDistance(sk, 1.0, MeaRules.SKELETON_KEEP_DISTANCE, MeaRules.SKELETON_KEEP_HEALTH);
            sk.setTarget(p);
            int calls = 0;
            boolean backs = false;
            while (!backs && calls < 40) {
                sk.getSensing().tick();
                backs = keep.canUse();
                calls++;
            }
            h.assertTrue(backs && calls >= MeaRules.KEEP_SEEN_TICKS / 2, "backs off after 10 ticks of sight, calls " + calls);
            sk.discard();
            var witch = h.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(5, 1, 4));
            witch.setOnGround(true);
            var witchKeeps = new MeaGoals.KeepDistance(witch, 1.0, MeaRules.WITCH_KEEP_DISTANCE, MeaRules.WITCH_KEEP_HEALTH);
            witch.setTarget(p);
            boolean witchBacks = false;
            for (int i = 0; i < 40 && !witchBacks; i++) {
                witch.getSensing().tick();
                witchBacks = witchKeeps.canUse();
            }
            h.assertTrue(witchBacks, "and so does a witch");
            witch.discard();
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm103: the fuse is shorter, some creepers are charged after the first portal, and a wall does not stop them. */
    @GameTest(template = "arena", batch = "meapFuse")
    public static void meaCreepersFuseFasterAndThroughWalls(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        try {
            mea(0);
            Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 1, 1));
            MeaMobs.apply(c, 0);
            h.assertTrue(maxSwell(c) == 25 && !c.isPowered(), "fuse 25 at the start, " + maxSwell(c));
            int charged = 0;
            for (int i = 0; i < 80; i++) {
                Creeper later = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 1, 6));
                MeaMobs.apply(later, 1);
                charged += later.isPowered() ? 1 : 0;
                h.assertTrue(maxSwell(later) == 20, "fuse 20 after the portal, " + maxSwell(later));
                later.discard();
            }
            h.assertTrue(charged > 0 && charged < 30, "about 1 in 8 charged, " + charged);
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 1));
            cow.setPos(c.getX() + 3.7, c.getY(), c.getZ());
            c.setTarget(cow);
            double gap = c.distanceToSqr(cow);
            h.assertTrue(gap > 9.0 && gap < MeaRules.CREEPER_START_RANGE_SQ_BEHIND_WALL, "set up 3.7 blocks apart, " + gap);
            h.assertTrue(!new SwellGoal(c).canUse(), "in the open 3.7 blocks is too far");
            for (int y = 1; y < 4; y++) {
                for (int z = 0; z < 3; z++) {
                    h.setBlock(new BlockPos(3, y, z), Blocks.STONE);
                }
            }
            c.getSensing().tick();
            SwellGoal swell = new SwellGoal(c);
            h.assertTrue(swell.canUse(), "behind a wall it starts from there");
            swell.start();
            swell.tick();
            h.assertTrue(c.getSwellDir() == 1, "and keeps fusing without seeing the target");
        } finally {
            off();
        }
        h.succeed();
    }

    private static int maxSwell(Creeper c) {
        var tag = new net.minecraft.nbt.CompoundTag();
        c.addAdditionalSaveData(tag);
        return tag.getShort("Fuse");
    }

    /** nm103: the blast starts at the creeper's middle, and shears can set one off. */
    @GameTest(template = "empty", batch = "meapBlast", timeoutTicks = 100)
    public static void meaCreepersBlastFromTheMiddleAndShearsSetThemOff(GameTestHelper h) {
        var rules = h.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean grief = rules.get();
        List<Vec3> blasts = new ArrayList<>();
        AABB area = new AABB(h.absolutePos(POS)).inflate(3.0);
        Consumer<ExplosionEvent.Start> listen = e -> {
            if (area.contains(e.getExplosion().getPosition())) {
                blasts.add(e.getExplosion().getPosition());
            }
        };
        floor(h, new BlockPos(1, 0, 1), new BlockPos(5, 0, 5));
        MinecraftForge.EVENT_BUS.addListener(listen);
        rules.set(false, h.getLevel().getServer());
        mea(0);
        Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, POS);
        double feet = c.getY(), height = c.getBbHeight();
        c.setInvulnerable(true);
        c.ignite();
        c.setNoAi(false);
        h.runAfterDelay(40, () -> {
            try {
                h.assertTrue(blasts.size() == 1, "one blast, " + blasts.size());
                double at = blasts.get(0).y - feet;
                h.assertTrue(Math.abs(at - height * MeaRules.CREEPER_BLAST_HEIGHT) < 0.2, "from the middle, " + at);
                ServerPlayer p = join(h, POS.east());
                try {
                    ItemStack shears = new ItemStack(Items.SHEARS);
                    p.setItemInHand(InteractionHand.MAIN_HAND, shears);
                    boolean went = false;
                    for (int i = 0; i < 100 && !went; i++) {
                        Creeper sheared = h.spawnWithNoFreeWill(EntityType.CREEPER, POS);
                        MeaEvents.onShearCreeper(new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, sheared));
                        went = sheared.isRemoved();
                        sheared.discard();
                    }
                    h.assertTrue(went && blasts.size() == 2, "shears set a creeper off 1 time in 8");
                } finally {
                    leave(p);
                }
            } finally {
                MinecraftForge.EVENT_BUS.unregister(listen);
                rules.set(grief, h.getLevel().getServer());
                off();
            }
            h.succeed();
        });
    }

    /** nm110: a blaze fireball explodes where it lands, once the first Wither has been summoned. */
    @GameTest(template = "empty", batch = "meapBlaze")
    public static void blazeFireballsExplodeAfterTheWither(GameTestHelper h) {
        var rules = h.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean grief = rules.get();
        List<Vec3> blasts = new ArrayList<>();
        AABB area = new AABB(h.absolutePos(POS)).inflate(3.0);
        Consumer<ExplosionEvent.Start> listen = e -> {
            if (area.contains(e.getExplosion().getPosition())) {
                blasts.add(e.getExplosion().getPosition());
            }
        };
        MinecraftForge.EVENT_BUS.addListener(listen);
        try {
            rules.set(false, h.getLevel().getServer());
            var blaze = h.spawnWithNoFreeWill(EntityType.BLAZE, POS);
            for (int level : new int[] {1, 2}) {
                mea(level);
                SmallFireball ball = new SmallFireball(h.getLevel(), blaze, 1.0, 0.0, 0.0);
                ball.setPos(h.absoluteVec(Vec3.atCenterOf(POS)));
                MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent(ball,
                        new net.minecraft.world.phys.BlockHitResult(ball.position(), net.minecraft.core.Direction.UP, ball.blockPosition(), false)));
                h.assertTrue(blasts.size() == level - 1, "at M.E.A. level " + level + " the blasts are " + blasts.size());
            }
            blaze.discard();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(listen);
            rules.set(grief, h.getLevel().getServer());
            off();
        }
        h.succeed();
    }

    /** nm111 (all but the see-through look): arrows fly through a ghast, only fire charges and magic hurt it, later blasts are bigger. */
    @GameTest(template = "empty", batch = "meapGhast")
    public static void ghastsIgnoreArrowsAndSwords(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(1, 1, 1));
        try {
            mea(0);
            var ghast = h.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(4, 3, 4));
            var sources = h.getLevel().damageSources();
            float full = ghast.getHealth();
            ghast.hurt(sources.playerAttack(p), 4.0F);
            h.assertTrue(ghast.getHealth() == full, "a sword does nothing");
            Arrow arrow = new Arrow(h.getLevel(), p);
            var impact = new ProjectileImpactEvent(arrow, new EntityHitResult(ghast));
            h.assertTrue(MinecraftForge.EVENT_BUS.post(impact), "arrows fly through");
            ghast.hurt(sources.magic(), 2.0F);
            h.assertTrue(ghast.getHealth() < full, "magic hurts");
            int small = explosionPower(ghast);
            mea(2);
            var later = h.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(4, 3, 4));
            h.assertTrue(explosionPower(later) > small, "bigger fireball blasts later: " + small + " then " + explosionPower(later));
            ghast.discard();
            later.discard();
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    private static int explosionPower(net.minecraft.world.entity.monster.Ghast g) {
        return g.getExplosionPower();
    }

    /** nm112: a Wither dashes only when below half health, calls armed skeletons and hits harder. */
    @GameTest(template = "arena", batch = "meapWither", timeoutTicks = 100)
    public static void meaWithersDashSummonAndHitHard(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            mea(2);
            WitherBoss wither = EntityType.WITHER.create(h.getLevel());
            wither.setNoAi(true);
            wither.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(4, 1, 4))));
            h.getLevel().addFreshEntity(wither);
            h.assertTrue(wither.getAttributeValue(Attributes.ATTACK_DAMAGE) == MeaRules.WITHER_HIT_DAMAGE
                    && wither.getAttributeValue(Attributes.ATTACK_KNOCKBACK) == MeaRules.WITHER_HIT_KNOCKBACK, "hits for 10 and throws back");
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 1, 7));
            wither.setTarget(cow);
            wither.setInvulnerableTicks(0);
            var dash = new MeaGoals.WitherDash(wither);
            wither.setHealth(wither.getMaxHealth());
            h.assertTrue(!dashes(dash), "no dash at full health");
            wither.setHealth(wither.getMaxHealth() * 0.3F);
            int calls = 0;
            while (!dash.canUse() && calls < 1000) {
                calls++;
            }
            int longest = MeaRules.dashDelay(wither.getY(), 39);
            h.assertTrue(calls <= longest / 2 + 1, "dashes below half, asked every other tick: " + calls + " calls for " + longest + " ticks");
            h.assertTrue(MeaEventsAccess.summonSkeletonNear(wither), "a skeleton answers");
            var around = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class,
                    new AABB(wither.blockPosition()).inflate(8.0));
            h.assertTrue(around.stream().anyMatch(s -> !s.getMainHandItem().isEmpty() && s.getTarget() == cow
                    && s.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 4.0), "armed and after the same target");
            around.forEach(Entity::discard);
            wither.discard();
        } finally {
            off();
            restore.run();
        }
        h.succeed();
    }

    /** Whether the dash starts within a thousand asks. */
    private static boolean dashes(MeaGoals.WitherDash dash) {
        for (int i = 0; i < 1000; i++) {
            if (dash.canUse()) {
                return true;
            }
        }
        return false;
    }

    /** nm113: an enderman that cannot reach its target moves the target after a while. */
    @GameTest(template = "arena", batch = "meapEnderman")
    public static void endermenPullUnreachableTargets(GameTestHelper h) {
        floor(h, new BlockPos(0, 0, 0), new BlockPos(8, 0, 8));
        try {
            mea(0);
            var enderman = h.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(1, 1, 1));
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 5));
            enderman.setTarget(cow);
            Vec3 start = cow.position();
            for (int i = 0; i < 11; i++) {
                MeaEventsAccess.endermanMoveTarget(enderman);
            }
            h.assertTrue(cow.position().equals(start), "not before 120 ticks");
            boolean moved = false;
            for (int i = 0; i < 60 && !moved; i++) {
                MeaEventsAccess.endermanMoveTarget(enderman);
                moved = !cow.position().equals(start);
            }
            h.assertTrue(moved, "the cow is moved");
            enderman.discard();
            cow.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    /** nm117: a villager that was hit too often refuses to trade. */
    @GameTest(template = "empty", batch = "meapReputation")
    public static void aBeatenVillagerRefusesToTrade(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        try {
            mea(0);
            var villager = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), POS.east());
            var ask = new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, villager);
            MeaAnimals.onTrade(ask);
            h.assertTrue(!ask.isCanceled(), "a stranger may trade");
            for (int i = 0; i < 6; i++) {
                villager.invulnerableTime = 0;
                villager.hurt(h.getLevel().damageSources().playerAttack(p), 0.5F);
            }
            var again = new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, villager);
            MeaAnimals.onTrade(again);
            h.assertTrue(again.isCanceled(), "after 6 hits it refuses, reputation " + MeaAnimals.reputation(villager, p));
            villager.discard();
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm124: a shadow zombie that rose in an eclipse drops Ender Flesh and Darksun Fragments. */
    @GameTest(template = "empty", batch = "meapShadowDrops")
    public static void eclipsedShadowZombiesDropTheirSpoils(GameTestHelper h) {
        AABB area = new AABB(h.absolutePos(POS)).inflate(6.0);
        ServerPlayer p = join(h, new BlockPos(1, 1, 1));
        try {
            nightmare(NightmareStage.POST_DRAGON, false);
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            for (int i = 0; i < 60; i++) {
                ShadowZombie sz = h.spawnWithNoFreeWill(BtcfMobs.SHADOW_ZOMBIE.get(), POS);
                h.assertTrue(NightmareMobs.isEclipsed(sz), "it rose in the eclipse");
                sz.invulnerableTime = 0;
                sz.hurt(h.getLevel().damageSources().playerAttack(p), 1000.0F);
                sz.discard();
            }
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area);
            h.assertTrue(drops.stream().anyMatch(d -> d.getItem().is(NightmareItems.CHARRED_FLESH.get())), "Ender Flesh");
            h.assertTrue(drops.stream().anyMatch(d -> ForgeRegistries.ITEMS.getKey(d.getItem().getItem()).getPath().contains("darksun")),
                    "Darksun Fragments");
        } finally {
            off();
            leave(p);
            h.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard);
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area).forEach(Entity::discard);
        }
        h.succeed();
    }

    /** nm112: a Wither does not fly right up to its target, it stops further out than the game's Wither does. */
    @GameTest(template = "arena", batch = "meapWitherRange")
    public static void meaWithersFollowFromFarther(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            mea(2);
            WitherBoss wither = EntityType.WITHER.create(h.getLevel());
            wither.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 2, 1))));
            // no goals: an idle stroll would add its own movement; the pull toward the target is in aiStep and stays
            wither.setNoAi(true);
            h.getLevel().addFreshEntity(wither);
            var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 1));
            double near = Math.sqrt(MeaRules.WITHER_STOP_DISTANCE_SQ) - 0.5;
            h.assertTrue(near > 3.0, "farther out than vanilla's 3 blocks");
            cow.setPos(wither.getX() + near, wither.getY(), wither.getZ());
            wither.setAlternativeTarget(0, cow.getId());
            wither.setDeltaMovement(Vec3.ZERO);
            wither.aiStep();
            h.assertTrue(Math.abs(wither.getDeltaMovement().x) < 1e-4, "close enough, it does not come nearer, " + wither.getDeltaMovement().x);
            cow.setPos(wither.getX() + near + 8.0, wither.getY(), wither.getZ());
            wither.setAlternativeTarget(0, cow.getId()); // the step above cleared it: this Wither has no attack target of its own
            wither.setDeltaMovement(Vec3.ZERO);
            wither.aiStep();
            h.assertTrue(wither.getDeltaMovement().x > 0.01, "farther off, it follows, " + wither.getDeltaMovement().x);
            wither.discard();
            cow.discard();
        } finally {
            off();
            restore.run();
        }
        h.succeed();
    }

    /** nm102: about 1 new M.E.A. skeleton in 8 carries a club or a stone axe, and a bow has only a few shots. */
    @GameTest(template = "empty", batch = "meapGear")
    public static void meaSkeletonsCarryClubsOrWornBows(GameTestHelper h) {
        try {
            mea(0);
            int melee = 0, bows = 0;
            for (int i = 0; i < 120; i++) {
                Skeleton sk = EntityType.SKELETON.create(h.getLevel());
                sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                MeaMobs.apply(sk, 0);
                ItemStack held = sk.getMainHandItem();
                if (held.is(Items.BOW)) {
                    bows++;
                    int left = held.getMaxDamage() - held.getDamageValue();
                    h.assertTrue(left >= 2 && left < 2 + MeaRules.bowUsesBound(0), "2 to 6 shots left, " + left);
                } else {
                    melee++;
                }
            }
            h.assertTrue(melee > 3 && melee < 35 && bows > 80, "melee " + melee + ", bows " + bows);
        } finally {
            off();
        }
        h.succeed();
    }

    /** nm109: a magma cube in lava heals. */
    @GameTest(template = "empty", batch = "meapMagma", timeoutTicks = 60)
    public static void magmaCubesRegenerateInLava(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(POS.offset(-1, -1, -1), POS.offset(1, 1, 1))) {
            h.setBlock(p, p.getY() < POS.getY() || p.getX() != POS.getX() || p.getZ() != POS.getZ() ? Blocks.STONE : Blocks.LAVA);
        }
        mea(0);
        var cube = h.spawnWithNoFreeWill(EntityType.MAGMA_CUBE, POS);
        h.succeedWhen(() -> {
            MeaEventsAccess.tick(cube);
            h.assertTrue(cube.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "not healing yet");
            cube.discard();
            off();
        });
    }

    /** nm114: standing by the dragon fills gloom, as standing by an Enderman does. */
    @GameTest(template = "empty", batch = "meapDragonGloom")
    public static void standingByTheDragonIsGloom(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        try {
            h.assertTrue(!MeaSenses.nearEnd(p), "no gloom alone");
            var dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
            dragon.setNoAi(true);
            dragon.moveTo(p.getX() + 5.0, p.getY(), p.getZ());
            h.getLevel().addFreshEntity(dragon);
            h.assertTrue(MeaSenses.nearEnd(p), "the dragon 5 blocks off");
            dragon.discard();
        } finally {
            leave(p);
        }
        h.succeed();
    }
}
