package dragonlegends.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonlegends.mixin.ModelPartAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A box of a sculpted body. Such a body has a hundred of them and more, and is drawn again for every light on it, so each box knows when nobody would see it: when it has no light in the
 * picture that is being drawn, and when it is a splinter so far away that it would hardly fill two points of the screen.
 */
final class Box extends ModelPart.Cube {
    /** how small, compared with how far away it is, a box may be to be left out: about two points on a screen 1080 high */
    private static final float SPLINTER = 0.0026F;
    /** the boxes that have a light in the picture that is being drawn, or null for all */
    @Nullable
    private static BitSet lit;

    private final int id;
    /** the middle one of its three sides, squared, in blocks: a needle is as thin as it looks, a plate as wide */
    private final float width;

    private Box(ModelPart.Cube old, int id) {
        super(0, 0, old.minX, old.minY, old.minZ, old.maxX - old.minX, old.maxY - old.minY, old.maxZ - old.minZ, 0, 0, 0, false, 1, 1, faces(old.polygons.length));
        System.arraycopy(old.polygons, 0, this.polygons, 0, old.polygons.length);
        this.id = id;
        float[] sides = {old.maxX - old.minX, old.maxY - old.minY, old.maxZ - old.minZ};
        Arrays.sort(sides);
        float side = sides[1] / ModelPart.Vertex.SCALE_FACTOR;
        this.width = side * side;
    }

    private static EnumSet<Direction> faces(int n) {
        EnumSet<Direction> faces = EnumSet.noneOf(Direction.class);
        for (Direction d : Direction.values()) if (faces.size() < n) faces.add(d);
        return faces;
    }

    @Override
    public void compile(PoseStack.Pose pose, VertexConsumer builder, int light, int overlay, int color) {
        if (lit != null && !lit.get(this.id)) return;
        Matrix4f m = pose.pose();
        float scale = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02(), far = m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32();
        if (this.width * scale < SPLINTER * SPLINTER * far) return;
        // drawn here and not by the game: Sodium puts itself in its place there, and only knows the picture of a box from what its maker was told, not from its sides
        Vector3f at = new Vector3f();
        for (ModelPart.Polygon side : this.polygons) {
            Vector3f normal = pose.transformNormal(side.normal(), at);
            float nx = normal.x(), ny = normal.y(), nz = normal.z();
            for (ModelPart.Vertex v : side.vertices()) {
                m.transformPosition(v.worldX(), v.worldY(), v.worldZ(), at);
                builder.addVertex(at.x(), at.y(), at.z(), color, v.u(), v.v(), overlay, light, nx, ny, nz);
            }
        }
    }

    /** Makes boxes of this kind of all that a body has. */
    static ModelPart carve(ModelPart root) {
        LIGHTS.clear();
        int id = 0;
        for (ModelPart part : root.getAllParts()) {
            ModelPartAccess access = (ModelPartAccess) (Object) part;
            List<ModelPart.Cube> boxes = new ArrayList<>();
            for (ModelPart.Cube cube : access.getCubes()) boxes.add(new Box(cube, id++));
            access.setCubes(List.copyOf(boxes));
        }
        return root;
    }

    // ---- lights

    private static final Map<Model<?>, Map<Identifier, Model<?>>> LIGHTS = new HashMap<>();

    /** The same body, of which only the boxes are drawn that have something in this picture. */
    @SuppressWarnings("unchecked")
    static <S> Model<S> lights(Model<S> model, Identifier picture) {
        return (Model<S>) LIGHTS.computeIfAbsent(model, _ -> new HashMap<>()).computeIfAbsent(picture, at -> new Lit<>(model, painted(model.root(), at)));
    }

    private static BitSet painted(ModelPart root, Identifier picture) {
        BitSet set = new BitSet();
        try (var in = Minecraft.getInstance().getResourceManager().open(picture); NativeImage image = NativeImage.read(in)) {
            for (ModelPart part : root.getAllParts()) for (ModelPart.Cube cube : ((ModelPartAccess) (Object) part).getCubes()) if (cube instanceof Box box && box.painted(image)) set.set(box.id);
        } catch (IOException e) {
            // no such picture: whatever is drawn in its place is drawn on all of them
            set.set(0, 4096);
        }
        return set;
    }

    private boolean painted(NativeImage image) {
        for (ModelPart.Polygon face : this.polygons) {
            float u0 = 1, v0 = 1, u1 = 0, v1 = 0;
            for (ModelPart.Vertex v : face.vertices()) {
                u0 = Math.min(u0, v.u());
                u1 = Math.max(u1, v.u());
                v0 = Math.min(v0, v.v());
                v1 = Math.max(v1, v.v());
            }
            int x1 = Math.min(image.getWidth(), (int) Math.ceil(u1 * image.getWidth() - 0.01F)), y1 = Math.min(image.getHeight(), (int) Math.ceil(v1 * image.getHeight() - 0.01F));
            for (int y = Math.max(0, (int) (v0 * image.getHeight() + 0.01F)); y < y1; y++) for (int x = Math.max(0, (int) (u0 * image.getWidth() + 0.01F)); x < x1; x++) if (image.getPixel(x, y) >>> 24 > 4) return true;
        }
        return false;
    }

    /** Between two boxes without sides, of which the first one says what is lit and the last one that it is over. */
    private static final class Lit<S> extends Model<S> {
        private final Model<S> body;

        Lit(Model<S> body, BitSet lit) {
            super(between(body.root(), lit), body.renderType());
            this.body = body;
        }

        private static ModelPart between(ModelPart root, BitSet lit) {
            Map<String, ModelPart> inside = new LinkedHashMap<>();
            inside.put("body", root);
            inside.put("end", new ModelPart(List.of(new Mark(null)), Map.of()));
            return new ModelPart(List.of(new Mark(lit)), inside);
        }

        @Override
        public void setupAnim(S state) {
            this.body.setupAnim(state);
        }
    }

    private static final class Mark extends ModelPart.Cube {
        @Nullable
        private final BitSet set;

        Mark(@Nullable BitSet set) {
            super(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false, 1, 1, EnumSet.noneOf(Direction.class));
            this.set = set;
        }

        @Override
        public void compile(PoseStack.Pose pose, VertexConsumer builder, int light, int overlay, int color) {
            lit = this.set;
        }
    }
}
