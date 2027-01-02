package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.gloom.GloomModel;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.core.nightmare.WitherRules;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.soul.SoulStructures;
import io.github.neworangecatfish.btcf.nightmare.BloodGear;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareMonsterRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.WitherEvents;
import io.github.neworangecatfish.btcf.player.PlayerRules;
import net.minecraft.core.BlockPos;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlazes;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareEndermen;
import io.github.neworangecatfish.btcf.nightmare.NightmareSlimes;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Rules the full check against the Nightmare Mode source found missing or different. Each test runs within one tick. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareCheckGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void on(NightmareStage stage, boolean bloodMoon) {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.skeletonVariantsEnabled = false;
        NightmareState.zombieVariantsEnabled = false;
        NightmareState.force(stage, bloodMoon, false);
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    /** A Wither whose hidden server step the test can run on its own. */
    private static final class SteppedWither extends WitherBoss {
        SteppedWither(ServerLevel level) {
            super(EntityType.WITHER, level);
        }

        void step() {
            this.customServerAiStep();
        }
    }

    private static final class TestSkull extends WitherSkull {
        TestSkull(ServerLevel level, WitherBoss owner) {
            super(level, owner, 0.0, 0.0, 1.0);
        }

        void hit(Entity target) {
            this.onHitEntity(new EntityHitResult(target));
        }
    }

    @GameTest(template = "empty", batch = "nmCheckWitherSkull")
    public static void witherSkullsHitForTwelve(GameTestHelper h) {
        try {
            Mob golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, POS);
            WitherBoss wither = h.spawnWithNoFreeWill(EntityType.WITHER, new BlockPos(1, 3, 1));
            float before = golem.getHealth();
            NightmareState.forceEnabled(false);
            new TestSkull(h.getLevel(), wither).hit(golem);
            float vanilla = before - golem.getHealth();
            golem.setHealth(before);
            golem.invulnerableTime = 0;
            on(NightmareStage.POST_WITHER, false);
            new TestSkull(h.getLevel(), wither).hit(golem);
            float nightmare = before - golem.getHealth();
            wither.discard();
            golem.discard();
            h.assertTrue(Math.abs(vanilla - 8.0F) < 1e-4, "a skull hits for 8 without Nightmare, was " + vanilla);
            h.assertTrue(Math.abs(nightmare - 12.0F) < 1e-4, "a Nightmare skull hits for 12, was " + nightmare);
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckWitherBlue")
    public static void witherShootsMoreBlueSkullsAndHealsFasterOnceRevived(GameTestHelper h) {
        try {
            on(NightmareStage.POST_WITHER, false);
            ServerLevel level = h.getLevel();
            WitherBoss shooter = h.spawnWithNoFreeWill(EntityType.WITHER, new BlockPos(1, 3, 1));
            Mob mark = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, POS);
            AABB around = new AABB(h.absolutePos(POS)).inflate(200);
            var start = shooter.position();
            int seen = 0;
            int blue = 0;
            for (int i = 0; i < 3000; i++) {
                // it blinks away after one shot in ten; skulls fired from an unloaded chunk could not be counted
                shooter.setPos(start);
                shooter.performRangedAttack(mark, 1.0F);
                for (WitherSkull skull : level.getEntitiesOfClass(WitherSkull.class, around)) {
                    seen++;
                    if (skull.isDangerous()) {
                        blue++;
                    }
                    skull.discard();
                }
            }
            shooter.discard();
            mark.discard();
            h.assertTrue(seen >= 3000 && blue >= 12, "about 30 of 3000 aimed skulls are blue (vanilla about 3), got " + blue + " of " + seen);

            SteppedWither w = new SteppedWither(level);
            w.moveTo(h.absolutePos(POS).getX(), h.absolutePos(POS).getY() + 20, h.absolutePos(POS).getZ(), 0.0F, 0.0F);
            w.getPersistentData().putBoolean(WitherEvents.REVIVED, true);
            w.setHealth(100.0F);
            w.tickCount = 20;
            w.step();
            float atTwenty = w.getHealth();
            w.tickCount = 28;
            w.step();
            h.assertTrue(atTwenty == 100.0F && w.getHealth() == 101.0F, "revived it heals every 14 ticks, not every 20: " + atTwenty + " " + w.getHealth());
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckWitherHeight")
    public static void witherIsNotCalledBelowSeaLevel(GameTestHelper h) {
        BlockPos mid = new BlockPos(3, 3, 3);
        for (int dx = -1; dx <= 1; dx++) {
            h.setBlock(mid.offset(dx, 0, 0), Blocks.BONE_BLOCK);
            h.setBlock(mid.offset(dx, 1, 0), EndgameRegistry.INFUSED_SKULL.get());
        }
        h.setBlock(mid.below(), Blocks.BONE_BLOCK);
        BlockPos hit = h.absolutePos(mid.below());
        try {
            h.assertTrue(hit.getY() < WitherRules.SUMMON_MIN_Y, "the test world is below Y 60, was " + hit.getY());
            on(NightmareStage.HARDMODE, false);
            h.assertTrue(!SoulStructures.attempt(h.getLevel(), hit), "no Wither below Y 60 in Nightmare Mode");
            NightmareState.forceEnabled(false);
            h.assertTrue(SoulStructures.attempt(h.getLevel(), hit), "without Nightmare Mode the build works");
            h.getLevel().getEntitiesOfClass(WitherBoss.class, new AABB(hit).inflate(4)).forEach(Entity::discard);
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckMonsters")
    public static void monstersSpareWitchesAndMagicSparesSpiders(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE, false);
            Mob zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            Mob witch = h.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(2, 1, 1));
            Mob skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 1, 2));
            Mob spider = h.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(2, 1, 2));
            zombie.setTarget(witch);
            skeleton.setTarget(spider);
            h.assertTrue(zombie.getTarget() == null, "a zombie does not turn on a witch");
            h.assertTrue(skeleton.getTarget() == null, "a skeleton does not turn on a spider");
            float s = spider.getHealth();
            spider.hurt(h.getLevel().damageSources().magic(), 5.0F);
            h.assertTrue(spider.getHealth() == s, "magic does not hurt a spider");
            NightmareState.forceEnabled(false);
            zombie.setTarget(witch);
            h.assertTrue(zombie.getTarget() == witch, "without Nightmare Mode it does");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckVillager")
    public static void villagersHealOnABloodMoon(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE, true);
            Mob villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, POS);
            villager.setHealth(3.0F);
            villager.tickCount = 20;
            villager.tick();
            h.assertTrue(villager.getHealth() == villager.getMaxHealth(), "healed, was " + villager.getHealth());
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckCreeper")
    public static void eclipsedCreeperStartsItsFuseFromAfar(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE, false);
            Creeper creeper = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(0, 1, 0));
            Mob target = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 1, 0));
            creeper.setTarget(target);
            SwellGoal goal = new SwellGoal(creeper);
            h.assertTrue(!goal.canUse(), "9 blocks is too far for an ordinary creeper before the Nether");
            creeper.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            h.assertTrue(goal.canUse(), "an eclipsed creeper starts from about 10 blocks");
            creeper.discard();
            target.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckGloom")
    public static void gloomBuildsSixTimesAsFast(GameTestHelper h) {
        try {
            GloomModel plain = new GloomModel();
            GloomModel nightmare = new GloomModel();
            NightmareState.forceEnabled(false);
            for (int i = 0; i < 210; i++) {
                PlayerRules.gloomTick(plain, true, 1.0);
            }
            on(NightmareStage.PRE_HARDMODE, false);
            for (int i = 0; i < 210; i++) {
                PlayerRules.gloomTick(nightmare, true, 1.0);
            }
            h.assertTrue(plain.level() == 1 && nightmare.level() == 2, "after 210 ticks: level " + plain.level() + " without, " + nightmare.level() + " with");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckSlime")
    public static void slimesSpitWebsAndMagmaCubesSplit(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE, false);
            ServerLevel level = h.getLevel();
            Slime slime = h.spawnWithNoFreeWill(EntityType.SLIME, POS);
            slime.setSize(2, true);
            Player p = h.makeMockPlayer();
            p.setPos(slime.getX() + 3, slime.getY(), slime.getZ());
            int shot = 0;
            for (int i = 1; i <= 60 && shot == 0; i++) {
                if (NightmareSlimes.step(level, slime, p)) {
                    shot = i;
                }
            }
            AABB around = new AABB(slime.blockPosition()).inflate(8);
            var webs = level.getEntitiesOfClass(SpiderWebProjectile.class, around);
            h.assertTrue(shot == 50 && !webs.isEmpty(), "the first web flies after 50 ticks with a player near: " + shot);
            webs.forEach(Entity::discard);
            slime.discard();

            MagmaCube cube = h.spawnWithNoFreeWill(EntityType.MAGMA_CUBE, POS);
            cube.setSize(4, true);
            h.assertTrue(!NightmareSlimes.splitCube(level, cube, 0.4F), "a 30 percent roll");
            h.assertTrue(NightmareSlimes.splitCube(level, cube, 0.2F), "a jumping cube sheds a half-size one");
            var cubes = level.getEntitiesOfClass(MagmaCube.class, new AABB(cube.blockPosition()).inflate(3));
            h.assertTrue(cubes.stream().anyMatch(c -> c.getSize() == 2), "of size 2");
            cubes.forEach(Entity::discard);
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckEnderman")
    public static void endermenLosePatienceAndGhastsFireSooner(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE, false);
            EnderMan man = h.spawnWithNoFreeWill(EntityType.ENDERMAN, POS);
            Player p = h.makeMockPlayer();
            for (int i = 0; i < 44; i++) {
                NightmareEndermen.step(man, p);
            }
            h.assertTrue(man.getTarget() == null, "patient for 44 ticks");
            NightmareEndermen.step(man, p);
            h.assertTrue(man.getTarget() == p, "and no longer");
            man.discard();

            Ghast ghast = h.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(1, 4, 1));
            for (int i = 0; i < 20; i++) {
                int rest = GhastRules.cooldown(ghast, -40);
                h.assertTrue(rest <= -10 && rest >= -30, "rests 10 to 30 ticks outside the Nether, was " + rest);
            }
            NightmareState.forceEnabled(false);
            h.assertTrue(GhastRules.cooldown(ghast, -40) == -40, "vanilla without Nightmare Mode");
            ghast.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckShadow")
    public static void shadowBlazeLeavesACreeperAndSquidsDrop(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE, true);
            ServerLevel level = h.getLevel();
            Blaze blaze = h.spawnWithNoFreeWill(EntityType.BLAZE, POS);
            NightmareBlazes.become(blaze, NightmareBlazes.SHADOW);
            Player p = h.makeMockPlayer();
            p.setPos(blaze.getX() + 1, blaze.getY(), blaze.getZ());
            AABB around = new AABB(blaze.blockPosition()).inflate(2);
            p.hurt(level.damageSources().mobAttack(blaze), 6.0F);
            var bombs = level.getEntitiesOfClass(Creeper.class, around);
            h.assertTrue(blaze.isRemoved() && bombs.size() == 1, "the blaze is gone and a creeper stands there: " + bombs.size());
            bombs.forEach(Entity::discard);

            Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, POS);
            int orbs = NightmareDrops.bloodOrbCount(squid, squid.getRandom(), 0);
            h.assertTrue(orbs >= 2 && orbs <= 5, "a squid gives 2 to 5 blood orbs, " + orbs);
            int glands = 0;
            for (int i = 0; i < 60; i++) {
                var drops = new java.util.ArrayList<ItemEntity>();
                NightmareDrops.anyDeathDrops(new LivingDropsEvent(squid, level.damageSources().generic(), drops, 0, false));
                glands += drops.size();
            }
            Silverfish fish = h.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(2, 1, 1));
            var clay = new java.util.ArrayList<ItemEntity>();
            NightmareDrops.anyDeathDrops(new LivingDropsEvent(fish, level.damageSources().generic(), clay, 0, false));
            h.assertTrue(glands > 8 && glands < 45, "three in seven on top of BTW's one in eight, got " + glands + " of 60");
            h.assertTrue(clay.size() == 1 && clay.get(0).getItem().is(Items.CLAY_BALL), "a silverfish gives clay");
            squid.discard();
            fish.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCheckDeflect")
    public static void armedMonstersKnockArrowsBack(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE, false);
            ServerLevel level = h.getLevel();
            net.minecraft.world.entity.monster.Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            var arrow = EntityType.ARROW.create(level);
            arrow.setPos(zombie.getX() + 1, zombie.getEyeY(), zombie.getZ());
            arrow.setDeltaMovement(-1.5, 0.0, 0.0);
            level.addFreshEntity(arrow);
            h.assertTrue(!NightmareMonsterRules.tryDeflect(zombie, arrow, 1), "a missed roll");
            h.assertTrue(NightmareMonsterRules.tryDeflect(zombie, arrow, 0) && arrow.isRemoved(), "the sword knocks it back");
            var back = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class, new AABB(zombie.blockPosition()).inflate(4));
            h.assertTrue(back.size() == 1 && back.get(0).getDeltaMovement().x > 0.9, "flying the other way");
            h.assertTrue(!NightmareMonsterRules.tryDeflect(zombie, back.get(0), 0), "not again at once");
            back.forEach(Entity::discard);
            zombie.setTarget(h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 2)));
            h.assertTrue(!zombie.isPushedByFluid(net.minecraftforge.common.ForgeMod.WATER_TYPE.get()), "water does not push a hunting zombie");
            zombie.getTarget().discard();
            zombie.discard();
        } finally {
            off();
        }
        h.succeed();
    }

    private static void wearBlood(Player p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(NightmareItems.BLOOD_HELMET.get()));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(NightmareItems.BLOOD_CHESTPLATE.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(NightmareItems.BLOOD_LEGGINGS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(NightmareItems.BLOOD_BOOTS.get()));
        ItemStack sword = new ItemStack(NightmareItems.BLOOD_SWORD.get());
        sword.setDamageValue(600);
        p.setItemSlot(EquipmentSlot.MAINHAND, sword);
    }

    @GameTest(template = "empty", batch = "nmCheckBlood")
    public static void bloodSetProtectsHealsAndMends(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE, false);
            int defence = 0;
            for (var piece : new net.minecraft.world.item.Item[] {NightmareItems.BLOOD_HELMET.get(), NightmareItems.BLOOD_CHESTPLATE.get(),
                    NightmareItems.BLOOD_LEGGINGS.get(), NightmareItems.BLOOD_BOOTS.get()}) {
                defence += ((ArmorItem) piece).getDefense();
            }
            h.assertTrue(defence == 17, "the set gives 2, 8, 5 and 2, was " + defence);
            var knock = net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE;
            h.assertTrue(NightmareItems.BLOOD_BOOTS.get().getDefaultAttributeModifiers(EquipmentSlot.FEET).get(knock).isEmpty()
                    && !NightmareItems.BLOOD_HELMET.get().getDefaultAttributeModifiers(EquipmentSlot.HEAD).get(knock).isEmpty(),
                    "the helmet resists knockback, the boots do not");

            Player p = h.makeMockPlayer();
            wearBlood(p);
            h.assertTrue(BloodGear.fullSet(p), "four pieces and the sword are the set");
            Mob victim = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            p.setHealth(2.0F);
            boolean strong = false;
            for (int i = 0; i < 40; i++) {
                BloodGear.onKill(p, victim, p.getRandom());
                strong |= p.hasEffect(MobEffects.DAMAGE_BOOST);
            }
            h.assertTrue(p.getHealth() > 2.0F && strong, "kills in the set heal and give Strength");
            h.assertTrue(p.getMainHandItem().getDamageValue() < 560, "and mend the sword, damage " + p.getMainHandItem().getDamageValue());
            p.setHealth(2.0F);
            for (int i = 0; i < 60; i++) {
                BloodGear.lifeSteal(p, p.getRandom());
            }
            h.assertTrue(p.getHealth() > 2.0F, "hits give health back");

            Mob wearer = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 1));
            wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(NightmareItems.BLOOD_HELMET.get()));
            wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(NightmareItems.BLOOD_CHESTPLATE.get()));
            wearer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(NightmareItems.BLOOD_LEGGINGS.get()));
            wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(NightmareItems.BLOOD_BOOTS.get()));
            MobEffectInstance effect = new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400);
            for (int i = 0; i < 100; i++) {
                effect.tick(wearer, () -> { });
            }
            h.assertTrue(effect.getDuration() < 280, "effects wear off about half as fast again in the set, left " + effect.getDuration());
            victim.discard();
            wearer.discard();
        } finally {
            off();
        }
        h.succeed();
    }
}
