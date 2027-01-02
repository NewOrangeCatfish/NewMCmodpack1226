package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfFoodData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What blood armour and the blood sword do in Nightmare Mode 1.1.6 (elmi2305, MIT; new code). The sword can give back health and
 * food when it hits; a kill with it mends the blood tools and armour and now and then leaves a blood orb; a kill in the whole set
 * (four pieces and the sword) heals and can give Strength and Regeneration; potion effects wear off sooner in the armour.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BloodGear {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private BloodGear() {}

    private static Item piece(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> NightmareItems.BLOOD_HELMET.get();
            case CHEST -> NightmareItems.BLOOD_CHESTPLATE.get();
            case LEGS -> NightmareItems.BLOOD_LEGGINGS.get();
            default -> NightmareItems.BLOOD_BOOTS.get();
        };
    }

    /** How many blood armour pieces are worn. */
    public static int worn(LivingEntity entity) {
        int n = 0;
        for (EquipmentSlot slot : ARMOR) {
            if (entity.getItemBySlot(slot).is(piece(slot))) {
                n++;
            }
        }
        return n;
    }

    public static boolean holdsSword(LivingEntity entity) {
        return entity.getMainHandItem().is(NightmareItems.BLOOD_SWORD.get());
    }

    /** All four pieces and the sword in hand. */
    public static boolean fullSet(LivingEntity entity) {
        return holdsSword(entity) && worn(entity) == 4;
    }

    /** In 1 of {@code 10 - 2 x pieces} ticks an effect on a wearer loses a second tick. */
    public static boolean drainsExtra(LivingEntity wearer, RandomSource random) {
        if (!NightmareState.enabled()) {
            return false;
        }
        // every creature's effects run out a tenth faster; blood armour raises that up to every second tick
        return random.nextInt(10 - worn(wearer) * 2) == 0;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttack(AttackEntityEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || !NightmareState.enabled() || !holdsSword(p) || !(e.getTarget() instanceof Mob target)
                || target instanceof WitherBoss || target.invulnerableTime != 0 || p.hasEffect(MobEffects.WEAKNESS)) {
            return;
        }
        lifeSteal(p, p.getRandom());
    }

    /** One hit's chances to give health and food back; better with every piece worn. */
    public static void lifeSteal(Player p, RandomSource random) {
        int chance = 12 - worn(p) * 2;
        if (random.nextInt(chance) == 0) {
            p.heal(random.nextInt(chance + 2) == 0 ? 2.0F : 1.0F);
        }
        if (random.nextInt((int) (chance / 1.5)) == 0 && p.getFoodData() instanceof BtcfFoodData food && food.model().food() < 57) {
            food.model().setFood(food.model().food() + 3);
        }
        if (fullSet(p) && random.nextInt(3) == 0 && p.fallDistance > 0.0F) {
            p.heal(1.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || !NightmareState.enabled() || !(e.getSource().getEntity() instanceof Player p)
                || !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) {
            return;
        }
        onKill(p, victim, p.getRandom());
    }

    public static void onKill(Player p, LivingEntity victim, RandomSource random) {
        if (fullSet(p)) {
            if (random.nextInt(NightmareState.bloodMoon() ? 2 : 3) == 0) {
                MobEffectInstance strength = p.getEffect(MobEffects.DAMAGE_BOOST);
                if (strength != null && strength.getAmplifier() == 0) {
                    if (random.nextInt(5) == 0 && strength.getDuration() <= 100) {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1));
                    }
                    p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
                } else {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
                }
            }
            p.heal(random.nextInt(2) + 1);
        }
        if (!holdsSword(p)) {
            return;
        }
        mend(p.getMainHandItem(), random.nextInt(4) + 1);
        for (ItemStack stack : p.getInventory().items) {
            if (isTool(stack) && random.nextInt(4) != 0) {
                mend(stack, random.nextInt(4) + 1);
            }
        }
        if (random.nextInt(24) == 0) {
            victim.level().addFreshEntity(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(),
                    new ItemStack(NightmareItems.BLOOD_ORB.get())));
        }
        int amount = random.nextInt(5);
        for (int i = 0; i < 2; i++) {
            mend(p.getItemBySlot(ARMOR[random.nextInt(4)]), amount);
        }
    }

    private static boolean isTool(ItemStack s) {
        return s.is(NightmareItems.BLOOD_SWORD.get()) || s.is(NightmareItems.BLOOD_PICKAXE.get()) || s.is(NightmareItems.BLOOD_AXE.get())
                || s.is(NightmareItems.BLOOD_SHOVEL.get()) || s.is(NightmareItems.BLOOD_HOE.get());
    }

    private static void mend(ItemStack stack, int amount) {
        if (stack.isDamageableItem()) {
            stack.setDamageValue(Math.max(stack.getDamageValue() - amount, 0));
        }
    }
}
