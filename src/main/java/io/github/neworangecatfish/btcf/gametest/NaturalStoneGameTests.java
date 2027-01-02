package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.NaturalStone;
import io.github.neworangecatfish.btcf.automation.RoughStoneBlock;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW natural stone, mined by a real player: what stays behind and what flies out. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NaturalStoneGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);

    /** Mines what stands at P once with the tool, the way the game does it. */
    private static void mine(GameTestHelper h, ServerPlayer p, ItemStack tool) {
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        p.gameMode.destroyBlock(h.absolutePos(P));
    }

    private static AABB around(GameTestHelper h) {
        return new AABB(h.absolutePos(P)).inflate(3);
    }

    private static int items(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, around(h), e -> e.getItem().is(item)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void sweep(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(ItemEntity.class, around(h)).forEach(ItemEntity::discard);
    }

    private static void rough(GameTestHelper h, Block block, int damage, String what) {
        BlockState s = h.getBlockState(P);
        h.assertTrue(s.is(block) && s.getValue(RoughStoneBlock.DAMAGE) == damage, what + ": " + s);
    }

    private static void got(GameTestHelper h, String item, int count, String what) {
        int n = items(h, BtcfItems.get(item));
        h.assertTrue(n == count, what + ": " + n + " " + item + ", expected " + count);
    }

    private static ItemStack tool(String name) {
        return new ItemStack(BtcfItems.get(name));
    }

    private static void run(GameTestHelper h, java.util.function.Consumer<ServerPlayer> body) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        try {
            sweep(h);
            body.accept(p);
        } finally {
            sweep(h);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "naturalStonePick")
    public static void aPickaxeLeavesRoughStoneAndTheRoughStoneIsMinedAfterwards(GameTestHelper h) {
        Block upper = BtcfBlocks.get("upper_strata_rough_stone");
        run(h, p -> {
            h.setBlock(P, Blocks.STONE);
            ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
            mine(h, p, iron);
            rough(h, upper, 4, "iron pick on stone");
            got(h, "stone_piece", 3, "iron pick on stone");
            got(h, "gravel_pile", 1, "iron pick on stone");
            got(h, "loose_cobblestone", 0, "no whole cobble");
            h.assertTrue(iron.getDamageValue() == 1, "one use of the pick, got " + iron.getDamageValue());

            sweep(h);
            mine(h, p, iron);
            // with the pickaxe ladder on, the second hit does all the chipping that is left
            rough(h, upper, LadderRules.active() ? 15 : 8, "an iron pick chips rough stone");
            got(h, "stone_brick_piece", 1, "chipping at an odd step");

            sweep(h);
            h.setBlock(P, upper.defaultBlockState().setValue(RoughStoneBlock.DAMAGE, 4));
            mine(h, p, new ItemStack(Items.STONE_PICKAXE));
            h.assertBlockPresent(Blocks.AIR, P);
            got(h, "stone_piece", 6, "a stone pick breaks rough stone");

            sweep(h);
            h.setBlock(P, upper.defaultBlockState().setValue(RoughStoneBlock.DAMAGE, 15));
            mine(h, p, iron);
            h.assertBlockPresent(Blocks.AIR, P);
            got(h, "gravel_pile", 2, "the last step");
        });
    }

    @GameTest(template = "arena", batch = "naturalStoneChisel")
    public static void aWeakChiselCracksTheStoneFirst(GameTestHelper h) {
        Block upper = BtcfBlocks.get("upper_strata_rough_stone");
        run(h, p -> {
            h.setBlock(P, Blocks.STONE);
            mine(h, p, tool("pointy_stick"));
            h.assertBlockPresent(NaturalStone.CRACKED_STONE.get(), P);
            got(h, "gravel_pile", 1, "cracking");
            got(h, "stone_piece", 0, "cracking");

            sweep(h);
            mine(h, p, tool("sharp_stone"));
            rough(h, upper, 0, "cracked stone");
            got(h, "stone_piece", 1, "cracked stone");

            sweep(h);
            mine(h, p, tool("sharp_stone"));
            mine(h, p, tool("sharp_stone"));
            rough(h, upper, 2, "a weak chisel chips rough stone a step at a time");
            got(h, "stone_piece", 1, "every second step");

            sweep(h);
            h.setBlock(P, Blocks.STONE);
            mine(h, p, tool("iron_chisel"));
            rough(h, upper, 2, "iron chisel on stone");
            got(h, "stone_brick_piece", 1, "iron chisel on stone");
            got(h, "gravel_pile", 1, "iron chisel on stone");
        });
    }

    @GameTest(template = "arena", batch = "naturalStoneDeep")
    public static void theDeeperLayersNeedBetterTools(GameTestHelper h) {
        run(h, p -> {
            Block mid = NaturalStone.MID_ROUGH_STONE.get();
            Block deep = BtcfBlocks.get("deep_strata_rough_stone");
            h.setBlock(P, Blocks.DEEPSLATE);
            mine(h, p, new ItemStack(Items.STONE_PICKAXE));
            // a too-weak pickaxe breaks the rock for nothing; with the pickaxe ladder on it leaves the rock standing
            h.assertBlockPresent(LadderRules.active() ? Blocks.DEEPSLATE : Blocks.AIR, P);

            sweep(h);
            h.setBlock(P, Blocks.DEEPSLATE);
            mine(h, p, new ItemStack(Items.IRON_PICKAXE));
            rough(h, mid, 4, "iron pick on deepslate");
            got(h, "deepslate_piece", 3, "iron pick on deepslate");

            sweep(h);
            h.setBlock(P, Blocks.DEEPSLATE);
            mine(h, p, tool("iron_chisel"));
            rough(h, mid, 2, "iron chisel on deepslate");
            got(h, "deepslate_brick_piece", 1, "iron chisel on deepslate");

            sweep(h);
            h.setBlock(P, BtcfBlocks.get("deep_strata_stone"));
            mine(h, p, new ItemStack(Items.IRON_PICKAXE));
            h.assertBlockPresent(LadderRules.active() ? BtcfBlocks.get("deep_strata_stone") : Blocks.AIR, P);

            sweep(h);
            h.setBlock(P, BtcfBlocks.get("deep_strata_stone"));
            mine(h, p, new ItemStack(Items.DIAMOND_PICKAXE));
            rough(h, deep, 4, "diamond pick on deep stone");
            got(h, "deep_strata_stone_piece", 3, "diamond pick on deep stone");
        });
    }

    @GameTest(template = "arena", batch = "naturalStoneOther")
    public static void silkTouchAndTheClassicModeDoNotLeaveRoughStone(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var before = DifficultyData.current(server);
        run(h, p -> {
            h.setBlock(P, Blocks.STONE);
            ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
            silk.enchant(Enchantments.SILK_TOUCH, 1);
            mine(h, p, silk);
            h.assertBlockPresent(Blocks.AIR, P);
            got(h, "stone_piece", 0, "silk touch");

            sweep(h);
            h.setBlock(P, Blocks.STONE);
            try {
                DifficultyData.get(server).set(DifficultyModes.get().byId("btw:classic"));
                mine(h, p, new ItemStack(Items.STONE_PICKAXE));
            } finally {
                DifficultyData.get(server).set(before);
            }
            h.assertBlockPresent(Blocks.AIR, P);
            got(h, "loose_cobblestone", 1, "classic stone pick");
            got(h, "stone_piece", 1, "classic stone pick");
            got(h, "gravel_pile", 1, "classic stone pick");
        });
    }

    /** BTW: a broken anvil gives seven metal fragments; only silk touch moves it whole. */
    @GameTest(template = "arena", batch = "brokenAnvil")
    public static void aBrokenAnvilDropsMetalFragments(GameTestHelper h) {
        run(h, p -> {
            for (Block anvil : new Block[] {Blocks.ANVIL, Blocks.DAMAGED_ANVIL}) {
                h.setBlock(P.below(), Blocks.BEDROCK);
                h.setBlock(P, anvil);
                mine(h, p, new ItemStack(Items.IRON_PICKAXE));
                h.assertBlockPresent(Blocks.AIR, P);
                got(h, "metal_fragment", 7, "a broken " + anvil.getName().getString());
                h.assertTrue(items(h, anvil.asItem()) == 0, "the anvil itself is gone");
                sweep(h);

                h.setBlock(P, anvil);
                ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
                silk.enchant(Enchantments.SILK_TOUCH, 1);
                mine(h, p, silk);
                h.assertTrue(items(h, anvil.asItem()) == 1, "silk touch keeps the anvil");
                got(h, "metal_fragment", 0, "silk touch");
                sweep(h);
            }
        });
    }
}
