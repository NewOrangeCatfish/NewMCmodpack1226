package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec.BlockSpec;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec.EffectSpec;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec.ItemSpec;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers every BTW item from {@code btcf_registry/items.json}, plus one BlockItem for each registered block that
 * is not already the item of an item record (for example the stake item is the block item of the stake block).
 */
public final class BtcfItems {
    public static final int NIGHTMARE_PLATE_DURABILITY = 729;
    private static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();
    private static final Map<String, Integer> BURN_TIMES = new HashMap<>();
    private static final Map<String, java.util.function.Function<Item.Properties, Item>> OVERRIDES = new LinkedHashMap<>();
    private static boolean done;

    private BtcfItems() {}

    /**
     * Replace the Item class of one spec item (call from the mod constructor, before the registry event). The factory
     * gets the properties built from the spec (stack size, durability, food). Same idea as BtcfBlocks.overrideFactory.
     */
    public static void overrideFactory(String name, java.util.function.Function<Item.Properties, Item> factory) {
        OVERRIDES.put(name, factory);
    }

    static synchronized void init() {
        if (done) return;
        done = true;
        for (BlockSpec b : RegistrySpec.blocks().blocks) {
            if (b.blockItem != null) continue;
            ITEMS.put(b.name, BtcfRegistries.ITEMS.register(b.name, () -> blockItem(b.name, new Item.Properties())));
        }
        for (ItemSpec i : RegistrySpec.items().items) {
            if (i.burn != null) BURN_TIMES.put(i.name, i.burn);
            ITEMS.put(i.name, BtcfRegistries.ITEMS.register(i.name, () -> create(i)));
        }
        BURN_TIMES.put("saw_dust", 25); // registered by the power package; BTW FurnaceBurnTime.KINDLING, like soul dust
    }

    public static Item get(String name) {
        RegistryObject<Item> o = ITEMS.get(name);
        if (o == null) throw new IllegalArgumentException("no btcf item " + name);
        return o.get();
    }

    public static Map<String, RegistryObject<Item>> all() {
        return ITEMS;
    }

    /** BTW furnace burn time in ticks for an item, or -1. */
    public static int burnTime(Item item) {
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !"btcf".equals(key.getNamespace())) return -1;
        return BURN_TIMES.getOrDefault(key.getPath(), -1);
    }

    private static Item blockItem(String blockName, Item.Properties props) {
        Block block = BtcfBlocks.get(blockName);
        RegistryObject<Block> wall = BtcfBlocks.wallTorches().get(blockName);
        if (blockName.equals("finite_burning_torch") || blockName.equals("infinite_burning_torch")) {
            return new io.github.neworangecatfish.btcf.torch.BurningTorchItem(block, wall.get(), props, blockName.startsWith("finite"));
        }
        if (wall != null) return new StandingAndWallBlockItem(block, wall.get(), props, Direction.DOWN);
        return new BlockItem(block, props);
    }

    private static Item.Properties props(ItemSpec i, int fallbackDurability) {
        Item.Properties p = new Item.Properties();
        int d = i.durability != null ? i.durability : fallbackDurability;
        if (d > 0) {
            p.durability(d);
        } else if (i.stack != null) {
            p.stacksTo(i.stack);
        }
        return p;
    }

    private static Item create(ItemSpec i) {
        java.util.function.Function<Item.Properties, Item> override = OVERRIDES.get(i.name);
        if (override != null) return override.apply(i.kind.equals("food") ? food(i) : props(i, 0));
        return switch (i.kind) {
            case "block_item" -> blockItem(i.block, props(i, 0));
            case "food" -> new Item(food(i));
            case "tool" -> tool(i);
            case "armor" -> {
                var a = i.armor;
                ArmorItem.Type type = switch (a.slot) {
                    case "helmet" -> ArmorItem.Type.HELMET;
                    case "chestplate" -> ArmorItem.Type.CHESTPLATE;
                    case "leggings" -> ArmorItem.Type.LEGGINGS;
                    default -> ArmorItem.Type.BOOTS;
                };
                var material = BtcfArmorMaterials.family(a.family);
                if (a.family.equals("plate")) {
                    yield new ArmorItem(material, type, new Item.Properties()) {
                        /** Nightmare Mode (NMInitializer.miscInit) gives each plate piece 729 uses. */
                        @Override
                        public int getMaxDamage(net.minecraft.world.item.ItemStack stack) {
                            return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? NIGHTMARE_PLATE_DURABILITY : super.getMaxDamage(stack);
                        }

                        /** BTW CE's plate art is a copy of Mojang's netherite layers; the vanilla files are used by name instead. */
                        @Override
                        public String getArmorTexture(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.Entity entity,
                                                      net.minecraft.world.entity.EquipmentSlot slot, String layerType) {
                            return "minecraft:textures/models/armor/netherite_layer_" + (slot == net.minecraft.world.entity.EquipmentSlot.LEGS ? 2 : 1)
                                    + (layerType == null ? "" : "_" + layerType) + ".png";
                        }
                    };
                }
                yield new ArmorItem(material, type, new Item.Properties());
            }
            case "arrow" -> new ArrowItem(props(i, 0));
            case "bow" -> new BowItem(props(i, 384)); // TODO(combat): BTW composite bow numbers
            case "fishing_rod" -> new FishingRodItem(props(i, 64));
            case "shears" -> new ShearsItem(props(i, 500));
            default -> new Item(props(i, 0));
        };
    }

    private static Item.Properties food(ItemSpec i) {
        var f = i.food;
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(f.nutrition).saturationMod(f.saturation);
        if (f.meat) b.meat();
        if (f.alwaysEdible) b.alwaysEat();
        for (EffectSpec e : f.effects) {
            MobEffect effect = mobEffect(e.effect);
            if (effect != null) b.effect(() -> new MobEffectInstance(effect, e.ticks, e.amplifier), e.chance);
        }
        Item.Properties p = props(i, 0).food(b.build());
        if ("BOWL".equals(f.remainder)) p.craftRemainder(Items.BOWL);
        return p;
    }

    private static MobEffect mobEffect(String name) {
        return switch (name) {
            case "HUNGER" -> MobEffects.HUNGER;
            case "POISON" -> MobEffects.POISON;
            case "CONFUSION" -> MobEffects.CONFUSION;
            case "WEAKNESS" -> MobEffects.WEAKNESS;
            case "MOVEMENT_SLOWDOWN" -> MobEffects.MOVEMENT_SLOWDOWN;
            case "MOVEMENT_SPEED" -> MobEffects.MOVEMENT_SPEED;
            case "REGENERATION" -> MobEffects.REGENERATION;
            case "BLINDNESS" -> MobEffects.BLINDNESS;
            case "WITHER" -> MobEffects.WITHER;
            case "ABSORPTION" -> MobEffects.ABSORPTION;
            default -> null;
        };
    }

    private static Tier tier(String material) {
        return switch (material) {
            case "wood" -> Tiers.WOOD;
            case "stone" -> Tiers.STONE;
            case "iron" -> Tiers.IRON;
            case "diamond" -> Tiers.DIAMOND;
            case "gold" -> Tiers.GOLD;
            default -> BtcfTiers.SOULFORGED_STEEL;
        };
    }

    private static Item tool(ItemSpec i) {
        var t = i.tool;
        Tier tier = tier(t.material);
        Item.Properties p = props(i, tier.getUses());
        // Two pointed sticks make knitting needles (BTW). The grid's own repair recipe claims any two of a tool, so no repair.
        if (i.name.equals("pointy_stick")) p.setNoRepair();
        // BTW damage_vs_entity counts the 4 (sword) or tool base; 1.20 adds 1 (hand) + tier bonus + modifier.
        float mod = t.damage - 1.0F - tier.getAttackDamageBonus();
        return switch (t.toolClass) {
            case "pickaxe" -> new PickaxeItem(tier, Math.round(mod), -2.8F, p);
            case "axe" -> new AxeItem(tier, mod, -3.0F, p);
            case "shovel" -> new ShovelItem(tier, mod, -3.0F, p);
            case "hoe" -> new HoeItem(tier, Math.round(mod), -1.0F, p);
            case "sword" -> new SwordItem(tier, Math.round(mod), -2.4F, p);
            default -> new ChiselItem(p, tier.getLevel(), t.efficiency == null ? 1.0F : t.efficiency);
        };
    }
}
