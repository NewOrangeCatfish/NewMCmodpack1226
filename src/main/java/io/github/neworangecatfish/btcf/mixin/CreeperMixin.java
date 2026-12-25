package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nightmare Mode: creeper blast radius grows with the world stage (3.375, 3.6, 4.2, plus 0.25 on a Blood Moon). */
@Mixin(Creeper.class)
public abstract class CreeperMixin {
    @org.spongepowered.asm.mixin.Shadow private int swell;
    @org.spongepowered.asm.mixin.Shadow private int maxSwell;

    @org.spongepowered.asm.mixin.Shadow public abstract int getSwellDir();

    /** Nightmare Mode: the creeper hops at the player 8 ticks before it blows up (not on sight). See CreeperJump. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void btcf$jumpBeforeBlast(CallbackInfo ci) {
        io.github.neworangecatfish.btcf.nightmare.CreeperJump.onTick((Creeper) (Object) this, swell, maxSwell, getSwellDir());
    }

    @ModifyArg(method = "explodeCreeper", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"),
            index = 4)
    private float btcf$nightmareBlast(float original) {
        if (!NightmareState.enabled()) {
            return original;
        }
        return io.github.neworangecatfish.btcf.nightmare.NightmareMobs.blastRadius((Creeper) (Object) this);
    }

    /** Nightmare Mode: an eclipsed creeper with a target outlives its blast, jumps clear and goes again. */
    @Redirect(method = "explodeCreeper", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Creeper;discard()V"))
    private void btcf$survive(Creeper self) {
        if (!io.github.neworangecatfish.btcf.nightmare.MobRemainders.survivesBlast(self)) {
            self.discard();
            return;
        }
        ((LivingEntityDeadAccessor) self).btcf$setDead(false);
        // a creeper that was lit by hand would otherwise blow up again and again
        self.getEntityData().set(CreeperAccessor.btcf$dataIsIgnited(), false);
        swell = 0;
        maxSwell = io.github.neworangecatfish.btcf.nightmare.MobRemainders.SECOND_FUSE;
    }

    /** M.E.A.: a creeper's blast starts at its middle, not at its feet. */
    @ModifyArg(method = "explodeCreeper", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"),
            index = 2)
    private double btcf$meaBlastHeight(double y) {
        if (!io.github.neworangecatfish.btcf.mea.MeaState.enabled()) {
            return y;
        }
        return y + ((Creeper) (Object) this).getBbHeight() * io.github.neworangecatfish.btcf.core.mea.MeaRules.CREEPER_BLAST_HEIGHT;
    }

    /** Nightmare creeper variants (Fire, Nitro, Obsidian, ...) blow up their own way instead of the vanilla blast. */
    @Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
    private void btcf$variantBlast(CallbackInfo ci) {
        if ((Object) this instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper variant) {
            variant.variantExplode();
            ci.cancel();
        }
    }
}
