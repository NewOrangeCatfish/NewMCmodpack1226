package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.TreeMap;

/**
 * Clay digging (BTW ClayBlock patch, owner decision 2026-12-19): any shovel gives 4 clay balls, a bare hand (or any other wrong tool) gives
 * 1 clay pile and 4 dirt piles. Silk touch keeps the block. A stone shovel is a normal shovel (BTW ShovelItemStone is not ported).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClayGameTests {
    private static Map<String, Integer> drops(GameTestHelper h, ItemStack tool) {
        var params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, tool);
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack st : Blocks.CLAY.defaultBlockState().getDrops(params)) {
            out.merge(ForgeRegistries.ITEMS.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return out;
    }

    @GameTest(template = "empty")
    public static void byHandClayGivesOneClayPileAndFourDirtPiles(GameTestHelper h) {
        Map<String, Integer> expected = Map.of("btcf:clay_pile", 1, "btcf:dirt_pile", 4);
        h.assertTrue(drops(h, ItemStack.EMPTY).equals(expected), "bare hand: " + drops(h, ItemStack.EMPTY));
        var pick = new ItemStack(Items.IRON_PICKAXE);
        h.assertTrue(drops(h, pick).equals(expected), "a pickaxe is the wrong tool: " + drops(h, pick));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyShovelGivesFourClayBalls(GameTestHelper h) {
        for (var shovel : new net.minecraft.world.item.Item[] {Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL}) {
            var d = drops(h, new ItemStack(shovel));
            h.assertTrue(d.equals(Map.of("minecraft:clay_ball", 4)), ForgeRegistries.ITEMS.getKey(shovel) + ": " + d);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void silkTouchKeepsTheBlockAndFortuneAddsBalls(GameTestHelper h) {
        var silk = new ItemStack(Items.IRON_SHOVEL);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(drops(h, silk).equals(Map.of("minecraft:clay", 1)), "silk touch: " + drops(h, silk));
        var lucky = new ItemStack(Items.IRON_SHOVEL);
        lucky.enchant(Enchantments.BLOCK_FORTUNE, 3);
        int most = 0;
        for (int i = 0; i < 60; i++) {
            int balls = drops(h, lucky).getOrDefault("minecraft:clay_ball", 0);
            h.assertTrue(balls >= 4 && balls % 4 == 0 && balls <= 16, "fortune 3 gives 4, 8, 12 or 16 balls, was " + balls);
            most = Math.max(most, balls);
        }
        h.assertTrue(most > 4, "fortune 3 gave more than 4 balls at least once in 60 digs");
        h.succeed();
    }
}
