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
    /**
     * Wire version of the "main" channel. Bump it whenever a packet record below changes its fields or a packet is added, so a client
     * and a server of different builds are refused at the join screen instead of failing while a packet is decoded (the step to "2"
     * came late: the status HUD packet grew two fields and the Master of Time packets were added while it was still "1").
     * {@code NetworkWireFormatTest} pins the byte size of every packet and this value together.
     */
    static final String PROTOCOL = "8";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BtcfInfo.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    /** The four ladder levels, and what the hunger bar draws (see {@code HungerBar}): fat in steps of 0 to 80, food points of 0 to 60. */
    public record StatusSync(int gloom, int hunger, int health, int fat, int fatSteps, int food) {
        void encode(FriendlyByteBuf buf) {
            buf.writeByte(gloom).writeByte(hunger).writeByte(health).writeByte(fat).writeByte(fatSteps).writeByte(food);
        }

        static StatusSync decode(FriendlyByteBuf buf) {
            return new StatusSync(buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte());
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

    /**
     * What the date block and the sky need to know: Nightmare Mode switched on, the world stage (0 to 3), whether a Blood Moon is on, the
     * days left before the hardmode (0 when none), whether the Hell event is on, the challenge modes that are on (bits of ModeFlags),
     * whether a solar eclipse is on and the ticks this player has played (for the real timer; the client gets no statistics on its own).
     */
    public record HudSync(boolean nightmare, int stage, boolean bloodMoon, int hardmodeDays, boolean hell, int modes, boolean eclipse, int playTicks) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(nightmare).writeByte(stage).writeBoolean(bloodMoon).writeByte(hardmodeDays).writeBoolean(hell).writeShort(modes).writeBoolean(eclipse);
            buf.writeInt(playTicks);
        }

        static HudSync decode(FriendlyByteBuf buf) {
            return new HudSync(buf.readBoolean(), buf.readByte(), buf.readBoolean(), buf.readByte(), buf.readBoolean(), buf.readUnsignedShort(),
                    buf.readBoolean(), buf.readInt());
        }
    }

    /** Master of Time: the world speed (a multiplier of normal) and whether the world is frozen, so the client can follow it. */
    public record TimeSync(float rate, boolean frozen) {
        void encode(FriendlyByteBuf buf) {
            buf.writeFloat(rate).writeBoolean(frozen);
        }

        static TimeSync decode(FriendlyByteBuf buf) {
            return new TimeSync(buf.readFloat(), buf.readBoolean());
        }
    }

    /** Master of Time key press, client to server: action {@link TimeKey#RESET}, RATE (with value), FREEZE, UNFREEZE or STEP. */
    public record TimeKey(int action, float value) {
        public static final int RESET = 0;
        public static final int RATE = 1;
        public static final int FREEZE = 2;
        public static final int UNFREEZE = 3;
        public static final int STEP = 4;

        void encode(FriendlyByteBuf buf) {
            buf.writeByte(action).writeFloat(value);
        }

        static TimeKey decode(FriendlyByteBuf buf) {
            return new TimeKey(buf.readByte(), buf.readFloat());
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

    /** The difficulty parameters the client predicts with (see {@code ModeSnapshot}). */
    public record ModeSync(float noToolHardness, float stoneToolSpeed, boolean placeInAir) {
        void encode(FriendlyByteBuf buf) {
            buf.writeFloat(noToolHardness).writeFloat(stoneToolSpeed).writeBoolean(placeInAir);
        }

        static ModeSync decode(FriendlyByteBuf buf) {
            return new ModeSync(buf.readFloat(), buf.readFloat(), buf.readBoolean());
        }
    }

    /** How much of the mind is left, 0 to 1, for the bar in the Underworld. */
    public record SanitySync(float share) {
        void encode(FriendlyByteBuf buf) {
            buf.writeFloat(share);
        }

        static SanitySync decode(FriendlyByteBuf buf) {
            return new SanitySync(buf.readFloat());
        }
    }

    /** A one-off push for the client's own screen: fear, the ritual's blink, or the hunger bar's twitch after effort. */
    public record ClientCue(int kind, float a, float b) {
        /** Raise fear to at least {@code a}. */
        public static final int FEAR_FLOOR = 0;
        /** Add {@code a} to fear, not past {@code b}. */
        public static final int FEAR_ADD = 1;
        /** Close the eyes, hold, open them. */
        public static final int BLINK = 2;
        /** The hunger bar twitches: the player just exerted themself. */
        public static final int EFFORT = 3;

        void encode(FriendlyByteBuf buf) {
            buf.writeByte(kind).writeFloat(a).writeFloat(b);
        }

        static ClientCue decode(FriendlyByteBuf buf) {
            return new ClientCue(buf.readByte(), buf.readFloat(), buf.readFloat());
        }
    }

    public static void sendCue(ServerPlayer player, int kind, float a, float b) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClientCue(kind, a, b));
    }

    public static void sendSanity(ServerPlayer player, float share) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SanitySync(share));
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
        CHANNEL.messageBuilder(TimeSync.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TimeSync::encode)
                .decoder(TimeSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyTime(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(ModeSync.class, 7, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ModeSync::encode)
                .decoder(ModeSync::decode)
                .consumerMainThread((msg, ctx) -> {
                    io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.setClient(
                            new io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot(msg.noToolHardness(), msg.stoneToolSpeed(), msg.placeInAir()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(SanitySync.class, 8, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SanitySync::encode)
                .decoder(SanitySync::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.underworld.client.SanityHud.apply(msg.share()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(ClientCue.class, 9, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientCue::encode)
                .decoder(ClientCue::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientStatusHandler.applyCue(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(TimeKey.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TimeKey::encode)
                .decoder(TimeKey::decode)
                .consumerMainThread((msg, ctx) -> {
                    var sender = ctx.get().getSender();
                    if (sender != null) {
                        io.github.neworangecatfish.btcf.time.MasterOfTimeKeys.handle(sender, msg);
                    }
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void sendMode(ServerPlayer player, io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot mode) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ModeSync(mode.noToolHardness(), mode.stoneToolSpeed(), mode.placeInAir()));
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

    public static void sendHud(ServerPlayer player, boolean nightmare, int stage, boolean bloodMoon, int hardmodeDays, boolean hell, int modes,
            boolean eclipse, int playTicks) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new HudSync(nightmare, stage, bloodMoon, hardmodeDays, hell, modes, eclipse, playTicks));
    }

    public static void sendTime(ServerPlayer player, float rate, boolean frozen) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TimeSync(rate, frozen));
    }

    public static void sendTimeToAll(float rate, boolean frozen) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new TimeSync(rate, frozen));
    }

    public static void sendCancer(ServerPlayer player, boolean on) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CancerSync(on));
    }

    public static void sendStatus(ServerPlayer player, int[] levels, int fatSteps, int food) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new StatusSync(levels[0], levels[1], levels[2], levels[3], fatSteps, food));
    }

    private BtcfNetwork() {}
}
