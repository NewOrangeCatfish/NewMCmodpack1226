package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.mea.DriedCrystal;
import io.github.neworangecatfish.btcf.mea.MeaCrystals;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** M.E.A.'s dried End crystals: the state on the crystal. The rules are in {@link MeaCrystals}. */
@Mixin(EndCrystal.class)
public abstract class EndCrystalMixin extends Entity implements DriedCrystal {
    @Unique
    private static final EntityDataAccessor<Boolean> btcf$DRIED = SynchedEntityData.defineId(EndCrystal.class, EntityDataSerializers.BOOLEAN);
    @Unique
    private int btcf$chargeTicks;
    @Unique
    private EndCrystal btcf$chargingCrystal;

    private EndCrystalMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void btcf$defineDried(CallbackInfo ci) {
        this.getEntityData().define(btcf$DRIED, false);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void btcf$dryInstead(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        Boolean result = MeaCrystals.onHurt((EndCrystal) (Object) this, source);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void btcf$tickDried(CallbackInfo ci) {
        if (btcf$isDried() && level() instanceof ServerLevel level) {
            EndCrystal self = (EndCrystal) (Object) this;
            self.time++;
            MeaCrystals.tickDried(level, self);
            ci.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void btcf$save(CompoundTag tag, CallbackInfo ci) {
        if (btcf$isDried()) {
            tag.putBoolean("btcf_dried", true);
            tag.putInt("btcf_dried_charge", btcf$chargeTicks);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void btcf$load(CompoundTag tag, CallbackInfo ci) {
        btcf$setDried(tag.getBoolean("btcf_dried"));
        btcf$chargeTicks = tag.getInt("btcf_dried_charge");
    }

    @Override
    public boolean btcf$isDried() {
        return getEntityData().get(btcf$DRIED);
    }

    @Override
    public void btcf$setDried(boolean dried) {
        getEntityData().set(btcf$DRIED, dried);
    }

    @Override
    public int btcf$charge() {
        return btcf$chargeTicks;
    }

    @Override
    public void btcf$setCharge(int ticks) {
        btcf$chargeTicks = ticks;
    }

    @Override
    public EndCrystal btcf$charger() {
        return btcf$chargingCrystal;
    }

    @Override
    public void btcf$setCharger(EndCrystal crystal) {
        btcf$chargingCrystal = crystal;
    }
}
