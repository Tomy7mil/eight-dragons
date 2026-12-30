package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import olympus.item.ArmorItem;
import olympus.rig.Rig;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.EnumMap;
import java.util.Map;

/** What the players wear: the two suits of armour and the relics of the body, with the bones of a player. */
final class Suits {
    private static final String[] BODY = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

    private Suits() {
    }

    private static MeshDefinition mesh(Rig rig, String piece) {
        MeshDefinition mesh = new MeshDefinition();
        RigModel.fill(mesh, rig, piece);
        mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }

    static final class Armor implements IClientItemExtensions {
        private final Map<ArmorType, HumanoidModel<HumanoidRenderState>> models = new EnumMap<>(ArmorType.class);

        @Override
        public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
            if (!(stack.getItem() instanceof ArmorItem armor)) return original;
            return this.models.computeIfAbsent(armor.type, type -> {
                Rig rig = Rig.get(armor.divine ? "olympian_gold" : "celestial_bronze");
                return new HumanoidModel<>(mesh(rig, type == ArmorType.HELMET ? "h" : type == ArmorType.CHESTPLATE ? "c" : type == ArmorType.LEGGINGS ? "l" : "b").getRoot().bake(rig.width, rig.height));
            });
        }
    }

    /** @param bones where the parts of the body of the wearer are; @param shown whether they are drawn: in first person a mod may show only some; @param close whether it lies close to the skin; @param sway degrees, for what hangs; @param beat for wings */
    private record Worn(PartPose[] bones, Joint[] joints, boolean[] shown, boolean[] dressed, boolean close, float sway, float beat) {
    }

    private static final class WornModel extends Model<Worn> {
        private final ModelPart[] bones = new ModelPart[BODY.length];

        WornModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            for (int i = 0; i < BODY.length; i++) this.bones[i] = root.getChild(BODY[i]);
        }

        @Override
        public void setupAnim(Worn state) {
            super.setupAnim(state);
            for (int i = 0; i < this.bones.length; i++) {
                ModelPart bone = this.bones[i];
                bone.loadPose(state.bones[i]);
                if (state.joints[i] != null) state.joints[i].give(bone);
                bone.visible = state.shown[i];
                // over the armour that is already there
                if (state.dressed[i]) {
                    bone.xScale = i == 0 ? 1.13F : state.close ? 1.3F : 1.1F;
                    bone.yScale = i == 0 ? 1.06F : 1.02F;
                    bone.zScale = i == 0 ? 1.13F : 1.32F;
                }
            }
            this.root().getAllParts().forEach(part -> {
                if (part.hasChild("w_cape")) part.getChild("w_cape").xRot += state.sway * Mth.DEG_TO_RAD;
                if (part.hasChild("w_tail")) part.getChild("w_tail").xRot += state.sway * 0.8F * Mth.DEG_TO_RAD;
                for (int side = -1; side < 2; side += 2)
                    for (int i = 0; i < 3; i++) {
                        String wing = "w_wing_" + (side < 0 ? "right" : "left") + i;
                        if (part.hasChild(wing)) part.getChild(wing).yRot += side * state.beat * (1 - i * 0.2F) * Mth.DEG_TO_RAD;
                    }
            });
        }
    }

    /** Curios only asks for the slots that are set to be shown. */
    static final class Relic implements ICurioRenderer {
        private final String name;
        /** made to lie close to the skin: over armour it has to be wider */
        private final boolean close;
        private WornModel model;

        Relic(String name) {
            this.name = name;
            this.close = name.equals("draupnir") || name.equals("loki_shoes");
        }

        @Override
        public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext context, PoseStack pose, SubmitNodeCollector collector, int light, S state,
                                                                                                RenderLayerParent<S, M> parent, EntityRendererProvider.Context provider, float yRot, float xRot) {
            if (state.isInvisible || !(parent.getModel() instanceof HumanoidModel<?> body) || !(state instanceof HumanoidRenderState human)) return;
            Rig rig = Rig.get(this.name);
            if (this.model == null) this.model = new WornModel(mesh(rig, "w").getRoot().bake(rig.width, rig.height));
            ModelPart[] parts = {body.head, body.body, body.rightArm, body.leftArm, body.rightLeg, body.leftLeg};
            PartPose[] bones = new PartPose[parts.length];
            Joint[] joints = new Joint[parts.length];
            boolean[] shown = new boolean[parts.length];
            var visibility = human.getModelPartVisibility();
            for (int i = 0; i < parts.length; i++) {
                bones[i] = parts[i].storePose();
                joints[i] = Joint.of(parts[i]);
                shown[i] = visibility != null && visibility.containsKey(BODY[i]) ? visibility.getBoolean(BODY[i]) : parts[i].visible;
            }
            boolean chest = armor(human.chestEquipment), feet = armor(human.feetEquipment);
            float speed = Math.min(1, human.walkAnimationSpeed), age = human.ageInTicks;
            Worn worn = new Worn(bones, joints, shown, new boolean[]{armor(human.headEquipment), chest, chest, chest, feet, feet}, this.close, speed * 34 + Mth.sin(age * 0.07F) * 2.5F + Mth.sin(human.walkAnimationPos * 0.66F) * speed * 7,
                    18 + Mth.sin(age * (0.12F + speed * 0.5F)) * (8 + speed * 16));
            RigModel look = RigModel.get(this.name);
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
            collector.submitModel(this.model, worn, pose, RenderTypes.entityCutout(look.texture), light, overlay, -1, null, state.outlineColor);
            if (look.glow != null) collector.order(1).submitModel(this.model, worn, pose, RenderTypes.entityTranslucentEmissive(look.glow), 0xF000F0, OverlayTexture.NO_OVERLAY, -1, null, 0);
        }

        private static boolean armor(ItemStack stack) {
            return stack.has(DataComponents.EQUIPPABLE) && !stack.has(DataComponents.GLIDER);
        }
    }
}
