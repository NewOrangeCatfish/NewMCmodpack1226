package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.player.PlayerRules;
import io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Regressions from the bug hunt that played the new content in a real client. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt6GameTests {
    /** A dead boss's skulls are still falling: what it left must not be blown away (seen with the Awakened Wither). */
    @GameTest(template = "empty", batch = "bugHunt6Trophy")
    public static void bossDropsLieThroughExplosions(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 4, 1));
        for (Item item : new Item[] {UnderworldMobs.AWAKENED_STAR.get(), NightmareItems.BLOOD_STAR.get(), NightmareItems.WITHER_SOUL.get()}) {
            ItemEntity drop = new ItemEntity(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(item));
            h.getLevel().addFreshEntity(drop);
            drop.hurt(h.getLevel().damageSources().explosion(null, null), 100.0F);
            h.assertTrue(drop.isAlive(), item + " survives a blast");
            drop.discard();
        }
        ItemEntity plain = new ItemEntity(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        h.getLevel().addFreshEntity(plain);
        plain.hurt(h.getLevel().damageSources().explosion(null, null), 100.0F);
        h.assertTrue(!plain.isAlive(), "an ordinary drop does not");
        h.succeed();
    }

    /** Progress is saved with the chunk, so work must mark the chunk: else it was lost on leaving (seen on a mill stone). */
    @GameTest(template = "empty", batch = "bugHunt6Millstone")
    public static void millstoneProgressMarksTheChunkForSaving(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, MachineRegistry.MILLSTONE.get());
        MillstoneBlockEntity be = (MillstoneBlockEntity) h.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.POPPY));
        BlockState powered = h.getBlockState(pos).setValue(PoweredEntityBlock.POWERED, true);
        LevelChunk chunk = h.getLevel().getChunkAt(h.absolutePos(pos));
        chunk.setUnsaved(false);
        MillstoneBlockEntity.serverTick(h.getLevel(), h.absolutePos(pos), powered, be);
        h.assertTrue(be.progress() == 1, "one tick of grinding, progress " + be.progress());
        h.assertTrue(chunk.isUnsaved(), "grinding marks the chunk");
        h.succeed();
    }

    /** A brick oven cooks for minutes: its progress and the fuel it burned must both be saved. */
    @GameTest(template = "empty", batch = "bugHunt6Oven")
    public static void ovenProgressAndFuelMarkTheChunkForSaving(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        be.setItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF));
        be.setFuel(1000);
        h.assertTrue(be.ignite() && h.getBlockState(pos).getValue(OvenBlock.LIT), "lit");
        LevelChunk chunk = h.getLevel().getChunkAt(h.absolutePos(pos));
        chunk.setUnsaved(false);
        be.tickOnce(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.progress() == 1 && be.fuel() == 999, "one tick of cooking, progress " + be.progress() + " fuel " + be.fuel());
        h.assertTrue(chunk.isUnsaved(), "cooking marks the chunk");
        h.succeed();
    }

    /** Seen after a portal: no status words and no penalties on the client for up to ten seconds. */
    @GameTest(template = "empty", batch = "bugHunt6Portal")
    public static void statusesAreSentAgainAfterAPortal(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        BtcfPlayerData data = BtcfPlayerData.get(player);
        data.sentFatSteps = 7;
        // called directly: other mods on the event bus expect a server player, which a mock is not
        PlayerRules.changedDimension(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.NETHER, Level.OVERWORLD));
        h.assertTrue(data.sentFatSteps == -1, "the next tick sends them again");
        h.succeed();
    }
}
