package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** What BTW's special block items do when crafted or used: their sounds, mortar by hand and dispenser, netherrack. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CraftAndUseGameTests {

    /** The sounds sent to this player since the last call. */
    private static List<SoundEvent> sounds(ServerPlayer p) {
        EmbeddedChannel ch = (EmbeddedChannel) p.connection.connection.channel();
        ch.runPendingTasks();
        List<SoundEvent> out = new ArrayList<>();
        for (Object o = ch.readOutbound(); o != null; o = ch.readOutbound()) {
            if (o instanceof ClientboundSoundPacket s) out.add(s.getSound().value());
        }
        return out;
    }

    /** What taking a result out of a crafting grid reports (ResultSlot calls this). */
    private static List<SoundEvent> craft(ServerPlayer p, ItemStack result, ItemStack ingredient) {
        SimpleContainer grid = new SimpleContainer(9);
        grid.setItem(0, ingredient);
        sounds(p);
        ForgeEventFactory.firePlayerCraftingEvent(p, result, grid);
        return sounds(p);
    }

    @GameTest(template = "arena", batch = "craft_sounds")
    public static void craftingTheMillstoneSoulforgeAndWithANetherStarMakesBtwsSounds(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(3, 1, 3));
        List<SoundEvent> plain = craft(p, new ItemStack(Items.STICK), new ItemStack(Items.OAK_PLANKS));
        h.assertTrue(plain.isEmpty(), "an ordinary craft is silent: " + plain.size());
        List<SoundEvent> mill = craft(p, new ItemStack(BtcfBlocks.get("millstone").asItem()), new ItemStack(Items.STONE));
        h.assertTrue(mill.equals(List.of(SoundEvents.ANVIL_BREAK)), "millstone cracks: " + mill.size());
        List<SoundEvent> star = craft(p, new ItemStack(Items.BEACON), new ItemStack(Items.NETHER_STAR));
        h.assertTrue(star.equals(List.of(SoundEvents.AMBIENT_CAVE.get())), "a nether star in the grid moans: " + star.size());
        List<SoundEvent> forge = craft(p, new ItemStack(HeatRegistry.SOULFORGE.get().asItem()), new ItemStack(Items.IRON_INGOT));
        h.assertTrue(forge.equals(List.of(SoundEvents.ANVIL_LAND)), "the soulforge rings: " + forge.size());
        List<SoundEvent> wet = craft(p, new ItemStack(BtcfItems.get("unfired_nether_brick")), new ItemStack(BtcfItems.get("nether_sludge")));
        h.assertTrue(wet.equals(List.of(SoundEvents.SLIME_ATTACK)), "a wet nether brick squelches: " + wet.size());
        succeed(h, p);
    }

    private static void click(GameTestHelper h, ServerPlayer p, BlockPos rel, Direction face) {
        BlockPos at = h.absolutePos(rel);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), face, at, false));
    }

    @GameTest(template = "arena", batch = "mortar_hand", timeoutTicks = 60)
    public static void clayAndSlimeMortarLooseBrickByHandAndByDispenser(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(3, 1, 0));
        BlockPos loose = new BlockPos(1, 1, 3);
        for (var mortar : List.of(Items.CLAY_BALL, Items.SLIME_BALL)) {
            h.setBlock(loose, HeatRegistry.LOOSE_BRICK.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(mortar, 3));
            click(h, p, loose, Direction.UP);
            h.assertBlockPresent(Blocks.BRICKS, loose);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "one " + mortar + " used");
            click(h, p, loose, Direction.UP);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "none on a block that is mortared already");
        }
        BlockPos disp = new BlockPos(5, 1, 2);
        h.setBlock(disp.south(), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(disp, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        ((DispenserBlockEntity) h.getBlockEntity(disp)).setItem(0, new ItemStack(Items.SLIME_BALL, 2));
        h.setBlock(disp.above(), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(6, () -> {
            h.assertBlockPresent(Blocks.BRICKS, disp.south());
            h.assertTrue(((DispenserBlockEntity) h.getBlockEntity(disp)).getItem(0).getCount() == 1, "the dispenser used one");
            succeed(h, p);
        });
    }

    @GameTest(template = "arena", batch = "netherrack_place")
    public static void netherrackPlacedInTheOverworldFalls(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 0, 3);
        h.setBlock(floor, Blocks.STONE);
        ServerPlayer p = join(h, new BlockPos(3, 1, 1));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERRACK, 2));
        click(h, p, floor, Direction.UP);
        h.assertBlockPresent(BtcfBlocks.get("falling_netherrack"), floor.above());
        h.assertTrue(p.getMainHandItem().getCount() == 1, "one netherrack used");
        succeed(h, p);
    }

    @GameTest(template = "empty", batch = "bloodlog_fire")
    public static void bloodWoodLogsCannotBeFedToACampfire(GameTestHelper h) {
        h.assertTrue(!CampfireBlockEntity.canBeFedDirectly(new ItemStack(BtcfItems.get("blood_wood_log"))), "no blood wood log on the fire");
        h.succeed();
    }

    /** Draws the bow for 25 ticks and lets go, as holding and releasing right click does; returns the arrows that left. */
    private static List<Arrow> shoot(GameTestHelper h, ServerPlayer p, ItemStack bow, ItemStack ammo) {
        p.getInventory().clearContent();
        p.getInventory().setItem(1, ammo);
        p.setItemInHand(InteractionHand.MAIN_HAND, bow);
        AABB near = new AABB(h.absolutePos(new BlockPos(3, 3, 3))).inflate(8);
        h.getLevel().getEntitiesOfClass(Arrow.class, near).forEach(Entity::discard);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        for (int i = 0; i < 25; i++) p.doTick();
        p.releaseUsingItem();
        return h.getLevel().getEntitiesOfClass(Arrow.class, near);
    }

    @GameTest(template = "arena", batch = "rotten_bow", timeoutTicks = 100)
    public static void rottedArrowsFlySlowBreakOnLandingAndSnapInACompositeBow(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int y = 1; y < 6; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        ServerPlayer p = join(h, new BlockPos(3, 1, 0));
        ItemStack composite = new ItemStack(BtcfItems.get("composite_bow"));
        List<Arrow> snapped = shoot(h, p, composite, new ItemStack(BtcfItems.get("rotten_arrow"), 3));
        h.assertTrue(snapped.isEmpty(), "a composite bow only breaks it");
        h.assertTrue(p.getInventory().getItem(1).getCount() == 2, "the arrow is gone all the same: " + p.getInventory().getItem(1));
        List<Arrow> plain = shoot(h, p, new ItemStack(Items.BOW), new ItemStack(Items.ARROW));
        h.assertTrue(plain.size() == 1, "a plain arrow flies");
        double fast = plain.get(0).getDeltaMovement().length();
        List<Arrow> rotten = shoot(h, p, new ItemStack(Items.BOW), new ItemStack(BtcfItems.get("rotten_arrow")));
        h.assertTrue(rotten.size() == 1, "a rotted arrow flies from a short bow");
        Arrow arrow = rotten.get(0);
        h.assertTrue(arrow.getDeltaMovement().length() < fast * 0.75, "much slower: " + arrow.getDeltaMovement().length() + " to " + fast);
        h.assertTrue(arrow.pickup == AbstractArrow.Pickup.DISALLOWED, "cannot be picked up");
        h.succeedWhen(() -> {
            h.assertTrue(arrow.isRemoved(), "it breaks up on the wall");
            PathPlayers.leave(p);
        });
    }
}
