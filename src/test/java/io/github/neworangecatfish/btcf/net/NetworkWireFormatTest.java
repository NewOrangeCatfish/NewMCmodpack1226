package io.github.neworangecatfish.btcf.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

/**
 * Pins the wire format of the "main" channel together with its protocol version. If one of these fails you changed a packet: bump
 * {@code BtcfNetwork.PROTOCOL} (so an old client is refused at the join screen) and update the numbers here.
 */
class NetworkWireFormatTest {
    private static int size(java.util.function.Consumer<FriendlyByteBuf> write) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        write.accept(buf);
        return buf.readableBytes();
    }

    @Test
    void protocolAndPacketSizesArePinned() {
        assertEquals("8", BtcfNetwork.PROTOCOL, "protocol version of the main channel");
        assertEquals(6, size(b -> new BtcfNetwork.StatusSync(1, 2, 3, 4, 80, 60).encode(b)), "StatusSync");
        assertEquals(1, size(b -> new BtcfNetwork.RespawnSync(1).encode(b)), "RespawnSync");
        assertEquals(2, size(b -> new BtcfNetwork.FatSync(5, 3).encode(b)), "FatSync (small entity id)");
        assertEquals(12, size(b -> new BtcfNetwork.HudSync(true, 2, false, 3, true, 5, false, 90000).encode(b)), "HudSync");
        assertEquals(5, size(b -> new BtcfNetwork.TimeSync(10.0F, false).encode(b)), "TimeSync");
        assertEquals(5, size(b -> new BtcfNetwork.TimeKey(BtcfNetwork.TimeKey.RATE, 10.0F).encode(b)), "TimeKey");
        assertEquals(1, size(b -> new BtcfNetwork.CancerSync(true).encode(b)), "CancerSync");
        assertEquals(9, size(b -> new BtcfNetwork.ModeSync(1f, 2f, true).encode(b)), "ModeSync");
        assertEquals(4, size(b -> new BtcfNetwork.SanitySync(0.5f).encode(b)), "SanitySync");
        assertEquals(9, size(b -> new BtcfNetwork.ClientCue(BtcfNetwork.ClientCue.FEAR_ADD, 0.12f, 0.9f).encode(b)), "ClientCue");
    }

    @Test
    void hudSyncRoundTrips() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        var sent = new BtcfNetwork.HudSync(true, 2, true, 3, true, 1 << 14, true, 90000);
        sent.encode(buf);
        assertEquals(sent, BtcfNetwork.HudSync.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decoder reads every byte the encoder wrote");
    }
}
