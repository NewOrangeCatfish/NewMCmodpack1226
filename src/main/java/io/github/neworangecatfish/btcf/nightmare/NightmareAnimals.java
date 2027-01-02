package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.AnimalNightmareRules;
import io.github.neworangecatfish.btcf.mob.BtwDrops;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode's farm animals (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): more health, extra leather, wool
 * and bat wings, eclipse animals that heal, stay fed and grow their wool back at once, a tamed horse that kicks monsters
 * while ridden, and snowballs that pull their target towards the thrower.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareAnimals {
    private static final String LAST_HIT = "btcf_nm_animal_hit";
    private static final String KICK_READY = "btcf_nm_horse_kick";

    private NightmareAnimals() {}

    /** The health Nightmare Mode gives this animal at stage {@code p}, or 0 for an animal it leaves alone. */
    public static double baseHealth(LivingEntity animal, int p) {
        if (animal instanceof MushroomCow) {
            return 0.0;
        } else if (animal instanceof Cow) {
            return AnimalNightmareRules.cowHealth(p);
        } else if (animal instanceof Chicken) {
            return AnimalNightmareRules.chickenHealth(p);
        } else if (animal instanceof Sheep) {
            return AnimalNightmareRules.sheepHealth(p);
        } else if (animal instanceof Pig) {
            return AnimalNightmareRules.pigHealth(p);
        } else if (animal instanceof AbstractHorse && !(animal instanceof Llama)) {
            return AnimalNightmareRules.HORSE_HEALTH;
        }
        return 0.0;
    }

    /** Sets the base health; a newly spawned animal is filled up. Returns true when the value changed. */
    public static boolean applyHealth(LivingEntity animal, int p, boolean fill) {
        double want = baseHealth(animal, p) * NiteMode.mobMultiplier(animal);
        var attr = animal.getAttribute(Attributes.MAX_HEALTH);
        if (want <= 0.0 || attr == null || attr.getBaseValue() == want) {
            return false;
        }
        attr.setBaseValue(want);
        if (fill || animal.getHealth() > animal.getMaxHealth()) {
            animal.setHealth(animal.getMaxHealth());
        }
        return true;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide() && !e.loadedFromDisk() && NightmareState.enabled() && e.getEntity() instanceof Animal animal) {
            applyHealth(animal, NightmareState.stage().progress(), true);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Animal animal) || animal.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        if (animal.tickCount % 120 == 0) {
            applyHealth(animal, NightmareState.stage().progress(), false);
        }
        if (animal instanceof AbstractHorse horse && horse.isTamed() && horse.getFirstPassenger() instanceof Player) {
            horseKick(horse);
        }
        if (animal.tickCount % 20 == 0 && EclipseBeasts.eclipsed(animal)) {
            eclipseSecond(animal);
        }
    }

    /** Once a second during an eclipse: a sheared sheep has its wool back, and an animal left alone for 20 seconds heals. */
    public static void eclipseSecond(Animal animal) {
        if (animal instanceof Sheep sheep && sheep.isSheared()) {
            sheep.setSheared(false);
        }
        var data = animal.getPersistentData();
        long now = animal.level().getGameTime();
        if (animal.isAlive() && animal.getHealth() < animal.getMaxHealth()
                && (!data.contains(LAST_HIT) || now - data.getLong(LAST_HIT) > AnimalNightmareRules.ECLIPSE_HEAL_QUIET_TICKS)) {
            animal.heal(1.0F);
        }
    }

    /** A ridden, tamed horse kicks the nearest monster within two blocks. */
    public static boolean horseKick(AbstractHorse horse) {
        long now = horse.level().getGameTime();
        var data = horse.getPersistentData();
        if (data.getLong(KICK_READY) > now) {
            return false;
        }
        Monster nearest = null;
        for (Monster m : horse.level().getEntitiesOfClass(Monster.class, horse.getBoundingBox().inflate(AnimalNightmareRules.HORSE_KICK_RANGE))) {
            if (m.isAlive() && (nearest == null || horse.distanceToSqr(m) < horse.distanceToSqr(nearest))) {
                nearest = m;
            }
        }
        if (nearest == null) {
            return false;
        }
        data.putLong(KICK_READY, now + AnimalNightmareRules.horseKickCooldown(horse.getRandom().nextInt(10)));
        nearest.knockback(1.0, horse.getX() - nearest.getX(), horse.getZ() - nearest.getZ());
        nearest.hurt(horse.damageSources().mobAttack(horse), AnimalNightmareRules.HORSE_KICK_DAMAGE);
        return true;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof Animal animal && !animal.level().isClientSide && NightmareState.enabled()) {
            animal.getPersistentData().putLong(LAST_HIT, animal.level().getGameTime());
        }
    }

    /** What an animal or bat drops on top of the normal loot. Runs after the normal drop rules. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent e) {
        LivingEntity mob = e.getEntity();
        if (mob.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        String scroll = mob instanceof Zombie ? "minecraft:smite" : mob instanceof Creeper ? "minecraft:blast_protection"
                : mob instanceof Bat ? "minecraft:feather_falling" : null;
        if (scroll != null) {
            var item = BtcfItems.get("arcane_scroll");
            e.getDrops().removeIf(d -> d.getItem().is(item) && d.getItem().hasTag()
                    && scroll.equals(d.getItem().getTag().getString("BtcfEnchantment")));
        }
        var random = mob.getRandom();
        if (mob instanceof Bat) {
            var wing = BtcfItems.get("bat_wing");
            for (ItemEntity drop : e.getDrops()) {
                if (drop.getItem().is(wing)) {
                    drop.getItem().setCount(AnimalNightmareRules.batWings(random.nextInt(4)));
                }
            }
        }
        if (mob.isBaby()) {
            return;
        }
        if (mob instanceof Cow) {
            int n = random.nextInt(3) + random.nextInt(1 + e.getLootingLevel()) + 1;
            add(e, new ItemStack(Items.LEATHER, n));
        }
        if (mob instanceof Sheep sheep && e.getSource().getEntity() instanceof Player) {
            for (int i = 0; i < 2; i++) {
                if (random.nextInt(4) == 0) {
                    add(e, new ItemStack(BtwDrops.woolPiece(sheep.getColor())));
                }
            }
        }
    }

    private static void add(LivingDropsEvent e, ItemStack stack) {
        LivingEntity mob = e.getEntity();
        ItemEntity drop = new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack);
        drop.setDefaultPickUpDelay();
        e.getDrops().add(drop);
    }

    /** A snowball that hits pulls its target towards the thrower; an animal is also slowed for two seconds. */
    @SubscribeEvent
    public static void onSnowball(ProjectileImpactEvent e) {
        if (e.getProjectile().level().isClientSide || !NightmareState.enabled() || !(e.getProjectile() instanceof Snowball ball)
                || !(e.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
                || !(ball.getOwner() instanceof LivingEntity thrower)) {
            return;
        }
        pull(target, thrower);
    }

    public static void pull(LivingEntity target, LivingEntity thrower) {
        if (target instanceof Player p && (p.getAbilities().invulnerable || p.isSpectator())) {
            return;
        }
        Vec3 d = thrower.position().subtract(target.position());
        // the original never normalised this vector, so the pull grows with the distance
        double x = d.x * AnimalNightmareRules.SNOWBALL_PULL;
        double z = d.z * AnimalNightmareRules.SNOWBALL_PULL;
        double y = target.getDeltaMovement().y;
        if (thrower != target && y <= -0.07 && y >= -0.08) {
            y = AnimalNightmareRules.snowballLift(d.y);
        }
        target.setDeltaMovement(x, y, z);
        target.hurtMarked = true;
        if (target instanceof Animal) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, AnimalNightmareRules.SNOWBALL_SLOW_TICKS, 0));
        }
    }
}
