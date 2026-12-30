package dragonelements.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Armour with the antlers and leaves of the plant dragon. Leaves are flat: their shape is in the texture. */
final class PlantArmorModels {
    private PlantArmorModels() {
    }

    private static void growth(PartDefinition root, float spread) {
        PartDefinition head = root.getChild("head");
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // antler: trunk, two branches and a sprig of leaves
            PartDefinition antler = head.addOrReplaceChild("antler" + side, CubeListBuilder.create().texOffs(0, 32).mirror(left).addBox(-0.5F, -6, -0.5F, 1, 6, 1),
                    PartPose.offsetAndRotation(side * 3.2F, -7.6F, -1.5F, -0.35F, 0, side * spread));
            antler.addOrReplaceChild("fork", CubeListBuilder.create().texOffs(4, 32).mirror(left).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -2.4F, 0, 0.9F, 0, side * 0.25F));
            antler.addOrReplaceChild("high", CubeListBuilder.create().texOffs(4, 32).mirror(left).addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offsetAndRotation(0, -5.6F, 0, -0.3F, 0, side * -0.6F));
            antler.addOrReplaceChild("sprig", CubeListBuilder.create().texOffs(8, 32).mirror(left).addBox(-3, -6, 0, 6, 6, 0), PartPose.offsetAndRotation(0, -3.6F, 0.2F, 0, side * 0.5F, side * 0.35F));
            head.addOrReplaceChild("ear" + side, CubeListBuilder.create().texOffs(24, 32).mirror(left).addBox(0, -3, 0, 0, 5, 7),
                    PartPose.offsetAndRotation(side * 4.4F, -3.5F, -1, 0.3F, side * 0.6F, 0));
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            for (int i = 0; i < 3; i++)  // shoulder made of leaves, one over the other
                arm.addOrReplaceChild("leaf" + i, CubeListBuilder.create().texOffs(38, 32).mirror(left).addBox(0, 0, -3, 0, 7, 6),
                        PartPose.offsetAndRotation(side * (0.4F + i * 1.1F), -2.9F + i * 0.6F, 0, 0, 0, side * (-1.25F + i * 0.36F)));
        }
        PartDefinition body = root.getChild("body");
        for (int side = -1; side <= 1; side += 2)
            body.addOrReplaceChild("back_leaf" + side, CubeListBuilder.create().texOffs(24, 46).mirror(side > 0).addBox(0, 0, 0, 0, 11, 6), PartPose.offsetAndRotation(side * 0.6F, 0.4F, 2.2F, 0.12F, side * 0.55F, 0));
    }

    static MeshDefinition scales(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        growth(root, 0.45F);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 46).addBox(-3.5F, 0, -5, 7, 2, 5), PartPose.offsetAndRotation(0, -8, -4, 0.12F, 0, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 54).addBox(-3.5F, 0, -4, 7, 2, 5), PartPose.offsetAndRotation(0, -1.4F, -4, -0.12F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("calf_leaf", CubeListBuilder.create().texOffs(52, 32).mirror(side > 0).addBox(0, 0, 0, 0, 6, 4),
                    PartPose.offsetAndRotation(side * 1.2F, 4.5F, 2.2F, 0, side * 0.4F, 0));
        return mesh;
    }

    static MeshDefinition dragonsteel(CubeDeformation deformation, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        growth(root, 0.7F);
        // a flower of gold on the brow
        root.getChild("head").addOrReplaceChild("bloom", CubeListBuilder.create().texOffs(8, 38).addBox(-3, -3, 0, 6, 6, 0), PartPose.offsetAndRotation(0, -6.6F, -5.3F, -0.15F, 0, 0));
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
