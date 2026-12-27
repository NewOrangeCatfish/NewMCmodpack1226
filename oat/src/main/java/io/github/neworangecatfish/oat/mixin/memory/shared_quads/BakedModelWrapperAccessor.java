package io.github.neworangecatfish.oat.mixin.memory.shared_quads;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraftforge.client.model.BakedModelWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = BakedModelWrapper.class, remap = false)
public interface BakedModelWrapperAccessor {
    @Accessor(value = "originalModel", remap = false)
    BakedModel oat$inner();
}
