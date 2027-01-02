package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mite.CubeKind;
import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Slime's deeper cousins, in four kinds by entity type. Their touch wears down gear: jelly and blob only leather, ooze and
 * pudding anything that is not gold, gem, soulforged or netherite. Acid never destroys an item and never touches a block.
 * The blob also paralyses, the ooze climbs walls and only lava and enchanted weapons hurt it, the pudding only fire, lava
 * and enchanted weapons.
 */
public class AcidCube extends Slime implements MiteMob {
    /** Gear acid cannot harm. */
    public static final TagKey<Item> ACID_PROOF = TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "acid_proof"));
    /** Gear every acid cube digests. */
    public static final TagKey<Item> DIGESTIBLE = TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "digestible"));

    public AcidCube(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes();
    }

    public CubeKind kind() {
        EntityType<?> type = getType();
        if (type == MiteMobs.BLOB.get()) {
            return CubeKind.BLOB;
        }
        if (type == MiteMobs.OOZE.get()) {
            return CubeKind.OOZE;
        }
        if (type == MiteMobs.PUDDING.get()) {
            return CubeKind.PUDDING;
        }
        return CubeKind.JELLY;
    }

    public boolean eats(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.is(ACID_PROOF)) {
            return false;
        }
        return kind().strongAcid() || stack.is(DIGESTIBLE);
    }

    /** Takes durability from {@code stack}, never its last point. */
    private static void wear(ItemStack stack, int amount) {
        stack.setDamageValue(MiteRules.worn(stack.getDamageValue(), stack.getMaxDamage(), amount));
    }

    /** Eats at one random piece of armour the cube can digest. */
    public void corrode(LivingEntity victim) {
        List<ItemStack> pieces = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR && eats(victim.getItemBySlot(slot))) {
                pieces.add(victim.getItemBySlot(slot));
            }
        }
        if (!pieces.isEmpty()) {
            wear(pieces.get(random.nextInt(pieces.size())), MiteRules.ACID_TOUCH_WEAR);
        }
    }

    @Override
    protected void dealDamage(LivingEntity victim) {
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        super.dealDamage(victim);
        if (victim.getHealth() + victim.getAbsorptionAmount() < before) {
            corrode(victim);
            if (kind() == CubeKind.BLOB && !victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && random.nextInt(3) == 0) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5), this);
            }
        }
    }

    @Override
    protected float getAttackDamage() {
        return super.getAttackDamage() + kind().extraDamage();
    }

    private MiteRules.Ward ward() {
        return switch (kind()) {
            case OOZE -> MiteRules.Ward.OOZE;
            case PUDDING -> MiteRules.Ward.PUDDING;
            default -> null;
        };
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        MiteRules.Ward ward = ward();
        // the blow wears the weapon whether or not it does anything to the cube
        if (!level().isClientSide && kind().strongAcid() && source.getDirectEntity() instanceof LivingEntity attacker
                && !(attacker instanceof Player player && player.getAbilities().instabuild) && eats(attacker.getMainHandItem())) {
            wear(attacker.getMainHandItem(), MiteRules.ACID_BLOW_WEAR);
        }
        if (ward != null && !Unliving.passes(this, ward, source)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    /** The pudding burns; the other cubes keep the slime's rules. */
    @Override
    public boolean onClimbable() {
        return kind() == CubeKind.OOZE && horizontalCollision || super.onClimbable();
    }

    /** An ooze barely hops: it creeps, and climbs instead. */
    @Override
    protected float getJumpPower() {
        return kind() == CubeKind.OOZE ? 0.2F : super.getJumpPower();
    }

    @Override
    protected float getSoundVolume() {
        return kind() == CubeKind.OOZE ? 0.05F : super.getSoundVolume();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }
}
