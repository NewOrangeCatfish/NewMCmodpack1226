package io.github.neworangecatfish.oat.memory;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A check for the memory part, only with {@code -Doat.memory.dump=file}: writes down, for every variant of every block of
 * every installed mod, what it looks like and what it answers. Two starts, with the part on and off, must write the same
 * file.
 */
@Mod.EventBusSubscriber(modid = "oat", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BlockDump {
    /** A reload builds the models again: the first file is as named, the later ones get .1, .2 and so on. */
    private static int builds;

    private BlockDump() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBaked(ModelEvent.BakingCompleted event) throws IOException {
        String file = System.getProperty("oat.memory.dump");
        if (file == null) {
            return;
        }
        Path to = Path.of(builds == 0 ? file : file + "." + builds);
        builds++;
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(to, StandardCharsets.UTF_8))) {
            for (Block block : ForgeRegistries.BLOCKS) {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    out.println(state + " | changes " + attempt(() -> changes(state)) + " | shapes " + attempt(() -> shapes(state))
                            + " | model " + attempt(() -> model(event.getModels().get(BlockModelShaper.stateToModelLocation(state)), state)));
                }
            }
        }
    }

    private interface Text {
        String get() throws Exception;
    }

    private static String attempt(Text text) {
        try {
            return text.get();
        } catch (Exception e) {
            return "failed " + e.getClass().getSimpleName();
        }
    }

    private static String changes(BlockState state) {
        StringBuilder b = new StringBuilder();
        for (Property<?> property : state.getProperties()) {
            for (Comparable<?> value : property.getPossibleValues()) {
                b.append(Block.getId(with(state, property, value))).append(',');
            }
        }
        return b.toString();
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, Comparable<?> value) {
        return state.setValue(property, property.getValueClass().cast(value));
    }

    private static String shapes(BlockState state) {
        if (state.getBlock().hasDynamicShape()) {
            return "dynamic";
        }
        StringBuilder b = new StringBuilder(boxes(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)));
        for (Direction side : Direction.values()) {
            if (state.canOcclude()) {
                b.append(boxes(state.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side)));
            }
            for (SupportType support : SupportType.values()) {
                b.append(state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side, support) ? '1' : '0');
            }
        }
        return Integer.toHexString(b.toString().hashCode());
    }

    private static String boxes(VoxelShape shape) {
        return shape.toAabbs().toString();
    }

    private static String model(BakedModel model, BlockState state) {
        if (model == null) {
            return "none";
        }
        List<Object> seen = new ArrayList<>();
        List<Direction> sides = new ArrayList<>(Arrays.asList(Direction.values()));
        sides.add(null);
        for (Direction side : sides) {
            for (BakedQuad q : model.getQuads(state, side, RandomSource.create(42), ModelData.EMPTY, null)) {
                seen.add(Arrays.hashCode(q.getVertices()) + " " + q.getTintIndex() + " " + q.getDirection() + " "
                        + q.getSprite().contents().name() + " " + q.isShade() + " " + q.hasAmbientOcclusion());
            }
        }
        return seen.size() + " faces " + Integer.toHexString(seen.hashCode()) + " " + model.useAmbientOcclusion()
                + " " + model.isGui3d() + " " + model.getParticleIcon(ModelData.EMPTY).contents().name();
    }
}
