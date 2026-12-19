package io.github.neworangecatfish.btcf.heat;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * BTW mortar: right clicking a loose masonry block (or the loose oven) with clay, a slime ball or nether sludge turns it
 * into its mortared version and uses up one mortar item. A dispenser does the same to the block in front of it. BTW has no
 * mortar item of its own: the items are the tag {@code btcf:mortar} (BTWTags.mortars).
 * (read) MortarItem, OvenBlock.onMortarApplied, the Loose*Block.onMortarApplied methods, MortarApplicationDispenserBehavior.
 */
public final class MortarApplication {
    private MortarApplication() {}

    public static final TagKey<Item> MORTARS = ItemTags.create(new ResourceLocation(BtcfInfo.MOD_ID, "mortar"));

    /**
     * Loose block to the block it becomes. Strata blocks follow BTW: strata 0 is the vanilla block, mid and deep strata
     * have their own blocks. The loose stairs of the strata variants are registered under vanilla-flavoured names by the
     * variants generator (cobbled deepslate is the mid strata, cobbled blackstone the deep strata); that pairing is inferred.
     * Entries whose blocks do not exist are skipped.
     */
    private static final String[][] PAIRS = {
            {"loose_cobblestone", "minecraft:cobblestone"},
            {"loose_mid_strata_cobblestone", "mid_strata_cobblestone"},
            {"loose_deep_strata_cobblestone", "deep_strata_cobblestone"},
            {"loose_cobblestone_slab", "cobblestone_slab"},
            {"loose_mid_strata_cobblestone_slab", "mid_strata_cobblestone_slab"},
            {"loose_deep_strata_cobblestone_slab", "deep_strata_cobblestone_slab"},
            {"loose_cobblestone_stairs", "minecraft:cobblestone_stairs"},
            {"loose_cobbled_deepslate_stairs", "mid_strata_cobblestone_stairs"},
            {"loose_cobbled_blackstone_stairs", "deep_strata_cobblestone_stairs"},
            {"loose_stone_brick", "minecraft:stone_bricks"},
            {"loose_mid_strata_stone_brick", "mid_strata_stone_bricks"},
            {"loose_deep_strata_stone_brick", "deep_strata_stone_bricks"},
            {"loose_stone_brick_slab", "stone_brick_slab"},
            {"loose_mid_strata_stone_brick_slab", "mid_strata_stone_brick_slab"},
            {"loose_deep_strata_stone_brick_slab", "deep_strata_stone_brick_slab"},
            {"loose_stone_brick_stairs", "minecraft:stone_brick_stairs"},
            {"loose_deepslate_brick_stairs", "mid_strata_stone_brick_stairs"},
            {"loose_blackstone_brick_stairs", "deep_strata_stone_brick_stairs"},
            {"loose_brick", "minecraft:bricks"},
            {"loose_brick_slab", "minecraft:brick_slab"},
            {"loose_brick_stairs", "minecraft:brick_stairs"},
            {"loose_nether_brick", "minecraft:nether_bricks"},
            {"loose_nether_brick_slab", "minecraft:nether_brick_slab"},
            {"loose_nether_brick_stairs", "minecraft:nether_brick_stairs"},
            {"loose_white_cobble", "white_cobblestone"},
            {"loose_white_cobble_slab", "white_cobblestone_slab"},
            {"loose_white_cobble_stairs", "white_cobble_stairs"},
            {"loose_white_stone_brick", "white_stone_brick_block"},
            {"loose_white_stone_brick_slab", "white_stone_brick_slab"},
            {"loose_white_stone_brick_stairs", "white_stone_brick_stairs"},
    };

    private static Map<Block, Block> map;

    private static Block block(String path) {
        ResourceLocation id = path.contains(":") ? new ResourceLocation(path) : new ResourceLocation(BtcfInfo.MOD_ID, path);
        Block b = ForgeRegistries.BLOCKS.getValue(id);
        return b == null || b == net.minecraft.world.level.block.Blocks.AIR ? null : b;
    }

    /** Built on first use (blocks are registered by then). */
    public static synchronized Map<Block, Block> map() {
        if (map == null) {
            Map<Block, Block> m = new LinkedHashMap<>();
            for (String[] p : PAIRS) {
                Block from = block(p[0]);
                Block to = block(p[1]);
                if (from != null && to != null) m.put(from, to);
            }
            map = m;
        }
        return map;
    }

    /** True when mortar can be applied to this block state. */
    public static boolean canApply(BlockState state) {
        return state.getBlock() instanceof OvenBlock o ? !o.isMortared() : map().containsKey(state.getBlock());
    }

    /** Applies mortar to the block at pos. Returns whether something changed (the caller uses up the item). */
    public static boolean apply(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof OvenBlock oven) return !oven.isMortared() && oven.applyMortar(level, pos);
        Block to = map().get(st.getBlock());
        if (to == null) return false;
        BlockState ns = to.defaultBlockState();
        for (Property<?> p : st.getProperties()) ns = copy(st, ns, p);
        level.setBlock(pos, ns, 3);
        return true;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> p) {
        return to.hasProperty(p) ? to.setValue(p, from.getValue(p)) : to;
    }

    private static void feedback(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        @SubscribeEvent
        public static void onUse(PlayerInteractEvent.RightClickBlock e) {
            ItemStack held = e.getItemStack();
            if (!held.is(MORTARS) || !canApply(e.getLevel().getBlockState(e.getPos()))) return;
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
            e.setCanceled(true);
            if (e.getLevel().isClientSide || !e.getEntity().mayInteract(e.getLevel(), e.getPos())) return;
            if (apply(e.getLevel(), e.getPos())) {
                feedback(e.getLevel(), e.getPos());
                if (!e.getEntity().getAbilities().instabuild) held.shrink(1);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void onSetup(FMLCommonSetupEvent e) {
            e.enqueueWork(() -> {
                DispenseItemBehavior behaviour = new DefaultDispenseItemBehavior() {
                    @Override
                    protected ItemStack execute(BlockSource source, ItemStack stack) {
                        BlockPos front = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                        if (canApply(source.getLevel().getBlockState(front)) && apply(source.getLevel(), front)) {
                            feedback(source.getLevel(), front);
                            stack.shrink(1);
                            return stack;
                        }
                        return super.execute(source, stack);
                    }
                };
                DispenserBlock.registerBehavior(Items.CLAY_BALL, behaviour);
                DispenserBlock.registerBehavior(Items.SLIME_BALL, behaviour);
                Item sludge = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "nether_sludge"));
                if (sludge != null && sludge != Items.AIR) DispenserBlock.registerBehavior(sludge, behaviour);
            });
        }
    }
}
