package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.github.neworangecatfish.btcf.villager.LooseMilk;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the villager that tosses loose milk and the toss_the_milk achievement. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MilkTossGameTests {
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-milk"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(at);
        return p;
    }

    private static void awardWithParents(ServerPlayer p, String id) {
        Advancement a = p.getServer().getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) awardWithParents(p, a.getParent().getId().toString());
        for (String c : new java.util.ArrayList<String>() {{ p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(this::add); }}) {
            p.getAdvancements().award(a, c);
        }
    }

    private static Villager villager(GameTestHelper h) {
        Villager v = BtcfVillagers.VILLAGER.get().create(h.getLevel());
        BlockPos abs = h.absolutePos(new BlockPos(5, 2, 5));
        v.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        v.setNoAi(true);
        h.getLevel().addFreshEntity(v);
        return v;
    }

    private static ItemEntity drop(GameTestHelper h, Villager v, ItemStack s) {
        ItemEntity e = new ItemEntity(h.getLevel(), v.getX() + 0.3, v.getY(), v.getZ(), s);
        e.setPickUpDelay(0);
        e.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static List<ItemEntity> items(GameTestHelper h, Villager v) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(v.blockPosition()).inflate(4));
    }

    @GameTest(template = "arena", batch = "milktoss")
    public static void aVillagerTossesLooseMilkAndLeavesOtherItems(GameTestHelper h) {
        h.setBlock(new BlockPos(5, 1, 5), Blocks.STONE);
        Villager v = villager(h);
        ItemEntity milk = drop(h, v, new ItemStack(Items.MILK_BUCKET));
        ItemEntity stick = drop(h, v, new ItemStack(Items.STICK));
        LooseMilk.check(h.getLevel(), v); // the villager's own tick may have done it first; either way it happened once
        h.assertTrue(milk.isRemoved(), "the loose bucket was removed");
        h.assertTrue(!stick.isRemoved(), "a stick stays put");
        List<ItemEntity> milks = items(h, v).stream().filter(e -> e.getItem().is(Items.MILK_BUCKET)).toList();
        h.assertTrue(milks.size() == 1, "one new bucket, got " + milks.size());
        h.assertTrue(milks.get(0).hasPickUpDelay() && milks.get(0).getDeltaMovement().y > 0.3, "thrown up with a pickup delay");
        h.assertTrue(!LooseMilk.check(h.getLevel(), v), "the new bucket is still in its pickup delay");
        items(h, v).forEach(ItemEntity::discard);
        v.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = "milktoss")
    public static void tossingMilkUnlocksTossTheMilkAfterCuringAVillager(GameTestHelper h) {
        Villager v = villager(h);
        ServerPlayer p = player(h, h.absoluteVec(new Vec3(3, 2, 3)));
        awardWithParents(p, "btcf:automation/cure_villager");
        Advancement a = p.getServer().getAdvancements().getAdvancement(new ResourceLocation("btcf:automation/toss_the_milk"));
        h.assertTrue(a != null && !p.getAdvancements().getOrStartProgress(a).isDone(), "not yet");
        h.getLevel().addNewPlayer(p);
        try {
            drop(h, v, new ItemStack(Items.MILK_BUCKET));
            LooseMilk.check(h.getLevel(), v);
        } finally {
            h.getLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(p.getAdvancements().getOrStartProgress(a).isDone(), "toss_the_milk done");
        items(h, v).forEach(ItemEntity::discard);
        v.discard();
        h.succeed();
    }
}
