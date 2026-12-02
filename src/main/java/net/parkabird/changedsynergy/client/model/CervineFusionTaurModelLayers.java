package net.parkabird.changedsynergy.client.model;

import net.ltxprogrammer.changed.client.CubeListBuilderExtender;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/** Layer definitions for Male and Female LatexCervineFusionTaur, exported from Blockbench. */
public final class CervineFusionTaurModelLayers {
    private CervineFusionTaurModelLayers() {}

    public static LayerDefinition male() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition Head = partdefinition.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(99, 0).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(112, 0).addBox(-1.5F, -1.0F, -5.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(112, 3).addBox(-1.9F, -1.7F, -6.3F, 0.7F, 2.3F, 0.7F, new CubeDeformation(0.0F))
        .texOffs(117, 3).addBox(-1.55F, 0.4F, -6.1F, 0.45F, 1.1F, 0.45F, new CubeDeformation(0.0F))
        .texOffs(112, 3).addBox(1.2F, -1.7F, -6.3F, 0.7F, 2.3F, 0.7F, new CubeDeformation(0.0F))
        .texOffs(117, 3).addBox(1.1F, 0.4F, -6.1F, 0.45F, 1.1F, 0.45F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -7.0F));

        Head.addOrReplaceChild("Nose_r1", CubeListBuilder.create().texOffs(121, 0).addBox(-1.0F, -29.625F, -0.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, 26.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        Head.addOrReplaceChild("Hair", CubeListBuilder.create().texOffs(33, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.2F))
        .texOffs(66, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 6.0F, 8.0F, new CubeDeformation(0.3F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition RightTopEar = Head.addOrReplaceChild("RightTopEar", CubeListBuilder.create(), PartPose.offset(-3.3F, -6.85F, 0.5F));

        RightTopEar.addOrReplaceChild("RightTopEarPivot", ((CubeListBuilderExtender) CubeListBuilder.create().texOffs(99, 5).addBox(-1.6F, -4.55F, -0.1F, 3.2F, 4.8F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(99, 12).addBox(-1.2F, -6.05F, -0.05F, 2.4F, 1.8F, 0.9F, new CubeDeformation(0.0F))
        .texOffs(122, 3).addBox(-0.6F, -6.75F, 0.0F, 1.2F, 1.0F, 0.8F, new CubeDeformation(0.0F))
        .texOffs(117, 14).addBox(-1.0F, -5.25F, -0.18F, 2.0F, 4.5F, 0.0F, new CubeDeformation(0.0F)))
        .removeLastFaces(Direction.SOUTH).finish(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1396F, -0.1396F, -0.2443F));

        PartDefinition LeftTopEar = Head.addOrReplaceChild("LeftTopEar", CubeListBuilder.create(), PartPose.offset(3.3F, -6.85F, 0.5F));

        LeftTopEar.addOrReplaceChild("LeftTopEarPivot", ((CubeListBuilderExtender) CubeListBuilder.create().texOffs(117, 7).addBox(-1.6F, -4.55F, -0.1F, 3.2F, 4.8F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(108, 12).addBox(-1.2F, -6.05F, -0.05F, 2.4F, 1.8F, 0.9F, new CubeDeformation(0.0F))
        .texOffs(122, 3).addBox(-0.6F, -6.75F, 0.0F, 1.2F, 1.0F, 0.8F, new CubeDeformation(0.0F))
        .texOffs(122, 14).addBox(-1.0F, -5.25F, -0.18F, 2.0F, 4.5F, 0.0F, new CubeDeformation(0.0F)))
        .removeLastFaces(Direction.SOUTH).finish(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1396F, 0.1396F, 0.2443F));

        PartDefinition RightSideEar = Head.addOrReplaceChild("RightSideEar", CubeListBuilder.create(), PartPose.offset(-3.0F, -6.0F, -0.5F));

        PartDefinition RightSideEarPivot = RightSideEar.addOrReplaceChild("RightSideEarPivot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6109F));

        RightSideEarPivot.addOrReplaceChild("RightSideEarInner_r1", CubeListBuilder.create().texOffs(85, 16).addBox(-8.9F, -30.6F, -0.75F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(66, 15).addBox(-9.95F, -30.1F, -1.25F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(19.25F, 22.65F, -0.5F, 0.0F, 0.0F, -0.5236F));

        PartDefinition LeftSideEar = Head.addOrReplaceChild("LeftSideEar", CubeListBuilder.create(), PartPose.offset(3.0F, -6.0F, -0.5F));

        PartDefinition LeftSideEarPivot = LeftSideEar.addOrReplaceChild("LeftSideEarPivot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6109F));

        LeftSideEarPivot.addOrReplaceChild("LeftSideEarInner_r1", CubeListBuilder.create().texOffs(100, 16).addBox(4.9F, -30.6F, -0.75F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(0, 17).addBox(4.95F, -30.1F, -1.25F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-19.25F, 22.65F, -0.5F, 0.0F, 0.0F, 0.5236F));

        PartDefinition RightAntler = Head.addOrReplaceChild("RightAntler", CubeListBuilder.create().texOffs(19, 17).addBox(-0.725F, -3.05F, -0.725F, 1.45F, 3.15F, 1.45F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.05F, -7.5F, -1.3F, -0.0698F, 0.0F, -0.0524F));

        RightAntler.addOrReplaceChild("RightAntlerForkTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.25F, -1.65F, -0.25F, 0.5F, 1.8F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.32F, -6.65F, 1.63F, -0.3142F, 0.0F, -0.1745F));

        RightAntler.addOrReplaceChild("RightAntlerBackFork_r1", CubeListBuilder.create().texOffs(33, 17).addBox(-0.35F, -2.55F, -0.35F, 0.7F, 2.7F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -4.75F, 0.53F, -0.5236F, -0.1047F, -0.4189F));

        RightAntler.addOrReplaceChild("RightAntlerBrowTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.25F, -1.55F, -0.25F, 0.5F, 1.7F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.32F, -4.85F, -1.07F, 0.2094F, 0.0F, 0.1047F));

        RightAntler.addOrReplaceChild("RightAntlerBrow_r1", CubeListBuilder.create().texOffs(33, 17).addBox(-0.35F, -2.45F, -0.35F, 0.7F, 2.6F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, -0.07F, 0.4538F, -0.0873F, 0.2793F));

        RightAntler.addOrReplaceChild("RightAntlerSharpTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.27F, -2.25F, -0.27F, 0.54F, 2.4F, 0.54F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.84F, -6.75F, 0.95F, -0.0698F, 0.0F, 0.1396F));

        RightAntler.addOrReplaceChild("RightAntlerBeam_r1", CubeListBuilder.create().texOffs(28, 17).addBox(-0.45F, -4.35F, -0.45F, 0.9F, 4.5F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, 0.0F, -0.2443F, -0.0873F, -0.2443F));

        PartDefinition LeftAntler = Head.addOrReplaceChild("LeftAntler", CubeListBuilder.create().texOffs(19, 17).addBox(-0.725F, -3.05F, -0.725F, 1.45F, 3.15F, 1.45F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.05F, -7.5F, -1.3F, -0.0698F, 0.0F, 0.0524F));

        LeftAntler.addOrReplaceChild("LeftAntlerForkTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.25F, -1.65F, -0.25F, 0.5F, 1.8F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.32F, -6.65F, 1.63F, -0.3142F, 0.0F, 0.1745F));

        LeftAntler.addOrReplaceChild("LeftAntlerBackFork_r1", CubeListBuilder.create().texOffs(33, 17).addBox(-0.35F, -2.55F, -0.35F, 0.7F, 2.7F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -4.75F, 0.53F, -0.5236F, 0.1047F, 0.4189F));

        LeftAntler.addOrReplaceChild("LeftAntlerBrowTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.25F, -1.55F, -0.25F, 0.5F, 1.7F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.32F, -4.85F, -1.07F, 0.2094F, 0.0F, -0.1047F));

        LeftAntler.addOrReplaceChild("LeftAntlerBrow_r1", CubeListBuilder.create().texOffs(33, 17).addBox(-0.35F, -2.45F, -0.35F, 0.7F, 2.6F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, -0.07F, 0.4538F, 0.0873F, -0.2793F));

        LeftAntler.addOrReplaceChild("LeftAntlerSharpTip_r1", CubeListBuilder.create().texOffs(38, 17).addBox(-0.27F, -2.25F, -0.27F, 0.54F, 2.4F, 0.54F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.84F, -6.75F, 0.95F, -0.0698F, 0.0F, -0.1396F));

        LeftAntler.addOrReplaceChild("LeftAntlerBeam_r1", CubeListBuilder.create().texOffs(28, 17).addBox(-0.45F, -4.35F, -0.45F, 0.9F, 4.5F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, 0.0F, -0.2443F, 0.0873F, 0.2443F));

        partdefinition.addOrReplaceChild("Torso", CubeListBuilder.create().texOffs(43, 21).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -7.0F));

        PartDefinition LowerTorso = partdefinition.addOrReplaceChild("LowerTorso", CubeListBuilder.create().texOffs(0, 36).addBox(-4.0F, -2.0F, -2.0F, 8.0F, 6.0F, 19.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.5F, -7.0F));

        LowerTorso.addOrReplaceChild("Saddle", CubeListBuilder.create().texOffs(0, 89).addBox(-4.0F, -5.0F, 3.0F, 8.0F, 9.0F, 10.0F, new CubeDeformation(0.15F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition LeftLeg2 = LowerTorso.addOrReplaceChild("LeftLeg2", CubeListBuilder.create(), PartPose.offset(3.5F, 0.0F, 15.875F));

        LeftLeg2.addOrReplaceChild("LeftThigh_r1", CubeListBuilder.create().texOffs(0, 23).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition LeftLowerLeg2 = LeftLeg2.addOrReplaceChild("LeftLowerLeg2", CubeListBuilder.create(), PartPose.offset(0.0F, 6.375F, -3.45F));

        LeftLowerLeg2.addOrReplaceChild("LeftCalf_r1", CubeListBuilder.create().texOffs(72, 38).addBox(-2.01F, -0.125F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));

        PartDefinition LeftFoot2 = LeftLowerLeg2.addOrReplaceChild("LeftFoot2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.8F, 7.175F));

        LeftFoot2.addOrReplaceChild("LeftArch_r1", CubeListBuilder.create().texOffs(104, 45).addBox(-2.0F, -8.45F, -0.725F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.005F)), PartPose.offsetAndRotation(0.0F, 7.075F, -4.975F, -0.3491F, 0.0F, 0.0F));

        LeftFoot2.addOrReplaceChild("LeftPad2", CubeListBuilder.create().texOffs(74, 55).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.325F, -4.425F));

        PartDefinition RightLeg2 = LowerTorso.addOrReplaceChild("RightLeg2", CubeListBuilder.create(), PartPose.offset(-3.5F, 0.0F, 16.375F));

        RightLeg2.addOrReplaceChild("RightThigh_r1", CubeListBuilder.create().texOffs(102, 21).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition RightLowerLeg2 = RightLeg2.addOrReplaceChild("RightLowerLeg2", CubeListBuilder.create(), PartPose.offset(0.0F, 6.375F, -3.45F));

        RightLowerLeg2.addOrReplaceChild("RightCalf_r1", CubeListBuilder.create().texOffs(55, 38).addBox(-1.99F, -0.125F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));

        PartDefinition RightFoot2 = RightLowerLeg2.addOrReplaceChild("RightFoot2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.8F, 7.175F));

        RightFoot2.addOrReplaceChild("RightArch_r1", CubeListBuilder.create().texOffs(89, 45).addBox(-2.0F, -8.45F, -0.725F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.005F)), PartPose.offsetAndRotation(0.0F, 7.075F, -4.975F, -0.3491F, 0.0F, 0.0F));

        RightFoot2.addOrReplaceChild("RightPad2", CubeListBuilder.create().texOffs(55, 49).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.325F, -4.425F));

        PartDefinition LeftLeg = LowerTorso.addOrReplaceChild("LeftLeg", CubeListBuilder.create(), PartPose.offset(3.5F, 0.0F, -1.7F));

        LeftLeg.addOrReplaceChild("LeftUpperLeg_r1", CubeListBuilder.create().texOffs(0, 23).addBox(-2.0F, -6.89F, -4.246F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.25F, 5.535F, 3.953F, 0.0873F, 0.0F, 0.0F));

        PartDefinition LeftLowerLeg = LeftLeg.addOrReplaceChild("LeftLowerLeg", CubeListBuilder.create(), PartPose.offset(0.25F, 5.785F, 3.703F));

        LeftLowerLeg.addOrReplaceChild("LeftLowerLeg_r1", CubeListBuilder.create().texOffs(102, 33).addBox(-2.0F, 3.864F, 2.734F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.275F, -5.575F, -0.2182F, 0.0F, 0.0F));

        LeftLowerLeg.addOrReplaceChild("LeftFoot", CubeListBuilder.create().texOffs(74, 55).addBox(-1.95F, 0.0F, -2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.715F, -4.328F));

        PartDefinition RightLeg = LowerTorso.addOrReplaceChild("RightLeg", CubeListBuilder.create(), PartPose.offset(-4.0F, 0.0F, -1.7F));

        RightLeg.addOrReplaceChild("RightUpperLeg_r1", CubeListBuilder.create().texOffs(102, 21).addBox(-2.0F, -6.89F, -4.246F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.25F, 5.535F, 3.953F, 0.0873F, 0.0F, 0.0F));

        PartDefinition RightLowerLeg = RightLeg.addOrReplaceChild("RightLowerLeg", CubeListBuilder.create(), PartPose.offset(0.0F, 5.785F, 3.703F));

        RightLowerLeg.addOrReplaceChild("RightLowerLeg_r1", CubeListBuilder.create().texOffs(17, 24).addBox(-2.0F, 3.864F, 2.734F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.25F, -5.275F, -5.575F, -0.2182F, 0.0F, 0.0F));

        RightLowerLeg.addOrReplaceChild("RightFoot", CubeListBuilder.create().texOffs(55, 49).addBox(-2.025F, 0.0F, -2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.25F, 5.715F, -4.328F));

        PartDefinition Tail = LowerTorso.addOrReplaceChild("Tail", CubeListBuilder.create(), PartPose.offset(0.0F, -0.5F, 15.0F));

        PartDefinition TailPrimary = Tail.addOrReplaceChild("TailPrimary", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        TailPrimary.addOrReplaceChild("TailTip_r1", CubeListBuilder.create().texOffs(93, 55).addBox(-1.5F, -2.425F, -0.35F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(0.0F, 2.5F, 6.0F, 1.4835F, 0.0F, 0.0F));

        TailPrimary.addOrReplaceChild("Base_r1", CubeListBuilder.create().texOffs(89, 38).addBox(-1.5F, 1.1F, -0.6F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, 0.0F, 1.1781F, 0.0F, 0.0F));

        partdefinition.addOrReplaceChild("RightArm", CubeListBuilder.create().texOffs(68, 21).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, 0.5F, -7.0F));

        partdefinition.addOrReplaceChild("LeftArm", CubeListBuilder.create().texOffs(85, 21).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, 0.5F, -7.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    public static LayerDefinition female() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition Head = partdefinition.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
        .texOffs(99, 0).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(112, 0).addBox(-1.5F, -1.0F, -5.0F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.5F, -7.0F));

        Head.addOrReplaceChild("Nose_r1", CubeListBuilder.create().texOffs(121, 0).addBox(-1.0F, -29.625F, -0.95F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, 26.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

        Head.addOrReplaceChild("Hair", CubeListBuilder.create().texOffs(33, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.2F))
        .texOffs(66, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.35F)), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition RightTopEar = Head.addOrReplaceChild("RightTopEar", CubeListBuilder.create(), PartPose.offset(-3.3F, -6.85F, 0.5F));

        RightTopEar.addOrReplaceChild("RightTopEarPivot", ((CubeListBuilderExtender) CubeListBuilder.create().texOffs(112, 3).addBox(-1.6F, -4.55F, -0.1F, 3.2F, 4.8F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(110, 10).addBox(-1.2F, -6.05F, -0.05F, 2.4F, 1.8F, 0.9F, new CubeDeformation(0.0F))
        .texOffs(104, 14).addBox(-0.6F, -6.75F, 0.0F, 1.2F, 1.0F, 0.8F, new CubeDeformation(0.0F))
        .texOffs(123, 3).addBox(-1.0F, -5.25F, -0.18F, 2.0F, 4.5F, 0.0F, new CubeDeformation(0.0F)))
        .removeLastFaces(Direction.SOUTH).finish(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1396F, -0.1396F, -0.2443F));

        PartDefinition LeftTopEar = Head.addOrReplaceChild("LeftTopEar", CubeListBuilder.create(), PartPose.offset(3.3F, -6.85F, 0.5F));

        LeftTopEar.addOrReplaceChild("LeftTopEarPivot", ((CubeListBuilderExtender) CubeListBuilder.create().texOffs(99, 5).addBox(-1.6F, -4.55F, -0.1F, 3.2F, 4.8F, 1.0F, new CubeDeformation(0.0F))
        .texOffs(119, 10).addBox(-1.2F, -6.05F, -0.05F, 2.4F, 1.8F, 0.9F, new CubeDeformation(0.0F))
        .texOffs(104, 14).addBox(-0.6F, -6.75F, 0.0F, 1.2F, 1.0F, 0.8F, new CubeDeformation(0.0F))
        .texOffs(99, 12).addBox(-1.0F, -5.25F, -0.18F, 2.0F, 4.5F, 0.0F, new CubeDeformation(0.0F)))
        .removeLastFaces(Direction.SOUTH).finish(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1396F, 0.1396F, 0.2443F));

        PartDefinition RightSideEar = Head.addOrReplaceChild("RightSideEar", CubeListBuilder.create(), PartPose.offset(-3.0F, -6.0F, -0.5F));

        PartDefinition RightSideEarPivot = RightSideEar.addOrReplaceChild("RightSideEarPivot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6109F));

        RightSideEarPivot.addOrReplaceChild("RightSideEarInner_r1", CubeListBuilder.create().texOffs(111, 14).addBox(-8.9F, -30.6F, -0.75F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(0, 17).addBox(-9.95F, -30.1F, -1.25F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(19.25F, 22.65F, -0.5F, 0.0F, 0.0F, -0.5236F));

        PartDefinition LeftSideEar = Head.addOrReplaceChild("LeftSideEar", CubeListBuilder.create(), PartPose.offset(3.0F, -6.0F, -0.5F));

        PartDefinition LeftSideEarPivot = LeftSideEar.addOrReplaceChild("LeftSideEarPivot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6109F));

        LeftSideEarPivot.addOrReplaceChild("LeftSideEarInner_r1", CubeListBuilder.create().texOffs(85, 18).addBox(4.9F, -30.6F, -0.75F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
        .texOffs(66, 17).addBox(4.95F, -30.1F, -1.25F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-19.25F, 22.65F, -0.5F, 0.0F, 0.0F, 0.5236F));

        PartDefinition RightAntler = Head.addOrReplaceChild("RightAntler", CubeListBuilder.create().texOffs(19, 17).addBox(-0.725F, -3.05F, -0.725F, 1.45F, 3.15F, 1.45F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.05F, -7.5F, -1.3F, -0.0698F, 0.0F, -0.0524F));

        RightAntler.addOrReplaceChild("RightAntlerForkTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.25F, -1.65F, -0.25F, 0.5F, 1.8F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.32F, -6.65F, 1.63F, -0.3142F, 0.0F, -0.1745F));

        RightAntler.addOrReplaceChild("RightAntlerBackFork_r1", CubeListBuilder.create().texOffs(104, 17).addBox(-0.35F, -2.55F, -0.35F, 0.7F, 2.7F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -4.75F, 0.53F, -0.5236F, -0.1047F, -0.4189F));

        RightAntler.addOrReplaceChild("RightAntlerBrowTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.25F, -1.55F, -0.25F, 0.5F, 1.7F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.32F, -4.85F, -1.07F, 0.2094F, 0.0F, 0.1047F));

        RightAntler.addOrReplaceChild("RightAntlerBrow_r1", CubeListBuilder.create().texOffs(104, 17).addBox(-0.35F, -2.45F, -0.35F, 0.7F, 2.6F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, -0.07F, 0.4538F, -0.0873F, 0.2793F));

        RightAntler.addOrReplaceChild("RightAntlerSharpTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.27F, -2.25F, -0.27F, 0.54F, 2.4F, 0.54F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.84F, -6.75F, 0.95F, -0.0698F, 0.0F, 0.1396F));

        RightAntler.addOrReplaceChild("RightAntlerBeam_r1", CubeListBuilder.create().texOffs(28, 17).addBox(-0.45F, -4.35F, -0.45F, 0.9F, 4.5F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, 0.0F, -0.2443F, -0.0873F, -0.2443F));

        PartDefinition LeftAntler = Head.addOrReplaceChild("LeftAntler", CubeListBuilder.create().texOffs(19, 17).addBox(-0.725F, -3.05F, -0.725F, 1.45F, 3.15F, 1.45F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.05F, -7.5F, -1.3F, -0.0698F, 0.0F, 0.0524F));

        LeftAntler.addOrReplaceChild("LeftAntlerForkTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.25F, -1.65F, -0.25F, 0.5F, 1.8F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.32F, -6.65F, 1.63F, -0.3142F, 0.0F, 0.1745F));

        LeftAntler.addOrReplaceChild("LeftAntlerBackFork_r1", CubeListBuilder.create().texOffs(104, 17).addBox(-0.35F, -2.55F, -0.35F, 0.7F, 2.7F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -4.75F, 0.53F, -0.5236F, 0.1047F, 0.4189F));

        LeftAntler.addOrReplaceChild("LeftAntlerBrowTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.25F, -1.55F, -0.25F, 0.5F, 1.7F, 0.5F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.32F, -4.85F, -1.07F, 0.2094F, 0.0F, -0.1047F));

        LeftAntler.addOrReplaceChild("LeftAntlerBrow_r1", CubeListBuilder.create().texOffs(104, 17).addBox(-0.35F, -2.45F, -0.35F, 0.7F, 2.6F, 0.7F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, -0.07F, 0.4538F, 0.0873F, -0.2793F));

        LeftAntler.addOrReplaceChild("LeftAntlerSharpTip_r1", CubeListBuilder.create().texOffs(33, 19).addBox(-0.27F, -2.25F, -0.27F, 0.54F, 2.4F, 0.54F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.84F, -6.75F, 0.95F, -0.0698F, 0.0F, -0.1396F));

        LeftAntler.addOrReplaceChild("LeftAntlerBeam_r1", CubeListBuilder.create().texOffs(28, 17).addBox(-0.45F, -4.35F, -0.45F, 0.9F, 4.5F, 0.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.85F, 0.0F, -0.2443F, 0.0873F, 0.2443F));

        PartDefinition Torso = partdefinition.addOrReplaceChild("Torso", CubeListBuilder.create().texOffs(38, 19).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 6.0F, 4.0F, new CubeDeformation(0.2F))
        .texOffs(100, 22).addBox(-4.0F, 5.5F, -2.0F, 8.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F)), PartPose.offset(0.0F, -1.5F, -7.0F));

        Torso.addOrReplaceChild("Plantoids", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -2.0F));

        PartDefinition LowerTorso = partdefinition.addOrReplaceChild("LowerTorso", CubeListBuilder.create().texOffs(0, 39).addBox(-4.0F, -2.0F, -2.0F, 8.0F, 6.0F, 19.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.5F, -7.0F));

        LowerTorso.addOrReplaceChild("Saddle", CubeListBuilder.create().texOffs(0, 89).addBox(-4.0F, -5.0F, 3.0F, 8.0F, 9.0F, 10.0F, new CubeDeformation(0.15F)), PartPose.offset(0.0F, 3.0F, 0.0F));

        PartDefinition LeftLeg2 = LowerTorso.addOrReplaceChild("LeftLeg2", CubeListBuilder.create(), PartPose.offset(3.5F, 0.0F, 15.875F));

        LeftLeg2.addOrReplaceChild("LeftThigh_r1", CubeListBuilder.create().texOffs(13, 24).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition LeftLowerLeg2 = LeftLeg2.addOrReplaceChild("LeftLowerLeg2", CubeListBuilder.create(), PartPose.offset(0.0F, 6.375F, -3.45F));

        LeftLowerLeg2.addOrReplaceChild("LeftCalf_r1", CubeListBuilder.create().texOffs(55, 39).addBox(-2.01F, -0.125F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));

        PartDefinition LeftFoot2 = LeftLowerLeg2.addOrReplaceChild("LeftFoot2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.8F, 7.175F));

        LeftFoot2.addOrReplaceChild("LeftArch_r1", CubeListBuilder.create().texOffs(108, 44).addBox(-2.0F, -8.45F, -0.725F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.005F)), PartPose.offsetAndRotation(0.0F, 7.075F, -4.975F, -0.3491F, 0.0F, 0.0F));

        LeftFoot2.addOrReplaceChild("LeftPad2", CubeListBuilder.create().texOffs(72, 46).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.325F, -4.425F));

        PartDefinition RightLeg2 = LowerTorso.addOrReplaceChild("RightLeg2", CubeListBuilder.create(), PartPose.offset(-3.5F, 0.0F, 16.375F));

        RightLeg2.addOrReplaceChild("RightThigh_r1", CubeListBuilder.create().texOffs(76, 23).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2182F, 0.0F, 0.0F));

        PartDefinition RightLowerLeg2 = RightLeg2.addOrReplaceChild("RightLowerLeg2", CubeListBuilder.create(), PartPose.offset(0.0F, 6.375F, -3.45F));

        RightLowerLeg2.addOrReplaceChild("RightCalf_r1", CubeListBuilder.create().texOffs(76, 35).addBox(-1.99F, -0.125F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));

        PartDefinition RightFoot2 = RightLowerLeg2.addOrReplaceChild("RightFoot2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.8F, 7.175F));

        RightFoot2.addOrReplaceChild("RightArch_r1", CubeListBuilder.create().texOffs(93, 44).addBox(-2.0F, -8.45F, -0.725F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.005F)), PartPose.offsetAndRotation(0.0F, 7.075F, -4.975F, -0.3491F, 0.0F, 0.0F));

        RightFoot2.addOrReplaceChild("RightPad2", CubeListBuilder.create().texOffs(30, 30).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.325F, -4.425F));

        PartDefinition LeftLeg = LowerTorso.addOrReplaceChild("LeftLeg", CubeListBuilder.create(), PartPose.offset(3.5F, 0.0F, -1.7F));

        LeftLeg.addOrReplaceChild("LeftUpperLeg_r1", CubeListBuilder.create().texOffs(13, 24).addBox(-2.0F, -6.89F, -4.246F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.25F, 5.535F, 3.953F, 0.0873F, 0.0F, 0.0F));

        PartDefinition LeftLowerLeg = LeftLeg.addOrReplaceChild("LeftLowerLeg", CubeListBuilder.create(), PartPose.offset(0.25F, 5.785F, 3.703F));

        LeftLowerLeg.addOrReplaceChild("LeftLowerLeg_r1", CubeListBuilder.create().texOffs(110, 32).addBox(-2.0F, 3.864F, 2.734F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.275F, -5.575F, -0.2182F, 0.0F, 0.0F));

        LeftLowerLeg.addOrReplaceChild("LeftFoot", CubeListBuilder.create().texOffs(72, 46).addBox(-1.95F, 0.0F, -2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.715F, -4.328F));

        PartDefinition RightLeg = LowerTorso.addOrReplaceChild("RightLeg", CubeListBuilder.create(), PartPose.offset(-4.0F, 0.0F, -1.7F));

        RightLeg.addOrReplaceChild("RightUpperLeg_r1", CubeListBuilder.create().texOffs(76, 23).addBox(-2.0F, -6.89F, -4.246F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(0.25F, 5.535F, 3.953F, 0.0873F, 0.0F, 0.0F));

        PartDefinition RightLowerLeg = RightLeg.addOrReplaceChild("RightLowerLeg", CubeListBuilder.create(), PartPose.offset(0.0F, 5.785F, 3.703F));

        RightLowerLeg.addOrReplaceChild("RightLowerLeg_r1", CubeListBuilder.create().texOffs(93, 32).addBox(-2.0F, 3.864F, 2.734F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.25F, -5.275F, -5.575F, -0.2182F, 0.0F, 0.0F));

        RightLowerLeg.addOrReplaceChild("RightFoot", CubeListBuilder.create().texOffs(30, 30).addBox(-2.025F, 0.0F, -2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.25F, 5.715F, -4.328F));

        PartDefinition Tail = LowerTorso.addOrReplaceChild("Tail", CubeListBuilder.create(), PartPose.offset(0.0F, -0.5F, 15.0F));

        PartDefinition TailPrimary = Tail.addOrReplaceChild("TailPrimary", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        TailPrimary.addOrReplaceChild("TailTip_r1", CubeListBuilder.create().texOffs(55, 50).addBox(-1.5F, -2.425F, -0.35F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.01F)), PartPose.offsetAndRotation(0.0F, 2.5F, 6.0F, 1.4835F, 0.0F, 0.0F));

        TailPrimary.addOrReplaceChild("Base_r1", CubeListBuilder.create().texOffs(49, 30).addBox(-1.5F, 1.1F, -0.6F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.5F, 0.0F, 1.1781F, 0.0F, 0.0F));

        partdefinition.addOrReplaceChild("RightArm", CubeListBuilder.create().texOffs(0, 23).addBox(-2.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, 0.5F, -7.0F));

        partdefinition.addOrReplaceChild("LeftArm", CubeListBuilder.create().texOffs(63, 23).addBox(-1.0F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, 0.5F, -7.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
