package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nightmare Mode: creeper blast radius grows with the world stage (3.375, 3.6, 4.2, plus 0.25 on a Blood Moon). */
@Mixin(Creeper.class)
public abstract class CreeperMixin {
    @ModifyArg(method = "explodeCreeper", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"),
            index = 4)
    private float btcf$nightmareBlast(float original) {
        if (!NightmareState.enabled()) {
            return original;
        }
        return io.github.neworangecatfish.btcf.nightmare.NightmareMobs.blastRadius((Creeper) (Object) this);
    }
}
