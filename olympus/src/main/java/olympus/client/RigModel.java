package olympus.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import olympus.rig.Rig;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The model of a {@link Rig}. What each bone does is worked out when the state is taken from the creature. */
public final class RigModel extends Model<RigModel.State> {
    public static class State extends EntityRenderState {
        public Rig rig;
        /** nine numbers for every bone, see {@link Rig.Move#sample} */
        public float[] pose;
        public boolean[] hidden;
        public float yaw, size = 1;
        public boolean red;
    }

    private static final Map<String, RigModel> ALL = new HashMap<>();

    final Rig rig;
    public final Identifier texture, stone;
    @Nullable
    final Identifier glow;
    private final ModelPart[] parts;

    private RigModel(Rig rig, ModelPart root) {
        super(root, RenderTypes::entityCutout);
        this.rig = rig;
        this.texture = rig.asset("textures/entity/", ".png");
        this.stone = rig.asset("textures/entity/", "_stone.png");
        this.glow = rig.glows ? rig.asset("textures/entity/", "_glow.png") : null;
        this.parts = new ModelPart[rig.bones.size()];
        for (int i = 0; i < this.parts.length; i++) {
            Rig.Bone bone = rig.bones.get(i);
            this.parts[i] = (bone.parent() < 0 ? root : this.parts[bone.parent()]).getChild(bone.name());
        }
    }

    public static RigModel get(String name) {
        return ALL.computeIfAbsent(name, n -> bake(Rig.get(n)));
    }

    private static RigModel bake(Rig rig) {
        MeshDefinition mesh = new MeshDefinition();
        fill(mesh, rig, "");
        return new RigModel(rig, mesh.getRoot().bake(rig.width, rig.height));
    }

    /** @param piece only the bones of this piece of a suit, which start with its letter, and the bones of the body */
    public static void fill(MeshDefinition mesh, Rig rig, String piece) {
        PartDefinition[] parts = new PartDefinition[rig.bones.size()];
        for (int i = 0; i < parts.length; i++) {
            Rig.Bone bone = rig.bones.get(i);
            if (bone.parent() >= 0 && (parts[bone.parent()] == null || !piece.isEmpty() && rig.bones.get(bone.parent()).parent() < 0 && !bone.name().startsWith(piece))) continue;
            CubeListBuilder cubes = CubeListBuilder.create().mirror(rig.mirrored);
            for (float[] c : bone.boxes()) cubes.texOffs((int) c[0], (int) c[1]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], new CubeDeformation(c[8], c[9], c[10]));
            float[] o = bone.offset(), r = bone.turn();
            parts[i] = (bone.parent() < 0 ? mesh.getRoot() : parts[bone.parent()]).addOrReplaceChild(bone.name(), cubes,
                    PartPose.offsetAndRotation(o[0], o[1], o[2], r[0] * Mth.DEG_TO_RAD, r[1] * Mth.DEG_TO_RAD, r[2] * Mth.DEG_TO_RAD));
        }
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        for (int i = 0; i < this.parts.length; i++) {
            ModelPart part = this.parts[i];
            part.visible = state.hidden == null || !state.hidden[i];
            if (state.pose == null) continue;
            int o = i * 9;
            float[] p = state.pose;
            part.xRot += p[o] * Mth.DEG_TO_RAD;
            part.yRot += p[o + 1] * Mth.DEG_TO_RAD;
            part.zRot += p[o + 2] * Mth.DEG_TO_RAD;
            part.x += p[o + 3];
            part.y -= p[o + 4];
            part.z += p[o + 5];
            part.xScale += p[o + 6];
            part.yScale += p[o + 7];
            part.zScale += p[o + 8];
        }
    }

    /** see {@link olympus.rig.Poses}, which both sides know */
    public static float[] pose(Rig rig, String move, float time) {
        return olympus.rig.Poses.pose(rig, move, time);
    }

    public static float[] pose(Rig rig, olympus.rig.Animator a, float age, float partial, float headYaw, float headPitch, float gaze) {
        return olympus.rig.Poses.pose(rig, a, age, partial, headYaw, headPitch, gaze);
    }

    public static boolean[] hidden(Rig rig, List<String> bones) {
        if (bones.isEmpty()) return null;
        boolean[] out = new boolean[rig.bones.size()];
        for (String b : bones) out[rig.bone(b)] = true;
        return out;
    }
}
