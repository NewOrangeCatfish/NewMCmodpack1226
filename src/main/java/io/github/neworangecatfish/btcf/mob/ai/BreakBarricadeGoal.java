package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.MobRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Zombies and dire wolves break soft barricade blocks (tag btcf:zombie_barricades) that block their path, as BTW's
 * ZombieBreakBarricadeBehavior does: stuck against the block, the next path node (or the block towards the target when the path
 * is idle, only when the difficulty parameter CanZombiesBreakBlocks is on, default off) is a barricade within 1.5 blocks, then 240 ticks of work with a crack shown from 0 to 10, a hit sound about once a
 * second, and the block breaks and drops. Moving more than 2 blocks away stops the work.
 */
public class BreakBarricadeGoal extends Goal {
    public static final TagKey<Block> BARRICADES = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "zombie_barricades"));
    public static final int BREAK_TICKS = 240;

    private final Mob mob;
    private BlockPos pos;
    private int progress;
    private int lastStage = -1;

    public BreakBarricadeGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean isBarricade(BlockState state) {
        return state.is(BARRICADES);
    }

    @Override
    public boolean canUse() {
        if (!mob.horizontalCollision && !(MobRules.zombiesBreakBlocks() && mob.getTarget() != null && mob.getNavigation().isDone())) {
            return false;
        }
        pos = findBarricade();
        return pos != null;
    }

    private BlockPos findBarricade() {
        Level level = mob.level();
        PathNavigation nav = mob.getNavigation();
        Path path = nav.getPath();
        if (path != null && !path.isDone()) {
            Node n = path.getNextNode();
            BlockPos np = new BlockPos(n.x, n.y, n.z);
            if (mob.distanceToSqr(Vec3.atCenterOf(np)) <= 1.5 * 1.5 + 1.0) {
                for (BlockPos c : new BlockPos[] {np.above(), np, mob.blockPosition().above(), mob.blockPosition()}) {
                    if (isBarricade(level.getBlockState(c))) {
                        return c;
                    }
                }
            }
        }
        if (MobRules.zombiesBreakBlocks() && mob.getTarget() != null && (path == null || path.isDone())) {
            Vec3 from = mob.getEyePosition();
            Vec3 to = mob.getTarget().getEyePosition();
            BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            if (hit.getType() == HitResult.Type.BLOCK && isBarricade(level.getBlockState(hit.getBlockPos()))
                    && mob.distanceToSqr(Vec3.atCenterOf(hit.getBlockPos())) <= 2.5 * 2.5) {
                return hit.getBlockPos();
            }
        }
        return null;
    }

    @Override
    public void start() {
        progress = 0;
        lastStage = -1;
    }

    @Override
    public boolean canContinueToUse() {
        return pos != null && isBarricade(mob.level().getBlockState(pos)) && mob.distanceToSqr(Vec3.atCenterOf(pos)) <= 4.0 + 1.0
                && progress < BREAK_TICKS;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        mob.getNavigation().stop();
        mob.getLookControl().setLookAt(Vec3.atCenterOf(pos));
        progress++;
        Level level = mob.level();
        if (progress % 20 == 0) {
            BlockState state = level.getBlockState(pos);
            level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.HOSTILE, 0.8F, 0.8F);
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        int stage = progress * 10 / BREAK_TICKS;
        if (stage != lastStage) {
            lastStage = stage;
            level.destroyBlockProgress(mob.getId(), pos, stage);
        }
        if (progress >= BREAK_TICKS) {
            level.destroyBlock(pos, true, mob);
        }
    }

    @Override
    public void stop() {
        if (pos != null) {
            mob.level().destroyBlockProgress(mob.getId(), pos, -1);
        }
        pos = null;
        progress = 0;
    }

    public int progress() { return progress; }
}
