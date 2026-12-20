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
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.WolfHeadInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyInitAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyCrouchAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyAttackAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.upperbody.DoubleArmUpperBodyStandAnimator;
import net.ltxprogrammer.changed.client.renderer.animate.wing.BeeWingInitAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.DoubleArmedModel;
import net.ltxprogrammer.changed.entity.ChangedEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

public class LatexSilkMothModel<T extends ChangedEntity> extends AdvancedHumanoidModel<T> implements DoubleArmedModel<T> {
    public static final ModelLayerLocation MALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_silk_moth_male"), "main");
    public static final ModelLayerLocation FEMALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("changed_synergy", "latex_silk_moth_female"), "main");
	private final HumanoidAnimator<T, LatexSilkMothModel<T>> animator;
	private final ModelPart RightLeg;
	private final ModelPart RightLowerLeg;
	private final ModelPart RightFoot;
	private final ModelPart RightPad;
	private final ModelPart LeftLeg;
	private final ModelPart LeftLowerLeg;
	private final ModelPart LeftFoot;
	private final ModelPart LeftPad;
	private final ModelPart Head;
	private final ModelPart Hair;
	private final ModelPart RightAntennaMotion;
	private final ModelPart RightAntenna;
	private final ModelPart RightAntennaTipMotion;
	private final ModelPart LeftAntennaMotion;
	private final ModelPart LeftAntenna;
	private final ModelPart LeftAntennaTipMotion;
	private final ModelPart Torso;
	private final ModelPart RightWing;
	private final ModelPart RightWingPivot;
	private final ModelPart RightWing2;
	private final ModelPart RightWingPivot2;
	private final ModelPart LeftWing;
	private final ModelPart LeftWingPivot;
	private final ModelPart LeftWing2;
	private final ModelPart LeftWingPivot2;
	private final ModelPart Tail;
	private final ModelPart TailPrimary;
	private final ModelPart TailSecondary;
	private final ModelPart RightArm;
	private final ModelPart RightArm2;
	private final ModelPart LeftArm;
	private final ModelPart LeftArm2;

	public LatexSilkMothModel(ModelPart root) {
		super(root);
		this.RightLeg = root.getChild("RightLeg");
		this.RightLowerLeg = this.RightLeg.getChild("RightLowerLeg");
		this.RightFoot = this.RightLowerLeg.getChild("RightFoot");
		this.RightPad = this.RightFoot.getChild("RightPad");
		this.LeftLeg = root.getChild("LeftLeg");
		this.LeftLowerLeg = this.LeftLeg.getChild("LeftLowerLeg");
		this.LeftFoot = this.LeftLowerLeg.getChild("LeftFoot");
		this.LeftPad = this.LeftFoot.getChild("LeftPad");
		this.Head = root.getChild("Head");
		this.Hair = this.Head.getChild("Hair");
		this.RightAntennaMotion = this.Head.getChild("RightAntennaMotion");
		this.RightAntenna = this.RightAntennaMotion.getChild("RightAntenna");
		this.RightAntennaTipMotion = this.RightAntenna.getChild("RightAntennaTipMotion");
		this.LeftAntennaMotion = this.Head.getChild("LeftAntennaMotion");
		this.LeftAntenna = this.LeftAntennaMotion.getChild("LeftAntenna");
		this.LeftAntennaTipMotion = this.LeftAntenna.getChild("LeftAntennaTipMotion");
		this.Torso = root.getChild("Torso");
		this.RightWing = this.Torso.getChild("RightWing");
		this.RightWingPivot = this.RightWing.getChild("RightWingPivot");
		this.RightWing2 = this.Torso.getChild("RightWing2");
		this.RightWingPivot2 = this.RightWing2.getChild("RightWingPivot2");
		this.LeftWing = this.Torso.getChild("LeftWing");
		this.LeftWingPivot = this.LeftWing.getChild("LeftWingPivot");
		this.LeftWing2 = this.Torso.getChild("LeftWing2");
		this.LeftWingPivot2 = this.LeftWing2.getChild("LeftWingPivot2");
		this.Tail = this.Torso.getChild("Tail");
		this.TailPrimary = this.Tail.getChild("TailPrimary");
		this.TailSecondary = this.TailPrimary.getChild("TailSecondary");
		this.RightArm = root.getChild("RightArm");
		this.RightArm2 = root.getChild("RightArm2");
		this.LeftArm = root.getChild("LeftArm");
		this.LeftArm2 = root.getChild("LeftArm2");
		this.animator = HumanoidAnimator.<T, LatexSilkMothModel<T>>of(this)
            .hipOffset(-1.5F)
            .addPreset(AnimatorPresets.dragonBipedal(
                LeftLeg, LeftLowerLeg, LeftFoot, LeftPad, RightLeg, RightLowerLeg, RightFoot, RightPad))
            .setupHands(1, LeftArm, RightArm)
            .addAnimator(new SmoothGrabAnimator<>(Head, Torso, LeftArm, RightArm))
            .addAnimator(new SmoothGrabAnimator<>(Head, Torso, LeftArm2, RightArm2))
            .addAnimator(new DoubleArmUpperBodyInitAnimator<>(Head, Torso, LeftArm, RightArm, LeftArm2, RightArm2))
            .addAnimator(new DoubleArmUpperBodyCrouchAnimator<>(Head, Torso, LeftArm, RightArm, LeftArm2, RightArm2))
            .addAnimator(new DoubleArmUpperBodyAttackAnimator<>(Head, Torso, LeftArm, RightArm, LeftArm2, RightArm2))
            .addAnimator(new DoubleArmUpperBodyStandAnimator<>(Head, Torso, LeftArm, RightArm, LeftArm2, RightArm2))
            .addPreset(AnimatorPresets.dragonTail(Tail, List.of(TailPrimary, TailSecondary)))
            .addAnimator(new BeeAntennaeInitAnimator<>(LeftAntennaMotion, RightAntennaMotion))
            .addAnimator(new WolfHeadInitAnimator<>(Head))
            .addAnimator(new BeeWingInitAnimator<>(LeftWing, RightWing))
            .addAnimator(new ArmSwimAnimator<>(LeftArm, RightArm))
            .addAnimator(new DoubleArmBobAnimator<>(LeftArm, RightArm, LeftArm2, RightArm2))
            .addAnimator(new ArmRideAnimator<>(LeftArm, RightArm))
            .addAnimator(new SilkmothIdleAnimator<>(Head, Torso,
                LeftWing, RightWing, LeftWing2, RightWing2))
            .addAnimator(new SilkmothJumpAnimator<>(LeftWingPivot.getChild("LeftWingFlap"),
                RightWingPivot.getChild("RightWingFlap"), LeftWingPivot2.getChild("LeftWing2Flap"),
                RightWingPivot2.getChild("RightWing2Flap")))
            .addAnimator(new SilkmothAntennaeAnimator<>(LeftAntennaMotion, RightAntennaMotion, LeftAntenna, RightAntenna,
                LeftAntennaTipMotion, RightAntennaTipMotion));
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		RightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		LeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		Head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		Torso.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		RightArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		RightArm2.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		LeftArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		LeftArm2.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

    @Override public ModelPart getArm(HumanoidArm side) { return side == HumanoidArm.LEFT ? LeftArm : RightArm; }
    @Override public ModelPart getOtherArm(HumanoidArm side) { return side == HumanoidArm.LEFT ? LeftArm2 : RightArm2; }
    @Override public ModelPart getLeg(HumanoidArm side) { return side == HumanoidArm.LEFT ? LeftLeg : RightLeg; }
    @Override public ModelPart getHead() { return Head; }
    @Override public ModelPart getTorso() { return Torso; }
    @Override public HumanoidAnimator<T, LatexSilkMothModel<T>> getAnimator(T entity) { return animator; }
    @Override public void translateToUpperHand(T entity, HumanoidArm side, PoseStack poseStack) {
        getArm(side).translateAndRotate(poseStack);
        poseStack.translate(0.0, (animator.armLength - 12.0F) / 20.0, 0.0);
    }
    @Override public void translateToLowerHand(T entity, HumanoidArm side, PoseStack poseStack) {
        getOtherArm(side).translateAndRotate(poseStack);
        poseStack.translate(0.0, (animator.armLength - 12.0F) / 20.0, 0.0);
    }
}
