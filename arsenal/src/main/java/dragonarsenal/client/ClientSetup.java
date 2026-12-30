package dragonarsenal.client;

import dragonarsenal.Content;
import dragonarsenal.DragonArsenal;
import dragonarsenal.Worn;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import olympus.client.RigModel;
import olympus.rig.Rig;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = DragonArsenal.ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new Shapes(), Content.CLOTHES.values().stream().flatMap(m -> m.values().stream()).map(i -> (Item) i.get()).toArray(Item[]::new));
    }

    /** With the clothes of an archer one walks on while the string is drawn. */
    @SubscribeEvent
    public static void onWalk(net.neoforged.neoforge.client.event.MovementInputUpdateEvent event) {
        if (!event.getEntity().isUsingItem() || !(event.getEntity().getUseItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem) || !dragonarsenal.Bows.whole(event.getEntity())) return;
        float kept = event.getEntity().getUseItem().getOrDefault(net.minecraft.core.component.DataComponents.USE_EFFECTS, net.minecraft.world.item.component.UseEffects.DEFAULT).speedMultiplier();
        if (kept > 0 && kept < dragonarsenal.Bows.STRIDE) event.getInput().moveVector = event.getInput().moveVector.scale(dragonarsenal.Bows.STRIDE / kept);
    }

    /** The clothes of a suit hang from the bones of the player; each piece takes those whose name begins with its letter. */
    private static final class Shapes implements IClientItemExtensions {
        private final Map<String, HumanoidModel<HumanoidRenderState>> models = new HashMap<>();

        @Override
        public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
            if (!(stack.getItem() instanceof Worn worn)) return original;
            String piece = switch (worn.type()) {
                case HELMET -> "h";
                case CHESTPLATE -> "c";
                case LEGGINGS -> "l";
                default -> "b";
            };
            return this.models.computeIfAbsent(worn.suit().look() + piece, _ -> {
                Rig rig = Rig.get(DragonArsenal.ID + ":" + worn.suit().look());
                MeshDefinition mesh = new MeshDefinition();
                RigModel.fill(mesh, rig, piece);
                mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
                return new HumanoidModel<>(mesh.getRoot().bake(rig.width, rig.height));
            });
        }
    }
}
