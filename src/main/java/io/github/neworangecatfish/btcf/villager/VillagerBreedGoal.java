package io.github.neworangecatfish.btcf.villager;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.List;

/**
 * BTW VillagerBreedBehavior: a villager in love (fed a diamond) looks for another one in love within 8 blocks, walks to it, and after
 * 100 ticks beside it (a hop and a hurt sound every 15 to 19 ticks) a baby appears. Both parents get a 6000 tick cooldown.
 */
public class VillagerBreedGoal extends Goal {
    public static final int BIRTH_TICKS = 100;
    public static final double MATE_RANGE = 8.0;

    private final BtcfVillager villager;
    private BtcfVillager mate;
    private int birthDelay;
    private int thrustDelay;

    public VillagerBreedGoal(BtcfVillager villager) {
        this.villager = villager;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (villager.inLove() <= 0 || villager.isBaby()) {
            return false;
        }
        List<BtcfVillager> list = villager.level().getEntitiesOfClass(BtcfVillager.class, villager.getBoundingBox().inflate(MATE_RANGE),
                v -> v != villager && v.inLove() > 0 && v.isAlive() && !v.isBaby());
        mate = list.isEmpty() ? null : list.get(0);
        return mate != null;
    }

    @Override
    public boolean canContinueToUse() {
        return mate != null && mate.isAlive() && mate.inLove() > 0 && villager.inLove() > 0 && birthDelay < BIRTH_TICKS;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        villager.getLookControl().setLookAt(mate, 10.0F, 30.0F);
        if (villager.distanceToSqr(mate) > 4.0) {
            villager.getNavigation().moveTo(mate, 0.6D);
            birthDelay = 0;
            thrustDelay = villager.getRandom().nextInt(5) + 15;
            return;
        }
        birthDelay++;
        if (birthDelay >= BIRTH_TICKS) {
            giveBirth();
            return;
        }
        // Nightmare Mode (VillagerBreedBehaviorMixin, MIT) takes the noises and the jumping out
        if (--thrustDelay <= 0 && !io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            villager.playSound(SoundEvents.VILLAGER_HURT, 1.0F + villager.getRandom().nextFloat() * 0.25F, villager.getVoicePitch() * 2.0F);
            thrustDelay = villager.getRandom().nextInt(5) + 15;
            if (villager.onGround()) {
                villager.getJumpControl().jump();
            }
        }
    }

    private void giveBirth() {
        BtcfVillager baby = villager.makeBaby(mate);
        mate.setAge(6000);
        villager.setAge(6000);
        mate.setInLove(0);
        villager.setInLove(0);
        if (baby != null) {
            baby.moveTo(villager.getX(), villager.getY(), villager.getZ(), 0.0F, 0.0F);
            villager.level().addFreshEntity(baby);
            villager.level().broadcastEntityEvent(baby, (byte) 12);
        }
        birthDelay = BIRTH_TICKS;
    }

    @Override
    public void stop() {
        mate = null;
        birthDelay = 0;
    }
}
