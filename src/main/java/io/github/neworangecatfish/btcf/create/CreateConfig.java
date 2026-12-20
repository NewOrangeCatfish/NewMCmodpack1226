package io.github.neworangecatfish.btcf.create;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Config of the Create side ({@code btcf-create.toml}). Registered only when Create is installed. */
public final class CreateConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue DYNAMO_EFFICIENCY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DYNAMO_EFFICIENCY = b.comment("Kinetic dynamo efficiency in percent: how much of the stress it takes comes out as Forge Energy.",
                "256 stress units (one water wheel) at 50 percent (the default and the cap) give about 51 FE a tick, two basic Mekanism machines. An older config file that says 20 keeps 20.")
                .defineInRange("dynamo-efficiency-percent", CreateNumbers.EFFICIENCY_DEFAULT, CreateNumbers.EFFICIENCY_MIN, CreateNumbers.EFFICIENCY_MAX);
        SPEC = b.build();
    }

    private CreateConfig() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, "btcf-create.toml");
    }

    /** Efficiency in percent, 5 to 50. The default before the config is loaded. */
    public static int dynamoEfficiencyPercent() {
        return SPEC.isLoaded() ? CreateNumbers.clampEfficiency(DYNAMO_EFFICIENCY.get()) : CreateNumbers.EFFICIENCY_DEFAULT;
    }
}
