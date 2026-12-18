package io.github.neworangecatfish.btcf.block;

import net.minecraft.world.level.block.Block;

/**
 * Placeholder for every BTW machine-like block (kiln, saw, hopper, axle, ...). It is a plain full block today.
 * TODO(machines, power): the machines and power threads replace the factory for their block through
 * {@code BtcfBlocks.overrideFactory(name, ...)} and give it a BlockEntity, power input and behaviour. Nothing here
 * should grow behaviour of its own.
 */
public class MachineBlock extends Block {
    public MachineBlock(Properties properties) {
        super(properties);
    }
}
