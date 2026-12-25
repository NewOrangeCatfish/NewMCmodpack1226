package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's blasting oil is unstable: a dropped stack goes off when anything damages it or when it lands from more than
 * 3 blocks, and a player who is hurt while carrying it is killed by the explosion of everything explosive they carry.
 * Behaviour and numbers of BTW CE 3.1.1's patched ItemEntity and PlayerEntity (CC BY 4.0, specification).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BlastingOil {
    private BlastingOil() {}

    public static final float SAFE_FALL = 3.0F;
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(BtcfInfo.MOD_ID, "blasting_oil"));

    public static boolean isOil(ItemStack stack) {
        return !stack.isEmpty() && stack.is(BtcfItems.get("blasting_oil"));
    }

    /** A dropped stack: 1.5 for one item, 4.0 for a full stack of 64. */
    public static float stackPower(int count) {
        return 1.5F + (count - 1) * 2.5F / 63.0F;
    }

    public static void detonate(ItemEntity entity) {
        int count = entity.getItem().getCount();
        entity.discard();
        if (count > 0) {
            entity.level().explode(null, entity.getX(), entity.getY(), entity.getZ(), stackPower(count), Level.ExplosionInteraction.TNT);
        }
    }

    /** What the carried explosives are worth: 10/64 each for hellfire dust, gunpowder and oil, plus TNT; 1.5 to 10. */
    public static float carriedPower(Inventory inv) {
        float power = (count(inv, BtcfItems.get("hellfire_dust")) + count(inv, Items.GUNPOWDER) + count(inv, BtcfItems.get("blasting_oil")))
                * 10.0F / 64.0F;
        int tnt = count(inv, Items.TNT);
        if (tnt > 0) {
            power = Math.max(power, 4.0F) + tnt;
        }
        return Math.min(Math.max(power, 1.5F), 10.0F);
    }

    private static int count(Inventory inv, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    /**
     * Players already killed here. The hurt() that raised the event sees no health left and calls die() again with the
     * original damage, which would announce and count the death twice, so that second death is cancelled.
     */
    private static final Set<ServerPlayer> BLOWN_UP = Collections.newSetFromMap(new WeakHashMap<>());

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSecondDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DAMAGE) && BLOWN_UP.remove(p)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0.0F || p.fireImmune() || p.getAbilities().invulnerable
                || count(p.getInventory(), BtcfItems.get("blasting_oil")) == 0) {
            return;
        }
        float power = carriedPower(p.getInventory());
        p.getInventory().clearContent(); // BTW empties the whole inventory: nothing is dropped
        e.setCanceled(true);
        DamageSource source = new DamageSource(p.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
        p.getCombatTracker().recordDamage(source, p.getHealth());
        p.setHealth(0.0F);
        p.die(source);
        BLOWN_UP.add(p);
        p.level().explode(null, p.getX(), p.getY(), p.getZ(), power, Level.ExplosionInteraction.TNT);
    }
}
