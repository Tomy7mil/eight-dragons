package dragonmotion.client;

import dragonmotion.DragonMotion;
import dragonmotion.anim.Rig;
import net.minecraft.util.context.ContextKey;
import org.joml.Vector3f;

/**
 * The shape of a body under what it wears, in pixels and to each side. All that is drawn with the parts of a humanoid model follows it: skin, clothes, armour and ornaments.
 * Armour is cut for one body, that of a broad man: on that of a woman it is taken in, so that it lies around her as it does around him, and covers as much.
 * Set it in the state that is drawn with {@link #KEY}, or on the parts of a model with {@link Bend#shape}.
 *
 * @param bust how far the chest of a woman stands out @param waist how much narrower the waist is @param belly stands out below the chest @param chest breadth of a strong one, to the front
 * @param arms thicker arms @param legs thicker legs
 */
public record Figure(float bust, float waist, float hips, float shoulders, float belly, float chest, float arms, float legs) {
    public static final ContextKey<Figure> KEY = new ContextKey<>(DragonMotion.id("figure"));

    /** Heights of the lines along which each limb is cut to be shaped; the joint is one of them. */
    static final float[][] ROWS = {{}, {1.2F, 2.4F, 3.4F, 4.3F, 5.2F, 6.1F, Rig.WAIST, 8.2F, 9.4F, 10.6F}, {1, Rig.ELBOW_AT, 7}, {1, Rig.ELBOW_AT, 7}, {1.5F, 3.5F, Rig.KNEE_AT}, {1.5F, 3.5F, Rig.KNEE_AT}};
    /** from side to side: the front is round, the rest is not */
    static final float[] FRONT = {-3.2F, -1.7F, 0, 1.7F, 3.2F}, MIDDLE = {0};

    public static float smooth(float from, float to, float v) {
        float t = Math.clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float bell(float v, float from, float top, float to) {
        return v < top ? smooth(from, top, v) : 1 - smooth(top, to, v);
    }

    /** How much wider the trunk is at a height, to each side. Cloth that hangs from the waist needs it, too. */
    public float side(float y) {
        return this.shoulders * (1 - smooth(2, 5.6F, y)) - this.waist * bell(y, 3, 6.7F, 10) + this.hips * smooth(7.4F, 11.2F, y) + this.belly * 0.4F * bell(y, 3.6F, 8.4F, 13.5F);
    }

    /** How far the front stands out there. */
    public float front(float x, float y) {
        float a = Math.abs(x), out = -this.waist * 0.3F * bell(y, 4.6F, 7, 10);
        if (this.bust > 0) out += this.bust * smooth(1.1F, 4.1F, y) * (1 - smooth(4.6F, 6.6F, y)) * (1 - smooth(2.7F, 4.1F, a)) * (1 - 0.34F * smooth(1.2F, 0, a));
        if (this.chest > 0) out += this.chest * smooth(0.4F, 2.4F, y) * (1 - smooth(4, 5.8F, y)) * (1 - 0.6F * smooth(2.6F, 4, a)) * (1 - 0.25F * smooth(0.8F, 0, a));
        if (this.belly > 0) out += this.belly * bell(y, 3.4F, 8.2F, 13) * (1 - 0.4F * smooth(1.6F, 4, a));
        return out;
    }

    /** How far the back stands out at a height. */
    public float back(float y) {
        return this.hips * 0.5F * smooth(8.4F, 11.2F, y) - this.waist * 0.25F * bell(y, 3.4F, 6.8F, 9.6F) + this.belly * 0.12F * bell(y, 3.6F, 8, 12);
    }

    public boolean woman() {
        return this.bust > 0;
    }

    /** How far something reaches out that does so by d in the cut for everybody: plates thicker than half a pixel lose up to that much, and what lies on them comes along. */
    private static float thin(float d, float less) {
        return d - less * Math.clamp((d - 0.5F) / 0.5F, 0, 1);
    }

    private static float out(float v, float half, float less) {
        return Math.abs(v) <= half ? v : Math.copySign(half + thin(Math.abs(v) - half, less), v);
    }

    /** Cloth that hangs down from the shoulders or the belt over the legs does not go in at the waist: it only makes room for what stands out under it. */
    void hang(Vector3f p) {
        p.z += p.z > 0 ? Math.max(0, this.back(p.y)) : -Math.max(0, this.front(p.x, p.y));
    }

    /** Whether a side of something on the trunk that goes from here to there is such cloth, with the armour under it. */
    static boolean hangs(float nearest, float lowest) {
        return nearest > 2.5F && lowest > 14;
    }

    /** Moves a point of a limb, given in pixels from its joint. */
    public void move(int limb, boolean slim, Vector3f p) {
        this.move(limb, slim, false, p);
    }

    /**
     * The same.
     *
     * @param limb   as in {@link Rig}
     * @param sleeve whether it is a sleeve of armour, or something over one, on a thin arm: they are all cut for broad ones
     */
    public void move(int limb, boolean slim, boolean sleeve, Vector3f p) {
        boolean woman = this.woman();
        switch (limb) {
            case Rig.BODY -> {
                float far = Math.max(Math.abs(p.x) - 4, Math.abs(p.z) - 2), near = woman ? 1 - 0.7F * smooth(2.6F, 4.6F, far) : Math.clamp(1 - far / 1.7F, 0.22F, 1), x = p.x;
                if (woman) {
                    float less = 0.12F + 0.24F * bell(p.y, 1.6F, 6.7F, 11.6F);
                    p.x = out(p.x, 4, less);
                    p.z = out(p.z, 2, p.z < 0 ? Math.max(less, 0.3F * bell(p.y, 0.6F, 4.2F, 9)) : less);
                }
                p.x += Math.clamp(x / 4, -1, 1) * this.side(p.y) * near;
                p.z -= p.z < 0 ? Math.min(1, -p.z / 2) * this.front(x, p.y) * near : -Math.min(1, p.z / 2) * this.back(p.y) * near;
            }
            case Rig.RIGHT_ARM, Rig.LEFT_ARM -> {
                float side = limb == Rig.RIGHT_ARM ? -1 : 1, middle = side * (slim ? 0.5F : 1), more = 1 + this.arms / 2 * (1 - 0.55F * smooth(3, 9, p.y));
                if (woman) {
                    float x = p.x - side * (slim && !sleeve ? 0.5F : 1), half = slim && !sleeve ? 1.5F : 2;
                    x = out(x, half, 0.3F);
                    // three pixels under it instead of four
                    if (sleeve) x = Math.abs(x) <= 2 ? x * 0.75F : Math.copySign(Math.abs(x) - 0.5F, x);
                    p.x = middle + x;
                    p.z = out(p.z, 2, 0.3F);
                }
                p.x = middle + (p.x - middle) * more;
                p.z *= more;
            }
            case Rig.RIGHT_LEG, Rig.LEFT_LEG -> {
                float side = limb == Rig.RIGHT_LEG ? -1 : 1, high = 1 - smooth(0, 7.5F, p.y), far = Math.max(Math.abs(p.x) - 2, Math.abs(p.z) - 2), near = woman ? 1 - 0.7F * smooth(1.6F, 3.4F, far) : Math.clamp(1 - far / 1.7F, 0.22F, 1);
                if (woman) {
                    p.x = out(p.x, 2, 0.16F);
                    p.z = out(p.z, 2, 0.16F);
                }
                float out = Math.clamp((p.x * side + 2) / 4, 0, 1);
                p.x += side * out * (this.hips * high + this.legs * (0.4F + 0.6F * high)) * near;
                p.z += (p.z > 0 ? this.hips * 0.5F * high : 0) * near + Math.clamp(p.z / 2, -1, 1) * this.legs * 0.5F * high * near;
            }
            default -> {
            }
        }
    }
}
