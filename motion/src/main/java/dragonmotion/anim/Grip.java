package dragonmotion.anim;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Where the fist closes around a thing drawn as a flat picture with its pommel at the lower left and its point at the upper right.
 * Handles are of every length and place, so it is read from the picture: a narrow strip from the pommel to where the guard or the head opens.
 *
 * @param x     middle of the strip where it is held, in parts of the picture, y upwards
 * @param start pommel along the diagonal, in parts of the picture @param at the fist @param end the guard @param tip the other end
 */
public record Grip(float x, float y, float start, float at, float end, float tip) {
    private static final float DIAGONAL = (float) Math.sqrt(0.5);
    /** From the space of items in the hand to the one of the arm. */
    private static final Matrix4f BASE = new Matrix4f().rotationX(-90 * Ease.RAD).rotateY(180 * Ease.RAD);
    /** A strip longer than this is a shaft, which may be held anywhere. */
    private static final float SHAFT = 0.42F;

    /** Turns the picture: its diagonal to -z, where the hand points, and its upper left edge away from the arm. */
    private static final Matrix3f TURN = new Matrix3f(new Vector3f(0, -DIAGONAL, -DIAGONAL), new Vector3f(0, DIAGONAL, -DIAGONAL), new Vector3f(1, 0, 0));

    /**
     * Puts the handle in the middle of the fist and the point ahead.
     *
     * @param display how the game would show the picture in the hand (unit square to blocks)
     * @param turned  a picture with its point somewhere else, already turned in the display
     * @return what to do before the display, in the space of the held thing
     */
    public Matrix4f seat(Matrix4f display, Vector3f scale, boolean turned) {
        Matrix4f seat = new Matrix4f(), undo = new Matrix4f(display).invert();
        Vector3f way = display.transformDirection(new Vector3f(1, 1, 0)).normalize();
        // models for throwing and parrying turn the weapon round on purpose
        if (turned || way.y > 0.5F) seat.set(TURN).scale(scale).translate(-this.x, -this.y, -0.5F).mul(undo);
        else {
            seat.set(BASE);
            seat.translate(display.transformPosition(new Vector3f(this.x, this.y, 0.5F)).negate());
        }
        return seat;
    }

    /** Where along the diagonal the game would hold it. */
    public static float wish(Matrix4f display) {
        Vector3f fist = new Matrix4f(display).invert().transformPosition(new Vector3f(0, -2 / 16F, 0.6F / 16));
        return (fist.x + fist.y) * DIAGONAL;
    }

    /** With both hands on the handle of a sword, the main one is next to the guard. */
    public Grip nearGuard() {
        if (this.shaft()) return this;
        float at = Math.max(this.at, this.end - 0.075F), by = (at - this.at) * DIAGONAL;
        return new Grip(this.x + by, this.y + by, this.start, at, this.end, this.tip);
    }

    public boolean shaft() {
        return this.end - this.start > SHAFT;
    }

    /**
     * @param solid pixels by row from the top, then by column
     * @param wish  where a shaft would like to be held along the diagonal, in parts of the picture
     * @return null when there is no strip to hold
     */
    public static Grip find(boolean[][] solid, float wish) {
        int n = solid.length;
        float[] middle = new float[2 * n], width = new float[2 * n];
        int start = -1, end = -1;
        float narrow = n, last = 0;
        for (int s = 0; s < 2 * n - 1; s++) {
            // the run of this diagonal that is nearest to the middle and to the one before
            float best = Float.MAX_VALUE;
            for (int p = -n - 1, from = Integer.MIN_VALUE; p <= n + 1; p++) {
                boolean on = solid(solid, n, s, p);
                if (on && from == Integer.MIN_VALUE) from = p;
                if (on || from == Integer.MIN_VALUE) continue;
                float m = (from + p - 1) / 2F, off = 0.6F * Math.abs(m) + 0.4F * Math.abs(m - last);
                if (off < best && (start >= 0 || Math.abs(m) < n * 0.12F)) {   // not the wing of a guard that comes down beside the pommel
                    best = off;
                    middle[s] = m;
                    width[s] = (p - from) * 0.5F + 0.5F;
                }
                from = Integer.MIN_VALUE;
            }
            if (width[s] == 0) {
                if (start < 0) continue;
                end = s;
                break;
            }
            if (start < 0) start = s;
            last = middle[s];
            boolean pommel = s - start < n * 0.16F;
            if (!pommel && width[s] > narrow * 1.55F + n / 24F) {
                end = s;
                break;
            }
            if (s - start > n * 0.05F) narrow = Math.min(narrow, Math.max(width[s], n / 11F));
        }
        if (start < 0 || start > n * 0.7F) return null;
        int tip = 2 * n - 2;
        while (tip > start && !any(solid, n, tip)) tip--;
        if (end < 0) end = tip;
        float unit = DIAGONAL / n, from = start * unit, to = end * unit, half = (from + to) / 2;
        if (to - from > SHAFT) half = Math.clamp(wish, from + 0.09F, to - 0.07F);
        int s = Math.clamp(Math.round(half / unit), start, end - 1);
        float m = 0;
        int count = 0;
        for (int i = Math.max(start, s - 1); i <= Math.min(end - 1, s + 1); i++, count++) m += middle[i];
        m /= Math.max(1, count);
        return new Grip(((s + m) / 2 + 0.5F) / n, ((s - m) / 2 + 0.5F) / n, from, half, to, tip * unit);
    }

    private static boolean any(boolean[][] solid, int n, int s) {
        for (int p = -n; p <= n; p++) if (solid(solid, n, s, p)) return true;
        return false;
    }

    /** Pixel of a diagonal, counting the neighbour as well because every second one falls between two pixels. */
    private static boolean solid(boolean[][] solid, int n, int s, int p) {
        if ((s + p & 1) != 0) return solid(solid, n, s, p - 1) && solid(solid, n, s, p + 1);
        int x = (s + p) / 2, y = (s - p) / 2;
        return s + p >= 0 && s >= p && x < n && y < n && solid[n - 1 - y][x];
    }
}
