package dragonmotion.client;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.context.ContextKey;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** The poses of the companion mods: spells go over the ones of here, the two-handed one of Spartan Weaponry is replaced. Their keys are private, and nothing happens when they are not found. */
final class Foreign {
    private static final ContextKey<Object> CAST = key("dragon_grimoires", "dragongrimoires.client.CastPose", "FRAME");
    private static final ContextKey<Object> TWO_HANDED = key("spartan_weaponry_unofficial", "org.xiyu.spartanweaponryunofficial.client.TwoHandedPose", "STYLE");

    private Foreign() {
    }

    @SuppressWarnings("unchecked")
    private static ContextKey<Object> key(String mod, String type, String name) {
        if (!ModList.get().isLoaded(mod)) return null;
        try {
            Field field = Class.forName(type).getDeclaredField(name);
            field.setAccessible(true);
            return (ContextKey<Object>) field.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("No pose of {} to share the body with", mod, e);
            return null;
        }
    }

    /** @param pose name of the gesture @param charge while it is prepared @param release after it left @param weight blend */
    record Cast(String pose, float charge, float release, float weight) {
    }

    private static Method shown;
    private static boolean asked;

    /** Whether a pack is seen on the back. */
    static boolean pack(net.minecraft.world.entity.LivingEntity wearer) {
        if (!asked) {
            asked = true;
            if (ModList.get().isLoaded("dragon_packs")) try {
                shown = Class.forName("dragonpacks.client.WornRenderer").getMethod("shown", net.minecraft.world.entity.LivingEntity.class);
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Packs are not known", e);
            }
        }
        try {
            return shown != null && (boolean) shown.invoke(null, wearer);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static Method[] cast;

    static Cast cast(HumanoidRenderState state) {
        Object frame = CAST == null ? null : state.getRenderData(CAST);
        if (frame == null) return null;
        try {
            if (cast == null) {
                String[] names = {"pose", "charge", "release", "weight"};
                Method[] found = new Method[names.length];
                for (int i = 0; i < names.length; i++) {
                    found[i] = frame.getClass().getDeclaredMethod(names[i]);
                    found[i].setAccessible(true);
                }
                cast = found;
            }
            return new Cast(cast[0].invoke(frame).toString(), (float) cast[1].invoke(frame), (float) cast[2].invoke(frame), (float) cast[3].invoke(frame));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static float castWeight(HumanoidRenderState state) {
        Cast c = cast(state);
        return c == null ? 0 : c.weight;
    }

    static void release(HumanoidRenderState state) {
        if (TWO_HANDED != null) state.setRenderData(TWO_HANDED, null);
    }

    /** The hands before the eyes have their own gestures for spells. */
    static void releaseAll(HumanoidRenderState state) {
        release(state);
        if (CAST != null) state.setRenderData(CAST, null);
    }
}
