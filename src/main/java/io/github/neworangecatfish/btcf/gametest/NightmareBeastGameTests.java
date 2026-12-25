package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mob.CowMilk;
import io.github.neworangecatfish.btcf.nightmare.EclipseBeasts;
import io.github.neworangecatfish.btcf.nightmare.MagicArrowItem;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlazes;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode's eclipse animals, blaze variants and the items that go with them. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareBeastGameTests {
    private static void on(boolean eclipse) {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.force(NightmareStage.POST_WITHER, false, eclipse);
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
        NightmareState.forceEnabled(null);
    }

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    private static Player playerAt(GameTestHelper helper, double x, double z) {
        Player p = helper.makeMockPlayer();
        BlockPos o = helper.absolutePos(new BlockPos(0, 1, 0));
        p.moveTo(o.getX() + x, o.getY(), o.getZ() + z);
        return p;
    }

    private static void clear(GameTestHelper helper) {
        BlockPos o = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(o).inflate(6),
                e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    @GameTest(template = "empty", batch = "nmBeastPig")
    public static void eclipsedPigLeapsAndBlowsUp(GameTestHelper helper) {
        var rule = helper.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        try {
            rule.set(false, helper.getLevel().getServer());
            floor(helper);
            on(true);
            var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 1, 1));
            Player p = playerAt(helper, 1.5, 6.0);
            pig.setTarget(p);
            EclipseBeasts.pigTick(pig);
            helper.assertTrue(pig.isAlive(), "too far to blow up");
            p.moveTo(pig.getX(), pig.getY(), pig.getZ() + 1.0);
            EclipseBeasts.pigTick(pig);
            helper.assertTrue(pig.isRemoved(), "it blows up beside the player");
            var sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(1, 1, 1));
            sheep.setTarget(p);
            p.moveTo(sheep.getX(), sheep.getY(), sheep.getZ() + 1.0);
            float hp = p.getHealth();
            EclipseBeasts.sheepTick(sheep);
            helper.assertTrue(p.getHealth() < hp, "a sheep butts");
        } finally {
            rule.set(before, helper.getLevel().getServer());
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastChicken")
    public static void eclipsedChickenCarriesARiderAndCallsLightning(GameTestHelper helper) {
        try {
            floor(helper);
            on(true);
            var chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(1, 1, 1));
            Player p = playerAt(helper, 1.5, 1.5);
            EclipseBeasts.mountChicken(new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, chicken));
            helper.assertTrue(p.getVehicle() == chicken, "mounted");
            p.zza = 1.0F;
            EclipseBeasts.flyChicken(chicken, p);
            helper.assertTrue(chicken.getDeltaMovement().horizontalDistance() > 0, "it goes where the rider steers");
            p.stopRiding();
            chicken.hurt(chicken.damageSources().playerAttack(p), 1.0F);
            var bolts = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class,
                    p.getBoundingBox().inflate(2));
            helper.assertTrue(!bolts.isEmpty(), "lightning on the attacker");
            bolts.forEach(Entity::discard);
        } finally {
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastCow")
    public static void eclipsedCowGivesBloodMilkAndAnimalsDropTheirGoods(GameTestHelper helper) {
        try {
            floor(helper);
            on(true);
            var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
            CowMilk.setGotMilk(cow, true);
            Player p = playerAt(helper, 1.5, 1.5);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            CowMilk.bucket(new PlayerInteractEvent.EntityInteract(p, InteractionHand.MAIN_HAND, cow));
            helper.assertTrue(p.getMainHandItem().is(NightmareItems.BLOOD_MILK.get()), "blood milk, got " + p.getMainHandItem());
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 1, 1));
            boolean chop = false;
            boolean calamari = false;
            for (int i = 0; i < 200; i++) {
                chop |= NightmareDrops.eclipseDrops(pig, 0).stream().anyMatch(s -> s.is(NightmareItems.CREEPER_CHOP.get()));
                calamari |= NightmareDrops.calamariCount(pig.getRandom(), 0, 0) > 0;
            }
            helper.assertTrue(chop, "creeper chop from an eclipsed pig");
            helper.assertTrue(calamari, "calamari from squids");
            boolean food = false;
            for (int i = 0; i < 100; i++) {
                food |= !NightmareDrops.slimeFoods(pig.getRandom(), 4).isEmpty();
            }
            helper.assertTrue(food, "a slime has eaten something");
            for (String id : NightmareDrops.SLIME_FOODS) {
                helper.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id)), "no item " + id);
            }
        } finally {
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastBites")
    public static void silverfishPiglinsAndEndermenPlayDirty(GameTestHelper helper) {
        try {
            floor(helper);
            on(false);
            Player p = playerAt(helper, 1.5, 1.5);
            var fish = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, new BlockPos(1, 1, 1));
            fish.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            EclipseBeasts.silverfishBite(fish, p, 1.0F, 0);
            helper.assertTrue(p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && fish.isRemoved(), "poison bite");
            var piglin = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(1, 1, 1));
            piglin.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
            EclipseBeasts.piglinTricks(piglin, p, 1, 0);
            helper.assertTrue(p.getMainHandItem().isEmpty() && piglin.getMainHandItem().is(Items.BREAD), "an empty hand takes it");
            var enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(1, 1, 1));
            enderman.setCarriedBlock(Blocks.TNT.defaultBlockState());
            EclipseBeasts.endermanTricks(enderman, p);
            helper.assertTrue(enderman.getCarriedBlock() == null, "the TNT went off");
            var zombie = EntityType.ZOMBIE.create(helper.getLevel());
            zombie.moveTo(piglin.getX(), piglin.getY(), piglin.getZ());
            EclipseBeasts.burst(helper.getLevel(), zombie, 3);
            int out = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    zombie.getBoundingBox().inflate(1.0), m -> m.getType() == EntityType.SILVERFISH
                            || m.getType() == io.github.neworangecatfish.btcf.mob.BtcfMobs.JUNGLE_SPIDER.get()).size();
            helper.assertTrue(out >= 2, "something crawls out, " + out);
        } finally {
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastSlime")
    public static void jumpingSlimesSplit(GameTestHelper helper) {
        try {
            floor(helper);
            on(false);
            var slime = helper.spawnWithNoFreeWill(EntityType.SLIME, new BlockPos(1, 1, 1));
            slime.setSize(4, true);
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(EclipseBeasts.trySplit(helper.getLevel(), slime, bound -> 0), "split " + i);
            }
            helper.assertTrue(!EclipseBeasts.trySplit(helper.getLevel(), slime, bound -> 0), "three at most");
        } finally {
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastBlaze")
    public static void blazesComeInKinds(GameTestHelper helper) {
        try {
            floor(helper);
            on(true);
            var blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(1, 1, 1));
            double hp = blaze.getMaxHealth();
            helper.assertTrue(NightmareBlazes.variant(blaze) != NightmareBlazes.SHADOW && hp > 20.0, "an eclipsed one is tougher, " + hp);
            Player p = helper.makeMockSurvivalPlayer();
            p.moveTo(blaze.getX() + 8.0, blaze.getY(), blaze.getZ());
            blaze.setTarget(p);
            blaze.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            NightmareBlazes.become(blaze, NightmareBlazes.WATER);
            var ball = new SmallFireball(helper.getLevel(), blaze, 1.0, 0.0, 0.0);
            helper.assertTrue(NightmareBlazes.replaceShot(helper.getLevel(), blaze, ball), "a squid instead");
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(Squid.class, blaze.getBoundingBox().inflate(6)).isEmpty(), "the squid");
            NightmareBlazes.become(blaze, 0);
            helper.assertTrue(NightmareBlazes.replaceShot(helper.getLevel(), blaze, ball), "a large fireball instead");
            var balls = helper.getLevel().getEntitiesOfClass(LargeFireball.class, blaze.getBoundingBox().inflate(3));
            helper.assertTrue(!balls.isEmpty(), "the fireball");
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            NightmareBlazes.become(blaze, NightmareBlazes.SHADOW);
            helper.assertTrue(blaze.hasEffect(MobEffects.INVISIBILITY), "a shadow is unseen");
            helper.assertTrue(NightmareBlazes.replaceShot(helper.getLevel(), blaze, ball), "and does not shoot");
            helper.assertTrue(NightmareDrops.eclipseDrops(blaze, 3).stream().noneMatch(s -> s.is(NightmareItems.HELL_FIRE_ROD.get())),
                    "it drops shadow rods, not hell fire rods");
        } finally {
            clear(helper);
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastArrow")
    public static void magicArrowAndCalamariRecipes(GameTestHelper helper) {
        var level = helper.getLevel();
        Player p = playerAt(helper, 1.5, 1.5);
        var arrow = NightmareItems.MAGIC_ARROW.get();
        var shot = ((MagicArrowItem) arrow).createArrow(level, new ItemStack(arrow), p);
        helper.assertTrue(shot.getPierceLevel() == 127 && shot.getTags().contains(MagicArrowItem.TAG), "it passes through");
        var ids = NightmareRecipeSwap.visibleRecipes(true).stream().map(r -> r.getId().toString()).collect(java.util.stream.Collectors.toSet());
        for (String id : new String[] {"magic_arrow", "calamari_roast_furnace", "calamari_roast_campfire", "fried_calamari", "cured_calamari"}) {
            helper.assertTrue(ids.contains("btcf:nightmare_" + id), "recipe " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastWither")
    public static void aBloodwitherThatUnloadsEndsTheFight(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        BloodWither wither = BloodWitherMobs.BLOOD_WITHER.get().create(helper.getLevel());
        wither.moveTo(at.getX(), at.getY(), at.getZ());
        BloodWither.markActive(wither);
        try {
            helper.assertTrue(BloodWither.isBossNear(helper.getLevel(), wither.position(), 80.0), "near");
            helper.assertTrue(!BloodWither.isBossNear(helper.getLevel(), wither.position().add(500, 0, 0), 80.0), "not far off");
            wither.onRemovedFromWorld();
            helper.assertTrue(!BloodWither.isBossNear(helper.getLevel(), wither.position(), 80.0), "gone with its chunk");
        } finally {
            BloodWither.clearActive();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmBeastShulker")
    public static void bloodMoonClearingLeavesMobsThatNeverDespawn(GameTestHelper helper) {
        try {
            on(false);
            NightmareState.force(NightmareStage.POST_WITHER, true, false);
            BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
            var shulker = EntityType.SHULKER.create(helper.getLevel());
            shulker.moveTo(at.getX(), at.getY() + 100, at.getZ());
            helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.MoonSpawns.despawnStep(shulker, 0) && !shulker.isRemoved(),
                    "a shulker stays");
        } finally {
            off();
        }
        helper.succeed();
    }
}
