package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Cows and horses kick back (BTW patches both with kick behaviour; the data lists "kicks" for CowEntity and HorseBaseEntity,
 * the numbers were not read). An adult cow or horse that a player hits from at most 3 blocks kicks that player once per
 * second: 7 damage (3.5 hearts, owner playtest 2: "3 or 4 hearts") from a cow, 8 from a horse (the owner's choice; BTW's
 * KickingAnimal deals 7), and a shove away from the animal.
 * A cow kick also tells the clients, which swing the cow's hind legs back (client/ClientKick). The animal also panics as in vanilla
 * (PanicGoal fires on the hurt). The cooldown is inferred and needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KickBack {
    private KickBack() {}

    public static final double RANGE_SQ = 3.0 * 3.0;
    public static final int COOLDOWN_TICKS = 20;
    public static final float COW_DAMAGE = 7.0F;
    public static final float HORSE_DAMAGE = 8.0F;
    private static final String LAST_KICK = "btcf_last_kick";

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide() || !(victim instanceof Animal animal) || animal.isBaby()
                || !(e.getSource().getEntity() instanceof Player player)) {
            return;
        }
        kick(animal, player);
    }

    /** Kicks the player if this animal kicks and is ready; returns true when it did. */
    public static boolean kick(Animal animal, Player player) {
        float damage = damageOf(animal);
        if (!ModeRules.largeAnimalsKick || damage <= 0 || player.getAbilities().invulnerable || animal.distanceToSqr(player) > RANGE_SQ || !animal.isAlive()) {
            return false;
        }
        if (animal.isVehicle() && animal.getPassengers().contains(player)) {
            return false;
        }
        long now = animal.level().getGameTime();
        long last = animal.getPersistentData().contains(LAST_KICK) ? animal.getPersistentData().getLong(LAST_KICK) : Long.MIN_VALUE / 2;
        if (now - last < COOLDOWN_TICKS) {
            return false;
        }
        animal.getPersistentData().putLong(LAST_KICK, now);
        DamageSource source = animal.damageSources().mobAttack(animal);
        // BTW AnimalKickStrengthMultiplier: a kick on a player is weaker on Relaxed, in whole damage points
        player.hurt(source, (int) (damage * ModeRules.animalKickStrength));
        double dx = player.getX() - animal.getX();
        double dz = player.getZ() - animal.getZ();
        // Nightmare Mode: an eclipsed animal's kick throws three times as far
        player.knockback((io.github.neworangecatfish.btcf.nightmare.EclipseBeasts.eclipsed(animal) ? 1.8 : 0.6)
                * ModeRules.animalKickStrength, -dx, -dz);
        MobNetwork.sendKick(animal);
        return true;
    }

    public static float damageOf(Animal animal) {
        if (animal instanceof Cow) {
            return COW_DAMAGE;
        }
        if (animal instanceof AbstractHorse) {
            return HORSE_DAMAGE;
        }
        return 0;
    }
}
