package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.block.MachineBlock;
import io.github.neworangecatfish.btcf.block.PartBlock;
import io.github.neworangecatfish.btcf.block.UnlitTorchBlock;
import io.github.neworangecatfish.btcf.block.UnlitWallTorchBlock;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec.BlockSpec;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Registers every BTW block from {@code btcf_registry/blocks.json} (one block per BTW record, 1.20.1 ids in snake_case).
 * Look blocks up with {@link #get(String)}. To give a block real behaviour, call
 * {@link #overrideFactory(String, Function)} from the mod constructor before the registry event fires.
 */
public final class BtcfBlocks {
    private static final Map<String, RegistryObject<Block>> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> WALL_TORCHES = new LinkedHashMap<>();
    private static final Map<String, Function<BlockBehaviour.Properties, Block>> OVERRIDES = new LinkedHashMap<>();
    private static boolean done;

    private BtcfBlocks() {}

    /** Replace the Block class of one spec block. {@code factory} gets the properties built from the spec. */
    public static void overrideFactory(String name, Function<BlockBehaviour.Properties, Block> factory) {
        OVERRIDES.put(name, factory);
    }

    private static final Map<String, Function<BlockBehaviour.Properties, Block>> WALL_OVERRIDES = new LinkedHashMap<>();

    /** Same as {@link #overrideFactory} for the wall twin ({@code name_wall}) of a torch block. */
    public static void overrideWallFactory(String name, Function<BlockBehaviour.Properties, Block> factory) {
        WALL_OVERRIDES.put(name, factory);
    }

    static synchronized void init() {
        if (done) return;
        done = true;
        for (BlockSpec spec : RegistrySpec.blocks().blocks) {
            BLOCKS.put(spec.name, BtcfRegistries.BLOCKS.register(spec.name, () -> create(spec)));
            if ("torch".equals(spec.kind)) {
                WALL_TORCHES.put(spec.name, BtcfRegistries.BLOCKS.register(spec.name + "_wall", () -> createWallTorch(spec)));
            }
        }
    }

    public static Block get(String name) {
        RegistryObject<Block> o = BLOCKS.get(name);
        if (o != null) return o.get();
        // blocks owned by other threads (power, heat, worldgen) live in the same namespace
        Block ext = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", name));
        if (ext == null || ext == Blocks.AIR) throw new IllegalArgumentException("no btcf block " + name);
        return ext;
    }

    public static RegistryObject<Block> object(String name) {
        return BLOCKS.get(name);
    }

    public static Block wallTorch(String name) {
        return WALL_TORCHES.get(name).get();
    }

    public static Map<String, RegistryObject<Block>> all() {
        return BLOCKS;
    }

    public static Map<String, RegistryObject<Block>> wallTorches() {
        return WALL_TORCHES;
    }

    static BlockBehaviour.Properties properties(BlockSpec s) {
        MapColor color = switch (s.tool == null ? "" : s.tool) {
            case "axe" -> MapColor.WOOD;
            case "shovel" -> MapColor.DIRT;
            case "hoe" -> MapColor.PLANT;
            default -> MapColor.STONE;
        };
        if ("plant".equals(s.kind)) color = MapColor.PLANT;
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(color).sound(BtcfSounds.soundType(s.sound));
        if (s.hardness < 0) {
            p.strength(-1.0F, 3600000.0F);
        } else {
            p.strength(s.hardness, s.resistance);
        }
        if (s.light > 0) {
            int l = s.light;
            p.lightLevel(state -> l);
        }
        if (!s.opaque) p.noOcclusion();
        if (s.randomTicks) p.randomTicks();
        if ("plant".equals(s.kind) || "small".equals(s.kind) || "torch".equals(s.kind)) p.noCollission();
        // a block with wrong-tool component drops must reach its loot table whatever the tool, the table decides
        if (s.level != null && s.badBreak == null && !s.noDrops) p.requiresCorrectToolForDrops();
        return p;
    }

    private static Block create(BlockSpec s) {
        BlockBehaviour.Properties p = properties(s);
        Function<BlockBehaviour.Properties, Block> o = OVERRIDES.get(s.name);
        if (o != null) return o.apply(p);
        return switch (s.kind) {
            case "part" -> PartBlock.create(s.orient, p, s.boxes, s.arms);
            case "slab" -> new SlabBlock(p);
            case "stairs" -> new StairBlock(baseState(s), p);
            case "wall" -> new WallBlock(p);
            case "pane" -> new IronBarsBlock(p);
            case "torch" -> s.name.contains("unlit") ? new UnlitTorchBlock(p) : new TorchBlock(p, ParticleTypes.FLAME);
            case "ladder" -> new LadderBlock(p);
            case "pressure_plate" -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, p, BlockSetType.IRON);
            case "log" -> new RotatedPillarBlock(p);
            case "leaves" -> new LeavesBlock(p);
            case "plant" -> new BushBlock(p);
            case "falling" -> new FallingBlock(p);
            case "machine" -> new MachineBlock(p);
            // BTW 3.0.0: the chopping block is solid but does not suffocate
            case "small", "full" -> new Block(s.name.startsWith("chopping_block") ? p.isSuffocating((state, level, pos) -> false) : p);
            default -> throw new IllegalStateException("unknown block kind " + s.kind + " for " + s.name);
        };
    }

    private static Block createWallTorch(BlockSpec s) {
        BlockBehaviour.Properties p = properties(s);
        Function<BlockBehaviour.Properties, Block> o = WALL_OVERRIDES.get(s.name);
        if (o != null) return o.apply(p);
        return s.name.contains("unlit") ? new UnlitWallTorchBlock(p) : new WallTorchBlock(p, ParticleTypes.FLAME);
    }

    private static Supplier<BlockState> baseState(BlockSpec s) {
        RegistrySpec.BaseRef b = s.base;
        if (b != null && b.btcf != null) return () -> get(b.btcf).defaultBlockState();
        if (b != null && b.minecraft != null) {
            return () -> {
                Block v = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft", b.minecraft));
                return (v == null ? Blocks.STONE : v).defaultBlockState();
            };
        }
        return Blocks.STONE::defaultBlockState;
    }
}
