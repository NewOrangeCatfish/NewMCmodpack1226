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

    private static java.util.Map<String, Integer> drops(GameTestHelper h, net.minecraft.world.level.block.Block block, ItemStack tool) {
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, tool);
        java.util.Map<String, Integer> out = new java.util.TreeMap<>();
        for (ItemStack st : block.defaultBlockState().getDrops(params)) {
            out.merge(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return out;
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksNeedBtwToolLevels(GameTestHelper h) {
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(stone), "wooden pickaxe is not enough for stone");
        h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(stone), "stone pickaxe is not enough for stone (BTW level 2)");
        h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(stone), "iron pickaxe harvests stone");
        var planks = net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.STONE_AXE).isCorrectToolForDrops(planks) && new ItemStack(Items.IRON_AXE).isCorrectToolForDrops(planks), "planks need an iron axe");
        var sandstone = net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(sandstone) && new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(sandstone), "sandstone needs a diamond pickaxe");
        h.assertTrue(new ItemStack(Items.STONE_AXE).isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState()), "logs only need an axe");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksDropPartsWithTheWrongTool(GameTestHelper h) {
        var iron = new ItemStack(Items.IRON_PICKAXE);
        var wood = new ItemStack(Items.WOODEN_PICKAXE);
        var hand = ItemStack.EMPTY;
        var stone = net.minecraft.world.level.block.Blocks.STONE;
        h.assertTrue(drops(h, stone, iron).equals(java.util.Map.of("btcf:loose_cobblestone", 1)), "stone with an iron pickaxe: " + drops(h, stone, iron));
        h.assertTrue(drops(h, stone, wood).equals(java.util.Map.of("btcf:stone_piece", 5, "btcf:gravel_pile", 3)), "stone with a wooden pickaxe: " + drops(h, stone, wood));
        var planks = net.minecraft.world.level.block.Blocks.OAK_PLANKS;
        h.assertTrue(drops(h, planks, new ItemStack(Items.IRON_AXE)).equals(java.util.Map.of("minecraft:oak_planks", 1)), "planks with an iron axe");
        h.assertTrue(drops(h, planks, hand).equals(java.util.Map.of("btcf:saw_dust", 2)), "planks by hand: " + drops(h, planks, hand));
        var dirt = net.minecraft.world.level.block.Blocks.DIRT;
        h.assertTrue(drops(h, dirt, new ItemStack(Items.IRON_SHOVEL)).equals(java.util.Map.of("btcf:loose_dirt", 1)), "dirt with a shovel: " + drops(h, dirt, new ItemStack(Items.IRON_SHOVEL)));
        h.assertTrue(drops(h, dirt, hand).equals(java.util.Map.of("btcf:dirt_pile", 6)), "dirt by hand: " + drops(h, dirt, hand));
        var log = net.minecraft.world.level.block.Blocks.BIRCH_LOG;
        h.assertTrue(drops(h, log, new ItemStack(Items.STONE_AXE)).equals(java.util.Map.of("minecraft:birch_log", 1)), "log with an axe");
        h.assertTrue(drops(h, log, hand).equals(java.util.Map.of("btcf:saw_dust", 6, "btcf:birch_bark", 1)), "log by hand: " + drops(h, log, hand));
        var chest = net.minecraft.world.level.block.Blocks.CHEST;
        h.assertTrue(drops(h, chest, wood).equals(java.util.Map.of("btcf:saw_dust", 6, "minecraft:stick", 2)), "chest with a pickaxe: " + drops(h, chest, wood));
        var sandstone = net.minecraft.world.level.block.Blocks.SANDSTONE;
        h.assertTrue(drops(h, sandstone, iron).equals(java.util.Map.of("btcf:sand_pile", 16)), "sandstone with an iron pickaxe: " + drops(h, sandstone, iron));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksUseBtwHardness(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        h.assertTrue(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState().getDestroySpeed(level, pos) == 2.25F, "stone hardness 2.25");
        h.assertTrue(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState().getDestroySpeed(level, pos) == 1.0F, "planks hardness 1.0");
        h.assertTrue(net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState().getDestroySpeed(level, pos) == 1.25F, "log hardness 1.25");
        h.assertTrue(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState().getDestroySpeed(level, pos) == 0.5F, "dirt keeps 0.5");
        h.assertTrue(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.getExplosionResistance() == 3.0F, "quartz blast resistance 3.0 (got " + net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.getExplosionResistance() + ")");
        h.assertTrue(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getDestroySpeed(level, pos) == 50.0F, "obsidian keeps 50");
        h.succeed();
    }
}
