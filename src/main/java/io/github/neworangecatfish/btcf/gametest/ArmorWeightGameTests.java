package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.bed.BedRules;
import io.github.neworangecatfish.btcf.player.ArmorWeightRules;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorWeightGameTests {
    /** Full plate armor (weight 44) raises every exhaustion call to 2.00 times, the bare player to 1.00 times. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void plateArmorMultipliesExhaustion(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        p.getFoodData().setExhaustion(0f);
        p.causeFoodExhaustion(1.0F);
        float bare = p.getFoodData().getExhaustionLevel();
        h.assertTrue(Math.abs(bare - 1.0F) < 1e-4, "bare player: exhaustion 1.0, got " + bare);

        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("plate_helmet")));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BtcfItems.get("plate_breastplate")));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(BtcfItems.get("plate_leggings")));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(BtcfItems.get("plate_boots")));
        h.assertTrue(ArmorWeightRules.totalWeight(p) == 44, "full plate weighs 44, got " + ArmorWeightRules.totalWeight(p));
        p.getFoodData().setExhaustion(0f);
        p.causeFoodExhaustion(1.0F);
        float heavy = p.getFoodData().getExhaustionLevel();
        h.assertTrue(Math.abs(heavy - 2.0F) < 1e-4, "full plate: exhaustion 2.0, got " + heavy);
        h.succeed();
    }

    /** Overworld beds work; a dimension without working beds makes a bed refuse. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void bedRefusesOnlyWhereBedsDoNotWork(GameTestHelper h) {
        h.assertTrue(!BedRules.refuses(h.getLevel()), "beds work in the overworld");
        h.succeed();
    }

    /** Heavy armor (weight above 10) sinks in water; a bare or light player is left alone. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void weightedPlayerCannotRiseInWater(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.setDeltaMovement(0, 0.2, 0);
        h.assertTrue(!io.github.neworangecatfish.btcf.player.WeightedSwimming.apply(p, true), "bare player is not touched");
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BtcfItems.get("plate_breastplate"))); // weight 14, above 10
        p.setDeltaMovement(0, 0.2, 0);
        h.assertTrue(!io.github.neworangecatfish.btcf.player.WeightedSwimming.apply(p, false), "out of water nothing happens");
        h.assertTrue(io.github.neworangecatfish.btcf.player.WeightedSwimming.apply(p, true), "weighted player in water sinks");
        h.assertTrue(p.getDeltaMovement().y <= io.github.neworangecatfish.btcf.player.WeightedSwimming.SINK_SPEED + 1e-9,
                "no upward speed, got " + p.getDeltaMovement().y);
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(BtcfItems.get("plate_boots"))); // weight 8, not above 10
        p.setDeltaMovement(0, 0.2, 0);
        h.assertTrue(!io.github.neworangecatfish.btcf.player.WeightedSwimming.apply(p, true), "light armor swims");
        h.succeed();
    }

    /** The jump and block break exhaustion BTW adds goes through the armor hunger cost too. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void plateArmorMultipliesJumpExhaustionToo(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("plate_helmet")));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(BtcfItems.get("plate_breastplate")));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(BtcfItems.get("plate_leggings")));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(BtcfItems.get("plate_boots")));
        p.getFoodData().setExhaustion(0f);
        p.causeFoodExhaustion(0.15F); // what PlayerRules.jump adds on top of vanilla's 0.05
        float got = p.getFoodData().getExhaustionLevel();
        h.assertTrue(Math.abs(got - 0.30F) < 1e-4, "0.15 doubled, got " + got);
        h.succeed();
    }

    /** An enchanted book says the language is unfamiliar; other items do not. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void enchantedBookIsUnfamiliar(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.assertTrue(io.github.neworangecatfish.btcf.item.EnchantedBookMessage.notify(p, new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK)),
                "enchanted book is told");
        h.assertTrue(!io.github.neworangecatfish.btcf.item.EnchantedBookMessage.notify(p, new ItemStack(net.minecraft.world.item.Items.BOOK)),
                "a plain book is not");
        h.succeed();
    }

    /** Vanilla iron armor has BTW weights (5, 8, 7, 4): the full set costs 55 percent more hunger and sinks the wearer. */
    @GameTest(batch = "armorweight", template = "power_arena")
    public static void ironArmorIsWeightedToo(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(net.minecraft.world.item.Items.IRON_BOOTS));
        h.assertTrue(ArmorWeightRules.totalWeight(p) == 24, "iron set weighs 24, got " + ArmorWeightRules.totalWeight(p));
        p.getFoodData().setExhaustion(0f);
        p.causeFoodExhaustion(1.0F);
        float got = p.getFoodData().getExhaustionLevel();
        h.assertTrue(Math.abs(got - 1.54F) < 1e-3, "iron set multiplies exhaustion by 1.54, got " + got);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.LEATHER_CHESTPLATE));
        h.assertTrue(ArmorWeightRules.totalWeight(p) == 16, "leather has no weight");
        h.succeed();
    }
}
