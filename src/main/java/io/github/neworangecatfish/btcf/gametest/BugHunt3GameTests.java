package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.difficulty.WorldRules;
import io.github.neworangecatfish.btcf.endgame.NetherMisc;
import io.github.neworangecatfish.btcf.nightmare.EclipseBeasts;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.spongepowered.asm.mixin.MixinEnvironment;

/**
 * Tests for the second bug hunt, over what merged into dev in the night of 2026-12-25 (docs/threads/bug-hunt-3.md).
 * Each test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt3GameTests {
    private static ServerPlayer player(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "btcf-hunt3"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        level.getServer().getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    /** Building near a llama or a bee must not turn it on the builder: they have no vanilla flight, only retaliation. */
    @GameTest(template = "arena", batch = "bugHunt3Startle")
    public static void startlingLeavesLlamasAndBeesAlone(GameTestHelper h) {
        ServerPlayer p = player(h);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, 3, 2, 3);
        Llama llama = h.spawnWithNoFreeWill(EntityType.LLAMA, 4, 2, 3);
        Llama trader = h.spawnWithNoFreeWill(EntityType.TRADER_LLAMA, 5, 2, 3);
        Bee bee = h.spawnWithNoFreeWill(EntityType.BEE, 3, 2, 4);

        WorldRules.startle(p, p.blockPosition());
        h.assertTrue(cow.getLastHurtByMob() == p, "building startles the cow");
        h.assertTrue(llama.getLastHurtByMob() == null && trader.getLastHurtByMob() == null, "a llama would spit at the builder");

        cow.setLastHurtByMob(null);
        NetherMisc.startleNearbyAnimals(p);
        h.assertTrue(cow.getLastHurtByMob() == p, "flint and steel startles the cow");
        h.assertTrue(llama.getLastHurtByMob() == null && trader.getLastHurtByMob() == null, "a llama would spit at the player");
        h.assertTrue(bee.getLastHurtByMob() == null, "a bee would sting the player");

        for (var animal : new net.minecraft.world.entity.Entity[] {cow, llama, trader, bee}) {
            animal.discard();
        }
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** A dirt path breaks up into BTW loose dirt like other dirt, it does not become vanilla farmland. */
    @GameTest(template = "arena", batch = "bugHunt3Path")
    public static void hoeingADirtPathGivesLooseDirt(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, Blocks.DIRT_PATH);
        ServerPlayer p = player(h);
        ItemStack hoe = new ItemStack(Items.IRON_HOE);
        p.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockPos abs = h.absolutePos(at);
        hoe.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        h.assertBlockPresent(BtcfBlocks.get("loose_dirt"), at);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * An eclipsed enderman holding TNT blows it up on the player it hits. The blast counts as the enderman's own hit, so the
     * TNT has to be gone before it goes off, or it goes off again from inside itself until the server dies.
     */
    @GameTest(template = "arena", batch = "bugHunt3Enderman", timeoutTicks = 200)
    public static void anEndermansTntGoesOffOnce(GameTestHelper h) {
        ServerPlayer p = player(h);
        // a fresh player cannot be hurt for 60 ticks
        h.runAfterDelay(65, () -> {
            EnderMan enderman = null;
            try {
                NightmareState.forceEnabled(true);
                // no damage gets through, so the player stays alive whatever goes off
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
                enderman = h.spawnWithNoFreeWill(EntityType.ENDERMAN, 4, 2, 4);
                enderman.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
                enderman.setCarriedBlock(Blocks.TNT.defaultBlockState());
                p.hurt(h.getLevel().damageSources().mobAttack(enderman), 7.0F);
                h.assertTrue(enderman.getCarriedBlock() == null, "the TNT went off when the enderman struck");
            } finally {
                NightmareState.forceEnabled(null);
                if (enderman != null) {
                    enderman.discard();
                }
                h.getLevel().getServer().getPlayerList().remove(p);
            }
            h.succeed();
        });
    }

    /** A piglin that takes the held item has to stay, or the item despawns with it. */
    @GameTest(template = "empty", batch = "bugHunt3Thief")
    public static void aPiglinThatStealsStaysPut(GameTestHelper h) {
        ServerPlayer p = player(h);
        // made, not spawned through the helper, which would make it persistent itself
        var piglin = EntityType.ZOMBIFIED_PIGLIN.create(h.getLevel());
        piglin.moveTo(p.getX(), p.getY(), p.getZ());
        h.getLevel().addFreshEntity(piglin);
        try {
            piglin.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
            h.assertTrue(!piglin.isPersistenceRequired(), "an empty-handed piglin may despawn");
            EclipseBeasts.piglinTricks(piglin, p, 1, 0);
            h.assertTrue(piglin.getMainHandItem().is(Items.DIAMOND), "it took the diamond");
            h.assertTrue(piglin.isPersistenceRequired(), "and now stays with it");
        } finally {
            piglin.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** A blast set off by the hit that carries it can kill inside that hit, which then killed the player a second time. */
    @GameTest(template = "arena", batch = "bugHunt3OneDeath", timeoutTicks = 200)
    public static void aDeathByAnEndermansTntCountsOnce(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.runAfterDelay(65, () -> {
            EnderMan enderman = null;
            try {
                NightmareState.forceEnabled(true);
                // 7 from the hit alone would leave 3
                p.setHealth(10.0F);
                enderman = h.spawnWithNoFreeWill(EntityType.ENDERMAN, 4, 2, 4);
                enderman.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
                enderman.setCarriedBlock(Blocks.TNT.defaultBlockState());
                p.hurt(h.getLevel().damageSources().mobAttack(enderman), 7.0F);
                h.assertTrue(p.isDeadOrDying(), "the blast killed the player");
                int deaths = p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
                h.assertTrue(deaths == 1, "one death, not " + deaths);
            } finally {
                NightmareState.forceEnabled(null);
                if (enderman != null) {
                    enderman.discard();
                }
                h.getLevel().getServer().getPlayerList().remove(p);
                h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(8.0))
                        .forEach(net.minecraft.world.entity.Entity::discard);
            }
            h.succeed();
        });
    }

    /** Nightmare Mode lets one sleep in the Nether. Clicked like a player does, so whatever handles the click has its say. */
    @GameTest(template = "empty", batch = "bugHunt3NetherBed")
    public static void aBedInTheNetherCanBeSleptInWithNightmareOn(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos foot = new BlockPos(8, 90, 8);
        // Going to the Nether marks the world as having been there, which later tests would feel: put it back.
        WorldProgressData progress = WorldProgressData.get(h.getLevel().getServer());
        boolean reached = progress.netherReached;
        long hardmodeAt = progress.hardmodeAt;
        int warned = progress.hardmodeWarned;
        try {
            for (BlockPos at : BlockPos.betweenClosed(foot.offset(-3, -1, -3), foot.offset(3, 3, 3))) {
                nether.setBlockAndUpdate(at, at.getY() < foot.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            nether.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 18);
            nether.setBlock(foot.north(), bed.setValue(BedBlock.PART, BedPart.HEAD), 18);
            // creative, so no piglin nearby counts against resting
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(nether, foot.getX() + 1.5, foot.getY(), foot.getZ() + 0.5, 0f, 0f);
            var click = new BlockHitResult(Vec3.atCenterOf(foot), Direction.UP, foot, false);

            NightmareState.forceEnabled(false);
            p.gameMode.useItemOn(p, nether, p.getMainHandItem(), InteractionHand.MAIN_HAND, click);
            h.assertTrue(!p.isSleeping() && nether.getBlockState(foot).is(Blocks.RED_BED), "without Nightmare it only refuses");

            NightmareState.forceEnabled(true);
            p.gameMode.useItemOn(p, nether, p.getMainHandItem(), InteractionHand.MAIN_HAND, click);
            h.assertTrue(p.isSleeping(), "with Nightmare the player goes to sleep");
        } finally {
            NightmareState.forceEnabled(null);
            if (p.isSleeping()) {
                p.stopSleeping();
            }
            nether.removeBlock(foot.north(), false);
            nether.removeBlock(foot, false);
            h.getLevel().getServer().getPlayerList().remove(p);
            progress.netherReached = reached;
            progress.hardmodeAt = hardmodeAt;
            progress.hardmodeWarned = warned;
            progress.setDirty();
            NightmareState.refresh(h.getLevel().getServer());
        }
        h.succeed();
    }

    /**
     * Loads every class a mixin targets, also the ones no other test touches (a goal that only a spawned mob creates, say), so a
     * mixin that no longer fits fails here and not in the middle of a game.
     */
    @GameTest(template = "empty", batch = "bugHunt3Mixins")
    public static void everyServerMixinApplies(GameTestHelper h) {
        MixinEnvironment.getCurrentEnvironment().audit();
        h.succeed();
    }
}
