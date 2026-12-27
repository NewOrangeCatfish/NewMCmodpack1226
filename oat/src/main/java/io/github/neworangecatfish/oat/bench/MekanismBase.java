package io.github.neworangecatfish.oat.bench;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * A Mekanism base, 16 times over: an ore line of four ultimate factories fed and emptied by logistical transporters,
 * electric pumps with mechanical pipes, an electrolytic separator filling chemical tanks through pressurized tubes, a
 * dynamic tank and an induction matrix, all powered through universal cables. Idle: no ore and no water.
 */
final class MekanismBase extends MachineScene {
    private static final String EJECT = "{componentConfig:{eject6:1b},sorting:1b}";

    MekanismBase(boolean idle) {
        super("mekanism", idle);
    }

    @Override
    void module(MinecraftServer server, ServerLevel level, BlockPos o) {
        // Ore line, east to west: chest, then transporter and factory by turns, then a barrel.
        place(server, o.offset(11, 0, 1), "minecraft:chest");
        place(server, o.offset(10, 0, 1), "mekanism:ultimate_logistical_transporter{connection5:2}");
        String[] line = {"enriching", "smelting", "crushing", "smelting"};
        place(server, o.offset(1, 0, 1), "minecraft:barrel");
        for (int i = 0; i < line.length; i++) {
            place(server, o.offset(9 - i * 2, 0, 1), "mekanism:ultimate_" + line[i] + "_factory[facing=north]" + EJECT);
            place(server, o.offset(8 - i * 2, 0, 1), "mekanism:ultimate_logistical_transporter");
        }
        if (!idle) {
            for (int slot = 0; slot < 27; slot++) {
                command(server, "item replace block " + (o.getX() + 11) + " " + o.getY() + " " + (o.getZ() + 1) + " container." + slot
                        + " with minecraft:raw_iron 64");
            }
        }
        // Power: a creative cube, a cable behind the factories, and one behind the pumps and the separator.
        for (int x = 3; x <= 12; x++) {
            place(server, o.offset(x, 0, 2), "mekanism:ultimate_universal_cable");
        }
        for (int z = 3; z <= 7; z++) {
            place(server, o.offset(12, 0, z), "mekanism:ultimate_universal_cable");
        }
        for (int x = 1; x <= 11; x++) {
            place(server, o.offset(x, 0, 7), "mekanism:ultimate_universal_cable");
        }
        place(server, o.offset(13, 0, 2), "mekanism:creative_energy_cube[facing=west]{EnergyContainers:[{Container:0b,stored:\"1000000000000000\"}]}");
        // Water: pump, pipes, separator; hydrogen to one side and oxygen to the other.
        water(server, level, o.offset(1, -1, 6));
        place(server, o.offset(1, 0, 6), "mekanism:electric_pump");
        for (int x = 1; x <= 4; x++) {
            place(server, o.offset(x, 1, 6), "mekanism:ultimate_mechanical_pipe");
        }
        place(server, o.offset(4, 0, 6), "mekanism:electrolytic_separator[facing=north]");
        place(server, o.offset(3, 0, 6), "mekanism:ultimate_pressurized_tube");
        place(server, o.offset(2, 0, 6), "mekanism:ultimate_chemical_tank");
        place(server, o.offset(5, 0, 6), "mekanism:ultimate_pressurized_tube");
        place(server, o.offset(6, 0, 6), "mekanism:ultimate_pressurized_tube");
        place(server, o.offset(7, 0, 6), "mekanism:ultimate_chemical_tank");
        // Dynamic tank, 5x5x5, filled by a pump of its own.
        cuboid(server, o.offset(0, 0, 10), 5, 5, 5, "mekanism:dynamic_tank");
        place(server, o.offset(4, 2, 12), "mekanism:dynamic_valve");
        water(server, level, o.offset(6, -1, 12));
        place(server, o.offset(6, 0, 12), "mekanism:electric_pump[facing=west]");
        place(server, o.offset(6, 1, 12), "mekanism:ultimate_mechanical_pipe");
        place(server, o.offset(6, 2, 12), "mekanism:ultimate_mechanical_pipe");
        place(server, o.offset(5, 2, 12), "mekanism:ultimate_mechanical_pipe");
        for (int z = 8; z <= 12; z++) {
            place(server, o.offset(7, 0, z), "mekanism:ultimate_universal_cable");
        }
        // Induction matrix, 3x4x3, with one cell and one provider.
        cuboid(server, o.offset(9, 0, 10), 3, 4, 3, "mekanism:induction_casing");
        place(server, o.offset(10, 1, 11), "mekanism:ultimate_induction_cell");
        place(server, o.offset(10, 2, 11), "mekanism:ultimate_induction_provider");
        place(server, o.offset(10, 1, 10), "mekanism:induction_port");
        place(server, o.offset(10, 0, 8), "mekanism:ultimate_universal_cable");
        place(server, o.offset(10, 0, 9), "mekanism:ultimate_universal_cable");
        place(server, o.offset(10, 1, 9), "mekanism:ultimate_universal_cable");
    }

    /** A source of water in the ground for a pump; an idle base keeps the ground there. */
    private void water(MinecraftServer server, ServerLevel level, BlockPos at) {
        if (!idle) {
            level.setBlock(at, Blocks.WATER.defaultBlockState(), 3);
        }
    }

    private static void cuboid(MinecraftServer server, BlockPos from, int sx, int sy, int sz, String block) {
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    if (x == 0 || y == 0 || z == 0 || x == sx - 1 || y == sy - 1 || z == sz - 1) {
                        place(server, from.offset(x, y, z), block);
                    }
                }
            }
        }
    }

    @Override
    List<String> check(MinecraftServer server) {
        ServerLevel level = server.overworld();
        long ingots = 0;
        long water = 0;
        long matrix = 0;
        long tanks = 0;
        for (BlockPos o : modules) {
            ingots += count(level, o.offset(1, 0, 1));
            water += fluid(level, o.offset(4, 2, 12), Direction.EAST);
            matrix += entity(level, o.offset(10, 1, 10)).getCapability(ForgeCapabilities.ENERGY, Direction.NORTH)
                    .map(e -> e.getEnergyStored() > 0 ? 1 : 0).orElse(0);
            for (int x : new int[] {2, 7}) {
                if (entity(level, o.offset(x, 0, 6)).saveWithoutMetadata().toString().contains("amount")) {
                    tanks++;
                }
            }
        }
        // A scene that only half works would give numbers that look good: fail instead.
        boolean works = idle ? ingots == 0 && water == 0 : ingots > 0 && water > 0 && tanks == 2L * modules.size();
        if (!works || matrix != modules.size()) {
            throw new IllegalStateException("the Mekanism base did not come out right: ingots " + ingots + ", tank water " + water
                    + ", gas tanks with gas " + tanks + ", charged matrices " + matrix);
        }
        return List.of("mekanism_block_entities=" + blockEntities(level, "mekanism"), "mekanism_asleep="
                + io.github.neworangecatfish.oat.mekanism.WallSleep.asleep(), "mekanism_ingots=" + ingots,
                "mekanism_tank_mb=" + water, "mekanism_gas_tanks=" + tanks);
    }
}
