package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;

/**
 * Nightmare Mode's Iron Fishing Rod (MIT): 250 uses and it always counts as baited, so it never needs or loses bait
 * ({@code fishing.BaitedHooks}).
 */
public class IronFishingRodItem extends FishingRodItem {
    public IronFishingRodItem(Item.Properties props) {
        super(props);
    }
}
