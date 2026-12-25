package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Nightmare Mode's upgraded ladders (BlockCustomLadder, MIT): the same ladder, climbed faster. */
public class NmLadderBlock extends LadderBlock {
    /** Upward speed of a climber in blocks per tick: the game's 0.2 times the ladder's factor. */
    private final double climbSpeed;

    public NmLadderBlock(double factor, BlockBehaviour.Properties props) {
        super(props);
        this.climbSpeed = 0.2 * factor;
    }

    public double climbSpeed() {
        return climbSpeed;
    }
}
