package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.log.ChewedLogBlock;
import io.github.neworangecatfish.btcf.log.LogChewing;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Owner playtest 2: the woods 1.7 to 1.20 added must follow the BTW wood rules (chew by hand, planks only by saw or axe), and
 * pumpkins need an axe. Own batch: these tests change blocks only in their own arena and never touch time or mobs.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModernWoodGameTests {
    private static final String BATCH = "modern_woods";
    private static final List<Block> LOGS = List.of(Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG, Blocks.MANGROVE_LOG, Blocks.CHERRY_LOG);
    private static final List<String> WOODS = List.of("acacia", "dark_oak", "mangrove", "cherry");

    private static boolean breakWith(GameTestHelper h, BlockPos rel, ItemStack tool) {
        Player player = h.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        BlockPos pos = h.absolutePos(rel);
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(h.getLevel(), pos, h.getLevel().getBlockState(pos), player);
        LogChewing.onBreak(ev);
        return ev.isCanceled();
    }

    private static Item btcf(String name) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, name));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void modernLogsHitByHandBecomeChewedLogsOfTheirOwnWood(GameTestHelper h) {
        for (int i = 0; i < LOGS.size(); i++) {
            BlockPos rel = new BlockPos(1, 1, 1);
            String w = WOODS.get(i);
            h.setBlock(rel, LOGS.get(i).defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), w + ": breaking a log by hand is cancelled (it chews)");
            BlockState s = h.getBlockState(rel);
            h.assertTrue(s.getBlock() == LogChewing.logBlock(w + "_chewed_log"), w + ": a chewed log of its own wood, was " + s);
            h.assertTrue(s.getValue(ChewedLogBlock.AXIS) == Direction.Axis.Z, w + ": axis kept");
            List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2));
            h.assertTrue(drops.stream().anyMatch(d -> d.getItem().getItem() == btcf(w + "_bark")), w + ": its own bark was ejected");
            h.assertTrue(drops.stream().noneMatch(d -> d.getItem().getItem() == LOGS.get(WOODS.indexOf(w)).asItem()), w + ": no full log");
            drops.forEach(ItemEntity::discard);
            h.setBlock(rel, LOGS.get(i).defaultBlockState());
            h.assertTrue(!breakWith(h, rel, new ItemStack(Items.IRON_AXE)), w + ": an axe still fells the log");
            h.setBlock(rel, Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void modernChewedLogEndsAsASpikeThatGivesSawDust(GameTestHelper h) {
        BlockPos rel = new BlockPos(1, 1, 1);
        h.setBlock(rel, LogChewing.logBlock("acacia_chewed_log").defaultBlockState());
        h.setBlock(rel.below(), Blocks.ACACIA_LOG); // joined below, open above
        for (int step = 1; step <= 3; step++) {
            h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "chewed acacia log break is converted");
        }
        h.assertTrue(h.getBlockState(rel).getBlock() == LogChewing.logBlock("acacia_log_spike"), "it ended as an acacia log spike");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noCraftingRecipeTurnsAModernLogIntoPlanks(GameTestHelper h) {
        List<Item> planks = List.of(Items.ACACIA_PLANKS, Items.DARK_OAK_PLANKS, Items.MANGROVE_PLANKS, Items.CHERRY_PLANKS,
                Items.CRIMSON_PLANKS, Items.WARPED_PLANKS, Items.BAMBOO_PLANKS);
        for (Recipe<?> r : h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack out = r.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(!planks.contains(out.getItem()), "a crafting recipe still makes " + out.getItem() + ": " + r.getId());
        }
        for (String w : List.of("acacia", "dark_oak", "mangrove", "cherry", "crimson", "warped", "bamboo")) {
            h.assertTrue(h.getLevel().getRecipeManager().byKey(new ResourceLocation(BtcfInfo.MOD_ID, "modern_" + w + "_saw_planks")).isPresent(), w + ": a saw recipe exists");
            h.assertTrue(h.getLevel().getRecipeManager().byKey(new ResourceLocation(BtcfInfo.MOD_ID, "modern_" + w + "_chop_planks")).isPresent(), w + ": an axe chopping recipe exists");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPumpkinOnlyDropsToAnAxeAndShearsCarveTheFreshOne(GameTestHelper h) {
        BlockPos rel = new BlockPos(1, 1, 1);
        h.setBlock(rel, Blocks.PUMPKIN);
        BlockPos abs = h.absolutePos(rel);
        BlockState pumpkin = h.getBlockState(rel);
        h.assertTrue(Block.getDrops(pumpkin, h.getLevel(), abs, null, null, ItemStack.EMPTY).isEmpty(), "a pumpkin broken by hand drops nothing");
        h.assertTrue(Block.getDrops(pumpkin, h.getLevel(), abs, null, null, new ItemStack(Items.STONE_AXE)).stream()
                .anyMatch(s -> s.is(Items.PUMPKIN)), "a stone axe harvests the pumpkin");
        h.assertTrue(Block.getDrops(pumpkin, h.getLevel(), abs, null, null, new ItemStack(Items.IRON_AXE)).stream()
                .anyMatch(s -> s.is(Items.PUMPKIN)), "an iron axe harvests the pumpkin");
        h.setBlock(rel, BtcfBlocks.get("fresh_pumpkin"));
        BlockState fresh = h.getBlockState(rel);
        h.assertTrue(Block.getDrops(fresh, h.getLevel(), abs, null, null, ItemStack.EMPTY).isEmpty(), "a fresh pumpkin by hand drops nothing");
        h.assertTrue(!Block.getDrops(fresh, h.getLevel(), abs, null, null, new ItemStack(Items.IRON_AXE)).isEmpty(), "an axe harvests a fresh pumpkin");
        Player p = h.makeMockPlayer();
        ItemStack shears = new ItemStack(Items.SHEARS);
        p.setItemInHand(InteractionHand.MAIN_HAND, shears);
        fresh.use(h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
        h.assertTrue(h.getBlockState(rel).getBlock() == BtcfBlocks.get("carved_pumpkin"), "shears carve the fresh pumpkin");
        h.assertTrue(shears.getDamageValue() == 1, "the shears took one damage");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).stream()
                .anyMatch(e -> e.getItem().is(Items.PUMPKIN_SEEDS)), "pumpkin seeds dropped");
        h.succeed();
    }
}
