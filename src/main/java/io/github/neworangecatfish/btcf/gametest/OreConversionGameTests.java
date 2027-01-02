package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Ores turn into rough stone instead of breaking (arena template). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreConversionGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);

    private static Player miner(GameTestHelper h, ItemStack tool) {
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = false;
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        return p;
    }

    /** Breaks the ore at P with the tool; returns whether the break was cancelled. */
    private static boolean mine(GameTestHelper h, BlockState ore, ItemStack tool) {
        h.setBlock(P, ore);
        Player p = miner(h, tool);
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(h.getLevel(), h.absolutePos(P), ore, p);
        MinecraftForge.EVENT_BUS.post(ev);
        return ev.isCanceled();
    }

    private static int items(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aStonePickTurnsIronOreIntoRoughStoneAndThrowsAChunk(GameTestHelper h) {
        // with the pickaxe ladder on, iron ore asks for a bronze pick or better (LadderGameTests covers who gets what)
        ItemStack pick = new ItemStack(LadderRules.active() ? Items.IRON_PICKAXE : Items.STONE_PICKAXE);
        h.assertTrue(mine(h, Blocks.IRON_ORE.defaultBlockState(), pick), "break cancelled");
        h.assertBlockPresent(BtcfBlocks.get("upper_strata_rough_stone"), P);
        h.assertTrue(items(h, BtcfItems.get("iron_ore_chunk")) >= 1, "an iron ore chunk was thrown out");
        h.assertTrue(pick.getDamageValue() == 1, "the pick lost one use");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aPickThatCannotHarvestTheOreLeavesItAlone(GameTestHelper h) {
        // with the pickaxe ladder on, the hint rules also cancel the break, so the ore stays; without it nothing happens here
        h.assertTrue(mine(h, Blocks.GOLD_ORE.defaultBlockState(), new ItemStack(Items.STONE_PICKAXE)) == LadderRules.active(),
                "stone pick, gold ore: kept by the ladder, else nothing special");
        h.assertBlockPresent(Blocks.GOLD_ORE, P);
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void everyStrataTurnsIntoItsOwnRoughStone(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        h.assertTrue(mine(h, BtcfBlocks.get("deep_strata_iron_ore").defaultBlockState(), pick), "deep strata ore converts");
        h.assertBlockPresent(BtcfBlocks.get("deep_strata_rough_stone"), P);
        h.assertTrue(mine(h, Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(), pick), "deepslate ore converts");
        h.assertBlockPresent(io.github.neworangecatfish.btcf.automation.NaturalStone.MID_ROUGH_STONE.get(), P);
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aChiselGivesPilesWhenTheDifficultySaysSo(GameTestHelper h) {
        boolean piles = DifficultyData.current(h.getLevel().getServer()).getBool("ShouldOresDropPilesWhenChiseled");
        h.assertTrue(mine(h, Blocks.IRON_ORE.defaultBlockState(), new ItemStack(BtcfItems.get("iron_chisel"))), "break cancelled");
        h.assertTrue(items(h, BtcfItems.get(piles ? "iron_ore_pile" : "iron_ore_chunk")) >= 1, "pile (" + piles + ") or chunk thrown out");
        h.assertTrue(items(h, BtcfItems.get(piles ? "iron_ore_chunk" : "iron_ore_pile")) == 0, "not the other one");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void silkTouchAndCreativeBreakTheOreAsUsual(GameTestHelper h) {
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(!mine(h, Blocks.IRON_ORE.defaultBlockState(), silk), "silk touch is left alone");
        h.setBlock(P, Blocks.IRON_ORE);
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = true;
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(h.getLevel(), h.absolutePos(P), Blocks.IRON_ORE.defaultBlockState(), p);
        MinecraftForge.EVENT_BUS.post(ev);
        h.assertTrue(!ev.isCanceled(), "creative is left alone");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aWoodenPickMinesCoalOreIntoRoughStone(GameTestHelper h) {
        h.assertTrue(mine(h, Blocks.COAL_ORE.defaultBlockState(), new ItemStack(Items.WOODEN_PICKAXE)), "converted");
        h.assertTrue(items(h, Items.COAL) >= 1, "coal thrown out");
        h.succeed();
    }
}
