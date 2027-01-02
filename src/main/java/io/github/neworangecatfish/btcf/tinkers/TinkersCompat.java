package io.github.neworangecatfish.btcf.tinkers;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

/**
 * Entry point for everything that touches Tinkers' Construct (owner tech tree, docs/TINKERS_JAVA.md).
 *
 * This class names no Tinkers class, so it is safe to load without the mod. {@link TinkersRegistry} and everything
 * else in this package names Tinkers or Mantle classes (compileOnly) and is only loaded from {@link #register}
 * after {@code ModList.isLoaded("tconstruct")}.
 */
public final class TinkersCompat {
    public static final String MOD_ID = "tconstruct";

    private TinkersCompat() {}

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static void register(IEventBus bus) {
        if (loaded()) {
            TinkersRegistry.register(bus);
            TinkersAfterBreak.register();
        }
    }

    /**
     * For a break btcf cancelled to do its own thing (BTW stone and ores): the tool still gets what its traits do after
     * breaking a block (bonus XP, magnet, momentum) and a hammer still digs its area, which Tinkers would otherwise only
     * do on a finished break.
     */
    public static void afterCancelledBreak(ServerLevel level, Player player, ItemStack stack, BlockState state, BlockPos pos) {
        if (loaded() && player instanceof ServerPlayer sp && stack.getTag() != null && stack.getTag().contains("tic_stats")) {
            TinkersAfterBreak.run(level, sp, stack, state, pos);
        }
    }
}
