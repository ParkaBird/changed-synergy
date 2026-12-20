package net.parkabird.changedsynergy.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.ltxprogrammer.changed.client.renderer.animate.AnimatorPresets;
import net.ltxprogrammer.changed.client.renderer.animate.HumanoidAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.ArmRideAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.ArmSwimAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.DoubleArmBobAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.ears.BeeAntennaeInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyAttackAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyCrouchAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyStandAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.WolfHeadInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.wing.BeeWingInitAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.DoubleArmedModel;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

/** Four-armed bioluminescent Firefly model with Silk Moth extra-jump wing flap and spring antennae. */
public final class LatexFireflyModel<T extends ChangedEntity>
        extends AdvancedHumanoidModel<T> implements DoubleArmedModel<T> {
    public static final ModelLayerLocation MALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_firefly_male"), "main");
    public static final ModelLayerLocation FEMALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_firefly_female"), "main");

    private final ModelPart root;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart head;
    private final ModelPart torso;
    private final ModelPart rightArm;
    private final ModelPart rightArm2;
    private final ModelPart leftArm;
    private final ModelPart leftArm2;
    private final HumanoidAnimator<T, LatexFireflyModel<T>> animator;

    public LatexFireflyModel(ModelPart root) {
        super(root);
        this.root = root;
        this.rightLeg = root.getChild("RightLeg");
        ModelPart rightLowerLeg = this.rightLeg.getChild("RightLowerLeg");
        ModelPart rightFoot = rightLowerLeg.getChild("RightFoot");
        ModelPart rightPad = rightFoot.getChild("RightPad");

        this.leftLeg = root.getChild("LeftLeg");
        ModelPart leftLowerLeg = this.leftLeg.getChild("LeftLowerLeg");
        ModelPart leftFoot = leftLowerLeg.getChild("LeftFoot");
        ModelPart leftPad = leftFoot.getChild("LeftPad");

        this.head = root.getChild("Head");
        ModelPart rightAntennaMotion = this.head.getChild("RightAntennaMotion");
        ModelPart rightAntenna = rightAntennaMotion.getChild("RightAntenna");
        ModelPart rightAntennaTipMotion = rightAntenna.getChild("RightAntennaTipMotion");
        ModelPart leftAntennaMotion = this.head.getChild("LeftAntennaMotion");
        ModelPart leftAntenna = leftAntennaMotion.getChild("LeftAntenna");
        ModelPart leftAntennaTipMotion = leftAntenna.getChild("LeftAntennaTipMotion");

        this.torso = root.getChild("Torso");
        ModelPart rightWing = this.torso.getChild("RightWing");
        ModelPart rightWingPivot = rightWing.getChild("RightWingPivot");
        ModelPart rightWing2 = this.torso.getChild("RightWing2");
        ModelPart rightWingPivot2 = rightWing2.getChild("RightWingPivot2");
        ModelPart leftWing = this.torso.getChild("LeftWing");
        ModelPart leftWingPivot = leftWing.getChild("LeftWingPivot");
        ModelPart leftWing2 = this.torso.getChild("LeftWing2");
        ModelPart leftWingPivot2 = leftWing2.getChild("LeftWingPivot2");

        ModelPart tail = this.torso.getChild("Tail");
        ModelPart tailPrimary = tail.getChild("TailPrimary");
        ModelPart tailSecondary = tailPrimary.getChild("TailPrimary_bind_r1").getChild("TailSecondary");

        this.rightArm = root.getChild("RightArm");
        this.rightArm2 = root.getChild("RightArm2");
        this.leftArm = root.getChild("LeftArm");
        this.leftArm2 = root.getChild("LeftArm2");

        this.animator = HumanoidAnimator.<T, LatexFireflyModel<T>>of(this)
                .hipOffset(-1.5F)
                .addPreset(AnimatorPresets.dragonBipedal(
                        leftLeg, leftLowerLeg, leftFoot, leftPad,
                        rightLeg, rightLowerLeg, rightFoot, rightPad))
                .setupHands(1, leftArm, rightArm)
                .addAnimator(new SmoothGrabAnimator<>(head, torso, leftArm, rightArm))
                .addAnimator(new SmoothGrabAnimator<>(head, torso, leftArm2, rightArm2))
                .addAnimator(new DoubleArmUpperBodyInitAnimator<>(head, torso, leftArm, rightArm, leftArm2, rightArm2))
                .addAnimator(new DoubleArmUpperBodyCrouchAnimator<>(head, torso, leftArm, rightArm, leftArm2, rightArm2))
                .addAnimator(new DoubleArmUpperBodyAttackAnimator<>(head, torso, leftArm, rightArm, leftArm2, rightArm2))
                .addAnimator(new DoubleArmUpperBodyStandAnimator<>(head, torso, leftArm, rightArm, leftArm2, rightArm2))
                .addPreset(AnimatorPresets.dragonTail(tail, List.of(tailPrimary, tailSecondary)))
                .addAnimator(new BeeAntennaeInitAnimator<>(leftAntennaMotion, rightAntennaMotion))
                .addAnimator(new WolfHeadInitAnimator<>(head))
                .addAnimator(new BeeWingInitAnimator<>(leftWing, rightWing))
                .addAnimator(new ArmSwimAnimator<>(leftArm, rightArm))
                .addAnimator(new DoubleArmBobAnimator<>(leftArm, rightArm, leftArm2, rightArm2))
                .addAnimator(new ArmRideAnimator<>(leftArm, rightArm))
                .addAnimator(new SilkmothIdleAnimator<>(head, torso, leftWing, rightWing, leftWing2, rightWing2))
                .addAnimator(new SilkmothJumpAnimator<>(
                        leftWingPivot.getChild("LeftWingFlap"),
                        rightWingPivot.getChild("RightWingFlap"),
                        leftWingPivot2.getChild("LeftWing2Flap"),
                        rightWingPivot2.getChild("RightWing2Flap")))
                .addAnimator(new SilkmothAntennaeAnimator<>(
                        leftAntennaMotion, rightAntennaMotion,
                        leftAntenna, rightAntenna,
                        leftAntennaTipMotion, rightAntennaTipMotion));
    }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        super.setupAnim(entity, swing, amount, age, yaw, pitch);
    }

    @Override
    public void renderToBuffer(
            PoseStack poseStack,
            VertexConsumer vertexConsumer,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha) {
        rightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        leftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        torso.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        rightArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        rightArm2.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        leftArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        leftArm2.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public ModelPart getArm(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? leftArm : rightArm;
    }

    @Override
    public ModelPart getOtherArm(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? leftArm2 : rightArm2;
    }

    @Override
    public ModelPart getLeg(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? leftLeg : rightLeg;
    }

    @Override
    public ModelPart getHead() {
        return head;
    }

    @Override
    public ModelPart getTorso() {
        return torso;
    }

    @Override
    public HumanoidAnimator<T, LatexFireflyModel<T>> getAnimator(T entity) {
        return animator;
    }

    @Override
    public void translateToUpperHand(T entity, HumanoidArm side, PoseStack poseStack) {
        getArm(side).translateAndRotate(poseStack);
        poseStack.translate(0.0, (animator.armLength - 12.0F) / 20.0, 0.0);
    }

    @Override
    public void translateToLowerHand(T entity, HumanoidArm side, PoseStack poseStack) {
        getOtherArm(side).translateAndRotate(poseStack);
        poseStack.translate(0.0, (animator.armLength - 12.0F) / 20.0, 0.0);
    }
}
