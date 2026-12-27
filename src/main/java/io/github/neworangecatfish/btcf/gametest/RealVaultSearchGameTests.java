package io.github.neworangecatfish.btcf.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.simibubi.create.foundation.item.ItemHelper;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Create's search of a vault, chest or barrel gives the same items and leaves the same contents as its search of a plain
 * item store holding the same things. OAT's {@code create.vaultsearch} shortcut applies to the first and not to the second,
 * so a run with OAT ({@code WITH_OAT=1 REAL_MODS=create}) shows that the shortcut changes nothing. Without Create it passes
 * at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RealVaultSearchGameTests {
    private static final String ROOM = "machine_room";

    @GameTest(template = ROOM, timeoutTicks = 100, batch = "vaultsearch")
    public static void createStorageSearchTakesTheSameItems(GameTestHelper h) {
        if (!RealModTestSupport.create()) {
            h.succeed();
            return;
        }
        MachineTestSupport.floor(h);
        // Three vault blocks in a row join into one; a barrel; and two chest halves that make a double chest.
        BlockState vault = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "item_vault")).defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X);
        for (int x = 2; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 2, 2), vault);
        }
        h.setBlock(new BlockPos(2, 2, 4), Blocks.BARREL);
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        h.setBlock(new BlockPos(4, 2, 5), chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
        h.setBlock(new BlockPos(5, 2, 5), chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        h.startSequence().thenIdle(10).thenExecute(() -> {
            if (ModList.get().isLoaded("oat")) {
                boolean patched = java.util.Arrays.stream(ItemHelper.class.getDeclaredMethods())
                        .anyMatch(m -> m.getName().endsWith("oat$lookBeforeCopying"));
                h.assertTrue(patched, "OAT is loaded but its create.vaultsearch shortcut is not in Create's search");
            }
            compare(h, "vault", handler(h, new BlockPos(2, 2, 2)), 60, 1);
            compare(h, "barrel", handler(h, new BlockPos(2, 2, 4)), 27, 2);
            compare(h, "double chest", handler(h, new BlockPos(4, 2, 5)), 54, 3);
        }).thenSucceed();
    }

    private static IItemHandler handler(GameTestHelper h, BlockPos at) {
        return h.getBlockEntity(at).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new);
    }

    /** Random contents, filters, amounts and modes: the same answer and the same contents afterwards, every time. */
    private static void compare(GameTestHelper h, String what, IItemHandler real, int slots, long seed) {
        h.assertTrue(real.getSlots() == slots, what + " has " + real.getSlots() + " slots, not " + slots);
        Random random = new Random(seed);
        ItemStackHandler mirror = new ItemStackHandler(slots);
        List<Predicate<ItemStack>> filters = List.of(s -> true, s -> s.is(Items.COBBLESTONE), s -> s.is(Items.IRON_INGOT),
                s -> s.is(Items.IRON_PICKAXE), s -> s.hasCustomHoverName(), s -> s.is(Items.DIAMOND));
        for (int round = 0; round < 600; round++) {
            if (round % 25 == 0) {
                for (int i = 0; i < slots; i++) {
                    real.extractItem(i, 64, false);
                    mirror.setStackInSlot(i, ItemStack.EMPTY);
                    ItemStack put = stack(random);
                    real.insertItem(i, put.copy(), false);
                    mirror.setStackInSlot(i, put);
                }
            }
            Predicate<ItemStack> filter = filters.get(random.nextInt(filters.size()));
            ItemHelper.ExtractionCountMode mode = random.nextBoolean() ? ItemHelper.ExtractionCountMode.UPTO
                    : ItemHelper.ExtractionCountMode.EXACTLY;
            int amount = 1 + random.nextInt(130);
            boolean simulate = random.nextInt(4) == 0;
            ItemStack got = ItemHelper.extract(real, filter, mode, amount, simulate);
            ItemStack expected = ItemHelper.extract(mirror, filter, mode, amount, simulate);
            h.assertTrue(ItemStack.matches(got, expected), what + ", round " + round + ": took " + got + " " + got.getTag()
                    + ", expected " + expected + " " + expected.getTag());
            List<String> different = new ArrayList<>();
            for (int i = 0; i < slots; i++) {
                if (!ItemStack.matches(real.getStackInSlot(i), mirror.getStackInSlot(i))) {
                    different.add(i + ": " + real.getStackInSlot(i) + " instead of " + mirror.getStackInSlot(i));
                }
            }
            h.assertTrue(different.isEmpty(), what + ", round " + round + " left other contents: " + different);
        }
    }

    private static ItemStack stack(Random random) {
        ItemStack s = switch (random.nextInt(8)) {
            case 0, 1, 2 -> ItemStack.EMPTY;
            case 3 -> new ItemStack(Items.COBBLESTONE, 1 + random.nextInt(64));
            case 4 -> new ItemStack(Items.IRON_INGOT, 1 + random.nextInt(64));
            case 5 -> new ItemStack(Items.IRON_PICKAXE);
            default -> new ItemStack(Items.DIRT, 1 + random.nextInt(64));
        };
        if (!s.isEmpty() && random.nextInt(6) == 0) {
            s.setHoverName(Component.literal("named " + random.nextInt(2)));
        }
        return s;
    }
}
