package btcf.nmrecorder.mixin;

import api.achievement.AchievementHandler;
import btcf.nmrecorder.Recorder;
import net.minecraft.src.Achievement;
import net.minecraft.src.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The single place where BTW's achievement API unlocks something for a player. */
@Mixin(value = AchievementHandler.class, remap = false)
public abstract class AchievementHandlerMixin {
    @Inject(method = "triggerAchievement", at = @At("HEAD"))
    private static void nmrec$unlock(EntityPlayer player, Achievement achievement, CallbackInfo ci) {
        Recorder.onAchievement(player, achievement);
    }
}
