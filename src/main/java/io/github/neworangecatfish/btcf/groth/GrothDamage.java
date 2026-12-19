package io.github.neworangecatfish.btcf.groth;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/** BTW damage sources fcGroth ("became one with the Groth") and fcGrothSpores ("succumbed to the Groth menace"). */
public final class GrothDamage {
    private GrothDamage() {}

    public static final ResourceKey<DamageType> GROTH = key("groth");
    public static final ResourceKey<DamageType> GROTH_SPORES = key("groth_spores");

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, path));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }
}
