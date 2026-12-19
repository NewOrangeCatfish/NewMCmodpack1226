package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.fishing.BaitedHooks;
import io.github.neworangecatfish.btcf.fishing.NibbleAccess;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of BTW baited fishing: only baited bobbers bite, pond rules, the catch and the bait loss. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BaitedFishingGameTests {
    private static void pond(GameTestHelper h, int radius) {
        for (int x = -radius - 1; x <= radius + 1; x++)
            for (int z = -radius - 1; z <= radius + 1; z++) {
                h.setBlock(new BlockPos(5 + x, 1, 5 + z), Blocks.STONE);
                h.setBlock(new BlockPos(5 + x, 2, 5 + z), Blocks.STONE);
                h.setBlock(new BlockPos(5 + x, 3, 5 + z), Blocks.STONE);
            }
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++)
                for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(5 + x, y, 5 + z), Blocks.WATER);
    }

    private static FishingHook hookIn(GameTestHelper h, Player p, ItemStack rod) {
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        FishingHook hook = new FishingHook(p, h.getLevel(), 0, 0);
        BlockPos abs = h.absolutePos(new BlockPos(5, 3, 5));
        hook.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
        hook.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(hook);
        return hook;
    }

    private static void reset() {
        BaitedHooks.bootsOverride = null;
        BaitedHooks.skyOverride = null;
        BaitedHooks.denominatorOverride = -1;
    }

    @GameTest(template = "arena", batch = "fishing")
    public static void plainRodNeverBitesBaitedRodGetsFlagged(GameTestHelper h) {
        pond(h, 3);
        Player p = h.makeMockPlayer();
        BaitedHooks.skyOverride = true;
        BaitedHooks.denominatorOverride = 1;
        try {
            FishingHook plain = hookIn(h, p, new ItemStack(Items.FISHING_ROD));
            h.assertTrue(!BaitedHooks.isBaited(plain), "plain rod, plain hook");
            BlockPos at = plain.blockPosition();
            for (int i = 0; i < 100; i++) h.assertTrue(!BaitedHooks.mayBite(plain, at), "a plain hook never bites");
            FishingHook baited = hookIn(h, p, new ItemStack(BtcfItems.get("baited_fishing_rod")));
            h.assertTrue(BaitedHooks.isBaited(baited), "baited rod, baited hook");
            h.assertTrue(BaitedHooks.mayBite(baited, baited.blockPosition()), "a big pond under the sky bites at once");
        } finally { reset(); }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "fishing")
    public static void smallPondOrCoveredPondGivesNoBite(GameTestHelper h) {
        pond(h, 1);
        Player p = h.makeMockPlayer();
        BaitedHooks.skyOverride = true;
        BaitedHooks.denominatorOverride = 1;
        try {
            FishingHook hook = hookIn(h, p, new ItemStack(BtcfItems.get("baited_fishing_rod")));
            h.assertTrue(!BaitedHooks.mayBite(hook, hook.blockPosition()), "a 3x3 pool is too small");
            pond(h, 3);
            h.assertTrue(BaitedHooks.mayBite(hook, hook.blockPosition()), "5x5 is enough");
            BaitedHooks.skyOverride = false;
            h.assertTrue(!BaitedHooks.mayBite(hook, hook.blockPosition()), "no open sky, no bite");
        } finally { reset(); }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "fishing", timeoutTicks = 200)
    public static void tickingBaitedHookStartsABiteAndPlainHookDoesNot(GameTestHelper h) {
        pond(h, 3);
        Player p = h.makeMockPlayer();
        BaitedHooks.skyOverride = true;
        BaitedHooks.denominatorOverride = 1;
        FishingHook baited = hookIn(h, p, new ItemStack(BtcfItems.get("baited_fishing_rod")));
        FishingHook plain = hookIn(h, p, new ItemStack(Items.FISHING_ROD));
        h.runAfterDelay(40, () -> {
            try {
                h.assertTrue(((NibbleAccess) baited).btcf$nibble() > 0 || baited.isRemoved(), "baited hook has a fish on");
                h.assertTrue(((NibbleAccess) plain).btcf$nibble() == 0, "plain hook never nibbles");
            } finally { reset(); baited.discard(); plain.discard(); }
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "fishing")
    public static void reelingInGivesFishUsesBaitAndPlainsTheRod(GameTestHelper h) {
        pond(h, 3);
        Player p = h.makeMockPlayer();
        ItemStack rod = new ItemStack(BtcfItems.get("baited_fishing_rod"));
        rod.setDamageValue(5);
        FishingHook hook = hookIn(h, p, rod);
        ItemFishedEvent e = new ItemFishedEvent(List.of(), 1, hook);
        BaitedHooks.onFished(e);
        h.assertTrue(e.isCanceled(), "vanilla loot is replaced");
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(5, 3, 5))).inflate(3));
        h.assertTrue(items.size() == 1, "one catch, got " + items.size());
        var it = items.get(0).getItem().getItem();
        h.assertTrue(it == Items.COD || it == Items.LEATHER_BOOTS, "cod or boots, got " + it);
        ItemStack now = p.getMainHandItem();
        h.assertTrue(now.getItem() == Items.FISHING_ROD && now.getDamageValue() == 5, "plain rod, same wear");
        h.assertTrue(!BaitedHooks.isBaited(hook), "bait is gone");
        items.forEach(ItemEntity::discard);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "fishing")
    public static void baitedCatchFiresTheVanillaFishingAdvancement(GameTestHelper h) {
        pond(h, 3);
        var server = h.getLevel().getServer();
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(conn);
        var sp = new net.minecraft.server.level.ServerPlayer(server, h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-fish"));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(server, conn, sp);
        sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos abs = h.absolutePos(new BlockPos(5, 3, 5));
        sp.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5);
        BaitedHooks.bootsOverride = false;
        try {
            FishingHook hook = hookIn(h, sp, new ItemStack(BtcfItems.get("baited_fishing_rod")));
            BaitedHooks.onFished(new ItemFishedEvent(List.of(), 1, hook));
            var adv = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("minecraft:husbandry/fishy_business"));
            h.assertTrue(adv != null, "advancement exists");
            h.assertTrue(sp.getAdvancements().getOrStartProgress(adv).isDone(), "caught a cod: Fishy Business");
            h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3)).forEach(ItemEntity::discard);
        } finally { reset(); }
        h.succeed();
    }
}
