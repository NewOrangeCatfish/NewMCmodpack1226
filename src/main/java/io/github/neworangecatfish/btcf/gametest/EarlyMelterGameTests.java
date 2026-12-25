package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An iron pickaxe head before the Nether (owner, 2026-12-25): grout cooks in the brick oven, the melter is built without
 * glass, burns coal in a seared heater and casts the head. Without Tinkers every test passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class EarlyMelterGameTests {
    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("no item " + id);
        }
        return item;
    }

    /** Cooks one {@code in} in a lit brick oven and returns what comes out. */
    private static ItemStack bake(GameTestHelper h, ItemStack in) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, HeatRegistry.OVEN.get());
        OvenBlockEntity oven = (OvenBlockEntity) h.getBlockEntity(pos);
        oven.setItem(OvenBlockEntity.INPUT, in);
        oven.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL, 64));
        BlockPos abs = h.absolutePos(pos);
        for (int i = 0; i < 20000 && oven.getItem(OvenBlockEntity.OUTPUT).isEmpty(); i++) {
            oven.tickOnce(h.getLevel(), abs);
            if (!oven.lit()) {
                oven.ignite();
            }
        }
        ItemStack out = oven.getItem(OvenBlockEntity.OUTPUT).copy();
        oven.clearContent();
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        return out;
    }

    @GameTest(template = "empty", batch = "earlyMelterOven")
    public static void theBrickOvenCooksGrout(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        ItemStack brick = bake(h, new ItemStack(item("tconstruct:grout")));
        h.assertTrue(brick.is(item("tconstruct:seared_brick")) && brick.getCount() == 1, "one grout gave " + brick);
        ItemStack block = bake(h, new ItemStack(item(BtcfInfo.MOD_ID + ":grout_block")));
        h.assertTrue(block.is(item("tconstruct:seared_bricks")) && block.getCount() == 1, "a grout block gave " + block);
        h.succeed();
    }

    private static IItemHandler items(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(
                () -> new net.minecraft.gametest.framework.GameTestAssertException("no items at " + pos));
    }

    private static int melted(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos).getCapability(ForgeCapabilities.FLUID_HANDLER)
                .map(f -> f.getFluidInTank(0).getAmount()).orElse(-1);
    }

    @GameTest(template = "empty", batch = "earlyMelterCast", timeoutTicks = 4000)
    public static void aCoalFiredMelterCastsAnIronPickaxeHead(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos heater = new BlockPos(0, 1, 1);
        BlockPos melter = new BlockPos(0, 2, 1);
        BlockPos table = new BlockPos(1, 1, 1);
        BlockPos faucet = new BlockPos(1, 2, 1);
        h.setBlock(heater, block("tconstruct:seared_heater"));
        h.setBlock(melter, block("tconstruct:seared_melter"));
        h.setBlock(table, block("tconstruct:seared_table"));
        // the faucet hangs on the melter's side: it faces away from what it drains
        Direction away = Direction.getNearest(h.absolutePos(faucet).getX() - h.absolutePos(melter).getX(), 0,
                h.absolutePos(faucet).getZ() - h.absolutePos(melter).getZ());
        h.setBlock(faucet, facing(block("tconstruct:seared_faucet"), away));
        h.assertTrue(items(h, heater).insertItem(0, new ItemStack(Items.COAL, 16), false).isEmpty(), "the heater refused coal");
        IItemHandler in = items(h, melter);
        for (int slot = 0; slot < 2; slot++) {
            h.assertTrue(in.insertItem(slot, new ItemStack(Items.IRON_INGOT), false).isEmpty(), "the melter refused iron");
        }
        h.assertTrue(items(h, table).insertItem(0, new ItemStack(item("tconstruct:pick_head_sand_cast")), false).isEmpty(),
                "the casting table refused the sand cast");
        boolean[] poured = {false};
        h.succeedWhen(() -> {
            if (!poured[0]) {
                h.assertTrue(melted(h, melter) >= 180, "molten iron so far: " + melted(h, melter));
                BlockPos abs = h.absolutePos(faucet);
                var player = h.makeMockPlayer();
                h.getLevel().getBlockState(abs).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
                poured[0] = true;
            }
            IItemHandler out = items(h, table);
            ItemStack head = ItemStack.EMPTY;
            for (int slot = 0; slot < out.getSlots(); slot++) {
                if (out.getStackInSlot(slot).is(item("tconstruct:pick_head"))) {
                    head = out.getStackInSlot(slot);
                }
            }
            h.assertTrue(!head.isEmpty(), "no pickaxe head yet");
            h.assertTrue(head.getTag() != null && head.getTag().getString("Material").startsWith("tconstruct:iron"),
                    "the head is not iron: " + head.getTag());
        });
    }

    /** The faucet has a "facing" of its own, not the shared vanilla one. */
    private static BlockState facing(BlockState state, Direction direction) {
        var property = (DirectionProperty) state.getBlock().getStateDefinition().getProperty("facing");
        return state.setValue(property, direction);
    }

    private static BlockState block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id)).defaultBlockState();
    }
}
