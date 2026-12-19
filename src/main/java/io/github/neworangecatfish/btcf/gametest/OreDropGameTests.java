package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW ore rule: iron and gold ore drop ore chunks, not raw metal (arena template). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreDropGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);

    private static List<ItemStack> drops(GameTestHelper h, BlockState s, ItemStack tool) {
        h.setBlock(P, s);
        return Block.getDrops(s, h.getLevel(), h.absolutePos(P), null, null, tool);
    }

    private static boolean gives(List<ItemStack> d, Item item) {
        return d.stream().anyMatch(x -> x.is(item) && x.getCount() >= 1);
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void ironOresDropIronChunks(GameTestHelper h) {
        Item chunk = BtcfItems.get("iron_ore_chunk");
        for (BlockState s : new BlockState[] {Blocks.IRON_ORE.defaultBlockState(), Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),
                BtcfBlocks.get("deep_strata_iron_ore").defaultBlockState()}) {
            List<ItemStack> d = drops(h, s, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(gives(d, chunk) && !gives(d, Items.RAW_IRON), s.getBlock() + " drops an iron ore chunk, was " + d);
        }
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void goldOresDropGoldChunks(GameTestHelper h) {
        Item chunk = BtcfItems.get("gold_ore_chunk");
        for (BlockState s : new BlockState[] {Blocks.GOLD_ORE.defaultBlockState(), Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(),
                BtcfBlocks.get("deep_strata_gold_ore").defaultBlockState()}) {
            List<ItemStack> d = drops(h, s, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(gives(d, chunk) && !gives(d, Items.RAW_GOLD), s.getBlock() + " drops a gold ore chunk, was " + d);
        }
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void silkTouchStillGivesTheOreBlock(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(Enchantments.SILK_TOUCH, 1);
        List<ItemStack> d = drops(h, Blocks.IRON_ORE.defaultBlockState(), pick);
        h.assertTrue(gives(d, Items.IRON_ORE), "silk touch keeps the block, was " + d);
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void otherOresAreUnchanged(GameTestHelper h) {
        h.assertTrue(gives(drops(h, Blocks.COAL_ORE.defaultBlockState(), new ItemStack(Items.IRON_PICKAXE)), Items.COAL), "coal ore still drops coal");
        h.assertTrue(gives(drops(h, Blocks.DIAMOND_ORE.defaultBlockState(), new ItemStack(Items.IRON_PICKAXE)), Items.DIAMOND), "diamond ore still drops diamond");
        h.succeed();
    }
}
