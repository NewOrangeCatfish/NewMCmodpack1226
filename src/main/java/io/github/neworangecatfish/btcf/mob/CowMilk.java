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
 * with a random count, holding milk at once when that reaches 24000. State is in the entity's persistent data.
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
        if (n >= MILK_PERIOD) {
            setGotMilk(cow, true);
            setCount(cow, 0);
            cow.level().levelEvent(2253, cow.blockPosition().above(), 0);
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

    public static void squirt(Cow cow) {
        setGotMilk(cow, false);
        if (cow.level() instanceof ServerLevel level) {
            level.playSound(null, cow.blockPosition(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.6F);
            level.sendParticles(ParticleTypes.SPLASH, cow.getX(), cow.getY() + 0.8, cow.getZ(), 20, 0.4, 0.3, 0.4, 0.1);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void bucket(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Cow cow) || cow.isBaby()) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (!held.is(Items.BUCKET)) {
            return;
        }
        Player player = event.getEntity();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!gotMilk(cow)) {
            if (MobRules.incorrectMilkingStartlesCows()) {
                cow.setLastHurtByMob(player);
            }
            return;
        }
        cow.setLastHurtByMob(player);
        setGotMilk(cow, false);
        cow.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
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
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Cow cow && !(cow instanceof MushroomCow) && !cow.level().isClientSide()
                && event.getSource().getEntity() != null && gotMilk(cow)) {
            squirt(cow);
        }
    }
}
