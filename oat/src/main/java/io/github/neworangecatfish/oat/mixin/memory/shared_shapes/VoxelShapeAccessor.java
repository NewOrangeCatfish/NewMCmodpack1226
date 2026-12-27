package io.github.neworangecatfish.oat.mixin.memory.shared_shapes;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VoxelShape.class)
public interface VoxelShapeAccessor {
    @Accessor("shape")
    DiscreteVoxelShape oat$cells();

    @Invoker("getCoords")
    DoubleList oat$coords(Direction.Axis axis);
}
