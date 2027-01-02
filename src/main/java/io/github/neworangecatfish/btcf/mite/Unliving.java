package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Which weapons hurt the mobs that mundane weapons cannot. MITE asks for silver or enchantment: a weapon counts when it is
 * enchanted, is in {@code btcf:harms_the_unliving} (soulforged steel), is silver, or is a Tinkers' tool with Smite.
 * Silver is Ice and Fire's: its own tools ({@code btcf:silver_weapons}) and any Tinkers' tool with a silver part.
 */
public final class Unliving {
    private Unliving() {}

    public static final TagKey<Item> BANE = TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "harms_the_unliving"));

    public static final TagKey<Item> SILVER = ItemTags.create(new ResourceLocation(BtcfInfo.MOD_ID, "silver_weapons"));
    public static final TagKey<Item> SILVER_INGOTS = ItemTags.create(new ResourceLocation("forge", "ingots/silver"));
    private static final String SILVER_MATERIAL = "tconstruct:silver";

    /** Whether this game has silver to make a weapon from: Tinkers' tools, and a mod that brings silver ingots. */
    public static boolean silverExists() {
        var items = ForgeRegistries.ITEMS.tags();
        return ModList.get().isLoaded("tconstruct") && items != null && !items.getTag(SILVER_INGOTS).isEmpty();
    }

    public static boolean isSilver(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(SILVER)) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("tic_materials", Tag.TAG_LIST)) {
            ListTag materials = tag.getList("tic_materials", Tag.TAG_STRING);
            for (int i = 0; i < materials.size(); i++) {
                String material = materials.getString(i);
                if (material.equals(SILVER_MATERIAL) || material.startsWith(SILVER_MATERIAL + "#")) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isBane(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isEnchanted() || stack.is(BANE) || isSilver(stack)) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("tic_modifiers", Tag.TAG_LIST)) {
            ListTag modifiers = tag.getList("tic_modifiers", Tag.TAG_COMPOUND);
            for (int i = 0; i < modifiers.size(); i++) {
                if ("tconstruct:smite".equals(modifiers.getCompound(i).getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    public static MiteRules.Hit classify(DamageSource source) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return MiteRules.Hit.VOID;
        }
        if (source.is(DamageTypes.LAVA)) {
            return MiteRules.Hit.LAVA;
        }
        Entity direct = source.getDirectEntity();
        if (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
            return MiteRules.Hit.MAGIC;
        }
        if (direct instanceof LivingEntity attacker) {
            return isBane(attacker.getMainHandItem()) ? MiteRules.Hit.SPECIAL_WEAPON : MiteRules.Hit.MUNDANE_WEAPON;
        }
        if (source.is(DamageTypeTags.IS_FIRE)) {
            return MiteRules.Hit.FIRE;
        }
        if (direct instanceof Projectile projectile) {
            if (projectile instanceof ThrownTrident trident && trident.isFoil()) {
                return MiteRules.Hit.SPECIAL_WEAPON;
            }
            // an arrow does not remember its bow: the shooter's hands say what it was shot with
            if (projectile.getOwner() instanceof LivingEntity shooter
                    && (isBane(shooter.getMainHandItem()) || isBane(shooter.getOffhandItem()))) {
                return MiteRules.Hit.SPECIAL_WEAPON;
            }
            return MiteRules.Hit.MUNDANE_WEAPON;
        }
        if (source.is(DamageTypes.DROWN)) {
            return MiteRules.Hit.WATER;
        }
        return MiteRules.Hit.OTHER;
    }

    /** True when the hit goes through; otherwise the attacking player is told why nothing happened. */
    public static boolean passes(LivingEntity mob, MiteRules.Ward ward, DamageSource source) {
        if (ward.takes(classify(source))) {
            return true;
        }
        if (!mob.level().isClientSide && source.getEntity() instanceof Player player) {
            String message = silverExists() ? "message.btcf.mite_immune_silver" : "message.btcf.mite_immune";
            player.displayClientMessage(Component.translatable(message, mob.getDisplayName()), true);
            mob.playSound(SoundEvents.SHIELD_BLOCK, 0.5F, 1.6F);
        }
        return false;
    }
}
