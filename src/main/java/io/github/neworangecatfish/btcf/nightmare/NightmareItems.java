package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The plain material items of Nightmare Mode (names and art from Nightmare Mode 1.1.6 by elmi2305, MIT; textures credited in
 * docs/assets-register.tsv). Ids are {@code btcf:nm_<name>}. They only matter while Nightmare Mode is on, but they are always
 * registered. No recipes, tools or armour yet; the fire proof ones are the blood orb, magic feather, wither soul and hell gem.
 */
public final class NightmareItems {
    private NightmareItems() {}

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    public static final RegistryObject<Item> BLOOD_ORB = ITEMS.register("nm_blood_orb", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_INGOT = ITEMS.register("nm_blood_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DARKSUN_FRAGMENT = ITEMS.register("nm_darksun_fragment", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MAGIC_FEATHER = ITEMS.register("nm_magic_feather", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> VOID_SACK = ITEMS.register("nm_void_sack", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> VOID_MEMBRANE = ITEMS.register("nm_void_membrane", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPIDER_FANGS = ITEMS.register("nm_spider_fangs", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HELL_FIRE_ROD = ITEMS.register("nm_hell_fire_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WATER_ROD = ITEMS.register("nm_water_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SULFUR = ITEMS.register("nm_sulfur", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CREEPER_TEAR = ITEMS.register("nm_creeper_tear", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SILVER_LUMP = ITEMS.register("nm_silver_lump", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WITHERED_BONE = ITEMS.register("nm_withered_bone", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GHAST_TENTACLE = ITEMS.register("nm_ghast_tentacle", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ELEMENTAL_ROD = ITEMS.register("nm_elemental_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SHADOW_ROD = ITEMS.register("nm_shadow_rod", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPEED_COIL = ITEMS.register("nm_speed_coil", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STEEL_BUNCH = ITEMS.register("nm_steel_bunch", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> OBSIDIAN_SHARD = ITEMS.register("nm_obsidian_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> REFINED_DIAMOND_INGOT = ITEMS.register("nm_refined_diamond_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HONEY_BALL = ITEMS.register("nm_honey_ball", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WITHER_SOUL = ITEMS.register("nm_wither_soul", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> HELL_GEM = ITEMS.register("nm_hell_gem", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> CHARRED_FLESH = ITEMS.register("nm_charred_flesh", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECAYED_FLESH = ITEMS.register("nm_decayed_flesh", () -> new Item(new Item.Properties()));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(NightmareItems::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BLOOD_ORB);
            event.accept(BLOOD_INGOT);
            event.accept(DARKSUN_FRAGMENT);
            event.accept(MAGIC_FEATHER);
            event.accept(VOID_SACK);
            event.accept(VOID_MEMBRANE);
            event.accept(SPIDER_FANGS);
            event.accept(HELL_FIRE_ROD);
            event.accept(WATER_ROD);
            event.accept(SULFUR);
            event.accept(CREEPER_TEAR);
            event.accept(SILVER_LUMP);
            event.accept(WITHERED_BONE);
            event.accept(GHAST_TENTACLE);
            event.accept(ELEMENTAL_ROD);
            event.accept(SHADOW_ROD);
            event.accept(SPEED_COIL);
            event.accept(STEEL_BUNCH);
            event.accept(OBSIDIAN_SHARD);
            event.accept(REFINED_DIAMOND_INGOT);
            event.accept(HONEY_BALL);
            event.accept(WITHER_SOUL);
            event.accept(HELL_GEM);
            event.accept(CHARRED_FLESH);
            event.accept(DECAYED_FLESH);
        }
    }
}
