package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.extras.BreedingHarness;
import io.github.neworangecatfish.btcf.extras.TuningForkItem;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Extras item behaviours (stump remover, mould, tuning fork, breeding harness, candle). Headless, no EULA. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExtrasGameTests {
    private static final String T = "arena";

    private static UseOnContext use(GameTestHelper h, Player p, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        return new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    @GameTest(template = T, timeoutTicks = 50)
    public static void stumpRemoverRemovesStumpsOnly(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        var remover = BtcfItems.get("stump_remover");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(remover, 3));
        h.setBlock(new BlockPos(2, 1, 2), BtcfBlocks.get("work_stump"));
        h.setBlock(new BlockPos(4, 1, 2), BtcfBlocks.get("charred_stump"));
        h.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        remover.useOn(use(h, p, new BlockPos(2, 1, 4)));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(2, 1, 4));
        h.assertTrue(p.getMainHandItem().getCount() == 3, "a stone is not a stump: nothing used");
        remover.useOn(use(h, p, new BlockPos(2, 1, 2)));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
        remover.useOn(use(h, p, new BlockPos(4, 1, 2)));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 2));
        h.assertTrue(p.getMainHandItem().getCount() == 1, "two stumps, two removers used, " + p.getMainHandItem().getCount() + " left");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 50)
    public static void mouldStaysInTheCraftingGrid(GameTestHelper h) {
        var mould = BtcfItems.get("mould");
        ItemStack stack = new ItemStack(mould);
        h.assertTrue(mould.hasCraftingRemainingItem(stack), "the mould is not consumed");
        ItemStack left = mould.getCraftingRemainingItem(stack);
        h.assertTrue(left.getItem() == mould && left.getCount() == 1, "one mould comes back");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 50)
    public static void tuningForkPitchAndPlay(GameTestHelper h) {
        h.assertTrue(TuningForkItem.frequency(12) == 1.0F && Math.abs(TuningForkItem.frequency(24) - 2.0F) < 1e-5 && Math.abs(TuningForkItem.frequency(0) - 0.5F) < 1e-5,
                "one octave per 12 steps, 1.0 at 12");
        ItemStack fork = TuningForkItem.withPitch(new ItemStack(BtcfItems.get("tuning_fork")), 99);
        h.assertTrue(TuningForkItem.pitch(fork) == 24, "pitch is capped at 24");
        h.assertTrue(TuningForkItem.pitch(new ItemStack(BtcfItems.get("tuning_fork"))) == 0, "default pitch 0");
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, fork);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        var result = fork.getItem().useOn(use(h, p, new BlockPos(3, 1, 3)));
        h.assertTrue(result.consumesAction(), "using the fork on a block plays a note");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void breedingHarnessHoldsAnimalsAndDropsOnDeath(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        var harness = BtcfItems.get("breeding_harness");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(harness, 4));
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
        Cow baby = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 5));
        baby.setAge(-24000);
        Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(5, 1, 2));
        h.assertTrue(!sheep.isSheared(), "starts unsheared");
        p.interactOn(baby, InteractionHand.MAIN_HAND);
        h.assertTrue(!BreedingHarness.isWearing(baby) && p.getMainHandItem().getCount() == 4, "a baby cannot wear a harness");
        p.interactOn(cow, InteractionHand.MAIN_HAND);
        h.assertTrue(BreedingHarness.isWearing(cow) && p.getMainHandItem().getCount() == 3, "the cow wears it and one harness is used");
        p.interactOn(cow, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 3, "no second harness on the same cow");
        p.interactOn(sheep, InteractionHand.MAIN_HAND);
        h.assertTrue(BreedingHarness.isWearing(sheep) && sheep.isSheared(), "a sheep is sheared by the harness");
        // a harnessed animal does not walk: push it and check it stays
        double x0 = cow.getX();
        cow.setDeltaMovement(0.3, 0, 0);
        h.startSequence()
                .thenExecuteAfter(10, () -> h.assertTrue(Math.abs(cow.getX() - x0) < 0.35, "the harnessed cow does not walk away, moved " + (cow.getX() - x0)))
                .thenExecute(() -> {
                    cow.kill();
                    long drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, cow.getBoundingBox().inflate(3))
                            .stream().filter(i -> i.getItem().getItem() == harness).count();
                    h.assertTrue(drops == 1, "the harness drops when the animal dies, found " + drops);
                })
                .thenSucceed();
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void harnessedAnimalsHurtEachOtherWhenTheyOverlap(GameTestHelper h) {
        Cow a = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        Cow b = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        Cow far = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 6));
        a.getPersistentData().putBoolean(BreedingHarness.KEY, true);
        b.getPersistentData().putBoolean(BreedingHarness.KEY, true);
        far.getPersistentData().putBoolean(BreedingHarness.KEY, true);
        h.succeedWhen(() -> {
            h.assertTrue(a.getHealth() < a.getMaxHealth() && b.getHealth() < b.getMaxHealth(), "both overlapping harnessed cows were hurt");
            h.assertTrue(far.getHealth() == far.getMaxHealth(), "a harnessed cow on its own is not hurt");
        });
    }

    @GameTest(template = T, timeoutTicks = 20)
    public static void candleItemPlacesAPlainCandle(GameTestHelper h) {
        var candle = BtcfItems.get("candle");
        h.assertTrue(candle instanceof BlockItem bi && bi.getBlock() == BtcfBlocks.get("plain_candle"), "the candle item places the plain candle block");
        h.succeed();
    }

    private static net.minecraft.server.level.ServerPlayer advancementPlayer(GameTestHelper h, BlockPos near) {
        net.minecraft.server.MinecraftServer server = h.getLevel().getServer();
        net.minecraft.network.Connection conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(conn);
        net.minecraft.server.level.ServerPlayer p = new net.minecraft.server.level.ServerPlayer(server, h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-extras"));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        net.minecraft.world.phys.Vec3 v = net.minecraft.world.phys.Vec3.atBottomCenterOf(h.absolutePos(near));
        p.setPos(v.x, v.y, v.z);
        return p;
    }

    private static void award(net.minecraft.server.level.ServerPlayer p, net.minecraft.server.MinecraftServer s, String id) {
        net.minecraft.advancements.Advancement a = s.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) award(p, s, a.getParent().getId().toString());
        for (String c : com.google.common.collect.Lists.newArrayList(p.getAdvancements().getOrStartProgress(a).getRemainingCriteria())) p.getAdvancements().award(a, c);
    }

    /** Event squid_transforms_into_ghast is fired for a player near the squid when a possessed squid becomes a ghast. */
    @GameTest(template = "arena", timeoutTicks = 200, batch = "extrasplayer")
    public static void squidTurningIntoAGhastUnlocksItsAdvancement(GameTestHelper h) {
        net.minecraft.server.MinecraftServer server = h.getLevel().getServer();
        net.minecraft.server.level.ServerPlayer p = advancementPlayer(h, new BlockPos(1, 1, 1));
        award(p, server, "btcf:extras/possess_squid_with_wolf");
        net.minecraft.advancements.Advancement a = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("btcf:extras/squid_transforms_into_ghast"));
        h.assertTrue(a != null, "advancement exists");
        h.assertTrue(!p.getAdvancements().getOrStartProgress(a).isDone(), "not yet");
        net.minecraft.world.entity.animal.Squid squid = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.SQUID, new BlockPos(3, 3, 3));
        h.assertTrue(io.github.neworangecatfish.btcf.mob.squid.SquidEvents.possess(squid), "possession works");
        h.getLevel().addNewPlayer(p); // fireNear only credits players that are in the level; own batch so no mob targets it
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(io.github.neworangecatfish.btcf.mob.squid.SquidEvents.state(squid) != null, "state exists"))
                .thenExecute(() -> io.github.neworangecatfish.btcf.mob.squid.SquidEvents.state(squid).ghastRoll = 0.1F)
                .thenWaitUntil(() -> {
                    h.assertTrue(!squid.isAlive(), "the squid is gone");
                    h.assertTrue(p.getAdvancements().getOrStartProgress(a).isDone(), "the advancement is unlocked");
                })
                .thenExecute(() -> h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED))
                .thenSucceed();
    }

    @GameTest(template = "arena")
    public static void candlesClusterLightAndDrop(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos rel = new BlockPos(3, 2, 3);
        h.setBlock(rel.below(), Blocks.STONE);
        io.github.neworangecatfish.btcf.extras.CandleBlock candle = (io.github.neworangecatfish.btcf.extras.CandleBlock) BtcfBlocks.get("red_candle");
        h.setBlock(rel, candle.defaultBlockState());
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        // placing the same candle on it adds one, up to four
        for (int expect = 2; expect <= 4; expect++) {
            ItemStack stack = new ItemStack(BtcfItems.get("red_candle"));
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var result = stack.useOn(use(h, p, rel));
            h.assertTrue(result.consumesAction(), "placing candle " + expect);
            h.assertTrue(level.getBlockState(abs).getValue(io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT) == expect, "count " + expect);
        }
        ItemStack fifth = new ItemStack(BtcfItems.get("red_candle"));
        p.setItemInHand(InteractionHand.MAIN_HAND, fifth);
        fifth.useOn(use(h, p, rel));
        h.assertTrue(level.getBlockState(abs).getValue(io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT) == 4, "four is the maximum");
        // light: unlit gives none, lit gives 15 * count / 4
        h.assertTrue(level.getBlockState(abs).getLightEmission() == 0, "unlit candle gives no light");
        io.github.neworangecatfish.btcf.extras.CandleBlock.light(level, abs, level.getBlockState(abs));
        h.assertTrue(level.getBlockState(abs).getLightEmission() == 15, "four lit candles give 15");
        for (int count = 1; count <= 3; count++) {
            net.minecraft.world.level.block.state.BlockState s = candle.defaultBlockState().setValue(io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT, count)
                    .setValue(io.github.neworangecatfish.btcf.extras.CandleBlock.LIT, true);
            h.assertTrue(s.getLightEmission() == (int) (15 * count / 4.0F), "light for " + count + " is " + s.getLightEmission());
        }
        // an empty hand takes one out
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        level.getBlockState(abs).use(level, p, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(level.getBlockState(abs).getValue(io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT) == 3, "one taken out");
        h.assertTrue(p.getInventory().contains(new ItemStack(BtcfItems.get("red_candle"))), "and given to the player");
        // breaking drops all that are left
        var drops = level.getBlockState(abs).getDrops(new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(abs))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY));
        h.assertTrue(drops.size() == 1 && drops.get(0).getCount() == 3 && drops.get(0).is(BtcfItems.get("red_candle")), "drops 3 red candles, got " + drops);
        // no ground, no candle
        h.setBlock(rel.below(), Blocks.AIR);
        h.runAfterDelay(2, () -> {
            h.assertTrue(h.getBlockState(rel).isAir(), "the candle falls off without ground");
            h.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void canvasHangsOnAWallAndDropsItself(GameTestHelper h) {
        for (int x = 0; x <= 6; x++) for (int y = 0; y <= 6; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        Player p = h.makeMockPlayer();
        var item = BtcfItems.get("canvas");
        h.assertTrue(item instanceof io.github.neworangecatfish.btcf.canvas.CanvasItem, "canvas item class");
        // the top of a block takes no canvas
        ItemStack stack = new ItemStack(item, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos wall = h.absolutePos(new BlockPos(3, 3, 6));
        var top = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall), Direction.UP, wall, false));
        h.assertTrue(!stack.useOn(top).consumesAction(), "not on the top of a block");
        var side = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall), Direction.NORTH, wall, false));
        h.assertTrue(stack.useOn(side).consumesAction(), "hangs on the side of a wall");
        h.assertTrue(stack.getCount() == 1, "one canvas used");
        var canvases = h.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.canvas.CanvasEntity.class,
                new net.minecraft.world.phys.AABB(wall).inflate(8));
        h.assertTrue(canvases.size() == 1, "one canvas entity, got " + canvases.size());
        var canvas = canvases.get(0);
        h.assertTrue(canvas.getDirection() == Direction.NORTH, "faces north");
        h.assertTrue(canvas.getWidth() >= 48 && canvas.getHeight() >= 48, "one of BTW's pictures: " + canvas.getWidth() + "x" + canvas.getHeight());
        // breaking it drops the canvas item
        canvas.dropItem(null);
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(wall).inflate(8));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(item)), "the canvas item drops");
        canvas.discard();
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        // too small a wall: no picture fits, nothing is hung
        for (int x = 0; x <= 6; x++) for (int y = 0; y <= 6; y++) h.setBlock(new BlockPos(x, y, 6), x == 3 && y == 3 ? Blocks.STONE : Blocks.AIR);
        ItemStack again = new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, again);
        h.assertTrue(!again.useOn(side).consumesAction() && again.getCount() == 1, "no room for any picture on a one block wall");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void bedsDropTheirPartsAndABedrollBlocksHealing(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(3, 1, 3);
        var head = Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD);
        var foot = head.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(rel)))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY);
        var drops = head.getDrops(params);
        int dust = 0, sticks = 0, padding = 0;
        for (ItemStack d : drops) {
            if (d.is(io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST.get())) dust += d.getCount();
            else if (d.is(net.minecraft.world.item.Items.STICK)) sticks += d.getCount();
            else if (d.is(BtcfItems.get("padding"))) padding += d.getCount();
            else h.fail("unexpected drop " + d);
        }
        h.assertTrue(dust == 3 && sticks == 1 && padding == 2, "a bed drops 3 saw dust, 1 stick, 2 padding, got " + drops);
        h.assertTrue(foot.getDrops(params).isEmpty(), "only the head pays out (the other half breaks with it)");
        // healing in bed: a bedroll blocks it, a real bed does not
        h.assertTrue(io.github.neworangecatfish.btcf.bedroll.BedrollBlock.blocksHealing(io.github.neworangecatfish.btcf.bedroll.BedrollRegistry.BEDROLL.get().defaultBlockState()), "bedroll blocks healing");
        h.assertTrue(!io.github.neworangecatfish.btcf.bedroll.BedrollBlock.blocksHealing(head), "a bed does not");
        h.assertTrue(io.github.neworangecatfish.btcf.bedroll.BedrollBlock.blocksHealing(Blocks.STONE.defaultBlockState()), "a sleeper in anything else does not heal either");
        Player p = h.makeMockPlayer();
        h.assertTrue(!io.github.neworangecatfish.btcf.player.BtcfFoodData.sleepsWhereHealingIsBlocked(p), "an awake player is not blocked");
        h.setBlock(rel, io.github.neworangecatfish.btcf.bedroll.BedrollRegistry.BEDROLL.get().defaultBlockState());
        p.startSleeping(h.absolutePos(rel));
        h.assertTrue(io.github.neworangecatfish.btcf.player.BtcfFoodData.sleepsWhereHealingIsBlocked(p), "asleep in a bedroll: no healing");
        p.stopSleeping();
        h.setBlock(rel, head);
        p.startSleeping(h.absolutePos(rel));
        h.assertTrue(!io.github.neworangecatfish.btcf.player.BtcfFoodData.sleepsWhereHealingIsBlocked(p), "asleep in a bed: healing");
        p.stopSleeping();
        h.succeed();
    }
}
