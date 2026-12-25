package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW sugar cane: planted only on roots or cane, and roots plus two cane is as tall as a plant gets. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SugarCaneRules {
    /** Cane blocks above the roots. */
    public static final int CANE_ON_ROOTS = 2;

    private SugarCaneRules() {}

    private static boolean isRoots(BlockState state) {
        return state.is(BtcfBlocks.get("sugar_cane_roots_block"));
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!e.getPlacedBlock().is(Blocks.SUGAR_CANE)) return;
        BlockState below = e.getLevel().getBlockState(e.getPos().below());
        if (!below.is(Blocks.SUGAR_CANE) && !isRoots(below)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onGrow(BlockEvent.CropGrowEvent.Pre e) {
        if (e.getState().is(Blocks.SUGAR_CANE) && atFullHeight(e.getLevel(), e.getPos())) e.setResult(Event.Result.DENY);
    }

    /** Whether the cane at {@code top} already stands as high above its roots as it may. */
    public static boolean atFullHeight(LevelAccessor level, BlockPos top) {
        int cane = 0;
        BlockPos.MutableBlockPos p = top.mutable();
        while (level.getBlockState(p).is(Blocks.SUGAR_CANE)) {
            cane++;
            p.move(0, -1, 0);
        }
        return cane >= CANE_ON_ROOTS && isRoots(level.getBlockState(p));
    }
}
