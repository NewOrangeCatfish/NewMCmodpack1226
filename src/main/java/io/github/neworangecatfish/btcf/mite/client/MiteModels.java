package io.github.neworangecatfish.btcf.mite.client;

import io.github.neworangecatfish.btcf.mite.Hellhound;
import io.github.neworangecatfish.btcf.mite.VampireBat;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Models for the two mobs whose vanilla models only take the vanilla animal: they move the vanilla wolf and bat parts. */
public final class MiteModels {
    private MiteModels() {}

    static final class HoundModel extends HierarchicalModel<Hellhound> {
        private final ModelPart root;
        private final ModelPart head;
        private final ModelPart body;
        private final ModelPart upperBody;
        private final ModelPart rightHind;
        private final ModelPart leftHind;
        private final ModelPart rightFront;
        private final ModelPart leftFront;
        private final ModelPart tail;

        HoundModel(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            body = root.getChild("body");
            upperBody = root.getChild("upper_body");
            rightHind = root.getChild("right_hind_leg");
            leftHind = root.getChild("left_hind_leg");
            rightFront = root.getChild("right_front_leg");
            leftFront = root.getChild("left_front_leg");
            tail = root.getChild("tail");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Hellhound hound, float limb, float limbAmount, float age, float yaw, float pitch) {
            body.xRot = Mth.HALF_PI;
            upperBody.xRot = Mth.HALF_PI;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            head.yRot = yaw * Mth.DEG_TO_RAD;
            rightHind.xRot = Mth.cos(limb * 0.6662F) * 1.4F * limbAmount;
            leftHind.xRot = Mth.cos(limb * 0.6662F + Mth.PI) * 1.4F * limbAmount;
            rightFront.xRot = leftHind.xRot;
            leftFront.xRot = rightHind.xRot;
            tail.xRot = 1.7F;
            tail.yRot = rightHind.xRot * 0.4F;
        }
    }

    static final class VampireModel extends HierarchicalModel<VampireBat> {
        private final ModelPart root;
        private final ModelPart head;
        private final ModelPart body;
        private final ModelPart rightWing;
        private final ModelPart leftWing;
        private final ModelPart rightTip;
        private final ModelPart leftTip;

        VampireModel(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            body = root.getChild("body");
            rightWing = body.getChild("right_wing");
            leftWing = body.getChild("left_wing");
            rightTip = rightWing.getChild("right_wing_tip");
            leftTip = leftWing.getChild("left_wing_tip");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(VampireBat bat, float limb, float limbAmount, float age, float yaw, float pitch) {
            head.xRot = pitch * Mth.DEG_TO_RAD;
            head.yRot = yaw * Mth.DEG_TO_RAD;
            body.xRot = Mth.PI / 4.0F + Mth.cos(age * 0.1F) * 0.15F;
            rightWing.yRot = Mth.cos(age * 1.3F) * Mth.PI * 0.25F;
            leftWing.yRot = -rightWing.yRot;
            rightTip.yRot = rightWing.yRot * 0.5F;
            leftTip.yRot = -rightWing.yRot * 0.5F;
        }
    }
}
