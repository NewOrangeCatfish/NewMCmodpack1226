package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import io.github.neworangecatfish.btcf.nightmare.BloodGear;
import io.github.neworangecatfish.btcf.nightmare.NightmareAnimals;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareMonsterTricks;
import io.github.neworangecatfish.btcf.nightmare.NightmarePlayerRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The second pass of the full check against the Nightmare Mode source: animals, spiders, the player and challenges. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareCheck2GameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void on(NightmareStage stage) {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.skeletonVariantsEnabled = false;
        NightmareState.zombieVariantsEnabled = false;
        NightmareState.force(stage, false, false);
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.forceChallenges2(null, null);
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static LivingDropsEvent drops(LivingEntity mob, Player killer, ItemStack... stacks) {
        List<ItemEntity> list = new ArrayList<>();
        for (ItemStack s : stacks) {
            list.add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), s));
        }
        var source = killer == null ? mob.damageSources().generic() : mob.damageSources().playerAttack(killer);
        return new LivingDropsEvent(mob, source, list, 0, killer != null);
    }

    private static int count(LivingDropsEvent e, net.minecraft.world.item.Item item) {
        return e.getDrops().stream().filter(d -> d.getItem().is(item)).mapToInt(d -> d.getItem().getCount()).sum();
    }

    @GameTest(template = "empty", batch = "nm2Animals")
    public static void animalsHaveMoreHealthAndBetterDrops(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            Mob cow = h.spawnWithNoFreeWill(EntityType.COW, POS);
            h.assertTrue(cow.getMaxHealth() == 15 && cow.getHealth() == 15, "cow has 15 health, was " + cow.getMaxHealth());
            Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, POS.east());
            h.assertTrue(pig.getMaxHealth() == 10, "pig has 10 health, was " + pig.getMaxHealth());
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            NightmareAnimals.applyHealth(cow, NightmareState.stage().progress(), false);
            h.assertTrue(cow.getMaxHealth() == 20, "cow has 20 health in hardmode, was " + cow.getMaxHealth());

            var e = drops(cow, null);
            NightmareAnimals.onDrops(e);
            h.assertTrue(count(e, Items.LEATHER) >= 1, "a cow drops extra leather");

            Mob bat = h.spawnWithNoFreeWill(EntityType.BAT, POS.above());
            ItemStack scroll = new ItemStack(BtcfItems.get("arcane_scroll"));
            scroll.getOrCreateTag().putString("BtcfEnchantment", "minecraft:feather_falling");
            var wings = drops(bat, null, new ItemStack(BtcfItems.get("bat_wing")), scroll);
            NightmareAnimals.onDrops(wings);
            int n = count(wings, BtcfItems.get("bat_wing"));
            h.assertTrue(n == 2 || n == 3, "a bat drops 2 or 3 wings, was " + n);
            h.assertTrue(count(wings, BtcfItems.get("arcane_scroll")) == 0, "and no scroll");

            net.minecraft.world.entity.animal.Sheep sheep = (net.minecraft.world.entity.animal.Sheep)
                    h.spawnWithNoFreeWill(EntityType.SHEEP, POS.south());
            sheep.setSheared(true);
            sheep.setHealth(5);
            NightmareAnimals.eclipseSecond(sheep);
            h.assertTrue(!sheep.isSheared() && sheep.getHealth() == 6, "an eclipsed sheep regrows its wool and heals");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nm2Kick")
    public static void riddenHorseKicksAndSnowballsPull(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            var horse = (net.minecraft.world.entity.animal.horse.Horse) h.spawnWithNoFreeWill(EntityType.HORSE, POS);
            Mob zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS.east());
            float before = zombie.getHealth();
            h.assertTrue(NightmareAnimals.horseKick(horse), "the horse kicks the zombie");
            h.assertTrue(zombie.getHealth() < before, "and it is hurt");
            h.assertTrue(!NightmareAnimals.horseKick(horse), "then it waits");

            Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 1, 5));
            Mob thrower = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 5));
            pig.setDeltaMovement(Vec3.ZERO);
            NightmareAnimals.pull(pig, thrower);
            h.assertTrue(pig.getDeltaMovement().x < 0, "a snowball pulls towards the thrower");
            h.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and slows an animal");

            // a thrown egg breaking must not trip over the changed hatching rolls
            ThrownEgg egg = new ThrownEgg(h.getLevel(), thrower.getX(), thrower.getY() + 3, thrower.getZ());
            h.getLevel().addFreshEntity(egg);
            egg.setDeltaMovement(0, -1, 0);
            for (int i = 0; i < 20 && !egg.isRemoved(); i++) {
                egg.tick();
            }
            h.assertTrue(egg.isRemoved(), "the egg broke");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nm2Player")
    public static void goldenApplesWaterAndNoHit(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            Player p = h.makeMockPlayer();
            p.getAbilities().invulnerable = false;
            h.assertTrue(!NightmarePlayerRules.appleBlocked(p), "a golden apple can be eaten");
            NightmarePlayerRules.goldenApple(p, false);
            var absorption = p.getEffect(MobEffects.ABSORPTION);
            h.assertTrue(absorption != null && absorption.getAmplifier() == 4 && absorption.getDuration() == 14400,
                    "it gives absorption V for 12 minutes");
            h.assertTrue(NightmarePlayerRules.appleBlocked(p), "the next one has to wait");

            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
            p.setSecondsOnFire(5);
            p.setDeltaMovement(Vec3.ZERO);
            p.jumpFromGround();
            h.assertTrue(p.getDeltaMovement().y == 0, "a slowed player cannot jump");
            NightmarePlayerRules.drinkWater(p);
            h.assertTrue(!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !p.hasEffect(MobEffects.WEAKNESS)
                    && p.getRemainingFireTicks() <= 0, "water clears them and the fire");
            p.jumpFromGround();
            h.assertTrue(p.getDeltaMovement().y > 0, "and the player can jump again");
            h.assertTrue(p.getPortalWaitTime() == 60, "a portal takes 60 ticks at the start, was " + p.getPortalWaitTime());

            NightmareState.forceChallenges2(null, true);
            NightmarePlayerRules.keepNoHit(p);
            h.assertTrue(p.getMaxHealth() == 1 && p.getHealth() == 1, "NoHit: half a heart");
            NightmareState.forceChallenges2(null, false);
            NightmarePlayerRules.keepNoHit(p);
            h.assertTrue(p.getMaxHealth() == 20, "off again: ten hearts");

            RandomSource random = RandomSource.create(7);
            int extra = 0;
            for (int i = 0; i < 1000; i++) {
                if (BloodGear.drainsExtra(p, random)) {
                    extra++;
                }
            }
            h.assertTrue(extra > 60 && extra < 140, "effects run out about a tenth faster, extra ticks " + extra);
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nm2Spiders")
    public static void spidersWebsDropsAndRottenArrows(GameTestHelper h) {
        try {
            on(NightmareStage.HARDMODE);
            JungleSpider jungle = (JungleSpider) h.spawnWithNoFreeWill(BtcfMobs.JUNGLE_SPIDER.get(), POS);
            h.assertTrue(jungle.getMaxHealth() == 15, "a hardmode jungle spider has 15 health, was " + jungle.getMaxHealth());
            Player p = h.makeMockPlayer();
            p.getAbilities().invulnerable = false;
            p.moveTo(jungle.getX() + 1, jungle.getY(), jungle.getZ(), 0, 0);
            jungle.doHurtTarget(p);
            h.assertTrue(p.hasEffect(MobEffects.BLINDNESS) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "its bite blinds and slows");
            var spider = (net.minecraft.world.entity.monster.Spider) h.spawnWithNoFreeWill(EntityType.SPIDER, POS.east(3));
            h.assertTrue(NightmareMonsterTricks.huntsInLight(spider, p) == spider.distanceToSqr(p) <= 9,
                    "a spider in daylight only goes for a player right next to it");

            p.removeAllEffects();
            SpiderWebProjectile web = new SpiderWebProjectile(h.getLevel(), spider);
            h.assertTrue(!web.nightmareWebHit(p), "a spider's web still leaves a cobweb");
            var slow = p.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getAmplifier() == 0 && slow.getDuration() == 40, "and slows the player");

            var e = drops(spider, p);
            for (int i = 0; i < 40; i++) {
                NightmareMonsterTricks.onSpiderDrops(e);
            }
            h.assertTrue(count(e, Items.FERMENTED_SPIDER_EYE) > 0, "spiders drop fermented eyes");
            h.assertTrue(count(e, Items.SPIDER_EYE) == 1, "and at most one extra spider eye");

            Mob zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
            Arrow arrow = new Arrow(h.getLevel(), zombie.getX(), zombie.getY() + 1, zombie.getZ());
            arrow.addTag(io.github.neworangecatfish.btcf.item.ArrowItems.ROTTEN_TAG);
            float before = zombie.getHealth();
            zombie.hurt(zombie.damageSources().arrow(arrow, p), 5);
            h.assertTrue(zombie.getHealth() == before && arrow.isRemoved(), "a rotten arrow breaks on a monster");

            Mob magma = h.spawnWithNoFreeWill(EntityType.MAGMA_CUBE, new BlockPos(3, 1, 6));
            SmallFireball ball = new SmallFireball(h.getLevel(), magma.getX(), magma.getY() + 2, magma.getZ(), 0, -0.1, 0);
            var impact = new ProjectileImpactEvent(ball, new EntityHitResult(magma));
            NightmareMonsterTricks.onFireball(impact);
            h.assertTrue(impact.getImpactResult() == ProjectileImpactEvent.ImpactResult.SKIP_ENTITY,
                    "a small fireball passes a magma cube");

            ItemEntity orb = new ItemEntity(h.getLevel(), zombie.getX(), zombie.getY(), zombie.getZ(),
                    new ItemStack(NightmareItems.BLOOD_ORB.get()));
            h.getLevel().addFreshEntity(orb);
            h.assertTrue(orb.isInvulnerable(), "a blood orb on the ground cannot be destroyed");

            zombie.setOnGround(true);
            Mob above = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 6));
            above.moveTo(zombie.getX() + 0.5, zombie.getY() + 2.0, zombie.getZ(), 0, 0);
            zombie.setTarget(above);
            h.assertTrue(NightmareMonsterTricks.jumpAt((net.minecraft.world.entity.monster.Monster) zombie),
                    "a zombie jumps at a target above its eyes");
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nm2Magic")
    public static void magicMonstersAndNoSkybasesLists(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            NightmareToggles.force(null, true, null, null);
            var original = net.minecraft.util.random.WeightedRandomList.create(
                    new MobSpawnSettings.SpawnerData(EntityType.ZOMBIE, 95, 4, 4),
                    new MobSpawnSettings.SpawnerData(EntityType.WITCH, 5, 1, 1));
            var event = new LevelEvent.PotentialSpawns(h.getLevel(), MobCategory.MONSTER, h.absolutePos(POS), original);
            NightmareToggles.potentialSpawns(event);
            var list = event.getSpawnerDataList();
            h.assertTrue(list.size() == 1 && list.get(0).type == EntityType.WITCH, "on land only the witch is left: " + list);

            h.assertTrue(NightmareToggles.isSkybaseBlock(Blocks.OAK_FENCE.defaultBlockState()), "fences fall");
            h.assertTrue(NightmareToggles.isSkybaseBlock(BtcfBlocks.get("birch_siding").defaultBlockState()), "sidings fall");
            h.assertTrue(!NightmareToggles.isSkybaseBlock(Blocks.STONE.defaultBlockState()), "stone does not");
        } finally {
            NightmareToggles.force(null, null, null, null);
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nm2Advancements")
    public static void advancementConditionsMatchTheSource(GameTestHelper h) {
        var manager = h.getLevel().getServer().getAdvancements();
        for (var advancement : manager.getAllAdvancements()) {
            if (!advancement.getId().getNamespace().equals("btcf_nightmare")) {
                continue;
            }
            for (var criterion : advancement.getCriteria().values()) {
                if (criterion.getTrigger() == null) {
                    continue;
                }
                var json = criterion.getTrigger().serializeToJson(net.minecraft.advancements.critereon.SerializationContext.INSTANCE);
                if (!json.has("items")) {
                    continue;
                }
                for (var id : json.getAsJsonArray("items")) {
                    h.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(
                            new net.minecraft.resources.ResourceLocation(id.getAsString())),
                            advancement.getId() + " asks for a missing item " + id.getAsString());
                }
            }
        }
        h.assertTrue(io.github.neworangecatfish.btcf.core.nightmare.SinRules.wrath(40.0F, 29.0F), "40 damage leaving 29");
        h.assertTrue(!io.github.neworangecatfish.btcf.core.nightmare.SinRules.wrath(39.0F, 29.0F), "39 is not enough");
        h.succeed();
    }
}
