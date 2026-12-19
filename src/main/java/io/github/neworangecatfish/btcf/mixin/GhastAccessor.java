package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Nightmare Mode: Blood Moon ghasts blow harder. */
@Mixin(Ghast.class)
public interface GhastAccessor {
    @Accessor("explosionPower")
    void btcf$setExplosionPower(int power);
}
