package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mea.MeaAnimals;
import io.github.neworangecatfish.btcf.mea.MeaEventsAccess;
import io.github.neworangecatfish.btcf.mea.MeaGoals;
import io.github.neworangecatfish.btcf.mea.MeaMobs;
import io.github.neworangecatfish.btcf.mea.MeaSenses;
import io.github.neworangecatfish.btcf.mea.MeaSlimes;
import io.github.neworangecatfish.btcf.mea.MeaState;
import io.github.neworangecatfish.btcf.mea.PlayerMotion;
import io.github.neworangecatfish.btcf.mixin.AbstractSkeletonAccessor;
import io.github.neworangecatfish.btcf.mixin.MobXpAccessor;
import io.github.neworangecatfish.btcf.mixin.RangedAttackGoalAccessor;
import io.github.neworangecatfish.btcf.mixin.RangedBowAttackGoalAccessor;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Behaviours the line by line comparison with the M.E.A. source found missing or wrong (2027-01-02). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeaFullCheckGameTests {
    private static <T extends Entity> List<T> around(GameTestHelper h, Class<T> type, BlockPos at) {
        return h.getLevel().getEntitiesOfClass(type, new AABB(h.absolutePos(at)).inflate(6));
    }

    private static <T extends Entity> T make(GameTestHelper h, EntityType<T> type, BlockPos at) {
        T e = type.create(h.getLevel());
        BlockPos abs = h.absolutePos(at);
        e.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0.0F, 0.0F);
        return e;
    }

    @GameTest(template = "empty", batch = "meaFullShots")
    public static void skeletonsAndWitchesShootAsTheSourceDoes(GameTestHelper h) {
        h.assertTrue(!NightmareState.enabled(), "Nightmare is off in this batch");
        MeaState.forceEnabled(true);
        MeaState.forceLevel(0);
        try {
            Player player = h.makeMockPlayer();
            BlockPos at = new BlockPos(1, 2, 1);
            BlockPos far = new BlockPos(6, 2, 6);
            player.moveTo(h.absolutePos(far).getX() + 0.5, h.absolutePos(far).getY(), h.absolutePos(far).getZ() + 0.5);

            Skeleton sk = make(h, EntityType.SKELETON, at);
            sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            var bow = (RangedBowAttackGoalAccessor) ((AbstractSkeletonAccessor) sk).btcf$getBowGoal();
            h.assertTrue(bow.btcf$getAttackRadiusSqr() == 400.0F && bow.btcf$getAttackIntervalMin() == 40,
                    "a shot every 60 ticks from 20 blocks: " + bow.btcf$getAttackRadiusSqr() + " " + bow.btcf$getAttackIntervalMin());
            sk.setTarget(player);
            sk.setHealth(5.0F);
            sk.performRangedAttack(player, 1.0F);
            h.assertTrue(around(h, AbstractArrow.class, at).isEmpty(), "a skeleton under 6 health holds its arrow");
            sk.setHealth(6.0F);
            sk.performRangedAttack(player, 1.0F);
            h.assertTrue(!around(h, AbstractArrow.class, at).isEmpty(), "at 6 health it shoots");
            around(h, AbstractArrow.class, at).forEach(Entity::discard);

            Witch witch = make(h, EntityType.WITCH, at);
            MeaMobs.behaviours(witch);
            var throwing = witch.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof RangedAttackGoal).findFirst();
            h.assertTrue(throwing.isPresent() && ((RangedAttackGoalAccessor) throwing.get().getGoal()).btcf$getAttackRadiusSqr() == 225.0F,
                    "a witch throws from 15 blocks");
            witch.setTarget(player);
            witch.setHealth(8.0F);
            witch.performRangedAttack(player, 1.0F);
            h.assertTrue(around(h, ThrownPotion.class, at).isEmpty(), "a witch under 9 health holds its potion");
            witch.setHealth(20.0F);
            witch.performRangedAttack(player, 1.0F);
            List<ThrownPotion> thrown = around(h, ThrownPotion.class, at);
            h.assertTrue(thrown.size() == 1, "one potion, found " + thrown.size());
            double speed = thrown.get(0).getDeltaMovement().length();
            h.assertTrue(speed > 0.95 && speed < 1.45, "thrown at about 1.2, not the game's 0.75: " + speed);
            thrown.forEach(Entity::discard);
        } finally {
            MeaState.forceLevel(null);
            MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaFullMotion")
    public static void aimReadsAPlayersRealMovement(GameTestHelper h) {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf_motion"));
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(at.getX(), at.getY(), at.getZ());
        PlayerMotion.note(player);
        player.setPos(at.getX() + 0.25, at.getY(), at.getZ());
        PlayerMotion.note(player);
        player.xo = player.getX(); // what the server's own "last tick" position reads by the time mobs aim
        h.assertTrue(Math.abs(PlayerMotion.of(player).x - 0.25) < 1.0E-6, "moved " + PlayerMotion.of(player));
        player.setPos(at.getX() + 40, at.getY(), at.getZ());
        PlayerMotion.note(player);
        h.assertTrue(PlayerMotion.of(player).lengthSqr() == 0.0, "a teleport is not a run");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaFullAnimals")
    public static void aPushedPigRunsAndVillagersShunSkeletons(GameTestHelper h) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(0);
        try {
            // the helper's mock player is always creative, and creative players do not scare anything
            Player player = new Player(h.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "btcf_pusher")) {
                @Override
                public boolean isSpectator() {
                    return false;
                }

                @Override
                public boolean isCreative() {
                    return false;
                }
            };
            Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
            player.moveTo(pig.getX() + 0.5, pig.getY(), pig.getZ());
            MeaAnimals.pushedBy(pig, player);
            MeaAnimals.pushedBy(pig, player);
            h.assertTrue(pig.getLastHurtByMob() == player, "shoved long enough, it bolts");
            h.assertTrue(pig.getTarget() == null, "but does not attack over a shove");

            var villager = make(h, EntityType.VILLAGER, new BlockPos(5, 2, 5));
            MeaMobs.behaviours(villager);
            long shy = villager.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof AvoidEntityGoal).count();
            h.assertTrue(shy == 2, "villagers keep away from skeletons and witches: " + shy);
            pig.discard();
        } finally {
            MeaState.forceLevel(null);
            MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaFullSlimes")
    public static void slimesGrowTougherAndABigOneLeavesOneCore(GameTestHelper h) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(1);
        try {
            Slime slime = make(h, EntityType.SLIME, new BlockPos(3, 2, 3));
            slime.setSize(2, true);
            h.assertTrue(slime.getMaxHealth() == 9.0F && slime.getHealth() == 9.0F, "size 2 after the Nether: " + slime.getMaxHealth());
            h.assertTrue(((MobXpAccessor) slime).btcf$getXpReward() == 0, "no experience from a size 2");
            slime.setSize(1, true);
            h.assertTrue(((MobXpAccessor) slime).btcf$getXpReward() == 2, "2 experience from the smallest");

            for (int round = 0; round < 4; round++) {
                Slime big = make(h, EntityType.SLIME, new BlockPos(3, 2, 3));
                big.setSize(4, true);
                h.getLevel().addFreshEntity(big);
                big.getPersistentData().remove(MeaSlimes.CORE);
                big.setHealth(0.0F);
                big.remove(Entity.RemovalReason.KILLED);
                List<Slime> children = around(h, Slime.class, new BlockPos(3, 2, 3)).stream().filter(s -> s.getSize() == 2 && s.isAlive()).toList();
                long cores = children.stream().filter(MeaSlimes::isCore).count();
                h.assertTrue(children.size() >= 2 && cores == 1, "a big slime leaves one core: " + cores + " of " + children.size());
                children.forEach(Entity::discard);

                Slime plain = make(h, EntityType.SLIME, new BlockPos(3, 2, 3));
                plain.setSize(2, true);
                h.getLevel().addFreshEntity(plain);
                plain.getPersistentData().remove(MeaSlimes.CORE);
                plain.setHealth(0.0F);
                plain.remove(Entity.RemovalReason.KILLED);
                List<Slime> small = around(h, Slime.class, new BlockPos(3, 2, 3)).stream().filter(s -> s.getSize() == 1 && s.isAlive()).toList();
                h.assertTrue(!small.isEmpty() && small.stream().noneMatch(MeaSlimes::isCore), "a plain size 2 leaves no core");
                small.forEach(Entity::discard);
            }
        } finally {
            MeaState.forceLevel(null);
            MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaFullRest")
    public static void chargesToolsZombieVillagersAndTheWithersWarning(GameTestHelper h) {
        MeaState.forceEnabled(true);
        MeaState.forceLevel(0);
        try {
            Skeleton sk = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 2, 2));
            var charge = new io.github.neworangecatfish.btcf.automation.MiningChargeEntity(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 2)),
                    net.minecraft.core.Direction.DOWN, 80);
            h.getLevel().addFreshEntity(charge);
            h.assertTrue(MeaGoals.nearestThreat(sk, 4.0) == charge, "a lit mining charge is run from");
            charge.discard();

            sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
            h.assertTrue(MeaSenses.holdsTool(sk), "anything with durability that does not stack is a tool");
            sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            h.assertTrue(!MeaSenses.holdsTool(sk), "a stick is not");

            var villager = h.spawnWithNoFreeWill(EntityType.ZOMBIE_VILLAGER, new BlockPos(5, 2, 2));
            MeaMobs.apply(villager, 0);
            h.assertTrue(villager.getMaxHealth() == 16.0F, "a zombie villager is a zombie: " + villager.getMaxHealth());

            // not added to the level: a real Wither would mark the world for every later test
            var wither = make(h, EntityType.WITHER, new BlockPos(3, 5, 3));
            Player player = h.makeMockPlayer();
            player.moveTo(wither.getX(), wither.getY(), wither.getZ() + 3);
            wither.setTarget(player);
            wither.getPersistentData().putInt("btcf_mea_summon", 10);
            AABB box = new AABB(h.absolutePos(new BlockPos(3, 3, 3))).inflate(10, 40, 10);
            int before = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, box).size();
            MeaEventsAccess.witherSummon(wither);
            for (int i = 0; i < 3; i++) {
                MeaEventsAccess.witherSummon(wither);
            }
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, box).size() == before,
                    "for 2 seconds there is only smoke");
            MeaEventsAccess.witherSummon(wither);
            var skeletons = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, box);
            h.assertTrue(skeletons.size() > before, "then the skeletons step out");
            skeletons.forEach(Entity::discard);
        } finally {
            MeaState.forceLevel(null);
            MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaFullZombie")
    public static void aZombieOnlyBreaksWhatItCanReachAhead(GameTestHelper h) {
        for (int x = 1; x <= 5; x++) {
            for (int y = 2; y <= 3; y++) {
                h.setBlock(new BlockPos(x, y, 3), net.minecraft.world.level.block.Blocks.AIR);
            }
        }
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        z.setYHeadRot(-90.0F); // looks along +x
        h.setBlock(new BlockPos(2, 2, 3), net.minecraft.world.level.block.Blocks.DIRT);
        h.setBlock(new BlockPos(5, 2, 3), net.minecraft.world.level.block.Blocks.DIRT);
        h.assertTrue(MeaGoals.findBreakable(z) == null, "not behind it, and not two blocks off");
        h.setBlock(new BlockPos(4, 3, 3), net.minecraft.world.level.block.Blocks.DIRT);
        h.assertTrue(h.absolutePos(new BlockPos(4, 3, 3)).equals(MeaGoals.findBreakable(z)), "the block at head height ahead");
        h.succeed();
    }
}
