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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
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
}
