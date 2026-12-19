package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.orechunk.OreChunkRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of chisels in crafting, the ore chunk blocks and cocoa beans. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ItemRowsGameTests {
    private static void useOn(GameTestHelper h, Player p, ItemStack stack, BlockPos rel, Direction face) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(rel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false);
        stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void ironChiselLosesOneUseInACraftAndBreaksAtTheEnd(GameTestHelper h) {
        ItemStack chisel = new ItemStack(BtcfItems.get("iron_chisel"));
        h.assertTrue(chisel.getItem().hasCraftingRemainingItem(chisel), "stays in the grid");
        ItemStack left = chisel.getItem().getCraftingRemainingItem(chisel);
        h.assertTrue(left.getItem() == chisel.getItem() && left.getDamageValue() == 1, "one use gone, got " + left.getDamageValue());
        chisel.setDamageValue(chisel.getMaxDamage() - 1);
        h.assertTrue(chisel.getItem().getCraftingRemainingItem(chisel).isEmpty(), "the last use breaks it");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void diamondChiselIsNeverUsedUpAndWoodAndStoneAre(GameTestHelper h) {
        ItemStack d = new ItemStack(BtcfItems.get("diamond_chisel"));
        d.setDamageValue(7);
        ItemStack left = d.getItem().getCraftingRemainingItem(d);
        h.assertTrue(left.getItem() == d.getItem() && left.getDamageValue() == 7, "diamond chisel comes back unchanged");
        for (String n : new String[] {"pointy_stick", "sharp_stone"}) {
            ItemStack s = new ItemStack(BtcfItems.get(n));
            h.assertTrue(!s.getItem().hasCraftingRemainingItem(s), n + " is used up like an ingredient");
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void oreChunkItemsPlaceAsSmallBlocks(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        useOn(h, p, new ItemStack(BtcfItems.get("iron_ore_chunk")), new BlockPos(3, 0, 3), Direction.UP);
        h.assertBlockPresent(OreChunkRegistry.IRON.get(), new BlockPos(3, 1, 3));
        h.setBlock(new BlockPos(5, 0, 3), Blocks.STONE);
        useOn(h, p, new ItemStack(BtcfItems.get("gold_ore_chunk")), new BlockPos(5, 0, 3), Direction.UP);
        h.assertBlockPresent(OreChunkRegistry.GOLD.get(), new BlockPos(5, 1, 3));
        double top = h.getBlockState(new BlockPos(3, 1, 3)).getShape(h.getLevel(), h.absolutePos(new BlockPos(3, 1, 3))).max(Direction.Axis.Y);
        h.assertTrue(Math.abs(top - 0.25) < 1.0E-9, "a quarter block high, got " + top);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void anOreChunkBreaksAndDropsTheItem(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        h.setBlock(new BlockPos(3, 1, 3), OreChunkRegistry.IRON.get());
        h.getLevel().destroyBlock(h.absolutePos(new BlockPos(3, 1, 3)), true);
        List<ItemEntity> d = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(2));
        h.assertTrue(d.size() == 1 && d.get(0).getItem().is(BtcfItems.get("iron_ore_chunk")), "one chunk item, got " + d.size());
        h.succeed();
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void anOreChunkWithoutSupportFallsApart(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        h.setBlock(new BlockPos(3, 1, 3), OreChunkRegistry.GOLD.get());
        h.setBlock(new BlockPos(3, 0, 3), Blocks.AIR);
        h.runAfterDelay(5, () -> {
            h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 3));
            List<ItemEntity> d = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(2));
            h.assertTrue(d.size() == 1 && d.get(0).getItem().is(BtcfItems.get("gold_ore_chunk")), "the chunk dropped, got " + d.size());
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "itemrows")
    public static void cocoaBeansGoOnAJungleLog(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.JUNGLE_LOG);
        useOn(h, p, new ItemStack(BtcfItems.get("cocoa_beans")), new BlockPos(3, 1, 3), Direction.EAST);
        h.assertBlockPresent(Blocks.COCOA, new BlockPos(4, 1, 3));
        h.setBlock(new BlockPos(6, 1, 3), Blocks.OAK_LOG);
        useOn(h, p, new ItemStack(BtcfItems.get("cocoa_beans")), new BlockPos(6, 1, 3), Direction.EAST);
        h.assertBlockPresent(Blocks.AIR, new BlockPos(7, 1, 3));
        h.succeed();
    }
}
