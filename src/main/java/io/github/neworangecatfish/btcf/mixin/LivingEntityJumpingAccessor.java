package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a rider is holding the jump key (the server has it from the input packet). */
@Mixin(LivingEntity.class)
public interface LivingEntityJumpingAccessor {
    @Accessor("jumping")
    boolean btcf$isJumping();

    @Accessor("jumping")
    void btcf$setJumpingFlag(boolean jumping);
}
