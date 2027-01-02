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
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.WitherEvents;
import io.github.neworangecatfish.btcf.player.PlayerRules;
import net.minecraft.core.BlockPos;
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
            int blue = 0;
            for (int i = 0; i < 3000; i++) {
                shooter.performRangedAttack(mark, 1.0F);
                for (WitherSkull skull : level.getEntitiesOfClass(WitherSkull.class, around)) {
                    if (skull.isDangerous()) {
                        blue++;
                    }
                    skull.discard();
                }
            }
            shooter.discard();
            mark.discard();
            h.assertTrue(blue >= 12, "about 30 of 3000 aimed skulls are blue (vanilla about 3), got " + blue);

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
