package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladderhint.LadderHints;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The ladder hint rules with vanilla tools and vanilla tags standing in for the ladder's own tag (which is empty without
 * Tinkers). The real ores and Tinkers pickaxes are in RealLadderHintGameTests.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderHintGameTests {
    private static final String BATCH = "ladderhint";

    private static Player holding(GameTestHelper h, ItemStack tool) {
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        return p;
    }

    /** The rung is the lowest tool tier that gets the drops, and only blocks in the gate have one. */
    @GameTest(template = "empty", batch = BATCH)
    public static void rungIsTheLowestToolThatWorks(GameTestHelper h) {
        int copper = LadderHints.rungFor(Blocks.COPPER_ORE.defaultBlockState(), BlockTags.NEEDS_STONE_TOOL);
        int diamond = LadderHints.rungFor(Blocks.DIAMOND_ORE.defaultBlockState(), BlockTags.NEEDS_IRON_TOOL);
        int obsidian = LadderHints.rungFor(Blocks.OBSIDIAN.defaultBlockState(), BlockTags.NEEDS_DIAMOND_TOOL);
        h.assertTrue(copper == 1, "copper ore: rung " + copper);
        h.assertTrue(diamond == 4, "diamond ore: rung " + diamond);
        h.assertTrue(obsidian == 6, "obsidian: rung " + obsidian);
        h.assertTrue(LadderHints.rungFor(Blocks.DIRT.defaultBlockState(), BlockTags.NEEDS_IRON_TOOL) == 0, "not gated, no hint");
        h.succeed();
    }

    /** The look-at box: the right tool for the block, and stone never the iron pickaxe its tag would suggest. */
    @GameTest(template = "empty", batch = BATCH)
    public static void lookAtBoxNamesTheTool(GameTestHelper h) {
        LadderLook stone = LadderLook.of(Blocks.STONE.defaultBlockState(), false);
        h.assertTrue(new LadderLook(LadderLook.Tool.NONE, 0).equals(stone), "no ladder: stone shows no tool, got " + stone);
        h.assertTrue(LadderLook.of(Blocks.COPPER_ORE.defaultBlockState(), false) == null, "no ladder: ores are left to the box");
        expect(h, Blocks.COPPER_ORE, LadderLook.Tool.PICKAXE, 1);
        expect(h, Blocks.GRASS_BLOCK, LadderLook.Tool.NONE, 0);
        expect(h, Blocks.OAK_LOG, LadderLook.Tool.NONE, 0);
        expect(h, Blocks.GLASS, LadderLook.Tool.NONE, 0);
        for (LadderLook.Tool tool : new LadderLook.Tool[] {LadderLook.Tool.SHOVEL, LadderLook.Tool.AXE}) {
            String picture = "/assets/" + new LadderLook(tool, 0).icon().replace(':', '/');
            h.assertTrue(LadderLook.class.getResource(picture) != null, "missing " + picture);
        }
        h.succeed();
    }

    private static void expect(GameTestHelper h, Block block, LadderLook.Tool tool, int rung) {
        LadderLook got = LadderLook.of(block.defaultBlockState(), true);
        h.assertTrue(new LadderLook(tool, rung).equals(got), block + ": " + got);
    }

    /** A pickaxe that is too weak leaves the block; a good one, a bare hand and other tools do not. */
    @GameTest(template = "empty", batch = BATCH)
    public static void weakPickaxeLeavesTheOre(GameTestHelper h) {
        BlockState ore = Blocks.DIAMOND_ORE.defaultBlockState();
        h.assertTrue(LadderHints.keepsBlock(holding(h, new ItemStack(Items.STONE_PICKAXE)), ore, BlockTags.NEEDS_IRON_TOOL),
                "a stone pickaxe leaves diamond ore in place");
        h.assertTrue(!LadderHints.keepsBlock(holding(h, new ItemStack(Items.IRON_PICKAXE)), ore, BlockTags.NEEDS_IRON_TOOL),
                "an iron pickaxe mines it");
        h.assertTrue(!LadderHints.keepsBlock(holding(h, ItemStack.EMPTY), ore, BlockTags.NEEDS_IRON_TOOL), "a bare hand is left alone");
        h.assertTrue(!LadderHints.keepsBlock(holding(h, new ItemStack(Items.IRON_SHOVEL)), ore, BlockTags.NEEDS_IRON_TOOL),
                "a shovel is left alone");
        h.assertTrue(!LadderHints.keepsBlock(holding(h, new ItemStack(Items.STONE_PICKAXE)), Blocks.OBSIDIAN.defaultBlockState(),
                BlockTags.NEEDS_DIAMOND_TOOL), "rock is never kept, only ores");
        Player creative = holding(h, new ItemStack(Items.STONE_PICKAXE));
        creative.getAbilities().instabuild = true;
        h.assertTrue(!LadderHints.keepsBlock(creative, ore, BlockTags.NEEDS_IRON_TOOL), "creative breaks anything");
        h.succeed();
    }
}
