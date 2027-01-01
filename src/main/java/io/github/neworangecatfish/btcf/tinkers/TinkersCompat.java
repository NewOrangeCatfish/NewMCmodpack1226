package io.github.neworangecatfish.btcf.tinkers;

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
        }
    }

    /** TEST BRANCH ONLY: btcf cancelled the break and did its own thing; still give the tool its after-break traits. */
    public static void afterCancelledBreak(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
        if (loaded() && player instanceof net.minecraft.server.level.ServerPlayer sp && stack.getTag() != null && stack.getTag().contains("tic_stats")) {
            TinkersAfterBreak.run(level, sp, stack, state, pos);
        }
    }
}
