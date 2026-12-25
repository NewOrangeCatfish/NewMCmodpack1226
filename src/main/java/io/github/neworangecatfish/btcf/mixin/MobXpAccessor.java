package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Nightmare Mode: Blood Moon mobs give more experience. */
@Mixin(Mob.class)
public interface MobXpAccessor {
    @Accessor("xpReward")
    void btcf$setXpReward(int value);

    @Accessor("xpReward")
    int btcf$getXpReward();
}
