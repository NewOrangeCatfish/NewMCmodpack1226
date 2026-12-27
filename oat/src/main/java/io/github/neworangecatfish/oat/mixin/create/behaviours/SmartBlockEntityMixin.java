package io.github.neworangecatfish.oat.mixin.create.behaviours;

import java.util.Map;
import java.util.function.Consumer;

import io.github.neworangecatfish.oat.create.TickingBehaviours;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Create machine ticks only those of its behaviours that do something when ticked. */
@Pseudo
@Mixin(targets = "com.simibubi.create.foundation.blockEntity.SmartBlockEntity", remap = false)
public abstract class SmartBlockEntityMixin {
    @Shadow
    @Final
    private Map<?, ?> behaviours;

    @Unique
    private Object[] oat$ticking;

    @Redirect(method = "tick", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/blockEntity/SmartBlockEntity;forEachBehaviour(Ljava/util/function/Consumer;)V"))
    private void oat$tickThoseWithWork(@Coerce BlockEntity self, Consumer<Object> tick) {
        Object[] ticking = oat$ticking;
        if (ticking == null) {
            oat$ticking = ticking = TickingBehaviours.of(behaviours.values());
        }
        for (Object behaviour : ticking) {
            tick.accept(behaviour);
        }
    }

    // Everywhere Create changes a machine's behaviours, the list is made again at the next tick.
    @Inject(method = {"initialize", "read", "attachBehaviourLate", "removeBehaviour"}, at = @At("RETURN"), require = 4)
    private void oat$behavioursChanged(CallbackInfo ci) {
        oat$ticking = null;
    }
}
