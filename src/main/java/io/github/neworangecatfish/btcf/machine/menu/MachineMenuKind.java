package io.github.neworangecatfish.btcf.machine.menu;

import java.util.function.IntUnaryOperator;

/**
 * The three machine screens. Size and per-slot stack limit must be the same on server and client. All three use a BTW CE
 * background with its own slot layout (CC BY 4.0, see CREDITS.md): the dispenser 4 by 4, the hopper 3 by 3 with a filter slot
 * above (BTW shows only slots 0 to 8 and 18 of the hopper), the millstone one slot (edited from the dispenser picture).
 */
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

    /** Container slots the menu shows, in menu order. The hopper hides 9 to 17. */
    public int[] displayed() {
        if (this == HOPPER) {
            return new int[] {0, 1, 2, 3, 4, 5, 6, 7, 8, 18};
        }
        int[] all = new int[size];
        for (int i = 0; i < size; i++) {
            all[i] = i;
        }
        return all;
    }

    public int displayedCount() {
        return displayed().length;
    }

    /** Menu index of the hopper filter slot, or -1. */
    public int filterMenuIndex() {
        return this == HOPPER ? 9 : -1;
    }

    /** Position of the {@code d}th displayed slot. */
    public int slotX(int d) {
        return switch (this) {
            case BLOCK_DISPENSER -> 53 + (d % 4) * 18;
            case HOPPER -> d == 9 ? 80 : 62 + (d % 3) * 18;
            case MILLSTONE -> 80;
        };
    }

    public int slotY(int d) {
        return switch (this) {
            case BLOCK_DISPENSER -> 17 + (d / 4) * 18;
            case HOPPER -> d == 9 ? 37 : 60 + (d / 3) * 18;
            case MILLSTONE -> 45;
        };
    }

    /** Top of the three player inventory rows. */
    public int inventoryY() {
        return switch (this) {
            case BLOCK_DISPENSER, MILLSTONE -> 102;
            case HOPPER -> 129;
        };
    }

    public int hotbarY() {
        return inventoryY() + 58;
    }

    public int imageHeight() {
        return this == HOPPER ? 211 : 184;
    }

    /** Name of the background in assets/btcf/textures/gui. */
    public String texture() {
        return id;
    }
}
