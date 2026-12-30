package dragonvoid.client;

import dragonvoid.DragonVoid;
import dragonvoid.Net;
import dragonvoid.mob.TheVoid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jspecify.annotations.Nullable;

/** How dark it is there, how the floor trembles, and what is seen while one is taken: less and less. */
final class Gloom {
    /** how far one sees at each of its degrees */
    private static final float[] FAR = {118, 118, 46, 20, 92, 70};
    private static int level = 1, taking = -1, takes = 1, black;
    private static float far = 118, red;
    private static @Nullable Level from;

    private Gloom() {
    }

    static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && DragonVoid.here(mc.level);
    }

    static void set(Net.Gloom gloom) {
        level = Math.clamp(gloom.level(), 1, FAR.length - 1);
    }

    static void take(Net.Taken taken) {
        taking = 0;
        takes = Math.max(1, taken.ticks());
        from = Minecraft.getInstance().level;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            taking = -1;
            black = 0;
            level = 1;
            far = FAR[1];
            return;
        }
        if (mc.isPaused()) return;
        far += (FAR[level] - far) * 0.045F;
        red += ((level == 5 ? 1.25F : level == 4 ? 1 : 0) - red) * 0.06F;
        if (!here()) {
            level = 1;
            far = FAR[1];
            red = 0;
        }
        if (taking >= 0) {
            taking++;
            // until one is somewhere else, and not for ever
            if (mc.level != from || taking > takes + 100) {
                taking = -1;
                black = 30;
            }
        } else if (black > 0) black--;
    }

    static void render(GuiGraphicsExtractor g) {
        float shut = taking >= 0 ? Math.min(1, (float) taking / takes) : black / 30F;
        if (shut <= 0) return;
        int w = g.guiWidth(), h = g.guiHeight();
        // from the border to the middle, like an eye that is closed by somebody else
        int steps = 14;
        for (int i = 0; i < steps; i++) {
            float reach = shut * 1.25F - i / (float) steps * 0.25F;
            if (reach <= 0) continue;
            int x = (int) Math.min(w / 2F, w / 2F * reach), y = (int) Math.min(h / 2F, h / 2F * reach), c = 0x2A000000;
            if (shut >= 0.99F) c = 0xFF000000;
            g.fill(0, 0, w, y, c);
            g.fill(0, h - y, w, h, c);
            g.fill(0, y, x, h - y, c);
            g.fill(w - x, y, w, h - y, c);
        }
    }

    static void fog(ViewportEvent.RenderFog event) {
        if (!here()) return;
        float end = Math.min(event.getFarPlaneDistance(), far);
        event.setFarPlaneDistance(end);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), end * 0.12F));
    }

    static void colour(ViewportEvent.ComputeFogColor event) {
        if (!here()) return;
        float beat = 0.75F + 0.25F * (float) Math.sin(event.getCamera().entity().tickCount * 0.16F);
        // against black nobody would see a shadow
        event.setRed(0.012F + 0.2F * red * beat);
        event.setGreen(0.012F + 0.008F * red);
        event.setBlue(0.02F - 0.008F * red);
    }

    /** It is heavy, and the floor is thin. */
    static void shake(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        float much = taking >= 0 ? 0.5F * taking / takes : 0;
        if (here() && mc.player != null) for (var e : mc.level.entitiesForRendering()) if (e instanceof TheVoid it) {
            String move = it.playing();
            float t = it.animator.move == null ? 0 : it.animator.time;
            if ("phase".equals(move) && t > 33 && t < 54) much = 0.9F;
            else if ("shed".equals(move)) much = t > 45 && t < 56 || t > 79 && t < 90 ? 0.8F : 0.2F;
            else if ("emerge".equals(move)) much = t > 83 && t < 112 ? 1 : 0.15F;
            else if ("scream".equals(move) && t > 17 && t < 60) much = 0.7F;
            else if ("wake".equals(move) && t > 28) much = t > 104 && t < 124 ? 1 : 0.3F;
            else if ("death".equals(move)) much = 0.8F;
            else if ("pull".equals(move) && t > 28 && t < 132) much = 0.35F;
            else if (("combo".equals(move) || "combo2".equals(move)) && t > 58 && t < 65 || "lunge".equals(move) && t > 35 && t < 42 || "rise".equals(move) && t > 29 && t < 37) much = 0.6F;
        }
        much *= mc.options.screenEffectScale().get().floatValue();
        if (much <= 0) return;
        double t = (net.minecraft.util.Util.getMillis() % 100000) / 1000.0;
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 47) * 0.55 + Math.sin(t * 71) * 0.4) * much);
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 53 + 1) * 0.5) * much);
        event.setRoll(event.getRoll() + (float) (Math.sin(t * 39 + 2) * 0.5) * much);
    }
}
