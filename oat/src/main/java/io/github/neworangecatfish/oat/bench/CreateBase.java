package io.github.neworangecatfish.oat.bench;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

/**
 * A machine heavy base: 100 copies of one block of Create machines (belt, fan, presses, mixer, turning platform) plus
 * vanilla hoppers that pass an item back and forth, and furnaces. Needs Create.
 */
final class CreateBase extends Scenario {
    private static final int SIDE = 10;
    private static final int SPACING = 14;
    private final List<BlockPos> modules = new ArrayList<>();
    private final java.util.Map<BlockPos, String> built = new java.util.LinkedHashMap<>();
    private int lost;
    private int y;

    @Override
    String name() {
        return "create";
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
        if (ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "belt_connector")) == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("the create scenario needs Create");
        }
        super.setUp(server, player);
        ServerLevel level = server.overworld();
        y = surface(level, 0, 0);
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                BlockPos origin = new BlockPos((i - SIDE / 2) * SPACING + 2, y, (j - SIDE / 2) * SPACING + 2);
                modules.add(origin);
                module(server, player, origin);
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private void module(MinecraftServer server, ServerPlayer player, BlockPos o) {
        ServerLevel level = server.overworld();
        // Belt with four stacks of items, walls at both ends so that they stay on it.
        set(level, o.offset(0, 0, -1), "minecraft:stone");
        set(level, o.offset(0, 1, -1), "create:creative_motor[facing=south]");
        set(level, o.offset(0, 1, 0), "create:shaft[axis=z]");
        set(level, o.offset(8, 1, 0), "create:shaft[axis=z]");
        set(level, o.offset(-1, 1, 0), "minecraft:stone");
        set(level, o.offset(9, 1, 0), "minecraft:stone");
        belt(level, o.offset(0, 1, 0), o.offset(8, 1, 0));
        for (int i = 0; i < 4; i++) {
            item(server, o.offset(1 + i * 2, 2, 0), "minecraft:cobblestone");
        }
        // Fan blowing eight items against a wall.
        set(level, o.offset(0, 1, 3), "create:creative_motor[facing=east]");
        set(level, o.offset(1, 1, 3), "create:encased_fan[facing=east]");
        set(level, o.offset(8, 1, 3), "minecraft:stone");
        for (int i = 0; i < 8; i++) {
            item(server, o.offset(3 + i / 2, 1, 3), "minecraft:stick");
        }
        // Three presses over depots.
        for (int i = 0; i < 3; i++) {
            set(level, o.offset(2 + i * 2, 1, 6), "create:depot");
            set(level, o.offset(2 + i * 2, 3, 5), "create:creative_motor[facing=south]");
            set(level, o.offset(2 + i * 2, 3, 6), "create:mechanical_press[facing=north]");
        }
        // Mixer over a basin, driven by a cogwheel beside it.
        set(level, o.offset(10, 1, 2), "create:basin");
        set(level, o.offset(10, 3, 2), "create:mechanical_mixer");
        set(level, o.offset(11, 3, 2), "create:cogwheel[axis=y]");
        set(level, o.offset(11, 4, 2), "create:creative_motor[facing=down]");
        // A turning platform: the bearing picks up the slime block and the planks stuck to it.
        set(level, o.offset(10, 1, 9), "create:creative_motor[facing=up]");
        set(level, o.offset(10, 2, 9), "create:mechanical_bearing[facing=up]");
        set(level, o.offset(10, 3, 9), "minecraft:slime_block");
        for (Direction d : Direction.Plane.HORIZONTAL) {
            set(level, o.offset(10, 3, 9).relative(d), "minecraft:oak_planks");
        }
        use(level, player, o.offset(10, 2, 9));
        // Six pairs of hoppers facing each other, each passing one item to and fro, and three furnaces.
        for (int i = 0; i < 6; i++) {
            BlockPos a = o.offset(i, 1, 9);
            set(level, a, "minecraft:hopper[facing=south]");
            set(level, a.south(), "minecraft:hopper[facing=north]");
            command(server, "item replace block " + a.getX() + " " + a.getY() + " " + a.getZ() + " container.0 with minecraft:dirt");
        }
        for (int i = 0; i < 3; i++) {
            set(level, o.offset(7 + i, 1, 11), "minecraft:furnace");
        }
    }

    private static void set(ServerLevel level, BlockPos at, String state) {
        try {
            level.setBlock(at, BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), state, false).blockState(), 3);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("bad block state " + state, e);
        }
    }

    /** Joins two shafts with a belt, through the same method that Create's belt item uses. */
    private static void belt(ServerLevel level, BlockPos from, BlockPos to) {
        try {
            Class.forName("com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem")
                    .getMethod("createBelts", Level.class, BlockPos.class, BlockPos.class).invoke(null, level, from, to);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot make a belt with this Create version", e);
        }
    }

    /** A right click with whatever the player holds. */
    private static void use(ServerLevel level, ServerPlayer player, BlockPos at) {
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static void item(MinecraftServer server, BlockPos at, String item) {
        command(server, "summon minecraft:item " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5)
                + " {Item:{id:\"" + item + "\",Count:16b},Age:-32768}");
    }

    /** Logs every block of the base that disappears, so that a broken machine can be traced. */
    @Override
    void tick(MinecraftServer server, ServerPlayer player, int tick) {
        super.tick(server, player, tick);
        ServerLevel level = server.overworld();
        if (tick == 100) {
            for (BlockPos o : modules) {
                BlockPos.betweenClosed(o.offset(-1, 0, -1), o.offset(11, 4, 11)).forEach(p -> {
                    if (!level.getBlockState(p).isAir()) {
                        built.put(p.immutable(), String.valueOf(ForgeRegistries.BLOCKS.getKey(level.getBlockState(p).getBlock())));
                    }
                });
            }
        } else if (tick % 20 == 0 && !built.isEmpty()) {
            built.entrySet().removeIf(e -> {
                String now = String.valueOf(ForgeRegistries.BLOCKS.getKey(level.getBlockState(e.getKey()).getBlock()));
                if (now.equals(e.getValue())) {
                    return false;
                }
                BlockPos at = e.getKey();
                LogManager.getLogger("oat").warn("bench: tick {}: {} at {} is now {}, below {}, entities near {}", tick, e.getValue(),
                        at.toShortString(), now, level.getBlockState(at.below()), level.getEntities((Entity) null,
                                new net.minecraft.world.phys.AABB(at).inflate(3)).stream().map(Entity::toString).limit(6).toList());
                lost++;
                return true;
            });
        }
    }

    @Override
    List<String> check(MinecraftServer server) {
        ServerLevel level = server.overworld();
        int kinetic = 0;
        int turning = 0;
        int belts = 0;
        int half = SIDE / 2 * SPACING + SPACING;
        for (int cx = -half >> 4; cx <= half >> 4; cx++) {
            for (int cz = -half >> 4; cz <= half >> 4; cz++) {
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    ResourceLocation id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType());
                    if (id != null && id.getNamespace().equals("create")) {
                        if (id.getPath().equals("belt")) {
                            belts++;
                        }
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
                if (e instanceof net.minecraft.world.entity.item.ItemEntity) {
                    items++;
                }
            }
        }
        // A scene that only half works would give numbers that look good: fail instead.
        if (lost > 0 || belts != SIDE * SIDE * 9 || contraptions != SIDE * SIDE) {
            StringBuilder what = new StringBuilder();
            for (BlockPos o : modules) {
                if (!level.getBlockState(o.offset(4, 1, 0)).toString().contains("create:belt")) {
                    what.append("; no belt at ").append(o.toShortString()).append(':');
                    for (int x = -1; x <= 9; x++) {
                        what.append(' ').append(ForgeRegistries.BLOCKS.getKey(level.getBlockState(o.offset(x, 1, 0)).getBlock()));
                    }
                }
            }
            throw new IllegalStateException("the Create base did not come out right: " + lost + " blocks lost, " + belts + " belt parts, " + contraptions
                    + " turning platforms" + what);
        }
        List<String> out = new ArrayList<>();
        out.add("create_belts=" + belts);
        out.add("create_kinetic=" + kinetic);
        out.add("create_turning=" + turning);
        out.add("create_contraptions=" + contraptions);
        out.add("loose_items=" + items);
        return out;
    }
}
