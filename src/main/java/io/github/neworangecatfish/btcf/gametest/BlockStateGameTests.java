package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterBlockEntity;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** What block entities keep through a save, the machine screens, and a few small rules of BTW blocks. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlockStateGameTests {

    /** Every btcf block that holds items: what is put in is still there after the block entity is saved and read back. */
    @GameTest(template = "arena", batch = "be_save")
    public static void everyContainerBlockKeepsItsItemsThroughSaveAndLoad(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 3, 3);
        List<String> checked = new ArrayList<>();
        List<String> lost = new ArrayList<>();
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            var id = ForgeRegistries.BLOCKS.getKey(block);
            if (!id.getNamespace().equals(BtcfInfo.MOD_ID) || !(block instanceof EntityBlock)) continue;
            BlockPos abs = h.absolutePos(at);
            BlockEntity be = ((EntityBlock) block).newBlockEntity(abs, block.defaultBlockState());
            if (!(be instanceof Container c) || c.getContainerSize() == 0) continue;
            for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, new ItemStack(Items.STICK, 1 + i % 5));
            List<String> before = new ArrayList<>();
            for (int i = 0; i < c.getContainerSize(); i++) before.add(c.getItem(i).toString());
            CompoundTag tag = be.saveWithFullMetadata();
            BlockEntity again = BlockEntity.loadStatic(abs, block.defaultBlockState(), tag);
            List<String> after = new ArrayList<>();
            if (again instanceof Container d) for (int i = 0; i < d.getContainerSize(); i++) after.add(d.getItem(i).toString());
            checked.add(id.getPath());
            if (!before.equals(after)) lost.add(id.getPath() + ": " + before + " became " + after);
        }
        h.assertTrue(lost.isEmpty(), "items lost: " + lost);
        h.assertTrue(checked.size() >= 8, "checked " + checked);
        h.succeed();
    }

    private static int count(AbstractContainerMenu menu, Item item, int from, int to) {
        int n = 0;
        for (int i = from; i < to; i++) if (menu.slots.get(i).getItem().is(item)) n += menu.slots.get(i).getItem().getCount();
        return n;
    }

    /** Mill stone, block dispenser and hopper: right click opens them, shift click goes in and out, the count holds. */
    @GameTest(template = "arena", batch = "menu_machines")
    public static void machineScreensMoveStacksBothWays(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(3, 1, 0));
        int z = 0;
        for (Block block : List.of(MachineRegistry.MILLSTONE.get(), MachineRegistry.BLOCK_DISPENSER.get(), MachineRegistry.HOPPER.get())) {
            BlockPos at = new BlockPos(3, 2, z += 2);
            h.setBlock(at, block);
            p.closeContainer();
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 37));
            BlockPos abs = h.absolutePos(at);
            p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            AbstractContainerMenu menu = p.containerMenu;
            h.assertTrue(menu != p.inventoryMenu, "right click opens " + block);
            int all = menu.slots.size();
            int inside = all - 36;
            int from = -1;
            for (int i = inside; i < all; i++) if (menu.slots.get(i).getItem().is(Items.COBBLESTONE)) from = i;
            menu.quickMoveStack(p, from);
            int in = count(menu, Items.COBBLESTONE, 0, inside);
            h.assertTrue(in > 0 && in + count(menu, Items.COBBLESTONE, inside, all) == 37, block + " took " + in + " of 37, nothing lost");
            for (int i = 0; i < inside; i++) if (menu.slots.get(i).hasItem()) menu.quickMoveStack(p, i);
            h.assertTrue(count(menu, Items.COBBLESTONE, 0, inside) == 0 && count(menu, Items.COBBLESTONE, inside, all) == 37,
                    block + " gave back " + count(menu, Items.COBBLESTONE, inside, all));
        }
        p.closeContainer();
        succeed(h, p);
    }

    /** BTW: sugar cane does not grow in the End. */
    @GameTest(template = "empty", batch = "cane_end")
    public static void sugarCaneDoesNotGrowInTheEnd(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "the test server has an End");
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        h.assertTrue(ForgeHooks.onCropsGrowPre(h.getLevel(), at, Blocks.SUGAR_CANE.defaultBlockState(), true), "grows in the Overworld");
        h.assertTrue(!ForgeHooks.onCropsGrowPre(end, at, Blocks.SUGAR_CANE.defaultBlockState(), true), "not in the End");
        h.assertTrue(ForgeHooks.onCropsGrowPre(end, at, Blocks.CACTUS.defaultBlockState(), true), "cactus is not affected");
        h.succeed();
    }

    /** The candles light for a player within 4.5 blocks and go out when the player leaves (the flames themselves are client looks). */
    @GameTest(template = "arena", batch = "enchanter_candles")
    public static void infernalEnchanterCandlesLightForANearbyPlayer(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at, BtcfBlocks.get("infernal_enchanter"));
        h.assertTrue(h.getBlockEntity(at) instanceof InfernalEnchanterBlockEntity, "has its block entity");
        InfernalEnchanterBlockEntity be = (InfernalEnchanterBlockEntity) h.getBlockEntity(at);
        BlockPos abs = h.absolutePos(at);
        ServerPlayer p = join(h, new BlockPos(3, 2, 1));
        InfernalEnchanterBlockEntity.clientTick(h.getLevel(), abs, h.getLevel().getBlockState(abs), be);
        h.assertTrue(be.candlesLit(), "lit for a player two blocks away");
        p.teleportTo(p.getX(), p.getY() + 9.0, p.getZ());
        InfernalEnchanterBlockEntity.clientTick(h.getLevel(), abs, h.getLevel().getBlockState(abs), be);
        h.assertTrue(!be.candlesLit(), "out once the player is gone");
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "chicken_seeds", timeoutTicks = 100)
    public static void chickensEatBtwWheatSeeds(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Chicken chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(3, 1, 3));
        h.assertTrue(io.github.neworangecatfish.btcf.mob.AnimalFoods.foodValue(io.github.neworangecatfish.btcf.mob.AnimalSpecies.of(chicken), new ItemStack(BtcfItems.get("wheat_seeds"))) > 0,
                "wheat seeds are chicken food");
        h.succeed();
    }

    /** Gears, hemp fibers and saw dust do nothing by themselves: what matters is that a recipe takes each of them. */
    @GameTest(template = "empty", batch = "plain_ingredients")
    public static void plainBtwIngredientsAreMadeAndUsed(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager().getRecipes();
        var access = h.getLevel().registryAccess();
        for (var item : List.of(io.github.neworangecatfish.btcf.power.PowerRegistry.GEAR,
                io.github.neworangecatfish.btcf.power.PowerRegistry.HEMP_FIBERS, io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST)) {
            String name = item.getId().getPath();
            ItemStack stack = new ItemStack(item.get());
            var used = recipes.stream().filter(r -> r.getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.test(stack))).toList();
            var made = recipes.stream().filter(r -> r.getResultItem(access).is(stack.getItem())).toList();
            h.assertTrue(!made.isEmpty(), "a recipe makes " + name);
            h.assertTrue(!used.isEmpty(), "a recipe uses " + name);
        }
        h.succeed();
    }
}
