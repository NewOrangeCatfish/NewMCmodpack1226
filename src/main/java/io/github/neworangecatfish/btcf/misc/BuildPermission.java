package io.github.neworangecatfish.btcf.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What vanilla checks in {@code ItemStack.useOn} before an item acts on a block: spectators do nothing and adventure mode
 * players may only use items that carry the CanPlaceOn / CanDestroy tag for that block. Forge fires RightClickBlock before
 * those checks (spawn protection is already checked by the server before the event), so every handler that changes blocks
 * on a right click has to ask.
 */
public final class BuildPermission {
    private BuildPermission() {}

    public static boolean mayUse(Player player, BlockPos clicked, Direction face, ItemStack stack) {
        if (player.isSpectator()) return false;
        Direction f = face == null ? Direction.UP : face;
        return player.mayUseItemAt(clicked.relative(f), f, stack);
    }
}
