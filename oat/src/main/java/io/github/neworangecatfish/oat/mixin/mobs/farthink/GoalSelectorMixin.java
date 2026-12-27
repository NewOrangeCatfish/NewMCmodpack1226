package io.github.neworangecatfish.oat.mixin.mobs.farthink;

import io.github.neworangecatfish.oat.mobs.SearchPause;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GoalSelector.class)
public abstract class GoalSelectorMixin implements SearchPause {
    @Unique
    private int oat$paused;

    @Redirect(method = "tick", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/WrappedGoal;canUse()Z"))
    private boolean oat$canUse(WrappedGoal goal) {
        if (oat$paused == ALL || oat$paused == AVOID && goal.getGoal() instanceof AvoidEntityGoal) {
            return false;
        }
        return goal.canUse();
    }

    @Override
    public void oat$pause(int what) {
        oat$paused = what;
    }

    @Override
    public int oat$paused() {
        return oat$paused;
    }
}
