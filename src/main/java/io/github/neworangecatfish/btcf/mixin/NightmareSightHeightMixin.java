package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.MonsterTrickRules;
import io.github.neworangecatfish.btcf.mob.ShadowZombie;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: monsters see further up and down when they look for a target. */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NightmareSightHeightMixin extends TargetGoal {
    private NightmareSightHeightMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @ModifyConstant(method = "getTargetSearchArea", constant = @Constant(doubleValue = 4.0D))
    private double btcf$height(double height) {
        if (!(this.mob instanceof Monster) || !NightmareState.enabled()) {
            return height;
        }
        return MonsterTrickRules.sightHeight(this.mob instanceof AbstractSkeleton, this.mob instanceof ShadowZombie);
    }
}
