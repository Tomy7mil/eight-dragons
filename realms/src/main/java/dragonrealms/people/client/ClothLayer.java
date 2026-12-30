package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Skirts, robes, aprons, the tails of coats and capes: cloth that hangs from the waist or the shoulders and gives way to the legs. */
final class ClothLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final int ROWS = 5;
    /** around the waist: x, z, column of the picture; right side, front, left side, back */
    private static final float[][] RING = {{-4, 2, 0}, {-4, -2, 4}, {0, -2, 8}, {4, -2, 12}, {4, 2, 16}, {0, 2, 20}, {-4, 2, 24}};
    private static final float WAIST = 10, LONG = 14;

    ClothLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    /** A bone of the model, near and far of its joint, in pixels. */
    private static Matrix4f[] bone(ModelPart part) {
        Matrix4f near = new Matrix4f().translation(part.x, part.y, part.z).rotate(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot));
        float bend = Poser.ONE.bend(part), at = Poser.ONE.bendAt(part);
        return new Matrix4f[]{near, bend == 0 ? near : new Matrix4f(near).translate(0, at, 0).rotateX(bend).translate(0, -at, 0), new Matrix4f().m00(at)};
    }

    private static Vector3f on(Matrix4f[] bone, float x, float y, float z) {
        return bone[y > bone[2].m00() ? 1 : 0].transformPosition(new Vector3f(x, y, z));
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (!(state instanceof PersonState s) || state.isInvisible || state.distanceToCameraSq > 96 * 96) return;
        boolean skirt = s.painted.parts().contains(Skins.Part.SKIRT) && s.legsEquipment.isEmpty() && s.chestEquipment.isEmpty(), cape = s.painted.parts().contains(Skins.Part.CAPE) && s.chestEquipment.isEmpty();
        if (!skirt && !cape) return;
        PlayerModel model = this.getParentModel();
        float[] skirts = skirt ? this.skirt(model, s) : null, capes = cape ? this.cape(model, s) : null;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        collector.submitCustomGeometry(stack, RenderTypes.entityCutout(s.painted.id()), (pose, buffer) -> {
            if (skirts != null) sheet(pose, buffer, skirts, RING.length, ROWS + 1, light, overlay);
            if (capes != null) sheet(pose, buffer, capes, 3, 7, light, overlay);
        });
    }

    /** x y z u v of every corner, row after row. */
    private float[] skirt(PlayerModel model, PersonState s) {
        Matrix4f[] body = bone(model.body), right = bone(model.rightLeg), left = bone(model.leftLeg);
        // how far each thigh is up, from hanging to lying on a seat
        float seatR = Mth.smoothstep(Math.clamp((-new Vector3f(0, 1, 0).mulDirection(right[0]).z - 0.5F) / 0.35F, 0, 1)), seatL = Mth.smoothstep(Math.clamp((-new Vector3f(0, 1, 0).mulDirection(left[0]).z - 0.5F) / 0.35F, 0, 1));
        // it lies down on the floor instead of going through it
        float floor = Math.max(Math.max(on(right, 0, 12, 0).y, on(right, 0, 6, 0).y), Math.max(on(left, 0, 12, 0).y, on(left, 0, 6, 0).y)) + 0.1F;
        float[] out = new float[RING.length * (ROWS + 1) * 5];
        float wave = Mth.sin(s.ageInTicks * 0.07F + s.number % 10) * 0.12F, walk = Math.min(1, s.walkAnimationSpeed);
        int i = 0;
        for (int row = 0; row <= ROWS; row++) {
            float t = row / (float) ROWS, y = WAIST + LONG * t, grow = 0.42F + 0.55F * t;
            for (float[] c : RING) {
                boolean front = c[1] < 0;
                // over the hips and the belly it is as wide as they are
                float x = c[0] + Math.signum(c[0]) * (grow + Math.max(0, Poser.ONE.side(s, Math.min(y, 11.5F))) * (1 - 0.6F * t)), z = Math.signum(c[1]) * (2 + grow + (front ? Math.max(0, Poser.ONE.front(s, c[0], Math.min(y, 11))) * (1 - t) : 0.25F) + (front && y > 12 ? 0.3F : 0));
                Vector3f hang = on(body, x, Math.min(y, 12), z);
                hang.y += Math.max(0, y - 12);
                float ly = Math.max(0, y - 12);
                Vector3f a = on(right, x + 1.9F, ly, z), b = on(left, x - 1.9F, ly, z), leg = c[0] < 0 ? a : c[0] > 0 ? b : new Vector3f(a).add(b).mul(0.5F);
                float seat = c[0] < 0 ? seatR : c[0] > 0 ? seatL : (seatR + seatL) / 2;
                float push = y <= 12 ? hang.z : front ? c[0] == 0 ? Math.min(a.z, b.z) * 0.9F + hang.z * 0.1F : leg.z : c[0] == 0 ? Math.max(a.z, b.z) * 0.9F + hang.z * 0.1F : leg.z;
                Vector3f p = new Vector3f(hang.x, hang.y - 0.25F * t * walk, front ? Math.min(hang.z, push) : Math.max(hang.z, push));
                p.z += (wave + walk * 0.3F * Mth.sin(s.walkAnimationPos * 1.3F)) * t;
                p.lerp(leg, seat * (y <= 12 ? 0 : 1));
                p.y = Math.min(p.y, floor);
                out[i++] = p.x;
                out[i++] = p.y;
                out[i++] = p.z;
                out[i++] = (Skins.Part.SKIRT.u + c[2]) / 64F;
                out[i++] = (Skins.Part.SKIRT.v + LONG * t) / 128F;
            }
        }
        return out;
    }

    private float[] cape(PlayerModel model, PersonState s) {
        Matrix4f[] body = bone(model.body), right = bone(model.rightLeg), left = bone(model.leftLeg);
        float[] out = new float[3 * 7 * 5];
        float walk = Math.min(1.4F, s.walkAnimationSpeed), lean = 5 + 26 * walk + 2 * Mth.sin(s.ageInTicks * 0.06F + s.number % 9);
        float floor = Math.max(on(right, 0, 12, 0).y, on(left, 0, 12, 0).y) - 0.2F;
        if (s.act.seated()) lean = 2;
        int i = 0;
        for (int side = -1; side <= 1; side++) {
            for (int row = 0; row < 7; row++) {
                float t = row / 6F, flap = Mth.sin(s.ageInTicks * 0.16F - t * 3 + side) * (0.25F + walk * 0.8F) * t;
                Vector3f top = on(body, side * (4.2F + 1.7F * t), 0.2F, 2.75F), back = on(body, 0, Math.min(12, 20 * t), 2.9F);
                float a = lean * (0.6F + 0.4F * t) * Mth.DEG_TO_RAD, long_ = 20.5F * t;
                float z = top.z + (float) Math.sin(a) * long_ + flap, y = top.y + (float) Math.cos(a) * long_;
                // the skirt under it, and the legs that go back
                float legs = Math.max(on(right, 0, Math.max(0, y - 12), 2.4F).z, on(left, 0, Math.max(0, y - 12), 2.4F).z);
                z = Math.max(z, Math.max(back.z + 0.1F, y > 12 && !s.act.seated() ? Math.max(legs, 3) + 0.4F : back.z));
                int at = (row * 3 + side + 1) * 5;
                out[at] = top.x;
                out[at + 1] = Math.min(y, floor);
                out[at + 2] = z;
                out[at + 3] = (Skins.Part.CAPE.u + 6 + side * 6) / 64F;
                out[at + 4] = (Skins.Part.CAPE.v + 18 * t) / 128F;
            }
        }
        return out;
    }

    private static void sheet(PoseStack.Pose pose, VertexConsumer buffer, float[] v, int columns, int rows, int light, int overlay) {
        Vector3f n = new Vector3f(), e = new Vector3f(), f = new Vector3f();
        for (int r = 0; r + 1 < rows; r++)
            for (int c = 0; c + 1 < columns; c++) {
                int a = (r * columns + c) * 5, b = a + 5, d = a + columns * 5, g = d + 5;
                e.set(v[g] - v[a], v[g + 1] - v[a + 1], v[g + 2] - v[a + 2]);
                f.set(v[d] - v[b], v[d + 1] - v[b + 1], v[d + 2] - v[b + 2]);
                n.set(e).cross(f);
                if (n.lengthSquared() < 1.0E-8F) continue;
                n.normalize();
                for (int k : new int[]{a, b, g, d}) buffer.addVertex(pose, v[k] / 16, v[k + 1] / 16, v[k + 2] / 16).setColor(-1).setUv(v[k + 3], v[k + 4]).setOverlay(overlay).setLight(light).setNormal(pose, n.x, n.y, n.z);
            }
    }
}
