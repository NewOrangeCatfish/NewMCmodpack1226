package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.hunger.ExhaustionRules;
import io.github.neworangecatfish.btcf.core.nightmare.DamageHunger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode: some damage sources drain the hunger bar (fall, plain damage, fire, gloom, saw) and the saw ignores armour
 * (Nightmare Mode 1.1.6 NMInitializer.miscInit, MIT; new code). The armour part is a second damage type, {@code btcf:saw_unblockable},
 * listed in {@code minecraft:bypasses_armor}; {@link #sawSource} picks it while Nightmare Mode is on. The source also drains the
 * hunger bar on a squid head crab; head crabs sit on animals only here, so that part has nothing to act on.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareDamage {
    private NightmareDamage() {}

    public static final ResourceKey<DamageType> SAW_UNBLOCKABLE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "saw_unblockable"));

    /** The damage source for a saw blade: armour is ignored while Nightmare Mode is on. */
    public static DamageSource sawSource(Level level, ResourceKey<DamageType> plain) {
        ResourceKey<DamageType> key = NightmareState.enabled() && plain.location().getPath().equals("saw") ? SAW_UNBLOCKABLE : plain;
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    @SubscribeEvent
    public static void drain(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || e.getAmount() <= 0.0F || !NightmareState.enabled()) {
            return;
        }
        applyDrain(player, e.getSource());
    }

    /** Public so a GameTest can call it with a mock player. */
    public static float applyDrain(net.minecraft.world.entity.player.Player player, DamageSource source) {
        String id = source.typeHolder().unwrapKey().map(k -> k.location().toString()).orElse("");
        if (id.equals(SAW_UNBLOCKABLE.location().toString())) {
            id = "btcf:saw";
        }
        // The game charges the type's own exhaustion and PlayerRules tops it up to BTW's; only the rest is added here.
        float extra = DamageHunger.extra(id, source.getFoodExhaustion() * ExhaustionRules.DAMAGE_FACTOR);
        if (extra > 0.0F) {
            player.causeFoodExhaustion(extra);
        }
        return extra;
    }
}
