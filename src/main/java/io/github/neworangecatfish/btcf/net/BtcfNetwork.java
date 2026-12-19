package io.github.neworangecatfish.btcf.net;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** One packet: the four status ladder levels of the local player, so the client can block sprint and jump and slow mining. */
public final class BtcfNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BtcfInfo.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    public record StatusSync(int gloom, int hunger, int health, int fat) {
        void encode(FriendlyByteBuf buf) {
            buf.writeByte(gloom).writeByte(hunger).writeByte(health).writeByte(fat);
        }

        static StatusSync decode(FriendlyByteBuf buf) {
            return new StatusSync(buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte());
        }
    }

    /** The death screen label for the dying player (see {@code RespawnKind}). */
    public record RespawnSync(int kind) {
        void encode(FriendlyByteBuf buf) {
            buf.writeByte(kind);
        }

        static RespawnSync decode(FriendlyByteBuf buf) {
            return new RespawnSync(buf.readByte());
        }
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.messageBuilder(StatusSync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StatusSync::encode)
                .decoder(StatusSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.apply(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(RespawnSync.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RespawnSync::encode)
                .decoder(RespawnSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyRespawn(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void sendRespawnKind(ServerPlayer player, io.github.neworangecatfish.btcf.core.spawn.RespawnKind kind) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RespawnSync(kind.ordinal()));
    }

    public static void sendStatus(ServerPlayer player, int[] levels) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new StatusSync(levels[0], levels[1], levels[2], levels[3]));
    }

    private BtcfNetwork() {}
}
