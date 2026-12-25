package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.StatusHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * M.E.A. (EntityRendererMixin, MIT): a player stuck in a cobweb turns the camera at a quarter of the speed. Only while the server
 * runs M.E.A. (the HUD packet tells the client).
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void btcf$slowInWeb(Args args) {
        var player = this.minecraft.player;
        if (player != null && StatusHud.meaOn()
                && player.level().getBlockStatesIfLoaded(player.getBoundingBox().deflate(1.0E-7D)).anyMatch(s -> s.is(Blocks.COBWEB))) {
            args.set(0, (double) args.get(0) * 0.25D);
            args.set(1, (double) args.get(1) * 0.25D);
        }
    }
}
