package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseBeastRules;
import io.github.neworangecatfish.btcf.mixin.LivingEntityJumpingAccessor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;

/**
 * Nightmare Mode's eclipse animals (pigs that leap and blow up, sheep that butt, chickens that strike back with lightning and
 * can be ridden through the air), the eclipse tricks of zombies, silverfish, endermen, ghasts and zombified piglins, slimes that
 * split while they jump, and the Magic Arrow. Numbers in {@link EclipseBeastRules}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EclipseBeasts {
    private static final String PIG_JUMPS = "btcf_nm_pig_jumps";
    private static final String PIG_HISSED = "btcf_nm_pig_hissed";
    private static final String FLIGHT = "btcf_nm_flight";
    private static final String SWAP_AT = "btcf_nm_swap_at";
    private static final String SPLITS = "btcf_nm_splits";
    private static final String STREAK = "btcf_nm_streak";

    private EclipseBeasts() {}

    /** Animals carry no eclipse mark: they are eclipsed while the eclipse lasts (never in the End). */
    public static boolean eclipsed(LivingEntity e) {
        return NightmareState.enabled() && e.level().dimension() != Level.END
                && (NightmareState.eclipse() || NightmareMobs.isEclipsed(e));
    }

    // ---- pigs and sheep ----

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide()) {
            return;
        }
        Entity entity = e.getEntity();
        if (entity instanceof Pig pig) {
            pig.goalSelector.addGoal(0, new ChaseGoal(pig, EclipseBeastRules.PIG_CHASE_SPEED));
        } else if (entity instanceof Sheep sheep) {
            sheep.goalSelector.addGoal(0, new ChaseGoal(sheep, EclipseBeastRules.SHEEP_CHASE_SPEED));
        } else if (!e.loadedFromDisk() && entity instanceof LargeFireball ball && ball.getOwner() instanceof Ghast ghast
                && ghast.getRandom().nextInt(3) == 0) {
            ghastLunge(ghast);
        }
    }

    /** An eclipsed animal goes for the nearest survival player within 16 blocks. */
    static final class ChaseGoal extends Goal {
        private final Animal animal;
        private final double speed;
        private Player target;
        private int repath;

        ChaseGoal(Animal animal, double speed) {
            this.animal = animal;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!eclipsed(this.animal) || this.animal.isBaby()) {
                return false;
            }
            this.target = this.animal.level().getNearestPlayer(this.animal.getX(), this.animal.getY(), this.animal.getZ(),
                    EclipseBeastRules.CHASE_RANGE, p -> p instanceof Player pl && !pl.isCreative() && !pl.isSpectator() && pl.isAlive());
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return eclipsed(this.animal) && this.target != null && this.target.isAlive() && !this.target.isCreative()
                    && this.animal.distanceTo(this.target) < EclipseBeastRules.CHASE_RANGE;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true; // the chase re-paths every 2 or 3 ticks
        }

        @Override
        public void tick() {
            this.animal.setTarget(this.target);
            this.animal.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if (--this.repath <= 0) {
                this.repath = 2 + this.animal.getRandom().nextInt(2);
                this.animal.getNavigation().moveTo(this.target, this.speed);
            }
        }

        @Override
        public void stop() {
            this.target = null;
            this.animal.getNavigation().stop();
            this.animal.setTarget(null);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity living = e.getEntity();
        if (living.level().isClientSide()) {
            return;
        }
        if (living instanceof Pig pig) {
            pigTick(pig);
        } else if (living instanceof Sheep sheep) {
            sheepTick(sheep);
        } else if (living instanceof Chicken chicken && chicken.getFirstPassenger() instanceof ServerPlayer rider) {
            flyChicken(chicken, rider);
        }
    }

    /** The leap: up to 7 blocks it hisses, within 3 it jumps at the player, within 1.5 it blows up. */
    public static void pigTick(Pig pig) {
        if (!(pig.getTarget() instanceof Player player) || !eclipsed(pig)) {
            return;
        }
        double d = pig.distanceTo(player);
        var data = pig.getPersistentData();
        if (d > 1.5 && d < 7.0) {
            if (!data.getBoolean(PIG_HISSED)) {
                pig.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
                data.putBoolean(PIG_HISSED, true);
            }
            if (d < 3.0 && pig.onGround()) {
                data.putInt(PIG_JUMPS, Math.min(data.getInt(PIG_JUMPS) + 1, 10));
                Vec3 to = new Vec3(player.getX() - pig.getX(), 0.0, player.getZ() - pig.getZ()).normalize();
                pig.setDeltaMovement(to.x * 0.2, 0.4, to.z * 0.2);
                pig.hasImpulse = true;
            }
        } else if (d > 6.0) {
            data.putBoolean(PIG_HISSED, false);
        } else if (d <= 1.5 || data.getInt(PIG_JUMPS) == 10) {
            pig.level().explode(pig, pig.getX(), pig.getY(), pig.getZ(), EclipseBeastRules.PIG_BLAST, false, Level.ExplosionInteraction.MOB);
            pig.discard();
        }
    }

    public static void sheepTick(Sheep sheep) {
        if (!(sheep.getTarget() instanceof Player player) || !eclipsed(sheep)) {
            return;
        }
        double d = sheep.distanceTo(player);
        if (d < 1.3) {
            if (player.hurt(sheep.damageSources().mobAttack(sheep), EclipseBeastRules.SHEEP_BUTT)) {
                player.knockback(1.0, sheep.getX() - player.getX(), sheep.getZ() - player.getZ());
                player.hurtMarked = true;
            }
        } else if (d < 7.0) {
            sheep.setXRot(90.0F);
        }
    }

    /** Eclipsed pigs cannot be knocked back. */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent e) {
        if (e.getEntity() instanceof Pig pig && eclipsed(pig)) {
            e.setCanceled(true);
        }
    }

    // ---- chickens ----

    /** Whoever hurts an eclipsed chicken is struck by lightning. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof Chicken chicken && chicken.level() instanceof ServerLevel level && eclipsed(chicken)) {
            Entity by = e.getSource().getDirectEntity();
            if (by instanceof LivingEntity || by instanceof Projectile) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(by.position());
                    level.addFreshEntity(bolt);
                }
            }
        }
    }

    @SubscribeEvent
    public static void mountChicken(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Chicken chicken) || e.getHand() != InteractionHand.MAIN_HAND || chicken.isVehicle()
                || e.getEntity().isPassenger()) {
            return;
        }
        // the client does not know the day is eclipsed here, so only the server mounts
        if (!e.getLevel().isClientSide() && eclipsed(chicken)) {
            e.getEntity().startRiding(chicken);
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** A ridden eclipsed chicken: jump to climb, steer with the movement keys, until it tires. */
    public static void flyChicken(Chicken chicken, Player rider) {
        if (!eclipsed(chicken)) {
            return;
        }
        chicken.setYRot(rider.getYRot());
        chicken.setYBodyRot(rider.getYRot());
        chicken.setXRot(rider.getXRot() * 0.5F);
        Vec3 v = chicken.getDeltaMovement();
        if (v.y < -0.1) {
            v = new Vec3(v.x, -0.1, v.z);
        }
        boolean tired = chicken.hasEffect(MobEffects.DAMAGE_BOOST);
        if (!tired) {
            if (((LivingEntityJumpingAccessor) rider).btcf$isJumping()) {
                v = new Vec3(v.x, 0.12, v.z);
            }
        }
        chicken.setDeltaMovement(v);
        if (!tired) {
            chicken.moveRelative(rider.isSprinting() ? 0.035F : 0.024F, new Vec3(rider.xxa, 0.0, rider.zza));
            int flight = chicken.getPersistentData().getInt(FLIGHT) + 2;
            if (flight > EclipseBeastRules.CHICKEN_TIRES_AT) {
                chicken.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, EclipseBeastRules.CHICKEN_TIRED_TICKS, 0));
                chicken.playSound(SoundEvents.CHICKEN_HURT, 1.0F, 0.5F);
                flight = 0;
            }
            chicken.getPersistentData().putInt(FLIGHT, flight);
        }
    }

    // ---- silverfish, zombie piglins, endermen ----

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof Player player) || player.level().isClientSide() || !NightmareState.enabled()) {
            return;
        }
        Entity by = e.getSource().getDirectEntity();
        if (by instanceof Silverfish fish && fish.getType() == EntityType.SILVERFISH) {
            silverfishBite(fish, player, fish.getRandom().nextFloat(), fish.getRandom().nextInt(2));
        } else if (by instanceof ZombifiedPiglin piglin && NightmareMobs.isEclipsed(piglin)) {
            piglinTricks(piglin, player, piglin.getRandom().nextInt(12), piglin.getRandom().nextInt(16));
        } else if (by instanceof EnderMan enderman && NightmareMobs.isEclipsed(enderman)) {
            endermanTricks(enderman, player);
        }
    }

    /** Slowness or mining fatigue; after the Wither a rare wither bite, and an eclipsed one poisons; both of those cost it its life. */
    public static void silverfishBite(Silverfish fish, Player player, float witherRoll, int slowRoll) {
        if (NightmareState.stage().progress() > 1 && witherRoll < 0.05F * (float) NiteMode.mobMultiplier(fish)) {
            fish.discard();
            player.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 0));
        }
        player.addEffect(new MobEffectInstance(slowRoll == 0 ? MobEffects.MOVEMENT_SLOWDOWN : MobEffects.DIG_SLOWDOWN, 60, 0));
        if (NightmareMobs.isEclipsed(fish)) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 260, 0));
            fish.discard();
        }
    }

    /** One hit in 12 poisons; one in 16 knocks the held item away, or an empty-handed piglin takes it. */
    public static void piglinTricks(ZombifiedPiglin piglin, Player player, int poisonRoll, int stealRoll) {
        if (poisonRoll == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
        }
        ItemStack held = player.getMainHandItem();
        if (stealRoll != 0 || held.isEmpty()) {
            return;
        }
        ItemStack own = piglin.getMainHandItem();
        if (own.getItem() instanceof SwordItem || own.getItem() instanceof AxeItem || own.getItem() instanceof net.minecraft.world.item.ShovelItem) {
            player.drop(player.getInventory().removeFromSelected(true), false);
            piglin.playSound(SoundEvents.ITEM_BREAK, 0.5F, 2.0F);
        } else if (own.isEmpty()) {
            piglin.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
            piglin.setGuaranteedDrop(EquipmentSlot.MAINHAND);
            // or it despawns with the player's item in its hand
            piglin.setPersistenceRequired();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    /** Shuffles the hotbar now and then, and sets off any TNT it carries in the player's face. */
    public static void endermanTricks(EnderMan enderman, Player player) {
        long now = enderman.level().getGameTime();
        if (now >= enderman.getPersistentData().getLong(SWAP_AT)) {
            var items = player.getInventory().items;
            for (int i = 8; i > 0; i--) {
                int j = enderman.getRandom().nextInt(i + 1);
                ItemStack a = items.get(i);
                items.set(i, items.get(j));
                items.set(j, a);
            }
            enderman.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
            enderman.getPersistentData().putLong(SWAP_AT, now + 80 + enderman.getRandom().nextInt(40));
        }
        if (enderman.getCarriedBlock() != null && enderman.getCarriedBlock().is(Blocks.TNT)) {
            // gone before the blast: the blast is the enderman's own hit, and would set the same TNT off again without end
            enderman.setCarriedBlock(null);
            enderman.level().explode(enderman, player.getX(), player.getY(), player.getZ(), 2.0F, false, Level.ExplosionInteraction.NONE);
            Vec3 away = new Vec3(player.getX() - enderman.getX(), 0.0, player.getZ() - enderman.getZ()).normalize().scale(4.0);
            player.setDeltaMovement(player.getDeltaMovement().x + away.x, 0.4, player.getDeltaMovement().z + away.z);
            player.hurtMarked = true;
        }
    }

    /** One teleport in 8 leaves an eclipsed enderman holding TNT. */
    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent.EnderEntity e) {
        if (e.getEntityLiving() instanceof EnderMan enderman && !enderman.level().isClientSide() && NightmareState.enabled()
                && NightmareMobs.isEclipsed(enderman) && enderman.getRandom().nextInt(8) == 0) {
            enderman.setCarriedBlock(Blocks.TNT.defaultBlockState());
        }
    }

    /** One eclipsed fireball in three carries the ghast toward a target more than 16 blocks off. */
    public static void ghastLunge(Ghast ghast) {
        LivingEntity target = ghast.getTarget();
        if (target != null && NightmareState.enabled() && NightmareMobs.isEclipsed(ghast) && ghast.distanceToSqr(target) > 256.0) {
            ghast.setDeltaMovement(target.position().subtract(ghast.position()).scale(0.02));
            ghast.hasImpulse = true;
        }
    }

    // ---- zombies ----

    /** An eclipsed zombie a player kills bursts into 1 to 5 silverfish and jungle spiders (a spider counts for two). */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof Zombie zombie && !(zombie instanceof ZombifiedPiglin)
                && !(zombie instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie)
                && zombie.level() instanceof ServerLevel level && NightmareState.enabled() && NightmareMobs.isEclipsed(zombie)
                && e.getSource().getEntity() instanceof Player) {
            burst(level, zombie, zombie.getRandom().nextInt(5) + 1);
        }
    }

    public static void burst(ServerLevel level, Zombie zombie, int count) {
        for (int i = count; i > 0; ) {
            boolean spider = i >= 2 && zombie.getRandom().nextBoolean();
            Mob m = spider ? BtcfMobs.JUNGLE_SPIDER.get().create(level) : EntityType.SILVERFISH.create(level);
            i -= spider ? 2 : 1;
            if (m != null) {
                m.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getRandom().nextFloat() * 90.0F, 0.0F);
                level.addFreshEntity(m);
            }
        }
    }

    // ---- slimes ----

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (e.getEntity() instanceof Slime slime && slime.getType() == EntityType.SLIME && slime.level() instanceof ServerLevel level
                && NightmareState.enabled()) {
            trySplit(level, slime, slime.getRandom()::nextInt);
        }
    }

    /** A jumping slime of size 2 or more may shed a smaller one. */
    public static boolean trySplit(ServerLevel level, Slime slime, java.util.function.IntUnaryOperator rng) {
        boolean dark = NightmareMobs.isEclipsed(slime);
        var data = slime.getPersistentData();
        int splits = data.getInt(SPLITS);
        float streak = data.contains(STREAK) ? data.getFloat(STREAK) : 1.0F;
        if (slime.getSize() < 2 || splits >= EclipseBeastRules.maxSplits(dark)
                || rng.applyAsInt(EclipseBeastRules.splitBound(dark, streak)) != 0) {
            return false;
        }
        Slime child = EntityType.SLIME.create(level);
        if (child == null) {
            return false;
        }
        child.setSize(Math.max(1, EclipseBeastRules.childSize(dark, slime.getSize())), true);
        child.moveTo(slime.getX(), slime.getY(), slime.getZ(), slime.getYRot(), 0.0F);
        level.addFreshEntity(child);
        if (dark) {
            child.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
        }
        data.putFloat(STREAK, streak + 1 + slime.getSize());
        data.putInt(SPLITS, splits + 1);
        return true;
    }

    // ---- the magic arrow ----

    /** A magic arrow lands however recently its target was hurt, and half the time finds its way back to the archer. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof AbstractArrow arrow) || arrow.level().isClientSide()
                || !arrow.getTags().contains(MagicArrowItem.TAG) || !(e.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)) {
            return;
        }
        target.invulnerableTime = 0;
        // An arrow comes back once at most, and then it is no longer in the world to pick up: a piercing arrow used to pay out
        // on every mob it crossed and could still be collected. A shot Infinity made free (CREATIVE_ONLY) never pays out, even
        // if the archer has put the bow away before it lands.
        if (arrow.getOwner() instanceof Player player && arrow.pickup == AbstractArrow.Pickup.ALLOWED
                && !player.getAbilities().instabuild && player.getRandom().nextBoolean()
                && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, player.getMainHandItem()) == 0
                && !player.getMainHandItem().isEmpty()
                && player.getInventory().add(new ItemStack(NightmareItems.MAGIC_ARROW.get()))) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
    }
}
