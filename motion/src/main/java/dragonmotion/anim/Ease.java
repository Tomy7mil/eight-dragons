package dragonmotion.anim;

/** Small curves shared by the animations. */
public final class Ease {
    public static final float TAU = (float) (Math.PI * 2), RAD = (float) (Math.PI / 180);

    private Ease() {
    }

    public static float clamp(float t) {
        return Math.clamp(t, 0F, 1F);
    }

    public static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    public static float smooth(float t) {
        t = clamp(t);
        return t * t * (3 - 2 * t);
    }

    public static float smooth(float from, float to, float x) {
        return smooth((x - from) / (to - from));
    }

    public static float out(float t) {
        t = 1 - clamp(t);
        return 1 - t * t * t;
    }

    public static float sin(float turns) {
        return (float) Math.sin(turns * TAU);
    }

    public static float cos(float turns) {
        return (float) Math.cos(turns * TAU);
    }

    public static float frac(float x) {
        return x - (float) Math.floor(x);
    }

    /** 0 at start and end, 1 at the peak, smooth in between. */
    public static float bump(float t, float start, float peak, float end) {
        if (t <= start || t >= end) return 0;
        return smooth(t < peak ? (t - start) / (peak - start) : (end - t) / (end - peak));
    }

    /** Slow wandering between -1 and 1 that does not look like a machine. */
    public static float wander(float t, float seed) {
        return 0.55F * (float) Math.sin(t + seed) + 0.3F * (float) Math.sin(t * 1.73F + seed * 2.1F) + 0.15F * (float) Math.sin(t * 2.91F + seed * 0.7F);
    }
}
