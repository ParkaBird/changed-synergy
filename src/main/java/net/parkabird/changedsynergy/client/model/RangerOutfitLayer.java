package net.parkabird.changedsynergy.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Garment groups from LatexMuntjacMale_Ranger, without the wearer's geometry. */
public final class RangerOutfitLayer {
    private RangerOutfitLayer() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition RightLeg = root.addOrReplaceChild("RightLeg", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition RightLowerLeg = RightLeg.addOrReplaceChild("RightLowerLeg", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition Outfit_LowerLegR = RightLowerLeg.addOrReplaceChild("Outfit_LowerLegR", CubeListBuilder.create(), PartPose.ZERO);
        Outfit_LowerLegR.addOrReplaceChild("Ranger_RightPuttee_r1", CubeListBuilder.create().texOffs(96, 91).addBox(-1.99F, -0.12F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.131F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));
        PartDefinition Outfit_ThighR = RightLeg.addOrReplaceChild("Outfit_ThighR", CubeListBuilder.create(), PartPose.ZERO);
        Outfit_ThighR.addOrReplaceChild("Ranger_RightKneeFold_r1", CubeListBuilder.create().texOffs(60, 90).addBox(-2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.163F)), PartPose.offsetAndRotation(0.0F, 5.33F, -1.6F, 0.7156F, 0.0F, 0.0F));
        Outfit_ThighR.addOrReplaceChild("Ranger_RightTrousers_r1", CubeListBuilder.create().texOffs(32, 90).addBox(-2.0F, -0.04F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.191F)), PartPose.offsetAndRotation(0.0F, -0.07F, 0.06F, -0.2182F, 0.0F, 0.0F));

        PartDefinition LeftLeg = root.addOrReplaceChild("LeftLeg", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition LeftLowerLeg = LeftLeg.addOrReplaceChild("LeftLowerLeg", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition Outfit_LowerLegL = LeftLowerLeg.addOrReplaceChild("Outfit_LowerLegL", CubeListBuilder.create(), PartPose.ZERO);
        Outfit_LowerLegL.addOrReplaceChild("Ranger_LeftPuttee_r1", CubeListBuilder.create().texOffs(48, 101).addBox(-2.01F, -0.12F, -2.9F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.131F)), PartPose.offsetAndRotation(0.0F, -2.125F, 1.95F, 0.8727F, 0.0F, 0.0F));
        PartDefinition Outfit_ThighL = LeftLeg.addOrReplaceChild("Outfit_ThighL", CubeListBuilder.create(), PartPose.ZERO);
        Outfit_ThighL.addOrReplaceChild("Ranger_LeftKneeFold_r1", CubeListBuilder.create().texOffs(32, 101).addBox(-2.0F, -0.5F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.163F)), PartPose.offsetAndRotation(0.0F, 5.33F, -1.6F, 0.7156F, 0.0F, 0.0F));
        Outfit_ThighL.addOrReplaceChild("Ranger_LeftTrousers_r1", CubeListBuilder.create().texOffs(16, 96).addBox(-2.0F, -0.04F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.191F)), PartPose.offsetAndRotation(0.0F, -0.07F, 0.06F, -0.2182F, 0.0F, 0.0F));

        PartDefinition Head = root.addOrReplaceChild("Head", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition Outfit_RangerHat = Head.addOrReplaceChild("Outfit_RangerHat", CubeListBuilder.create().texOffs(0, 64).addBox(-5.0F, -0.48F, -6.16F, 10.0F, 1.0F, 12.0F, new CubeDeformation(-0.185F))
                .texOffs(88, 64).addBox(-4.5F, -2.12F, -4.53F, 9.0F, 2.0F, 9.0F, new CubeDeformation(-0.055F))
                .texOffs(44, 74).addBox(-3.5F, -2.68F, -4.37F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.14F))
                .texOffs(62, 74).addBox(-3.5F, -2.68F, 2.02F, 7.0F, 1.0F, 2.0F, new CubeDeformation(-0.14F)), PartPose.offset(0.0F, -7.5F, 0.0F));
        Outfit_RangerHat.addOrReplaceChild("Ranger_CanopyBud_r1", CubeListBuilder.create().texOffs(124, 64).addBox(-0.5F, -1.75F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.145F)), PartPose.offsetAndRotation(-2.28F, -0.71F, -4.8F, 0.1745F, 0.0F, -0.0698F));
        Outfit_RangerHat.addOrReplaceChild("Ranger_CanopyLeaf_r1", CubeListBuilder.create().texOffs(86, 75).addBox(-1.0F, -2.61F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.3F)), PartPose.offsetAndRotation(-2.36F, -0.75F, -4.71F, 0.0698F, -0.0873F, -0.6283F));
        Outfit_RangerHat.addOrReplaceChild("Ranger_PeakPin_r1", CubeListBuilder.create().texOffs(80, 74).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.285F)), PartPose.offsetAndRotation(0.0F, -1.26F, -4.62F, 0.0F, 0.0F, 0.7854F));
        Outfit_RangerHat.addOrReplaceChild("Ranger_LeftCurledEdge_r1", CubeListBuilder.create().texOffs(66, 64).addBox(-0.15F, -0.51F, -4.75F, 2.0F, 1.0F, 9.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(4.52F, 0.03F, 0.0F, 0.0F, 0.0F, -0.192F));
        Outfit_RangerHat.addOrReplaceChild("Ranger_RightCurledEdge_r1", CubeListBuilder.create().texOffs(44, 64).addBox(-1.85F, -0.51F, -4.75F, 2.0F, 1.0F, 9.0F, new CubeDeformation(-0.2F)), PartPose.offsetAndRotation(-4.52F, 0.03F, 0.0F, 0.0F, 0.0F, 0.192F));

        PartDefinition Torso = root.addOrReplaceChild("Torso", CubeListBuilder.create(), PartPose.ZERO);
        Torso.addOrReplaceChild("Outfit_FieldJacket", CubeListBuilder.create().texOffs(96, 75).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.237F))
                .texOffs(54, 77).addBox(0.88F, 3.55F, -2.946F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.16F))
                .texOffs(62, 77).addBox(-3.86F, 3.4F, -2.912F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.17F)), PartPose.ZERO);
        // The yoke has an open front. Back it with jacket fabric on deeper chests.
        PartDefinition yoke = Torso.addOrReplaceChild("JacketYoke", CubeListBuilder.create()
                .texOffs(0, 77).addBox(-4.0F, 0.1F, -2.0F, 8.0F, 3.0F, 4.0F, new CubeDeformation(0.326F)), PartPose.ZERO);
        yoke.addOrReplaceChild("Lining", CubeListBuilder.create().texOffs(96, 75)
                .addBox(-4, 0.1F, -2, 8, 3, 4, new CubeDeformation(0.25F)), PartPose.ZERO);
        PartDefinition Outfit_Neckerchief = Torso.addOrReplaceChild("Outfit_Neckerchief", CubeListBuilder.create().texOffs(24, 77).addBox(-4.0F, -1.08F, -2.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.455F)), PartPose.offset(0.0F, 1.5F, 0.0F));
        Outfit_Neckerchief.addOrReplaceChild("Ranger_Knot_r1", CubeListBuilder.create().texOffs(48, 77).addBox(-1.0F, -1.0F, -0.55F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.16F)), PartPose.offsetAndRotation(0.33F, 0.54F, -2.67F, 0.0F, 0.0F, 0.1571F));
        Outfit_Neckerchief.addOrReplaceChild("Ranger_ScarfDrop_r1", CubeListBuilder.create().texOffs(120, 75).addBox(-1.0F, -0.32F, -0.46F, 2.0F, 3.0F, 1.0F, new CubeDeformation(-0.16F)), PartPose.offsetAndRotation(0.33F, 0.18F, -2.51F, -0.1571F, 0.0F, -0.2094F));
        PartDefinition Outfit_DutyBelt = Torso.addOrReplaceChild("Outfit_DutyBelt", CubeListBuilder.create().texOffs(70, 79).addBox(-4.0F, 0.34F, -2.0F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.356F))
                .texOffs(120, 79).addBox(-1.61F, -0.17F, -3.105F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.21F))
                .texOffs(124, 67).addBox(2.74F, -0.18F, -3.02F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.17F))
                .texOffs(124, 70).addBox(-3.04F, -3.4F, 2.705F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.082F)), PartPose.offset(0.0F, 9.5F, 0.0F));
        Outfit_DutyBelt.addOrReplaceChild("Ranger_Canteen_r1", CubeListBuilder.create().texOffs(40, 83).addBox(-0.95F, -0.75F, -0.35F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.028F)), PartPose.offsetAndRotation(-2.6F, -1.88F, 2.475F, 0.0F, 0.0F, -0.1047F));
        PartDefinition Outfit_MapCase = Torso.addOrReplaceChild("Outfit_MapCase", CubeListBuilder.create().texOffs(24, 83).addBox(-4.19F, -2.46F, -2.8F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.21F)), PartPose.offset(0.0F, 2.0F, 0.0F));
        Outfit_MapCase.addOrReplaceChild("Ranger_MapFold_r1", CubeListBuilder.create().texOffs(120, 82).addBox(-0.62F, -1.48F, -1.32F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.16F))
                .texOffs(0, 84).addBox(-1.46F, 0.17F, -2.41F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F))
                .texOffs(60, 81).addBox(-1.48F, -0.27F, -1.91F, 3.0F, 4.0F, 2.0F, new CubeDeformation(-0.075F)), PartPose.offsetAndRotation(2.16F, 5.23F, -2.3F, -0.2618F, 0.0F, 0.0F));
        Outfit_MapCase.addOrReplaceChild("Ranger_BackStrap_r1", CubeListBuilder.create().texOffs(54, 81).addBox(-1.0F, -0.8F, -0.5F, 2.0F, 11.0F, 1.0F, new CubeDeformation(-0.18F)), PartPose.offsetAndRotation(-3.22F, -1.18F, 2.476F, 0.0F, 0.0F, -0.6109F));
        Outfit_MapCase.addOrReplaceChild("Ranger_ShoulderStrap_r1", CubeListBuilder.create().texOffs(48, 80).addBox(-1.0F, -0.7F, -0.5F, 2.0F, 11.0F, 1.0F, new CubeDeformation(-0.216F)), PartPose.offsetAndRotation(-3.27F, -1.42F, -2.486F, 0.0F, 0.0F, -0.6109F));
        Torso.addOrReplaceChild("Outfit_RainRoll", CubeListBuilder.create().texOffs(70, 84).addBox(-3.5F, -1.68F, -0.09F, 7.0F, 3.0F, 3.0F, new CubeDeformation(-0.045F))
                .texOffs(10, 84).addBox(-2.55F, -1.68F, -0.09F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.055F))
                .texOffs(120, 85).addBox(1.55F, -1.68F, -0.09F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.055F)), PartPose.offset(0.0F, 4.5F, 2.15F));

        PartDefinition RightArm = root.addOrReplaceChild("RightArm", CubeListBuilder.create(), PartPose.ZERO);
        RightArm.addOrReplaceChild("Outfit_ArmR", CubeListBuilder.create().texOffs(0, 90).addBox(-3.0F, -1.94F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.176F))
                .texOffs(16, 90).addBox(-3.0F, 4.6F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.269F)), PartPose.ZERO);

        PartDefinition LeftArm = root.addOrReplaceChild("LeftArm", CubeListBuilder.create(), PartPose.ZERO);
        LeftArm.addOrReplaceChild("Outfit_ArmL", CubeListBuilder.create().texOffs(112, 91).addBox(-1.0F, -1.94F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.176F))
                .texOffs(48, 95).addBox(-1.0F, 4.6F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.269F))
                .texOffs(76, 90).addBox(2.69F, -1.49F, -2.5F, 1.0F, 6.0F, 5.0F, new CubeDeformation(-0.445F)), PartPose.ZERO);

        // Straight legs have no animated knee. Keep the same trouser and puttee UV islands.
        straightLeg(root, "LeftStraight", 16, 96, 48, 101);
        straightLeg(root, "RightStraight", 32, 90, 96, 91);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void straightLeg(PartDefinition root, String name, int u, int v, int shinU, int shinV) {
        root.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(u, v).addBox(-2, 0, -2, 4, 7, 4, new CubeDeformation(0.19F))
                .texOffs(shinU, shinV).addBox(-2, 6, -2, 4, 6, 4, new CubeDeformation(0.13F)), PartPose.ZERO);
    }
}
