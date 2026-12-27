package io.github.neworangecatfish.oat.bench;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A Tinkers base, 16 times over: a seared smeltery (3x3 inside, 4 high) with lava tank, drain, faucet, casting basin and
 * hopper, and a melter on a heater beside it. Working, it is topped up with iron, lava and coal and the faucet is opened
 * again and again. Idle: built, formed and empty.
 */
final class TinkersBase extends MachineScene {
    TinkersBase(boolean idle) {
        super("tinkers", idle);
    }

    @Override
    void module(MinecraftServer server, ServerLevel level, BlockPos o) {
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 5; y++) {
                for (int z = 0; z < 5; z++) {
                    if (y == 0 || x == 0 || x == 4 || z == 0 || z == 4) {
                        place(server, o.offset(x, y, z), "tconstruct:seared_bricks");
                    }
                }
            }
        }
        place(server, o.offset(1, 1, 0), "tconstruct:seared_fuel_tank");
        place(server, o.offset(4, 2, 2), "tconstruct:seared_drain[facing=east]");
        place(server, o.offset(5, 0, 2), "minecraft:hopper[facing=down]");
        place(server, o.offset(5, 1, 2), "tconstruct:seared_basin");
        place(server, o.offset(5, 2, 2), "tconstruct:seared_faucet[facing=east]");
        // Last, so that it finds the walls complete.
        place(server, o.offset(2, 1, 0), "tconstruct:smeltery_controller[facing=north]");
        place(server, o.offset(9, 0, 2), "tconstruct:seared_heater");
        place(server, o.offset(9, 1, 2), "tconstruct:seared_melter");
    }

    @Override
    void tick(MinecraftServer server, ServerPlayer player, int tick) {
        super.tick(server, player, tick);
        if (idle) {
            return;
        }
        ServerLevel level = server.overworld();
        for (BlockPos o : modules) {
            if (tick % 100 == 20) {
                entity(level, o.offset(1, 1, 0)).getCapability(ForgeCapabilities.FLUID_HANDLER)
                        .ifPresent(tank -> tank.fill(new FluidStack(Fluids.LAVA, 4000), IFluidHandler.FluidAction.EXECUTE));
                for (int i = 0; i < 12; i++) {
                    insert(level, o.offset(2, 1, 0), new ItemStack(Items.IRON_INGOT));
                }
                insert(level, o.offset(9, 0, 2), new ItemStack(Items.COAL, 4));
                for (int i = 0; i < 3; i++) {
                    insert(level, o.offset(9, 1, 2), new ItemStack(Items.IRON_INGOT));
                }
            }
            if (tick % 40 == 0) {
                open(entity(level, o.offset(5, 2, 2)));
            }
        }
    }

    /** What a right click on a faucet does. */
    private static void open(BlockEntity faucet) {
        try {
            faucet.getClass().getMethod("activate").invoke(faucet);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot open the faucet with this Tinkers version", e);
        }
    }

    @Override
    List<String> check(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int formed = 0;
        int blocks = 0;
        int molten = 0;
        for (BlockPos o : modules) {
            if (level.getBlockState(o.offset(2, 1, 0)).toString().contains("in_structure=true")) {
                formed++;
            }
            blocks += count(level, o.offset(5, 0, 2));
            molten += fluid(level, o.offset(4, 2, 2), Direction.EAST);
        }
        if (formed != modules.size() || (idle ? blocks + molten != 0 : blocks == 0)) {
            throw new IllegalStateException("the Tinkers base did not come out right: " + formed + " smelteries formed, " + blocks
                    + " iron blocks cast, " + molten + " mB molten");
        }
        return List.of("tinkers_block_entities=" + blockEntities(level, "tconstruct"), "tinkers_cast_blocks=" + blocks,
                "tinkers_molten_mb=" + molten);
    }
}
