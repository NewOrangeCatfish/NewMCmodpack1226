package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Mobs Enhancement Addon rules (M.E.A. 0.3.1 by Pot_Tx, MIT; new code). Stats of new mobs, skeleton bows that wear out, silverfish
 * that split, creepers that blow up when an explosion hits them, shears that set one off, ghasts that only fireballs and magic
 * hurt (arrows and thrown items fly through), zombified piglins that notice a close player, and magma cubes that melt to lava.
 * Where Nightmare Mode has the same rule and is on, Nightmare's version runs and this one steps aside.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MeaEvents {
    private MeaEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.getServer().getTickCount() % 40 == 0) {
            MeaState.refresh(e.getServer());
        }
    }

    /** Runs before Nightmare Mode's join handler, so Nightmare's numbers win where both are on. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !MeaState.enabled()) {
            return;
        }
        if (e.getEntity() instanceof AbstractArrow arrow && arrow.getOwner() instanceof Skeleton sk && !e.loadedFromDisk()) {
            wearBow(sk);
            aimAhead(arrow, sk, 1.6, MeaRules.arrowSpread(MeaState.level()), true);
            return;
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.projectile.ThrownPotion potion
                && potion.getOwner() instanceof net.minecraft.world.entity.monster.Witch witch && !e.loadedFromDisk()) {
            aimAhead(potion, witch, 0.75, 8.0F, false);
            return;
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.Mob m) {
            MeaMobs.behaviours(m);
        }
        if (e.getEntity() instanceof LivingEntity mob && !e.loadedFromDisk()) {
            MeaMobs.apply(mob, MeaState.level());
        }
    }

    /** Each shot costs the skeleton's bow one use; a broken bow leaves the skeleton empty handed. */
    /** Points a freshly shot projectile at where the target will be when it arrives. */
    static void aimAhead(net.minecraft.world.entity.projectile.Projectile shot, net.minecraft.world.entity.Mob shooter, double speed, float spread, boolean arc) {
        LivingEntity target = shooter.getTarget();
        if (target == null) {
            return;
        }
        double mx = target.getX() - target.xo;
        double my = target.getY() - target.yo;
        double mz = target.getZ() - target.zo;
        double tx = target.getX();
        double ty = target.getY(0.3333333333333333);
        double tz = target.getZ();
        double t = MeaRules.interceptTime(tx - shot.getX(), ty - shot.getY(), tz - shot.getZ(), mx, my, mz, speed);
        if (t > 0) {
            tx += mx * t;
            ty += my * t;
            tz += mz * t;
        }
        double dx = tx - shot.getX();
        double dy = ty - shot.getY();
        double dz = tz - shot.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        shot.shoot(dx, dy + horizontal * 0.2, dz, (float) speed, spread);
    }

    static void wearBow(Skeleton sk) {
        ItemStack bow = sk.getItemBySlot(EquipmentSlot.MAINHAND);
        if (bow.is(Items.BOW)) {
            bow.setDamageValue(bow.getDamageValue() + 1);
            if (bow.getDamageValue() >= bow.getMaxDamage()) {
                sk.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (!MeaState.enabled() || e.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity victim = e.getEntity();
        if (victim instanceof Silverfish fish && e.getSource().getEntity() != null
                && MeaRules.silverfishSplits(e.getAmount(), fish.getHealth())) {
            e.setCanceled(true);
            split(fish);
        } else if (victim instanceof Creeper creeper && e.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            e.setCanceled(true);
            creeper.ignite();
        } else if (victim instanceof Ghast && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !e.getSource().is(DamageTypes.FIREBALL) && !e.getSource().is(DamageTypes.UNATTRIBUTED_FIREBALL)
                && !e.getSource().is(DamageTypes.MAGIC) && !e.getSource().is(DamageTypes.INDIRECT_MAGIC)) {
            e.setCanceled(true);
        }
    }

    static void split(Silverfish fish) {
        float hp = MeaRules.silverfishHalfHealth(fish.getHealth());
        double vx = fish.getDeltaMovement().z * (0.25 + fish.getRandom().nextDouble() * 0.5);
        double vz = -fish.getDeltaMovement().x * (0.25 + fish.getRandom().nextDouble() * 0.5);
        for (int i = 0; i < 2; i++) {
            Silverfish child = EntityType.SILVERFISH.create(fish.level());
            if (child == null) {
                continue;
            }
            child.moveTo(fish.getX(), fish.getY(), fish.getZ(), fish.getYRot(), fish.getXRot());
            child.setHealth(hp);
            child.setDeltaMovement(i == 0 ? vx : -vx, 0, i == 0 ? vz : -vz);
            fish.level().addFreshEntity(child);
        }
        fish.discard();
    }

    /** Arrows and thrown items fly through ghasts. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent e) {
        if (MeaState.enabled() && !e.getEntity().level().isClientSide
                && (e.getEntity() instanceof AbstractArrow || e.getEntity() instanceof ThrowableProjectile)
                && e.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof Ghast) {
            e.setCanceled(true);
        }
    }

    /** Shears set a creeper off 1 time in 8 (1 in 2 when charged). With Nightmare Mode on, its always-explode rule runs instead. */
    @SubscribeEvent
    public static void onShearCreeper(PlayerInteractEvent.EntityInteract e) {
        if (MeaState.enabled() && !NightmareState.enabled() && e.getTarget() instanceof Creeper creeper && !e.getLevel().isClientSide
                && e.getItemStack().getItem() instanceof ShearsItem
                && creeper.getRandom().nextInt(MeaRules.shearsOdds(creeper.isPowered())) == 0) {
            boolean grief = creeper.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
            creeper.level().explode(creeper, creeper.getX(), creeper.getEyeY(), creeper.getZ(), MeaRules.shearsBlast(creeper.isPowered()),
                    grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
            creeper.discard();
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity mob = e.getEntity();
        if (mob.level().isClientSide || !MeaState.enabled() || (mob.tickCount + mob.getId()) % 10 != 0) {
            return;
        }
        tickMob(mob);
    }

    static void tickMob(LivingEntity mob) {
        if (mob instanceof ZombifiedPiglin piglin) {
            double radius = MeaRules.pigmanAngerRadius(MeaState.level());
            Player near = piglin.level().getNearestPlayer(piglin.getX(), piglin.getY(), piglin.getZ(), radius,
                    p -> p instanceof Player pl && !pl.isSpectator() && !pl.getAbilities().instabuild);
            if (near != null) {
                angerAt(piglin, near, radius);
            }
        } else if (mob instanceof MagmaCube cube && cube.isInLava()) {
            cube.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 10, 2, true, false));
        }
    }

    /** Makes the piglin hostile to the player when the player is within the radius. */
    static boolean angerAt(ZombifiedPiglin piglin, Player player, double radius) {
        if (piglin.distanceToSqr(player) > radius * radius) {
            return false;
        }
        piglin.setPersistentAngerTarget(player.getUUID());
        piglin.startPersistentAngerTimer();
        piglin.setTarget(player);
        return true;
    }

    /** A smallest magma cube melts into a puddle of lava where it dies. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (MeaState.enabled() && e.getEntity() instanceof MagmaCube cube && cube.getSize() == 1 && !cube.level().isClientSide) {
            BlockPos pos = cube.blockPosition();
            if (cube.level().getBlockState(pos).isAir()) {
                cube.level().setBlock(pos, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3), 3);
            }
        }
    }
}
