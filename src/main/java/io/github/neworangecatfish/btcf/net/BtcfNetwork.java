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

    /** The fat level (0 to 4) of a player, so every client in range can draw the wider torso. */
    public record FatSync(int entityId, int level) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId).writeByte(level);
        }

        static FatSync decode(FriendlyByteBuf buf) {
            return new FatSync(buf.readVarInt(), buf.readByte());
        }
    }

    /** What the date block needs to know: Nightmare Mode switched on, the world stage (0 to 3), whether a Blood Moon is on and the days left before the hardmode (0 when none). */
    public record HudSync(boolean nightmare, int stage, boolean bloodMoon, int hardmodeDays) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(nightmare).writeByte(stage).writeBoolean(bloodMoon).writeByte(hardmodeDays);
        }

        static HudSync decode(FriendlyByteBuf buf) {
            return new HudSync(buf.readBoolean(), buf.readByte(), buf.readBoolean(), buf.readByte());
        }
    }

    /** Whether the server runs the challenge Cancer Mode (the client then draws the rainbow sky and warped mobs). */
    public record CancerSync(boolean on) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(on);
        }

        static CancerSync decode(FriendlyByteBuf buf) {
            return new CancerSync(buf.readBoolean());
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
        CHANNEL.messageBuilder(FatSync.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FatSync::encode)
                .decoder(FatSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyFat(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(HudSync.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HudSync::encode)
                .decoder(HudSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyHud(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(CancerSync.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CancerSync::encode)
                .decoder(CancerSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyCancer(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void sendFat(ServerPlayer player, int level) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new FatSync(player.getId(), level));
    }

    /** Tells one watcher the fat level of a player who just came into range. */
    public static void sendFatTo(ServerPlayer watcher, ServerPlayer fat, int level) {
        if (watcher.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), new FatSync(fat.getId(), level));
    }

    public static void sendRespawnKind(ServerPlayer player, io.github.neworangecatfish.btcf.core.spawn.RespawnKind kind) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RespawnSync(kind.ordinal()));
    }

    public static void sendHud(ServerPlayer player, boolean nightmare, int stage, boolean bloodMoon, int hardmodeDays) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new HudSync(nightmare, stage, bloodMoon, hardmodeDays));
    }

    public static void sendCancer(ServerPlayer player, boolean on) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CancerSync(on));
    }

    public static void sendStatus(ServerPlayer player, int[] levels) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new StatusSync(levels[0], levels[1], levels[2], levels[3]));
    }

    private BtcfNetwork() {}
}
