package io.github.neworangecatfish.oat.mixin.mobs.search;

import java.util.function.Predicate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TargetingConditions.class)
public interface TargetingConditionsAccessor {
    @Accessor("selector")
    Predicate<LivingEntity> oat$selector();
}
