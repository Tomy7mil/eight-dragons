package dragonelements.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Armour with the horns and the starry sails of the arcane dragon. The sails are flat: their shape is in the texture. */
final class ArcaneArmorModels {
    private ArcaneArmorModels() {
    }

    private static void horns(PartDefinition root, float rise) {
        PartDefinition head = root.getChild("head"), body = root.getChild("body");
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // long horns that go back and lie down at the end
            head.addOrReplaceChild("horn" + side, CubeListBuilder.create().texOffs(0, 32).mirror(left).addBox(-1, -1, 0, 2, 2, 5), PartPose.offsetAndRotation(side * 2.9F, -8, -1.6F, 0.72F + rise, side * 0.30F, 0))
                    .addOrReplaceChild("half", CubeListBuilder.create().texOffs(14, 32).mirror(left).addBox(-1, -1, 0, 2, 2, 4), PartPose.offsetAndRotation(0, 0, 4.6F, -0.30F, side * -0.14F, 0))
                    .addOrReplaceChild("end", CubeListBuilder.create().texOffs(26, 32).mirror(left).addBox(-0.5F, -0.5F, 0, 1, 1, 4), PartPose.offsetAndRotation(0, 0, 3.7F, -0.42F, side * -0.12F, 0));
            // a small sail behind each cheek
            head.addOrReplaceChild("ear" + side, CubeListBuilder.create().texOffs(0, 39).mirror(left).addBox(0, -4.5F, 0, 0, 9, 8), PartPose.offsetAndRotation(side * 4.6F, -3.4F, -0.6F, 0.06F, side * 0.62F, side * 0.1F));
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            for (int i = 0; i < 3; i++)  // spikes on the shoulder
                arm.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(36, 32).mirror(left).addBox(-0.5F, -0.5F, 0, 1, 1, 3),
                        PartPose.offsetAndRotation(side * (1.6F + i * 0.4F), -2.4F + i * 1.5F, -1.4F + i * 1.3F, 0.5F, side * (1.15F - i * 0.1F), 0));
            // folded sails on the back
            for (int i = 0; i < 2; i++)
                body.addOrReplaceChild("sail" + side + i, CubeListBuilder.create().texOffs(16, 39).mirror(left).addBox(0, 0, 0, 0, 14, 9),
                        PartPose.offsetAndRotation(side * (1.2F + i * 1.5F), 0.3F + i * 0.8F, 2.2F, 0.10F, side * (0.42F + i * 0.48F), side * -(0.06F + i * 0.10F)));
        }
    }

    static MeshDefinition scales(CubeDeformation deformation) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        horns(root, 0);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(36, 46).addBox(-3.5F, 0, -5, 7, 2, 5), PartPose.offsetAndRotation(0, -8, -4, 0.12F, 0, 0));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 54).addBox(-3.5F, 0, -4, 7, 2, 5), PartPose.offsetAndRotation(0, -1.4F, -4, -0.12F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            root.getChild(side > 0 ? "left_leg" : "right_leg").addOrReplaceChild("calf_sail", CubeListBuilder.create().texOffs(44, 32).mirror(side > 0).addBox(0, 0, 0, 0, 6, 4),
                    PartPose.offsetAndRotation(side * 1.2F, 4.5F, 2.2F, 0.25F, side * 0.35F, 0));
        return mesh;
    }

    static MeshDefinition dragonsteel(CubeDeformation deformation, boolean inner) {
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        horns(root, 0.16F);
        root.getChild("head").addOrReplaceChild("gem", CubeListBuilder.create().texOffs(54, 32).addBox(-1, -1, 0, 2, 2, 1), PartPose.offsetAndRotation(0, -6.4F, -5.6F, 0, 0, 0.785F));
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
