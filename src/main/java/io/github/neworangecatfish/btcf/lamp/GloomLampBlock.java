package io.github.neworangecatfish.btcf.lamp;

import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Gloom Lamp: light 15 while powered, a ward against gloom and hostile spawns, never burns out. Power is Forge Energy
 * (Mekanism, Create dynamo, anything). Upgrades are Mekanism's speed (+8 blocks radius) and energy (-25 percent draw)
 * upgrade items, looked up by id so btcf compiles and runs without Mekanism.
 */
public class GloomLampBlock extends BaseEntityBlock {
    public static final BooleanProperty LIT = BooleanProperty.create("lit");

    public GloomLampBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GloomLampBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, GloomLampRegistry.LAMP_BE.get(), GloomLampBlockEntity::serverTick);
    }

    public static Item speedUpgradeItem() {
        return upgrade("upgrade_speed");
    }

    public static Item energyUpgradeItem() {
        return upgrade("upgrade_energy");
    }

    /** Mekanism's upgrade item, or null when Mekanism is not loaded. */
    @Nullable
    private static Item upgrade(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("mekanism", name));
        return item == null || item == Items.AIR ? null : item;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof GloomLampBlockEntity lamp)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() == speedUpgradeItem()) {
            if (lamp.addSpeedUpgrade()) {
                held.shrink(1);
                player.displayClientMessage(Component.translatable("message.btcf.gloom_lamp.radius", lamp.radius()), true);
            } else {
                player.displayClientMessage(Component.translatable("message.btcf.gloom_lamp.full"), true);
            }
        } else if (!held.isEmpty() && held.getItem() == energyUpgradeItem()) {
            if (lamp.addEnergyUpgrade()) {
                held.shrink(1);
                player.displayClientMessage(Component.translatable("message.btcf.gloom_lamp.draw", lamp.draw()), true);
            } else {
                player.displayClientMessage(Component.translatable("message.btcf.gloom_lamp.full"), true);
            }
        } else if (held.isEmpty() && player.isShiftKeyDown()) {
            lamp.dropUpgrades();
            player.displayClientMessage(Component.translatable("message.btcf.gloom_lamp.returned"), true);
        } else {
            player.displayClientMessage(Component.translatable(lamp.lit() ? "message.btcf.gloom_lamp.status" : "message.btcf.gloom_lamp.status_off",
                    lamp.energy(), GloomLampRules.CAPACITY, lamp.radius(), lamp.draw(), lamp.speedUpgrades(), lamp.energyUpgrades()), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof GloomLampBlockEntity lamp) {
                lamp.dropUpgrades();
            }
            GloomLampWards.remove(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.btcf.gloom_lamp.ward", GloomLampRules.BASE_RADIUS).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.btcf.gloom_lamp.power", GloomLampRules.DRAW_DAY, GloomLampRules.DRAW_NIGHT).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.btcf.gloom_lamp.upgrades").withStyle(ChatFormatting.DARK_GRAY));
    }
}
