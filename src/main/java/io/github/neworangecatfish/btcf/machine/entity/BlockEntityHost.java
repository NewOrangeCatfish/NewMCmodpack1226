package io.github.neworangecatfish.btcf.machine.entity;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A block entity that carries a BTW machine's own block entity inside it (the Create powered hopper, turntable and
 * pulley: their block entity has to extend Create's kinetic one, so the BTW logic runs in a hosted inner entity).
 * Code that looks for the BTW entity at a position goes through {@link #unwrap}.
 */
public interface BlockEntityHost {
    BlockEntity inner();

    /** {@code be} itself when it is a {@code type}, or the entity it hosts, or null. */
    static <T extends BlockEntity> T unwrap(BlockEntity be, Class<T> type) {
        if (be == null) return null;
        if (type.isInstance(be)) return type.cast(be);
        if (be instanceof BlockEntityHost host && type.isInstance(host.inner())) return type.cast(host.inner());
        return null;
    }
}
