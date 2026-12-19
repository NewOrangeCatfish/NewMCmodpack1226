package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.TreeMap;

/** BTW CobblestoneBlock, MossyCobblestoneBlock and NetherQuartzOreBlock rules (tools/gen_vanilla_block_rules.py, tools/gen_drops.py). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CobblestoneGameTests {
    private static Map<String, Integer> drops(GameTestHelper h, Block block, ItemStack tool) {
        var params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, tool);
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack st : block.defaultBlockState().getDrops(params)) {
            out.merge(ForgeRegistries.ITEMS.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return out;
    }

    private static Block btcf(String name) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, name));
        if (b == null || b == Blocks.AIR) throw new AssertionError("block missing: " + name);
        return b;
    }

    @GameTest(template = "empty")
    public static void cobblestoneDropsTheLooseBlockOfItsStrata(GameTestHelper h) {
        var iron = new ItemStack(Items.IRON_PICKAXE);
        h.assertTrue(drops(h, Blocks.COBBLESTONE, iron).equals(Map.of("btcf:loose_cobblestone", 1)), "cobblestone: " + drops(h, Blocks.COBBLESTONE, iron));
        h.assertTrue(drops(h, Blocks.COBBLED_DEEPSLATE, iron).equals(Map.of("btcf:loose_cobbled_deepslate", 1)), "cobbled deepslate: " + drops(h, Blocks.COBBLED_DEEPSLATE, iron));
        var deep = btcf("deep_strata_cobblestone");
        h.assertTrue(drops(h, deep, iron).equals(Map.of("btcf:loose_deep_strata_cobblestone", 1)), "deep strata cobblestone: " + drops(h, deep, iron));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void mossyCobblestoneNeedsIronAndBreaksIntoSixStonePieces(GameTestHelper h) {
        var iron = new ItemStack(Items.IRON_PICKAXE);
        var stone = new ItemStack(Items.STONE_PICKAXE);
        h.assertTrue(!stone.isCorrectToolForDrops(Blocks.MOSSY_COBBLESTONE.defaultBlockState()) && iron.isCorrectToolForDrops(Blocks.MOSSY_COBBLESTONE.defaultBlockState()), "mossy cobblestone needs an iron pickaxe");
        h.assertTrue(drops(h, Blocks.MOSSY_COBBLESTONE, iron).equals(Map.of("minecraft:mossy_cobblestone", 1)), "iron: " + drops(h, Blocks.MOSSY_COBBLESTONE, iron));
        h.assertTrue(drops(h, Blocks.MOSSY_COBBLESTONE, stone).equals(Map.of("btcf:stone_piece", 6)), "stone pickaxe: " + drops(h, Blocks.MOSSY_COBBLESTONE, stone));
        var mid = btcf("mossy_cobbled_deepslate");
        h.assertTrue(drops(h, mid, iron).equals(Map.of("btcf:mossy_cobbled_deepslate", 1)), "mid iron: " + drops(h, mid, iron));
        h.assertTrue(drops(h, mid, new ItemStack(Items.WOODEN_PICKAXE)).equals(Map.of("btcf:deepslate_piece", 6)), "mid wood: " + drops(h, mid, new ItemStack(Items.WOODEN_PICKAXE)));
        var deep = btcf("deep_strata_mossy_cobblestone");
        h.assertTrue(drops(h, deep, new ItemStack(Items.WOODEN_PICKAXE)).equals(Map.of("btcf:deep_strata_stone_piece", 6)), "deep wood: " + drops(h, deep, new ItemStack(Items.WOODEN_PICKAXE)));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void netherQuartzOreIsSofterThanVanilla(GameTestHelper h) {
        var pos = h.absolutePos(new BlockPos(1, 1, 1));
        float v = Blocks.NETHER_QUARTZ_ORE.defaultBlockState().getDestroySpeed(h.getLevel(), pos);
        h.assertTrue(v == 1.0F, "nether quartz ore hardness 1.0, got " + v);
        h.succeed();
    }
}
