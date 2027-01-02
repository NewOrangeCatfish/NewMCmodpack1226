package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;

/**
 * How BTW turns a machine that a player places (MiscUtils, CC BY 4.0, rules only): its working face looks at the player,
 * and sneaking turns it away. Looking steeply down or up (beyond 60 degrees) picks up or down.
 */
public final class BtwPlacement {
    private static final float STEEP = 60.0F;

    private BtwPlacement() {}

    /** One of six directions. Without a player (a block dispenser) it follows the direction of placing. */
    public static Direction towardPlayer(BlockPlaceContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return ctx.getNearestLookingDirection().getOpposite();
        Direction face;
        if (player.getXRot() > STEEP) face = Direction.UP;
        else if (player.getXRot() < -STEEP) face = Direction.DOWN;
        else face = ctx.getHorizontalDirection().getOpposite();
        return player.isShiftKeyDown() ? face.getOpposite() : face;
    }

    /** One of the four horizontal directions. */
    public static Direction towardPlayerFlat(BlockPlaceContext ctx) {
        Direction face = ctx.getHorizontalDirection().getOpposite();
        Player player = ctx.getPlayer();
        return player != null && player.isShiftKeyDown() ? face.getOpposite() : face;
    }
}
