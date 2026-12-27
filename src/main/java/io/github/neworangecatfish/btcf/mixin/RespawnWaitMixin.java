package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A respawn waits, on the death screen, until the chunks of the hardcore spawn are made. Forge has no event for the
 * request itself. The injection is at the second {@code PlayerList.respawn}: the one after a death, not the one after the
 * end credits.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RespawnWaitMixin {
    @Inject(method = "handleClientCommand", cancellable = true, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;Z)Lnet/minecraft/server/level/ServerPlayer;"))
    private void btcf$waitForNewPlace(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        if (HardcoreSpawn.holdRespawn((ServerGamePacketListenerImpl) (Object) this)) {
            ci.cancel();
        }
    }
}
