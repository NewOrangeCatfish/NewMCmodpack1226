package io.github.neworangecatfish.btcf.guide;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The starter guide book. */
public final class GuideItems {
    private GuideItems() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final RegistryObject<Item> STARTER_GUIDE = ITEMS.register("starter_guide",
            () -> new GuideBookItem("starter", new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        GuideNetwork.register();
        bus.addListener(GuideItems::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(STARTER_GUIDE);
        }
    }
}
