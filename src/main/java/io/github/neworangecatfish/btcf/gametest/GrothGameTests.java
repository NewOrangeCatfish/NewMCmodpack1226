package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.groth.GrothSporesItem;
import io.github.neworangecatfish.btcf.groth.NetherGrothBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the Nether Groth (growth, spreading, touch and spore damage, fertilizing, spores item). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GrothGameTests {
    private static final String B = "grothplayer";

    private static Block groth() { return BtcfBlocks.get("nether_groth"); }

    private static BlockState grothAt(int height) { return groth().defaultBlockState().setValue(NetherGrothBlock.HEIGHT, height); }

    private static void tick(GameTestHelper h, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        BlockState s = h.getLevel().getBlockState(abs);
        s.randomTick(h.getLevel(), abs, h.getLevel().random);
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos near) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-groth"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 v = Vec3.atBottomCenterOf(h.absolutePos(near));
        p.setPos(v.x, v.y, v.z);
        return p;
    }

    private static void award(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) award(p, s, a.getParent().getId().toString());
        for (String c : com.google.common.collect.Lists.newArrayList(p.getAdvancements().getOrStartProgress(a).getRemainingCriteria())) p.getAdvancements().award(a, c);
    }

    private static boolean done(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    @GameTest(template = "arena")
    public static void grothOnNetherrackGrowsAndGrothsTheNetherrack(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(0));
        // setBlock does not run onPlace for a state change from air? it does: the netherrack below is grothed
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(BtcfBlocks.get("netherrack_with_growth")), "netherrack below turns into grothed netherrack");
        for (int i = 0; i < 7; i++) tick(h, new BlockPos(3, 2, 3));
        h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).getValue(NetherGrothBlock.HEIGHT) == 7, "grown to full height by 7 ticks on netherrack");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void grothSpreadsToAnOpenCellWithSolidGround(GameTestHelper h) {
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(3));
        for (int i = 0; i < 80; i++) tick(h, new BlockPos(3, 2, 3));
        int found = 0;
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (h.getBlockState(new BlockPos(3 + d[0], 2, 3 + d[1])).is(groth())) found++;
        h.assertTrue(found >= 1, "spread to a neighbour, found " + found);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void grothWithoutGroundBreaks(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(2));
        h.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        h.runAfterDelay(2, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).isAir(), "groth is gone without ground");
            h.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void fullGrownGrothHurtsAndLiftsACreature(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(7));
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
        float before = cow.getHealth();
        BlockPos abs = h.absolutePos(new BlockPos(3, 2, 3));
        h.getBlockState(new BlockPos(3, 2, 3)).entityInside(h.getLevel(), abs, cow);
        h.assertTrue(cow.getHealth() == before - 2.0F, "2 damage, health " + cow.getHealth());
        h.assertTrue(cow.getDeltaMovement().y > 0.5, "thrown up");
        h.setBlock(new BlockPos(3, 2, 3), grothAt(3));
        float h2 = cow.getHealth();
        cow.invulnerableTime = 0;
        h.getBlockState(new BlockPos(3, 2, 3)).entityInside(h.getLevel(), abs, cow);
        h.assertTrue(cow.getHealth() == h2, "a young groth does no harm");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void breakingAFullGrownGrothBurstsIntoSpores(GameTestHelper h) {
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(7));
        Cow near = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 3));
        float nh = near.getHealth();
        h.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        h.assertTrue(near.getHealth() == nh - 4.0F, "the cow beside it took 4, health " + near.getHealth());
        h.assertTrue(near.hasEffect(MobEffects.CONFUSION), "and is nauseous");
        int groth = 0;
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) if (h.getBlockState(new BlockPos(x, 2, z)).is(groth())) groth++;
        h.assertTrue(groth >= 3, "new groth around, count " + groth);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void soulFertilizesAGrothAndUnlocksTheAdvancement(GameTestHelper h) {
        MinecraftServer s = h.getLevel().getServer();
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        award(p, s, "btcf:automation/craft_nether_plant");
        h.assertTrue(!done(p, s, "btcf:automation/fertilize_nether_plant"), "not yet");
        h.setBlock(new BlockPos(3, 1, 3), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(3, 2, 3), grothAt(1));
        h.getLevel().addNewPlayer(p);
        try {
            h.assertTrue(NetherGrothBlock.fertilizeWithSoul(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3))), "fertilized");
            h.assertTrue(!NetherGrothBlock.fertilizeWithSoul(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3))), "already full");
        } finally {
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).getValue(NetherGrothBlock.HEIGHT) == 7, "full height");
        h.assertTrue(done(p, s, "btcf:automation/fertilize_nether_plant"), "advancement unlocked");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void plantingSporesAngersPigmenAndOnlyWorksInTheNether(GameTestHelper h) {
        MinecraftServer s = h.getLevel().getServer();
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        award(p, s, "btcf:automation/craft_nether_plant");
        ZombifiedPiglin pig = h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(5, 1, 5));
        h.setBlock(new BlockPos(3, 1, 3), Blocks.NETHERRACK);
        ItemStack spores = new ItemStack(BtcfItems.get("nether_groth_spores"));
        p.setItemInHand(InteractionHand.MAIN_HAND, spores);
        BlockPos abs = h.absolutePos(new BlockPos(3, 1, 3));
        InteractionResult r = spores.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false)));
        h.assertTrue(r == InteractionResult.PASS && h.getBlockState(new BlockPos(3, 2, 3)).isAir(), "outside the Nether nothing is planted");
        h.getLevel().addNewPlayer(p);
        try {
            GrothSporesItem.angerPigmen(h.getLevel(), p);
        } finally {
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(pig.getTarget() == p, "the pigman targets the planter");
        h.assertTrue(done(p, s, "btcf:automation/anger_pigmen_with_plants"), "advancement unlocked");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void aFallingGourdHurtsWithItsOwnDeathMessage(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("fresh_pumpkin"));
        var level = h.getLevel();
        BlockState state = level.getBlockState(h.absolutePos(at));
        var entity = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(at.above(3)), state);
        entity.fallDistance = 3.0F;
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, at);
        float before = cow.getHealth();
        ((io.github.neworangecatfish.btcf.farm.GourdBlock) state.getBlock()).onLand(level, h.absolutePos(at), state, Blocks.AIR.defaultBlockState(), entity);
        h.assertTrue(cow.getHealth() == before - 1.0F, "1 damage, health " + cow.getHealth());
        h.assertTrue("btcf_pumpkin".equals(cow.getLastDamageSource().getMsgId()), "pumpkin message, got " + cow.getLastDamageSource().getMsgId());
        Cow other = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 2, 1));
        io.github.neworangecatfish.btcf.farm.GourdBlock.crush(level, h.absolutePos(new BlockPos(1, 2, 1)), 3.0F, io.github.neworangecatfish.btcf.farm.GourdBlock.MELON_DAMAGE);
        h.assertTrue("btcf_melon".equals(other.getLastDamageSource().getMsgId()), "melon message, got " + other.getLastDamageSource().getMsgId());
        entity.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void aVillagerTossesLooseMilkBack(GameTestHelper h) {
        MinecraftServer s = h.getLevel().getServer();
        ServerPlayer p = player(h, new BlockPos(1, 1, 1));
        award(p, s, "btcf:automation/cure_villager");
        h.assertTrue(!done(p, s, "btcf:automation/toss_the_milk"), "not yet");
        var villager = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), new BlockPos(3, 1, 3));
        var milk = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), villager.getX(), villager.getY() + 0.5, villager.getZ(), new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));
        milk.setPickUpDelay(0);
        h.getLevel().addFreshEntity(milk);
        var dirt = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), villager.getX(), villager.getY() + 0.5, villager.getZ(), new ItemStack(net.minecraft.world.item.Items.DIRT));
        dirt.setPickUpDelay(0);
        h.getLevel().addFreshEntity(dirt);
        h.getLevel().addNewPlayer(p);
        try {
            io.github.neworangecatfish.btcf.villager.LooseMilk.check(villager);
        } finally {
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(milk.isRemoved(), "the milk is gone");
        h.assertTrue(!dirt.isRemoved(), "dirt is left alone");
        var items = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, villager.getBoundingBox().inflate(3));
        h.assertTrue(items.stream().noneMatch(e -> e.getItem().is(net.minecraft.world.item.Items.BUCKET)), "no empty bucket: the milk is thrown, not drunk");
        h.assertTrue(items.stream().anyMatch(e -> e != milk && e.getItem().is(net.minecraft.world.item.Items.MILK_BUCKET) && e.hasPickUpDelay()),
                "a fresh milk bucket was tossed out with a pickup delay");
        h.assertTrue(done(p, s, "btcf:automation/toss_the_milk"), "advancement unlocked");
        items.forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }
}
