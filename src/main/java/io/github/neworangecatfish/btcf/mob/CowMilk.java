package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.IntUnaryOperator;

/**
 * BTW cow milk (CowEntity patch, read): a fully fed adult cow collects milk for 24000 ticks (and gets hungrier a tick faster while it
 * does), then holds it. Only a cow holding milk gives it to a bucket, and a bucket on a cow without milk does nothing (vanilla would
 * give milk every time). A hurt cow squirts its milk away (not mooshrooms). Turning famished empties the udder. A new adult cow starts
 * with a random count, holding milk at once when that reaches 24000. Nightmare Mode: 4000 to 6000 ticks instead of 24000.
 * State is in the entity's persistent data.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CowMilk {
    private CowMilk() {}

    public static final int MILK_PERIOD = 24000;
    public static final int SPAWN_COUNT_BOUND = 30001;
    public static final String GOT = "btcf_got_milk";
    public static final String COUNT = "btcf_milk_count";

    public static boolean gotMilk(Cow cow) {
        return cow.getPersistentData().getBoolean(GOT);
    }

    public static int count(Cow cow) {
        return cow.getPersistentData().getInt(COUNT);
    }

    public static void setGotMilk(Cow cow, boolean got) {
        if (gotMilk(cow) != got) {
            cow.getPersistentData().putBoolean(GOT, got);
            MobNetwork.sendMilk(cow, got);
        }
    }

    public static void setCount(Cow cow, int count) {
        cow.getPersistentData().putInt(COUNT, count);
    }

    /** Pure: the count a new adult cow starts with and whether it already holds milk. Returns {count, got}. */
    public static int[] spawnState(IntUnaryOperator rng) {
        int c = rng.applyAsInt(SPAWN_COUNT_BOUND);
        return c >= MILK_PERIOD ? new int[] {0, 1} : new int[] {c, 0};
    }

    /** Gives a new adult cow its starting milk state. */
    public static void init(Cow cow) {
        if (cow.isBaby()) {
            return;
        }
        int[] s = spawnState(cow.getRandom()::nextInt);
        setCount(cow, s[0]);
        setGotMilk(cow, s[1] == 1);
    }

    /** One tick for a cow whose hunger just ticked. Returns true when it collected a tick of milk (it costs one more hunger tick). */
    public static boolean tick(Cow cow, AnimalHunger hunger) {
        if (gotMilk(cow) || !hunger.isFullyFed() || cow.isBaby()) {
            return false;
        }
        int n = count(cow) + 1;
        int period = io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                ? io.github.neworangecatfish.btcf.core.nightmare.AnimalNightmareRules.milkPeriod(cow.getRandom().nextInt(2000))
                : MILK_PERIOD;
        if (n >= period) {
            setGotMilk(cow, true);
            setCount(cow, 0);
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(cow.level(), io.github.neworangecatfish.btcf.fx.BtcfFx.COW_REGEN_MILK, cow.blockPosition().above(), 0);
        } else {
            setCount(cow, n);
        }
        hunger.drainOne();
        return true;
    }

    /** Becoming famished empties the udder and the count. */
    public static void onFamished(Cow cow) {
        setGotMilk(cow, false);
        setCount(cow, 0);
    }

    /**
     * BTW CowEntity.squirtMilk: the milk goes into a placed empty bucket at the cow's feet (making it a bucket of milk), or onto
     * the ground as a milk puddle when that block is free.
     */
    public static void spill(Cow cow) {
        if (!(cow.level() instanceof ServerLevel level)) {
            return;
        }
        net.minecraft.core.BlockPos pos = cow.blockPosition();
        net.minecraft.world.level.block.state.BlockState at = level.getBlockState(pos);
        net.minecraft.world.level.block.Block bucket = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "placed_bucket"));
        net.minecraft.world.level.block.Block milkBucket = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "placed_milk_bucket"));
        if (bucket != null && at.is(bucket) && milkBucket != null) {
            level.setBlockAndUpdate(pos, milkBucket.defaultBlockState());
        } else if (at.isAir() || (at.canBeReplaced() && at.getFluidState().isEmpty())) {
            level.setBlockAndUpdate(pos, BtcfMobs.milkPuddle().defaultBlockState());
        }
    }

    /** What happens when a cow with milk is pushed down by a piston: the milk squirts out (BTW moveEntityByPiston, direction down). */
    public static void pistonSquirt(Cow cow) {
        if (gotMilk(cow) && !(cow instanceof MushroomCow)) {
            squirt(cow);
        }
    }

    public static void squirt(Cow cow) {
        setGotMilk(cow, false);
        spill(cow);
        if (cow.level() instanceof ServerLevel level) {
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.COW_MILKING, cow.getX(), cow.getY() + 0.5, cow.getZ(), 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void bucket(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Cow cow) || cow.isBaby()) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (!held.is(Items.BUCKET)) {
            return;
        }
        Player player = event.getEntity();
        if (cow instanceof MushroomCow && !io.github.neworangecatfish.btcf.core.nightmare.ToggleRules.mooshroomMilkable(io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled())) {
            // Nightmare Mode: a mooshroom cannot be milked (nothing happens, and vanilla's milk bucket is cancelled too)
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide()) {
            return;   // cancel on the client too, or vanilla Cow.mobInteract swaps in a milk bucket that the server never gives
        }
        if (!gotMilk(cow)) {
            if (MobRules.incorrectMilkingStartlesCows()) {
                cow.setLastHurtByMob(player);
            }
            return;
        }
        cow.setLastHurtByMob(player);
        setGotMilk(cow, false);
        cow.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
        // Nightmare Mode: an eclipsed cow gives blood milk
        ItemStack milk = new ItemStack(io.github.neworangecatfish.btcf.nightmare.EclipseBeasts.eclipsed(cow)
                ? io.github.neworangecatfish.btcf.nightmare.NightmareItems.BLOOD_MILK.get() : Items.MILK_BUCKET);
        if (player.getAbilities().instabuild) {
            return;
        }
        if (held.getCount() == 1) {
            player.setItemInHand(event.getHand() == null ? InteractionHand.MAIN_HAND : event.getHand(), milk);
        } else {
            held.shrink(1);
            if (!player.getInventory().add(milk)) {
                player.drop(milk, false);
            }
        }
    }

    @SubscribeEvent
    public static void piston(net.minecraftforge.event.level.PistonEvent.Pre event) {
        if (event.getPistonMoveType() != net.minecraftforge.event.level.PistonEvent.PistonMoveType.EXTEND
                || event.getDirection() != net.minecraft.core.Direction.DOWN || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        net.minecraft.core.BlockPos target = event.getPos().below();
        for (Cow cow : level.getEntitiesOfClass(Cow.class, new net.minecraft.world.phys.AABB(target))) {
            pistonSquirt(cow);
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Cow cow && !(cow instanceof MushroomCow) && !cow.level().isClientSide()
                && event.getSource().getEntity() != null && gotMilk(cow)) {
            squirt(cow);
        }
    }
}
