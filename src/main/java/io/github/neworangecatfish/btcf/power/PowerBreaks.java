package io.github.neworangecatfish.btcf.power;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/** What the machines drop when the network breaks them. Item ids that another thread registers are looked up by name. */
public final class PowerBreaks {
    private PowerBreaks() {}

    /** An item of this mod by registry name, or {@link Items#AIR} when it is not registered (yet). */
    public static Item modItem(String name) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, name));
        return i == null ? Items.AIR : i;
    }

    public static void drop(Level level, BlockPos pos, Item item, int count) {
        if (item == Items.AIR || count <= 0 || level.isClientSide) return;
        ItemStack stack = new ItemStack(item, count);
        ItemEntity e = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        e.setDefaultPickUpDelay();
        level.addFreshEntity(e);
    }

    /** BTW drops stone pieces one by one, each with a 75% chance. */
    public static void stonePieces(Level level, BlockPos pos, int tries) {
        int n = 0;
        for (int i = 0; i < tries; i++) {
            if (level.random.nextFloat() < 0.75f) n++;
        }
        drop(level, pos, modItem("stone_piece"), n);
    }

    /**
     * BTW: an overpowered device does not drop itself, it breaks apart with a bang. The caller drops the parts. What was
     * stored inside still falls out.
     */
    public static void explodeDevice(Level level, BlockPos pos) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MECHANICAL_DEVICE_EXPLODE, pos, 0); // BTW effect 2235
        level.destroyBlock(pos, false);
    }

    /** An overloaded axle breaks into 4 hemp fibres and 2 saw dust, always (power.json axle.break_drops_each). */
    public static void breakAxle(Level level, BlockPos pos) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MECHANICAL_DEVICE_EXPLODE, pos, 0); // BTW effect 2235
        level.destroyBlock(pos, false);
        drop(level, pos, PowerRegistry.HEMP_FIBERS.get(), 4);
        drop(level, pos, PowerRegistry.SAW_DUST.get(), 2);
    }

    /** A broken gear box or clutch: 2 sticks, 3 saw dust, 2 gears (clutch also 2 gold nuggets). */
    public static void breakGearBox(Level level, BlockPos pos, boolean clutch) {
        level.destroyBlock(pos, false);
        drop(level, pos, Items.STICK, 2);
        drop(level, pos, PowerRegistry.SAW_DUST.get(), 3);
        drop(level, pos, PowerRegistry.GEAR.get(), 2);
        if (clutch) drop(level, pos, Items.GOLD_NUGGET, 2);
    }
}
