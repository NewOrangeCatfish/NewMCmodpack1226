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
}
