package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.food.FoodTable;
import io.github.neworangecatfish.btcf.fishing.BaitedHooks;
import io.github.neworangecatfish.btcf.nightmare.LocatorItem;
import io.github.neworangecatfish.btcf.nightmare.NightmareAchievementHooks;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipes;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode's gear: upgraded ladders, iron rod, dung apple, locators, rifle, rocket launcher, Nether beds, sky base. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareGearGameTests {

    @GameTest(template = "empty", batch = "nmGearLadder")
    public static void upgradedLaddersAreClimbedFaster(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at.south(), Blocks.STONE);
        var blocks = new net.minecraft.world.level.block.Block[] {Blocks.LADDER, NightmareBlocks.STONE_LADDER.get(), NightmareBlocks.IRON_LADDER.get()};
        double[] speeds = {0.2, 0.3, 0.44};
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, at);
        pig.setJumping(true);
        for (int i = 0; i < blocks.length; i++) {
            helper.setBlock(at, blocks[i].defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            // the pig remembers the block at its feet until it moves or ticks
            pig.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(at)));
            pig.tickCount++;
            pig.baseTick();
            double up = pig.handleRelativeFrictionAndCalculateMovement(Vec3.ZERO, 0.6F).y;
            helper.assertTrue(Math.abs(up - speeds[i]) < 1.0E-6, "climb speed " + up + ", expected " + speeds[i]);
        }
        pig.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGearItems")
    public static void rodNeedsNoBaitAndTheGunsShoot(GameTestHelper helper) {
        var level = helper.getLevel();
        Player p = helper.makeMockPlayer();
        p.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))));

        ItemStack rod = new ItemStack(NightmareItems.IRON_FISHING_ROD.get());
        helper.assertTrue(BaitedHooks.isBaitedRod(rod) && rod.getMaxDamage() == 250, "the iron rod counts as baited, 250 uses");
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        BaitedHooks.loseBait(p);
        helper.assertTrue(p.getMainHandItem() == rod, "and keeps it");
        helper.assertTrue(FoodTable.get().food("btcf:nm_dung_apple").points() == 6, "dung apple: 6 points");

        AABB around = p.getBoundingBox().inflate(6);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NightmareItems.RIFLE.get()));
        p.getMainHandItem().use(level, p, InteractionHand.MAIN_HAND);
        List<Arrow> bullets = level.getEntitiesOfClass(Arrow.class, around);
        helper.assertTrue(bullets.size() == 1 && bullets.get(0).getBaseDamage() == 10.0, "one bullet of damage 10");
        bullets.forEach(Arrow::discard);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(NightmareItems.ROCKET_LAUNCHER.get()));
        p.getMainHandItem().use(level, p, InteractionHand.MAIN_HAND);
        List<PrimedTnt> rockets = level.getEntitiesOfClass(PrimedTnt.class, around);
        helper.assertTrue(rockets.size() == 1 && rockets.get(0).getFuse() == 14, "one lit TNT with a 14 tick fuse");
        rockets.forEach(PrimedTnt::discard);

        ItemStack powder = new ItemStack(NightmareItems.ALCHEMY_POWDER.get(), 3);
        ((LocatorItem) powder.getItem()).throwDust(level, p, powder, p.blockPosition().offset(200, 0, 0));
        List<EyeOfEnder> dust = level.getEntitiesOfClass(EyeOfEnder.class, around);
        helper.assertTrue(dust.size() == 1 && powder.getCount() == 2, "the dust flies off and one is used");
        helper.assertTrue(p.getCooldowns().isOnCooldown(powder.getItem()), "with a wait before the next");
        dust.forEach(EyeOfEnder::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGearRules")
    public static void nightmareRecipesNetherBedsAndCrucible(GameTestHelper helper) {
        var on = NightmareRecipeSwap.visibleRecipes(true).stream().map(r -> r.getId().toString()).toList();
        var off = NightmareRecipeSwap.visibleRecipes(false).stream().map(r -> r.getId().toString()).toList();
        for (String id : new String[] {"stone_ladder_string", "stone_ladder_hemp", "stone_ladder_sinew", "iron_ladder", "iron_fishing_rod",
                "dung_apple", "alchemy_powder", "ancient_sand", "rifle"}) {
            helper.assertTrue(on.contains("btcf:nightmare_" + id) && !off.contains("btcf:nightmare_" + id), "Nightmare-only recipe " + id);
        }
        var out = NightmareRecipes.find(List.of(new ItemStack(NightmareItems.IRON_FISHING_ROD.get())));
        helper.assertTrue(out.isPresent(), "the crucible takes the iron rod back");
        var nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        try {
            NightmareState.forceEnabled(true);
            helper.assertTrue(BedBlock.canSetSpawn(nether), "Nightmare: a bed works in the Nether");
            NightmareState.forceEnabled(false);
            helper.assertTrue(!BedBlock.canSetSpawn(nether), "otherwise it blows up there as in the game");
        } finally {
            NightmareState.forceEnabled(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGearSkybase")
    public static void sixLooksFromASkyBaseUnlockTheAchievement(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-nm-sky"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        try {
            Advancement sky = server.getAdvancements().getAllAdvancements().stream()
                    .filter(a -> a.getId().getNamespace().equals("btcf_nightmare") && a.getId().getPath().endsWith("/make_sky_base"))
                    .findFirst().orElseThrow();
            // its parent (first logs) comes first, or nothing under it can unlock
            for (Advancement a = sky.getParent(); a != null; a = a.getParent()) {
                for (String criterion : a.getCriteria().keySet()) {
                    p.getAdvancements().award(a, criterion);
                }
            }
            BlockPos high = helper.absolutePos(new BlockPos(1, 2, 1));
            p.teleportTo(high.getX() + 0.5, 200, high.getZ() + 0.5);
            helper.assertTrue(NightmareAchievementHooks.onSkybase(p), "high above the ground counts");
            for (int i = 0; i < 5; i++) {
                NightmareAchievementHooks.skybaseStep(p, true);
            }
            helper.assertTrue(!p.getAdvancements().getOrStartProgress(sky).isDone(), "five looks are not enough");
            NightmareAchievementHooks.skybaseStep(p, true);
            helper.assertTrue(p.getAdvancements().getOrStartProgress(sky).isDone(), "the sixth unlocks it");
        } finally {
            server.getPlayerList().remove(p);
        }
        helper.succeed();
    }
}
