package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW log chewing. (read) {@code ServerPlayerInteractionManager.survivalTryHarvestBlock}: when the held tool cannot harvest a
 * block and the block can convert, the block converts instead of breaking. Logs convert to a chewed log (and eject a bark),
 * chewed logs lose one damage step per break (stick, saw dust, stick, then gone), spikes only give saw dust, and a work stump
 * is finished by an iron chisel or turns into a chewed stump. Axes harvest logs, so they still fell them.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LogChewing {
    private LogChewing() {}

    public static final String[] WOODS = {"oak", "spruce", "birch", "jungle"};

    /** Wood index 0..3 of a vanilla log, wood or stripped variant of oak, spruce, birch or jungle, else -1. */
    public static int woodOf(BlockState s) {
        if (!(s.getBlock() instanceof RotatedPillarBlock)) return -1;
        for (int i = 0; i < WOODS.length; i++) {
            String w = WOODS[i];
            if (s.is(blockOf(w + "_log")) || s.is(blockOf("stripped_" + w + "_log")) || s.is(blockOf(w + "_wood")) || s.is(blockOf("stripped_" + w + "_wood")))
                return i;
        }
        return -1;
    }

    private static Block blockOf(String path) {
        return net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("minecraft", path));
    }

    /** A btcf item by registry name: some are registered by other packages (saw dust by the power package), so ask Forge. */
    private static Item item(String name) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, name));
    }

    public static boolean isChiselLevel2(ItemStack tool) {
        return tool.getItem() instanceof ChiselItem c && c.harvestLevel() >= 2;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        Player player = e.getPlayer();
        if (player == null || player.getAbilities().instabuild || !(e.getLevel() instanceof Level level) || level.isClientSide) return;
        BlockState state = e.getState();
        BlockPos pos = e.getPos();
        ItemStack tool = player.getMainHandItem();
        Block b = state.getBlock();
        boolean handled = false;
        int wood = woodOf(state);
        if (wood >= 0 && !tool.isCorrectToolForDrops(state)) {
            chewLog(level, pos, state, wood);
            handled = true;
        } else if (b instanceof ChewedLogBlock) {
            chewStep(level, pos, state);
            handled = true;
        } else if (b instanceof LogSpikeBlock) {
            level.removeBlock(pos, false);
            Block.popResource(level, pos, new ItemStack(item("saw_dust")));
            level.playSound(null, pos, SoundType.WOOD.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            handled = true;
        } else if (b instanceof WorkStumpBlock) {
            workStump(level, pos, state, tool, player);
            handled = true;
        }
        if (handled) {
            e.setCanceled(true);
            tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        }
    }

    /** A log hit by a tool that does not harvest it becomes a chewed log of the same wood and axis and ejects its bark. */
    public static void chewLog(Level level, BlockPos pos, BlockState log, int wood) {
        Direction.Axis axis = log.hasProperty(RotatedPillarBlock.AXIS) ? log.getValue(RotatedPillarBlock.AXIS) : Direction.Axis.Y;
        BlockState chewed = BtcfBlocks.get(WOODS[wood] + "_chewed_log").defaultBlockState().setValue(ChewedLogBlock.AXIS, axis);
        level.setBlock(pos, chewed, 3);
        Block.popResource(level, pos, new ItemStack(item(WOODS[wood] + "_bark")));
        level.playSound(null, pos, SoundType.WOOD.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** One break of a chewed log: a step of damage with a stick or saw dust, or the end of the log. */
    public static void chewStep(Level level, BlockPos pos, BlockState state) {
        int damage = state.getValue(ChewedLogBlock.DAMAGE);
        boolean stump = state.getValue(ChewedLogBlock.STUMP);
        for (ChewedLogRules.Drop d : ChewedLogRules.stepDrops(damage, stump)) {
            Block.popResource(level, pos, new ItemStack(d == ChewedLogRules.Drop.STICK ? Items.STICK : item("saw_dust")));
        }
        if (ChewedLogRules.isFinished(damage)) {
            level.removeBlock(pos, false);
        } else {
            BlockState next = state.setValue(ChewedLogBlock.DAMAGE, damage + 1);
            level.setBlock(pos, next, 3);
            turnToSpikeIfOpen(level, pos, next);
        }
        level.playSound(null, pos, SoundType.WOOD.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.9F);
    }

    private static boolean joined(Level level, BlockPos neighbor, Direction.Axis axis, Direction awayFromMe) {
        BlockState n = level.getBlockState(neighbor);
        if (n.getBlock() instanceof ChewedLogBlock) return n.getValue(ChewedLogBlock.DAMAGE) == 0 && n.getValue(ChewedLogBlock.AXIS) == axis;
        if (n.getBlock() instanceof LogSpikeBlock) return n.getValue(LogSpikeBlock.FACING) == awayFromMe;
        return n.is(net.minecraft.tags.BlockTags.LOGS);
    }

    /** At damage 3 a chewed log with one open end becomes a spike pointing at that end. */
    public static boolean turnToSpikeIfOpen(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof ChewedLogBlock) || state.getValue(ChewedLogBlock.DAMAGE) != 3 || state.getValue(ChewedLogBlock.STUMP)) return false;
        Direction.Axis axis = state.getValue(ChewedLogBlock.AXIS);
        Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        boolean posJoined = joined(level, pos.relative(positive), axis, positive);
        boolean negJoined = joined(level, pos.relative(positive.getOpposite()), axis, positive.getOpposite());
        if (!ChewedLogRules.becomesSpike(3, false, posJoined, negJoined)) return false;
        Direction open = posJoined ? positive.getOpposite() : positive;
        String name = state.getBlock() == null ? "" : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath().replace("_chewed_log", "_log_spike");
        level.setBlock(pos, BtcfBlocks.get(name).defaultBlockState().setValue(LogSpikeBlock.FACING, open), 3);
        return true;
    }

    public static void workStump(Level level, BlockPos pos, BlockState state, ItemStack tool, Player player) {
        if (!state.getValue(WorkStumpBlock.FINISHED) && isChiselLevel2(tool)) {
            level.setBlock(pos, state.setValue(WorkStumpBlock.FINISHED, true), 3);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) { // achievement hook (docs/advancement-events.md)
                io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(sp, "block_converted",
                        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts("block", "btcf:work_stump", "finished", "true"));
            }
            level.playSound(null, pos, SoundType.WOOD.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.2F);
            return;
        }
        BlockState chewedStump = BtcfBlocks.get("oak_chewed_log").defaultBlockState().setValue(ChewedLogBlock.STUMP, true);
        level.setBlock(pos, chewedStump, 3);
        Block.popResource(level, pos, new ItemStack(item("oak_bark")));
        level.playSound(null, pos, SoundType.WOOD.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** Called by the registry setup. */
    public static void register() {
        BtcfBlocks.overrideFactory("oak_chewed_log", ChewedLogBlock::new);
        BtcfBlocks.overrideFactory("spruce_chewed_log", ChewedLogBlock::new);
        BtcfBlocks.overrideFactory("birch_chewed_log", ChewedLogBlock::new);
        BtcfBlocks.overrideFactory("jungle_chewed_log", ChewedLogBlock::new);
        BtcfBlocks.overrideFactory("oak_log_spike", LogSpikeBlock::new);
        BtcfBlocks.overrideFactory("spruce_log_spike", LogSpikeBlock::new);
        BtcfBlocks.overrideFactory("birch_log_spike", LogSpikeBlock::new);
        BtcfBlocks.overrideFactory("jungle_log_spike", LogSpikeBlock::new);
        BtcfBlocks.overrideFactory("work_stump", WorkStumpBlock::new);
    }
}
