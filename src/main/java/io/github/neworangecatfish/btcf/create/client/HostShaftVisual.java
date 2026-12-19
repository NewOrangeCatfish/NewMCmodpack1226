package io.github.neworangecatfish.btcf.create.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.AbstractInstance;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.model.Models;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Direction;

/** Flywheel side of {@link HostShaftRenderer}: a spinning shaft stub on every shaft side of a hosted BTW machine. */
public class HostShaftVisual<T extends KineticBlockEntity> extends KineticBlockEntityVisual<T> {
    private final List<RotatingInstance> stubs = new ArrayList<>(2);

    public HostShaftVisual(VisualizationContext context, T be, float partialTick) {
        super(context, be, partialTick);
        for (Direction d : HostShaftRenderer.shaftSides(be.getBlockState(), be)) {
            RotatingInstance stub = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(HostShaftRenderer.STUB))
                    .createInstance();
            stub.setup(be).setPosition(getVisualPosition()).rotateToFace(Direction.SOUTH, d).setChanged();
            stubs.add(stub);
        }
    }

    @Override
    public void update(float pt) {
        for (RotatingInstance stub : stubs) stub.setup(blockEntity).setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        relight(stubs.toArray(FlatLit[]::new));
    }

    @Override
    protected void _delete() {
        stubs.forEach(AbstractInstance::delete);
        stubs.clear();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        stubs.forEach(consumer);
    }
}
