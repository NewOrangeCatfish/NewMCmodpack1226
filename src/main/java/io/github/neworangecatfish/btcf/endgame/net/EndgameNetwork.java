package io.github.neworangecatfish.btcf.endgame.net;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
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

    /** Where the client's compasses point: a beacon, or nothing (their own rule). */
    public record CompassPull(ResourceLocation dimension, BlockPos pos) {
        void encode(FriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension);
            buf.writeBoolean(pos != null);
            if (pos != null) buf.writeBlockPos(pos);
        }

        static CompassPull decode(FriendlyByteBuf buf) {
            ResourceLocation dimension = buf.readResourceLocation();
            return new CompassPull(dimension, buf.readBoolean() ? buf.readBlockPos() : null);
        }
    }

    /** An experience orb of a dying dragon, so the client does not draw it flying to the player. */
    public record DragonOrb(int entityId) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
        }

        static DragonOrb decode(FriendlyByteBuf buf) {
            return new DragonOrb(buf.readVarInt());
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
        channel.messageBuilder(CompassPull.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CompassPull::encode)
                .decoder(CompassPull::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.endgame.client.ClientCompass.pull(msg.dimension(), msg.pos()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        channel.messageBuilder(DragonOrb.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DragonOrb::encode)
                .decoder(DragonOrb::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.endgame.client.ClientCompass.dragonOrb(msg.entityId()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void compassPull(ServerPlayer player, ResourceLocation dimension, BlockPos pos) {
        if (channel != null) channel.send(PacketDistributor.PLAYER.with(() -> player), new CompassPull(dimension, pos));
    }

    public static void dragonOrb(ServerPlayer player, Entity orb) {
        if (channel != null) channel.send(PacketDistributor.PLAYER.with(() -> player), new DragonOrb(orb.getId()));
    }

    public static void headSpin(Entity wolf) {
        if (channel != null) channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> wolf), new HeadSpin(wolf.getId()));
    }
}
