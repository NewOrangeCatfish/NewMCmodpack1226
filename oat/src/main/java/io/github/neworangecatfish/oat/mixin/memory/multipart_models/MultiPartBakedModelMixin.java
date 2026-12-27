package io.github.neworangecatfish.oat.mixin.memory.multipart_models;

import java.util.BitSet;
import java.util.Map;

import io.github.neworangecatfish.oat.memory.SelectorMap;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPartBakedModel.class)
public abstract class MultiPartBakedModelMixin {
    @Shadow
    @Final
    @Mutable
    private Map<BlockState, BitSet> selectorCache;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oat$threadSafe(CallbackInfo ci) {
        selectorCache = new SelectorMap<>();
    }
}
