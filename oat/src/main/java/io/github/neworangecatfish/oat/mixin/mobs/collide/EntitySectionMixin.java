package io.github.neworangecatfish.oat.mixin.mobs.collide;

import io.github.neworangecatfish.oat.mobs.SolidCount;
import io.github.neworangecatfish.oat.mobs.SolidEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntitySection.class)
public abstract class EntitySectionMixin implements SolidCount {
    @Unique
    private int oat$solid;

    @Inject(method = "add", at = @At("TAIL"))
    private void oat$countAdded(EntityAccess added, CallbackInfo ci) {
        if (added instanceof Entity entity && SolidEntities.isSolid(entity)) {
            oat$solid++;
        }
    }

    @Inject(method = "remove", at = @At("RETURN"))
    private void oat$countRemoved(EntityAccess removed, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && removed instanceof Entity entity && SolidEntities.isSolid(entity)) {
            oat$solid--;
        }
    }

    @Override
    public int oat$solid() {
        return oat$solid;
    }
}
