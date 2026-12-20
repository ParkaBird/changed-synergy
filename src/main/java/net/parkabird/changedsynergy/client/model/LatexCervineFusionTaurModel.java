package net.parkabird.changedsynergy.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.ltxprogrammer.changed.client.animations.Limb;
import net.ltxprogrammer.changed.client.renderer.animate.AnimatorPresets;
import net.ltxprogrammer.changed.client.renderer.animate.HumanoidAnimator;
import net.ltxprogrammer.changed.client.renderer.model.AdvancedHumanoidModel;
import net.ltxprogrammer.changed.client.renderer.model.LowerTorsoedModel;
import net.ltxprogrammer.changed.client.tfanimations.HelperModel;
import net.ltxprogrammer.changed.client.tfanimations.TransfurHelper;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.parkabird.changedsynergy.ChangedSynergyMod;
import net.parkabird.changedsynergy.entity.LatexCervineFusionTaur;

public class LatexCervineFusionTaurModel
        extends AdvancedHumanoidModel<LatexCervineFusionTaur>
        implements LowerTorsoedModel {
    public static final ModelLayerLocation MALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(
                    ChangedSynergyMod.MOD_ID, "latex_cervine_fusion_taur_male"),
            "main");
    public static final ModelLayerLocation FEMALE_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(
                    ChangedSynergyMod.MOD_ID, "latex_cervine_fusion_taur_female"),
            "main");

    private final HumanoidAnimator<LatexCervineFusionTaur, LatexCervineFusionTaurModel> animator;
    private final ModelPart Head;
    private final ModelPart Torso;
    private final ModelPart LowerTorso;
    private final ModelPart Saddle;
    private final ModelPart LeftArm;
    private final ModelPart RightArm;
    private final ModelPart FrontLeftLeg;
    private final ModelPart FrontRightLeg;

    public LatexCervineFusionTaurModel(ModelPart root) {
        super(root);
        this.Head = root.getChild("Head");
        this.Torso = root.getChild("Torso");
        this.LowerTorso = root.getChild("LowerTorso");
        this.Saddle = this.LowerTorso.getChild("Saddle");
        this.LeftArm = root.getChild("LeftArm");
        this.RightArm = root.getChild("RightArm");
        this.FrontLeftLeg = this.LowerTorso.getChild("LeftLeg");
        this.FrontRightLeg = this.LowerTorso.getChild("RightLeg");
        ModelPart backLeftLeg = this.LowerTorso.getChild("LeftLeg2");
        ModelPart backRightLeg = this.LowerTorso.getChild("RightLeg2");
        ModelPart frontLeftLowerLeg = this.FrontLeftLeg.getChild("LeftLowerLeg");
        ModelPart frontRightLowerLeg = this.FrontRightLeg.getChild("RightLowerLeg");
        ModelPart backLeftLowerLeg = backLeftLeg.getChild("LeftLowerLeg2");
        ModelPart backRightLowerLeg = backRightLeg.getChild("RightLowerLeg2");
        ModelPart backLeftFoot = backLeftLowerLeg.getChild("LeftFoot2");
        ModelPart backRightFoot = backRightLowerLeg.getChild("RightFoot2");
        ModelPart tail = this.LowerTorso.getChild("Tail");
        ModelPart tailPrimary = tail.getChild("TailPrimary");
        this.animator = HumanoidAnimator.<LatexCervineFusionTaur, LatexCervineFusionTaurModel>of(this)
                .addPreset(AnimatorPresets.taurLike(
                        this.Head,
                        this.Head.getChild("LeftTopEar"),
                        this.Head.getChild("RightTopEar"),
                        this.Torso,
                        this.LeftArm,
                        this.RightArm,
                        this.LowerTorso,
                        this.FrontLeftLeg,
                        frontLeftLowerLeg,
                        frontLeftLowerLeg.getChild("LeftFoot"),
                        this.FrontRightLeg,
                        frontRightLowerLeg,
                        frontRightLowerLeg.getChild("RightFoot"),
                        backLeftLeg,
                        backLeftLowerLeg,
                        backLeftFoot,
                        backLeftFoot.getChild("LeftPad2"),
                        backRightLeg,
                        backRightLowerLeg,
                        backRightFoot,
                        backRightFoot.getChild("RightPad2")))
                .addPreset(AnimatorPresets.wolfTail(tail, List.of(tailPrimary)))
                .addAnimator(new MuntjacEarsAnimator<>(
                        this.Head.getChild("LeftTopEar"),
                        this.Head.getChild("RightTopEar")))
                .addAnimator(MuntjacEarsAnimator.yawOnly(
                        this.Head.getChild("LeftSideEar"),
                        this.Head.getChild("RightSideEar")))
                .addAnimator(new SmoothGrabAnimator<>(
                        this.Head, this.Torso, this.LeftArm, this.RightArm))
                .forwardOffset(-7.0F)
                .hipOffset(-1.5F)
                .legLength(13.5F)
                .torsoLength(11.05F);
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
        this.Head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        this.Torso.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        this.LeftArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        this.RightArm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        swapResetPoseStack(poseStack);
        this.LowerTorso.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
        swapResetPoseStack(poseStack);
    }

    @Override
    public ModelPart getArm(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? this.LeftArm : this.RightArm;
    }

    @Override
    public ModelPart getLeg(HumanoidArm side) {
        return side == HumanoidArm.LEFT ? this.FrontLeftLeg : this.FrontRightLeg;
    }

    @Override
    public ModelPart getHead() {
        return this.Head;
    }

    @Override
    public ModelPart getTorso() {
        return this.Torso;
    }

    @Override
    public ModelPart getLowerTorso() {
        return this.LowerTorso;
    }

    @Override
    public HumanoidAnimator<LatexCervineFusionTaur, LatexCervineFusionTaurModel> getAnimator(
            LatexCervineFusionTaur entity) {
        return this.animator;
    }

    @Override
    public HelperModel getTransfurHelperModel(Limb limb) {
        if (limb == Limb.LOWER_TORSO) {
            return TransfurHelper.getTaurTorso();
        }
        if (limb == Limb.TORSO) {
            return null;
        }
        return super.getTransfurHelperModel(limb);
    }

    @Override
    public boolean shouldPartTransfur(ModelPart part) {
        return super.shouldPartTransfur(part) && part != this.Saddle;
    }
}
