package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW changes to vanilla items: tool and armor material numbers (mixins on Tiers and ArmorMaterials). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class VanillaChangesGameTests {
    @GameTest(template = "empty")
    public static void vanillaToolsUseBtwDurabilityAndSpeed(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).getMaxDamage() == 10, "wood pickaxe has 10 uses");
        h.assertTrue(new ItemStack(Items.STONE_AXE).getMaxDamage() == 50, "stone axe has 50 uses");
        h.assertTrue(new ItemStack(Items.IRON_SHOVEL).getMaxDamage() == 500, "iron shovel has 500 uses");
        h.assertTrue(new ItemStack(Items.DIAMOND_SWORD).getMaxDamage() == 1561, "diamond sword keeps 1561 uses");
        h.assertTrue(new ItemStack(Items.GOLDEN_HOE).getMaxDamage() == 32, "gold hoe keeps 32 uses");
        h.assertTrue(Math.abs(net.minecraft.world.item.Tiers.WOOD.getSpeed() - 1.01F) < 0.001F, "wood tier speed 1.01");
        h.assertTrue(Math.abs(net.minecraft.world.item.Tiers.IRON.getSpeed() - 6.0F) < 0.001F, "iron tier speed 6");
        h.assertTrue(net.minecraft.world.item.Tiers.WOOD.getEnchantmentValue() == 0, "wood tools cannot be enchanted");
        h.assertTrue(net.minecraft.world.item.Tiers.DIAMOND.getEnchantmentValue() == 14, "diamond tier enchantability 14");
        h.assertTrue(net.minecraft.world.item.Tiers.NETHERITE.getUses() == 2031, "netherite stays vanilla");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaArmorUsesBtwDurability(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.LEATHER_HELMET).getMaxDamage() == 160, "leather armor 16 x 10 (got " + new ItemStack(Items.LEATHER_HELMET).getMaxDamage() + ")");
        h.assertTrue(new ItemStack(Items.IRON_BOOTS).getMaxDamage() == 320, "iron armor 16 x 20");
        h.assertTrue(new ItemStack(Items.IRON_CHESTPLATE).getMaxDamage() == 320, "every slot has the same base durability");
        h.assertTrue(new ItemStack(Items.CHAINMAIL_LEGGINGS).getMaxDamage() == 320, "chain armor 16 x 20");
        h.assertTrue(new ItemStack(Items.GOLDEN_HELMET).getMaxDamage() == 112, "gold armor 16 x 7");
        h.assertTrue(new ItemStack(Items.DIAMOND_CHESTPLATE).getMaxDamage() == 528, "diamond armor 16 x 33");
        h.assertTrue(new ItemStack(Items.NETHERITE_HELMET).getMaxDamage() == 407, "netherite stays vanilla");
        h.assertTrue(Items.IRON_CHESTPLATE instanceof net.minecraft.world.item.ArmorItem a && a.getDefense() == 6, "iron chestplate keeps 6 protection");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaFuelUsesBtwValuesDoubledInFurnaces(GameTestHelper h) {
        var smelting = net.minecraft.world.item.crafting.RecipeType.SMELTING;
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), smelting) == 800, "oak planks 400 x 2, got " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), smelting) + " raw " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), null));
        var shaft = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "shaft"));
        if (shaft != null && shaft != Items.AIR) h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(shaft), smelting) == 100,
                "btcf shaft 50 x 2 (got " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(shaft), smelting) + ")");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.SPRUCE_PLANKS), smelting) == 600, "spruce planks 300 x 2");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BIRCH_PLANKS), smelting) == 1000, "birch planks 500 x 2");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.JUNGLE_PLANKS), smelting) == 400, "jungle planks 200 x 2");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BLAZE_ROD), smelting) == 25600, "blaze rod 12800 x 2");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.COAL), smelting) == 3200, "coal stays 1600 x 2");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), null) == 400, "raw value (campfire, oven) is not doubled");
        h.succeed();
    }
}
