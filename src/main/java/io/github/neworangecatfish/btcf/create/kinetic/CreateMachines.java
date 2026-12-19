package io.github.neworangecatfish.btcf.create.kinetic;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.MechanicalHopperBlock;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.power.PulleyBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Factories the BTW registries call when Create is installed, so the hopper, turntable and pulley keep their ids and
 * become Create powered. Block entity types are returned as the BTW generic type: the registry fields are typed with the
 * BTW entity class, but nothing reads that type argument (the blocks build their own entities, see the Kinetic*Block classes).
 */
public final class CreateMachines {
    private CreateMachines() {}

    public static TurntableBlock turntable(BlockBehaviour.Properties props) {
        return new KineticTurntableBlock(props);
    }

    public static MechanicalHopperBlock hopper(BlockBehaviour.Properties props) {
        return new KineticHopperBlock(props);
    }

    public static PulleyBlock pulley(BlockBehaviour.Properties props) {
        return new KineticPulleyBlock(props);
    }

    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> turntableType() {
        return (BlockEntityType<T>) BlockEntityType.Builder.<TurntableHost>of(
                (pos, state) -> new TurntableHost(MachineRegistry.TURNTABLE_BE.get(), pos, state), MachineRegistry.TURNTABLE.get()).build(null);
    }

    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> hopperType() {
        return (BlockEntityType<T>) BlockEntityType.Builder.<HopperHost>of(
                (pos, state) -> new HopperHost(MachineRegistry.HOPPER_BE.get(), pos, state), MachineRegistry.HOPPER.get()).build(null);
    }

    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> pulleyType() {
        return (BlockEntityType<T>) BlockEntityType.Builder.<PulleyHost>of(
                (pos, state) -> new PulleyHost(PowerRegistry.PULLEY_ENTITY_TYPE.get(), pos, state), PowerRegistry.PULLEY.get()).build(null);
    }
}
