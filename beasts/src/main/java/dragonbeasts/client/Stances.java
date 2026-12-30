package dragonbeasts.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonbeasts.DragonBeasts;
import dragonbeasts.Pose;
import dragonbeasts.Posture;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Draws what a creature does with its body while it prepares something: over whatever its own model does, for any body that has parts with the names that the game uses. */
@EventBusSubscriber(modid = DragonBeasts.ID, value = Dist.CLIENT)
public final class Stances {
    /** @param since age of the creature when it began */
    private record Shown(Pose pose, int wind, int act, int since) {
    }

    /** One moment of it. @param ready 0 to 1 while it prepares @param done 0 to 1 while it acts @param weight how much of it is seen */
    private record Frame(Pose pose, float ready, float done, float weight, float age) {
    }

    private static final Int2ObjectMap<Shown> NOW = new Int2ObjectOpenHashMap<>();
    private static final ContextKey<Frame> FRAME = new ContextKey<>(DragonBeasts.id("stance"));
    private static final float OUT = 6;

    private Stances() {
    }

    private static void show(Posture p) {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(p.entity());
        if (e == null) return;
        Pose pose = p.pose() < 0 || p.pose() >= Pose.ALL.length ? Pose.NONE : Pose.ALL[p.pose()];
        if (NOW.size() > 200) NOW.clear();
        Shown old = NOW.get(p.entity());
        if (pose != Pose.NONE) NOW.put(p.entity(), new Shown(pose, p.wind(), p.act(), e.tickCount));
        else if (old != null) {
            // back to normal from where it is, not at once
            int t = e.tickCount - old.since;
            if (t < old.wind) NOW.remove(p.entity());
            else if (t < old.wind + old.act) NOW.put(p.entity(), new Shown(old.pose, old.wind, t - old.wind, old.since));
        }
    }

    @Nullable
    private static Frame frame(LivingEntity e, float age) {
        Shown s = NOW.get(e.getId());
        if (s == null) return null;
        float t = age - s.since;
        if (t > s.wind + s.act + OUT || t < -1 || !e.isAlive()) {
            NOW.remove(e.getId());
            return null;
        }
        float in = Math.clamp(t / Math.max(1, Math.min(7, s.wind * 0.5F)), 0F, 1F), out = Math.clamp((s.wind + s.act + OUT - t) / OUT, 0F, 1F);
        return new Frame(s.pose, Math.clamp(t / Math.max(1, s.wind), 0F, 1F), Math.clamp((t - s.wind) / Math.max(1, s.act), 0F, 1F), smooth(in) * smooth(out), t);
    }

    private static float smooth(float x) {
        return x * x * (3 - 2 * x);
    }

    @SubscribeEvent
    static void register(RegisterRenderStateModifiersEvent event) {
        Posture.shown = Stances::show;
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {
        }, (LivingEntity e, LivingEntityRenderState state) -> state.setRenderData(FRAME, NOW.isEmpty() || state.deathTime > 0 ? null : frame(e, state.ageInTicks)));
    }

    @SubscribeEvent
    static void left(ClientPlayerNetworkEvent.LoggingOut event) {
        NOW.clear();
    }

    // ---- the whole body

    /** The stack stands at the feet, y up, and the creature looks towards -z. */
    public static void whole(LivingEntityRenderState state, PoseStack stack) {
        Frame f = state.getRenderData(FRAME);
        if (f == null) return;
        float w = f.weight, r = smooth(f.ready), d = f.done, h = state.boundingBoxHeight, tremble = Mth.sin(f.age * 2.7F) * w;
        boolean acting = d > 0;
        switch (f.pose) {
            case HOWL, CAST -> pitch(stack, w * (acting ? Mth.lerp(quick(d), 9, -10) : 9 * r));
            case OVERHEAD -> pitch(stack, w * (acting ? Mth.lerp(quick(d), 10, -20) : 10 * r));
            case GRAB -> pitch(stack, w * (acting ? -14 : -7 * r));
            case THROW -> pitch(stack, w * (acting ? Mth.lerp(quick(d), 12, -12) : 12 * r));
            case SWEEP -> stack.rotateDegrees(Axis.YP, w * (acting ? Mth.lerp(quick(d), 38, -46) : 38 * r));
            case SPIN -> stack.rotateDegrees(Axis.YP, acting ? (1 - (1 - d) * (1 - d)) * -720 * Math.min(1, w * 1.3F) : r * 55 * w);
            case ROLL -> {
                stack.translate(0, h * 0.5F * w, 0);
                stack.rotateDegrees(Axis.XP, acting ? -f.done * 1080 : -r * 25 * w);
                stack.translate(0, -h * 0.5F * w, 0);
            }
            case CROUCH -> {
                if (acting) pitch(stack, -16 * w * (1 - d));
                else squash(stack, 1 + 0.05F * r * w, 1 - 0.16F * r * w);
            }
            case BACK -> {
                if (acting) pitch(stack, 20 * w * (1 - d));
                else squash(stack, 1 + 0.05F * r * w, 1 - 0.16F * r * w);
            }
            case AIM -> stack.translate(0, -0.14F * h * 0.5F * w, 0);
            case SHAKE -> stack.translate(tremble * 0.035F * r, 0, Mth.cos(f.age * 3.1F) * 0.02F * w * r);
            case REAR -> pitch(stack, w * (acting ? Mth.lerp(quick(d), 34, -4) : 34 * r), state.boundingBoxWidth * 0.35F);
            case LOW -> {
                pitch(stack, -w * (acting ? 12 : 9 * r));
                stack.translate(0, 0, acting ? 0 : 0.1F * r * w + tremble * 0.012F);
            }
            case SWELL -> {
                float s = 1 + w * (acting ? 0.2F * (1 - quick(d)) : 0.2F * r + tremble * 0.025F);
                squash(stack, s, s);
            }
            case SQUASH -> {
                float y = acting ? Mth.lerp(quick(Math.min(1, d * 2)), 0.6F, d < 0.6F ? 1.25F : 0.85F) : 1 - 0.4F * r;
                y = Mth.lerp(w, 1, y);
                squash(stack, 1 / Mth.sqrt(y), y);
            }
            case DIVE -> pitch(stack, w * (acting ? -30 : 18 * r), h * 0.5F);
            case STAGGER -> {
                pitch(stack, 14 * w * (1 - d));
                stack.rotateDegrees(Axis.ZP, Mth.sin(f.age * 1.4F) * 6 * w * (1 - d));
            }
            default -> {
            }
        }
    }

    /** Fast at first. */
    private static float quick(float d) {
        float x = Math.clamp(d * 2.6F, 0F, 1F);
        return 1 - (1 - x) * (1 - x);
    }

    /** Positive leans back. */
    private static void pitch(PoseStack stack, float degrees) {
        stack.rotateDegrees(Axis.XP, degrees);
    }

    private static void pitch(PoseStack stack, float degrees, float back) {
        stack.translate(0, 0, back);
        stack.rotateDegrees(Axis.XP, degrees);
        stack.translate(0, 0, -back);
    }

    private static void squash(PoseStack stack, float wide, float high) {
        stack.scale(wide, high, wide);
    }

    // ---- its parts

    private record Parts(@Nullable ModelPart head, @Nullable ModelPart body, @Nullable ModelPart right, @Nullable ModelPart left, @Nullable ModelPart crossed, @Nullable ModelPart rightLeg, @Nullable ModelPart leftLeg, @Nullable ModelPart rightFront,
                         @Nullable ModelPart leftFront, @Nullable ModelPart rightHind, @Nullable ModelPart leftHind, @Nullable ModelPart tail) {
    }

    private static final Map<Model<?>, Parts> PARTS = new WeakHashMap<>();

    private static Parts parts(Model<?> model) {
        return PARTS.computeIfAbsent(model, m -> {
            Function<String, @Nullable ModelPart> all = m.root().createPartLookup();
            return new Parts(all.apply("head"), all.apply("body"), all.apply("right_arm"), all.apply("left_arm"), all.apply("arms"), all.apply("right_leg"), all.apply("left_leg"), all.apply("right_front_leg"), all.apply("left_front_leg"), all.apply("right_hind_leg"),
                    all.apply("left_hind_leg"), all.apply("tail"));
        });
    }

    /** After every {@link Model#setupAnim}: also of armour and of whatever else is drawn from the same state. */
    public static void parts(Model<?> model, Object state) {
        if (!(state instanceof LivingEntityRenderState living)) return;
        Frame f = living.getRenderData(FRAME);
        if (f == null) return;
        Parts p = parts(model);
        float w = f.weight, r = smooth(f.ready), d = f.done, q = quick(d);
        boolean acting = d > 0;
        // raiders keep their arms crossed until they need them; their model says so again every time
        if (p.crossed != null && p.right != null && p.left != null && w > 0.3F && f.pose != Pose.SHAKE) {
            p.crossed.visible = false;
            p.right.visible = p.left.visible = true;
        }
        switch (f.pose) {
            case GRAB -> {
                float open = acting ? Mth.lerp(q, 0.9F, -0.25F) : 0.9F * r;
                arm(p.right, w, -1.5F - 0.1F * Mth.sin(f.age * 0.9F), open, 0);
                arm(p.left, w, -1.5F + 0.1F * Mth.sin(f.age * 0.9F), -open, 0);
                turn(p.crossed, w, -1.3F);
                turn(p.head, w, acting ? 0.25F : -0.2F * r);
            }
            case HOWL -> {
                boolean legs = p.rightFront != null;
                turn(p.head, w, acting ? Mth.lerp(q, legs ? -0.9F : -0.7F, 0.15F) : (legs ? -0.9F : -0.7F) * r + 0.04F * Mth.sin(f.age * 2.2F));
                arm(p.right, w * r, 0.5F, 0, 0.75F);
                arm(p.left, w * r, 0.5F, 0, -0.75F);
                turn(p.crossed, w * r, -0.4F);
            }
            case AIM -> {
                // one knee on the ground
                turn(p.rightLeg, w, 0.95F);
                turn(p.leftLeg, w, -1.05F);
                if (p.leftLeg != null) p.leftLeg.z += 1.5F * w;
            }
            case OVERHEAD -> {
                float x = acting ? Mth.lerp(q, -2.9F, -0.35F) : -2.9F * r;
                arm(p.right, w, x, -0.15F, 0);
                arm(p.left, w, x, 0.15F, 0);
                turn(p.crossed, w, acting ? 0 : -1.6F * r);
            }
            case SWEEP -> {
                arm(p.right, w, -1.35F, acting ? Mth.lerp(q, 0.9F, -0.9F) : 0.9F * r, 0.2F);
                arm(p.left, w, 0.35F, 0, -0.35F);
                if (p.right == null) spread(p, w * (acting ? 1 - q : r));
            }
            case SPIN -> {
                arm(p.right, w, -0.3F, 0, 1.45F * (acting ? 1 : r));
                arm(p.left, w, -0.3F, 0, -1.45F * (acting ? 1 : r));
            }
            case CAST -> {
                float x = -2.4F + 0.18F * Mth.sin(f.age * 0.7F);
                arm(p.right, w * (acting ? 1 - q : r), x, 0, 0.45F);
                arm(p.left, w * (acting ? 1 - q : r), x, 0, -0.45F);
                turn(p.crossed, w * (acting ? 1 - q : r), -1.5F);
                turn(p.head, w * (acting ? 1 - q : r), -0.25F);
                if (p.rightFront != null) spread(p, w * (acting ? 1 - q : r));
            }
            case THROW -> {
                arm(p.right, w, acting ? Mth.lerp(q, -3.4F, -0.7F) : -3.4F * r, 0, 0.1F);
                arm(p.left, w, acting ? 0.3F : -0.9F * r, 0, 0);
                turn(p.crossed, w, acting ? -0.4F : -1.7F * r);
                if (p.right == null) turn(p.head, w, acting ? Mth.lerp(q, -0.5F, 0.3F) : -0.5F * r);
            }
            case CROUCH, DIVE -> {
                arm(p.right, w, acting ? -2.6F : 0.9F * r, 0, 0.15F);
                arm(p.left, w, acting ? -2.6F : 0.9F * r, 0, -0.15F);
                if (acting) {
                    turn(p.rightLeg, w, 0.8F);
                    turn(p.leftLeg, w, 0.5F);
                    turn(p.rightFront, w, -1.1F);
                    turn(p.leftFront, w, -1.0F);
                    turn(p.rightHind, w, 1.1F);
                    turn(p.leftHind, w, 1.0F);
                } else {
                    turn(p.rightFront, w * r, -0.75F);
                    turn(p.leftFront, w * r, -0.75F);
                    turn(p.rightHind, w * r, 0.55F);
                    turn(p.leftHind, w * r, 0.55F);
                    turn(p.head, w * r, 0.15F);
                }
                if (p.tail != null && p.rightFront != null) p.tail.yRot += Mth.sin(f.age * 1.3F) * 0.35F * w * (1 - d);
            }
            case BACK -> {
                if (acting) {
                    turn(p.rightLeg, w * (1 - d), -0.9F);
                    turn(p.leftLeg, w * (1 - d), -0.5F);
                } else {
                    turn(p.rightFront, w * r, -0.5F);
                    turn(p.leftFront, w * r, -0.5F);
                    turn(p.rightHind, w * r, 0.5F);
                    turn(p.leftHind, w * r, 0.5F);
                }
            }
            case REAR -> {
                float up = w * (acting ? 1 - q : r);
                turn(p.rightFront, up, -1.15F + 0.25F * Mth.sin(f.age * 0.8F));
                turn(p.leftFront, up, -1.0F - 0.25F * Mth.sin(f.age * 0.8F));
                turn(p.rightHind, up, -0.5F);
                turn(p.leftHind, up, -0.5F);
                turn(p.head, up, -0.35F);
                arm(p.right, up, -2.7F, 0, 0.3F);
                arm(p.left, up, -2.7F, 0, -0.3F);
            }
            case LOW -> {
                turn(p.head, w, p.rightFront != null ? 0.55F : 0.25F);
                // a leg scrapes the ground while it waits
                if (!acting && p.rightFront != null) p.rightFront.xRot = Mth.lerp(w, p.rightFront.xRot, -0.5F + 0.55F * Mth.sin(f.age * 0.85F));
                arm(p.right, w, acting ? 1.1F : -1.9F * r, 0, 0.25F);
                arm(p.left, w, acting ? 1.1F : -0.6F * r, 0, -0.25F);
                turn(p.crossed, w, -0.3F);
            }
            case SHAKE -> {
                if (p.head != null) p.head.yRot += Mth.sin(f.age * 2.3F) * 0.16F * w * r;
                arm(p.right, w * r * 0.7F, -0.5F + 0.2F * Mth.sin(f.age * 2.9F), 0, 0.3F);
                arm(p.left, w * r * 0.7F, -0.5F - 0.2F * Mth.sin(f.age * 2.9F), 0, -0.3F);
            }
            case STAGGER -> {
                turn(p.head, w * (1 - d), -0.55F);
                arm(p.right, w * (1 - d), -0.7F, 0, 0.8F);
                arm(p.left, w * (1 - d), -0.7F, 0, -0.8F);
            }
            default -> {
            }
        }
    }

    private static void turn(@Nullable ModelPart part, float w, float x) {
        if (part != null) part.xRot = Mth.lerp(w, part.xRot, x);
    }

    private static void arm(@Nullable ModelPart part, float w, float x, float y, float z) {
        if (part == null) return;
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }

    /** The front legs of what has no arms, lifted. */
    private static void spread(Parts p, float w) {
        turn(p.rightFront, w, -1.2F);
        turn(p.leftFront, w, -0.3F);
        turn(p.head, w, -0.2F);
    }
}
