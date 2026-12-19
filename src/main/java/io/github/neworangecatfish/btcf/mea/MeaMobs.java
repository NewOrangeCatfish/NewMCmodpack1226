package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.mixin.GhastAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Applies the Mobs Enhancement Addon stats to a freshly spawned vanilla mob. Base values go on the instance, so loaded mobs keep theirs. */
public final class MeaMobs {
    private MeaMobs() {}

    /** Returns true if the mob was one of the changed kinds. */
    public static boolean apply(LivingEntity mob, int level) {
        if (mob instanceof Zombie z && mob.getType() == net.minecraft.world.entity.EntityType.ZOMBIE) {
            health(z, MeaRules.zombieHealth(level));
        } else if (mob instanceof Skeleton sk) {
            health(sk, MeaRules.skeletonHealth(level));
            skeletonGear(sk, level);
        } else if (mob instanceof Witch w) {
            health(w, MeaRules.witchHealth(level));
        } else if (mob.getType() == net.minecraft.world.entity.EntityType.SPIDER && mob instanceof Spider sp) {
            health(sp, MeaRules.spiderHealth(level));
            int fx = MeaRules.spiderEffect(level, mob.getRandom().nextInt(16));
            if (fx == 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0, false, false));
            } else if (fx == 1) {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 0, false, false));
            } else if (fx == 2) {
                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
            }
        } else if (mob instanceof Creeper c) {
            health(c, MeaRules.creeperHealth(level));
            ((CreeperAccessor) c).btcf$setMaxSwell(MeaRules.creeperFuse(level));
            if (MeaRules.creeperCharged(level, mob.getRandom().nextInt(8))) {
                c.getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
            }
        } else if (mob instanceof Blaze b) {
            health(b, MeaRules.blazeHealth(level));
        } else if (mob instanceof Ghast g) {
            health(g, MeaRules.ghastHealth(level));
            ((GhastAccessor) g).btcf$setExplosionPower(MeaRules.ghastExplosionPower(level));
        } else if (mob instanceof Silverfish s) {
            health(s, MeaRules.silverfishHealth(level));
        } else if (mob instanceof MagmaCube m) {
            health(m, MeaRules.magmaCubeHealth(m.getSize(), level));
        } else {
            return false;
        }
        return true;
    }

    private static void health(LivingEntity mob, double value) {
        var attr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.setBaseValue(value);
            mob.setHealth((float) value);
        }
    }

    /** One skeleton in 8 holds a melee weapon instead of a bow; a bow comes with 2 to 15 uses left. */
    static void skeletonGear(Skeleton sk, int level) {
        if (MeaRules.skeletonMelee(sk.getRandom().nextInt(8))) {
            ItemStack weapon;
            if (MeaRules.meleeIsAxe(sk.getRandom().nextInt(4))) {
                weapon = new ItemStack(Items.STONE_AXE);
            } else {
                var club = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "bone_club"));
                weapon = new ItemStack(club != null && club != Items.AIR ? club : Items.STONE_AXE);
            }
            sk.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            sk.setDropChance(EquipmentSlot.MAINHAND, 0.99F);
            return;
        }
        ItemStack hand = sk.getItemBySlot(EquipmentSlot.MAINHAND);
        if (hand.is(Items.BOW)) {
            int uses = 2 + sk.getRandom().nextInt(MeaRules.bowUsesBound(level));
            hand.setDamageValue(Math.max(0, hand.getMaxDamage() - uses));
        }
    }
}
