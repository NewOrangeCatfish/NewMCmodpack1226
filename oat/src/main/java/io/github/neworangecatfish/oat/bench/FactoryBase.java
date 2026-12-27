package io.github.neworangecatfish.oat.bench;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

/**
 * A large factory: {@code SIDE x SIDE} copies of one 30x30 block floor of Create machines, some working and some idle, plus
 * btcf's own machines on Create shafts. Unlike {@code create} it has working production lines (fed and emptied by creative
 * crates), contraptions that harvest and drill, pipes, mechanical arms, long shaft lines and many machines with nothing to do.
 * Every working station is watched: the run fails if one of them never did anything during the measured ticks.
 */
final class FactoryBase extends Scenario {
    private static final int SIDE = Integer.getInteger("oat.bench.factory", 5);
    private static final int SPACING = 32;

    private final List<Module> modules = new ArrayList<>();
    private final List<Watch> watches = new ArrayList<>();
    private final int warmup = Integer.getInteger("oat.bench.warmup", 2400);
    private MinecraftServer server;
    private ServerLevel level;
    private ServerPlayer player;
    private int y;

    /** A thing that must be seen to change: the saved data of some block entities, or the angle of a contraption. */
    private static final class Watch {
        final String name;
        final BlockPos at;
        int last;
        boolean sampled;
        int changes;

        Watch(String name, BlockPos at) {
            this.name = name;
            this.at = at;
        }
    }

    /** One floor: the positions that have to be fed or restored while the scene runs. */
    private static final class Module {
        final BlockPos o;
        final List<Consumer<Integer>> upkeep = new ArrayList<>();

        Module(BlockPos o) {
            this.o = o;
        }
    }

    @Override
    String name() {
        return "factory";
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
        if (ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "belt_connector")) == Items.AIR) {
            throw new IllegalStateException("the factory scenario needs Create");
        }
        super.setUp(server, player);
        this.server = server;
        this.level = server.overworld();
        this.player = player;
        y = surface(level, 0, 0);
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                Module m = new Module(new BlockPos((i - SIDE / 2) * SPACING + 2, y, (j - SIDE / 2) * SPACING + 2));
                modules.add(m);
                build(m);
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    // ---- the floor plan ----------------------------------------------------------------------------------------------

    private void build(Module m) {
        BlockPos o = m.o;
        pressLine(o.offset(0, 0, 0));
        sawLine(o.offset(14, 0, 0));
        deployerLine(m, o.offset(0, 0, 3));
        smokingLine(o.offset(14, 0, 2));
        mixers(m, o.offset(0, 0, 6));
        millstones(m, o.offset(14, 0, 6));
        crushing(m, o.offset(25, 0, 6));
        crafters(m, o.offset(0, 0, 9));
        arm(m, o.offset(5, 0, 9));
        fluids(m, o.offset(10, 0, 9));
        itemLine(o.offset(19, 0, 9));
        platform(o.offset(3, 0, 17));
        harvester(o.offset(12, 0, 18));
        drills(m, o.offset(19, 0, 18));
        idleMachines(o.offset(0, 0, 23));
        idleLines(o.offset(0, 0, 26));
        btcfMachines(m, o.offset(16, 0, 28));
    }

    /** Crate, funnel, belt under two presses, funnel, crate: iron in, sheets out, for ever. */
    private void pressLine(BlockPos o) {
        line(o, 9, "minecraft:iron_ingot");
        for (int x : new int[] {3, 5, 7}) {
            set(o.offset(x, 2, -1), "create:creative_motor[facing=south]");
            speed(o.offset(x, 2, -1), 64);
            set(o.offset(x, 2, 0), "create:mechanical_press[facing=north]");
        }
        watch("press line", o.offset(3, 2, 0));
    }

    /** The same with a saw in the middle of two belts. */
    private void sawLine(BlockPos o) {
        motorZ(o.offset(0, 0, 0), -64);
        shaftZ(o.offset(0, 0, 0));
        shaftZ(o.offset(3, 0, 0));
        belt(o, o.offset(3, 0, 0));
        set(o.offset(4, 0, -1), "create:creative_motor[facing=south]");
        set(o.offset(4, 0, 0), "create:mechanical_saw[facing=up,axis_along_first=false]");
        speed(o.offset(4, 0, -1), 64);
        motorZ(o.offset(5, 0, 0), -64);
        shaftZ(o.offset(5, 0, 0));
        shaftZ(o.offset(8, 0, 0));
        belt(o.offset(5, 0, 0), o.offset(8, 0, 0));
        source(o.offset(1, 1, 0), "minecraft:oak_log");
        sink(o.offset(8, 1, 0));
        watch("saw", o.offset(4, 0, 0));
        watch("saw out belt", o.offset(5, 0, 0));
    }

    /** A belt under a deployer that puts andesite alloy on stripped logs. */
    private void deployerLine(Module m, BlockPos o) {
        line(o, 9, "minecraft:stripped_oak_log");
        BlockPos deployer = o.offset(4, 2, 0);
        set(deployer.north(), "create:creative_motor[facing=south]");
        speed(deployer.north(), 64);
        set(deployer, "create:deployer[facing=down,axis_along_first=false]");
        m.upkeep.add(tick -> {
            if (tick % 200 == 1) {
                insert(deployer, "create:andesite_alloy", 16);
            }
        });
        watch("deployer", deployer);
    }

    /** A fan blowing through a campfire over a belt of raw meat. */
    private void smokingLine(BlockPos o) {
        // Fans stand south of the belt and blow north, through a campfire each, over the belt.
        set(o.offset(2, 0, -1), "create:creative_motor[facing=south]");
        speed(o.offset(2, 0, -1), -32);
        set(o.offset(2, 0, 0), "create:shaft[axis=z]");
        set(o.offset(6, 0, 0), "create:shaft[axis=z]");
        belt(o.offset(2, 0, 0), o.offset(6, 0, 0));
        for (int x = 3; x <= 5; x++) {
            set(o.offset(x, 1, 1), "minecraft:campfire[lit=true,facing=north]");
            set(o.offset(x, 1, 2), "create:encased_fan[facing=north]");
            set(o.offset(x, 1, 3), "create:creative_motor[facing=north]");
            speed(o.offset(x, 1, 3), 128);
        }
        source(o.offset(2, 1, 0), "minecraft:beef");
        sink(o.offset(6, 1, 0));
        watch("smoking belt", o.offset(2, 0, 0));
    }

    /** Three mixers and the cogwheels between them, all turned by one motor. */
    private void mixers(Module m, BlockPos o) {
        set(o.offset(0, 4, 0), "create:creative_motor[facing=down]");
        speed(o.offset(0, 4, 0), 64);
        set(o.offset(0, 3, 0), "create:cogwheel[axis=y]");
        for (int i = 0; i < 6; i++) {
            BlockPos mixer = o.offset(1 + i * 2, 3, 0);
            BlockPos basin = mixer.below(2);
            set(mixer.east(), "create:cogwheel[axis=y]");
            set(mixer, "create:mechanical_mixer");
            set(basin, "create:basin[facing=north]");
            boolean working = i < 3;
            if (working) {
                sink(basin.north().below());
                m.upkeep.add(tick -> {
                    if (tick % 200 == 1) {
                        insert(basin, "minecraft:andesite", 16);
                        insert(basin, "minecraft:iron_nugget", 16);
                    }
                });
                watch("mixer", basin);
            } else if (i == 3) {
                // Full of something no recipe takes: the machine keeps looking.
                m.upkeep.add(tick -> {
                    if (tick == 1) {
                        insert(basin, "minecraft:diamond", 16);
                        insert(basin, "minecraft:emerald", 16);
                    }
                });
            }
        }
    }

    /** Four millstones in a row of cogwheels, emptied by hoppers. */
    private void millstones(Module m, BlockPos o) {
        set(o.offset(0, 3, 0), "create:creative_motor[facing=down]");
        speed(o.offset(0, 3, 0), 64);
        set(o.offset(0, 2, 0), "create:cogwheel[axis=y]");
        for (int i = 0; i < 4; i++) {
            BlockPos mill = o.offset(1 + i * 2, 2, 0);
            set(mill.below(), "minecraft:hopper[facing=south]");
            sink(mill.below().south());
            set(mill, "create:millstone");
            set(mill.east(), "create:cogwheel[axis=y]");
            if (i < 3) {
                m.upkeep.add(tick -> {
                    if (tick % 400 == 1) {
                        insert(mill, "minecraft:wheat", 64);
                    }
                });
                watch("millstone", mill);
            }
        }
    }

    /** Two crushing wheels turning against each other over a hopper. */
    private void crushing(Module m, BlockPos o) {
        set(o.offset(0, 3, -1), "create:creative_motor[facing=south]");
        set(o.offset(0, 3, 0), "create:crushing_wheel[axis=z]");
        speed(o.offset(0, 3, -1), -64);
        set(o.offset(2, 3, 1), "create:creative_motor[facing=north]");
        set(o.offset(2, 3, 0), "create:crushing_wheel[axis=z]");
        speed(o.offset(2, 3, 1), -64);
        set(o.offset(1, 1, 0), "minecraft:hopper[facing=south]");
        sink(o.offset(1, 1, 1));
        m.upkeep.add(tick -> {
            if (tick % 100 == 1) {
                drop(o.offset(1, 4, 0), "minecraft:cobblestone", 8);
            }
        });
        watch("crushing hopper", o.offset(1, 1, 0));
    }

    /** Two mechanical crafters, one above the other, making sticks. */
    private void crafters(Module m, BlockPos o) {
        BlockPos top = o.offset(1, 3, 0);
        BlockPos bottom = o.offset(1, 2, 0);
        crafter(top, Direction.DOWN);
        crafter(bottom, Direction.EAST);
        sink(bottom.east());
        // A small cogwheel beside the pair, turned from behind.
        set(o.offset(0, 2, 0), "create:cogwheel[axis=z]");
        set(o.offset(0, 2, 1), "create:creative_motor[facing=north]");
        speed(o.offset(0, 2, 1), 64);
        m.upkeep.add(tick -> {
            if (tick % 100 == 1) {
                insert(top, "minecraft:oak_planks", 1);
                insert(bottom, "minecraft:oak_planks", 1);
            }
        });
        watch("crafters", bottom);
    }

    private void crafter(BlockPos at, Direction target) {
        for (String pointing : new String[] {"up", "down", "left", "right"}) {
            set(at, "create:mechanical_crafter[facing=north,pointing=" + pointing + "]");
            BlockState state = level.getBlockState(at);
            if (targetOf(state) == target) {
                return;
            }
        }
        throw new IllegalStateException("no crafter pointing " + target);
    }

    private static Direction targetOf(BlockState state) {
        try {
            return (Direction) Class.forName("com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock")
                    .getMethod("getTargetDirection", BlockState.class).invoke(null, state);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot read a crafter's direction with this Create version", e);
        }
    }

    /** A mechanical arm moving items from a depot into a crate. */
    private void arm(Module m, BlockPos o) {
        BlockPos in = o.offset(0, 1, 0);
        BlockPos at = o.offset(2, 1, 0);
        BlockPos out = o.offset(3, 1, 0);
        set(in, "create:depot");
        set(out, "create:depot");
        // An arm has no shaft: a cogwheel beside it turns it.
        set(at.south().below(), "create:creative_motor[facing=up]");
        speed(at.south().below(), 64);
        set(at.south(), "create:cogwheel[axis=y]");
        set(at, "create:mechanical_arm");
        ListTag points = new ListTag();
        points.add(point("create:depot", in.subtract(at), "TAKE"));
        points.add(point("create:depot", out.subtract(at), "DEPOSIT"));
        edit(at, tag -> tag.put("InteractionPoints", points));
        m.upkeep.add(tick -> {
            if (tick % 40 == 1) {
                clear(out);
                insert(in, "minecraft:cobblestone", 16);
            }
        });
        watch("arm", at);
    }

    private static CompoundTag point(String type, BlockPos offset, String mode) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", type);
        tag.put("Pos", NbtUtils.writeBlockPos(offset));
        tag.putString("Mode", mode);
        return tag;
    }

    /** Endless water pumped through a line of pipes into a spout that fills bottles, and a pair of plain tanks. */
    private void fluids(Module m, BlockPos o) {
        BlockPos source = o.offset(0, 3, 0);
        set(source, "create:creative_fluid_tank");
        edit(source, tag -> {
            CompoundTag fluid = new CompoundTag();
            fluid.putString("FluidName", "minecraft:water");
            fluid.putInt("Amount", 1000);
            tag.put("TankContent", fluid);
        });
        for (int x = 1; x <= 5; x++) {
            set(o.offset(x, 3, 0), x == 2 ? "create:mechanical_pump[facing=east]" : "create:fluid_pipe");
        }
        set(o.offset(2, 3, 1), "create:cogwheel[axis=x]");
        set(o.offset(1, 3, 1), "create:creative_motor[facing=east]");
        speed(o.offset(1, 3, 1), 64);
        BlockPos spout = o.offset(5, 3, 1);
        BlockPos depot = o.offset(5, 1, 1);
        set(o.offset(5, 3, 0), "create:fluid_pipe");
        set(spout, "create:spout");
        set(depot, "create:depot");
        m.upkeep.add(tick -> {
            if (tick % 40 == 1) {
                clear(depot);
                insert(depot, "minecraft:glass_bottle", 1);
            }
        });
        watch("spout", spout);
        for (int x = 0; x < 2; x++) {
            for (int z = 2; z < 4; z++) {
                for (int up = 1; up < 4; up++) {
                    set(o.offset(x, up, z), "create:fluid_tank");
                    set(o.offset(x + 4, up, z), "create:fluid_tank");
                }
            }
        }
        for (int x = 2; x < 4; x++) {
            set(o.offset(x, 1, 2), "create:fluid_pipe");
        }
    }

    /** Vaults, chutes, funnels and hoppers moving items: the load that belongs to the thread about moving items. */
    private void itemLine(BlockPos o) {
        for (int i = 0; i < 3; i++) {
            BlockPos at = o.offset(i * 2, 0, 0);
            source(at.offset(0, 4, 0), "minecraft:cobblestone");
            set(at.offset(0, 3, 0), "create:chute");
            set(at.offset(0, 2, 0), "create:chute");
            set(at.offset(0, 1, 0), "minecraft:hopper[facing=south]");
            set(at.offset(0, 1, 1), "minecraft:hopper[facing=south]");
            sink(at.offset(0, 1, 2));
        }
        // Six pairs of hoppers facing each other, each passing one item to and fro.
        for (int i = 0; i < 6; i++) {
            BlockPos a = o.offset(i, 1, 4);
            set(a, "minecraft:hopper[facing=south]");
            set(a.south(), "minecraft:hopper[facing=north]");
            insert(a, "minecraft:dirt", 1);
        }
        // A long belt with a brass funnel pulling a stack out of a crate, ending at another crate.
        line(o.offset(0, 0, 7), 9, "minecraft:gravel");
    }

    /** A turning floor of slime blocks with planks on top. */
    private void platform(BlockPos o) {
        set(o.offset(0, 1, 0), "create:creative_motor[facing=up]");
        speed(o.offset(0, 1, 0), 16);
        set(o.offset(0, 2, 0), "create:mechanical_bearing[facing=up]");
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                set(o.offset(x, 3, z), "minecraft:slime_block");
                set(o.offset(x, 4, z), "minecraft:oak_planks");
            }
        }
        use(o.offset(0, 2, 0));
    }

    /** A bearing above a wheat field swinging two arms of harvesters round. */
    private void harvester(BlockPos o) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (x * x + z * z <= 26 && (x != 0 || z != 0)) {
                    set(o.offset(x, 0, z), "minecraft:farmland[moisture=7]");
                    set(o.offset(x, 1, z), "minecraft:wheat[age=" + Math.floorMod(x * 3 + z, 8) + "]");
                }
            }
        }
        set(o.offset(0, 4, 0), "create:creative_motor[facing=down]");
        set(o.offset(0, 3, 0), "create:mechanical_bearing[facing=down]");
        speed(o.offset(0, 4, 0), 16);
        set(o.offset(0, 2, 0), "minecraft:oak_planks");
        set(o.offset(0, 1, 0), "minecraft:oak_planks");
        for (int k = 1; k <= 4; k++) {
            set(o.offset(k, 2, 0), "minecraft:oak_planks");
            set(o.offset(-k, 2, 0), "minecraft:oak_planks");
            set(o.offset(k, 1, 0), "create:mechanical_harvester[facing=south]");
            set(o.offset(-k, 1, 0), "create:mechanical_harvester[facing=north]");
        }
        // Super glue, as a player would use it, so that nothing of the field sticks to the arms.
        glue(o.offset(0, 1, 0), o.offset(0, 2, 0));
        glue(o.offset(-4, 2, 0), o.offset(4, 2, 0));
        for (int k = 1; k <= 4; k++) {
            glue(o.offset(k, 1, 0), o.offset(k, 2, 0));
            glue(o.offset(-k, 1, 0), o.offset(-k, 2, 0));
        }
        use(o.offset(0, 3, 0));
    }

    private void glue(BlockPos from, BlockPos to) {
        try {
            AABB box = new AABB(from, to).expandTowards(1, 1, 1);
            Entity glue = (Entity) Class.forName("com.simibubi.create.content.contraptions.glue.SuperGlueEntity")
                    .getConstructor(Level.class, AABB.class).newInstance(level, box);
            level.addFreshEntity(glue);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot glue with this Create version", e);
        }
    }

    /** Drills that mine cobblestone which the scene puts back, over hoppers. */
    private void drills(Module m, BlockPos o) {
        for (int i = 0; i < 6; i++) {
            BlockPos drill = o.offset(i, 2, 0);
            set(drill.north(), "create:creative_motor[facing=south]");
            speed(drill.north(), 64);
            set(drill, "create:mechanical_drill[facing=south]");
            BlockPos ore = drill.south();
            set(ore.below(), "minecraft:hopper[facing=south]");
            sink(ore.below().south());
            set(ore, "minecraft:cobblestone");
            m.upkeep.add(tick -> {
                if (tick % 60 == 1 && level.getBlockState(ore).isAir()) {
                    set(ore, "minecraft:cobblestone");
                }
            });
        }
        watch("drill", o.offset(0, 2, 1));
    }

    /** Machines that have power and nothing to do, and machines that have no power at all. */
    private void idleMachines(BlockPos o) {
        // Powered and waiting: presses over empty depots, saws, deployers with empty hands.
        for (int i = 0; i < 6; i++) {
            set(o.offset(i * 2, 1, 0), "create:depot");
            set(o.offset(i * 2, 3, -1), "create:creative_motor[facing=south]");
            speed(o.offset(i * 2, 3, -1), 64);
            set(o.offset(i * 2, 3, 0), "create:mechanical_press[facing=north]");
            set(o.offset(12 + i * 2, 1, -1), "create:creative_motor[facing=south]");
            speed(o.offset(12 + i * 2, 1, -1), 64);
            set(o.offset(12 + i * 2, 1, 0), "create:mechanical_saw[facing=up,axis_along_first=false]");
            set(o.offset(i * 2 + 1, 3, -1), "create:creative_motor[facing=south]");
            speed(o.offset(i * 2 + 1, 3, -1), 64);
            set(o.offset(i * 2 + 1, 3, 0), "create:deployer[facing=down,axis_along_first=false]");
        }
        // Without power.
        for (int i = 0; i < 6; i++) {
            set(o.offset(i * 4, 1, 2), "create:mechanical_press[facing=north]");
            set(o.offset(i * 4 + 1, 1, 2), "create:millstone");
            set(o.offset(i * 4 + 2, 1, 2), "create:mechanical_mixer");
            set(o.offset(i * 4 + 3, 1, 2), "create:encased_fan[facing=up]");
        }
    }

    /** Long shafts and cogwheels that only carry rotation, empty belts, and funnels and depots with nothing on them. */
    private void idleLines(BlockPos o) {
        set(o.offset(0, 1, 0), "create:creative_motor[facing=east]");
        speed(o.offset(0, 1, 0), 32);
        for (int x = 1; x <= 14; x++) {
            boolean gearbox = x % 7 == 0;
            set(o.offset(x, 1, 0), gearbox ? "create:gearbox[axis=y]" : x % 2 == 1 ? "create:cogwheel[axis=x]" : "create:shaft[axis=x]");
            set(o.offset(x, 1, 1), !gearbox && x % 2 == 1 ? "create:cogwheel[axis=x]" : "create:andesite_casing");
        }
        // Gearbox sides: more shafts going off at right angles.
        for (int x : new int[] {7, 14}) {
            for (int z = 1; z <= 3; z++) {
                set(o.offset(x, 1, z), "create:shaft[axis=z]");
            }
        }
        for (int i = 0; i < 2; i++) {
            BlockPos start = o.offset(i * 7 + 1, 0, 2);
            motorZ(start, -32);
            shaftZ(start);
            shaftZ(start.offset(5, 0, 0));
            belt(start, start.offset(5, 0, 0));
            set(o.offset(i * 7 + 1, 0, 3), "minecraft:barrel");
            set(o.offset(i * 7 + 1, 1, 3), "create:andesite_funnel[facing=up,extracting=false]");
            set(o.offset(i * 7 + 3, 1, 3), "create:depot");
            set(o.offset(i * 7 + 4, 1, 3), "create:basin");
        }
    }

    /** btcf's machines that run on Create shafts. */
    private void btcfMachines(Module m, BlockPos o) {
        // Three hosted machines on one shaft line each.
        set(o.offset(0, 0, 0), "create:creative_motor[facing=up]");
        set(o.offset(0, 1, 0), "btcf:turntable");
        speed(o.offset(0, 0, 0), 16);
        set(o.offset(0, 2, 0), "minecraft:oak_planks");
        set(o.offset(2, 1, 0), "create:creative_motor[facing=east]");
        speed(o.offset(2, 1, 0), 16);
        set(o.offset(3, 1, 0), "btcf:hopper[axis=x]");
        sink(o.offset(3, 0, 0));
        insert(o.offset(3, 1, 0), "minecraft:gravel", 64);
        set(o.offset(5, 2, 0), "create:creative_motor[facing=east]");
        speed(o.offset(5, 2, 0), 16);
        set(o.offset(6, 2, 0), "btcf:pulley[axis=x]");
        // Machines powered by a shaft that points at them.
        String[] blocks = {"btcf:millstone", "btcf:bellows", "btcf:loom", "btcf:screw_pump"};
        for (int i = 0; i < blocks.length; i++) {
            BlockPos at = o.offset(8 + i * 2, 1, 0);
            set(at.below(), "create:creative_motor[facing=up]");
            speed(at.below(), 16);
            set(at, blocks[i]);
        }
        watch("btcf hosted hopper", o.offset(3, 1, 0));
        m.upkeep.add(tick -> {
            if (tick % 200 == 1) {
                insert(o.offset(3, 1, 0), "minecraft:gravel", 64);
            }
        });
    }

    // ---- building blocks ---------------------------------------------------------------------------------------------

    /** A belt of {@code length} blocks along x with a creative crate feeding it and another one taking everything. */
    private void line(BlockPos o, int length, String item) {
        motorZ(o, -64);
        shaftZ(o);
        BlockPos end = o.offset(length - 1, 0, 0);
        shaftZ(end);
        belt(o, end);
        source(o.offset(1, 1, 0), item);
        sink(end.above());
    }

    private void motorZ(BlockPos shaft, int speed) {
        set(shaft.north(), "create:creative_motor[facing=south]");
        speed(shaft.north(), speed);
    }

    private void shaftZ(BlockPos at) {
        set(at, "create:shaft[axis=z]");
    }

    /** A creative crate full of {@code item} with a funnel putting it onto the belt below {@code funnel}. */
    private void source(BlockPos funnel, String item) {
        if (level.getBlockState(funnel.below()).toString().contains("create:belt")) {
            crate(funnel.north(), item);
            set(funnel, "create:andesite_belt_funnel[facing=south,shape=pushing]");
        } else {
            crate(funnel, item);
        }
    }

    /** Where items go to disappear: a creative crate, with a funnel in front of it when it stands at the end of a belt. */
    private void sink(BlockPos at) {
        if (level.getBlockState(at.below()).toString().contains("create:belt")) {
            crate(at.east(), null);
            set(at, "create:andesite_belt_funnel[facing=west,shape=retracted]");
        } else {
            crate(at, null);
        }
    }

    private void crate(BlockPos at, String item) {
        set(at, "create:creative_crate");
        if (item != null) {
            ItemStack stack = stack(item, 1);
            edit(at, tag -> tag.put("Filter", stack.save(new CompoundTag())));
        }
    }

    private void speed(BlockPos motor, int speed) {
        edit(motor, tag -> tag.putInt("ScrollValue", speed));
    }

    private void edit(BlockPos at, Consumer<CompoundTag> change) {
        BlockEntity be = level.getBlockEntity(at);
        if (be == null) {
            throw new IllegalStateException("no block entity at " + at.toShortString() + ": " + level.getBlockState(at));
        }
        CompoundTag tag = be.saveWithFullMetadata();
        change.accept(tag);
        be.load(tag);
        be.setChanged();
    }

    private void set(BlockPos at, String state) {
        try {
            level.setBlock(at, BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), state, false).blockState(), 3);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("bad block state " + state, e);
        }
    }

    /** Joins two shafts with a belt, through the same method that Create's belt item uses. */
    private void belt(BlockPos from, BlockPos to) {
        try {
            Class.forName("com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem")
                    .getMethod("createBelts", Level.class, BlockPos.class, BlockPos.class).invoke(null, level, from, to);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot make a belt with this Create version", e);
        }
    }

    private void use(BlockPos at) {
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static ItemStack stack(String item, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(item)), count);
    }

    /** Puts items into whatever takes them at {@code at}, from any side. */
    private void insert(BlockPos at, String item, int count) {
        IItemHandler handler = handler(at);
        if (handler != null) {
            ItemHandlerHelper.insertItem(handler, stack(item, count), false);
        }
    }

    private void clear(BlockPos at) {
        IItemHandler handler = handler(at);
        if (handler != null) {
            for (int i = 0; i < handler.getSlots(); i++) {
                handler.extractItem(i, 64, false);
            }
        }
    }

    private IItemHandler handler(BlockPos at) {
        BlockEntity be = level.getBlockEntity(at);
        if (be == null) {
            return null;
        }
        IItemHandler any = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
        return any != null ? any : be.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
    }

    private void drop(BlockPos at, String item, int count) {
        ItemEntity entity = new ItemEntity(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, stack(item, count), 0, 0, 0);
        level.addFreshEntity(entity);
    }

    private void watch(String name, BlockPos at) {
        watches.add(new Watch(name, at.immutable()));
    }

    // ---- running and checking ----------------------------------------------------------------------------------------

    @Override
    void tick(MinecraftServer server, ServerPlayer player, int tick) {
        super.tick(server, player, tick);
        for (Module m : modules) {
            for (Consumer<Integer> c : m.upkeep) {
                c.accept(tick);
            }
        }
        if (tick == warmup) {
            for (Watch w : watches) {
                w.changes = 0;
            }
        }
        // A handful of watches each tick, each one about every 47 ticks, so that the looking costs next to nothing.
        int step = tick % 47;
        for (int i = step; i < watches.size(); i += 47) {
            sample(watches.get(i));
        }
    }

    private void sample(Watch w) {
        BlockEntity be = level.getBlockEntity(w.at);
        int now = level.getBlockState(w.at).hashCode() * 31 + (be == null ? 0 : be.saveWithoutMetadata().hashCode());
        if (w.sampled && now != w.last) {
            w.changes++;
        }
        w.sampled = true;
        w.last = now;
    }

    @Override
    List<String> check(MinecraftServer server) {
        int kinetic = 0;
        int turning = 0;
        Map<String, Integer> byType = new TreeMap<>();
        int half = SIDE / 2 * SPACING + SPACING;
        for (int cx = -half >> 4; cx <= half >> 4; cx++) {
            for (int cz = -half >> 4; cz <= half >> 4; cz++) {
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    ResourceLocation id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType());
                    if (id != null) {
                        byType.merge(id.toString(), 1, Integer::sum);
                        CompoundTag tag = be.saveWithoutMetadata();
                        if (tag.contains("Speed")) {
                            kinetic++;
                            if (tag.getFloat("Speed") != 0) {
                                turning++;
                            }
                        }
                    }
                }
            }
        }
        int contraptions = 0;
        int items = 0;
        for (Entity e : level.getAllEntities()) {
            if (e != null) {
                ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
                if (id != null && id.getPath().contains("contraption")) {
                    contraptions++;
                }
                if (e instanceof ItemEntity) {
                    items++;
                }
            }
        }
        // Each watched station: in how many of the modules it did something during the measured ticks.
        Map<String, int[]> working = new LinkedHashMap<>();
        for (Watch w : watches) {
            int[] n = working.computeIfAbsent(w.name, k -> new int[2]);
            n[1]++;
            if (w.changes > 0) {
                n[0]++;
            }
        }
        List<String> idle = new ArrayList<>();
        for (Map.Entry<String, int[]> e : working.entrySet()) {
            LogManager.getLogger("oat").info("bench: factory: {} worked in {} of {}", e.getKey(), e.getValue()[0], e.getValue()[1]);
            if (e.getValue()[0] < e.getValue()[1]) {
                for (Watch w : watches) {
                    if (w.name.equals(e.getKey()) && w.changes == 0) {
                        BlockEntity be = level.getBlockEntity(w.at);
                        LogManager.getLogger("oat").warn("bench: factory: {} at {}: {} {}", w.name, w.at.toShortString(), level.getBlockState(w.at),
                                be == null ? "no block entity" : be.saveWithoutMetadata());
                        break;
                    }
                }
                idle.add(e.getKey() + " " + e.getValue()[0] + "/" + e.getValue()[1]);
            }
        }
        LogManager.getLogger("oat").info("bench: factory block entities: {}", byType);
        if (!idle.isEmpty() || contraptions != modules.size() * 2) {
            throw new IllegalStateException("the factory did not come out right: stations that never worked " + idle + ", " + contraptions
                    + " contraptions of " + modules.size() * 2 + " (first module at " + modules.get(0).o.toShortString() + ")");
        }
        List<String> out = new ArrayList<>();
        out.add("create_kinetic=" + kinetic);
        out.add("create_turning=" + turning);
        out.add("create_contraptions=" + contraptions);
        out.add("loose_items=" + items);
        return out;
    }
}
