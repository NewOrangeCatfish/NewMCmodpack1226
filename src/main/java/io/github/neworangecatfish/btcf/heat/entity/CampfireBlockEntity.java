package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.Containers;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.logic.CampfireState;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Campfire logic (data/machines.json "campfire"): burn countdown, fuel x8 x2, large fire burns twice as fast, one
 * held item that cooks in 2400 ticks (BTW 4800, halved) at medium or large, burns after 1200 ticks at large, 5% fire spread per tick at
 * medium and above, 1% rain extinguish per tick.
 */
public class CampfireBlockEntity extends BlockEntity {
    public static final double SPREAD_CHANCE = 0.05;
    public static final double RAIN_CHANCE = 0.01;

    private final CampfireState fire = new CampfireState();
    private ItemStack held = ItemStack.EMPTY;
    private ItemStack spit = ItemStack.EMPTY;
    private int cookTicks;
    private int burnTicks;

    public CampfireBlockEntity(BlockPos pos, BlockState state) {
        super(HeatRegistry.CAMPFIRE_BE.get(), pos, state);
    }

    public CampfireState fire() { return fire; }
    public ItemStack held() { return held; }
    public int cookTicks() { return cookTicks; }
    public ItemStack spit() { return spit; }

    /** Puts a spit on the fire or takes it off; the block state shows it. */
    public void setSpit(ItemStack s) {
        spit = s;
        setChanged();
        if (level == null) return;
        BlockState st = getBlockState();
        if (st.getBlock() instanceof CampfireBlock && st.getValue(CampfireBlock.SPIT) == s.isEmpty()) {
            level.setBlock(worldPosition, st.setValue(CampfireBlock.SPIT, !s.isEmpty()), 3);
        }
    }

    public void setHeld(ItemStack s) { held = s; cookTicks = 0; burnTicks = 0; setChanged(); sendHeld(); }

    /** The stack last sent to clients (the renderer draws it on the spit). */
    private ItemStack sentHeld = ItemStack.EMPTY;

    private void syncHeld() {
        if (!ItemStack.matches(held, sentHeld)) sendHeld();
    }

    /**
     * Sent on every change by hand, even if it matches the last broadcast: a client may have the food from the chunk itself (a world
     * loaded while time is frozen, before the first tick), and would keep drawing it.
     */
    private void sendHeld() {
        if (level == null || level.isClientSide) return;
        sentHeld = held.copy();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag() {
        // never an empty tag: the game drops an empty one, and a client would keep drawing food that has been taken off
        CompoundTag tag = new CompoundTag();
        tag.put("Held", held.save(new CompoundTag()));
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** Right click: lighter lights it, fuel feeds it, a cookable item is put on it, an empty hand takes it back. */
    /**
     * BTW {@code getCanBeFedDirectlyIntoCampfire} / {@code getCampfireBurnTime}: logs (LogBlockItem returns 0, BloodWoodLogBlockItem
     * too) and the half-made wicker piece, wicker weaving, knitting and knitting needles are no campfire fuel, whatever their
     * furnace burn time is. (read)
     */
    public static boolean canBeFedDirectly(ItemStack in) {
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(in.getItem());
        if (id == null) return true;
        String path = id.getPath();
        if (id.getNamespace().equals("minecraft")) {
            return !(path.equals("oak_log") || path.equals("spruce_log") || path.equals("birch_log") || path.equals("jungle_log"));
        }
        return !(path.equals("blood_wood_log") || path.equals("wicker_pane") || path.equals("wicker_weaving")
                || path.equals("knitting") || path.equals("knitting_needles"));
    }

    public boolean interact(Player player, InteractionHand hand) {
        ItemStack in = player.getItemInHand(hand);
        if ((in.is(Items.FLINT_AND_STEEL) || in.is(Items.FIRE_CHARGE)) && !fire.lit() && !rainedOn()) {
            ignite();
            if (in.is(Items.FLINT_AND_STEEL)) in.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand)); else in.shrink(1);
            return true;
        }
        // BTW CampfireBlock.onActivated (CC BY 4.0, rules only): first the spit, then the food on it, then fuel.
        if (spit.isEmpty()) {
            if (isSpitStick(in)) {
                setSpit(in.split(1));
                return true;
            }
        } else if (held.isEmpty()) {
            if (isCookable(in)) {
                if (spit.getDamageValue() == 0) {
                    setHeld(in.split(1));
                } else {
                    breakSpit(in);
                }
                return true;
            }
        } else if (ItemStack.isSameItemSameTags(held, in) && in.getCount() < in.getMaxStackSize()) {
            in.grow(1);
            setHeld(ItemStack.EMPTY);
            return true;
        }
        // BTW: fuel goes in only while the fire burns or smoulders. On a fresh or dead fire the click must fall
        // through to the item, or a fire starter (which has a burn time) is eaten instead of lighting it. (read)
        boolean takesFuel = (fire.lit() || fire.smoulder() > 0) && canBeFedDirectly(in);
        int vanilla = takesFuel ? ForgeHooks.getBurnTime(in, null) : 0;
        if (vanilla > 0) {
            addFuel(vanilla);
            in.shrink(1);
            return true;
        }
        if (in.isEmpty()) {
            if (!held.isEmpty()) {
                player.setItemInHand(hand, held);
                setHeld(ItemStack.EMPTY);
                return true;
            }
            if (!spit.isEmpty()) {
                player.setItemInHand(hand, spit);
                setSpit(ItemStack.EMPTY);
                return true;
            }
        }
        return false;
    }

    private static boolean isSpitStick(ItemStack stack) {
        return !stack.isEmpty() && stack.is(BtcfItems.get("pointy_stick"));
    }

    private boolean isCookable(ItemStack stack) {
        return !stack.isEmpty() && level != null && HeatRecipes.findCampfire(level, stack).isPresent();
    }

    /** A worn stick snaps under the food: the stick is gone and the food falls off with a puff of saw dust. */
    private void breakSpit(ItemStack food) {
        setSpit(ItemStack.EMPTY);
        if (level == null) return;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 0.75, z = worldPosition.getZ() + 0.5;
        Containers.dropItemStack(level, x, y, z, food.split(1));
        Containers.dropItemStack(level, x, y, z, new ItemStack(io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST.get()));
        level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    /** BTW: a campfire cannot be lit while rain falls on it. */
    public boolean rainedOn() {
        return level != null && level.isRainingAt(worldPosition.above());
    }

    public void ignite() {
        fire.ignite();
        refreshState();
    }

    /** @param vanillaBurn the vanilla burn time of one fuel item (not yet multiplied) */
    public void addFuel(int vanillaBurn) {
        fire.addFuel(HeatMath.campfireFuelAdd(vanillaBurn));
        refreshState();
    }

    public void refreshState() {
        if (level == null) return;
        BlockState st = getBlockState();
        if (st.getBlock() instanceof CampfireBlock && st.getValue(CampfireBlock.LEVEL) != fire.level()) {
            // the level only ever changes on a fire that has been lit
            level.setBlock(worldPosition, st.setValue(CampfireBlock.LEVEL, fire.level()).setValue(CampfireBlock.BURNED, true), 3);
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Lit", fire.lit());
        tag.putInt("Burn", fire.burn());
        tag.putInt("SinceLit", fire.sinceLit());
        tag.putInt("Smoulder", fire.smoulder());
        tag.putInt("CookTicks", cookTicks);
        tag.putInt("BurnTicks", burnTicks);
        if (!held.isEmpty()) tag.put("Held", held.save(new CompoundTag()));
        if (!spit.isEmpty()) tag.put("Spit", spit.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fire.load(tag.getBoolean("Lit"), tag.getInt("Burn"), tag.getInt("SinceLit"), tag.getInt("Smoulder"));
        cookTicks = tag.getInt("CookTicks");
        burnTicks = tag.getInt("BurnTicks");
        held = tag.contains("Held") ? ItemStack.of(tag.getCompound("Held")) : ItemStack.EMPTY;
        spit = tag.contains("Spit") ? ItemStack.of(tag.getCompound("Spit")) : ItemStack.EMPTY;
    }

    /** Trodden on: the flames go out at once, without smouldering. */
    public void stampOut() {
        if (level == null || fire.level() == 0) return;
        fire.extinguish(false);
        cookTicks = 0;
        burnTicks = 0;
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.0F);
        refreshState();
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CampfireBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.tickOnce(sl, pos);
    }

    /** One tick of the whole campfire. Public so GameTests can run it. */
    public void tickOnce(ServerLevel sl, BlockPos pos) {
        int before = fire.level();
        if ((fire.lit() || fire.smoulder() > 0) && sl.isRainingAt(pos.above()) && sl.random.nextDouble() < RAIN_CHANCE) {
            fire.douse(); // rain puts out the flames and the embers (BTW extinguishFire(false))
            cookTicks = 0;
            burnTicks = 0;
            sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.0F);
        }
        burnItemsLyingInIt(sl, pos);
        fire.tick();
        if (fire.level() >= 2 && sl.random.nextDouble() < SPREAD_CHANCE) trySpread(sl, pos);
        tickCooking(sl);
        syncHeld();
        if (fire.level() != before) refreshState();
        if (sl.getGameTime() % 40 == 0) setChanged();
    }

    /** BTW: anything the campfire takes as fuel that falls into a burning or smouldering one is burned, the whole stack. */
    private void burnItemsLyingInIt(ServerLevel sl, BlockPos pos) {
        if (!fire.lit() && fire.smoulder() <= 0) return;
        for (ItemEntity entity : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos), ItemEntity::isAlive)) {
            ItemStack stack = entity.getItem();
            int burn = canBeFedDirectly(stack) ? ForgeHooks.getBurnTime(stack, null) : 0;
            if (burn <= 0) continue;
            addFuel(burn * stack.getCount());
            entity.discard();
        }
    }

    /** Cooking and burning run side by side (BTW): cook at medium+, burn any non-burned item at large. */
    private void tickCooking(ServerLevel sl) {
        if (held.isEmpty() || !fire.lit()) {
            cookTicks = 0;
            burnTicks = 0;
            return;
        }
        if (fire.level() >= 2) {
            if (HeatRecipes.findCampfire(sl, held).isPresent()) {
                if (++cookTicks >= CampfireState.COOK_TICKS) {
                    held = HeatRecipes.findCampfire(sl, held).get();
                    cookTicks = 0;
                }
            } else {
                cookTicks = 0;
            }
        }
        if (fire.level() == 3) {
            Item burned = burnedMeat();
            if (burned != null && held.getItem() != burned && ++burnTicks >= CampfireState.FOOD_BURN_TICKS) {
                held = new ItemStack(burned, held.getCount());
                burnTicks = 0;
                cookTicks = 0;
            }
        }
    }

    private static Item burnedMeat() {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "burned_meat"));
        return (i == null || i == Items.AIR) ? null : i;
    }

    /** Medium and large fire may set a flammable neighbour alight (placing fire in an air block beside it). */
    private void trySpread(ServerLevel sl, BlockPos pos) {
        Direction d = Direction.getRandom(sl.random);
        BlockPos target = pos.relative(d);
        if (!sl.isEmptyBlock(target)) return;
        for (Direction n : Direction.values()) {
            BlockPos np = target.relative(n);
            if (np.equals(pos)) continue;
            if (sl.getBlockState(np).isFlammable(sl, np, n.getOpposite())) {
                sl.setBlock(target, Blocks.FIRE.defaultBlockState(), 3);
                return;
            }
        }
    }
}
