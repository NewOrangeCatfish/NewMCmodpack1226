package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The hopper's screen, also where Create hosts its block entity (REAL_MODS=create). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityHostedGameTests {
    @GameTest(template = "arena", batch = "parityhostmenu")
    public static void theHopperScreenStaysOpen(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, MachineRegistry.HOPPER.get());
        ServerPlayer p = ParityWorldGameTests.survivalPlayer(h);
        try {
            p.openMenu((MenuProvider) h.getBlockEntity(at));
            h.assertTrue(p.containerMenu != p.inventoryMenu, "the screen opened");
            h.assertTrue(p.containerMenu.stillValid(p), "and stays open next to the hopper");
            h.setBlock(at, Blocks.AIR);
            h.assertTrue(!p.containerMenu.stillValid(p), "until the hopper is gone");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
