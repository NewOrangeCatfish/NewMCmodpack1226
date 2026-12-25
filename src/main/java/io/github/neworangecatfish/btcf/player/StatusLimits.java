package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.core.status.StatusCombiner;
import net.minecraft.world.entity.player.Player;

/**
 * What a player's statuses (Obese, Famished, Gloom...) allow right now. BTW applies them to more than walking: swimming, ladders, air
 * control and footsteps (read: BTW CE PlayerEntity, CC BY 4.0). Works on both sides; a client only knows its own player's
 * levels, so other players read as unhindered there.
 */
public final class StatusLimits {
    /** BTW: below this movement factor every step sounds like a hurt one. */
    public static final float LIMP_BELOW = 0.26f;

    private StatusLimits() {}

    public static StatusCombiner of(Player player) {
        BtcfPlayerData d = BtcfPlayerData.get(player);
        return d == null ? StatusCombiner.NONE : StatusCombiner.combine(d.levels);
    }
}
