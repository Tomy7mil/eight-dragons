package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonmotion.anim.Grip;
import dragonmotion.anim.Rig;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import dragonmotion.mixin.ItemLayerAccessor;
import dragonmotion.mixin.ItemStatesAccessor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Puts the handle of every weapon and tool in the middle of the fist, wherever its picture has it. */
public final class Grips {
    private record Seat(Matrix4f matrix, float reach) {
    }

    private static final Map<ItemQuads, Optional<Seat>> SEATS = new IdentityHashMap<>();
    /** How far the lowest pixels of a flat picture are from its lower edge, in parts of it; -1 for solid things. */
    private static final Map<ItemQuads, Float> GAPS = new IdentityHashMap<>();
    /** Their pictures have the point at the upper left instead of the upper right. */
    private static final Set<String> TURNED = Set.of("fishing_spear");
    /** Pixels from the fist to the point, known once it has been drawn. */
    private static final Map<Item, Float> REACH = new HashMap<>();


    private Grips() {
    }

    static void clear() {
        SEATS.clear();
        GAPS.clear();
        REACH.clear();
    }

    static float reach(ItemStack stack) {
        return REACH.getOrDefault(stack.getItem(), Kinds.of(stack).reach);
    }

    /**
     * The stack stands at the arm with the wrist already turned.
     *
     * @param aimed drawn back to be thrown
     * @return false for things that are held as the game does it
     */
    public static boolean seat(ItemStackRenderState item, ItemStack stack, boolean left, boolean aimed, PoseStack pose) {
        WeaponKind kind = Kinds.of(stack);
        ItemStatesAccessor states = (ItemStatesAccessor) item;
        if (states.dragonMotion$count() == 0) return false;
        ItemLayerAccessor layer = (ItemLayerAccessor) states.dragonMotion$layers()[0];
        if (kind.firm() == 0) {
            close(kind, layer, left, pose);
            return false;
        }
        Seat seat = SEATS.computeIfAbsent(layer.dragonMotion$quads(), quads -> Optional.ofNullable(find(quads, layer, kind, left, TURNED.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())))).orElse(null);
        if (seat == null && gap(layer.dragonMotion$quads()) >= 0 && !kind.weapon()) return false;
        pose.translate((left ? 1 : -1) / 16F, Rig.FIST / 16, 0);
        if (seat == null) {     // solid models are left as they were made, only a little further into the fist
            // the trident of the game turns round when it is raised, because its arm would point backwards
            if (aimed && stack.is(Items.TRIDENT)) pose.mulPose(new Matrix4f().rotationX((float) Math.PI));
            pose.mulPose(new Matrix4f().rotationX((float) Math.PI / -2).rotateY((float) Math.PI).translate(0, 2 / 16F, -0.6F / 16));
            return true;
        }
        if (seat.reach > 5) REACH.put(stack.getItem(), seat.reach);
        pose.mulPose(seat.matrix);
        return true;
    }

    /** Pictures of small things have free space below: they come down until the fist has them. */
    private static void close(WeaponKind kind, ItemLayerAccessor layer, boolean left, PoseStack pose) {
        if (kind != WeaponKind.ITEM) return;
        float gap = gap(layer.dragonMotion$quads());
        if (gap <= 0) return;
        PoseStack stack = new PoseStack();
        layer.dragonMotion$transform().apply(left, stack.last());
        Vector3f down = stack.last().pose().transformDirection(new Vector3f(0, -Math.min(gap, 0.4F), 0));
        // the way of the game from the arm to the held thing turns it afterwards: see ItemInHandLayerMixin
        pose.translate(-down.x, -down.z, -down.y);
    }

    private static float gap(ItemQuads quads) {
        return GAPS.computeIfAbsent(quads, q -> {
            boolean[][] solid = picture(q);
            if (solid == null) return -1F;
            int n = solid.length;
            for (int y = n - 1; y >= 0; y--) for (int x = n * 5 / 16; x < n * 11 / 16; x++) if (solid[y][x]) return (n - 1 - y) / (float) n;
            return 0F;
        });
    }

    private static @Nullable Seat find(ItemQuads quads, ItemLayerAccessor layer, WeaponKind kind, boolean left, boolean turned) {
        boolean[][] solid = picture(quads);
        if (solid == null) return null;
        if (turned) solid = turn(solid);
        PoseStack stack = new PoseStack();
        layer.dragonMotion$transform().apply(left, stack.last());
        stack.mulPose(layer.dragonMotion$local());
        if (turned) stack.mulPose(new Matrix4f().translation(0.5F, 0.5F, 0).rotateZ((float) Math.PI / 2).translate(-0.5F, -0.5F, 0));
        Matrix4f display = new Matrix4f(stack.last().pose());
        Grip grip = Grip.find(solid, kind.gripWish(Grip.wish(display)));
        if (grip == null) return null;
        if (kind.twoHanded()) grip = grip.nearGuard();
        Vector3f scale = new Vector3f(layer.dragonMotion$transform().scale());
        return new Seat(grip.seat(display, scale, turned), (grip.tip() - grip.at()) * scale.x * 16);
    }

    /** A quarter to the right. */
    private static boolean[][] turn(boolean[][] solid) {
        int n = solid.length;
        boolean[][] out = new boolean[n][n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) out[y][x] = solid[n - 1 - x][y];
        return out;
    }

    /** All the pictures that lie on top of each other in a flat model, or null when it is a solid one. */
    private static boolean @Nullable [][] picture(ItemQuads quads) {
        boolean[][] solid = null;
        for (BakedQuad quad : quads.all()) {
            for (int i = 0; i < 4; i++) if (Math.abs(quad.position(i).z() - 0.5F) > 0.04F) return null;
            SpriteContents picture = quad.materialInfo().sprite().contents();
            int n = picture.width();
            if (n != picture.height() || n > 128) return null;
            if (solid == null) solid = new boolean[n][n];
            if (Math.abs(quad.position(0).z() - quad.position(2).z()) > 0.001F || solid.length != n) continue;
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) solid[y][x] |= !picture.isTransparent(0, x, y);
        }
        return solid;
    }
}
