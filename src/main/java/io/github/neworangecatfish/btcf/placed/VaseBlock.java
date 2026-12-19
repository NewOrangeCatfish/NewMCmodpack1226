package io.github.neworangecatfish.btcf.placed;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Vase (BTW VaseBlock and VaseTileEntity, read). Sixteen colours, all this class. A right click puts the held item in (one
 * item holds; the vase never gives it back). Breaking it throws the content out, unless that is blasting oil: then the vase
 * blows up (1.5 power, fire) as it breaks, unless a Silk Touch tool took it whole. It only drops itself for Silk Touch.
 * An arrow breaks it. Differences: the vase model is a union of its five BTW boxes (collision is the plain column).
 */
public class VaseBlock extends BaseEntityBlock {
    /** BTW boxes: base, body, neck base, neck, top. */
    private static final VoxelShape SHAPE = Shapes.or(
            unitBox(0.25, 0.0, 0.25, 0.75, 0.0625, 0.75), unitBox(0.1875, 0.0625, 0.1875, 0.8125, 0.4375, 0.8125),
            unitBox(0.25, 0.4375, 0.25, 0.75, 0.5, 0.75), unitBox(0.375, 0.5, 0.375, 0.625, 0.9375, 0.625),
            unitBox(0.3125, 0.9375, 0.3125, 0.6875, 1.0, 0.6875));
    private static final VoxelShape COLLISION = unitBox(0.1875, 0.0, 0.1875, 0.8125, 1.0, 0.8125);

    public VaseBlock(Properties props) {
        super(props.noOcclusion());
    }

    private static VoxelShape unitBox(double x0, double y0, double z0, double x1, double y1, double z1) {
        return net.minecraft.world.level.block.Block.box(x0 * 16, y0 * 16, z0 * 16, x1 * 16, y1 * 16, z1 * 16);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VaseBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return COLLISION;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof VaseBlockEntity vase) || !vase.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            vase.setItem(0, held.split(1));
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F,
                    ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** True if the vase holds blasting oil. */
    public static boolean holdsBlastingOil(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VaseBlockEntity vase && vase.getItem(0).is(BtcfItems.get("blasting_oil"));
    }

    /** The content is destroyed and the vase explodes (BTW checkForExplosion). Returns true if it exploded. */
    public static boolean explodeIfBlastingOil(Level level, BlockPos pos) {
        if (!holdsBlastingOil(level, pos)) {
            return false;
        }
        ((VaseBlockEntity) level.getBlockEntity(pos)).clearContent();
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.5F, true, Level.ExplosionInteraction.BLOCK);
        return true;
    }

    /** Breaks the vase (an arrow hit): particles, the explosion rule, content out. */
    public void breakVase(Level level, BlockPos pos) {
        level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(level.getBlockState(pos)));
        explodeIfBlastingOil(level, pos);
        level.removeBlock(pos, false);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, player.getMainHandItem()) <= 0) {
            explodeIfBlastingOil(level, pos);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VaseBlockEntity vase) {
            Containers.dropContents(level, pos, vase);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    /** BTW requiresSilkTouch: the vase itself only drops for a Silk Touch tool. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        ItemStack tool = builder.getOptionalParameter(LootContextParams.TOOL);
        if (tool == null || EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, tool) <= 0) {
            return List.of();
        }
        return super.getDrops(state, builder);
    }
}
