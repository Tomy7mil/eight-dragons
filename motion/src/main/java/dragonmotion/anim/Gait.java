package dragonmotion.anim;

/**
 * Shape of the steps at a speed. The distance of a cycle follows from the ground a foot covers while it stands, so feet do not slide.
 *
 * @param run    0 walking, 1 running
 * @param stand  part of the cycle a foot is on the floor
 * @param sweep  pixels a foot travels backwards while standing
 * @param lift   pixels a foot is raised
 */
public record Gait(float run, float stand, float sweep, float lift) {
    private static final float PIXEL = 0.9375F / 16;

    public static Gait at(float speed, float crouch) {
        float run = Ease.smooth(1.9F, 5.2F, speed) * (1 - 0.7F * crouch), sweep = Ease.lerp(run, 3 + 5.5F * Ease.smooth(0, 2.6F, speed), 14.5F);
        return new Gait(run, Ease.lerp(run, 0.6F, 0.36F), sweep, Ease.lerp(run, 2.2F, 4.4F));
    }

    /** Blocks walked in a full cycle of two steps. */
    public float cycle() {
        return this.sweep * PIXEL / this.stand;
    }

    /** Position of a foot along the movement (pixels, positive ahead) at a phase. */
    public float along(float phase) {
        if (phase < this.stand) return this.sweep * (0.5F - phase / this.stand);
        float t = (phase - this.stand) / (1 - this.stand);
        // leaves the floor with its speed and reaches a little further than it lands
        return this.sweep * (-0.5F + Ease.smooth(t) + 0.10F * Ease.sin(t * 0.5F) * (t - 0.35F));
    }

    public float height(float phase) {
        if (phase < this.stand) return 0;
        float t = (phase - this.stand) / (1 - this.stand);
        return this.lift * (float) Math.sin(Math.PI * Math.pow(t, Ease.lerp(this.run, 0.85F, 0.62F)));
    }
}
