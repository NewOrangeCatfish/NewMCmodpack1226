package io.github.neworangecatfish.oat.mixin.mobs.farthink;

import io.github.neworangecatfish.oat.mobs.FarThink;
import io.github.neworangecatfish.oat.mobs.SearchPause;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobAiStepMixin {
    @Shadow @Final public GoalSelector goalSelector;
    @Shadow @Final public GoalSelector targetSelector;

    @Inject(method = "serverAiStep", at = @At("HEAD"))
    private void oat$decide(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        int tick = level.getServer().getTickCount();
        // Vanilla only looks for new goals on every second tick; on the others there is nothing to decide.
        if ((tick + mob.getId()) % 2 != 0 && mob.tickCount > 1) {
            return;
        }
        boolean slow = !FarThink.turn(tick, mob.getId()) && FarThink.far(mob, level.players());
        ((SearchPause) targetSelector).oat$pause(slow ? SearchPause.ALL : SearchPause.NONE);
        ((SearchPause) goalSelector).oat$pause(slow ? SearchPause.AVOID : SearchPause.NONE);
    }
}
