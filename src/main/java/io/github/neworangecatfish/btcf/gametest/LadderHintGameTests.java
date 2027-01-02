package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.NaturalStone;
import io.github.neworangecatfish.btcf.ladderhint.LadderHints;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.registries.ForgeRegistries;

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

    /**
     * The look-at box adds nothing but a pickaxe head: every state of every registered block, the other mods' blocks too in a
     * REAL_MODS run, either needs a pickaxe or shows nothing. No block shows a shovel or axe.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void lookAtBoxShowsOnlyPickaxes(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        Map<String, int[]> seen = new TreeMap<>(); // per mod: blocks checked, blocks with a pickaxe head
        for (Block block : ForgeRegistries.BLOCKS) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
            boolean shows = false;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (LadderLook.of(state, false) != null) {
                    bad.add(id + ": shows something with the ladder off");
                    break;
                }
                LadderLook look = LadderLook.of(state, true);
                if (look == null) {
                    continue;
                }
                shows = true;
                boolean pickaxe = NaturalStone.strataOf(state) >= 0 || state.is(LadderHints.LADDER_GATED)
                        || state.is(BlockTags.MINEABLE_WITH_PICKAXE);
                if (!pickaxe || look.rung() < 1 || look.rung() > 12
                        || !look.icon().equals(look.rung() == 12 ? "btcf:steel_pickaxe" : "tconstruct:pick_head")) {
                    bad.add(id + ": " + look + " " + look.icon());
                    break;
                }
            }
            int[] count = seen.computeIfAbsent(id.getNamespace(), n -> new int[2]);
            count[0]++;
            count[1] += shows ? 1 : 0;
        }
        seen.forEach((mod, count) -> System.out.println("look-at box: " + mod + " " + count[0] + " blocks checked, "
                + count[1] + " show a pickaxe head"));
        h.assertTrue(bad.isEmpty(), bad.size() + " bad: " + String.join("; ", bad.subList(0, Math.min(10, bad.size()))));
        for (Block block : new Block[] {Blocks.SNOW, Blocks.SNOW_BLOCK, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.OAK_LOG,
                Blocks.GLASS, Blocks.COBWEB}) {
            h.assertTrue(LadderLook.of(block.defaultBlockState(), true) == null, block + " shows nothing");
        }
        h.assertTrue(new LadderLook(1).equals(LadderLook.of(Blocks.COPPER_ORE.defaultBlockState(), true)), "copper ore");
        for (String gone : new String[] {"shovel_head", "axe_head"}) {
            h.assertTrue(LadderLook.class.getResource("/assets/btcf/textures/gui/" + gone + ".png") == null,
                    gone + " picture is back");
        }
        h.succeed();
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
