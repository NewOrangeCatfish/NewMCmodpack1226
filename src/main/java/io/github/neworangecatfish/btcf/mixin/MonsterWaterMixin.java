package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;

/** Nightmare Mode: flowing water does not push a monster that is after someone. */
@Mixin(Monster.class)
public abstract class MonsterWaterMixin {
    public boolean isPushedByFluid(FluidType type) {
        Monster self = (Monster) (Object) this;
        return !(NightmareState.enabled() && self.getTarget() != null) && self.isPushedByFluid();
    }
}
