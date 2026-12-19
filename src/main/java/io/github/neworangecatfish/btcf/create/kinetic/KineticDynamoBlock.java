package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.AbstractEncasedShaftBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Kinetic dynamo block: a casing with a Create shaft through both ends (like an encased shaft). See {@link KineticDynamoBlockEntity}. */
public class KineticDynamoBlock extends AbstractEncasedShaftBlock implements IBE<KineticDynamoBlockEntity> {
    public KineticDynamoBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<KineticDynamoBlockEntity> getBlockEntityClass() {
        return KineticDynamoBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KineticDynamoBlockEntity> getBlockEntityType() {
        return CreateRegistry.DYNAMO_BE.get();
    }
}
