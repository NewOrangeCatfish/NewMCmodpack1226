package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.food.FoodTable;
import io.github.neworangecatfish.btcf.core.hunger.HungerModel;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareFoodRules;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.food.FoodRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The player's food data replaced by BTW's rules: food 0 to 60, fat burning, 400-tick regeneration.
 * It still is a {@link FoodData}, so other mods and the vanilla packets keep working: the vanilla
 * food level they see is the BTW level divided by 3 (rounded up). State lives in {@link BtcfPlayerData}.
 */
public class BtcfFoodData extends FoodData {
    private final BtcfPlayerData data;
    private int lastFoodLevel = 20;
    /** Effort since the last cue to the client, whose hunger bar twitches for it. */
    private boolean effort;
    private int cueWait;

    public BtcfFoodData(BtcfPlayerData data) {
        this.data = data;
        this.lastFoodLevel = data.hunger.vanillaFoodLevel();
    }

    public HungerModel model() {
        return data.hunger;
    }

    /**
     * Foods with a BTW value (every BTW food, and the vanilla foods BTW redefines) use their own points and
     * saturation; any other food (other mods, vanilla foods BTW has no entry for) gives vanilla nutrition times 3
     * points and its own saturation modifier. Saturation only comes from food that does not fit (see HungerModel.eat).
     */
    @Override
    public void eat(Item item, ItemStack stack) {
        FoodTable.Food f = FoodRules.lookup(item);
        if (f != null) {
            data.hunger.eat(NightmareFoodRules.points(String.valueOf(ForgeRegistries.ITEMS.getKey(item)), f.points(), NightmareState.enabled()), f.saturation());
            return;
        }
        super.eat(item, stack);
    }

    @Override
    public void eat(int nutrition, float saturationModifier) {
        data.hunger.eat(FoodTable.fallbackPoints(nutrition), saturationModifier);
    }

    @Override
    public void tick(Player player) {
        lastFoodLevel = data.hunger.vanillaFoodLevel();
        if (player.level().isClientSide) {
            return;
        }
        if (cueWait > 0) {
            cueWait--;
        } else if (effort && player instanceof ServerPlayer sp) {
            effort = false;
            cueWait = 4;
            BtcfNetwork.sendCue(sp, BtcfNetwork.ClientCue.EFFORT, 0, 0);
        }
        DifficultyMode mode = DifficultyData.current(player.level().getServer());
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        boolean regen = player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        HungerModel.Result r = data.hunger.tick(new HungerModel.Input(peaceful, regen, player.getHealth(),
                player.getMaxHealth(), mode.getDouble(DifficultyMode.HEALTH_REGEN_DELAY_MULTIPLIER),
                !player.getAbilities().invulnerable));
        if (r.heal() > 0f && !sleepsWhereHealingIsBlocked(player)) {
            player.heal(r.heal());
        }
        if (r.starveDamage() > 0f) {
            player.hurt(player.damageSources().starve(), r.starveDamage());
        }
    }

    /** BTW: a sleeper in a bedroll (or in anything that is not a bed) does not regenerate. */
    public static boolean sleepsWhereHealingIsBlocked(Player player) {
        return player.getSleepingPos().filter(p -> io.github.neworangecatfish.btcf.bedroll.BedrollBlock
                .blocksHealing(player.level().getBlockState(p))).isPresent();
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
        effort = true;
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
