package io.github.neworangecatfish.btcf.create;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Config of the Create side ({@code btcf-create.toml}). Registered only when Create is installed. */
public final class CreateConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue DYNAMO_EFFICIENCY;
    private static final ForgeConfigSpec.IntValue MAX_WATER_WHEELS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DYNAMO_EFFICIENCY = b.comment("Kinetic dynamo efficiency in percent: how much of the stress it takes comes out as Forge Energy.",
                "256 stress units (one water wheel) at 50 percent (the default and the cap) give about 51 FE a tick, two basic Mekanism machines. (The key got a new name when the default went from 20 to 50, so old files do not keep 20.) Several dynamos on one Create network share a falling curve, see CreateNumbers.")
                .defineInRange("dynamo-efficiency-percent-v2", CreateNumbers.EFFICIENCY_DEFAULT, CreateNumbers.EFFICIENCY_MIN, CreateNumbers.EFFICIENCY_MAX);
        MAX_WATER_WHEELS = b.comment("Most water wheels (small and large count one each) on one chain of connected Create blocks. A Create block placed so that the chain goes over this breaks and drops as an item, like BTW's three axles before a gear box. Checked once when the block is placed, never per tick.")
                .defineInRange("max-water-wheels-per-network", CreateNumbers.WATER_WHEELS_DEFAULT, CreateNumbers.WATER_WHEELS_MIN, CreateNumbers.WATER_WHEELS_MAX);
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

    /** The water wheel cap, 1 to 100 (default 10, also before the config is loaded). */
    public static int maxWaterWheelsPerNetwork() {
        return SPEC.isLoaded() ? CreateNumbers.clampWheelCap(MAX_WATER_WHEELS.get()) : CreateNumbers.WATER_WHEELS_DEFAULT;
    }
}
