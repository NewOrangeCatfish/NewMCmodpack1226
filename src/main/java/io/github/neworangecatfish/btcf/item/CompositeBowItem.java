package io.github.neworangecatfish.btcf.item;

import net.minecraft.world.item.BowItem;

/** BTW composite bow: 576 uses, arrows leave at 3 x pull strength (bow: 2), and it also shoots broadhead arrows. */
public class CompositeBowItem extends BowItem {
    public static final int DURABILITY = 576;

    public CompositeBowItem(Properties p) {
        super(p);
    }
}
