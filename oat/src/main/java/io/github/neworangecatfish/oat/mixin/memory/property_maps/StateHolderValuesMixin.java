package io.github.neworangecatfish.oat.mixin.memory.property_maps;

import com.google.common.collect.ImmutableMap;
import io.github.neworangecatfish.oat.memory.SharedMaps;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StateHolder.class)
public abstract class StateHolderValuesMixin {
    @Shadow
    @Final
    @Mutable
    private ImmutableMap<Property<?>, Comparable<?>> values;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oat$shareValues(CallbackInfo ci) {
        values = SharedMaps.share(values);
    }
}
