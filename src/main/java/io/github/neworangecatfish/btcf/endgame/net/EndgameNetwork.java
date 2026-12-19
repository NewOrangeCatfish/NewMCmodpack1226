package io.github.neworangecatfish.btcf.endgame.net;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** One packet for the End Game port: a fully possessed wolf starts its head spin (the client animates it and glows the eyes). */
public final class EndgameNetwork {
    private EndgameNetwork() {}

    private static final String PROTOCOL = "1";
    private static SimpleChannel channel;

    public record HeadSpin(int entityId) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
        }

        static HeadSpin decode(FriendlyByteBuf buf) {
            return new HeadSpin(buf.readVarInt());
        }
    }

    public static synchronized void register() {
        if (channel != null) return;
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BtcfInfo.MOD_ID, "endgame"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        channel.messageBuilder(HeadSpin.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HeadSpin::encode)
                .decoder(HeadSpin::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.endgame.client.ClientPossession.startHeadSpin(msg.entityId()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void headSpin(Entity wolf) {
        if (channel != null) channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> wolf), new HeadSpin(wolf.getId()));
    }
}
