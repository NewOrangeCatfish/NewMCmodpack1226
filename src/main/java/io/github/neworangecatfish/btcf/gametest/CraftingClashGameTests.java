package io.github.neworangecatfish.btcf.gametest;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

/** No two recipes may claim the same crafting or Soulforge grid ({@link CraftingClashes}). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CraftingClashGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** The grids that had two answers give the one that was meant, and what moved can still be made. */
    @GameTest(template = "empty", batch = "craftingClashGrids")
    public static void sharedGridsAreSettled(GameTestHelper h) {
        String s = "minecraft:stick";
        String spruce = "minecraft:spruce_planks";
        String oak = "minecraft:oak_planks";
        // BTW keeps the plain grid; the per-wood item moved or is left alone
        gives(h, "btcf:spruce_wall", 6, spruce, spruce, spruce, spruce, spruce, spruce, "", "", "");
        gives(h, "minecraft:spruce_trapdoor", 1, spruce, spruce, s, spruce, spruce, s, "", "", "");
        gives(h, "minecraft:oak_trapdoor", 1, oak, oak, s, oak, oak, s, "", "", "");
        gives(h, "minecraft:spruce_fence_gate", 1, s, spruce, s, s, spruce, s, "", "", "");
        gives(h, "minecraft:oak_fence_gate", 1, s, spruce, s, s, oak, s, "", "", "");
        gives(h, "minecraft:birch_boat", 1, "minecraft:birch_planks", "", "minecraft:birch_planks", "minecraft:birch_planks",
                "minecraft:birch_planks", "minecraft:birch_planks", "", "", "");
        gives(h, "minecraft:stick", 2, spruce, "", "", "", "", "", "", "", "");
        gives(h, "minecraft:spruce_button", 1, "btcf:spruce_corner", "", "", "minecraft:redstone", "", "", "", "", "");
        // two pointed sticks are knitting needles, not one repaired stick
        gives(h, "btcf:knitting_needles", 1, "btcf:pointy_stick", "btcf:pointy_stick", "", "", "", "", "", "", "");
        // one rope is hemp again, never nine ropes
        gives(h, "btcf:hemp_fibers", 6, "btcf:rope", "", "", "", "", "", "", "", "");
        // a second copy of a vanilla item: made from BTW's, and back
        gives(h, "minecraft:stone_brick_wall", 1, "btcf:stone_brick_wall", "", "", "", "", "", "", "", "");
        gives(h, "btcf:iron_nugget", 9, "minecraft:iron_ingot", "", "", "", "", "", "", "", "");
        String brick = "minecraft:brick";
        gives(h, "btcf:loose_brick_slab", 1, "", brick, "", brick, "", brick, "", brick, "");
        gives(h, "minecraft:decorated_pot", 1, brick, "", brick, brick, brick, brick, "", "", "");
        String sherd = "minecraft:angler_pottery_sherd";
        gives(h, "minecraft:decorated_pot", 1, "", sherd, "", brick, "", brick, "", brick, "");
        h.succeed();
    }

    private static void gives(GameTestHelper h, String result, int count, String... cells) {
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, 3, 3);
        for (int i = 0; i < cells.length; i++) {
            if (!cells[i].isEmpty()) {
                grid.setItem(i, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(cells[i]))));
            }
        }
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel());
        ItemStack out = recipe.map(r -> r.assemble(grid, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        String got = out.isEmpty() ? "nothing" : ForgeRegistries.ITEMS.getKey(out.getItem()) + " x" + out.getCount();
        h.assertTrue(got.equals(result + " x" + count), "wanted " + result + " x" + count + " from " + String.join(",", cells) + ", got " + got);
    }

    @GameTest(template = "empty", batch = "craftingClashes", timeoutTicks = 400)
    public static void everyRecipeHasAGridOfItsOwn(GameTestHelper h) {
        CraftingClashes.Report report = CraftingClashes.check(h.getLevel());
        List<String> lines = report.lines();
        LOGGER.info("[clash] {} crafting recipes, {} grids tried, {} problems", report.recipes, report.grids, lines.size());
        lines.forEach(l -> LOGGER.info("[clash] {}", l));
        h.assertTrue(report.recipes > 500, "only " + report.recipes + " crafting recipes were seen");
        h.assertTrue(lines.isEmpty(), lines.size() + " recipe clashes, see the [clash] lines in the log: " + (lines.isEmpty() ? "" : lines.get(0)));
        h.succeed();
    }
}
