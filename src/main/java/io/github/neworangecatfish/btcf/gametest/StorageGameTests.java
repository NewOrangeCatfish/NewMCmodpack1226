package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.storage.BasketBlock;
import io.github.neworangecatfish.btcf.storage.HamperBlock;
import io.github.neworangecatfish.btcf.storage.HamperBlockEntity;
import io.github.neworangecatfish.btcf.storage.StorageBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the storage blocks (hamper, wicker basket, bark boxes). They use the 7x7x7 `arena` template. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class StorageGameTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static void place(GameTestHelper h, String name, BlockPos rel) {
        h.setBlock(rel.below(), Blocks.STONE);
        Block b = BtcfBlocks.get(name);
        h.setBlock(rel, b.defaultBlockState());
    }

    private static BlockHitResult click(GameTestHelper h, BlockPos rel, Direction face, double fx, double fz) {
        BlockPos abs = h.absolutePos(rel);
        return new BlockHitResult(new Vec3(abs.getX() + fx, abs.getY() + 0.5, abs.getZ() + fz), face, abs, false);
    }

    private static void use(GameTestHelper h, Player p, BlockPos rel, BlockHitResult hit) {
        BlockPos abs = h.absolutePos(rel);
        BlockState st = h.getLevel().getBlockState(abs);
        st.use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
    }

    private static Player player(GameTestHelper h, ItemStack held) {
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    private static long itemEntities(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(8)).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    // ---------------------------------------------------------------- hamper
    @GameTest(template = "arena")
    public static void hamperHasNineSlotsAndKeepsThemInNbt(GameTestHelper h) {
        place(h, "hamper", AT);
        HamperBlockEntity be = (HamperBlockEntity) h.getBlockEntity(AT);
        h.assertTrue(be.getContainerSize() == 9, "hamper size 9");
        be.setItem(0, new ItemStack(Items.APPLE, 5));
        be.setItem(8, new ItemStack(Items.BREAD, 64));
        CompoundTag tag = be.saveWithoutMetadata();
        HamperBlockEntity copy = new HamperBlockEntity(be.getType(), h.absolutePos(AT), be.getBlockState());
        copy.load(tag);
        h.assertTrue(copy.getItem(0).is(Items.APPLE) && copy.getItem(0).getCount() == 5, "slot 0 round trip");
        h.assertTrue(copy.getItem(8).is(Items.BREAD) && copy.getItem(8).getCount() == 64, "slot 8 round trip");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void hamperComparatorAndOpening(GameTestHelper h) {
        place(h, "hamper", AT);
        HamperBlockEntity be = (HamperBlockEntity) h.getBlockEntity(AT);
        h.assertTrue(be.comparatorSignal() == 0, "empty hamper gives 0");
        for (int i = 0; i < 9; i++) be.setItem(i, new ItemStack(Items.STONE, 64));
        h.assertTrue(be.comparatorSignal() == 15, "full hamper gives 15");
        // the menu is a one-row chest menu on the hamper itself (the mock player is no ServerPlayer, so no screen opens)
        Player p = player(h, ItemStack.EMPTY);
        var menu = be.createMenu(1, p.getInventory(), p);
        h.assertTrue(menu instanceof net.minecraft.world.inventory.ChestMenu m && m.getContainer() == be && m.getRowCount() == 1, "one-row menu on the hamper");
        h.assertTrue(HamperBlock.canOpen(h.getLevel(), h.absolutePos(AT)), "open air above: it opens");
        h.setBlock(AT.above(), Blocks.STONE);
        h.assertTrue(!HamperBlock.canOpen(h.getLevel(), h.absolutePos(AT)), "a solid block above keeps it shut");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void hamperEjectsContentsAndBreaksWithoutFloor(GameTestHelper h) {
        place(h, "hamper", AT);
        HamperBlockEntity be = (HamperBlockEntity) h.getBlockEntity(AT);
        be.setItem(3, new ItemStack(Items.IRON_INGOT, 7));
        h.setBlock(AT.below(), Blocks.AIR); // support goes: neighbour update destroys it
        h.runAfterDelay(2, () -> {
            h.assertTrue(h.getBlockState(AT).isAir(), "hamper without a floor breaks");
            h.assertTrue(itemEntities(h) >= 7, "contents dropped");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- wicker basket
    @GameTest(template = "arena")
    public static void basketOpensStoresAndTakes(GameTestHelper h) {
        place(h, "wicker_basket", AT);
        Player p = player(h, new ItemStack(Items.COAL, 10));
        h.assertTrue(!h.getBlockState(AT).getValue(BasketBlock.OPEN), "starts closed");
        use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0));
        h.assertTrue(h.getBlockState(AT).getValue(BasketBlock.OPEN), "right click opens");
        // side click: first free slot
        use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0));
        StorageBlockEntity be = (StorageBlockEntity) h.getBlockEntity(AT);
        h.assertTrue(be.get(0).is(Items.COAL) && be.get(0).getCount() == 10, "stack went into slot 0");
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "hand emptied");
        // top click on the far quarter (x half, z half = slot 3)
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT, 3));
        use(h, p, AT, click(h, AT, Direction.UP, 0.75, 0.75));
        h.assertTrue(be.get(3).is(Items.IRON_INGOT) && be.get(3).getCount() == 3, "top click stores into the clicked quarter");
        // empty hand on the top takes that quarter back
        use(h, p, AT, click(h, AT, Direction.UP, 0.75, 0.75));
        h.assertTrue(be.get(3).isEmpty() && p.getInventory().countItem(Items.IRON_INGOT) == 3, "top click with an empty hand takes it");
        // empty hand on a side takes the last filled slot (the iron went into the selected slot, so empty the inventory first)
        p.getInventory().clearContent();
        use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0));
        h.assertTrue(be.isEmpty() && p.getInventory().countItem(Items.COAL) == 10, "side click takes the last stack");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void basketFullFlagAndComparator(GameTestHelper h) {
        place(h, "wicker_basket", AT);
        h.setBlock(AT, h.getBlockState(AT).setValue(BasketBlock.OPEN, true));
        Player p = player(h, ItemStack.EMPTY);
        StorageBlockEntity be = (StorageBlockEntity) h.getBlockEntity(AT);
        be.set(0, new ItemStack(Items.STONE, 64));
        h.assertTrue(be.comparatorSignal() == 1 + (int) (14 * 0.25F), "one full stack of four = 4");
        for (int i = 1; i < 4; i++) be.set(i, new ItemStack(Items.STONE, 64));
        h.assertTrue(be.comparatorSignal() == 15, "four full stacks = 15");
        // a use refreshes the lid state: nothing in hand, side click takes a stack, HAS_CONTENTS follows isFull
        use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0));
        h.assertTrue(!be.isFull() && !h.getBlockState(AT).getValue(BasketBlock.HAS_CONTENTS), "taking one clears the full flag");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 1));
        use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0));
        h.assertTrue(be.isFull() && h.getBlockState(AT).getValue(BasketBlock.HAS_CONTENTS), "refilling sets the full flag");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void basketSneakClosesAndBreakEjects(GameTestHelper h) {
        place(h, "wicker_basket", AT);
        h.setBlock(AT, h.getBlockState(AT).setValue(BasketBlock.OPEN, true));
        StorageBlockEntity be = (StorageBlockEntity) h.getBlockEntity(AT);
        be.set(1, new ItemStack(Items.WHEAT, 9));
        Player p = player(h, ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        use(h, p, AT, click(h, AT, Direction.UP, 0.25, 0.75));
        h.assertTrue(!h.getBlockState(AT).getValue(BasketBlock.OPEN), "sneak + empty hand closes the lid");
        h.getLevel().destroyBlock(h.absolutePos(AT), false);
        h.assertTrue(itemEntities(h) >= 9, "contents dropped on break");
        h.succeed();
    }

    // ---------------------------------------------------------------- bark box
    @GameTest(template = "arena")
    public static void barkBoxHoldsOneStack(GameTestHelper h) {
        for (String n : List.of("oak_bark_box", "spruce_bark_box", "birch_bark_box", "jungle_bark_box")) {
            place(h, n, AT);
            Player p = player(h, new ItemStack(Items.GOLD_INGOT, 20));
            use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0)); // opens
            h.assertTrue(h.getBlockState(AT).getValue(BasketBlock.OPEN), n + " opens");
            use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0)); // stores
            StorageBlockEntity be = (StorageBlockEntity) h.getBlockEntity(AT);
            h.assertTrue(be.get(0).is(Items.GOLD_INGOT) && be.get(0).getCount() == 20, n + " stored the stack");
            h.assertTrue(h.getBlockState(AT).getValue(BasketBlock.HAS_CONTENTS), n + " shows contents");
            h.assertTrue(be.comparatorSignal() == 1 + (int) (14 * (20F / 64F)), n + " comparator " + be.comparatorSignal());
            use(h, p, AT, click(h, AT, Direction.NORTH, 0.5, 0.0)); // takes it back
            h.assertTrue(be.isEmpty() && p.getInventory().countItem(Items.GOLD_INGOT) == 20, n + " gave the stack back");
            h.assertTrue(!h.getBlockState(AT).getValue(BasketBlock.HAS_CONTENTS), n + " cleared contents flag");
        }
        h.succeed();
    }
}
