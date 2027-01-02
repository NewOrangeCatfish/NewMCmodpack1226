package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MonsterTrickRules;
import io.github.neworangecatfish.btcf.mob.NightmareCreeper;
import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import java.util.EnumSet;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Smaller monster rules of Nightmare Mode (read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): monsters that drift
 * towards players, melee monsters that jump at a player above them, spiders that hunt in the light, spider eyes, pigman
 * swords, exploding blaze shots and loot that fire cannot destroy.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareMonsterTricks {
    private NightmareMonsterTricks() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !NightmareState.enabled()) {
            return;
        }
        if (e.getEntity() instanceof ItemEntity item) {
            if (survivesFire(item.getItem())) {
                item.setInvulnerable(true);
            }
            return;
        }
        if (e.getEntity() instanceof Monster monster) {
            monster.goalSelector.addGoal(5, new DriftGoal(monster));
        }
        if (e.getEntity() instanceof Spider spider) {
            spider.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(spider, Player.class, 10, true, false,
                    target -> huntsInLight(spider, target)));
        }
        if (e.getEntity() instanceof ZombifiedPiglin piglin && !e.loadedFromDisk()) {
            piglin.setDropChance(EquipmentSlot.MAINHAND,
                    NightmareMobs.isEclipsed(piglin) ? 1.0F : MonsterTrickRules.PIGMAN_SWORD_DROP);
        }
    }

    /** A spider goes for a player in broad daylight during an eclipse, or when the player is right next to it. */
    public static boolean huntsInLight(Spider spider, LivingEntity target) {
        return EclipseBeasts.eclipsed(spider)
                || spider.distanceToSqr(target) <= MonsterTrickRules.SPIDER_SENSE * MonsterTrickRules.SPIDER_SENSE;
    }

    /** The loot Nightmare Mode does not let burn or be blown up. */
    public static boolean survivesFire(ItemStack s) {
        return s.is(NightmareItems.BLOOD_ORB.get()) || s.is(Items.NETHER_STAR) || s.is(NightmareItems.BLOOD_STAR.get())
                || s.is(Items.BLAZE_ROD) || s.is(Items.BLAZE_POWDER) || s.is(Items.OBSIDIAN)
                || s.is(NightmareItems.OBSIDIAN_SHARD.get())
                || s.is(io.github.neworangecatfish.btcf.registry.BtcfItems.get("arcane_scroll"));
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Monster mob) || mob.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        if (mob.tickCount % 32 == 0 && (mob instanceof Zombie || mob instanceof AbstractSkeleton)) {
            jumpAt(mob);
        }
        if (mob.tickCount % 64 == 0 && mob instanceof Zombie zombie) {
            turnToPlayer(zombie);
        }
    }

    /** A zombie or skeleton in melee range of a target above its eyes jumps at it. */
    public static boolean jumpAt(Monster mob) {
        LivingEntity t = mob.getTarget();
        if (t == null || !mob.onGround() || mob.getMainHandItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) {
            return false;
        }
        double reachSq = mob.getBbWidth() * 2.0F * mob.getBbWidth() * 2.0F + t.getBbWidth();
        double dx = t.getX() - mob.getX();
        double dz = t.getZ() - mob.getZ();
        if (!MonsterTrickRules.jumps(t.getY() - mob.getY(), mob.getEyeHeight(), mob.getBbHeight(), reachSq, dx * dx + dz * dz)) {
            return false;
        }
        mob.getJumpControl().jump();
        return true;
    }

    /** A zombie busy with something else goes back to a player within 20 blocks. */
    public static boolean turnToPlayer(Zombie zombie) {
        if (zombie.getTarget() == null || zombie.getTarget() instanceof Player) {
            return false;
        }
        Player p = zombie.level().getNearestPlayer(zombie.getX(), zombie.getY(), zombie.getZ(),
                MonsterTrickRules.ZOMBIE_RETARGET_RANGE,
                found -> found instanceof Player q && !q.isCreative() && !q.isSpectator());
        if (p == null) {
            return false;
        }
        zombie.setTarget(p);
        return true;
    }

    /**
     * Fermented spider eyes from any spider that holds a web, or by chance, and more spider eyes. Runs after the normal drop
     * rules.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSpiderDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof Spider spider) || spider.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        var random = spider.getRandom();
        if (SpiderWebGoal.hasWeb(spider)
                || MonsterTrickRules.fermentedEye(NightmareState.stage().progress(), random.nextInt(10))) {
            add(e, new ItemStack(Items.FERMENTED_SPIDER_EYE));
        }
        if (spider instanceof net.minecraft.world.entity.monster.CaveSpider) {
            return;
        }
        boolean hasEye = e.getDrops().stream().anyMatch(d -> d.getItem().is(Items.SPIDER_EYE));
        boolean jungle = spider instanceof io.github.neworangecatfish.btcf.mob.JungleSpider;
        double chance = jungle ? MonsterTrickRules.spiderEyeChance(e.getLootingLevel())
                : MonsterTrickRules.spiderEyeTopUp(e.getLootingLevel());
        if (!hasEye && random.nextDouble() < chance) {
            add(e, new ItemStack(Items.SPIDER_EYE));
        }
    }

    private static void add(LivingDropsEvent e, ItemStack stack) {
        LivingEntity mob = e.getEntity();
        ItemEntity drop = new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack);
        drop.setDefaultPickUpDelay();
        e.getDrops().add(drop);
    }

    /** A blaze's small fireball passes through magma cubes and spiders, and blows up where it lands in the Nether. */
    @SubscribeEvent
    public static void onFireball(ProjectileImpactEvent e) {
        if (e.getProjectile().level().isClientSide || !NightmareState.enabled()
                || !(e.getProjectile() instanceof SmallFireball ball)) {
            return;
        }
        if (e.getRayTraceResult() instanceof EntityHitResult hit
                && (hit.getEntity() instanceof MagmaCube || hit.getEntity() instanceof Spider)) {
            e.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return;
        }
        if (ball.level().dimension() == Level.NETHER && ball.getOwner() instanceof Blaze blaze) {
            Vec3 at = e.getRayTraceResult().getLocation();
            ball.level().explode(blaze, at.x, at.y, at.z, MonsterTrickRules.BLAZE_BLAST, true, Level.ExplosionInteraction.MOB);
        }
    }

    /** Whether this monster is one of the creeper variants, which give more experience. */
    public static boolean creeperVariant(Mob mob) {
        return mob instanceof NightmareCreeper;
    }

    /**
     * Nightmare Mode's drifting: now and then an idle monster walks a few blocks towards the nearest player, more often on a
     * Blood Moon or eclipse and as the world goes on. It finds the player again only while that player is at y 40 or higher.
     */
    public static final class DriftGoal extends Goal {
        private final PathfinderMob mob;
        private Player prey;
        private Vec3 step;

        public DriftGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!NightmareState.enabled() || mob.getTarget() != null || !mob.getNavigation().isDone()
                    || mob.getRandom().nextInt(MonsterTrickRules.DRIFT_CHECKS) != 0) {
                return false;
            }
            int odds = MonsterTrickRules.driftOdds(NightmareState.stage().progress(), NightmareState.bloodMoon(),
                    NightmareState.eclipse(), NightmareState.hell());
            return mob.getRandom().nextInt(odds) == 0 && pickStep();
        }

        /** Finds the next step towards the player; false when there is none. */
        public boolean pickStep() {
            Player near = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), MonsterTrickRules.DRIFT_RANGE,
                    found -> found instanceof Player q && !q.isCreative() && !q.isSpectator());
            if (near != null && near.getY() >= MonsterTrickRules.DRIFT_MIN_Y) {
                prey = near;
            }
            if (prey == null || !prey.isAlive() || prey.level() != mob.level()) {
                return false;
            }
            step = DefaultRandomPos.getPosTowards(mob, 10, 7, prey.position(), Math.PI / 2);
            return step != null;
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(step.x, step.y, step.z, 1.0);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() == null && !mob.getNavigation().isDone();
        }
    }
}
