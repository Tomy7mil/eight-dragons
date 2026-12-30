package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;

import java.util.EnumMap;
import java.util.Map;

/** The body of a player with long hair, beards, hats and a face that moves. The same class wears the armour, without all that. */
final class PersonModel extends PlayerModel {
    private final Map<Skins.Part, ModelPart> extras = new EnumMap<>(Skins.Part.class);

    PersonModel(ModelPart root, boolean slim) {
        super(root, slim);
        for (Skins.Part part : Skins.Part.values()) {
            ModelPart parent = part == Skins.Part.POUCH ? this.body : this.head;
            if (parent.hasChild(part.id)) this.extras.put(part, parent.getChild(part.id));
        }
    }

    private static void box(PartDefinition parent, Skins.Part part, float x, float y, float z, float w, float h, float d, float grow, PartPose pose) {
        parent.addOrReplaceChild(part.id, CubeListBuilder.create().texOffs(part.u, part.v).addBox(x, y, z, w, h, d, new CubeDeformation(grow)), pose);
    }

    static LayerDefinition layer(boolean slim) {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
        PartDefinition head = mesh.getRoot().getChild("head"), body = mesh.getRoot().getChild("body");
        box(head, Skins.Part.MANE, -4, 0, 0, 8, 10, 2, 0.25F, PartPose.offset(0, -0.8F, 2.35F));
        box(head, Skins.Part.PONY, -1.5F, 0, 0, 3, 8, 2, 0.1F, PartPose.offset(0, -4.2F, 4.2F));
        box(head, Skins.Part.BUN, -2, -2, 0, 4, 4, 3, 0, PartPose.offset(0, -4.6F, 4.1F));
        box(head, Skins.Part.BEARD, -3, 0, -1, 6, 6, 2, 0.05F, PartPose.offset(0, -1.1F, -3.55F));
        box(head, Skins.Part.BRIM, -6, 0, -6, 12, 1, 12, 0.35F, PartPose.offsetAndRotation(0, -6.9F, 0, -0.07F, 0, 0));
        box(head, Skins.Part.CROWN, -4, -4, -4, 8, 4, 8, 0.62F, PartPose.offsetAndRotation(0, -7, 0, -0.07F, 0, 0));
        box(head, Skins.Part.CONE1, -3, -3, -3, 6, 3, 6, 0.3F, PartPose.offsetAndRotation(0, -11.4F, 0.4F, -0.16F, 0, 0.05F));
        box(head, Skins.Part.CONE2, -2, -3, -2, 4, 3, 4, 0.2F, PartPose.offsetAndRotation(0.2F, -14.2F, 1, -0.38F, 0, 0.12F));
        box(head, Skins.Part.CONE3, -1, -3, -1, 2, 3, 2, 0.1F, PartPose.offsetAndRotation(0.5F, -16.7F, 2.1F, -0.75F, 0, 0.2F));
        box(head, Skins.Part.LIDS, -4, -4.5F, -4.02F, 8, 2, 0, 0, PartPose.ZERO);
        box(head, Skins.Part.MOUTH, -2, -2, -4.03F, 4, 2, 0, 0, PartPose.ZERO);
        box(body, Skins.Part.POUCH, -2, 0, -1, 4, 4, 2, -0.1F, PartPose.offsetAndRotation(4.4F, 9.2F, -0.6F, 0, -1.45F, 0));
        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        if (!(state instanceof PersonState person)) return;
        if (person.age.child()) {
            float big = person.age.head;
            this.head.xScale = this.head.zScale = big;
            this.head.yScale = big / 0.93F;
        }
        if (person.age == dragonrealms.people.Age.BABY) {
            // a bundle: only the head looks out of it
            this.leftArm.visible = this.rightArm.visible = this.leftLeg.visible = this.rightLeg.visible = false;
            this.body.xScale = 0.98F;
            this.body.yScale = 1.02F;
            this.body.zScale = 1.75F;
        }
        if (this.extras.isEmpty()) return;
        boolean helmet = !state.headEquipment.isEmpty(), hatless = helmet || state.pose == net.minecraft.world.entity.Pose.SLEEPING;
        this.extras.forEach((part, model) -> model.visible = person.painted.parts().contains(part) && switch (part) {
            case LIDS -> person.blinks;
            case MOUTH -> person.speaks;
            case BRIM, CROWN, CONE1, CONE2, CONE3 -> !hatless;
            case BUN -> !helmet;
            default -> true;
        });
        if (helmet) this.hat.visible = false;
        // hair and beards hang down whatever the head does
        float nod = this.head.xRot, walk = Math.min(1, state.walkAnimationSpeed);
        this.extras.get(Skins.Part.MANE).xRot = Math.clamp(-nod * 0.9F, -0.5F, 0.35F) + 0.06F + walk * 0.12F;
        this.extras.get(Skins.Part.PONY).xRot = Math.clamp(-nod * 0.9F, -0.3F, 0.6F) + 0.22F + walk * 0.3F;
        this.extras.get(Skins.Part.BEARD).xRot = Math.clamp(-nod * 0.8F, -0.6F, 0.35F) - 0.05F;
    }

    @Override
    public void translateToHand(AvatarRenderState state, HumanoidArm arm, PoseStack stack) {
        super.translateToHand(state, arm, stack);
        if (state instanceof PersonState person) Poser.ONE.elbow(person, arm, stack);
    }
}
