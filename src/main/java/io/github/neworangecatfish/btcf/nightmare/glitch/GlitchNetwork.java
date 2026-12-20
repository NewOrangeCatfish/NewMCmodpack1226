package io.github.neworangecatfish.btcf.nightmare.glitch;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** One packet to one player: "start the Glitch Creeper scare". The only thing the server ever does to the player is send this. */
public final class GlitchNetwork {
    private GlitchNetwork() {}

    private static final String PROTOCOL = "1";
    private static SimpleChannel channel;

    public record Message(int seed) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(seed);
        }

        static Message decode(FriendlyByteBuf buf) {
            return new Message(buf.readVarInt());
        }
    }

    static synchronized void register() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BtcfInfo.MOD_ID, "glitch"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        channel.messageBuilder(Message.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Message::encode)
                .decoder(Message::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.nightmare.glitch.client.GlitchClient.start(msg.seed()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    /** Starts the scare on this player's screen. Does nothing for a player without a connection. */
    public static void send(ServerPlayer player, int seed) {
        if (channel == null || player.connection == null) {
            return;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> player), new Message(seed));
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(GlitchNetwork::register);
        }
    }
}
