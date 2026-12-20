package net.parkabird.changedsynergy.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.ltxprogrammer.changed.client.renderer.animate.AnimatorPresets;
import net.ltxprogrammer.changed.client.renderer.animate.HumanoidAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.ArmBobAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.ArmRideAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.arm.ArmSwimAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.ears.BeeAntennaeInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.WolfHeadInitAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.data.AccessorySlots;
import net.ltxprogrammer.changed.item.ShirtItem;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.parkabird.changedsynergy.entity.AbstractLatexDragonfly;

public final class LatexDragonflyModel<T extends AbstractLatexDragonfly> extends AdvancedHumanoidModel<T> {
    public static final ModelLayerLocation MALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_dragonfly_male"), "main");
    public static final ModelLayerLocation FEMALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_dragonfly_female"), "main");

    private final DragonflyWings wings;
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart torso;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final HumanoidAnimator<T, LatexDragonflyModel<T>> animator;

    public LatexDragonflyModel(ModelPart root) {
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
        ModelPart primary = tail.getChild("TailPrimary");
        ModelPart secondary = primary.getChild("TailPrimary_bind_r1").getChild("TailSecondary");
        ModelPart tertiary = secondary.getChild("TailSecondary_bind_r1").getChild("TailTertiary");
        ModelPart tip = tertiary.getChild("TailTertiary_bind_r1").getChild("TailTip");
        ModelPart left = head.getChild("LeftAntennaMotion");
        ModelPart right = head.getChild("RightAntennaMotion");
        ModelPart leftBind = left.getChild("LeftAntenna");
        ModelPart rightBind = right.getChild("RightAntenna");
        wings = new DragonflyWings(torso);
        animator = HumanoidAnimator.<T, LatexDragonflyModel<T>>of(this)
                .hipOffset(-1.5F)
                .addPreset(AnimatorPresets.dragonBipedal(
                        leftLeg, leftLower, leftFoot, leftFoot.getChild("LeftPad"),
                        rightLeg, rightLower, rightFoot, rightFoot.getChild("RightPad")))
                .addPreset(AnimatorPresets.wolfUpperBody(head, torso, leftArm, rightArm))
                .addPreset(AnimatorPresets.dragonTail(tail, List.of(primary, secondary, tertiary, tip)))
                .addAnimator(new WolfHeadInitAnimator<>(head))
                .addAnimator(new ArmSwimAnimator<>(leftArm, rightArm))
                .addAnimator(new ArmBobAnimator<>(leftArm, rightArm))
                .addAnimator(new ArmRideAnimator<>(leftArm, rightArm))
                .addAnimator(new BeeAntennaeInitAnimator<>(left, right))
                .addAnimator(new SilkmothAntennaeAnimator<>(left, right, leftBind, rightBind,
                        leftBind.getChild("LeftAntennaTipMotion"), rightBind.getChild("RightAntennaTipMotion")));
        SmoothGrabAnimator.install(animator, head, torso, leftArm, rightArm);
    }

    @Override
    public void setupAnim(T entity, float swing, float amount, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        super.setupAnim(entity, swing, amount, age, yaw, pitch);
        var actor = entity.getUnderlyingPlayer() == null ? entity : entity.getUnderlyingPlayer();
        boolean covered = !actor.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || AccessorySlots.isWearing(actor, stack -> stack.getItem() instanceof ShirtItem);
        torso.getChild("Abdomen").visible = !covered;
        torso.getChild("ChestFur").visible = !covered;
        wings.animate(entity, age, animator.partialTicks);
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
    public HumanoidAnimator<T, LatexDragonflyModel<T>> getAnimator(T entity) {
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
