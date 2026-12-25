package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.SkeletonVariants;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode eclipse loot and Blood Moon orbs (nm018, nm015). One batch per test: they force the global Nightmare state. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareLootGameTests {
    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.forceEnabled(null);
        NightmareState.forceQol(null, null, null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static int rolled(LivingEntity mob, Item item) {
        int n = 0;
        for (int i = 0; i < 200; i++) {
            for (ItemStack s : NightmareDrops.eclipseDrops(mob, 0)) {
                if (s.is(item)) {
                    n += s.getCount();
                }
            }
        }
        return n;
    }

    @GameTest(template = "empty", batch = "nmEclipseLoot")
    public static void eclipsedMobsDropTheirMaterial(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            // one spider in six is swapped for a jungle spider on joining, and the test would be left holding one that never joined
            NightmareState.witherSwapEnabled = false;
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            LivingEntity plain = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(1, 1, 1));
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            NightmareState.skeletonVariantsEnabled = false;
            LivingEntity spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(3, 1, 1));
            LivingEntity witch = helper.spawnWithNoFreeWill(EntityType.WITCH, new BlockPos(5, 1, 1));
            LivingEntity blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(1, 1, 4));
            LivingEntity cowChicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(3, 1, 4));
            helper.assertTrue(spider.isAddedToWorld(), "the eclipsed spider is in the world");
            helper.assertTrue(rolled(plain, NightmareItems.SPIDER_FANGS.get()) == 0, "a spider from before the eclipse gives no fangs");
            helper.assertTrue(rolled(spider, NightmareItems.SPIDER_FANGS.get()) > 0, "an eclipsed spider gives fangs");
            helper.assertTrue(rolled(spider, NightmareItems.DARKSUN_FRAGMENT.get()) > 0, "and darksun fragments");
            helper.assertTrue(rolled(witch, NightmareItems.VOID_MEMBRANE.get()) > 0, "an eclipsed witch gives void membrane");
            // half of the eclipsed blazes are water blazes, which give water rods instead
            io.github.neworangecatfish.btcf.nightmare.NightmareBlazes.become((net.minecraft.world.entity.monster.Blaze) blaze, 0);
            blaze.getPersistentData().putInt(io.github.neworangecatfish.btcf.nightmare.NightmareBlazes.VARIANT, 0);
            helper.assertTrue(rolled(blaze, NightmareItems.HELL_FIRE_ROD.get()) > 0, "an eclipsed blaze gives fire rods");
            helper.assertTrue(rolled(cowChicken, NightmareItems.MAGIC_FEATHER.get()) > 0, "a chicken during the eclipse gives magic feathers");
            NightmareState.force(NightmareStage.POST_WITHER, false, true);
            helper.assertTrue(rolled(spider, NightmareItems.SPIDER_FANGS.get()) == 0, "no eclipse loot before the Dragon");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmOrbSkeleton")
    public static void witherSkeletonsAndGhastsGiveBloodOrbs(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            LivingEntity wither = helper.spawnWithNoFreeWill(EntityType.WITHER_SKELETON, new BlockPos(1, 1, 1));
            LivingEntity ghast = helper.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(4, 3, 4));
            for (int i = 0; i < 40; i++) {
                int w = NightmareDrops.bloodOrbCount(wither, wither.getRandom(), 0);
                int g = NightmareDrops.bloodOrbCount(ghast, ghast.getRandom(), 0);
                helper.assertTrue(w >= 2 && w <= 4, "a wither skeleton gives 2 to 4, was " + w);
                helper.assertTrue(g >= 1 && g <= 3, "a ghast gives 1 to 3, was " + g);
            }
            ghast.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSunkGear")
    public static void sunkZombieKeepsItsDropChances(GameTestHelper helper) {
        // other test classes switch the join roll off once for the whole run: put back what was there, not "on"
        boolean roll = NightmareState.zombieVariantsEnabled;
        try {
            NightmareState.forceEnabled(true);
            NightmareState.zombieVariantsEnabled = false;
            net.minecraft.world.entity.monster.Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
            z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
            z.setDropChance(EquipmentSlot.HEAD, 0.0F);
            z.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.STICK));
            z.setDropChance(EquipmentSlot.MAINHAND, 1.0F);
            var skeleton = SkeletonVariants.transformZombie(z, false);
            helper.assertTrue(skeleton != null, "it turns");
            helper.assertTrue(SkeletonVariants.dropChance(skeleton, EquipmentSlot.HEAD) == 0.0F, "gear the zombie never drops stays that way");
            helper.assertTrue(SkeletonVariants.dropChance(skeleton, EquipmentSlot.MAINHAND) == 1.0F, "and the sure drop stays sure");
            skeleton.discard();
        } finally {
            NightmareState.zombieVariantsEnabled = roll;
            off();
        }
        helper.succeed();
    }
}
