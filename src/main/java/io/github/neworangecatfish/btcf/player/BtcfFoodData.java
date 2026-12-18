package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameRules;

/**
 * The player's food data replaced by BTW's rules: food 0 to 60, fat burning, 400-tick regeneration.
 * It still is a {@link FoodData}, so other mods and the vanilla packets keep working: the vanilla
 * food level they see is the BTW level divided by 3 (rounded up). State lives in {@link BtcfPlayerData}.
 */
public class BtcfFoodData extends FoodData {
    /** Vanilla item saturation modifiers are on a 0.6-ish scale; BTW's per-item values (E4 data) are not mapped yet. */
    private static final float VANILLA_SATURATION_SCALE = 2.0f;

    private final BtcfPlayerData data;
    private int lastFoodLevel = 20;

    public BtcfFoodData(BtcfPlayerData data) {
        this.data = data;
        this.lastFoodLevel = data.hunger.vanillaFoodLevel();
    }

    public HungerModel model() {
        return data.hunger;
    }

    @Override
    public void eat(int nutrition, float saturationModifier) {
        data.hunger.eat(nutrition * HungerModel.POINTS_PER_SHANK, saturationModifier * VANILLA_SATURATION_SCALE);
    }

    @Override
    public void tick(Player player) {
        lastFoodLevel = data.hunger.vanillaFoodLevel();
        if (player.level().isClientSide) {
            return;
        }
        DifficultyMode mode = DifficultyData.current(player.level().getServer());
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        boolean regen = player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        HungerModel.Result r = data.hunger.tick(new HungerModel.Input(peaceful, regen, player.getHealth(),
                player.getMaxHealth(), mode.getDouble(DifficultyMode.HEALTH_REGEN_DELAY_MULTIPLIER),
                !player.getAbilities().invulnerable));
        if (r.heal() > 0f) {
            player.heal(r.heal());
        }
        if (r.starveDamage() > 0f) {
            player.hurt(player.damageSources().starve(), r.starveDamage());
        }
    }

    /** The vanilla save tags are still written (in vanilla scale) so a world stays readable without the mod. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        // The truth is in the capability; nothing to read here.
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("foodLevel", data.hunger.vanillaFoodLevel());
        tag.putInt("foodTickTimer", data.hunger.regenTimer());
        tag.putFloat("foodSaturationLevel", Math.min(data.hunger.saturation(), data.hunger.vanillaFoodLevel()));
        tag.putFloat("foodExhaustionLevel", data.hunger.exhaustion());
    }

    @Override
    public int getFoodLevel() {
        return data.hunger.vanillaFoodLevel();
    }

    @Override
    public int getLastFoodLevel() {
        return lastFoodLevel;
    }

    @Override
    public boolean needsFood() {
        return data.hunger.needsFood();
    }

    @Override
    public void addExhaustion(float amount) {
        data.hunger.addExhaustion(amount);
    }

    @Override
    public float getExhaustionLevel() {
        return data.hunger.exhaustion();
    }

    @Override
    public float getSaturationLevel() {
        return data.hunger.saturation();
    }

    /** Vanilla scale in, BTW scale stored. */
    @Override
    public void setFoodLevel(int shanks) {
        data.hunger.setFood(shanks * HungerModel.POINTS_PER_SHANK);
    }

    @Override
    public void setSaturation(float saturation) {
        data.hunger.setSaturation(saturation);
    }

    @Override
    public void setExhaustion(float exhaustion) {
        data.hunger.setExhaustion(exhaustion);
    }
}
