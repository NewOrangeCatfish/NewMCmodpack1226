package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.cake.PoweredCakes;
import io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity;
import io.github.neworangecatfish.btcf.sail.SailBoats;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the achievement hooks boat_with_sail, power_cake and redneck_fishing. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SailCakeGameTests {
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-sail"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(at);
        return p;
    }

    private static boolean done(ServerPlayer p, String id) {
        Advancement a = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void awardWithParents(ServerPlayer p, String id) {
        Advancement a = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) awardWithParents(p, a.getParent().getId().toString());
        for (String c : new java.util.ArrayList<String>() {{ p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(this::add); }}) {
            p.getAdvancements().award(a, c);
        }
    }

    @GameTest(template = "arena", batch = "sailcake")
    public static void aRiderWithASailPushesTheBoatAndUnlocksBoatWithSail(GameTestHelper h) {
        ServerPlayer p = player(h, h.absoluteVec(new Vec3(3, 2, 3)));
        awardWithParents(p, "btcf:iron_age/craft_sail");
        h.assertTrue(!done(p, "btcf:iron_age/boat_with_sail"), "not yet");
        Boat boat = EntityType.BOAT.create(h.getLevel());
        boat.setPos(h.absoluteVec(new Vec3(3, 2, 3)));
        boat.setYRot(0.0F);
        h.getLevel().addFreshEntity(boat);
        p.startRiding(boat, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.neworangecatfish.btcf.power.PowerRegistry.SAIL.get()));
        Vec3 before = boat.getDeltaMovement();
        SailBoats.tick(p);
        Vec3 after = boat.getDeltaMovement();
        h.assertTrue(after.horizontalDistance() > before.horizontalDistance() + SailBoats.PUSH * 0.9, "boat sped up, got " + after);
        h.assertTrue(done(p, "btcf:iron_age/boat_with_sail"), "boat_with_sail done");
        boat.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = "sailcake")
    public static void withoutASailNothingHappens(GameTestHelper h) {
        ServerPlayer p = player(h, h.absoluteVec(new Vec3(3, 2, 3)));
        awardWithParents(p, "btcf:iron_age/craft_sail");
        Boat boat = EntityType.BOAT.create(h.getLevel());
        boat.setPos(h.absoluteVec(new Vec3(3, 2, 3)));
        h.getLevel().addFreshEntity(boat);
        p.startRiding(boat, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.STICK));
        SailBoats.tick(p);
        h.assertTrue(boat.getDeltaMovement().horizontalDistance() < 1.0E-9, "no push without a sail");
        h.assertTrue(!done(p, "btcf:iron_age/boat_with_sail"), "no achievement");
        boat.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = "sailcake")
    public static void aCakeGettingPoweredUnlocksPowerTheCake(GameTestHelper h) {
        PoweredCakes.clear();
        ServerPlayer p = player(h, h.absoluteVec(new Vec3(3, 2, 3)));
        awardWithParents(p, "btcf:getting_started/mine_redstone_ore");
        h.assertTrue(!done(p, "btcf:getting_started/power_the_cake"), "not yet");
        h.setBlock(new BlockPos(3, 1, 3), Blocks.CAKE);
        h.getLevel().addNewPlayer(p);
        try {
            h.setBlock(new BlockPos(4, 1, 3), Blocks.REDSTONE_BLOCK);
        } finally {
            h.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(done(p, "btcf:getting_started/power_the_cake"), "power_the_cake done");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "sailcake")
    public static void anUnpoweredCakeFiresNothingAndRepeatsAreIgnored(GameTestHelper h) {
        PoweredCakes.clear();
        BlockPos rel = new BlockPos(3, 1, 3);
        h.setBlock(rel, Blocks.CAKE);
        BlockPos abs = h.absolutePos(rel);
        h.assertTrue(!PoweredCakes.update(h.getLevel(), abs), "no power, no event");
        h.setBlock(new BlockPos(4, 1, 3), Blocks.REDSTONE_BLOCK);
        h.assertTrue(!PoweredCakes.update(h.getLevel(), abs), "already seen by the placement update");
        h.setBlock(new BlockPos(4, 1, 3), Blocks.AIR);
        h.assertTrue(!PoweredCakes.update(h.getLevel(), abs), "power gone");
        h.assertTrue(PoweredCakes.update(h.getLevel(), abs) == false, "still off");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "sailcake")
    public static void dynamiteInAPoolBringsFishAndUnlocksRedneckFishing(GameTestHelper h) {
        ServerPlayer p = player(h, h.absoluteVec(new Vec3(5, 2, 5)));
        awardWithParents(p, "btcf:iron_age/craft_dynamite");
        h.assertTrue(!done(p, "btcf:iron_age/redneck_fishing"), "not yet");
        for (int x = 1; x <= 9; x++) for (int y = 1; y <= 7; y++) for (int z = 1; z <= 9; z++) {
            h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
        BlockPos centre = h.absolutePos(new BlockPos(5, 2, 5));
        h.getLevel().addNewPlayer(p);
        try {
            for (int i = 0; i < 40 && !done(p, "btcf:iron_age/redneck_fishing"); i++) {
                DynamiteEntity.redneckFishing(h.getLevel(), centre);
            }
        } finally {
            h.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(done(p, "btcf:iron_age/redneck_fishing"), "redneck_fishing done");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(8)).isEmpty(), "fish items exist");
        h.succeed();
    }
}
