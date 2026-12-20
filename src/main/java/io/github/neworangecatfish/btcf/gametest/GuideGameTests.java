package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.guide.GuideItems;
import io.github.neworangecatfish.btcf.guide.GuideRules;
import io.github.neworangecatfish.btcf.guide.GuideSlot;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.spawn.HardmodeCountdown;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The guide slot (left of the inventory) and the hardmode countdown. Each test has its own batch (the default batch shifts
 * the timing of unrelated tests). A real {@link ServerPlayer} joins the server, so the login event runs: it already holds the
 * starter guide in its slot when the test starts.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GuideGameTests {
    private static ServerPlayer player(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-guide"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    private static void finish(GameTestHelper h, ServerPlayer... players) {
        for (ServerPlayer p : players) {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "guideStart")
    public static void aNewPlayerHasTheGuideInTheGuideSlotNotTheInventory(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(p.inventoryMenu.slots.size() == 47, "46 vanilla slots plus the guide slot, got " + p.inventoryMenu.slots.size());
        h.assertTrue(p.inventoryMenu.slots.get(46) instanceof GuideSlot, "the last slot is the guide slot");
        h.assertTrue(GuideRules.slotBook(p).is(GuideItems.STARTER_GUIDE.get()), "the starter guide sits in the guide slot");
        h.assertTrue(p.getInventory().countItem(GuideItems.STARTER_GUIDE.get()) == 0, "and not in the inventory");
        h.assertTrue(!GuideRules.giveStarterOnce(p, true), "it is handed out only once");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "guideSwitch")
    public static void theConfigSwitchStopsTheStarterGuide(GameTestHelper h) {
        ServerPlayer p = player(h);
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.guideBook = ItemStack.EMPTY;
        d.guideGiven = false;
        h.assertTrue(!GuideRules.giveStarterOnce(p, false), "switch off: nothing is given");
        h.assertTrue(GuideRules.slotBook(p).isEmpty() && !d.guideGiven, "and the flag stays open for later");
        h.assertTrue(GuideRules.giveStarterOnce(p, true) && !GuideRules.slotBook(p).isEmpty(), "switch on: given now");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "guideAccept")
    public static void theGuideSlotTakesOnlyGuideBooks(GameTestHelper h) {
        ServerPlayer p = player(h);
        GuideSlot slot = (GuideSlot) p.inventoryMenu.slots.get(46);
        h.assertTrue(!slot.mayPlace(new ItemStack(Items.DIRT)), "dirt is refused");
        h.assertTrue(!slot.mayPlace(new ItemStack(Items.BOOK)), "a plain book is refused");
        h.assertTrue(slot.mayPlace(new ItemStack(GuideItems.STARTER_GUIDE.get())), "a guide book is accepted");
        h.assertTrue(slot.getMaxStackSize() == 1, "one book at most");
        slot.set(ItemStack.EMPTY);
        h.assertTrue(GuideRules.slotBook(p).isEmpty(), "taking the book out empties the player data");
        slot.set(new ItemStack(GuideItems.STARTER_GUIDE.get()));
        h.assertTrue(BtcfPlayerData.get(p).guideBook.is(GuideItems.STARTER_GUIDE.get()), "putting it in fills the player data");
        // shift click on the slot moves it into the inventory
        p.inventoryMenu.quickMoveStack(p, 46);
        h.assertTrue(GuideRules.slotBook(p).isEmpty() && p.getInventory().countItem(GuideItems.STARTER_GUIDE.get()) == 1, "shift click moves it to the inventory");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "guideDeath")
    public static void theGuideBookSurvivesDeath(GameTestHelper h) {
        ServerPlayer old = player(h);
        ServerPlayer fresh = player(h);
        BtcfPlayerData.get(fresh).guideBook = ItemStack.EMPTY;
        BtcfPlayerData.get(fresh).guideGiven = false;
        h.assertTrue(GuideRules.slotBook(old).is(GuideItems.STARTER_GUIDE.get()), "the old player has the book");
        old.getInventory().dropAll(); // a death drops the inventory, never the guide slot
        h.assertTrue(GuideRules.slotBook(old).is(GuideItems.STARTER_GUIDE.get()), "dropping the inventory leaves the guide slot alone");
        old.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(fresh, old, true));
        h.assertTrue(GuideRules.slotBook(fresh).is(GuideItems.STARTER_GUIDE.get()), "the respawned player has the book again");
        h.assertTrue(BtcfPlayerData.get(fresh).guideGiven, "and no second starter book is owed");
        finish(h, old, fresh);
    }

    @GameTest(template = "empty", batch = "hardmodeCountdown")
    public static void theHardmodeBeginsThreeDaysAfterTheFirstPortal(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldProgressData w = WorldProgressData.get(server);
        boolean nether = w.netherReached;
        long at = w.hardmodeAt;
        int warned = w.hardmodeWarned;
        try {
            w.netherReached = false;
            w.hardmodeAt = -1;
            w.hardmodeWarned = 0;
            long now = server.overworld().getDayTime();
            HardmodeCountdown.start(server, 3);
            h.assertTrue(!w.netherReached, "not started at once");
            h.assertTrue(w.hardmodeAt == now + 72000L, "starts 72000 ticks later, got " + (w.hardmodeAt - now));
            h.assertTrue(HardmodeCountdown.daysLeft(server) == 3, "3 days left on the HUD, got " + HardmodeCountdown.daysLeft(server));
            long lit = w.hardmodeAt;
            HardmodeCountdown.start(server, 3);
            h.assertTrue(w.hardmodeAt == lit, "a second portal does not restart the countdown");
            HardmodeCountdown.check(server, w, now + 24000L + 5);
            h.assertTrue(!w.netherReached && w.hardmodeWarned == 2, "after one day: still waiting, warned for 2 days");
            HardmodeCountdown.check(server, w, now + 71999L);
            h.assertTrue(!w.netherReached && w.hardmodeWarned == 1, "one tick before the end: still waiting, last day warned");
            HardmodeCountdown.check(server, w, now + 72000L);
            h.assertTrue(w.netherReached, "the hardmode has begun after 3 days");
            h.assertTrue(HardmodeCountdown.daysLeft(server) == 0, "no countdown any more");
            h.succeed();
        } finally {
            w.netherReached = nether;
            w.hardmodeAt = at;
            w.hardmodeWarned = warned;
            w.setDirty();
        }
    }

    @GameTest(template = "empty", batch = "hardmodeZero")
    public static void zeroGraceDaysStartTheHardmodeAtOnce(GameTestHelper h) {
        var server = h.getLevel().getServer();
        WorldProgressData w = WorldProgressData.get(server);
        boolean nether = w.netherReached;
        long at = w.hardmodeAt;
        try {
            w.netherReached = false;
            w.hardmodeAt = -1;
            HardmodeCountdown.start(server, 0);
            h.assertTrue(w.netherReached, "0 days: the old behaviour, the hardmode starts when the portal is lit");
            h.succeed();
        } finally {
            w.netherReached = nether;
            w.hardmodeAt = at;
            w.setDirty();
        }
    }
}
