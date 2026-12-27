package io.github.neworangecatfish.oat.mixin.mobs.farthink;

import io.github.neworangecatfish.oat.mobs.SearchPause;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GoalSelector.class)
public abstract class GoalSelectorMixin implements SearchPause {
    @Unique
    private boolean oat$paused;

    @Redirect(method = "tick", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/WrappedGoal;canUse()Z"))
    private boolean oat$canUse(WrappedGoal goal) {
        // Only the searches wait. Other goals may count how often they are asked (a phantom times its look for players so).
        if (oat$paused && (goal.getGoal() instanceof NearestAttackableTargetGoal || goal.getGoal() instanceof AvoidEntityGoal)) {
            return false;
        }
        return goal.canUse();
    }

    @Override
    public void oat$pause(boolean searches) {
        oat$paused = searches;
    }

    @Override
    public boolean oat$paused() {
        return oat$paused;
    }
}
