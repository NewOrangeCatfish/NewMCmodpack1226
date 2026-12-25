package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.villager.VillageZombies;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skeletons do not catch fire in daylight (owner, playtest 1, 2026-12-19: skeletons made by the sun-killed zombie rule kept
 * burning), and neither do a village's own zombie villagers (see {@link VillageZombies}). Vanilla asks
 * {@code Mob.isSunBurnTick()}; for those the answer is no. Zombies and other mobs keep the vanilla rule.
 */
@Mixin(Mob.class)
public abstract class MobSunBurnMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void btcf$skeletonsDoNotBurn(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof AbstractSkeleton || VillageZombies.isFromVillage((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
