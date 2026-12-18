package io.github.neworangecatfish.btcf.machine.menu;

import java.util.function.IntUnaryOperator;

/** The three machine screens. Size and per-slot stack limit must be the same on server and client. */
public enum MachineMenuKind {
    MILLSTONE("millstone", 1, i -> 1),
    HOPPER("hopper", 19, i -> i == 18 ? 1 : 64),
    BLOCK_DISPENSER("block_dispenser", 16, i -> 64);

    public final String id;
    public final int size;
    public final IntUnaryOperator slotLimit;

    MachineMenuKind(String id, int size, IntUnaryOperator slotLimit) {
        this.id = id;
        this.size = size;
        this.slotLimit = slotLimit;
    }

    public int rows() {
        return Math.max(1, (size + 8) / 9);
    }
}
