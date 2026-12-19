package io.github.neworangecatfish.btcf.fluid;

import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.MilkPuddleBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Hooks for the BTW milk blocks. BTW's MilkBlock and ChocolateMilkBlock are thin falling puddles that dry up (read), not
 * flowing fluids, so there are no fluid types here any more: the spec blocks {@code milk_fluid} and {@code chocolate_milk_fluid}
 * become {@link MilkPuddleBlock} and the chocolate milk bucket pours the puddle.
 */
public final class BtcfFluids {
    private BtcfFluids() {}

    /** Call from the mod constructor, before the registry event. */
    public static void installBlockHooks() {
        BtcfBlocks.overrideFactory("milk_fluid", p -> new MilkPuddleBlock(BtcfMobs.puddleProperties(p)));
        BtcfBlocks.overrideFactory("chocolate_milk_fluid", p -> new MilkPuddleBlock(BtcfMobs.puddleProperties(p)));
        BtcfItems.overrideFactory("milk_chocolate_bucket", ChocolateMilkBucketItem::new);
    }

    public static void register(IEventBus bus) {
        installBlockHooks();
    }
}
