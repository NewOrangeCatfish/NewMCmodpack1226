package io.github.neworangecatfish.btcf.difficulty;

import io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot;
import net.minecraft.world.entity.player.Player;

/** The mode snapshot that holds for a player, on either side. */
public final class Modes {
    public static ModeSnapshot of(Player player) {
        if (player.level().isClientSide) {
            return ModeSnapshot.client();
        }
        return ModeSnapshot.of(DifficultyData.current(player.getServer()));
    }

    private Modes() {}
}
