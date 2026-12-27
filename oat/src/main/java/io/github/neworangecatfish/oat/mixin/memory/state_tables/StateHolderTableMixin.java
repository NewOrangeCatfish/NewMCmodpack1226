package io.github.neworangecatfish.oat.mixin.memory.state_tables;

import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Table;
import io.github.neworangecatfish.oat.memory.StateTables;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StateHolder.class)
public abstract class StateHolderTableMixin<S> {
    @Shadow
    @Final
    private ImmutableMap<Property<?>, Comparable<?>> values;

    @Shadow
    private Table<Property<?>, Comparable<?>, S> neighbours;

    @Inject(method = "populateNeighbours", at = @At("HEAD"), cancellable = true)
    private void oat$oneTablePerBlock(Map<Map<Property<?>, Comparable<?>>, S> all, CallbackInfo ci) {
        if (neighbours != null) {
            return; // vanilla complains about a second call
        }
        Table<Property<?>, Comparable<?>, S> table = StateTables.tableFor(all, values);
        if (table != null) {
            neighbours = table;
            ci.cancel();
        }
    }
}
