package net.parkabird.changedsynergy.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.ltxprogrammer.changed.client.renderer.animate.AnimatorPresets;
import net.ltxprogrammer.changed.client.renderer.animate.HumanoidAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.parkabird.changedsynergy.entity.LatexDuck;

public final class LatexDuckModel extends AdvancedHumanoidModel<LatexDuck> {
    public static final ModelLayerLocation MALE_LAYER = new ModelLayerLocation(
            ResourceLocation.parse("changed_synergy:latex_duck_male"), "main");
    public static final ModelLayerLocation FEMALE_LAYER = new ModelLayerLocation(
            ResourceLocation.parse("changed_synergy:latex_duck_female"), "main");

    private final ModelPart root, head, torso, leftArm, rightArm, leftLeg, rightLeg;
    private final ModelPart leftCoverts, rightCoverts;
    private final HumanoidAnimator<LatexDuck, LatexDuckModel> animator;

    public LatexDuckModel(ModelPart root) {
        super(root);
        this.root = root;
        head = root.getChild("Head");
        torso = root.getChild("Torso");
        leftArm = root.getChild("LeftArm");
        rightArm = root.getChild("RightArm");
        leftLeg = root.getChild("LeftLeg");
        rightLeg = root.getChild("RightLeg");
        var leftLower = leftLeg.getChild("LeftLowerLeg");
        var rightLower = rightLeg.getChild("RightLowerLeg");
        var leftFoot = leftLower.getChild("LeftFoot");
        var rightFoot = rightLower.getChild("RightFoot");
        var tail = torso.getChild("Tail");
        var leftWing = leftArm.getChild("LeftFlight");
        var rightWing = rightArm.getChild("RightFlight");
        leftCoverts = leftWing.getChild("LeftSubFlight");
        rightCoverts = rightWing.getChild("RightSubFlight");
        animator = HumanoidAnimator.<LatexDuck, LatexDuckModel>of(this)
                .hipOffset(-1.5F)
                .addPreset(AnimatorPresets.birdLike(head, torso, leftArm, rightArm,
                        tail, List.of(tail.getChild("TailPrimary")),
                        leftLeg, leftLower, leftFoot, leftFoot.getChild("LeftPad"),
                        rightLeg, rightLower, rightFoot, rightFoot.getChild("RightPad"),
                        leftWing, leftCoverts, rightWing, rightCoverts));
        SmoothGrabAnimator.install(animator, head, torso, leftArm, rightArm);
    }

    @Override
    public void setupAnim(LatexDuck duck, float swing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        super.setupAnim(duck, swing, amount, age, yaw, pitch);
        // The crow preset extends a second wing segment. Duck coverts share the
        // primary feather pivot and must follow its motion without sliding out.
        leftCoverts.resetPose();
        rightCoverts.resetPose();
        var player = duck.getUnderlyingPlayer();
        var actor = player == null ? duck : player;
        if (!actor.onGround() && !actor.isPassenger() && !actor.isInWaterOrBubble() && !actor.isSleeping()) {
            BirdWingBeat.apply(leftArm, rightArm, duck.flapAge(animator.partialTicks));
        }
        syncPropertyModel(duck);
    }

    @Override public ModelPart getArm(HumanoidArm side) { return side == HumanoidArm.LEFT ? leftArm : rightArm; }
    @Override public ModelPart getLeg(HumanoidArm side) { return side == HumanoidArm.LEFT ? leftLeg : rightLeg; }
    @Override public ModelPart getHead() { return head; }
    @Override public ModelPart getTorso() { return torso; }
    @Override public HumanoidAnimator<LatexDuck, LatexDuckModel> getAnimator(LatexDuck entity) { return animator; }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
            float red, float green, float blue, float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
