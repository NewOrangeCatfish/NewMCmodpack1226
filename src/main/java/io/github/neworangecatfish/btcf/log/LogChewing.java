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

    /** The four woods BTW has (index 0..3: work stumps, smouldering logs, siding and moulding exist for these only). */
    public static final String[] WOODS = {"oak", "spruce", "birch", "jungle"};
    /**
     * The tree woods 1.7 to 1.20 added. BTW 1.6.4 has none of them, so they follow the oak rules (an axe fells them, anything else
     * chews them and ejects bark, only saw and axe make planks). Index 4..7 in {@link #ALL_WOODS}.
     */
    public static final String[] MODERN_WOODS = {"acacia", "dark_oak", "mangrove", "cherry"};
    public static final String[] ALL_WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry"};
    /** The nether stems and bamboo: no bark, no chewing, but the same hardness and wrong-tool rule (saw dust only). */
    public static final String[] NO_BARK_WOODS = {"crimson", "warped", "bamboo"};

    /** A btcf log-system block (chewed log, log spike, stump) by name; the four BTW woods come from the spec, the rest from {@link LogRegistry}. */
    public static Block logBlock(String name) {
        Block b = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, name));
        if (b == null || b == Blocks.AIR) throw new IllegalArgumentException("no btcf block " + name);
        return b;
    }

    /** Index into {@link #ALL_WOODS} of a vanilla log, wood or stripped variant of a tree wood, else -1. */
    public static int woodOf(BlockState s) {
        if (!(s.getBlock() instanceof RotatedPillarBlock)) return -1;
        for (int i = 0; i < ALL_WOODS.length; i++) {
            String w = ALL_WOODS[i];
            if (s.is(blockOf(w + "_log")) || s.is(blockOf("stripped_" + w + "_log")) || s.is(blockOf(w + "_wood")) || s.is(blockOf("stripped_" + w + "_wood")))
                return i;
        }
        return -1;
    }

    public static Block vanillaLog(int wood) {
        return blockOf(ALL_WOODS[wood] + "_log");
    }

    /**
     * The base trunk of a tree that was just placed becomes a stump (BTW tree growers mark the bottom log; the 2x2 jungle
     * and spruce trunks get four stumps). Only plain vanilla logs of oak, spruce, birch and jungle change.
     */
    public static void stumpBase(net.minecraft.world.level.LevelAccessor level, BlockPos origin) {
        int wood = plainLog(level.getBlockState(origin));
        if (wood < 0) return;
        boolean mega = true;
        for (int dx = 0; dx <= 1 && mega; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                if (plainLog(level.getBlockState(origin.offset(dx, 0, dz))) != wood) { mega = false; break; }
            }
        }
        if (!mega) {
            level.setBlock(origin, LogRegistry.STUMPS[wood].get().defaultBlockState(), 2);
            return;
        }
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                level.setBlock(origin.offset(dx, 0, dz), LogRegistry.STUMPS[wood].get().defaultBlockState(), 2);
            }
        }
    }

    /** Wood index of a plain log of any axis (not stripped, not wood) that fire turns into a smouldering log, else -1. */
    public static int burnableLog(BlockState s) {
        for (int i = 0; i < WOODS.length; i++) if (s.is(vanillaLog(i))) return i;
        return -1;
    }

    /** Wood index of an upright plain log (not stripped, not bark all round), else -1. */
    private static int plainLog(BlockState s) {
        if (!s.hasProperty(RotatedPillarBlock.AXIS) || s.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y) return -1;
        for (int i = 0; i < ALL_WOODS.length; i++) if (s.is(vanillaLog(i))) return i;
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
        } else if (b instanceof StumpBlock stump && !tool.isCorrectToolForDrops(state)) {
            stumpHit(level, pos, stump.wood(), tool);
            handled = true;
            if (isChiselLevel2(tool)) {
                tool.hurtAndBreak(STUMP_CHISEL_DAMAGE - 1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
            }
        } else if (b instanceof CharredStumpBlock && state.getValue(CharredStumpBlock.DAMAGE) < 3) {
            level.setBlock(pos, state.setValue(CharredStumpBlock.DAMAGE, state.getValue(CharredStumpBlock.DAMAGE) + 1), 3);
            level.playSound(null, pos, SoundType.GRAVEL.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.9F);
            handled = true;
        } else if (b instanceof SmolderingLogBlock || b instanceof WoodCindersBlock) {
            boolean stump = b instanceof SmolderingLogBlock ? state.getValue(SmolderingLogBlock.STUMP) : state.getValue(WoodCindersBlock.STUMP);
            if (stump) { // BTW convertBlock: a smouldering or cinder stump turns into a charred stump
                charr(level, pos, 0);
                level.playSound(null, pos, SoundType.GRAVEL.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.9F);
                handled = true;
            } else if (b instanceof SmolderingLogBlock) { // harvest level 1000: breaking it improperly explodes it
                level.removeBlock(pos, false);
                level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F, true, Level.ExplosionInteraction.BLOCK);
                handled = true;
            }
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
            convertedEvent(player, level, pos, b);
            e.setCanceled(true);
            tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(net.minecraft.world.InteractionHand.MAIN_HAND));
        }
    }

    /** BTW fires {@code BlockConvertedEvent} for every conversion; the work stump finish is fired in {@link #workStump}. */
    private static void convertedEvent(Player player, Level level, BlockPos pos, Block old) {
        BlockState now = level.getBlockState(pos);
        if (old instanceof WorkStumpBlock || now.isAir() || !(player instanceof net.minecraft.server.level.ServerPlayer sp)) return;
        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(sp, "block_converted",
                io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts("block",
                        String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(now.getBlock())),
                        "finished", String.valueOf(now.getBlock() instanceof WorkStumpBlock && now.getValue(WorkStumpBlock.FINISHED))));
    }

    /** BTW: an iron or diamond chisel loses 5 durability when it shapes a stump log into a work stump. */
    public static final int STUMP_CHISEL_DAMAGE = 5;

    /** A stump hit by a tool that cannot harvest it: a chisel shapes a work stump, anything else chews it. */
    public static void stumpHit(Level level, BlockPos pos, int wood, ItemStack tool) {
        if (isChiselLevel2(tool) && wood < WOODS.length) { // work stumps exist for the four BTW woods only
            level.setBlock(pos, BtcfBlocks.get("work_stump").defaultBlockState().setValue(WorkStumpBlock.FINISHED, false)
                    .setValue(WorkStumpBlock.WOOD, wood), 3);
            level.playSound(null, pos, SoundType.WOOD.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }
        level.setBlock(pos, logBlock(ALL_WOODS[wood] + "_chewed_log").defaultBlockState().setValue(ChewedLogBlock.STUMP, true), 3);
        Block.popResource(level, pos, new ItemStack(item(ALL_WOODS[wood] + "_bark")));
        level.playSound(null, pos, SoundType.WOOD.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** A log hit by a tool that does not harvest it becomes a chewed log of the same wood and axis and ejects its bark. */
    public static void chewLog(Level level, BlockPos pos, BlockState log, int wood) {
        Direction.Axis axis = log.hasProperty(RotatedPillarBlock.AXIS) ? log.getValue(RotatedPillarBlock.AXIS) : Direction.Axis.Y;
        BlockState chewed = logBlock(ALL_WOODS[wood] + "_chewed_log").defaultBlockState().setValue(ChewedLogBlock.AXIS, axis);
        level.setBlock(pos, chewed, 3);
        Block.popResource(level, pos, new ItemStack(item(ALL_WOODS[wood] + "_bark")));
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

    /**
     * Whether a neighbour on the log's axis continues the log. {@code towardMe} is the direction from the neighbour to the
     * chewed log (a spike joins when its open end points the other way).
     */
    public static boolean joined(BlockState n, Direction.Axis axis, Direction towardMe) {
        if (n.getBlock() instanceof ChewedLogBlock) return n.getValue(ChewedLogBlock.DAMAGE) == 0 && n.getValue(ChewedLogBlock.AXIS) == axis;
        if (n.getBlock() instanceof LogSpikeBlock) return n.getValue(LogSpikeBlock.FACING) == towardMe.getOpposite();
        return n.is(net.minecraft.tags.BlockTags.LOGS);
    }

    /** At damage 3 a chewed log with one open end becomes a spike pointing at that end. */
    public static boolean turnToSpikeIfOpen(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof ChewedLogBlock) || state.getValue(ChewedLogBlock.DAMAGE) != 3 || state.getValue(ChewedLogBlock.STUMP)) return false;
        Direction.Axis axis = state.getValue(ChewedLogBlock.AXIS);
        Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        boolean posJoined = joined(level.getBlockState(pos.relative(positive)), axis, positive.getOpposite());
        boolean negJoined = joined(level.getBlockState(pos.relative(positive.getOpposite())), axis, positive);
        if (!ChewedLogRules.becomesSpike(3, false, posJoined, negJoined)) return false;
        Direction open = posJoined ? positive.getOpposite() : positive;
        String name = state.getBlock() == null ? "" : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath().replace("_chewed_log", "_log_spike");
        level.setBlock(pos, logBlock(name).defaultBlockState().setValue(LogSpikeBlock.FACING, open), 3);
        return true;
    }

    public static void workStump(Level level, BlockPos pos, BlockState state, ItemStack tool, Player player) {
        int wood = state.getValue(WorkStumpBlock.WOOD);
        if (!state.getValue(WorkStumpBlock.FINISHED) && isChiselLevel2(tool)) {
            level.setBlock(pos, state.setValue(WorkStumpBlock.FINISHED, true), 3);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) { // achievement hook (docs/advancement-events.md)
                io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(sp, "block_converted",
                        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts("block", "btcf:work_stump", "finished", "true"));
            }
            level.playSound(null, pos, SoundType.WOOD.getHitSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.2F);
            return;
        }
        BlockState chewedStump = logBlock(WOODS[wood] + "_chewed_log").defaultBlockState().setValue(ChewedLogBlock.STUMP, true);
        level.setBlock(pos, chewedStump, 3);
        Block.popResource(level, pos, new ItemStack(item(WOODS[wood] + "_bark")));
        level.playSound(null, pos, SoundType.WOOD.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** BTW {@code onDestroyedByFire}: a stump that burns becomes a charred stump (damage kept). */
    public static void charr(Level level, BlockPos pos, int damage) {
        level.setBlock(pos, BtcfBlocks.get("charred_stump").defaultBlockState().setValue(CharredStumpBlock.DAMAGE, damage), 3);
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
        BtcfBlocks.overrideFactory("charred_stump", CharredStumpBlock::new);
        BtcfBlocks.overrideFactory("smoldering_log", SmolderingLogBlock::new);
        BtcfBlocks.overrideFactory("wood_cinders", WoodCindersBlock::new);
        BtcfBlocks.overrideFactory("ash_cover_block", AshCoverBlock::new);
        io.github.neworangecatfish.btcf.heat.block.DormantSoulforgeBlock.register();
    }
}
