package io.github.neworangecatfish.oat.gametest;

import java.util.HashMap;
import java.util.Map;

import io.github.neworangecatfish.oat.Oat;
import io.github.neworangecatfish.oat.base.OatSwitches;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;

/** The memory part. These look at every block variant in the game, whatever mods are loaded. */
@GameTestHolder(Oat.MOD_ID)
@PrefixGameTestTemplate(false)
public class OatMemoryGameTests {
    @GameTest(template = "empty", batch = "oat_memory_states")
    public static void everyPropertyChangeFindsTheRightVariant(GameTestHelper h) {
        long checked = 0;
        for (Block block : ForgeRegistries.BLOCKS) {
            Map<Map<Property<?>, Comparable<?>>, BlockState> all = new HashMap<>();
            block.getStateDefinition().getPossibleStates().forEach(s -> all.put(s.getValues(), s));
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                for (Property<?> property : state.getProperties()) {
                    for (Comparable<?> value : property.getPossibleValues()) {
                        Map<Property<?>, Comparable<?>> want = new HashMap<>(state.getValues());
                        want.put(property, value);
                        BlockState got = with(state, property, value);
                        h.assertTrue(got == all.get(want), "wrong variant: " + state + " with " + property.getName() + "=" + value + " gave " + got);
                        checked++;
                    }
                    h.assertTrue(state.cycle(property).getValue(property) != state.getValue(property), "cycle did nothing on " + state);
                }
            }
        }
        for (Fluid fluid : ForgeRegistries.FLUIDS) {
            for (FluidState state : fluid.getStateDefinition().getPossibleStates()) {
                for (Property<?> property : state.getProperties()) {
                    for (Comparable<?> value : property.getPossibleValues()) {
                        h.assertTrue(with(state, property, value).getValue(property).equals(value), "wrong fluid variant of " + state);
                        checked++;
                    }
                }
            }
        }
        h.assertTrue(checked > 100_000, "only " + checked + " changes checked");
        rejects(h, () -> Blocks.STONE.defaultBlockState().setValue(BlockStateProperties.LIT, true), "a property the block lacks");
        rejects(h, () -> Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 9), "a value out of range");
        h.succeed();
    }

    /** Not a test of anything: the time of one property change, to compare runs with the switch on and off. */
    @GameTest(template = "empty", batch = "oat_memory_timing")
    public static void timeOfAPropertyChange(GameTestHelper h) {
        BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState();
        Direction[] facings = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        long best = Long.MAX_VALUE;
        int sink = 0;
        for (int round = 0; round < 30; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 100_000; i++) {
                stairs = stairs.setValue(StairBlock.FACING, facings[i & 3]).setValue(BlockStateProperties.WATERLOGGED, (i & 4) == 0);
                sink += stairs.getValue(StairBlock.FACING).ordinal();
            }
            best = Math.min(best, System.nanoTime() - start);
        }
        LogManager.getLogger("oat").info("memory timing: {} ns per property change (state_tables {}, {})", best / 200_000.0,
                OatSwitches.on("memory.state_tables") ? "on" : "off", sink);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_memory_shapes")
    public static void keptShapesMatchWhatTheBlocksSay(GameTestHelper h) {
        long checked = 0;
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block.hasDynamicShape()) {
                continue; // not cached, and may need a real position
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                VoxelShape kept = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                VoxelShape fresh = block.getCollisionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
                same(h, kept, fresh, state, "collision");
                if (state.canOcclude()) {
                    VoxelShape whole = block.getOcclusionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    for (Direction side : Direction.values()) {
                        same(h, state.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side),
                                Shapes.getFaceShape(whole, side), state, "side " + side);
                    }
                }
                for (Direction side : Direction.values()) {
                    for (SupportType support : SupportType.values()) {
                        h.assertTrue(state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side, support)
                                == support.isSupporting(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side), "solid side of " + state);
                    }
                }
                checked++;
            }
        }
        h.assertTrue(checked > 20_000, "only " + checked + " variants checked");
        h.succeed();
    }

    private static void same(GameTestHelper h, VoxelShape a, VoxelShape b, BlockState state, String what) {
        h.assertTrue(!Shapes.joinIsNotEmpty(a, b, BooleanOp.NOT_SAME), what + " shape of " + state + " is " + a + " but the block says " + b);
    }

    private static <S extends net.minecraft.world.level.block.state.StateHolder<?, S>, T extends Comparable<T>> S with(S state,
            Property<T> property, Comparable<?> value) {
        return state.setValue(property, property.getValueClass().cast(value));
    }

    private static void rejects(GameTestHelper h, Runnable change, String what) {
        try {
            change.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        h.fail("accepted " + what);
    }
}
