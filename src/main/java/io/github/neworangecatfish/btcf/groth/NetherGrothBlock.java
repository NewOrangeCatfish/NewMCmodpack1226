package io.github.neworangecatfish.btcf.groth;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.SoulforgedArmor;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW NetherGrothBlock (read from the decompiled BTW CE source). A slow flesh-like growth that eats the Nether: it grows on
 * netherrack (turning it into grothed netherrack) up to a half block, spreads sideways by random ticks, slows creatures to 0.8,
 * hurts living things standing in a full grown one and throws them up, destroys seeds and mushrooms dropped into it, and
 * bursts into spores when a full grown one is removed: nausea and 4 damage to everything within 5 blocks, and new Groth
 * on half the open cells within 3 blocks. A full soulforged suit ignores the spores, soulforged boots the touch.
 * Drops nothing. Not ported: the mushroom/fire cells beyond "open to spread" (air, fire, mushrooms), particles ("townaura").
 */
public class NetherGrothBlock extends Block {
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, GrothRules.MAX_HEIGHT);
    private static final VoxelShape[] SHAPES = new VoxelShape[GrothRules.MAX_HEIGHT + 1];

    static {
        for (int h = 0; h <= GrothRules.MAX_HEIGHT; h++) SHAPES[h] = Block.box(0, 0, 0, 16, GrothRules.boxPixels(h), 16);
    }

    public NetherGrothBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HEIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(HEIGHT)];
    }

    @Override
    public float getSpeedFactor() {
        return GrothRules.SPEED_FACTOR;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return solidBelow(level, pos);
    }

    private static boolean solidBelow(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return dir == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && level.getBlockState(pos.below()).is(Blocks.NETHERRACK)) grothNetherrack(level, pos.below());
    }

    private static void grothNetherrack(Level level, BlockPos pos) {
        level.setBlockAndUpdate(pos, BtcfBlocks.get("netherrack_with_growth").defaultBlockState());
    }

    private static boolean onNetherrack(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Blocks.NETHERRACK) || below.is(BtcfBlocks.get("netherrack_with_growth"));
    }

    public boolean isOpenToSpread(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.isAir() || s.is(Blocks.FIRE) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM);
    }

    private void spreadTo(Level level, BlockPos pos) {
        level.setBlockAndUpdate(pos, defaultBlockState());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int height = state.getValue(HEIGHT);
        boolean netherrack = onNetherrack(level, pos);
        if (level.getBlockState(pos.below()).is(Blocks.NETHERRACK)) grothNetherrack(level, pos.below());
        if (GrothRules.grows(height, netherrack, maxNeighbourHeight(level, pos))) {
            height++;
            level.setBlock(pos, state.setValue(HEIGHT, height), 3);
        }
        if (height < 1) return;
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos target = pos.relative(facing);
        if (isOpenToSpread(level, target)) {
            if (solidBelow(level, target)) {
                spreadTo(level, target);
            } else if (netherrack) {
                BlockPos lower = target.below();
                if (isOpenToSpread(level, lower) && solidBelow(level, lower)) spreadTo(level, lower);
            }
        } else if (level.getBlockState(pos.above()).isAir() && level.getBlockState(target).is(Blocks.NETHERRACK)) {
            BlockPos up = target.above();
            if (isOpenToSpread(level, up)) spreadTo(level, up);
        }
    }

    private int maxNeighbourHeight(Level level, BlockPos pos) {
        int max = -1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(this)) max = Math.max(max, s.getValue(HEIGHT));
        }
        return max;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || state.getValue(HEIGHT) < GrothRules.MAX_HEIGHT) return;
        if (entity instanceof LivingEntity living) {
            if (SoulforgedArmor.wearingBoots(living)) return;
            if (living.hurt(GrothDamage.source(level, GrothDamage.GROTH), GrothRules.TOUCH_DAMAGE)) {
                living.hasImpulse = true;
                living.setDeltaMovement(living.getDeltaMovement().add(0, GrothRules.TOUCH_LIFT, 0));
                level.levelEvent(2001, pos, Block.getId(state));
            }
        } else if (entity instanceof ItemEntity item && item.hasPickUpDelay() == false && destroysItem(item.getItem())) {
            item.discard();
            level.levelEvent(2001, pos, Block.getId(state));
        }
    }

    /** BTW kills dropped seeds and both mushrooms (item class and the two mushroom block ids). */
    static boolean destroysItem(ItemStack stack) {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS)
                || stack.is(Items.BROWN_MUSHROOM) || stack.is(Items.RED_MUSHROOM) || stack.is(ItemTags.create(new net.minecraft.resources.ResourceLocation("forge", "seeds")))
                || stack.is(ItemTags.create(new net.minecraft.resources.ResourceLocation("btcf", "hemp_seeds")));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!level.isClientSide && !newState.is(this) && state.getValue(HEIGHT) == GrothRules.MAX_HEIGHT && level instanceof ServerLevel sl) {
            releaseSpores(sl, pos);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    public void releaseSpores(ServerLevel level, BlockPos pos) {
        level.levelEvent(2001, pos, Block.getId(defaultBlockState()));
        int r = GrothRules.SPORE_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (p.equals(pos) || !isOpenToSpread(level, p) || !solidBelow(level, p)) continue;
            if (level.random.nextInt(2) == 0) level.setBlockAndUpdate(p.immutable(), defaultBlockState());
        }
        double range = GrothRules.SPORE_DAMAGE_RANGE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(range - 0.5))) {
            if (SoulforgedArmor.wearingFullSuit(e)) continue;
            e.hurt(GrothDamage.source(level, GrothDamage.GROTH_SPORES), GrothRules.SPORE_DAMAGE);
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, GrothRules.SPORE_NAUSEA_TICKS, 0));
        }
    }

    /** BTW attemptToAffectBlockWithSoul: a soul fertilizes a Groth below full height to full height (fires fertilize_nether_plant). */
    public static boolean fertilizeWithSoul(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof NetherGrothBlock) || state.getValue(HEIGHT) >= GrothRules.MAX_HEIGHT) return false;
        BtcfAdvancementApi.fireNear(level, pos, 16.0, "fertilize_nether_plant", BtcfAdvancementApi.facts("block", "btcf:nether_groth"));
        level.setBlock(pos, state.setValue(HEIGHT, GrothRules.MAX_HEIGHT), 3);
        return true;
    }

    static boolean isPlayer(Entity e) {
        return e instanceof Player;
    }
}
