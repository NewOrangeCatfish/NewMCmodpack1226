package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.BtwDrops;
import io.github.neworangecatfish.btcf.mob.MobDropManager;
import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW mob drops: wool pieces, rotten arrows, witch loot, spider string and the Nether pigman's gold. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityMobDropGameTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    /** Kill the mob and count what of {@code item} fell (the items are removed again). */
    private static int killAndCount(GameTestHelper h, LivingEntity mob, Item item) {
        AABB box = new AABB(h.absolutePos(AT)).inflate(4);
        h.getLevel().getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
        mob.hurt(mob.damageSources().genericKill(), Float.MAX_VALUE);
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
            e.discard();
        }
        mob.discard();
        return n;
    }

    @GameTest(template = "arena", batch = "paritywool")
    public static void sheepGiveWoolPieces(GameTestHelper h) {
        Sheep sheared = h.spawnWithNoFreeWill(EntityType.SHEEP, AT);
        sheared.setColor(DyeColor.BLACK);
        List<ItemStack> wool = sheared.onSheared(null, new ItemStack(Items.SHEARS), h.getLevel(), sheared.blockPosition(), 0);
        h.assertTrue(sheared.isSheared(), "sheared");
        h.assertTrue(wool.size() >= 1 && wool.size() <= 2 && wool.stream().allMatch(s -> s.is(BtcfItems.get("black_wool_piece"))), "shearing gave " + wool);
        h.assertTrue(killAndCount(h, sheared, BtcfItems.get("black_wool_piece")) == 0, "a sheared sheep drops no wool");
        Sheep woolly = h.spawnWithNoFreeWill(EntityType.SHEEP, AT);
        woolly.setColor(DyeColor.RED);
        h.assertTrue(killAndCount(h, woolly, BtcfItems.get("red_wool_piece")) == 1, "one wool piece on death");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "parityarrows")
    public static void skeletonsDropRottenArrowsAndSpidersKeepNoString(GameTestHelper h) {
        int rotten = 0;
        for (int i = 0; i < 12; i++) {
            var skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, AT);
            skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            skeleton.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0f);
            rotten += killAndCount(h, skeleton, BtcfItems.get("rotten_arrow"));
        }
        h.assertTrue(rotten > 0, "no rotten arrows from 12 skeletons");
        for (int i = 0; i < 12; i++) {
            var skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, AT);
            h.assertTrue(killAndCount(h, skeleton, Items.ARROW) == 0, "whole arrows dropped");
        }
        for (int i = 0; i < 12; i++) {
            var spider = h.spawnWithNoFreeWill(EntityType.SPIDER, AT);
            spider.getPersistentData().putInt(SpiderWebGoal.TAG, 1000); // web just spent
            h.assertTrue(killAndCount(h, spider, Items.STRING) == 0, "string from a spider without its web");
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "paritywitch")
    public static void witchAndPigmanRolls(GameTestHelper h) {
        List<ItemStack> most = BtwDrops.witchDrops(b -> b - 1, 0);
        h.assertTrue(most.size() == 3 && most.stream().allMatch(s -> s.is(Items.STICK) && s.getCount() == 2), "max rolls: " + most);
        h.assertTrue(BtwDrops.witchDrops(b -> 0, 0).isEmpty(), "zero rolls of zero");
        MobDropManager.Rule pigman = MobDropManager.INSTANCE.rule(new ResourceLocation("minecraft", "zombified_piglin"));
        h.assertTrue(AnimalEvents.roll(pigman, b -> b - 1, 0, 0, false, true, false).stream().noneMatch(s -> s.is(Items.GOLD_NUGGET)),
                "outside the Nether the 1 in 10 roll fails on the top number");
        h.assertTrue(AnimalEvents.roll(pigman, b -> b - 1, 0, 0, false, true, true).stream().anyMatch(s -> s.is(Items.GOLD_NUGGET)),
                "in the Nether pigmen always carry nuggets");
        h.succeed();
    }
}
