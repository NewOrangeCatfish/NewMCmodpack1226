package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.leave;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.LoomBlockEntity;
import io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock;
import io.github.neworangecatfish.btcf.flora.BloodWoodSaplingBlock;
import io.github.neworangecatfish.btcf.fx.BtcfFx;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.DetectorBlock;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * BTW's sounds and particles (BTWEffectManager): the server has to send each effect to the players nearby. These tests read
 * what a real player's connection was sent; how an effect looks and sounds is for a person to check.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FxGameTests {

    /** A real player that the mod's packets are written to (PathPlayers marks its connection vanilla, which skips them). */
    private static ServerPlayer listener(GameTestHelper h, BlockPos rel) {
        ServerPlayer p = join(h, rel);
        channel(p).attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("FML3");
        sent(p);
        return p;
    }

    private static EmbeddedChannel channel(ServerPlayer p) {
        return (EmbeddedChannel) p.connection.connection.channel();
    }

    /** The BTW effect ids sent to this player since the last call. */
    private static Set<Integer> sent(ServerPlayer p) {
        EmbeddedChannel ch = channel(p);
        ch.runPendingTasks();
        Set<Integer> out = new HashSet<>();
        for (Object o = ch.readOutbound(); o != null; o = ch.readOutbound()) {
            if (o instanceof ClientboundCustomPayloadPacket c && c.getIdentifier().equals(new ResourceLocation(BtcfInfo.MOD_ID, "fx"))) {
                FriendlyByteBuf data = c.getData();
                data.readByte(); // message index
                out.add(data.readVarInt());
                data.release();
            }
        }
        return out;
    }

    private static void expect(GameTestHelper h, ServerPlayer p, int id, String what) {
        Set<Integer> got = sent(p);
        if (!got.contains(id)) leave(p);
        h.assertTrue(got.contains(id), what + " sends effect " + id + ", sent " + got);
    }

    @GameTest(template = "arena", batch = "fx_breaks")
    public static void anOverpoweredOrOverloadedMachineBreaksWithBtwsBang(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos mill = new BlockPos(3, 1, 3);
        h.setBlock(mill, MachineRegistry.MILLSTONE.get().defaultBlockState());
        ((MechanicalConsumer) MachineRegistry.MILLSTONE.get()).onOverpower(h.getLevel(), h.absolutePos(mill), h.getBlockState(mill));
        expect(h, p, BtcfFx.MECHANICAL_DEVICE_EXPLODE, "an overpowered mill stone");
        h.assertBlockNotPresent(MachineRegistry.MILLSTONE.get(), mill);
        BlockPos saw = new BlockPos(3, 1, 5);
        h.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState());
        MachineRegistry.SAW.get().breakSaw(h.getLevel(), h.absolutePos(saw));
        expect(h, p, BtcfFx.MECHANICAL_DEVICE_EXPLODE, "a broken saw");
        io.github.neworangecatfish.btcf.power.PowerBreaks.breakAxle(h.getLevel(), h.absolutePos(new BlockPos(5, 1, 3)));
        expect(h, p, BtcfFx.MECHANICAL_DEVICE_EXPLODE, "a broken axle");
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "fx_click", timeoutTicks = 100)
    public static void aDetectorClicksWhenItTurnsOn(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, MachineRegistry.DETECTOR_BLOCK.get().defaultBlockState().setValue(DetectorBlock.FACING, Direction.EAST));
        h.setBlock(pos.east(), Blocks.STONE);
        h.runAfterDelay(12, () -> {
            h.assertBlockProperty(pos, DetectorBlock.ON, true);
            expect(h, p, BtcfFx.REDSTONE_CLICK, "a detector turning on");
            succeed(h, p);
        });
    }

    @GameTest(template = "arena", batch = "fx_hopper", timeoutTicks = 200)
    public static void aHopperClanksWhenPoweredAndPopsWhatItLetsGo(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos pos = new BlockPos(3, 3, 3);
        h.setBlock(pos, MachineRegistry.HOPPER.get().defaultBlockState());
        MechanicalHopperBlockEntity be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pos), MechanicalHopperBlockEntity.class);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
        // with Create the hopper only listens to its shaft, not to forced BTW power
        if (RealModTestSupport.create()) h.setBlock(pos.west(), RealModTestSupport.motor(Direction.EAST));
        else MachineTestSupport.power(h, pos, true);
        Set<Integer> seen = new HashSet<>();
        h.succeedWhen(() -> {
            seen.addAll(sent(p));
            h.assertTrue(seen.contains(BtcfFx.HOPPER_CLOSE), "the trap door clanks, sent " + seen);
            h.assertTrue(seen.contains(BtcfFx.ITEM_COLLECTION_POP), "an item pops out, sent " + seen);
            leave(p);
        });
    }

    @GameTest(template = "arena", batch = "fx_loom")
    public static void puttingAnItemOnALoomPops(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, BtcfBlocks.get("loom").defaultBlockState());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STRING));
        BlockPos at = h.absolutePos(pos);
        h.getBlockState(pos).use(h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        h.assertTrue(!((LoomBlockEntity) h.getBlockEntity(pos)).isEmpty(), "the string is on the loom");
        expect(h, p, BtcfFx.ITEM_COLLECTION_POP, "an item put on a loom");
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "fx_netherrack", timeoutTicks = 100)
    public static void fallingNetherrackMoans(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        h.setBlock(new BlockPos(4, 5, 4), BtcfBlocks.get("falling_netherrack"));
        Set<Integer> seen = new HashSet<>();
        h.succeedWhen(() -> {
            seen.addAll(sent(p));
            h.assertTrue(seen.contains(BtcfFx.GHAST_MOAN), "it moans as it falls, sent " + seen);
            leave(p);
        });
    }

    @GameTest(template = "arena", batch = "fx_bloodwood")
    public static void aBloodwoodTreeGrowsWithAGhastsMoan(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos pos = new BlockPos(4, 1, 4);
        BloodWoodSaplingBlock sapling = (BloodWoodSaplingBlock) BtcfBlocks.get("blood_wood_sapling");
        h.assertTrue(sapling.growTree(h.getLevel(), h.absolutePos(pos), h.getLevel().random), "the tree grows");
        expect(h, p, BtcfFx.GHAST_MOAN, "a growing bloodwood tree");
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "fx_logblast")
    public static void aSmoulderingLogThatBlowsUpThrowsCinders(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BlockPos pos = new BlockPos(4, 1, 4);
        ServerLevel level = h.getLevel();
        BlockState log = BtcfBlocks.get("smoldering_log").defaultBlockState();
        // a long fall makes the blast certain (BTW: fall - 5 against a roll under 5)
        h.setBlock(pos.above(12), log);
        var entity = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(pos.above(12)), log);
        entity.discard();
        ((net.minecraft.world.level.block.Fallable) log.getBlock()).onLand(level, h.absolutePos(pos), log, Blocks.AIR.defaultBlockState(), entity);
        expect(h, p, BtcfFx.SMOLDERING_LOG_EXPLOSION, "a smouldering log that blows up on landing");
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "fx_boil", timeoutTicks = 100)
    public static void waterPouredInTheNetherGoesUpInWhiteClouds(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
            ServerLevel nether = p.server.getLevel(Level.NETHER);
            BlockPos target = new BlockPos(8, 100, 8);
            nether.getChunk(target);
            nether.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            p.teleportTo(nether, target.getX() + 2.5, target.getY(), target.getZ() + 0.5, 0f, 0f);
            sent(p);
            PlacedBucketBlock bucket = (PlacedBucketBlock) BtcfBlocks.get("placed_water_bucket");
            h.assertTrue(bucket.spillInto(nether, target), "the bucket spills");
            expect(h, p, BtcfFx.WATER_EVAPORATION, "water boiling away");
            h.assertTrue(nether.getBlockState(target).isAir(), "no water stays in the Nether");
            succeed(h, p);
        } finally {
            restore.run();
        }
    }

    @GameTest(template = "arena", batch = "fx_pour", timeoutTicks = 100)
    public static void aVanillaWaterBucketPouredInTheNetherGoesUpInWhiteClouds(GameTestHelper h) {
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
            ServerLevel nether = p.server.getLevel(Level.NETHER);
            BlockPos target = new BlockPos(24, 100, 8);
            nether.getChunk(target);
            nether.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            p.teleportTo(nether, target.getX() + 2.5, target.getY(), target.getZ() + 0.5, 0f, 0f);
            sent(p);
            h.assertTrue(((net.minecraft.world.item.BucketItem) net.minecraft.world.item.Items.WATER_BUCKET)
                    .emptyContents(p, nether, target, null, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WATER_BUCKET)), "the bucket pours");
            expect(h, p, BtcfFx.WATER_EVAPORATION, "water boiling away");
            h.assertTrue(nether.getBlockState(target).isAir(), "no water stays in the Nether");
            succeed(h, p);
        } finally {
            restore.run();
        }
    }

    @GameTest(template = "arena", batch = "fx_infusion")
    public static void awakeningASoulforgeClangsAndChimes(GameTestHelper h) {
        ServerPlayer p = listener(h, new BlockPos(1, 1, 1));
        BtcfVillager v = h.spawnWithNoFreeWill(BtcfVillagers.VILLAGER.get(), new BlockPos(3, 1, 3));
        v.setVillagerData(v.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("librarian").get()).setLevel(3));
        v.resetTrades();
        MerchantOffer awaken = v.getOffers().stream().filter(o -> o.getResult().is(BtcfBlocks.get("soulforge").asItem()))
                .findFirst().orElse(null);
        if (awaken == null) {
            leave(p);
            h.fail("a level 3 librarian offers to awaken a soulforge");
            return;
        }
        v.notifyTrade(awaken);
        expect(h, p, BtcfFx.INFUSION, "awakening a soulforge");
        v.discard();
        succeed(h, p);
    }
}
