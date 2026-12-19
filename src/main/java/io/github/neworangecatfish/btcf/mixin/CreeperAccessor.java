package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Nightmare Mode: lets spawn rules make a creeper charged. */
@Mixin(Creeper.class)
public interface CreeperAccessor {
    @Accessor("DATA_IS_POWERED")
    static EntityDataAccessor<Boolean> btcf$dataIsPowered() {
        throw new AssertionError();
    }

    /** Fuse length in ticks (vanilla 30). */
    @org.spongepowered.asm.mixin.gen.Accessor("maxSwell")
    void btcf$setMaxSwell(int ticks);
}
