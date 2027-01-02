package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** M.E.A. passive mob rules: pigs and cows hit back (and call their herd), animals turn on a player that keeps pushing them, villagers remember who hit them. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MeaAnimals {
    public static final String REPUTATION = "btcf_mea_rep";
    public static final String AGGRESSIVE = "btcf_mea_aggressive";

    private MeaAnimals() {}

    /** Pigs and cows get an attack damage attribute (vanilla has none). Harmless while M.E.A. is off. */
    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Attributes_ {
        @SubscribeEvent
        public static void attributes(EntityAttributeModificationEvent e) {
            e.add(net.minecraft.world.entity.EntityType.PIG, Attributes.ATTACK_DAMAGE, MeaRules.PIG_ATTACK);
            e.add(net.minecraft.world.entity.EntityType.COW, Attributes.ATTACK_DAMAGE, MeaRules.COW_ATTACK);
        }
    }

    /** Fights while healthy enough (the animal's own flight reflex takes over below that). */
    public static final class FightBack extends MeleeAttackGoal {
        private final Animal animal;
        private final int above;

        public FightBack(Animal animal, int above) {
            super(animal, 1.3, true);
            this.animal = animal;
            this.above = above;
        }

        @Override
        public boolean canUse() {
            return animal.getHealth() > above && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return animal.getHealth() > above && super.canContinueToUse();
        }
    }

    /** Called for every joining mob (also from disk): pigs and cows get the fight-back goal. */
    public static void behaviours(net.minecraft.world.entity.Mob mob) {
        if (mob.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof FightBack)) {
            return;
        }
        if (mob instanceof Pig pig) {
            pig.goalSelector.addGoal(0, new FightBack(pig, MeaRules.PIG_FIGHT_ABOVE));
        } else if (mob instanceof Cow cow) {
            if (!cow.getPersistentData().contains(AGGRESSIVE)) {
                cow.getPersistentData().putBoolean(AGGRESSIVE, cow.getRandom().nextBoolean());
            }
            cow.goalSelector.addGoal(0, new FightBack(cow, MeaRules.cowFightAbove(cow.getPersistentData().getBoolean(AGGRESSIVE))));
        }
    }

    /** A pig or cow that is hit by a creature turns on it; same species in sight within 24x12x24 join in. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!MeaState.enabled() || e.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity victim = e.getEntity();
        if ((victim instanceof Pig || victim instanceof Cow) && e.getSource().getEntity() instanceof LivingEntity attacker
                && !(attacker instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            ((net.minecraft.world.entity.Mob) victim).setTarget(attacker);
            List<Animal> herd = victim.level().getEntitiesOfClass(Animal.class, victim.getBoundingBox().inflate(24.0, 12.0, 24.0),
                    a -> victim instanceof Pig ? a instanceof Pig : a instanceof Cow);
            for (Animal mate : herd) {
                if (mate != victim && mate.isAlive() && mate.getTarget() == null && mate.hasLineOfSight(victim)) {
                    mate.setTarget(attacker);
                }
            }
        } else if (victim instanceof Villager villager && e.getSource().getEntity() instanceof Player player) {
            addReputation(villager, player, -1);
        }
    }

    public static int reputation(Villager villager, Player player) {
        return villager.getPersistentData().getCompound(REPUTATION).getInt(player.getStringUUID());
    }

    public static void addReputation(Villager villager, Player player, int delta) {
        CompoundTag all = villager.getPersistentData().getCompound(REPUTATION);
        all.putInt(player.getStringUUID(), all.getInt(player.getStringUUID()) + delta);
        villager.getPersistentData().put(REPUTATION, all);
    }

    /** A villager will not trade with a player it has been hit by too often. */
    @SubscribeEvent
    public static void onTrade(PlayerInteractEvent.EntityInteract e) {
        if (MeaState.enabled() && e.getTarget() instanceof Villager villager && !e.getLevel().isClientSide
                && MeaRules.refusesToTrade(reputation(villager, e.getEntity()))) {
            villager.setUnhappyCounter(40);
            e.setCancellationResult(net.minecraft.world.InteractionResult.CONSUME);
            e.setCanceled(true);
        }
    }

    /** Called every 10 ticks: an animal that has had a player's box against its own for 10 ticks turns on them. */
    public static void pushCheck(Animal animal) {
        pushedBy(animal, animal.level().getNearestPlayer(animal, 1.5));
    }

    public static void pushedBy(Animal animal, Player near) {
        var data = animal.getPersistentData();
        if (near != null && !near.isCreative() && animal.getBoundingBox().inflate(MeaRules.PUSH_MARGIN).intersects(near.getBoundingBox())) {
            int count = data.getInt("btcf_mea_push") + 10;
            if (count >= MeaRules.PUSH_TICKS * 2) {
                animal.setLastHurtByMob(near); // it bolts; a push is not a blow, so pigs and cows do not fight over it
                count = 0;
            }
            data.putInt("btcf_mea_push", count);
        } else if (data.getInt("btcf_mea_push") > 0) {
            data.putInt("btcf_mea_push", 0);
        }
    }
}
