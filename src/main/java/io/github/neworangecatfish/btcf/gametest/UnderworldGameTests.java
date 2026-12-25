package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.underworld.RitualRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.underworld.PortalCoreBlockEntity;
import io.github.neworangecatfish.btcf.underworld.RiftEntity;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * The Underworld: its dimension and ground, the ritual at the altar, and the rift both ways. The altar is built high above
 * the test area, under open sky. Evidence level: server tick, no client.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnderworldGameTests {
    private static final BlockPos CORE = new BlockPos(1, 30, 1);

    private static PortalCoreBlockEntity buildAltar(GameTestHelper h) {
        Block steel = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", "soulforged_steel_block"));
        for (int[] o : RitualRules.steelOffsets()) {
            h.setBlock(CORE.offset(o[0], o[1], o[2]), steel);
        }
        h.setBlock(CORE, UnderworldBlocks.PORTAL_CORE.get());
        return (PortalCoreBlockEntity) h.getBlockEntity(CORE);
    }

    private static void clear(GameTestHelper h) {
        h.setBlock(CORE, Blocks.AIR);
        for (int[] o : RitualRules.steelOffsets()) {
            h.setBlock(CORE.offset(o[0], o[1], o[2]), Blocks.AIR);
        }
        AABB around = new AABB(h.absolutePos(CORE)).inflate(24.0);
        h.getLevel().getEntitiesOfClass(RiftEntity.class, around).forEach(Entity::discard);
        NightmareState.forceEnabled(null);
    }

    /** Waits for the altar to be seen, then puts the Wither Soul in. */
    private static void start(GameTestHelper h, PortalCoreBlockEntity core, Runnable then) {
        h.runAfterDelay(45, () -> {
            h.assertTrue(core.state() == PortalCoreBlockEntity.State.IDLE, "a whole altar waits, was " + core.state());
            NightmareState.forceEnabled(true);
            h.assertTrue(!core.insert(h.getLevel(), new ItemStack(NightmareItems.OBSIDIAN_SHARD.get())), "only a Wither Soul starts it");
            h.assertTrue(core.insert(h.getLevel(), new ItemStack(NightmareItems.WITHER_SOUL.get())), "the Wither Soul starts it");
            then.run();
        });
    }

    @GameTest(template = "empty", batch = "underworldGround")
    public static void theUnderworldHasItsOwnGround(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        h.assertTrue(under != null, "the Underworld dimension exists");
        BlockPos top = UnderworldTravel.surface(under, 3000, 3000);
        h.assertTrue(top.getY() > 70 && top.getY() < 140, "ground near height 104, was " + top.getY());
        h.assertTrue(under.getBlockState(top.below()).is(UnderworldBlocks.UNDER_GRASS.get()),
                "undergrass on top, was " + under.getBlockState(top.below()));
        h.assertTrue(under.getBlockState(top.below(2)).is(UnderworldBlocks.UNDER_DIRT.get()), "underdirt below it");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 0, 3000)).is(Blocks.BEDROCK), "bedrock floor");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 12, 3000)).is(UnderworldBlocks.UNDERROCK.get()), "underrock deep down");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 60, 3000)).is(UnderworldBlocks.UNDERCOBBLE.get()), "undercobble above it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldRitual", timeoutTicks = 200)
    public static void aWitherSoulOpensARiftWhenTheTimeIsUp(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            h.assertTrue(core.state() == PortalCoreBlockEntity.State.ACTIVE, "the ritual runs");
            core.skipTo(RitualRules.DURATION - 3, RitualRules.waves());
            h.runAfterDelay(8, () -> {
                h.assertTrue(core.state() == PortalCoreBlockEntity.State.COMPLETE, "complete, was " + core.state());
                var rifts = h.getLevel().getEntitiesOfClass(RiftEntity.class, new AABB(h.absolutePos(CORE)).inflate(8.0));
                h.assertTrue(rifts.size() == 1, "one rift above the core, found " + rifts.size());
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldWaves", timeoutTicks = 200)
    public static void theRitualWaitsForTheWaveToDie(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            core.skipTo(19, 0);
            h.runAfterDelay(2, () -> {
                var ids = core.waveMobs();
                h.assertTrue(ids.size() == RitualRules.waveSize(0), "the first wave has five mobs, had " + ids.size());
                core.skipTo(RitualRules.DURATION, RitualRules.waves());
                h.runAfterDelay(3, () -> {
                    h.assertTrue(core.state() == PortalCoreBlockEntity.State.ACTIVE, "living mobs hold the ritual open");
                    ids.forEach(id -> {
                        Entity mob = h.getLevel().getEntity(id);
                        if (mob != null) {
                            mob.discard();
                        }
                    });
                    h.runAfterDelay(3, () -> {
                        h.assertTrue(core.state() == PortalCoreBlockEntity.State.COMPLETE, "complete when they are gone");
                        clear(h);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldBroken", timeoutTicks = 200)
    public static void breakingTheAltarFailsTheRitual(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            h.setBlock(CORE.below(), Blocks.AIR);
            h.runAfterDelay(RitualRules.CHECK_INTERVAL + 2, () -> {
                h.assertTrue(core.state() == PortalCoreBlockEntity.State.FAILED, "failed, was " + core.state());
                h.assertTrue(h.getBlockState(CORE).is(UnderworldBlocks.PORTAL_CORE.get()), "the blast breaks no blocks");
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldRift", timeoutTicks = 200)
    public static void aRiftCarriesAPlayerThereAndBack(GameTestHelper h) {
        ServerLevel over = h.getLevel();
        var server = over.getServer();
        ServerPlayer player = new ServerPlayer(server, over, new GameProfile(UUID.randomUUID(), "btcf-rift"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, player);
        RiftEntity rift = UnderworldBlocks.RIFT.get().create(over);
        RiftEntity[] twin = new RiftEntity[1];
        try {
            Vec3 at = h.absoluteVec(new Vec3(1.5, 30.0, 1.5));
            rift.moveTo(at.x, at.y, at.z);
            over.addFreshEntity(rift);
            // a floor beside the rift to step out on when coming back
            h.setBlock(new BlockPos(3, 29, 1), Blocks.STONE);
            h.assertTrue(rift.cross(player), "the way down is open");
            ServerLevel under = server.getLevel(UnderworldTravel.UNDERWORLD);
            h.assertTrue(player.level() == under, "the player is in the Underworld");
            h.assertTrue(under.getBlockState(player.blockPosition().below()).is(UnderworldBlocks.UNDERCOBBLE.get()),
                    "on the new landing");
            var twins = under.getEntitiesOfClass(RiftEntity.class, new AABB(rift.target()).inflate(8.0));
            h.assertTrue(twins.size() == 1 && twins.get(0).destination() == Level.OVERWORLD, "a twin leads back");
            twin[0] = twins.get(0);
            h.assertTrue(twin[0].link().equals(rift.link()) && twin[0].target().equals(rift.blockPosition()), "to where the first one is");
            h.assertTrue(twin[0].cross(player), "the way back is open");
            h.assertTrue(player.level() == over && player.blockPosition().closerThan(rift.blockPosition(), 6.0), "back beside the first rift");
        } finally {
            server.getPlayerList().remove(player);
            rift.discard();
            if (twin[0] != null) {
                twin[0].discard();
            }
            h.setBlock(new BlockPos(3, 29, 1), Blocks.AIR);
        }
        h.succeed();
    }
}
