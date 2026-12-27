package io.github.neworangecatfish.btcf.create;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A Create machine that swaps one of its parts for a new one has to tick the new one. A mechanical crafter does that when
 * it is turned: its new part finds the chest it now points at only when ticked. OAT's {@code create.behaviours} keeps a
 * list of the parts to tick, so a run with OAT ({@code WITH_OAT=1 REAL_MODS=create}) shows that the list is made again.
 * Without Create it passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BehaviourWakeGameTests {
    @GameTest(template = "machine_room", timeoutTicks = 300, batch = "behaviourwake")
    public static void createCrafterTurnedFindsTheChestItNowPointsAt(GameTestHelper h) {
        if (!ModList.get().isLoaded("create")) {
            h.succeed();
            return;
        }
        BlockPos at = new BlockPos(4, 3, 4);
        BlockState crafter = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "mechanical_crafter")).defaultBlockState();
        // chests on every side, so that wherever it points there is one
        for (Direction side : Direction.values()) {
            h.setBlock(at.relative(side), Blocks.CHEST);
        }
        h.setBlock(at, crafter);
        Object[] first = new Object[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(hasInventory(inserting(h, at)), "the new crafter has found no chest"))
                .thenIdle(10)
                .thenExecute(() -> {
                    first[0] = inserting(h, at);
                    h.setBlock(at, turned(h.getBlockState(at)));
                    h.assertTrue(inserting(h, at) != first[0], "turning did not give the crafter a new part");
                })
                .thenWaitUntil(() -> h.assertTrue(hasInventory(inserting(h, at)), "the turned crafter has found no chest"))
                .thenSucceed();
    }

    /** The same block with the next value of its "pointing" property. */
    private static <T extends Comparable<T>> BlockState turned(BlockState state) {
        @SuppressWarnings("unchecked")
        Property<T> pointing = (Property<T>) state.getProperties().stream().filter(p -> p.getName().equals("pointing"))
                .findFirst().orElseThrow(IllegalStateException::new);
        T now = state.getValue(pointing);
        return state.setValue(pointing, pointing.getPossibleValues().stream().filter(v -> !v.equals(now)).findFirst()
                .orElseThrow(IllegalStateException::new));
    }

    /** The crafter's item inserting part, by name so that this class loads without Create. */
    private static Object inserting(GameTestHelper h, BlockPos at) {
        BlockEntity be = h.getBlockEntity(at);
        Collection<?> parts = (Collection<?>) call(be, "getAllBehaviours");
        return parts.stream().filter(b -> b.getClass().getSimpleName().equals("InvManipulationBehaviour")).findFirst()
                .orElseThrow(() -> new IllegalStateException("no inserting part in " + parts));
    }

    private static boolean hasInventory(Object part) {
        return (boolean) call(part, "hasInventory");
    }

    private static Object call(Object on, String method) {
        try {
            return on.getClass().getMethod(method).invoke(on);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException(e);
        }
    }
}
