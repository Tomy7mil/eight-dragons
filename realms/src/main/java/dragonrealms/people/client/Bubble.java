package dragonrealms.people.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** What somebody says, over the head, on a dark board with a line of gold. */
final class Bubble {
    private static final int WIDTH = 150;

    private Bubble() {
    }

    static void draw(PersonState s, Font font, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (s.distanceToCameraSq > 20 * 20 || s.isInvisible) return;
        List<FormattedCharSequence> lines = font.split(s.line, WIDTH);
        int wide = 0, high = lines.size() * 10;
        for (FormattedCharSequence line : lines) wide = Math.max(wide, font.width(line));
        int alpha = Math.clamp((int) (s.lineLeft * 20), 0, 255);
        if (alpha < 12) return;
        stack.pushPose();
        stack.translate(0, s.boundingBoxHeight + 0.32F, 0);
        stack.rotate(camera.orientation);
        float size = 0.0165F * (float) Tags.near(Math.sqrt(s.distanceToCameraSq));
        stack.scale(size, -size, size);
        float x0 = -wide / 2F - 4, x1 = wide / 2F + 4, y0 = -high - 4;
        int back = (alpha * 200 / 255) << 24 | 0x14100E, rim = (alpha * 230 / 255) << 24 | 0xB08A48;
        var plain = Font.DisplayMode.NORMAL;
        collector.submitTextBackground(stack, x0, y0, x1, 1, back, plain, 0xF000F0);
        stack.translate(0, 0, 0.02F);
        collector.submitTextBackground(stack, x0, y0, x1, y0 + 0.8F, rim, plain, 0xF000F0);
        collector.submitTextBackground(stack, x0, 0.2F, x1, 1, rim, plain, 0xF000F0);
        collector.submitTextBackground(stack, -2, 1, 2, 3, rim, plain, 0xF000F0);
        stack.translate(0, 0, 0.02F);
        for (int i = 0; i < lines.size(); i++) collector.submitText(stack, -font.width(lines.get(i)) / 2F, y0 + 3 + i * 10, lines.get(i), false, plain, 0xF000F0, alpha << 24 | 0xF2E8D4, 0, 0);
        stack.popPose();
    }
}
