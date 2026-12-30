package dragonelements.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Armour with the wings and plumes of the wind dragon. The feathers are flat: their shape is in the texture. */
final class WindArmorModels {
    private WindArmorModels() {
    }

    private static void plumes(PartDefinition root, float spread) {
        PartDefinition head = root.getChild("head"), body = root.getChild("body");
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // a wing on each side of the helmet
            head.addOrReplaceChild("wing" + side, CubeListBuilder.create().texOffs(0, 32).mirror(left).addBox(0, -8, 0, 0, 9, 10),
                    PartPose.offsetAndRotation(side * 4.5F, -3.6F, -2.2F, 0.18F, side * spread, side * 0.12F));
            head.addOrReplaceChild("crest" + side, CubeListBuilder.create().texOffs(0, 45).mirror(left).addBox(0, -6, 0, 0, 6, 9),
                    PartPose.offsetAndRotation(side * 1.2F, -7.4F, -2.5F, 0.1F, side * 0.18F, side * 0.3F));
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            for (int i = 0; i < 3; i++)  // shoulder made of plumes, one over the other
                arm.addOrReplaceChild("plume" + i, CubeListBuilder.create().texOffs(32, 32).mirror(left).addBox(0, 0, -3, 0, 7, 6),
                        PartPose.offsetAndRotation(side * (0.5F + i * 1.1F), -3 + i * 0.6F, 0, 0, 0, side * (-1.2F + i * 0.36F)));
            for (int i = 0; i < 3; i++)  // folded wings on the back
                body.addOrReplaceChild("back" + side + i, CubeListBuilder.create().texOffs(20, 32).mirror(left).addBox(0, 0, 0, 0, 14, 6),
                        PartPose.offsetAndRotation(side * (0.8F + i * 1.1F), 0.2F + i * 0.5F, 2.2F, 0.10F + i * 0.05F, side * (0.35F + i * 0.36F), side * -(0.05F + i * 0.11F)));
        }
    }

    static MeshDefinition scales(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        plumes(root, 0.42F);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 46).addBox(-3.5F, 0, -5, 7, 2, 5), PartPose.offsetAndRotation(0, -8, -4, 0.12F, 0, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 54).addBox(-3.5F, 0, -4, 7, 2, 5), PartPose.offsetAndRotation(0, -1.4F, -4, -0.12F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("calf_plume", CubeListBuilder.create().texOffs(44, 32).mirror(side > 0).addBox(0, 0, 0, 0, 6, 4),
                    PartPose.offsetAndRotation(side * 1.2F, 4.5F, 2.2F, 0.25F, side * 0.35F, 0));
        return mesh;
    }

    static MeshDefinition dragonsteel(CubeDeformation deformation, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        plumes(root, 0.6F);
        root.getChild("head").addOrReplaceChild("gem", CubeListBuilder.create().texOffs(18, 54).addBox(-1, -1, 0, 2, 2, 1), PartPose.offsetAndRotation(0, -6.4F, -5.6F, 0, 0, 0.785F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(36, 46).mirror(left).addBox(-2.5F, -2, -2.5F, 5, 4, 5, deformation),
                    PartPose.offsetAndRotation(side * 1.1F, -0.6F, 0, 0, 0, side * 0.12F));
            if (inner)
                root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild("tasset", CubeListBuilder.create().texOffs(46, 32).mirror(left).addBox(-2, 0, -2.5F, 4, 7, 5, deformation),
                        PartPose.offsetAndRotation(side * 0.25F, -0.4F, 0, 0, 0, side * -0.06F));
        }
        return mesh;
    }
}
