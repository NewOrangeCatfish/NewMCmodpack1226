package io.github.neworangecatfish.btcf.techtree;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Items that exist only for the modpack tech tree. The energy core blueprint is a pure key: one of them is an
 * ingredient of the Mekanism metallurgic infuser recipe in the data pack, so Mekanism machines open after the Wither.
 */
public final class TechTreeItems {
    private TechTreeItems() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final RegistryObject<Item> ENERGY_CORE_BLUEPRINT = ITEMS.register("energy_core_blueprint",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
