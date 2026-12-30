package dragonrealms.faith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonrealms.faith.item.Garment;
import dragonrealms.faith.rig.Rig;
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
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.HashMap;
import java.util.Map;

/** What is worn, with the bones of a player: the suits of the faiths and the symbols at the neck. */
final class Suits {
    private Suits() {
    }

    private static MeshDefinition mesh(Rig rig, String piece) {
        MeshDefinition mesh = new MeshDefinition();
        RigModel.fill(mesh, rig, piece);
        mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }

    static final class Armor implements IClientItemExtensions {
        private final Map<String, HumanoidModel<HumanoidRenderState>> models = new HashMap<>();

        @Override
        public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
            if (!(stack.getItem() instanceof Garment garment)) return original;
            String piece = garment.type == ArmorType.HELMET ? "h" : garment.type == ArmorType.CHESTPLATE ? "c" : garment.type == ArmorType.LEGGINGS ? "l" : "b";
            return this.models.computeIfAbsent(garment.suit.id() + piece, _ -> {
                Rig rig = Rig.get("suit_" + garment.suit.id());
                return new HumanoidModel<>(mesh(rig, piece).getRoot().bake(rig.width, rig.height));
            });
        }
    }

    /** What hangs from the neck follows the chest, a little farther out over armour. */
    private record Neck(PartPose chest, boolean shown, boolean dressed) {
    }

    private static final class NeckModel extends Model<Neck> {
        private final ModelPart body;

        NeckModel(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            this.body = root.getChild("body");
        }

        @Override
        public void setupAnim(Neck state) {
            super.setupAnim(state);
            this.body.loadPose(state.chest);
            this.body.visible = state.shown;
            if (!state.dressed) return;
            this.body.xScale = 1.12F;
            this.body.zScale = 1.5F;
        }
    }

    static final class Symbol implements ICurioRenderer {
        private final String name;
        private NeckModel model;

        Symbol(String name) {
            this.name = name;
        }

        @Override
        public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext context, PoseStack pose, SubmitNodeCollector collector, int light, S state,
                                                                                                RenderLayerParent<S, M> parent, EntityRendererProvider.Context provider, float yRot, float xRot) {
            if (state.isInvisible || !(parent.getModel() instanceof HumanoidModel<?> body) || !(state instanceof HumanoidRenderState human)) return;
            Rig rig = Rig.get(this.name);
            if (this.model == null) this.model = new NeckModel(mesh(rig, "w").getRoot().bake(rig.width, rig.height));
            boolean dressed = human.chestEquipment.has(DataComponents.EQUIPPABLE) && !human.chestEquipment.has(DataComponents.GLIDER);
            // in first person a mod may show only some parts of the body
            var visibility = human.getModelPartVisibility();
            boolean shown = visibility != null && visibility.containsKey("body") ? visibility.getBoolean("body") : body.body.visible;
            collector.submitModel(this.model, new Neck(body.body.storePose(), shown, dressed), pose, RenderTypes.entityCutout(RigModel.get(this.name).texture), light, LivingEntityRenderer.getOverlayCoords(state, 0), -1, null, state.outlineColor);
        }
    }
}
