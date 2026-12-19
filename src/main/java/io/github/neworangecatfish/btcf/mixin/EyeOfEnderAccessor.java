package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the corpse eye decide whether the thrown eye drops again (vanilla rolls 4 in 5). */
@Mixin(EyeOfEnder.class)
public interface EyeOfEnderAccessor {
    @Accessor("surviveAfterDeath")
    void btcf$setSurviveAfterDeath(boolean value);
}
