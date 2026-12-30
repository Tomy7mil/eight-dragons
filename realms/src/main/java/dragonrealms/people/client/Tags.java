package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonrealms.people.Busy;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Over the heads of those who go with the player: who it is, and in a word or two what they are at. */
public final class Tags {
    /** @param sort whose tag it is: every part of the mod only takes away its own */
    private record Tag(int sort, Busy busy, boolean named) {
    }

    private static final Map<Integer, Tag> ALL = new HashMap<>();

    private Tags() {
    }

    /** Everybody of one sort, by number of the entity. @param named whether the name is on it too */
    public static void set(int sort, Map<Integer, Busy> who, boolean named) {
        ALL.values().removeIf(t -> t.sort == sort);
        who.forEach((id, busy) -> ALL.put(id, new Tag(sort, busy, named)));
    }

    public static void clear() {
        ALL.clear();
    }

    /** What is written over somebody now, or null. */
    @Nullable
    static Component of(LivingEntity who) {
        Tag tag = ALL.isEmpty() ? null : ALL.get(who.getId());
        if (tag == null) return null;
        // what they do this very moment comes first, for a second or two
        Component now = tag.named ? null : dragonrealms.bond.client.Skilled.now(who.getId());
        if (now != null) return now.copy().withColor(0xFFD88A);
        boolean quiet = tag.busy.idle();
        if (!tag.named) return quiet ? null : tag.busy.title().withColor(tag.busy.color());
        MutableComponent text = Component.empty().append(Component.literal(who.getName().getString().split(" ")[0]).withColor(quiet ? 0xCFC4AC : 0xF4ECD8));
        return quiet ? text : text.append(Component.literal(" · ").withColor(0xB08A48)).append(tag.busy.title().withColor(tag.busy.color()));
    }

    /** Only the word, or null when there is nothing to say. */
    @Nullable
    static Component busy(LivingEntity who) {
        Tag tag = ALL.isEmpty() ? null : ALL.get(who.getId());
        return tag == null || tag.busy == Busy.NOTHING || tag.busy == Busy.FOLLOW ? null : tag.busy.title().withColor(tag.busy.color());
    }

    /** How much smaller what hangs over somebody has to be at arm's length: from five blocks on it is as large as it is. */
    static double near(double far) {
        return Math.clamp(far / 5, 0.36, 1);
    }

    static void draw(PersonState s, Font font, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        double far = Math.sqrt(s.distanceToCameraSq);
        float seen = (float) Math.clamp((26 - far) / 8, 0, 1);
        if (seen <= 0.05F || s.isInvisible) return;
        int wide = font.width(s.tag), alpha = Math.round(seen * 235);
        // a little larger from afar, so that it can still be read, and never a poster before one's eyes
        float size = 0.0145F * (float) (Math.clamp(far / 8, 1, 2) * near(far));
        stack.pushPose();
        stack.translate(0, s.boundingBoxHeight + 0.3F + (size - 0.0145F) * 8, 0);
        stack.rotate(camera.orientation);
        stack.scale(size, -size, size);
        var plain = Font.DisplayMode.NORMAL;
        collector.submitTextBackground(stack, -wide / 2F - 3, -11, wide / 2F + 3, 0, Math.round(seen * 110) << 24 | 0x14100E, plain, 0xF000F0);
        stack.translate(0, 0, 0.02F);
        collector.submitText(stack, -wide / 2F, -9, s.tag.getVisualOrderText(), false, plain, 0xF000F0, alpha << 24 | 0xF2E8D4, 0, 0);
        stack.popPose();
    }

    /** One small quiet line under the name of whom one looks at: what they are doing. */
    static void under(PersonState s, Font font, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (s.isInvisible || s.nameTagAttachment == null || s.doing == null) return;
        int wide = font.width(s.doing), alpha = Math.round(s.doingSeen * 225);
        if (alpha < 12) return;
        // a little closer to the eye, in front of tall hats and horns, and at the same place of the screen
        Vec3 over = s.nameTagAttachment.add(0, s.scoreText == null ? 0.26 : 0.25, 0), seen = new Vec3(s.x, s.y, s.z).add(over).subtract(camera.pos);
        float near = (float) Math.min(0.3, 0.34 / Math.max(0.5, seen.length())), size = 0.0125F * (1 - near);
        stack.pushPose();
        stack.translate(over.x - seen.x * near, over.y - seen.y * near, over.z - seen.z * near);
        stack.rotate(camera.orientation);
        stack.scale(size, -size, size);
        var plain = Font.DisplayMode.NORMAL;
        collector.submitTextBackground(stack, -wide / 2F - 3, -1, wide / 2F + 3, 10, Math.round(s.doingSeen * 84) << 24 | 0x14100E, plain, 0xF000F0);
        stack.translate(0, 0, 0.02F);
        collector.submitText(stack, -wide / 2F, 1, s.doing.getVisualOrderText(), false, plain, 0xF000F0, alpha << 24 | 0xE3D9C2, 0, 0);
        stack.popPose();
    }
}
