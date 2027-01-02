package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules;
import io.github.neworangecatfish.btcf.mob.BloodZombie;
import io.github.neworangecatfish.btcf.nightmare.HeldWeapons;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.mob.MobRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 *
 * <p>Nightmare Mode (1.1.6 by elmi2305, MIT; new code), zombies only: the work goes faster the longer a zombie keeps at it, with
 * a fast tool, and much faster on a Blood Moon or for a Blood Zombie; on a Blood Moon, or with a pickaxe in hand, a zombie breaks
 * stone, wood, glass and metal too (not obsidian, spawners or anything unbreakable), if mob griefing is on.
 */
public class BreakBarricadeGoal extends Goal {
    public static final TagKey<Block> BARRICADES = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "zombie_barricades"));
    public static final int BREAK_TICKS = 240;

    private final Mob mob;
    private BlockPos pos;
    private int progress;
    private int lastStage = -1;
    /** Nightmare Mode: how long this zombie has been at it; wears off a tick in four while it does something else. */
    private int ticksSpent;
    private int lastWorked;

    public BreakBarricadeGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean isBarricade(BlockState state) {
        return state.is(BARRICADES);
    }

    /** Nightmare Mode: a zombie on a Blood Moon, or holding a pickaxe, breaks walls as well as barricades. */
    private boolean breaksWalls() {
        return mob instanceof Zombie && NightmareState.enabled()
                && (NightmareState.bloodMoon() || mob.getMainHandItem().getItem() instanceof PickaxeItem);
    }

    /** BTW: zombies dig on Hostile; zombie villagers do in Standard too. */
    private boolean digs() {
        return MobRules.zombiesBreakBlocks()
                || mob.getType() == EntityType.ZOMBIE_VILLAGER && ModeRules.zombieVillagersBreakBlocks;
    }

    /** Whether this mob may break {@code state} at {@code at}. */
    public boolean canBreak(BlockState state, BlockPos at) {
        if (isBarricade(state)) {
            return true;
        }
        if (!breaksWalls() || state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(mob.level(), at) < 0
                || state.is(BlockTags.WITHER_IMMUNE) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)
                || state.is(Blocks.SPAWNER) || state.is(Blocks.RESPAWN_ANCHOR)
                || !ForgeEventFactory.getMobGriefingEvent(mob.level(), mob)) {
            return false;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(Tags.Blocks.GLASS)
                || state.is(Tags.Blocks.GLASS_PANES);
    }

    @Override
    public boolean canUse() {
        if (mob instanceof BloodZombie blood && !blood.mayBreakNow()) {
            return false;
        }
        if (!mob.horizontalCollision && !((digs() || breaksWalls()) && mob.getTarget() != null && mob.getNavigation().isDone())) {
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
                    if (canBreak(level.getBlockState(c), c)) {
                        return c;
                    }
                }
            }
        }
        if ((digs() || breaksWalls()) && mob.getTarget() != null && (path == null || path.isDone())) {
            Vec3 from = mob.getEyePosition();
            Vec3 to = mob.getTarget().getEyePosition();
            BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
            if (hit.getType() == HitResult.Type.BLOCK && canBreak(level.getBlockState(hit.getBlockPos()), hit.getBlockPos())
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
        return pos != null && canBreak(mob.level().getBlockState(pos), pos) && mob.distanceToSqr(Vec3.atCenterOf(pos)) <= 4.0 + 1.0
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
        int before = progress;
        progress += step();
        Level level = mob.level();
        if (progress / 20 != before / 20) {
            BlockState state = level.getBlockState(pos);
            level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.HOSTILE, 0.8F, 0.8F);
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        int stage = Math.min(progress * 10 / BREAK_TICKS, 10);
        if (stage != lastStage) {
            lastStage = stage;
            level.destroyBlockProgress(mob.getId(), pos, stage);
        }
        if (progress >= BREAK_TICKS) {
            level.destroyBlock(pos, true, mob);
        }
    }

    /** Break progress added this tick: 1, or Nightmare Mode's quicker rate for a zombie. */
    private int step() {
        if (!(mob instanceof Zombie) || !NightmareState.enabled()) {
            return 1;
        }
        ticksSpent = Math.max(0, ticksSpent - Math.max(0, mob.tickCount - lastWorked - 1) / 4);
        lastWorked = mob.tickCount;
        ItemStack held = mob.getMainHandItem();
        boolean soft = held.getItem() instanceof ShovelItem && mob.level().getBlockState(pos).is(BlockTags.MINEABLE_WITH_SHOVEL);
        int step = MoonSpawnRules.breakStep(NightmareState.bloodMoon() || mob instanceof BloodZombie, ticksSpent, HeldWeapons.isFast(held), soft);
        ticksSpent = Math.min(ticksSpent + 1, MoonSpawnRules.BREAK_TICKS_SPENT_MAX);
        return step;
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
