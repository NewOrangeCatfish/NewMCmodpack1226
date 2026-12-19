package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.advancement.AdvancementHooks;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Advancement tests run by `./gradlew runGameTestServer` (headless, no EULA). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AdvancementGameTests {

    /**
     * A real ServerPlayer with a connection on an in-memory netty channel. Forge's FakePlayer cannot be used here
     * (its advancements never award, ran) and GameTestHelper.makeMockServerPlayerInLevel has no channel (ran, NPE).
     */
    private static ServerPlayer newPlayer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-test"));
        new ServerGamePacketListenerImpl(server, conn, p);
        return p;
    }

    private static boolean done(ServerPlayer p, MinecraftServer server, String id) {
        Advancement a = server.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void award(ServerPlayer p, MinecraftServer server, String id) {
        Advancement a = server.getAdvancements().getAdvancement(new ResourceLocation(id));
        for (String c : java.util.stream.StreamSupport.stream(
                p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().spliterator(), false)
                .collect(java.util.stream.Collectors.toList())) {
            p.getAdvancements().award(a, c);
        }
    }

    /** Every advancement file in the jar must have been accepted by the server (a bad file is skipped with a log line). */
    @GameTest(template = "empty")
    public static void allAdvancementsLoad(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Set<ResourceLocation> expected = new HashSet<>();
        server.getResourceManager().listResources("advancements", rl -> rl.getNamespace().equals(BtcfInfo.MOD_ID) && rl.getPath().endsWith(".json"))
                .keySet().forEach(rl -> expected.add(new ResourceLocation(rl.getNamespace(),
                        rl.getPath().substring("advancements/".length(), rl.getPath().length() - ".json".length()))));
        helper.assertTrue(expected.size() == 155, "155 advancement files found, got " + expected.size());
        Set<String> missing = new HashSet<>();
        for (ResourceLocation id : expected) {
            if (server.getAdvancements().getAdvancement(id) == null) {
                missing.add(id.toString());
            }
        }
        helper.assertTrue(missing.isEmpty(), "advancements rejected by the server: " + missing);
        helper.succeed();
    }

    /** btcf:item_obtained: a stack in the inventory completes a no-prerequisite achievement (Sugar Rush). */
    @GameTest(template = "empty")
    public static void itemObtainedAwardsAdvancement(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        String id = "btcf:getting_started/find_reeds";
        helper.assertFalse(done(p, server, id), "not done at the start");
        p.getInventory().setItem(0, new ItemStack(Items.SUGAR_CANE));
        AdvancementHooks.scanInventory(p);
        helper.assertTrue(done(p, server, id), "find_reeds done after an inventory scan");
        p.getInventory().setItem(0, ItemStack.EMPTY);
        helper.succeed();
    }

    /** Now With Glowing Eyes: an infused skull in the inventory completes it once both prerequisites are held. */
    @GameTest(template = "empty")
    public static void infusedSkullInTheInventoryAwardsAdvancement(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        String id = "btcf:automation/get_infused_skull";
        net.minecraft.world.item.Item skull = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "infused_skull"));
        p.getInventory().setItem(0, new ItemStack(skull));
        AdvancementHooks.scanInventory(p);
        helper.assertFalse(done(p, server, id), "the prerequisites are still missing");
        award(p, server, "btcf:automation/traded_with_priest");
        award(p, server, "btcf:automation/get_runed_skull");
        AdvancementHooks.scanInventory(p);
        helper.assertTrue(done(p, server, id), "get_infused_skull done with the skull and both prerequisites");
        p.getInventory().setItem(0, ItemStack.EMPTY);
        helper.succeed();
    }

    /** btcf:event with facts and the prerequisite rule: level-5 butcher trade needs the first butcher trade first. */
    @GameTest(template = "empty")
    public static void eventFactsAndPrerequisites(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        String first = "btcf:automation/traded_with_butcher";
        String max = "btcf:automation/max_level_butcher";
        Map<String, String> lvl5 = BtcfAdvancementApi.facts("profession", "btcf:butcher", "level", "5");
        BtcfAdvancementApi.fire(p, "villager_trade", lvl5);
        helper.assertFalse(done(p, server, max), "max level must wait for its prerequisites");
        // satisfy the prerequisite chain by hand, then fire a trade of the wrong profession, then the right one
        award(p, server, first);
        helper.assertTrue(done(p, server, first), "prerequisite awarded");
        BtcfAdvancementApi.fire(p, "villager_trade", BtcfAdvancementApi.facts("profession", "btcf:farmer", "level", "5"));
        helper.assertFalse(done(p, server, max), "wrong profession does not count");
        BtcfAdvancementApi.fire(p, "villager_trade", BtcfAdvancementApi.facts("profession", "btcf:butcher", "level", "3"));
        helper.assertFalse(done(p, server, max), "level 3 does not count");
        BtcfAdvancementApi.fire(p, "villager_trade", lvl5);
        helper.assertTrue(done(p, server, max), "max_level_butcher done after a level 5 butcher trade");
        helper.succeed();
    }

    /** Vanilla hook: the dragon death event path awards Killed the Dragon once its prerequisite is held. */
    @GameTest(template = "empty")
    public static void dragonKilledAwards(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        String id = "btcf:end_game/killed_dragon";
        io.github.neworangecatfish.btcf.advancement.VanillaEventHooks.dragonKilled(p);
        helper.assertFalse(done(p, server, id), "needs the End root first");
        award(p, server, "btcf:end_game/enter_end_root");
        io.github.neworangecatfish.btcf.advancement.VanillaEventHooks.dragonKilled(p);
        helper.assertTrue(done(p, server, id), "killed_dragon done after the dragon-killed hook");
        helper.succeed();
    }

    /** The villager trade hook: a real BtcfVillager trade fires villager_trade with its profession and level. */
    @GameTest(template = "empty")
    public static void villagerTradeFiresHook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        var v = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(),
                new net.minecraft.core.BlockPos(1, 2, 1));
        v.setVillagerData(v.getVillagerData()
                .setProfession(io.github.neworangecatfish.btcf.villager.BtcfVillagers.PROFESSION.get("butcher").get()).setLevel(1));
        String id = "btcf:automation/traded_with_butcher";
        helper.assertFalse(done(p, server, id), "not done at the start");
        v.setTradingPlayer(p);
        award(p, server, "btcf:automation/cure_villager"); // prerequisite chain
        v.notifyTrade(new net.minecraft.world.item.trading.MerchantOffer(
                new ItemStack(Items.EMERALD), new ItemStack(Items.BREAD), 4, 1, 0.0F));
        helper.assertTrue(done(p, server, id), "traded_with_butcher done after a trade with a butcher");
        helper.succeed();
    }

    /** stoke_fire: a bellows blowing on fire over a lit hibachi credits the players near the fire. */
    @GameTest(template = "empty")
    public static void bellowsStokeFiresHook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos fire = helper.absolutePos(new net.minecraft.core.BlockPos(2, 3, 2));
        p.setPos(fire.getX() + 2, fire.getY(), fire.getZ());
        level.addNewPlayer(p);
        level.setBlock(fire.below(), io.github.neworangecatfish.btcf.heat.HeatRegistry.HIBACHI.get().defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.heat.block.HibachiBlock.LIT, true), 3);
        level.setBlock(fire, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState(), 3);
        award(p, server, "btcf:iron_age/craft_bellows");
        award(p, server, "btcf:iron_age/craft_hibachi");
        boolean stoked = io.github.neworangecatfish.btcf.heat.block.BellowsBlock.stoke(level, fire);
        level.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        helper.assertTrue(stoked, "fire over a lit hibachi becomes stoked fire");
        helper.assertTrue(done(p, server, "btcf:iron_age/stoke_fire"), "stoke_fire achievement done for the nearby player");
        helper.succeed();
    }

    /** bait_fishing_rod: crafting the baited rod item fires the event (the event path, as the crafting slot would). */
    @GameTest(template = "empty")
    public static void baitedRodCraftFiresHook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        net.minecraft.world.item.Item baited = net.minecraftforge.registries.ForgeRegistries.ITEMS
                .getValue(new ResourceLocation("btcf:baited_fishing_rod"));
        helper.assertTrue(baited != null && baited != Items.AIR, "btcf:baited_fishing_rod is registered");
        award(p, server, "btcf:getting_started/craft_bone_hook");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent(
                p, new ItemStack(Items.FISHING_ROD), new net.minecraft.world.inventory.TransientCraftingContainer(
                        new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                            public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player pl, int i) { return ItemStack.EMPTY; }
                            public boolean stillValid(net.minecraft.world.entity.player.Player pl) { return true; }
                        }, 1, 1)));
        helper.assertFalse(done(p, server, "btcf:getting_started/bait_fishing_rod"), "a plain rod does not count");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent(
                p, new ItemStack(baited), new net.minecraft.world.inventory.TransientCraftingContainer(
                        new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
                            public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player pl, int i) { return ItemStack.EMPTY; }
                            public boolean stillValid(net.minecraft.world.entity.player.Player pl) { return true; }
                        }, 1, 1)));
        helper.assertTrue(done(p, server, "btcf:getting_started/bait_fishing_rod"), "baited rod crafted: achievement done");
        helper.succeed();
    }

    /** block_converted: finishing a work stump with an iron chisel fires the event with the block and finished facts. */
    @GameTest(template = "empty")
    public static void workStumpFinishFiresHook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        var pos = helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        var state = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("work_stump").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED, false);
        helper.getLevel().setBlock(pos, state, 3);
        award(p, server, "btcf:getting_started/craft_iron_chisel");
        ItemStack chisel = new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf:iron_chisel")));
        io.github.neworangecatfish.btcf.log.LogChewing.workStump(helper.getLevel(), pos, state, chisel, p);
        helper.assertTrue(done(p, server, "btcf:getting_started/make_work_stump"), "make_work_stump done after finishing a work stump");
        helper.succeed();
    }

    /** The whole chisel path: a stump log shaped to a work stump (event, finished = false), then finished: make_work_stump. */
    @GameTest(template = "empty")
    public static void chiselShapesAStumpLogIntoAFinishedWorkStump(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer p = newPlayer(helper);
        award(p, server, "btcf:getting_started/craft_iron_chisel");
        var rel = new net.minecraft.core.BlockPos(2, 1, 2);
        var pos = helper.absolutePos(rel);
        helper.setBlock(rel, net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf:oak_stump")));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf:iron_chisel"))));
        io.github.neworangecatfish.btcf.log.LogChewing.onBreak(new net.minecraftforge.event.level.BlockEvent.BreakEvent(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), p));
        var s = helper.getBlockState(rel);
        helper.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("work_stump")
                && !s.getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED), "the chisel made an unfinished work stump, got " + s);
        helper.assertTrue(!done(p, server, "btcf:getting_started/make_work_stump"), "unfinished does not count");
        io.github.neworangecatfish.btcf.log.LogChewing.onBreak(new net.minecraftforge.event.level.BlockEvent.BreakEvent(helper.getLevel(), pos, s, p));
        helper.assertTrue(helper.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED), "the second chisel hit finishes it");
        helper.assertTrue(done(p, server, "btcf:getting_started/make_work_stump"), "make_work_stump done");
        helper.succeed();
    }
}
