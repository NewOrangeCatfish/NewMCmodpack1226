package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mea.MeaEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.SkeletonVariants;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Bug hunt fixes: what a burnt zombie carries over, and Nightmare switched on while the server runs. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeaCarryOverGameTests {

    @GameTest(template = "empty", batch = "meaCarryOver")
    public static void burntZombieKeepsItsGearAndNameAsASkeleton(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        zombie.setDropChance(EquipmentSlot.HEAD, 2.0F);
        zombie.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        zombie.setCustomName(Component.literal("Bob"));
        zombie.setPersistenceRequired();
        Skeleton skeleton = MeaEvents.burnToSkeleton(zombie, helper.getLevel());
        helper.assertTrue(skeleton != null && zombie.isRemoved(), "the zombie gets up as a skeleton");
        helper.assertTrue(skeleton.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "with its armour");
        helper.assertTrue(SkeletonVariants.dropChance(skeleton, EquipmentSlot.HEAD) == 2.0F, "which still drops for certain");
        helper.assertTrue(skeleton.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD), "and its off hand");
        helper.assertTrue(skeleton.hasCustomName() && "Bob".equals(skeleton.getCustomName().getString()), "and its name");
        helper.assertTrue(skeleton.isPersistenceRequired(), "and it stays");
        skeleton.discard();
        helper.succeed();
    }

    /** All in one tick, so that no other test sees the forced switch. */
    @GameTest(template = "empty", batch = "nmStacksSwitch")
    public static void nightmareSwitchedOnMidRunCutsTheStacksAtOnce(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        try {
            NightmareState.forceEnabled(false);
            NightmareEvents.keepWorldRules(server);
            helper.assertTrue(Items.BREAD.getMaxStackSize() == 64, "off: bread stacks to 64");
            NightmareState.forceEnabled(true);
            NightmareEvents.keepWorldRules(server);
            int food = MobScaling.foodStack(NightmareState.stage() == NightmareStage.POST_DRAGON);
            helper.assertTrue(Items.BREAD.getMaxStackSize() == food, "on: bread stacks to " + food + " without a new stage");
            helper.assertTrue(Items.GOLDEN_APPLE.getMaxStackSize() == MobScaling.GOLDEN_APPLE_STACK, "on: golden apples stack to one");
            NightmareState.forceEnabled(false);
            NightmareEvents.keepWorldRules(server);
            helper.assertTrue(Items.BREAD.getMaxStackSize() == 64 && Items.GOLDEN_APPLE.getMaxStackSize() == 64, "off again: all back");
        } finally {
            NightmareState.forceEnabled(null);
            NightmareEvents.keepWorldRules(server);
        }
        helper.succeed();
    }
}
