package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.BossTrophyItem;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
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
    public static final RegistryObject<Item> WITHER_SOUL = ITEMS.register("nm_wither_soul", () -> new BossTrophyItem(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> HELL_GEM = ITEMS.register("nm_hell_gem", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> CHARRED_FLESH = ITEMS.register("nm_charred_flesh", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> DECAYED_FLESH = ITEMS.register("nm_decayed_flesh", () -> new Item(new Item.Properties()));

    /** Nightmare Mode foods (hunger in half shanks, as BTW counts them; the food rules triple it like any other food). */
    public static final RegistryObject<Item> CALAMARI = ITEMS.register("nm_calamari", () -> new Item(new Item.Properties().food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.0F).meat()
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HUNGER, 1200, 0), 0.5F).build())));
    public static final RegistryObject<Item> CALAMARI_ROAST = ITEMS.register("nm_calamari_roast", () -> food(5, 0.25F, true));
    public static final RegistryObject<Item> FRIED_CALAMARI = ITEMS.register("nm_fried_calamari", () -> food(9, 0.5F, true));
    public static final RegistryObject<Item> CREEPER_CHOP = ITEMS.register("nm_creeper_chop", () -> food(6, 0.25F, false));
    public static final RegistryObject<Item> BLOOD_MILK = ITEMS.register("nm_blood_milk",
            () -> new net.minecraft.world.item.MilkBucketItem(new Item.Properties().craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1)));
    public static final RegistryObject<Item> ECLIPSE_BOW = ITEMS.register("nm_eclipse_bow",
            () -> new EclipseBowItem(new Item.Properties().durability(EclipseBowItem.ECLIPSE_DURABILITY)));
    public static final RegistryObject<Item> MAGIC_ARROW = ITEMS.register("nm_magic_arrow", () -> new MagicArrowItem(new Item.Properties()));

    private static Item food(int nutrition, float saturation, boolean meat) {
        net.minecraft.world.food.FoodProperties.Builder b = new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(nutrition).saturationMod(saturation);
        if (meat) {
            b.meat();
        }
        return new Item(new Item.Properties().food(b.build()));
    }

    public static final RegistryObject<Item> BANDAGE = ITEMS.register("nm_bandage", () -> new BandageItem(new Item.Properties()));
    public static final RegistryObject<Item> CRIMSON_BOTTLE = ITEMS.register("nm_crimson_bottle", () -> new CrimsonBottleItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final RegistryObject<Item> KNITTING_NEEDLES = ITEMS.register("nm_knitting_needles", () -> new KnittingNeedlesItem(new Item.Properties()));
    public static final RegistryObject<Item> BLOOD_STAR = ITEMS.register("nm_star_of_the_blood_god", () -> new BossTrophyItem(new Item.Properties().fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final RegistryObject<Item> IRON_FISHING_ROD = ITEMS.register("nm_iron_fishing_rod",
            () -> new IronFishingRodItem(new Item.Properties().durability(250)));
    /** Eating it does what the food table says (data/food.json): 6 points and a second of poison that never ticks. */
    public static final RegistryObject<Item> DUNG_APPLE = ITEMS.register("nm_dung_apple", () -> new Item(new Item.Properties()
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationMod(0.25F).build())));
    /** Nightmare Mode's Bottle of Time: drinking it grants two achievements. The level 5 Merchant sells it. */
    public static final RegistryObject<Item> TIME_BOTTLE = ITEMS.register("nm_time_bottle", () -> new TimeBottleItem(new Item.Properties()
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).saturationMod(0.0F).alwaysEat().build())));
    /** Creeper Oyster Stew: 6 half shanks and 10 seconds of Regeneration V. Cancer Mode hands one out at the start. */
    public static final RegistryObject<Item> CREEPER_STEW = ITEMS.register("nm_creeper_oyster_stew", () -> new Item(new Item.Properties()
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationMod(1.0F)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 200, 4), 1.0F)
                    .build())));
    public static final RegistryObject<Item> ALCHEMY_POWDER = ITEMS.register("nm_alchemy_powder", () -> new LocatorItem(
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.SWAMP_HUT, "nm_alchemy_dust", new Item.Properties()));
    public static final RegistryObject<Item> ANCIENT_SAND = ITEMS.register("nm_ancient_sand", () -> new LocatorItem(
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.DESERT_PYRAMID, "nm_ancient_sand", new Item.Properties()));
    public static final RegistryObject<Item> RIFLE = ITEMS.register("nm_rifle", () -> new RifleItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ROCKET_LAUNCHER = ITEMS.register("nm_rpg", () -> new RocketLauncherItem(new Item.Properties().stacksTo(1)));

    /** Blood tools (Nightmare Mode: emerald class, 1200 uses; diamond-class speed and damage here). */
    public static final Tier BLOOD_TIER = new Tier() {
        @Override public int getUses() { return 1200; }
        @Override public float getSpeed() { return 8.0F; }
        @Override public float getAttackDamageBonus() { return 3.0F; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 10; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(BLOOD_INGOT.get()); }
        @Override public TagKey<Block> getTag() { return BlockTags.NEEDS_DIAMOND_TOOL; }
    };

    /**
     * Blood armour: 1200 durability a piece, enchantability 28. It protects like an iron helmet, a diamond chestplate and iron
     * leggings and boots (2, 8, 5, 2), weighs 2, 4, 3, 1 ({@code core.hunger.ArmorWeight}), and all but the boots resist 0.05
     * of knockback.
     */
    public static final ArmorMaterial BLOOD_ARMOR = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 1200; }
        @Override public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) { case HELMET -> 2; case CHESTPLATE -> 8; case LEGGINGS -> 5; case BOOTS -> 2; };
        }
        @Override public int getEnchantmentValue() { return 28; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(BLOOD_INGOT.get()); }
        @Override public String getName() { return BtcfInfo.MOD_ID + ":blood"; }
        @Override public float getToughness() { return 0.0F; }
        @Override public float getKnockbackResistance() { return 0.05F; }
    };

    public static final RegistryObject<Item> BLOOD_PICKAXE = ITEMS.register("nm_blood_pickaxe", () -> new PickaxeItem(BLOOD_TIER, 1, -2.8F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_AXE = ITEMS.register("nm_blood_axe", () -> new AxeItem(BLOOD_TIER, 5.0F, -3.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_SHOVEL = ITEMS.register("nm_blood_shovel", () -> new ShovelItem(BLOOD_TIER, 1.5F, -3.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_HOE = ITEMS.register("nm_blood_hoe", () -> new HoeItem(BLOOD_TIER, -3, 0.0F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_SWORD = ITEMS.register("nm_blood_sword", () -> new SwordItem(BLOOD_TIER, 3, -2.4F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_HELMET = ITEMS.register("nm_blood_helmet", () -> new ArmorItem(BLOOD_ARMOR, ArmorItem.Type.HELMET, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_CHESTPLATE = ITEMS.register("nm_blood_chestplate", () -> new ArmorItem(BLOOD_ARMOR, ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_LEGGINGS = ITEMS.register("nm_blood_leggings", () -> new ArmorItem(BLOOD_ARMOR, ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> BLOOD_BOOTS = ITEMS.register("nm_blood_boots", () -> new ArmorItem(BLOOD_ARMOR, ArmorItem.Type.BOOTS, new Item.Properties().fireResistant()) {
        /** The boots give no knockback resistance. */
        @Override
        public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute, net.minecraft.world.entity.ai.attributes.AttributeModifier>
                getDefaultAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot) {
            var modifiers = com.google.common.collect.LinkedHashMultimap.create(super.getDefaultAttributeModifiers(slot));
            modifiers.removeAll(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            return modifiers;
        }
    });

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(NightmareItems::creativeTabs);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BLOOD_SWORD);
            event.accept(BLOOD_AXE);
            event.accept(BLOOD_HELMET);
            event.accept(BLOOD_CHESTPLATE);
            event.accept(BLOOD_LEGGINGS);
            event.accept(BLOOD_BOOTS);
            event.accept(BANDAGE);
            event.accept(RIFLE);
            event.accept(ROCKET_LAUNCHER);
            event.accept(MAGIC_ARROW);
            event.accept(ECLIPSE_BOW);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(KNITTING_NEEDLES);
            event.accept(IRON_FISHING_ROD);
            event.accept(ALCHEMY_POWDER);
            event.accept(ANCIENT_SAND);
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(CRIMSON_BOTTLE);
            event.accept(DUNG_APPLE);
            event.accept(TIME_BOTTLE);
            event.accept(CREEPER_STEW);
            event.accept(CALAMARI);
            event.accept(CALAMARI_ROAST);
            event.accept(FRIED_CALAMARI);
            event.accept(CREEPER_CHOP);
            event.accept(BLOOD_MILK);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BLOOD_PICKAXE);
            event.accept(BLOOD_SHOVEL);
            event.accept(BLOOD_HOE);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BLOOD_ORB);
            event.accept(BLOOD_INGOT);
            event.accept(BLOOD_STAR);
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
