package dragonrelics.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How thick a piece of armour is at the height where a relic is worn, read from its own body and picture: many sleeves end at the elbow, others go down to the fingers,
 * and a bracelet has to lie on whatever is there.
 */
final class Under {
    /** @param x half of its width there, from the middle of the limb; @param z half of its depth */
    record Size(float x, float z) {
        static final Size NOTHING = new Size(0, 0);

        Size max(Size other) {
            return new Size(Math.max(this.x, other.x), Math.max(this.z, other.z));
        }
    }

    private record Key(Item item, Object asset, Sculpt.Bone bone, int from, int to) {
    }

    private static final int STEPS = 6;
    private static final Map<Key, Size> KNOWN = new HashMap<>();

    private Under() {
    }

    static void forget() {
        KNOWN.clear();
    }

    /** @param from upper end in the limb, y grows downwards; @return {@link Size#NOTHING} where the limb is bare */
    static Size of(ItemStack stack, EquipmentSlot slot, Sculpt.Bone bone, float from, float to, EntityRendererProvider.Context provider) {
        Equippable worn = stack.get(DataComponents.EQUIPPABLE);
        if (worn == null || worn.slot() != slot || worn.assetId().isEmpty()) return Size.NOTHING;
        return KNOWN.computeIfAbsent(new Key(stack.getItem(), worn.assetId().get(), bone, Math.round(from * 2), Math.round(to * 2)), _ -> measure(stack, slot, bone, from, to, provider));
    }

    private static Size measure(ItemStack stack, EquipmentSlot slot, Sculpt.Bone bone, float from, float to, EntityRendererProvider.Context provider) {
        EquipmentClientInfo.LayerType type = slot == EquipmentSlot.LEGS ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS : EquipmentClientInfo.LayerType.HUMANOID;
        List<EquipmentClientInfo.Layer> layers = provider.getEquipmentAssets().get(stack.get(DataComponents.EQUIPPABLE).assetId().get()).getLayers(type);
        if (layers.isEmpty()) return Size.NOTHING;
        HumanoidModel<?> plain = new HumanoidModel<>(provider.bakeLayer(ModelLayers.PLAYER_ARMOR.get(slot)));
        if (!(IClientItemExtensions.of(stack).getHumanoidArmorModel(stack, type, plain) instanceof HumanoidModel<?> model)) return Size.NOTHING;
        Size all = Size.NOTHING;
        for (EquipmentClientInfo.Layer layer : layers) {
            Identifier picture = ClientHooks.getArmorTexture(stack, type, layer, layer.getTextureLocation(type));
            try (var in = Minecraft.getInstance().getResourceManager().open(picture); NativeImage image = NativeImage.read(in)) {
                all = all.max(measure(WornRenderer.bone(model, bone), bone, from, to, image));
            } catch (IOException e) {
                all = all.max(measure(WornRenderer.bone(model, bone), bone, from, to, null));
            }
        }
        return all;
    }

    private static Size measure(ModelPart limb, Sculpt.Bone bone, float from, float to, @Nullable NativeImage image) {
        PoseStack own = new PoseStack();
        limb.translateAndRotate(own);
        Matrix4f back = new Matrix4f(own.last().pose()).invert();
        float middle = Snug.middle(bone);
        // for each height, how far the painted sides of the armour are from the middle of the limb
        List<Float> wide = new ArrayList<>(), deep = new ArrayList<>();
        boolean[] covered = new boolean[STEPS];
        limb.visit(new PoseStack(), (pose, _, _, cube) -> {
            Matrix4f to0 = new Matrix4f(back).mul(pose.pose());
            for (ModelPart.Polygon side : cube.polygons) {
                Vector3f normal = to0.transformDirection(new Vector3f(side.normal())).normalize();
                if (Math.abs(normal.y) > 0.6F) continue;
                boolean across = Math.abs(normal.x) > Math.abs(normal.z);
                ModelPart.Vertex[] v = side.vertices();
                Vector3f a = at(to0, v[0]), b = at(to0, v[1]), d = at(to0, v[3]);
                for (int i = 0; i < 16; i++)
                    for (int j = 0; j < 32; j++) {
                        float s = (i + 0.5F) / 16, t = (j + 0.5F) / 32;
                        Vector3f p = new Vector3f(a).add(new Vector3f(b).sub(a).mul(s)).add(new Vector3f(d).sub(a).mul(t));
                        if (p.y < from || p.y >= to) continue;
                        float u = v[0].u() + (v[1].u() - v[0].u()) * s + (v[3].u() - v[0].u()) * t, w = v[0].v() + (v[1].v() - v[0].v()) * s + (v[3].v() - v[0].v()) * t;
                        if (image != null && image.getPixel(Math.clamp((int) (u * image.getWidth()), 0, image.getWidth() - 1), Math.clamp((int) (w * image.getHeight()), 0, image.getHeight() - 1)) >>> 24 < 26) continue;
                        covered[Math.min(STEPS - 1, (int) ((p.y - from) / (to - from) * STEPS))] = true;
                        if (across) wide.add(Math.abs(p.x - middle));
                        else deep.add(Math.abs(p.z));
                    }
            }
        });
        int rows = 0;
        for (boolean row : covered) if (row) rows++;
        // the hem of a sleeve is not a sleeve
        return rows * 2 < STEPS ? Size.NOTHING : new Size(most(wide), most(deep));
    }

    private static Vector3f at(Matrix4f m, ModelPart.Vertex v) {
        return m.transformPosition(new Vector3f(v.worldX(), v.worldY(), v.worldZ())).mul(16);
    }

    /** Nearly all of it is within this: a thorn or a buckle that sticks out does not count. */
    static float most(List<Float> sizes) {
        if (sizes.isEmpty()) return 0;
        sizes.sort(null);
        return sizes.get((int) (sizes.size() * 0.8F));
    }
}
