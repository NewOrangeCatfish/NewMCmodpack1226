package io.github.neworangecatfish.btcf.techtree;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.ClubItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Items that exist only for the modpack tech tree. The energy core blueprint is a pure key: one of them is an
 * ingredient of the Mekanism metallurgic infuser recipe in the data pack, so Mekanism machines open after the Wither.
 *
 * The dragon bone club is the owner's rule for Ice and Fire dragon bones before the Ender Dragon dies: bones make this
 * club (a bone club with +0.5 damage and 30 instead of 20 uses) and a Tinkers material, nothing else. Its recipe lives in
 * data/recipes_extra/btcf/dragon_bone_club.json behind a forge:mod_loaded iceandfire condition.
 */
public final class TechTreeItems {
    private TechTreeItems() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final RegistryObject<Item> ENERGY_CORE_BLUEPRINT = ITEMS.register("energy_core_blueprint",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    /** Bone club is +3 damage and 20 uses (BTW), this is a little better. */
    public static final double DRAGON_BONE_CLUB_DAMAGE = 3.5;
    public static final int DRAGON_BONE_CLUB_USES = 30;
    public static final RegistryObject<Item> DRAGON_BONE_CLUB = ITEMS.register("dragon_bone_club",
            () -> new ClubItem(new Item.Properties().stacksTo(1).durability(DRAGON_BONE_CLUB_USES), DRAGON_BONE_CLUB_DAMAGE));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(TechTreeItems::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(DRAGON_BONE_CLUB);
        }
    }
}
