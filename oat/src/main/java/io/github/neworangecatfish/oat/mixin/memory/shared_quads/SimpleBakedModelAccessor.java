package io.github.neworangecatfish.oat.mixin.memory.shared_quads;

import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SimpleBakedModel.class)
public interface SimpleBakedModelAccessor {
    @Accessor("unculledFaces")
    List<BakedQuad> oat$unculled();

    @Accessor("culledFaces")
    Map<Direction, List<BakedQuad>> oat$culled();
}
