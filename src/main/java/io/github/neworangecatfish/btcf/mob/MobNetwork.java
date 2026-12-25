package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** One packet for the mob port: the hunger level of an animal, so the client can draw the famished and starving skins. */
public final class MobNetwork {
    private MobNetwork() {}

    private static final String PROTOCOL = "1";
    private static SimpleChannel channel;

    public record HungerLevel(int entityId, int level) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId).writeByte(level);
        }

        static HungerLevel decode(FriendlyByteBuf buf) {
            return new HungerLevel(buf.readVarInt(), buf.readByte());
        }
    }

    /** Whether a cow holds milk, so the client draws its udder. */
    public record Milk(int entityId, boolean got) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId).writeBoolean(got);
        }

        static Milk decode(FriendlyByteBuf buf) {
            return new Milk(buf.readVarInt(), buf.readBoolean());
        }
    }

    /** A squid tentacle attack: the tick it is at and the world point the tip aims for, so the client can draw the arm. */
    public record Tentacle(int entityId, int tick, double x, double y, double z) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId).writeVarInt(tick).writeDouble(x).writeDouble(y).writeDouble(z);
        }

        static Tentacle decode(FriendlyByteBuf buf) {
            return new Tentacle(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble());
        }
    }

    /** The Nightmare Mode variant of a skeleton (ordinal of SkeletonVariant, 0 for none), so the client can draw its skin. */
    public record SkeletonVariantMsg(int entityId, int variant) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId).writeByte(variant);
        }

        static SkeletonVariantMsg decode(FriendlyByteBuf buf) {
            return new SkeletonVariantMsg(buf.readVarInt(), buf.readByte());
        }
    }

    /** An animal kicks: clients swing its hind legs back for {@code ClientKick.TICKS} ticks. */
    public record Kick(int entityId) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entityId);
        }

        static Kick decode(FriendlyByteBuf buf) {
            return new Kick(buf.readVarInt());
        }
    }

    /** Called once from the common setup. */
    static synchronized void register() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(BtcfInfo.MOD_ID, "mobs"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
        channel.messageBuilder(HungerLevel.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HungerLevel::encode)
                .decoder(HungerLevel::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.client.ClientHunger.set(msg.entityId(), msg.level()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        channel.messageBuilder(Tentacle.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Tentacle::encode)
                .decoder(Tentacle::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.client.ClientSquid.set(msg));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        channel.messageBuilder(Milk.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Milk::encode)
                .decoder(Milk::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.client.CowUdder.set(msg.entityId(), msg.got()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        channel.messageBuilder(SkeletonVariantMsg.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkeletonVariantMsg::encode)
                .decoder(SkeletonVariantMsg::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.client.SkeletonSkins.set(msg.entityId(), msg.variant()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
        channel.messageBuilder(Kick.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Kick::encode)
                .decoder(Kick::decode)
                .consumerMainThread((msg, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.client.ClientKick.start(msg.entityId()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void sendSkeletonVariant(Entity skeleton, int variant) {
        if (channel != null && !skeleton.level().isClientSide()) {
            channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> skeleton), new SkeletonVariantMsg(skeleton.getId(), variant));
        }
    }

    public static void sendKick(Entity animal) {
        if (channel != null && !animal.level().isClientSide()) {
            channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> animal), new Kick(animal.getId()));
        }
    }

    public static void sendMilk(Entity cow, boolean got) {
        if (channel != null && !cow.level().isClientSide()) {
            channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> cow), new Milk(cow.getId(), got));
        }
    }

    public static void sendTentacle(Entity squid, int tick, net.minecraft.world.phys.Vec3 tip) {
        if (channel != null) {
            channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> squid), new Tentacle(squid.getId(), tick, tip.x, tip.y, tip.z));
        }
    }

    public static void sendToTrackers(Entity animal, int level) {
        if (channel != null) {
            channel.send(PacketDistributor.TRACKING_ENTITY.with(() -> animal), new HungerLevel(animal.getId(), level));
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(MobNetwork::register);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Tracking {
        @SubscribeEvent
        public static void startTracking(PlayerEvent.StartTracking event) {
            if (channel != null && event.getEntity() instanceof ServerPlayer player) {
                if (event.getTarget() instanceof net.minecraft.world.entity.animal.Cow cow && CowMilk.gotMilk(cow)) {
                    channel.send(PacketDistributor.PLAYER.with(() -> player), new Milk(cow.getId(), true));
                }
                if (event.getTarget() instanceof net.minecraft.world.entity.monster.Skeleton) {
                    int variant = io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.of(event.getTarget()).ordinal();
                    if (variant > 0) {
                        channel.send(PacketDistributor.PLAYER.with(() -> player), new SkeletonVariantMsg(event.getTarget().getId(), variant));
                    }
                }
                AnimalEvents.cap(event.getTarget()).ifPresent(c -> {
                    int shown = Math.max(c.visualLevel, c.hunger.level());
                    if (shown > 0) {
                        channel.send(PacketDistributor.PLAYER.with(() -> player), new HungerLevel(event.getTarget().getId(), shown));
                    }
                });
            }
        }
    }
}
