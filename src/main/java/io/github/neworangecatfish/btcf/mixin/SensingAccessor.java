package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.Sensing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** M.E.A.: lets the sight rules find the mob a Sensing belongs to. */
@Mixin(Sensing.class)
public interface SensingAccessor {
    @Accessor("mob")
    Mob btcf$mob();
}
