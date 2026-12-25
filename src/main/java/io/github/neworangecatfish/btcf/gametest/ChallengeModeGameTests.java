package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.CancerRules;
import io.github.neworangecatfish.btcf.core.nightmare.NiteRules;
import io.github.neworangecatfish.btcf.nightmare.CancerMode;
import io.github.neworangecatfish.btcf.nightmare.HordeMode;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.nightmare.NiteMode;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

/**
 * Headless tests of the Nightmare Mode challenges NITE, Cancer Mode and Horde Mode. Every test has its own batch (they force switches that
 * other tests must not see) and puts the switches back when it is done.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChallengeModeGameTests {
    private static void on(Boolean nite, Boolean cancer, Boolean horde) {
        NightmareToggles.forceModes(nite, cancer, horde);
    }

    private static void off() {
        NightmareToggles.forceModes(null, null, null);
    }

    /** A mob that is never added to the level: it counts as no monster for tests that run beside it (the Ender Antenna test counts them). */
    private static <T extends net.minecraft.world.entity.Mob> T loose(GameTestHelper h, EntityType<T> type, BlockPos pos) {
        T mob = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(pos));
        mob.setPos(at.x, at.y, at.z);
        return mob;
    }

    // ---- NITE ----

    @GameTest(template = "empty", batch = "niteLevels")
    public static void niteSizesFoodAndHealthFromTheLevel(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BtcfPlayerData d = BtcfPlayerData.get(p);
        h.assertTrue(d != null, "player data exists");
        try {
            on(true, null, null);
            p.experienceLevel = 0;
            NiteMode.applyTo(p);
            h.assertTrue(d.hunger.cap() == 18 && d.hunger.food() == 18, "level 0: 18 food points, cap " + d.hunger.cap() + " food " + d.hunger.food());
            h.assertTrue(p.getMaxHealth() == 6.0F, "level 0: 3 hearts, was " + p.getMaxHealth());
            h.assertTrue(p.getHealth() <= 6.0F, "health is cut to the new maximum, was " + p.getHealth());
            p.experienceLevel = 9;
            NiteMode.applyTo(p);
            h.assertTrue(d.hunger.cap() == 36 && p.getMaxHealth() == 12.0F, "level 9: cap 36, 6 hearts, was " + d.hunger.cap() + " / " + p.getMaxHealth());
            p.experienceLevel = 90;
            NiteMode.applyTo(p);
            h.assertTrue(d.hunger.cap() == 60 && p.getMaxHealth() == 20.0F, "level 90: full pools");
            p.experienceLevel = 0;
            NiteMode.applyTo(p);
            off();
            NiteMode.applyTo(p);
            h.assertTrue(d.hunger.cap() == 60 && p.getMaxHealth() == 20.0F, "switched off: normal pools again, was " + d.hunger.cap() + " / " + p.getMaxHealth());
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "niteExhaustion")
    public static void niteExhaustionIsPaidInProportionToThePool(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        BtcfPlayerData d = BtcfPlayerData.get(p);
        try {
            on(true, null, null);
            p.experienceLevel = 0;
            NiteMode.applyTo(p);
            p.getFoodData().setExhaustion(0f);
            p.causeFoodExhaustion(1.0F);
            float small = p.getFoodData().getExhaustionLevel();
            h.assertTrue(Math.abs(small - 0.3F) < 1e-4, "3 shanks pay 0.3 of an exhaustion call, got " + small);
            off();
            d.hunger.setCap(60);
            p.getFoodData().setExhaustion(0f);
            p.causeFoodExhaustion(1.0F);
            float normal = p.getFoodData().getExhaustionLevel();
            h.assertTrue(Math.abs(normal - 1.0F) < 1e-4, "off: 1.0, got " + normal);
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "niteRawFood")
    public static void niteMakesRawFoodSafe(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        ItemStack flesh = new ItemStack(Items.ROTTEN_FLESH);
        var food = flesh.getFoodProperties(p);
        boolean hasHunger = food != null && food.getEffects().stream().anyMatch(e -> e.getFirst().getEffect() == MobEffects.HUNGER);
        h.assertTrue(hasHunger, "precondition: rotten flesh carries a Hunger effect");
        try {
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
            NiteMode.onFoodEaten(new LivingEntityUseItemEvent.Finish(p, flesh, 0, flesh));
            h.assertTrue(p.hasEffect(MobEffects.HUNGER), "off: the food keeps its effect");
            on(true, null, null);
            NiteMode.onFoodEaten(new LivingEntityUseItemEvent.Finish(p, flesh, 0, flesh));
            h.assertTrue(!p.hasEffect(MobEffects.HUNGER), "NITE: raw food is safe");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "niteMobs")
    public static void niteMobsGrowWithWorldTime(GameTestHelper h) {
        Zombie plain = loose(h, EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Zombie nite = loose(h, EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        try {
            on(null, null, null);
            NightmareMobs.apply(plain, 0, false);
            on(true, null, null);
            NightmareMobs.apply(nite, 0, false);
            double mult = NiteRules.mobMultiplier(nite.level().getDayTime(), 0);
            double expected = plain.getMaxHealth() * mult;
            h.assertTrue(Math.abs(nite.getMaxHealth() - expected) < 0.05, "health " + nite.getMaxHealth() + " is " + plain.getMaxHealth() + " x " + mult);
            h.assertTrue(nite.getAttributeValue(Attributes.ATTACK_DAMAGE) >= plain.getAttributeValue(Attributes.ATTACK_DAMAGE),
                    "damage grows too");
        } finally {
            off();
        }
        h.succeed();
    }

    // ---- Cancer Mode ----

    @GameTest(template = "empty", batch = "cancerCraft")
    public static void cancerCraftsDamagedToolsAndAllowsMoreVariants(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        try {
            on(null, true, null);
            h.assertTrue(NightmareState.moreVariants(), "Cancer Mode lets the variants spawn");
            h.assertTrue(CancerMode.reachBonus() == 5.0, "mobs reach 5 blocks further, was " + CancerMode.reachBonus());
            int worn = 0;
            for (int i = 0; i < 40; i++) {
                ItemStack s = new ItemStack(Items.IRON_PICKAXE);
                CancerMode.damageCrafted(s, h.getLevel().random);
                h.assertTrue(s.getDamageValue() >= 0 && s.getDamageValue() < s.getMaxDamage(), "damage inside the durability: " + s.getDamageValue());
                if (s.getDamageValue() > 0) {
                    worn++;
                }
            }
            h.assertTrue(worn > 20, "most crafted tools come out worn, " + worn + " of 40");
            CancerMode.damageCrafted(pick, h.getLevel().random);
            off();
            h.assertTrue(CancerMode.reachBonus() == 0.0, "off: no reach bonus");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cancerHotbar")
    public static void cancerShufflesTheHotbarWithoutLosingItems(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        var items = p.getInventory().items;
        net.minecraft.world.item.Item[] kinds = {Items.STICK, Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD,
                Items.APPLE, Items.BREAD, Items.CLAY_BALL};
        for (int i = 0; i < 9; i++) {
            items.set(i, new ItemStack(kinds[i]));
        }
        boolean moved = false;
        for (int round = 0; round < 5 && !moved; round++) {
            CancerMode.shuffleHotbar(p, h.getLevel().random);
            for (int i = 0; i < 9; i++) {
                if (items.get(i).getItem() != kinds[i]) {
                    moved = true;
                }
            }
        }
        Set<net.minecraft.world.item.Item> after = new HashSet<>();
        for (int i = 0; i < 9; i++) {
            after.add(items.get(i).getItem());
        }
        h.assertTrue(moved, "the hotbar changed");
        h.assertTrue(after.size() == 9 && after.containsAll(Set.of(kinds)), "every item is still in the hotbar once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cancerCreeper")
    public static void cancerCreeperJumpsOntoAPlayerWhoLooksAway(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        Vec3 at = h.absoluteVec(new Vec3(5.5, 1.0, 5.5));
        p.moveTo(at.x, at.y, at.z, 0.0F, 0.0F); // looks toward +z
        Creeper behind = loose(h, EntityType.CREEPER, new BlockPos(5, 1, 2)); // 3 blocks behind (-z)
        Creeper ahead = loose(h, EntityType.CREEPER, new BlockPos(5, 1, 8)); // 3 blocks in front (+z)
        behind.setTarget(p);
        ahead.setTarget(p);
        try {
            on(null, null, null);
            CancerMode.onCreeperTick(new LivingEvent.LivingTickEvent(behind));
            h.assertTrue(behind.distanceToSqr(p) > 4.0, "off: the creeper stays where it is");
            on(null, true, null);
            h.assertTrue(CancerMode.isLookingAway(p, behind), "the player faces away from the creeper behind");
            h.assertTrue(!CancerMode.isLookingAway(p, ahead), "the player faces the creeper in front");
            CancerMode.onCreeperTick(new LivingEvent.LivingTickEvent(ahead));
            h.assertTrue(ahead.distanceToSqr(p) > 4.0, "a creeper the player sees stays put");
            CancerMode.onCreeperTick(new LivingEvent.LivingTickEvent(behind));
            h.assertTrue(behind.distanceToSqr(p) < 0.5, "the creeper behind jumped onto the player, distance squared " + behind.distanceToSqr(p));
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cancerWither")
    public static void cancerWitherLeavesWhenItHasNoTarget(GameTestHelper h) {
        // a Wither that is never added to the level is safe in a test (it would count as the world's first Wither otherwise)
        WitherBoss lost = new WitherBoss(EntityType.WITHER, h.getLevel());
        lost.setPos(h.absoluteVec(new Vec3(1.0, 1.0, 1.0)));
        WitherBoss high = new WitherBoss(EntityType.WITHER, h.getLevel());
        high.setPos(h.absoluteVec(new Vec3(1.0, 1.0, 1.0)).add(0, 200, 0));
        try {
            on(null, null, null);
            CancerMode.onWitherTick(new LivingEvent.LivingTickEvent(lost));
            h.assertTrue(!lost.isRemoved(), "off: the Wither stays");
            on(null, true, null);
            CancerMode.onWitherTick(new LivingEvent.LivingTickEvent(high));
            h.assertTrue(!high.isRemoved() || high.getY() <= CancerRules.WITHER_DESPAWN_Y, "a high Wither is not sent away by height");
            lost.setPos(lost.getX(), 40.0, lost.getZ());
            CancerMode.onWitherTick(new LivingEvent.LivingTickEvent(lost));
            h.assertTrue(lost.isRemoved(), "a Wither without a target below height 63 goes away");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "cancerBlast")
    public static void cancerBreakExplosionDestroysBlocks(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, Blocks.GLASS);
        try {
            on(null, true, null);
            CancerMode.explodeAt(h.getLevel(), h.absolutePos(pos), 0.5F); // small, so the blast stays inside this test's area
        } finally {
            off();
        }
        h.assertTrue(h.getBlockState(pos).isAir(), "the glass at the blast centre is gone");
        h.succeed();
    }

    // ---- Horde Mode ----

    @GameTest(template = "empty", batch = "hordeMobs")
    public static void hordeMobsTakeThePlayerAndSeeFar(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        Zombie zombie = loose(h, EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Creeper creeper = loose(h, EntityType.CREEPER, new BlockPos(3, 1, 3));
        var piglin = loose(h, EntityType.ZOMBIFIED_PIGLIN, new BlockPos(5, 1, 5));
        try {
            on(null, null, true);
            h.assertTrue(HordeMode.isHordeMob(zombie) && HordeMode.isHordeMob(creeper), "zombies and creepers are horde mobs");
            h.assertTrue(!HordeMode.isHordeMob(piglin), "neutral mobs wait to be angered");
            h.assertTrue(zombie.getTarget() == null, "no target before");
            h.assertTrue(HordeMode.retarget(zombie, p), "the zombie takes the player");
            h.assertTrue(zombie.getTarget() == p, "target is the player");
            h.assertTrue(zombie.getAttributeValue(Attributes.FOLLOW_RANGE) >= 128.0, "follow range " + zombie.getAttributeValue(Attributes.FOLLOW_RANGE));
            h.assertTrue(!HordeMode.retarget(zombie, p), "a live target is kept");
            HordeMode.widenFollowRange(creeper);
            h.assertTrue(creeper.getAttributeValue(Attributes.FOLLOW_RANGE) >= 128.0, "creeper follow range widened");
        } finally {
            off();
        }
        h.succeed();
    }
}
