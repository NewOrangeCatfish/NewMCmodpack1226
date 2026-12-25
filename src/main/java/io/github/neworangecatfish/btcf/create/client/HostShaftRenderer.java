package io.github.neworangecatfish.btcf.create.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws a short spinning Create shaft stub out of every shaft side of the hosted hopper, turntable and pulley (their BTW
 * block models are solid, so a shaft inside would never show). Used when Flywheel is off; {@link HostShaftVisual} does the same with Flywheel.
 */
public class HostShaftRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
    /** Shaft stub on the south side of a block, textured with Create's shaft textures (models/block/shaft_stub.json). */
    public static final PartialModel STUB = PartialModel.of(new ResourceLocation("btcf", "block/shaft_stub"));

    /**
     * Makes {@link #STUB} during mod loading. A partial model made later (when the first renderer is built) is never
     * baked and draws as a full magenta and black cube.
     */
    static void init() {}

    public HostShaftRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    /** The faces of the block a shaft sticks out of (the block's own {@code hasShaftTowards}). */
    static List<Direction> shaftSides(BlockState state, KineticBlockEntity be) {
        List<Direction> out = new ArrayList<>(2);
        if (state.getBlock() instanceof IRotate rotate && be.getLevel() != null) {
            for (Direction d : Direction.values()) {
                if (rotate.hasShaftTowards(be.getLevel(), be.getBlockPos(), state, d)) out.add(d);
            }
        }
        return out;
    }

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) return;
        BlockState state = be.getBlockState();
        float time = AnimationTickHolder.getRenderTime(be.getLevel());
        for (Direction direction : shaftSides(state, be)) {
            Direction.Axis axis = direction.getAxis();
            float offset = getRotationOffsetForPosition(be, be.getBlockPos(), axis);
            float angle = ((time * be.getSpeed() * 3f / 10) % 360 + offset) / 180f * (float) Math.PI;
            SuperByteBuffer stub = CachedBuffers.partialFacing(STUB, state, direction);
            kineticRotationTransform(stub, be, axis, angle, light);
            stub.renderInto(ms, buffer.getBuffer(RenderType.solid()));
        }
    }
}
