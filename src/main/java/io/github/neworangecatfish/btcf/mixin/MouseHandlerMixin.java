package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.StatusHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * M.E.A. (EntityRendererMixin, MIT): a player stuck in a cobweb turns the camera at a quarter of the speed. Only while the server
 * runs M.E.A. (the HUD packet tells the client). Two {@code @ModifyArg}: {@code @ModifyArgs} does not work on Forge (its
 * generated {@code Args} class cannot be loaded), and the client stops at startup.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double btcf$slowYawInWeb(double yaw) {
        return yaw * btcf$webFactor();
    }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
    private double btcf$slowPitchInWeb(double pitch) {
        return pitch * btcf$webFactor();
    }

    @Unique
    private double btcf$webFactor() {
        var player = this.minecraft.player;
        boolean stuck = player != null && StatusHud.meaOn()
                && player.level().getBlockStatesIfLoaded(player.getBoundingBox().deflate(1.0E-7D)).anyMatch(s -> s.is(Blocks.COBWEB));
        return stuck ? 0.25D : 1.0D;
    }
}
