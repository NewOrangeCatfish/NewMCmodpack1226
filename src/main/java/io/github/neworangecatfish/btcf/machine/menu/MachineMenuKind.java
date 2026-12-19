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

    /** True for the screens that use a BTW CE background with its own slot layout (the dispenser: 4 by 4 slots). */
    public boolean btwLayout() {
        return this == BLOCK_DISPENSER;
    }

    public int slotX(int i) {
        return btwLayout() ? 53 + (i % 4) * 18 : 8 + (i % 9) * 18;
    }

    public int slotY(int i) {
        return btwLayout() ? 17 + (i / 4) * 18 : 18 + (i / 9) * 18;
    }

    /** Top of the three player inventory rows. */
    public int inventoryY() {
        return btwLayout() ? 102 : 103 + (rows() - 4) * 18;
    }

    public int hotbarY() {
        return btwLayout() ? 160 : 161 + (rows() - 4) * 18;
    }

    public int imageHeight() {
        return btwLayout() ? 184 : 114 + rows() * 18;
    }

    public int rows() {
        return Math.max(1, (size + 8) / 9);
    }
}
