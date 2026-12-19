package btcf.nmrecorder.mixin;

import api.achievement.AchievementEventDispatcher;
import btcf.nmrecorder.Recorder;
import net.minecraft.src.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which event (and its data) is being handled, so an unlock can say what triggered it. */
@Mixin(value = AchievementEventDispatcher.class, remap = false)
public abstract class AchievementEventMixin {
    @Inject(method = "handleEvent", at = @At("HEAD"))
    private static void nmrec$start(AchievementEventDispatcher.AchievementEvent<?> type, EntityPlayer player, Object data, CallbackInfo ci) {
        Recorder.achievementEventStart(type, data);
    }

    @Inject(method = "handleEvent", at = @At("RETURN"))
    private static void nmrec$end(AchievementEventDispatcher.AchievementEvent<?> type, EntityPlayer player, Object data, CallbackInfo ci) {
        Recorder.achievementEventEnd();
    }
}
