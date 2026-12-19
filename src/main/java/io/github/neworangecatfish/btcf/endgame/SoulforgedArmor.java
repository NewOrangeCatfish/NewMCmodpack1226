package io.github.neworangecatfish.btcf.endgame;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** BTW's set-bonus checks for the soulforged steel ("plate") armor and the ender spectacles. */
public final class SoulforgedArmor {
    private SoulforgedArmor() {}

    public static final String PLATE_FAMILY = "btcf:plate";
    public static final String SPECIAL_FAMILY = "btcf:special";

    private static boolean family(ItemStack stack, String family) {
        return stack.getItem() instanceof ArmorItem a && family.equals(a.getMaterial().getName());
    }

    public static boolean isPlate(ItemStack stack) {
        return family(stack, PLATE_FAMILY);
    }

    public static boolean wearingHelm(LivingEntity e) {
        return isPlate(e.getItemBySlot(EquipmentSlot.HEAD));
    }

    public static boolean wearingBoots(LivingEntity e) {
        return isPlate(e.getItemBySlot(EquipmentSlot.FEET));
    }

    /** All four armor slots hold soulforged steel plate armor. */
    public static boolean wearingFullSuit(LivingEntity e) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!isPlate(e.getItemBySlot(s))) return false;
        }
        return true;
    }

    /** The ender spectacles are the "special" family helmet. */
    public static boolean wearingEnderSpectacles(LivingEntity e) {
        ItemStack head = e.getItemBySlot(EquipmentSlot.HEAD);
        return family(head, SPECIAL_FAMILY);
    }
}
