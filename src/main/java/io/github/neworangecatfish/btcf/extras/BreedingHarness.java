package io.github.neworangecatfish.btcf.extras;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW breeding harness (AnimalEntity and BreedingHarnessItem): put it on an adult cow, pig or sheep (a sheep is sheared by it)
 * and the animal stands still. Two harnessed animals whose boxes touch hurt each other (1 damage), so the harness is a way to
 * pen animals in a stall. The harness drops when the animal dies. Saved in the entity's persistent data.
 * (BTW CE 3.1.1, CC BY 4.0). Not ported: the child spawning halfway between the parents, the grazing animation change.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BreedingHarness {
    private BreedingHarness() {}

    public static final String KEY = "BtcfBreedingHarness";

    public static boolean isWearing(net.minecraft.world.entity.Entity e) {
        return e.getPersistentData().getBoolean(KEY);
    }

    public static boolean canWear(Animal a) {
        return (a instanceof Cow || a instanceof Pig || a instanceof Sheep) && !a.isBaby() && !isWearing(a);
    }

    /** Puts a harness on the animal. Returns false when it cannot wear one. */
    public static boolean putOn(Animal a) {
        if (!canWear(a)) return false;
        if (a instanceof Sheep s && !a.level().isClientSide) s.setSheared(true);
        if (!a.level().isClientSide) a.getPersistentData().putBoolean(KEY, true);
        return true;
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract e) {
        ItemStack held = e.getItemStack();
        if (e.getHand() != InteractionHand.MAIN_HAND || held.isEmpty() || held.getItem() != BtcfItems.get("breeding_harness")) return;
        if (!(e.getTarget() instanceof Animal animal) || !canWear(animal)) return;
        Player player = e.getEntity();
        if (putOn(animal) && !player.level().isClientSide) {
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        e.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        e.setCanceled(true);
    }

    /** A harnessed animal does not walk, and it hurts a harnessed animal it overlaps. */
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Animal a) || a.level().isClientSide || !isWearing(a)) return;
        a.getNavigation().stop();
        a.xxa = 0.0F;
        a.zza = 0.0F;
        a.setDeltaMovement(0.0, a.getDeltaMovement().y, 0.0);
        if (a.isAlive()) {
            for (Animal other : a.level().getEntitiesOfClass(Animal.class, a.getBoundingBox().inflate(0.1))) {
                if (other != a && other.isAlive() && isWearing(other)) {
                    a.hurt(a.damageSources().cramming(), 1.0F);
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Animal a && isWearing(a) && !a.level().isClientSide) {
            e.getDrops().add(new ItemEntity(a.level(), a.getX(), a.getY(), a.getZ(), new ItemStack(BtcfItems.get("breeding_harness"))));
        }
    }
}
