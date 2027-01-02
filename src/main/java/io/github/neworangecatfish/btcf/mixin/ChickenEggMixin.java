package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nightmare Mode: a hen that lays may lay a second egg (one time in three) and then a third (one time in three again). Read
 * from Nightmare Mode 1.1.6 by elmi2305, MIT; new code.
 */
@Mixin(Chicken.class)
public abstract class ChickenEggMixin {

    @Inject(method = "aiStep", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/entity/animal/Chicken;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private void btcf$moreEggs(CallbackInfo ci) {
        Chicken hen = (Chicken) (Object) this;
        if (NightmareState.enabled() && hen.getRandom().nextInt(3) == 0) {
            hen.spawnAtLocation(Items.EGG);
            if (hen.getRandom().nextInt(3) == 0) {
                hen.spawnAtLocation(Items.EGG);
            }
        }
    }
}
