package dragonelements.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Armour with the horns of a ram, plates of rock and the crystals of the earth dragon. */
final class EarthArmorModels {
    private EarthArmorModels() {
    }

    private static CubeListBuilder crystal(boolean big) {
        return big ? CubeListBuilder.create().texOffs(16, 32).addBox(-1, -6, -1, 2, 6, 2) : CubeListBuilder.create().texOffs(24, 32).addBox(-0.5F, -4, -0.5F, 1, 4, 1);
    }

    private static void rock(PartDefinition root) {
        PartDefinition head = root.getChild("head"), body = root.getChild("body");
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // a horn that curls back, down and to the front again
            PartDefinition a = head.addOrReplaceChild("horn" + side, CubeListBuilder.create().texOffs(0, 32).mirror(left).addBox(-1.5F, -1.5F, 0, 3, 3, 5), PartPose.offsetAndRotation(side * 4.2F, -6.6F, -1.6F, 0.35F, side * 0.75F, 0));
            PartDefinition b = a.addOrReplaceChild("b", CubeListBuilder.create().texOffs(0, 40).mirror(left).addBox(-1.5F, -1, 0, 3, 2, 4), PartPose.offsetAndRotation(0, -0.2F, 4.4F, -1.15F, side * -0.15F, 0));
            PartDefinition c = b.addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 46).mirror(left).addBox(-1, -1, 0, 2, 2, 4), PartPose.offsetAndRotation(0, 0, 3.5F, -1.2F, side * 0.1F, 0));
            c.addOrReplaceChild("d", CubeListBuilder.create().texOffs(0, 52).mirror(left).addBox(-0.5F, -0.5F, 0, 1, 1, 3), PartPose.offsetAndRotation(0, 0, 3.6F, -0.9F, side * 0.3F, 0));
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild("plate_low", CubeListBuilder.create().texOffs(28, 40).mirror(left).addBox(-2.5F, -1, -2.5F, 5, 2, 5), PartPose.offsetAndRotation(side * 2.1F, 0.4F, 0, 0, 0, side * 0.5F));
            arm.addOrReplaceChild("plate_high", CubeListBuilder.create().texOffs(28, 32).mirror(left).addBox(-3, -1, -3, 6, 2, 6), PartPose.offsetAndRotation(side * 1.2F, -2.4F, 0, 0, side * 0.12F, side * 0.28F));
            arm.addOrReplaceChild("crystal_big", crystal(true), PartPose.offsetAndRotation(side * 1.8F, -2.4F, 0.6F, -0.2F, 0.4F, side * 0.55F));
            arm.addOrReplaceChild("crystal_a", crystal(false), PartPose.offsetAndRotation(side * 0.4F, -2.6F, -1.4F, 0.35F, 0.2F, side * 0.2F));
            arm.addOrReplaceChild("crystal_b", crystal(false), PartPose.offsetAndRotation(side * 3, -1.9F, -1.2F, 0.3F, 0, side * 0.95F));
        }
        for (int i = 0; i < 3; i++)  // plates down the back
            body.addOrReplaceChild("spine" + i, CubeListBuilder.create().texOffs(16, 40).addBox(-1, -2, 0, 2, 4, 3), PartPose.offsetAndRotation(0, 1.8F + i * 3.4F, 1.6F, 0.55F, 0, 0));
        body.addOrReplaceChild("back_left", crystal(true), PartPose.offsetAndRotation(2.4F, 3.5F, 2, -0.95F, 0, 0.45F));
        body.addOrReplaceChild("back_right", crystal(true), PartPose.offsetAndRotation(-2.4F, 3.5F, 2, -0.95F, 0, -0.45F));
    }

    static MeshDefinition scales(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        rock(root);
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 47).addBox(-3.5F, 0, -5, 7, 2, 5), PartPose.offsetAndRotation(0, -8, -4, 0.12F, 0, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 54).addBox(-3.5F, 0, -4, 7, 2, 5), PartPose.offsetAndRotation(0, -1.4F, -4, -0.12F, 0, 0));
        head.addOrReplaceChild("nose", crystal(false), PartPose.offsetAndRotation(0, -7.6F, -7, 0.35F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("knee", CubeListBuilder.create().texOffs(16, 53).addBox(-2, -1.5F, -1, 4, 3, 1), PartPose.offsetAndRotation(0, 6.4F, -2.6F, 0.18F, 0, 0));
        return mesh;
    }

    static MeshDefinition dragonsteel(CubeDeformation deformation, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        rock(root);
        // a crown of three crystals over a gem
        head.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(16, 48).addBox(-1.5F, -1.5F, -1, 3, 3, 1), PartPose.offsetAndRotation(0, -6.4F, -4.9F, 0, 0, 0.785F));
        head.addOrReplaceChild("crown", crystal(true), PartPose.offsetAndRotation(0, -8.4F, -3.4F, 0.1F, 0, 0));
        head.addOrReplaceChild("crown_left", crystal(false), PartPose.offsetAndRotation(2, -8.4F, -3.2F, 0.1F, 0, 0.3F));
        head.addOrReplaceChild("crown_right", crystal(false), PartPose.offsetAndRotation(-2, -8.4F, -3.2F, 0.1F, 0, -0.3F));
        for (int side = -1; side <= 1; side += 2)
            if (inner)
                root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("tasset", CubeListBuilder.create().texOffs(46, 32).mirror(side > 0).addBox(-2, 0, -2.5F, 4, 7, 5, deformation),
                        PartPose.offsetAndRotation(side * 0.25F, -0.4F, 0, 0, 0, side * -0.06F));
        return mesh;
    }
}
