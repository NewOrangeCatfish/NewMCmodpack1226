package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Rolls;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.Inferno;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.SkeletonVariants;
import io.github.neworangecatfish.btcf.nightmare.ZombieVariants;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the Nightmare zombie variants (cave raider, piglin, tank, crystalhead, shadow swap) and of the Inferno. Each test
 * forces the stage only while it calls the rule, and restores it in the same tick; the roll on join is switched off for every
 * GameTest zombie (the tests call {@code ZombieVariants.onSpawn} with scripted rolls). Own batches.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZombieVariantGameTests {
    static {
        // spawned test zombies must stay what the test made them
        NightmareState.zombieVariantsEnabled = false;
    }

    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static void off() {
        NightmareState.forceEnabled(null);
        NightmareState.forceChallenges(null, null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static final Rolls ALWAYS = new Rolls() {
        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    /** Every loadout roll hits, but not the swaps (crystalhead 1 in 32, shadow zombie 1 in 4). */
    private static final Rolls LOADOUTS = new Rolls() {
        @Override
        public int nextInt(int bound) {
            return bound == 32 || bound == 4 ? bound - 1 : 0;
        }

        @Override
        public float nextFloat() {
            return 0.0F;
        }
    };

    /** Only the n-th integer draw (counted from 0) hits. */
    private static Rolls hitOnly(int index) {
        return new Rolls() {
            int n;

            @Override
            public int nextInt(int bound) {
                return n++ == index ? 0 : bound - 1;
            }

            @Override
            public float nextFloat() {
                return 0.99F;
            }
        };
    }

    private static Zombie roll(GameTestHelper h, NightmareStage stage, Rolls rolls) {
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(stage, false, false);
            boolean swapped = ZombieVariants.onSpawn(z, h.getLevel(), rolls);
            h.assertTrue(!swapped, "this roll keeps the zombie");
        } finally {
            off();
        }
        return z;
    }

    private static boolean has(Zombie z, EquipmentSlot slot, net.minecraft.world.item.Item item) {
        return z.getItemBySlot(slot).is(item);
    }

    @GameTest(template = "empty", batch = "zombieVariantsLoadouts")
    public static void piglinTankAndCaveRaiderGetTheirGearAndNumbers(GameTestHelper h) {
        Zombie piglin = roll(h, NightmareStage.HARDMODE, LOADOUTS);
        h.assertTrue(ZombieVariants.kind(piglin).equals("piglin"), "kind piglin, was " + ZombieVariants.kind(piglin));
        h.assertTrue(has(piglin, EquipmentSlot.MAINHAND, Items.GOLDEN_AXE) && has(piglin, EquipmentSlot.HEAD, Items.GOLDEN_HELMET), "gold axe and helmet");
        h.assertTrue(piglin.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 6.0, "damage 6");
        h.assertTrue(Math.abs(piglin.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.34) < 1e-6, "speed 0.34");
        h.assertTrue(piglin.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 32.0, "follow 32");
        piglin.discard();

        Zombie tank = roll(h, NightmareStage.POST_WITHER, LOADOUTS);
        h.assertTrue(ZombieVariants.kind(tank).equals("tank"), "kind tank, was " + ZombieVariants.kind(tank));
        h.assertTrue(has(tank, EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD), "diamond sword");
        h.assertTrue(tank.getMaxHealth() == 36.0F && tank.getHealth() == 36.0F, "36 health, was " + tank.getMaxHealth() + " / " + tank.getHealth());
        h.assertTrue(tank.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 12.0, "damage 12 at stage 2");
        tank.discard();

        // draws: bone club, wooden sword, then the cave raider roll
        Zombie raider = roll(h, NightmareStage.PRE_HARDMODE, hitOnly(2));
        h.assertTrue(ZombieVariants.kind(raider).equals("cave_raider"), "kind cave_raider, was " + ZombieVariants.kind(raider));
        h.assertTrue(has(raider, EquipmentSlot.MAINHAND, Items.STONE_PICKAXE), "stone pickaxe");
        h.assertTrue(raider.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE) && raider.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS), "leather armour");
        h.assertTrue(raider.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 32.0, "follow 32");
        raider.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zombieVariantsLoadouts")
    public static void nothingRolledLeavesAPlainZombie(GameTestHelper h) {
        Zombie plain = roll(h, NightmareStage.POST_WITHER, new Rolls() {
            @Override
            public int nextInt(int bound) {
                return bound - 1;
            }

            @Override
            public float nextFloat() {
                return 0.99F;
            }
        });
        h.assertTrue(ZombieVariants.kind(plain).equals("plain"), "kind plain, was " + ZombieVariants.kind(plain));
        h.assertTrue(plain.getMainHandItem().isEmpty() && plain.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "no gear");
        plain.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zombieVariantsCrystal", timeoutTicks = 100)
    public static void crystalHeadCarriesACrystalThatGoesWithIt(GameTestHelper h) {
        Zombie killed = roll(h, NightmareStage.POST_WITHER, ALWAYS);
        Zombie despawned = roll(h, NightmareStage.POST_WITHER, ALWAYS);
        h.assertTrue(ZombieVariants.isCrystalHead(killed) && ZombieVariants.isCrystalHead(despawned), "both are crystalheads");
        h.assertTrue(has(killed, EquipmentSlot.HEAD, Items.WITHER_SKELETON_SKULL), "wither skull on the head");
        h.assertTrue(killed.getItemBySlot(EquipmentSlot.CHEST).getOrCreateTag().getCompound("display").getInt("color") == ZombieVariants.BLACK, "black wool chest");
        h.assertTrue(Math.abs(killed.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.35) < 1e-6, "speed 0.35");
        AABB area = new AABB(h.absolutePos(new BlockPos(-2, 0, -2)), h.absolutePos(new BlockPos(9, 8, 9)));
        h.runAfterDelay(5, () -> {
            h.assertTrue(killed.getPassengers().stream().anyMatch(p -> p instanceof EndCrystal), "the killed one carries a crystal");
            h.assertTrue(despawned.getPassengers().stream().anyMatch(p -> p instanceof EndCrystal), "the other carries a crystal");
            killed.kill();
            despawned.discard();
            h.runAfterDelay(25, () -> {
                h.assertTrue(h.getLevel().getEntitiesOfClass(EndCrystal.class, area).isEmpty(), "no crystal is left behind");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "zombieVariantsShadow")
    public static void hardmodeZombiesCanBeSwappedForAShadowZombie(GameTestHelper h) {
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        AABB area = new AABB(h.absolutePos(new BlockPos(-2, 0, -2)), h.absolutePos(new BlockPos(9, 8, 9)));
        boolean swapped;
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.HARDMODE, false, false);
            swapped = ZombieVariants.onSpawn(z, h.getLevel(), ALWAYS);
        } finally {
            off();
        }
        h.assertTrue(swapped, "the roll asks for the swap");
        var shadows = h.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.mob.ShadowZombie.class, area);
        h.assertTrue(shadows.size() == 1, "one shadow zombie stands there, found " + shadows.size());
        h.assertTrue(ZombieVariants.kind(shadows.get(0)).equals("shadow"), "tagged");
        shadows.forEach(s -> s.discard());
        z.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zombieVariantsDrops")
    public static void variantsAddBloodOrbsAndDiamondArmourDropsADiamond(GameTestHelper h) {
        Zombie crystal = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        crystal.getPersistentData().putString(ZombieVariants.TAG, "crystalhead");
        Zombie axe = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        axe.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
        Zombie plain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        var rnd = h.getLevel().random;
        for (int i = 0; i < 30; i++) {
            h.assertTrue(NightmareDrops.bloodOrbCount(crystal, rnd, 0) >= 3, "a crystalhead gives 3 more orbs");
            int a = NightmareDrops.bloodOrbCount(axe, rnd, 0);
            h.assertTrue(a >= 1 && a <= 2, "gold axe gives 1 more, was " + a);
            int p = NightmareDrops.bloodOrbCount(plain, rnd, 0);
            h.assertTrue(p >= 0 && p <= 1, "plain gives 0 or 1, was " + p);
        }
        Zombie chrome = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        h.assertTrue(!ZombieVariants.wearsDiamond(chrome), "bare zombie wears no diamond");
        chrome.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        h.assertTrue(ZombieVariants.wearsDiamond(chrome), "diamond chestplate counts");
        chrome.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        h.assertTrue(!ZombieVariants.wearsDiamond(chrome), "iron does not");
        crystal.discard();
        axe.discard();
        plain.discard();
        chrome.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "zombieVariantsInferno")
    public static void aZombieDyingInLavaBecomesARealInfernoThatSnowballsHurt(GameTestHelper h) {
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        Skeleton s;
        try {
            NightmareState.forceEnabled(true);
            s = SkeletonVariants.transformZombie(z, true);
        } finally {
            off();
        }
        h.assertTrue(s instanceof Inferno && s.getType() == BtcfMobs.INFERNO.get(), "an Inferno entity");
        h.assertTrue(SkeletonVariants.of(s) == SkeletonVariant.MELTED, "melted variant tag");
        h.assertTrue(s.getType().getDescriptionId().equals("entity.btcf.inferno"), "named Inferno");
        h.assertTrue(s.getMaxHealth() == 18.0F, "18 health, was " + s.getMaxHealth());
        // the tag survives a save and load
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        s.saveWithoutId(tag);
        Inferno copy = BtcfMobs.INFERNO.get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(SkeletonVariants.of(copy) == SkeletonVariant.MELTED, "tag kept after save");
        // a snowball does 3
        var thrower = h.makeMockPlayer();
        var ball = new net.minecraft.world.entity.projectile.Snowball(h.getLevel(), thrower);
        var source = h.getLevel().damageSources().thrown(ball, thrower);
        LivingHurtEvent ev = new LivingHurtEvent(s, source, 0.0F);
        try {
            NightmareState.forceEnabled(true);
            MinecraftForge.EVENT_BUS.post(ev);
        } finally {
            off();
        }
        h.assertTrue(ev.getAmount() >= 3.0F, "snowball does 3, was " + ev.getAmount());
        s.discard();
        copy.discard();
        // and drowning gives the drowned skeleton entity
        Zombie z2 = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        Skeleton d;
        try {
            NightmareState.forceEnabled(true);
            d = SkeletonVariants.transformZombie(z2, false);
        } finally {
            off();
        }
        h.assertTrue(d.getType() == BtcfMobs.DROWNED_SKELETON.get() && SkeletonVariants.of(d) == SkeletonVariant.DROWNED, "a drowned skeleton entity");
        d.discard();
        h.succeed();
    }
}
