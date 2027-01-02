package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mobs Enhancement Addon goals (M.E.A. 0.3.1 by Pot_Tx, MIT; new code): flee from blasts, flee from an enemy when weak, break torches. */
public final class MeaGoals {
    private MeaGoals() {}

    /** Runs away from primed TNT and creepers that are swelling. */
    public static final class FleeFromExplosion extends Goal {
        private final PathfinderMob mob;
        private final double speed;
        private final double distance;
        private Entity threat;
        private Path path;

        public FleeFromExplosion(PathfinderMob mob, double speed, double distance) {
            this.mob = mob;
            this.speed = speed;
            this.distance = distance;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            threat = nearestThreat(mob, distance);
            if (threat == null) {
                return false;
            }
            Vec3 away = DefaultRandomPos.getPosAway(mob, 6, 4, threat.position());
            if (away == null || threat.distanceToSqr(away.x, away.y, away.z) <= threat.distanceToSqr(mob)) {
                return false;
            }
            path = mob.getNavigation().createPath(away.x, away.y, away.z, 0);
            return path != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(path, speed);
        }

        @Override
        public void stop() {
            threat = null;
        }
    }

    /** The nearest TNT or swelling creeper the mob can see, or null. */
    public static Entity nearestThreat(PathfinderMob mob, double distance) {
        List<Entity> close = mob.level().getEntitiesOfClass(Entity.class, mob.getBoundingBox().inflate(distance * MeaRules.TNT_FEAR_FACTOR),
                e -> (e instanceof PrimedTnt && e.distanceToSqr(mob) <= square(distance * MeaRules.TNT_FEAR_FACTOR))
                        || (e instanceof io.github.neworangecatfish.btcf.automation.MiningChargeEntity && e.distanceToSqr(mob) <= square(distance))
                        || (e instanceof Creeper c && (c.isIgnited() || c.getSwelling(1.0F) > 0.0F) && e.distanceToSqr(mob) <= square(distance)));
        Entity best = null;
        for (Entity e : close) {
            if (mob.getSensing().hasLineOfSight(e) && (best == null || e.distanceToSqr(mob) < best.distanceToSqr(mob))) {
                best = e;
            }
        }
        return best;
    }

    private static double square(double d) {
        return d * d;
    }

    /** A weak mob runs from the player that is close. */
    public static final class FleeFromWeakness extends Goal {
        private final PathfinderMob mob;
        private final double speed;
        private final double distance;
        private final int maxHealth;
        private Player enemy;
        private Path path;

        public FleeFromWeakness(PathfinderMob mob, double speed, double distance, int maxHealth) {
            this.mob = mob;
            this.speed = speed;
            this.distance = distance;
            this.maxHealth = maxHealth;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.getHealth() > maxHealth) {
                return false;
            }
            enemy = mob.level().getNearestPlayer(mob, distance);
            if (enemy == null || enemy.isCreative() || enemy.isSpectator()) {
                return false;
            }
            Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, enemy.position());
            if (away == null || enemy.distanceToSqr(away.x, away.y, away.z) <= enemy.distanceToSqr(mob)) {
                return false;
            }
            path = mob.getNavigation().createPath(away.x, away.y, away.z, 0);
            return path != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(path, speed);
        }

        @Override
        public void stop() {
            enemy = null;
        }
    }

    /** A skeleton or witch with a target too close backs away so it can keep shooting. */
    public static final class KeepDistance extends Goal {
        private final PathfinderMob mob;
        private final double speed;
        private final double range;
        private final int minHealth;
        private int seen;
        private Path path;

        public KeepDistance(PathfinderMob mob, double speed, double range, int minHealth) {
            this.mob = mob;
            this.speed = speed;
            this.range = range;
            this.minHealth = minHealth;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            var target = mob.getTarget();
            if (target == null) {
                seen = 0;
                return false;
            }
            // asked every other tick: each call stands for 2 ticks of sight
            seen = mob.getSensing().hasLineOfSight(target) ? seen + 2 : 0;
            boolean threat = target instanceof Player || (target instanceof net.minecraft.world.entity.Mob other && other.getTarget() == mob);
            if (!MeaRules.shouldKeepDistance(mob.getHealth(), minHealth, threat, mob.distanceToSqr(target), range, seen)) {
                return false;
            }
            Vec3 away = DefaultRandomPos.getPosAway(mob, 16, 7, target.position());
            if (away == null || target.distanceToSqr(away.x, away.y, away.z) <= target.distanceToSqr(mob)) {
                return false;
            }
            path = mob.getNavigation().createPath(away.x, away.y, away.z, 0);
            return path != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(path, speed);
        }
    }

    /** A Wither below half health dashes at its target: aim, then a fast flight that smashes blocks and hits what it touches. */
    public static final class WitherDash extends Goal {
        private final net.minecraft.world.entity.boss.wither.WitherBoss wither;
        private net.minecraft.world.entity.LivingEntity target;
        private int cooldown;
        private int process;
        private Vec3 direction = Vec3.ZERO;

        public WitherDash(net.minecraft.world.entity.boss.wither.WitherBoss wither) {
            this.wither = wither;
            // canUse is asked every other tick, so the delay counts half as many calls
            this.cooldown = reducedTickDelay(MeaRules.dashDelay(wither.getY(), wither.getRandom().nextInt(40)));
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            var t = wither.getTarget();
            if (!MeaRules.witherMayDash(wither.getHealth(), wither.getMaxHealth(), t != null, wither.getInvulnerableTicks())) {
                return false;
            }
            if (--cooldown > 0) {
                return false;
            }
            target = t;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return process > 0 && wither.isAlive();
        }

        @Override
        public void start() {
            process = MeaRules.DASH_TICKS;
        }

        @Override
        public void stop() {
            cooldown = reducedTickDelay(MeaRules.dashDelay(wither.getY(), wither.getRandom().nextInt(40)));
            target = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            process--;
            wither.getNavigation().stop();
            if (target == null || !target.isAlive()) {
                process = 0;
                return;
            }
            if (process > MeaRules.DASH_FLIGHT_START) {
                wither.getLookControl().setLookAt(target, 30.0F, 30.0F);
            } else if (process == MeaRules.DASH_FLIGHT_START) {
                wither.level().playSound(null, wither.blockPosition(), net.minecraft.sounds.SoundEvents.WITHER_AMBIENT,
                        net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 2.0F);
                Vec3 to = new Vec3(target.getX() - wither.getX(), target.getY(0.5) - wither.getY(0.5), target.getZ() - wither.getZ());
                direction = to.lengthSqr() < 1.0E-6 ? Vec3.ZERO : to.normalize();
            } else {
                wither.setDeltaMovement(direction.scale(MeaRules.DASH_SPEED));
                smash();
            }
        }

        private void smash() {
            var level = wither.level();
            if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                BlockPos base = wither.blockPosition();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dy = 0; dy <= 3; dy++) {
                            BlockPos pos = base.offset(dx, dy, dz);
                            BlockState state = level.getBlockState(pos);
                            if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F && !isSoulforgedSteel(state)) {
                                level.destroyBlock(pos, true, wither);
                            }
                        }
                    }
                }
            }
            for (Entity e : level.getEntities(wither, wither.getBoundingBox().inflate(4.0))) {
                double reach = wither.getBbWidth() + e.getBbWidth();
                if (wither.distanceToSqr(e) <= reach * reach) {
                    wither.doHurtTarget(e);
                }
            }
        }

        private static boolean isSoulforgedSteel(BlockState state) {
            var key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            return key != null && key.getPath().contains("soulforged_steel");
        }
    }

    /** Which blocks have "torch" in their name, asked once per block: the torch search looks at thousands of positions. */
    private static final Map<Block, Boolean> TORCH_BY_NAME = new ConcurrentHashMap<>();

    public static boolean isTorch(BlockState state) {
        // most of a search is plain air, which needs no look up at all
        if (state.is(Blocks.AIR) || state.is(Blocks.CAVE_AIR)) return false;
        return TORCH_BY_NAME.computeIfAbsent(state.getBlock(), block -> {
            var key = ForgeRegistries.BLOCKS.getKey(block);
            return key != null && key.getPath().contains("torch");
        });
    }

    /** With no target and mob griefing on, walks to the nearest torch and breaks it. */
    public static final class BreakTorch extends Goal {
        private final PathfinderMob mob;
        private BlockPos torch;
        private int cooldown;

        public BreakTorch(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getTarget() != null || !mob.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                    || (cooldown > 0 && cooldown-- > 0)) {
                return false;
            }
            cooldown = reducedTickDelay(MeaRules.TORCH_SCAN_INTERVAL);
            if (mob.getRandom().nextInt(4) != 0) {
                return false;
            }
            torch = findTorch();
            return torch != null;
        }

        private BlockPos findTorch() {
            BlockPos origin = mob.blockPosition();
            int r = MeaRules.TORCH_SCAN_RADIUS;
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-r, -r / 2, -r), origin.offset(r, r / 2, r))) {
                if (isTorch(mob.level().getBlockState(p))) {
                    double d = p.distSqr(origin);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p.immutable();
                    }
                }
            }
            return best;
        }

        @Override
        public boolean canContinueToUse() {
            return torch != null && mob.getTarget() == null && isTorch(mob.level().getBlockState(torch));
        }

        @Override
        public void tick() {
            mob.getLookControl().setLookAt(torch.getX() + 0.5, torch.getY() + 0.5, torch.getZ() + 0.5);
            mob.getNavigation().moveTo(torch.getX() + 0.5, torch.getY(), torch.getZ() + 0.5, 1.2);
            if (mob.distanceToSqr(torch.getX() + 0.5, torch.getY() - 0.5, torch.getZ() + 0.5) < 6.25) {
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                mob.level().destroyBlock(torch, true, mob);
                torch = null;
            }
        }

        @Override
        public void stop() {
            torch = null;
            mob.getNavigation().stop();
        }
    }

    /** The block the zombie may break: head height first, then feet, in its own cell or one of the three ahead of it. */
    public static BlockPos findBreakable(net.minecraft.world.entity.Mob mob) {
        float yaw = net.minecraft.util.Mth.wrapDegrees(mob.getYHeadRot());
        BlockPos feet = mob.blockPosition();
        net.minecraft.core.Direction facing = net.minecraft.core.Direction.fromYRot(yaw);
        net.minecraft.core.Direction side = facing.getClockWise();
        BlockPos[] cells = {feet, feet.relative(facing), feet.relative(facing).relative(side), feet.relative(facing).relative(side.getOpposite())};
        net.minecraft.world.item.ItemStack tool = mob.getMainHandItem();
        for (int dy : new int[] {1, 0}) {
            for (BlockPos cell : cells) {
                BlockPos pos = cell.above(dy);
                BlockState state = mob.level().getBlockState(pos);
                if (state.isAir() || mob.level().getBlockEntity(pos) != null || !reaches(mob, pos, yaw)) {
                    continue;
                }
                float hardness = state.getDestroySpeed(mob.level(), pos);
                boolean right = !tool.isEmpty() && tool.isCorrectToolForDrops(state);
                if (hardness >= 0.0F && (right || MeaRules.softEnough(hardness))) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean reaches(net.minecraft.world.entity.Mob mob, BlockPos pos, float yaw) {
        double dx = pos.getX() + 0.5 - mob.getX();
        double dz = pos.getZ() + 0.5 - mob.getZ();
        double toCell = Math.atan2(-dx, dz) * (180.0 / Math.PI);
        return dx * dx + dz * dz <= MeaRules.BREAK_RANGE_SQ
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(toCell - yaw)) <= MeaRules.BREAK_HALF_ANGLE;
    }

    public static final class BreakBlock extends Goal {
        private final net.minecraft.world.entity.Mob mob;
        private BlockPos pos;
        private int time;
        private int total;
        private int progress = -1;
        private int cooldown;
        private boolean done;

        public BreakBlock(net.minecraft.world.entity.Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getTarget() == null || !mob.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || (cooldown > 0 && cooldown-- > 0)) {
                return false;
            }
            Path path = mob.getNavigation().getPath();
            if (path != null && path.canReach()) {
                return false;
            }
            if (!mob.onGround() || mob.getDeltaMovement().horizontalDistanceSqr() >= 0.0625) {
                return false;
            }
            BlockPos found = findBreakable(mob);
            if (found == null) {
                return false;
            }
            pos = found;
            BlockState state = mob.level().getBlockState(pos);
            net.minecraft.world.item.ItemStack tool = mob.getMainHandItem();
            total = MeaRules.breakTicks(state.getDestroySpeed(mob.level(), pos), !tool.isEmpty() && tool.isCorrectToolForDrops(state));
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            // knocked back or walked off: it cannot go on from a distance
            double dx = pos.getX() + 0.5 - mob.getX();
            double dz = pos.getZ() + 0.5 - mob.getZ();
            return !done && mob.getTarget() != null && !mob.level().getBlockState(pos).isAir() && dx * dx + dz * dz <= MeaRules.BREAK_RANGE_SQ;
        }

        @Override
        public void start() {
            time = 0;
            progress = -1;
            done = false;
        }

        /** The break time is in ticks, like the add-on's: without this it would count every other tick and take twice as long. */
        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            time++;
            int step = (int) (time / (float) total * 10.0F);
            if (step != progress) {
                progress = step;
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                mob.level().destroyBlockProgress(mob.getId(), pos, step);
            }
            if (time >= total) {
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                mob.level().destroyBlock(pos, true, mob);
                done = true;
            }
        }

        @Override
        public void stop() {
            cooldown = reducedTickDelay(MeaRules.BREAK_COOLDOWN);
            if (pos != null) {
                mob.level().destroyBlockProgress(mob.getId(), pos, -1);
            }
        }
    }
}
