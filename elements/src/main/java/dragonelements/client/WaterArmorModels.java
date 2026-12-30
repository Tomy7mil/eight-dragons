package dragonelements.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Armour with the fins of the water dragon. The fins are flat: their shape is in the texture. */
final class WaterArmorModels {
    private WaterArmorModels() {
    }

    private static void fins(PartDefinition root, float ears) {
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 32).addBox(0, -8, 0, 0, 8, 12), PartPose.offsetAndRotation(0, -6.5F, -4.5F, 0.12F, 0, 0));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            head.addOrReplaceChild("ear" + side, CubeListBuilder.create().texOffs(24, 32).mirror(left).addBox(0, -4, 0, 0, 7, 7),
                    PartPose.offsetAndRotation(side * 4.4F, -4, -1.5F, 0.25F, side * ears, 0));
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild("arm_fin", CubeListBuilder.create().texOffs(38, 32).mirror(left).addBox(0, 0, 0, 0, 8, 4),
                    PartPose.offsetAndRotation(side * 1.6F, 1, 2.2F, 0, side * 0.35F, 0));
        }
        root.getChild("body").addOrReplaceChild("back_fin", CubeListBuilder.create().texOffs(24, 46).addBox(0, 0, 0, 0, 10, 6), PartPose.offset(0, 0.5F, 2.3F));
    }

    static MeshDefinition scales(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        fins(root, 0.5F);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 46).addBox(-3.5F, 0, -5, 7, 2, 5), PartPose.offsetAndRotation(0, -8, -4, 0.12F, 0, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 54).addBox(-3.5F, 0, -4, 7, 2, 5), PartPose.offsetAndRotation(0, -1.4F, -4, -0.12F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("calf_fin", CubeListBuilder.create().texOffs(46, 32).mirror(side > 0).addBox(0, 0, 0, 0, 6, 4),
                    PartPose.offsetAndRotation(side * 1.2F, 4.5F, 2.2F, 0, side * 0.3F, 0));
        return mesh;
    }

    static MeshDefinition dragonsteel(CubeDeformation deformation, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        fins(root, 0.75F);
        PartDefinition head = root.getChild("head");
        // the three points of a trident on the brow
        for (int i = -1; i <= 1; i++)
            head.addOrReplaceChild("point" + i, CubeListBuilder.create().texOffs(56, 46).addBox(-0.5F, i == 0 ? -7 : -6, -0.5F, 1, i == 0 ? 7 : 6, 1),
                    PartPose.offsetAndRotation(i * 2.6F, -7.6F, -4.9F, 0.2F, 0, i * 0.22F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(36, 46).mirror(left).addBox(-2.5F, -2, -2.5F, 5, 4, 5, deformation),
                    PartPose.offsetAndRotation(side * 1.3F, -1, 0, 0, 0, side * 0.18F));
            arm.addOrReplaceChild("shoulder_low", CubeListBuilder.create().texOffs(36, 46).mirror(left).addBox(-2.5F, 0, -2.5F, 5, 4, 5),
                    PartPose.offsetAndRotation(side * 1.4F, 0.6F, 0, 0, 0, side * 0.05F));
            if (inner)
                root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild("tasset", CubeListBuilder.create().texOffs(46, 32).mirror(left).addBox(-2, 0, -2.5F, 4, 7, 5, deformation),
                        PartPose.offsetAndRotation(side * 0.25F, -0.4F, 0, 0, 0, side * -0.06F));
        }
        return mesh;
    }
}
