package io.github.neworangecatfish.btcf.cluster;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW survivalTryHarvestBlock (read): when the held tool cannot harvest a block and the block can convert, it converts
 * instead of breaking. A placed stone cluster converts by giving up one piece (the highest corner, BTW mask 8 first), so a
 * hand or a shovel takes the pieces one at a time and only a pickaxe breaks the whole cluster. A single piece breaks as
 * usual. The tool loses 1 durability (inferred from the other conversions).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClusterEvents {
    private ClusterEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        Player player = e.getPlayer();
        if (player == null || player.getAbilities().instabuild || !(e.getLevel() instanceof Level level) || level.isClientSide) return;
        BlockState state = e.getState();
        if (!(state.getBlock() instanceof PlacedStoneBlock cluster) || PlacedStoneBlock.count(state) < 2) return;
        ItemStack tool = player.getMainHandItem();
        if (tool.isCorrectToolForDrops(state)) return; // a pickaxe breaks the whole cluster
        BlockPos pos = e.getPos();
        level.setBlock(pos, PlacedStoneBlock.withoutTopCorner(state), 3);
        Block.popResource(level, pos, new ItemStack(cluster.piece()));
        PlacedStoneBlock.playCombine(level, pos, state);
        e.setCanceled(true);
        if (!tool.isEmpty()) tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
    }
}
