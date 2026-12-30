package dragonrealms.people.client;

import dragonrealms.people.Act;
import dragonrealms.people.Seen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Pictures of people in screens and on the head-up display; of citizens, companions and children alike. */
public final class Portraits {
    private Portraits() {
    }

    /**
     * Head and shoulders, looking at who speaks with them.
     *
     * @param size pixels that a block takes: 54 for a picture of 62 x 60
     */
    public static void bust(GuiGraphicsExtractor g, LivingEntity who, int x0, int y0, int x1, int y1, float size, boolean speaks) {
        PersonState s = state(who, speaks);
        if (s == null) return;
        s.bodyRot = 180 - 18;
        s.yRot = 10 + 5 * (float) Math.sin(s.ageInTicks * 0.03);
        s.xRot = 2 + 3 * (float) Math.sin(s.ageInTicks * 0.043);
        draw(g, s, size, 1.5F, x0, y0, x1, y1);
    }

    /** Only the head, for a row of the head-up display: 16 to 24 pixels each way. */
    public static void head(GuiGraphicsExtractor g, LivingEntity who, int x, int y, int size) {
        PersonState s = state(who, false);
        if (s == null) return;
        s.bodyRot = 180 - 14;
        s.yRot = 8;
        s.xRot = 0;
        draw(g, s, size * 1.42F, 1.67F, x, y, x + size, y + size);
    }

    /** From head to foot, turned by some degrees, as they stand and move right now. */
    public static void whole(GuiGraphicsExtractor g, LivingEntity who, int x0, int y0, int x1, int y1, float yaw) {
        PersonState s = state(who, false);
        if (s == null) return;
        s.bodyRot = 180 + yaw;
        draw(g, s, (y1 - y0) / 2.15F, 0.98F, x0, y0, x1, y1);
    }

    /** The same with what they hold in their hands, turned slowly by whoever draws it. */
    public static void armed(GuiGraphicsExtractor g, LivingEntity who, int x0, int y0, int x1, int y1, float yaw) {
        PersonState s = state(who, false, true);
        if (s == null) return;
        s.bodyRot = 180 + yaw;
        draw(g, s, (y1 - y0) / 2.3F, 0.98F, x0, y0, x1, y1);
    }

    @Nullable
    private static PersonState state(LivingEntity who, boolean speaks) {
        return state(who, speaks, false);
    }

    @Nullable
    private static PersonState state(LivingEntity who, boolean speaks, boolean hands) {
        Minecraft mc = Minecraft.getInstance();
        if (!(who instanceof Seen) || !(mc.getEntityRenderDispatcher().getRenderer(who) instanceof PersonRenderer<?> renderer)) return null;
        @SuppressWarnings({"unchecked", "rawtypes"}) PersonState s = (PersonState) ((PersonRenderer) renderer).createRenderState((net.minecraft.world.entity.Mob) who, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        s.shadowPieces.clear();
        s.outlineColor = 0;
        s.nameTag = null;
        s.scoreText = null;
        s.line = s.tag = s.doing = null;
        s.speaks = speaks && (int) (s.ageInTicks / 2.5F) % 3 != 0;
        s.lightCoords = 0xF000F0;
        if (!hands) {
            s.rightHandItemState.clear();
            s.leftHandItemState.clear();
        }
        s.boundingBoxHeight /= s.scale;
        s.scale = 1;
        // who lies in bed or in a cradle is shown upright, or there would be nothing in the picture
        if (s.age == dragonrealms.people.Age.BABY || s.pose == net.minecraft.world.entity.Pose.SLEEPING) {
            s.pose = net.minecraft.world.entity.Pose.STANDING;
            s.bedOrientation = null;
            MotionPoser.upright(s);
        }
        return s;
    }

    private static void draw(GuiGraphicsExtractor g, PersonState s, float size, float high, int x0, int y0, int x1, int y1) {
        // who sits or kneels is lower
        float down = s.act == Act.BEG || s.act == Act.DOWN ? 0.56F : s.act == Act.PRAY ? 0.35F : s.act == Act.COWER ? 0.4F : s.act.seated() ? 0.1F : 0;
        if (s.age == dragonrealms.people.Age.BABY) {
            // hardly more than a head
            high += 0.14F;
            size *= 0.68F;
        }
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI), tilt = new Quaternionf().rotateX(0.04F);
        rotation.mul(tilt);
        g.entity(s, size, new Vector3f(0, high - down, 0), rotation, tilt, x0, y0, x1, y1);
    }
}
