package io.github.neworangecatfish.oat.bench;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/** What the machine scenes of other mods share: 16 copies of one base on a flat world, working or standing idle. */
abstract class MachineScene extends Scenario {
    private static final int SIDE = 4;
    private static final int SPACING_X = 16;
    private static final int SPACING_Z = 18;

    final boolean idle;
    final List<BlockPos> modules = new ArrayList<>();
    private final String name;

    MachineScene(String name, boolean idle) {
        this.name = name;
        this.idle = idle;
    }

    @Override
    final String name() {
        return idle ? name + "idle" : name;
    }

    @Override
    boolean flat() {
        return true;
    }

    @Override
    boolean spawning() {
        return false;
    }

    @Override
    void setUp(MinecraftServer server, ServerPlayer player) {
        super.setUp(server, player);
        ServerLevel level = server.overworld();
        int y = surface(level, 0, 0);
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                modules.add(new BlockPos((i - SIDE / 2) * SPACING_X + 1, y, (j - SIDE / 2) * SPACING_Z + 1));
            }
        }
        modules.forEach(o -> module(server, level, o));
    }

    abstract void module(MinecraftServer server, ServerLevel level, BlockPos origin);

    /** Places a block the way /setblock does, block entity data included, and fails when it did not come out. */
    static void place(MinecraftServer server, BlockPos at, String state) {
        command(server, "setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + state);
        String id = state.split("[\\[{]", 2)[0];
        if (!ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id)).equals(server.overworld().getBlockState(at).getBlock())) {
            throw new IllegalStateException("could not place " + state + " at " + at.toShortString());
        }
    }

    static BlockEntity entity(ServerLevel level, BlockPos at) {
        BlockEntity be = level.getBlockEntity(at);
        if (be == null) {
            throw new IllegalStateException("no block entity at " + at.toShortString() + ": " + level.getBlockState(at));
        }
        return be;
    }

    /** Puts items into whatever item slots the block offers, as far as they fit. */
    static void insert(ServerLevel level, BlockPos at, ItemStack stack) {
        entity(level, at).getCapability(ForgeCapabilities.ITEM_HANDLER)
                .ifPresent(items -> ItemHandlerHelper.insertItem(items, stack.copy(), false));
    }

    static int count(ServerLevel level, BlockPos at) {
        return entity(level, at).getCapability(ForgeCapabilities.ITEM_HANDLER).map(items -> {
            int n = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                n += items.getStackInSlot(i).getCount();
            }
            return n;
        }).orElse(0);
    }

    static int fluid(ServerLevel level, BlockPos at, Direction side) {
        return entity(level, at).getCapability(ForgeCapabilities.FLUID_HANDLER, side).map(tanks -> {
            int n = 0;
            for (int i = 0; i < tanks.getTanks(); i++) {
                n += tanks.getFluidInTank(i).getAmount();
            }
            return n;
        }).orElse(0);
    }

    /** Block entities of one mod in the scene, for the report. */
    final int blockEntities(ServerLevel level, String mod) {
        int n = 0;
        for (int cx = -SIDE / 2 * SPACING_X >> 4; cx <= SIDE / 2 * SPACING_X >> 4; cx++) {
            for (int cz = -SIDE / 2 * SPACING_Z >> 4; cz <= SIDE / 2 * SPACING_Z >> 4; cz++) {
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getNamespace().equals(mod)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }
}
