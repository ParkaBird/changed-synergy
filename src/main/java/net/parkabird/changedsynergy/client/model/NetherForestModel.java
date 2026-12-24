package net.parkabird.changedsynergy.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.ltxprogrammer.changed.client.renderer.animate.AnimatorPresets;
import net.ltxprogrammer.changed.client.renderer.animate.HumanoidAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

public final class NetherForestModel<T extends ChangedEntity> extends AdvancedHumanoidModel<T> {
    private final List<List<ModelPart>> tails;
    private final ModelPart crown;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart torso;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final HumanoidAnimator<T, NetherForestModel<T>> animator;

    public NetherForestModel(ModelPart root) {
        super(root);
        this.root = root;
        head = root.getChild("Head");
        torso = root.getChild("Torso");
        leftArm = root.getChild("LeftArm");
        rightArm = root.getChild("RightArm");
        leftLeg = root.getChild("LeftLeg");
        rightLeg = root.getChild("RightLeg");
        ModelPart leftLower = leftLeg.getChild("LeftLowerLeg");
        ModelPart rightLower = rightLeg.getChild("RightLowerLeg");
        ModelPart leftFoot = leftLower.getChild("LeftFoot");
        ModelPart rightFoot = rightLower.getChild("RightFoot");
        ModelPart tail = torso.getChild("Tail");
        boolean cat = head.hasChild("CrownFungus");
        crown = cat ? head.getChild("CrownFungus") : null;
        tails = cat
                ? List.of(chain(tail, "Left", true), chain(tail, "Right", true))
                : List.of(chain(tail, "LeftUpper", false), chain(tail, "RightUpper", false),
                          chain(tail, "LeftMiddle", false), chain(tail, "RightMiddle", false),
                          chain(tail, "LeftLower", false), chain(tail, "RightLower", false));
        var leftEar = head.getChild("LeftEar");
        var rightEar = head.getChild("RightEar");
        animator = HumanoidAnimator.<T, NetherForestModel<T>>of(this).hipOffset(-1.5F);
        if (cat) {
            animator.addPreset(AnimatorPresets.catLike(head, leftEar, rightEar, torso, leftArm, rightArm,
                    tail, tails.get(0), leftLeg, leftLower, leftFoot, leftFoot.getChild("LeftPad"),
                    rightLeg, rightLower, rightFoot, rightFoot.getChild("RightPad")));
        } else {
            animator.addPreset(AnimatorPresets.wolfLike(head, leftEar, rightEar, torso, leftArm, rightArm,
                    tail, tails.get(0), leftLeg, leftLower, leftFoot, leftFoot.getChild("LeftPad"),
                    rightLeg, rightLower, rightFoot, rightFoot.getChild("RightPad")));
        }
        animator.addAnimator(new MuntjacEarsAnimator<>(leftEar, rightEar));
        SmoothGrabAnimator.install(animator, head, torso, leftArm, rightArm);
    }

    private static List<ModelPart> chain(ModelPart tail, String side, boolean longTail) {
        String prefix = side + "Tail";
        var first = tail.getChild(prefix + "Primary");
        var second = first.getChild(prefix + "Secondary");
        var third = second.getChild(prefix + "Tertiary");
        return longTail ? List.of(first, second, third, third.getChild(prefix + "Quaternary"))
                        : List.of(first, second, third);
    }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        super.setupAnim(entity, swing, amount, age, yaw, pitch);
        if (crown != null) {
            var ear = head.getChild("LeftEar");
            crown.xRot += ear.xRot * 0.8F;
            crown.zRot += ear.zRot - ear.yRot * 0.8F;
        }

        // Each branch has a neutral rotation and its own angled geometry. Share the
        // preset's bend, never its pivot, and let each mirrored pair open together.
        var driver = tails.get(0);
        for (int joint = 0; joint < driver.size(); joint++) {
            var source = driver.get(joint);
            float bend = source.xRot * 0.55F;
            float sway = source.yRot * 0.6F;
            float roll = source.zRot * 0.5F;
            for (int i = 0; i < tails.size(); i++) {
                var part = tails.get(i).get(joint);
                float phase = age * 0.11F - joint * 0.65F - (i / 2) * 0.55F;
                part.xRot = bend + 0.025F * Mth.cos(phase);
                part.yRot = sway + (i % 2 == 0 ? 0.035F : -0.035F) * Mth.sin(phase);
                part.zRot = roll;
            }
        }
    }

    @Override
    public ModelPart getArm(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? leftArm : rightArm;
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
    public HumanoidAnimator<T, NetherForestModel<T>> getAnimator(T entity) {
        return animator;
    }

    @Override
    public void renderToBuffer(
            PoseStack pose,
            VertexConsumer buffer,
            int light,
            int overlay,
            float red,
            float green,
            float blue,
            float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
