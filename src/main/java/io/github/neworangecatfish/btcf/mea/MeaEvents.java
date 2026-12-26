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
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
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

    /** M.E.A. skeletons drop fewer bones: the roll runs from 0 to 1 plus the Looting level (SkeletonEntityMixin.dropLessBones). */
    @SubscribeEvent
    public static void fewerBones(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        if (!MeaState.enabled() || !(e.getEntity() instanceof Skeleton sk) || sk.level().isClientSide) {
            return;
        }
        int bones = sk.getRandom().nextInt(MeaRules.boneBound(e.getLootingLevel()));
        e.getDrops().removeIf(d -> d.getItem().is(Items.BONE));
        if (bones > 0) {
            e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(sk.level(), sk.getX(), sk.getY(), sk.getZ(), new ItemStack(Items.BONE, bones)));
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
        if (!e.loadedFromDisk() && io.github.neworangecatfish.btcf.nightmare.NightmareState.undergroundWitherEnabled
                && e.getLevel() instanceof net.minecraft.server.level.ServerLevel sl
                && swapDeepSkeleton(e.getEntity(), sl, sl.random.nextInt(4))) {
            e.setCanceled(true);
            return;
        }
        if (e.getEntity() instanceof net.minecraft.world.entity.Mob m) {
            MeaMobs.behaviours(m);
        }
        if (e.getEntity() instanceof LivingEntity mob && !e.loadedFromDisk()) {
            MeaMobs.apply(mob, MeaState.level());
        }
    }

    /** After the first Nether portal a new overworld skeleton below Y 32 is replaced by a wither skeleton when the roll (0 to 3) is 0. */
    public static boolean swapDeepSkeleton(net.minecraft.world.entity.Entity entity, net.minecraft.server.level.ServerLevel level, int roll4) {
        if (entity.getPersistentData().getBoolean(NO_SWAP) || entity.getType() != net.minecraft.world.entity.EntityType.SKELETON || level.dimension() != net.minecraft.world.level.Level.OVERWORLD
                || !MeaRules.lowSkeletonIsWither(MeaState.level(), entity.getY(), roll4)) {
            return false;
        }
        io.github.neworangecatfish.btcf.nightmare.NightmareMobs.replaceWithWitherSkeleton((Skeleton) entity, level);
        return true;
    }

    /** Marks a skeleton that must stay what it is (a sun-killed zombie gets up as a plain skeleton). */
    private static final String NO_SWAP = "btcf_mea_no_swap";

    /**
     * A plain zombie that burns to death gets up as a skeleton with half its health, with what the zombie held and wore
     * (ZombieEntityMixin.onKilledBySun). With Nightmare Mode on, its own sun rule runs instead.
     */
    @SubscribeEvent
    public static void onZombieBurnsUp(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        if (MeaState.enabled() && !io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                && e.getEntity() instanceof net.minecraft.world.entity.monster.Zombie zombie
                && zombie.getType() == net.minecraft.world.entity.EntityType.ZOMBIE
                && zombie.level() instanceof net.minecraft.server.level.ServerLevel sl
                && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE) && zombie.getHealth() <= e.getAmount()) {
            e.setCanceled(true);
            burnToSkeleton(zombie, sl);
        }
    }

    public static Skeleton burnToSkeleton(net.minecraft.world.entity.monster.Zombie zombie, net.minecraft.server.level.ServerLevel level) {
        Skeleton skeleton = net.minecraft.world.entity.EntityType.SKELETON.create(level);
        if (skeleton == null) {
            return null;
        }
        skeleton.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getYRot(), zombie.getXRot());
        skeleton.getPersistentData().putBoolean(NO_SWAP, true);
        level.addFreshEntity(skeleton);
        // set after the join handler, which would otherwise hand it a weapon of its own
        // everything the zombie wore or picked up goes along, with its chance to drop
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            skeleton.setItemSlot(slot, zombie.getItemBySlot(slot).copy());
            skeleton.setDropChance(slot, io.github.neworangecatfish.btcf.nightmare.SkeletonVariants.dropChance(zombie, slot));
        }
        if (zombie.hasCustomName()) {
            skeleton.setCustomName(zombie.getCustomName());
            skeleton.setCustomNameVisible(zombie.isCustomNameVisible());
        }
        if (zombie.isPersistenceRequired()) {
            skeleton.setPersistenceRequired();
        }
        skeleton.setHealth((float) Math.ceil(skeleton.getMaxHealth() / 2.0F));
        zombie.discard();
        return skeleton;
    }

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

    /** Each shot costs the skeleton's bow one use. The worn out bow is thrown away by {@link #dropWornBow}, never here. */
    static void wearBow(Skeleton sk) {
        ItemStack bow = sk.getItemBySlot(EquipmentSlot.MAINHAND);
        if (bow.is(Items.BOW)) {
            bow.setDamageValue(bow.getDamageValue() + 1);
        }
    }

    /**
     * A worn out bow leaves the skeleton empty handed, at the start of its next tick. Changing a skeleton's hand item rebuilds
     * its attack goals, and this runs before the goals do. {@link #wearBow} is called while the bow goal is shooting; changing
     * the item there crashed the server with a ConcurrentModificationException ("Ticking entity") whenever a bow broke.
     */
    @SubscribeEvent
    public static void dropWornBow(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Skeleton sk && !sk.level().isClientSide) {
            ItemStack bow = sk.getItemBySlot(EquipmentSlot.MAINHAND);
            if (bow.is(Items.BOW) && bow.getDamageValue() >= bow.getMaxDamage()) {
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
        if (victim instanceof Silverfish fish && e.getSource().getEntity() != null && !fish.isInvulnerableTo(e.getSource())
                && MeaRules.silverfishSplits(e.getAmount(), fish.getHealth())) {
            e.setCanceled(true);
            split(fish, fish.getHealth() - e.getAmount());
        } else if (victim instanceof Creeper creeper && e.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            e.setCanceled(true);
            creeper.ignite();
        } else if (victim instanceof Ghast && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !e.getSource().is(DamageTypes.FIREBALL) && !e.getSource().is(DamageTypes.UNATTRIBUTED_FIREBALL)
                && !e.getSource().is(DamageTypes.MAGIC) && !e.getSource().is(DamageTypes.INDIRECT_MAGIC)) {
            e.setCanceled(true);
        }
    }

    static void split(Silverfish fish, float healthLeft) {
        if (fish.isRemoved()) {
            return; // already split by another hit of the same sweep or blast
        }
        float hp = MeaRules.silverfishHalfHealth(healthLeft);
        double vx = fish.getDeltaMovement().z * (0.25 + fish.getRandom().nextDouble() * 0.5);
        double vz = -fish.getDeltaMovement().x * (0.25 + fish.getRandom().nextDouble() * 0.5);
        for (int i = 0; i < 2; i++) {
            Silverfish child = EntityType.SILVERFISH.create(fish.level());
            if (child == null) {
                continue;
            }
            child.moveTo(fish.getX(), fish.getY(), fish.getZ(), fish.getYRot(), fish.getXRot());
            child.setDeltaMovement(i == 0 ? vx : -vx, 0, i == 0 ? vz : -vz);
            fish.level().addFreshEntity(child);
            // after the join handlers, which give a new silverfish full health
            child.setHealth(hp);
        }
        fish.discard();
    }

    /** Blaze fireballs explode after the first Wither. */
    @SubscribeEvent
    public static void onBlazeFireball(ProjectileImpactEvent e) {
        if (MeaState.enabled() && !e.getEntity().level().isClientSide && e.getEntity() instanceof net.minecraft.world.entity.projectile.SmallFireball ball
                && ball.getOwner() instanceof net.minecraft.world.entity.monster.Blaze && MeaRules.blazeFireballExplodes(MeaState.level())
                && !ball.isRemoved()) {
            boolean grief = ball.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
            ball.level().explode(null, ball.getX(), ball.getY(), ball.getZ(), 1.0F, true,
                    grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        }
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
        if (mob instanceof net.minecraft.world.entity.monster.Slime slime && !(mob instanceof MagmaCube)) {
            MeaSlimes.tick(slime);
        }
        if (mob instanceof net.minecraft.world.entity.animal.Animal animal) {
            MeaAnimals.pushCheck(animal);
            return;
        }
        if (mob instanceof net.minecraft.world.entity.monster.EnderMan em && em.getTarget() != null) {
            endermanMoveTarget(em);
        } else if (mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss wither) {
            witherSummon(wither);
        } else if (mob instanceof ZombifiedPiglin piglin) {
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

    static final String TP_COUNT = "btcf_mea_tp";
    static final String SUMMON_COUNT = "btcf_mea_summon";

    /** An enderman that cannot reach its target moves the target (random spot within 4 blocks sideways and 8 up or down) after 120 ticks. Called every 10 ticks. */
    static void endermanMoveTarget(net.minecraft.world.entity.monster.EnderMan em) {
        LivingEntity target = em.getTarget();
        var data = em.getPersistentData();
        int count = data.getInt(TP_COUNT) + 10;
        int state = MeaRules.endermanCount(em.distanceToSqr(target), count);
        if (state == 1) {
            data.putInt(TP_COUNT, 0);
        } else if (state == 2) {
            boolean moved = false;
            for (int i = 0; i < 16 && !moved; i++) {
                double x = target.getX() + (em.getRandom().nextDouble() - 0.5) * 8.0;
                double y = target.getY() + em.getRandom().nextInt(16) - 8;
                double z = target.getZ() + (em.getRandom().nextDouble() - 0.5) * 8.0;
                moved = target.randomTeleport(x, y, z, true);
            }
            data.putInt(TP_COUNT, 0);
        } else {
            data.putInt(TP_COUNT, count);
        }
    }

    /** Above half health a Wither with a target calls up to 3 wither skeletons around it every 160 to 239 ticks. Called every 10 ticks. */
    static void witherSummon(net.minecraft.world.entity.boss.wither.WitherBoss wither) {
        if (!MeaRules.witherMaySummon(wither.getHealth(), wither.getMaxHealth(), wither.getTarget() != null, wither.getInvulnerableTicks())) {
            return;
        }
        var data = wither.getPersistentData();
        int left = (data.contains(SUMMON_COUNT) ? data.getInt(SUMMON_COUNT) : MeaRules.witherSummonDelay(wither.getRandom().nextInt(80))) - 10;
        if (left > 0) {
            data.putInt(SUMMON_COUNT, left);
            return;
        }
        data.putInt(SUMMON_COUNT, MeaRules.witherSummonDelay(wither.getRandom().nextInt(80)));
        for (int i = 0; i < MeaRules.WITHER_SUMMON_COUNT; i++) {
            summonSkeletonNear(wither);
        }
    }

    static boolean summonSkeletonNear(net.minecraft.world.entity.Mob wither) {
        var level = wither.level();
        for (int tries = 0; tries < 8; tries++) {
            double x = Math.floor(wither.getX()) + wither.getRandom().nextInt(9) - 4 + 0.5;
            double z = Math.floor(wither.getZ()) + wither.getRandom().nextInt(9) - 4 + 0.5;
            for (int dy = 0; dy < 32; dy++) {
                double y = Math.floor(wither.getY()) - dy;
                var skeleton = EntityType.WITHER_SKELETON.create(level);
                if (skeleton == null) {
                    return false;
                }
                skeleton.moveTo(x, y, z, wither.getRandom().nextFloat() * 360.0F, 0.0F);
                if (level.noCollision(skeleton) && !level.isEmptyBlock(BlockPos.containing(x, y - 1, z))) {
                    skeleton.setTarget(wither.getTarget());
                    arm(skeleton);
                    level.addFreshEntity(skeleton);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * A summoned wither skeleton comes armed: a stone sword, or one time in three a soulforged steel sword
     * (WitherSummonMinionBehavior, MIT). The steel one is never dropped, so the fight is not a new source of steel.
     */
    private static void arm(net.minecraft.world.entity.monster.WitherSkeleton skeleton) {
        boolean steel = skeleton.getRandom().nextInt(MeaRules.WITHER_SUMMON_STEEL_ODDS) == 0;
        var sword = steel ? ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "steel_sword")) : Items.STONE_SWORD;
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(sword));
        if (steel) {
            skeleton.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
        var damage = skeleton.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(4.0); // what a naturally spawned wither skeleton has
        }
        skeleton.reassessWeaponGoal();
    }

    /** Breaking a spawner curses the players close by. */
    @SubscribeEvent
    public static void onSpawnerBroken(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (MeaState.enabled() && e.getState().is(Blocks.SPAWNER) && e.getLevel() instanceof net.minecraft.world.level.Level level && !level.isClientSide) {
            curse(level, e.getPos());
        }
    }

    public static int curse(Level level, BlockPos pos) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        var box = new net.minecraft.world.phys.AABB(cx - MeaRules.SPAWNER_CURSE_HORIZONTAL, cy - MeaRules.SPAWNER_CURSE_DOWN, cz - MeaRules.SPAWNER_CURSE_HORIZONTAL,
                cx + MeaRules.SPAWNER_CURSE_HORIZONTAL, cy + MeaRules.SPAWNER_CURSE_UP, cz + MeaRules.SPAWNER_CURSE_HORIZONTAL);
        int hit = 0;
        for (Player p : level.getEntitiesOfClass(Player.class, box)) {
            curseOne(p);
            hit++;
        }
        return hit;
    }

    static void curseOne(Player p) {
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.GHAST_SCREAM, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.5F);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, MeaRules.SPAWNER_BLINDNESS_TICKS, 0, true, true));
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, MeaRules.SPAWNER_WITHER_TICKS, MeaRules.SPAWNER_WITHER_AMPLIFIER));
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
