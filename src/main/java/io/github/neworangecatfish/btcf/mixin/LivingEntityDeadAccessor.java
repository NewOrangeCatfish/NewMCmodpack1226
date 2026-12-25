package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets an eclipsed creeper stay alive after its own blast. */
@Mixin(LivingEntity.class)
public interface LivingEntityDeadAccessor {
    @Accessor("dead")
    void btcf$setDead(boolean dead);
}
