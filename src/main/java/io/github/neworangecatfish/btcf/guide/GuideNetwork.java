package io.github.neworangecatfish.btcf.guide;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Two packets: the key press (client to server, no data) and the answer with the book to open (server to client). The server
 * decides because the guide slot lives in the player data of the server.
 */
public final class GuideNetwork {
    private GuideNetwork() {}

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BtcfInfo.MOD_ID, "guide"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    /** Client to server: open my guide book. */
    public record OpenRequest() {}

    /** Server to client: open this book. */
    public record OpenBook(ItemStack stack) {}

    private static boolean registered;

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.messageBuilder(OpenRequest.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, buf) -> {})
                .decoder(buf -> new OpenRequest())
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    if (sender != null) {
                        GuideRules.handleOpenRequest(sender);
                    }
                    ctx.get().setPacketHandled(true);
                })
                .add();
        CHANNEL.messageBuilder(OpenBook.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, buf) -> buf.writeItem(m.stack()))
                .decoder((FriendlyByteBuf buf) -> new OpenBook(buf.readItem()))
                .consumerMainThread((m, ctx) -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.guide.client.GuideClient.open(m.stack()));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    public static void sendOpen(ServerPlayer player, ItemStack stack) {
        if (player.connection != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenBook(stack));
        }
    }

    public static void sendRequest() {
        CHANNEL.sendToServer(new OpenRequest());
    }
}
