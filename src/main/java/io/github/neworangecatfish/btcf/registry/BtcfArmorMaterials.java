package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * One armor material per BTW armor family (plate, gimp, wool, padded, tanned_leather, special), built from the item
 * records: protection and durability per slot are the numbers of the four BTW pieces. Textures are
 * assets/btcf/textures/models/armor/&lt;family&gt;_layer_1.png and _2.png.
 */
public final class BtcfArmorMaterials {
    private static final Map<String, Material> FAMILIES = new HashMap<>();

    private BtcfArmorMaterials() {}

    public static synchronized ArmorMaterial family(String family) {
        if (FAMILIES.isEmpty()) {
            for (RegistrySpec.ItemSpec it : RegistrySpec.items().items) {
                if (it.armor == null) continue;
                Material m = FAMILIES.computeIfAbsent(it.armor.family, Material::new);
                ArmorItem.Type type = typeOf(it.armor.slot);
                m.defense.put(type, it.armor.points);
                m.durability.put(type, it.armor.durability);
                // BTW ArmorItemSteel takes no enchantment at an enchanting table, whatever its material says
                m.enchantability = "plate".equals(it.armor.family) ? 0 : Math.max(m.enchantability, it.armor.enchantability);
                m.knockbackResistance = Math.max(m.knockbackResistance, it.armor.knockbackResistance);
            }
        }
        Material m = FAMILIES.get(family);
        if (m == null) throw new IllegalArgumentException("no armor family " + family);
        return m;
    }

    private static ArmorItem.Type typeOf(String slot) {
        return switch (slot) {
            case "helmet" -> ArmorItem.Type.HELMET;
            case "chestplate" -> ArmorItem.Type.CHESTPLATE;
            case "leggings" -> ArmorItem.Type.LEGGINGS;
            case "boots" -> ArmorItem.Type.BOOTS;
            default -> throw new IllegalArgumentException(slot);
        };
    }

    private static final class Material implements ArmorMaterial {
        private final String family;
        private final EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        private final EnumMap<ArmorItem.Type, Integer> durability = new EnumMap<>(ArmorItem.Type.class);
        private int enchantability;
        private float knockbackResistance;

        Material(String family) {
            this.family = family;
        }

        @Override public int getDurabilityForType(ArmorItem.Type type) { return durability.getOrDefault(type, 1); }
        @Override public int getDefenseForType(ArmorItem.Type type) { return defense.getOrDefault(type, 0); }
        @Override public int getEnchantmentValue() { return enchantability; }
        @Override public SoundEvent getEquipSound() {
            return family.equals("plate") ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_LEATHER;
        }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return BtcfInfo.MOD_ID + ":" + family; }
        @Override public float getToughness() { return 0.0F; }
        @Override public float getKnockbackResistance() { return knockbackResistance; }
    }
}
