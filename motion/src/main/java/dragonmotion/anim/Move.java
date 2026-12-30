package dragonmotion.anim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A strike, written for the right hand as a few key poses. Time runs from 0 to 1 while winding up, to 2 through the strike and to 3 while recovering.
 * Hand positions are seen from the neck and turn with the chest, so a strike comes from the hips, then the shoulders and at last the hand.
 */
public final class Move {
    private record Key(float time, Pose pose) {
    }

    /** What the point of the weapon draws in the air. */
    public enum Trail {ARC, LINE, NONE}

    private final List<Key> keys = new ArrayList<>();
    private float[][] slopes;
    public Trail trail = Trail.ARC;
    /** Both hands hold a weapon of their own and strike together. */
    public boolean bothHands;
    /** More than 1 takes longer to swing. */
    public float weight = 1;

    private Move() {
    }

    private Move key(float time, Consumer<Pose> writer) {
        Pose pose = this.keys.isEmpty() ? new Pose() : new Pose().set(this.keys.getLast().pose);
        writer.accept(pose);
        this.keys.add(new Key(time, pose));
        return this;
    }

    private Move line() {
        this.trail = Trail.LINE;
        return this;
    }

    private Move heavy(float weight) {
        this.weight = weight;
        return this;
    }

    /** Smooth curve through the keys that never leaves the range between two of them (Fritsch-Carlson). */
    public Pose sample(float t, Pose out) {
        int n = this.keys.size();
        if (this.slopes == null) this.slopes = this.slopes();
        int i = 0;
        while (i < n - 2 && t > this.keys.get(i + 1).time) i++;
        Key a = this.keys.get(i), b = this.keys.get(i + 1);
        float h = b.time - a.time, s = Ease.clamp((t - a.time) / h), s2 = s * s, s3 = s2 * s;
        float h00 = 2 * s3 - 3 * s2 + 1, h10 = s3 - 2 * s2 + s, h01 = -2 * s3 + 3 * s2, h11 = s3 - s2;
        for (int c = 0; c < Pose.SIZE; c++)
            out.v[c] = h00 * a.pose.v[c] + h10 * h * this.slopes[i][c] + h01 * b.pose.v[c] + h11 * h * this.slopes[i + 1][c];
        // a full turn ends where it started
        out.v[Pose.RYAW] = out.v[Pose.RYAW] - 360 * Math.round(out.v[Pose.RYAW] / 360);
        return out;
    }

    private float[][] slopes() {
        int n = this.keys.size();
        float[][] result = new float[n][Pose.SIZE];
        for (int c = 0; c < Pose.SIZE; c++)
            for (int i = 1; i < n - 1; i++) {
                Key a = this.keys.get(i - 1), b = this.keys.get(i), d = this.keys.get(i + 1);
                float h0 = b.time - a.time, h1 = d.time - b.time, d0 = (b.pose.v[c] - a.pose.v[c]) / h0, d1 = (d.pose.v[c] - b.pose.v[c]) / h1;
                if (d0 * d1 > 0) {
                    float w0 = 2 * h1 + h0, w1 = h1 + 2 * h0;
                    result[i][c] = (w0 + w1) / (w0 / d0 + w1 / d1);
                }
            }
        return result;
    }

    // ---- one hand. chest(yaw to the right, pitch forward, roll), hand(side, out, y, z), blade(yaw out, pitch up, roll)

    /** Downwards from the right shoulder to the left hip. */
    public static final Move CUT_RIGHT = new Move()
            .key(0, p -> p.chest(18, 2, 0).lean(8, 0, 0).hand(0, 8.5F, 0, -2).blade(0, 35, 70, -40).hand(1, 7, 7, -4).blade(1, 0, 20, 0).foot(0, 1.2F, 0, 3, 20).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.5F, 0.5F))
            .key(1, p -> p.chest(36, -2, 4).lean(14, 0, 0).hand(0, 9.5F, -3, 1.5F).blade(0, 55, 80, -45).hand(1, 4, 5, -7).root(0, 0.7F, 1.2F))
            .key(1.45F, p -> p.chest(2, 8, 0).lean(0, 2, 0).hand(0, 2.5F, 3, -8.8F).blade(0, 12, 12, -52).hand(1, 6, 8, -3).root(0, 1, -1))
            .key(2, p -> p.chest(-34, 14, -4).lean(-10, 3, 0).hand(0, -5, 9.5F, -5).blade(0, -80, -38, -62).hand(1, 9, 9, 2).root(0, 1.4F, -1.8F).foot(1, 0.8F, 0, -4, 5))
            .key(2.3F, p -> p.chest(-38, 15, -5).hand(0, -5.8F, 9.6F, -3.8F).blade(0, -98, -42, -65))
            .key(3, p -> p.chest(-26, 9, -2).hand(0, -3.5F, 8.5F, -5.5F).blade(0, -80, -25, -55).root(0, 0.6F, -0.8F));

    /** Back again, flat, from the left hip to the right. */
    public static final Move CUT_LEFT = new Move()
            .key(0, p -> p.chest(-26, 7, -2).lean(-6, 0, 0).hand(0, -3.5F, 7, -5.5F).blade(0, -80, 0, 70).hand(1, 7, 8, 1).foot(0, 0.8F, 0, 2, 20).foot(1, 0.8F, 0, -3, 5).root(0, 0.7F, 0))
            .key(1, p -> p.chest(-38, 8, -3).lean(-12, 0, 0).hand(0, -5.5F, 5.5F, -4.5F).blade(0, -108, 14, 78).hand(1, 7.5F, 7, 2))
            .key(1.45F, p -> p.chest(-2, 5, 0).lean(0, 0, 0).hand(0, 3, 3.6F, -8.9F).blade(0, -14, 6, 86).hand(1, 8, 7, -1).root(0, 0.9F, -1.2F))
            .key(2, p -> p.chest(34, 2, 3).lean(12, 0, 0).hand(0, 11, 1.5F, -3).blade(0, 78, 16, 92).hand(1, 5, 6.5F, -6).foot(0, 1, 0, 0.5F, 25))
            .key(2.3F, p -> p.chest(38, 1, 4).hand(0, 11.5F, 1.5F, -1.5F).blade(0, 98, 22, 94))
            .key(3, p -> p.chest(24, 1, 2).hand(0, 9.5F, 3.5F, -2.5F).blade(0, 60, 45, 60).root(0, 0.5F, 0));

    /** Straight down with the weight of the body. */
    public static final Move OVERHEAD = new Move()
            .key(0, p -> p.chest(12, -4, 0).lean(4, 0, 0).hand(0, 6, -3, -3).blade(0, 10, 85, 0).hand(1, 5, 4, -6).foot(0, 1, 0, 3, 18).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.3F, 0.8F))
            .key(1, p -> p.chest(16, -13, 0).lean(6, -4, 0).hand(0, 6.4F, -5.4F, -1.4F).blade(0, -14, 128, -4).hand(1, 4, 0, -7).root(0, -0.4F, 1.5F))
            .key(1.45F, p -> p.chest(0, 8, 0).lean(0, 2, 0).hand(0, 3, -1, -9).blade(0, 2, 52, -4).hand(1, 6, 6, -5).root(0, 0.8F, -1.2F))
            .key(2, p -> p.chest(-14, 30, 0).lean(-4, 6, 0).hand(0, 1, 9, -7.4F).blade(0, -8, 0, -8).hand(1, 8, 9, 2).root(0, 2.2F, -2).foot(1, 0.8F, 0, -5, 5))
            .key(2.3F, p -> p.chest(-15, 32, 0).hand(0, 0.8F, 9.8F, -6.6F).blade(0, -10, -4, -10))
            .key(3, p -> p.chest(-8, 16, 0).lean(0, 0, 0).hand(0, 2.5F, 8.5F, -6.5F).blade(0, -10, -15, -10).root(0, 0.8F, -0.6F));

    public static final Move THRUST = new Move()
            .key(0, p -> p.chest(20, 3, 0).lean(10, 0, 0).hand(0, 8.2F, 6, -0.5F).blade(0, -22, 8, -20).hand(1, 4, 4, -8).foot(0, 1, 0, 3.5F, 30).foot(1, 0.6F, 0, -2, 0).root(0, 0.7F, 1))
            .key(1, p -> p.chest(30, 1, 0).lean(15, 0, 0).hand(0, 9.2F, 5.6F, 3.2F).blade(0, -36, 4, -30).hand(1, 3, 3.4F, -8.6F).root(0, 1, 2))
            .key(1.5F, p -> p.chest(-8, 10, 0).lean(-2, 4, 0).hand(0, 4.6F, 2.5F, -8.6F).blade(0, 10, 2, -60).hand(1, 7, 7, -2).root(0, 1.6F, -2.4F).foot(1, 0.6F, 0, -6, 0))
            .key(2, p -> p.chest(-30, 13, 0).lean(-12, 5, 0).hand(0, 6, 1.8F, -9.2F).blade(0, 40, 1, -90).hand(1, 8, 8, 3).root(0, 1.8F, -3))
            .key(2.25F, p -> p.chest(-31, 13, 0))
            .key(3, p -> p.chest(-6, 7, 0).lean(0, 0, 0).hand(0, 5.5F, 6, -5).blade(0, 5, 20, -30).hand(1, 7, 8, -1).root(0, 0.8F, -0.8F)).line();

    /** The thrust of a rapier: long step, the other arm thrown back. */
    public static final Move LUNGE = new Move()
            .key(0, p -> p.chest(26, 0, 0).lean(16, 0, 0).hand(0, 8, 5, -1).blade(0, -30, 10, -60).hand(1, 8, 0, 4).foot(0, 0.5F, 0, 3, 50).foot(1, 0.4F, 0, -1.5F, 0).root(0, 0.8F, 1.5F))
            .key(1, p -> p.chest(30, -3, 0).lean(20, 0, 0).hand(0, 9, 4, 1.6F).blade(0, -38, 6, -80).hand(1, 8, -2, 4).root(0, 1.4F, 2.4F))
            .key(1.5F, p -> p.chest(8, 12, 0).lean(6, 8, 0).hand(0, 4.6F, 0.6F, -9).blade(0, -14, 1, -90).hand(1, 9, 3, 5).root(0, 2.6F, -3.6F).foot(1, 0.4F, 0, -8.5F, 0))
            .key(2, p -> p.chest(0, 15, 0).lean(2, 9, 0).hand(0, 5, 0.4F, -9.3F).blade(0, -2, 0, -90).hand(1, 9.5F, 4, 5).root(0, 3, -4.4F))
            .key(2.3F, p -> p.chest(-1, 15, 0))
            .key(3, p -> p.chest(14, 4, 0).lean(8, 0, 0).hand(0, 6, 5, -4.5F).blade(0, -18, 14, -60).hand(1, 8, 3, 3).root(0, 0.9F, -0.6F).foot(1, 0.4F, 0, -3, 0)).line();

    /** From the right hip up over the left shoulder. */
    public static final Move RISING = new Move()
            .key(0, p -> p.chest(24, 10, 2).lean(8, 0, 0).hand(0, 8, 8.5F, -1).blade(0, 40, -35, -125).hand(1, 7, 7, -4).foot(0, 1.2F, 0, 3, 20).foot(1, 0.8F, 0, -2.5F, 5).root(0, 1.2F, 0.5F))
            .key(1, p -> p.chest(34, 15, 4).lean(12, 0, 0).hand(0, 8.5F, 9, 1.5F).blade(0, 72, -48, -130).hand(1, 5, 7, -6).root(0, 1.8F, 0.8F))
            .key(1.45F, p -> p.chest(4, 5, 0).lean(0, 0, 0).hand(0, 3, 3.5F, -8.8F).blade(0, 14, -6, -130).hand(1, 6, 8, -3).root(0, 0.6F, -1))
            .key(2, p -> p.chest(-28, -7, -4).lean(-10, -2, 0).hand(0, -3.6F, -4.4F, -8).blade(0, -62, 54, -128).hand(1, 9, 9, 1).root(0, -0.2F, -1.2F))
            .key(2.3F, p -> p.chest(-32, -9, -5).hand(0, -4.8F, -5, -7).blade(0, -80, 66, -126))
            .key(3, p -> p.chest(-18, 0, -2).hand(0, -1, 1.5F, -7).blade(0, -48, 45, -70).root(0, 0.4F, -0.4F));

    /** Small quick cut from the wrist. */
    public static final Move FLICK = new Move()
            .key(0, p -> p.chest(-14, 4, 0).lean(-4, 0, 0).hand(0, 0, 4.5F, -7.5F).blade(0, -55, 10, 70).hand(1, 7, 6.5F, -4).foot(0, 0.8F, 0, 2, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.5F, 0))
            .key(1, p -> p.chest(-22, 5, 0).hand(0, -2.5F, 4, -7).blade(0, -92, 14, 80))
            .key(1.45F, p -> p.chest(2, 5, 0).lean(0, 0, 0).hand(0, 3.5F, 2.8F, -8.9F).blade(0, -6, 4, 90).root(0, 0.7F, -1))
            .key(2, p -> p.chest(18, 3, 0).lean(6, 0, 0).hand(0, 7.5F, 2, -7).blade(0, 74, 8, 95).hand(1, 5, 6, -6))
            .key(3, p -> p.chest(10, 2, 0).lean(0, 0, 0).hand(0, 6, 4.5F, -6).blade(0, 30, 30, 50).root(0, 0.4F, 0));

    /** A whole turn with the arm stretched. */
    public static final Move SPIN = new Move()
            .key(0, p -> p.chest(24, 6, 0).lean(14, 0, 0).hand(0, 9, 3.5F, -2).blade(0, 50, 20, -80).hand(1, 6, 5, -5).foot(0, 1.4F, 0, 2, 20).foot(1, 1.4F, 0, -2, 20).root(0, 1, 0.4F))
            .key(1, p -> p.chest(38, 9, 0).lean(34, 0, 0).hand(0, 10, 3.5F, 0).blade(0, 74, 10, -88).hand(1, 4, 5, -7).root(0, 2, 0.6F))
            .key(1.5F, p -> p.chest(-18, 8, 0).lean(-170, 3, 0).hand(0, 8.6F, 3, -7).blade(0, 26, 2, -90).hand(1, 9.5F, 4, 0).root(0, 1, 0).foot(0, 1.4F, 0.6F, 2, 20))
            .key(2, p -> p.chest(-30, 8, 0).lean(-360, 3, 0).hand(0, 6.5F, 4, -8).blade(0, -4, -2, -90).hand(1, 10, 5, 1).root(0, 1.4F, -0.6F).foot(0, 1.4F, 0, 2, 20))
            .key(2.35F, p -> p.chest(-42, 9, 0).lean(-376, 3, 0).hand(0, 2, 5, -8.4F).blade(0, -46, -8, -88))
            .key(3, p -> p.chest(-24, 6, 0).lean(-364, 0, 0).hand(0, 1, 6.5F, -7).blade(0, -50, 8, -60).hand(1, 8, 8, 0).root(0, 0.6F, -0.4F)).heavy(1.25F);

    /** Mace or hammer into the floor, both feet leave it. */
    public static final Move SLAM = new Move()
            .key(0, p -> p.chest(10, -4, 0).hand(0, 6, -3, -3).blade(0, 10, 90, 0).hand(1, 7, 3, -4).foot(0, 1.2F, 0, 2, 18).foot(1, 1.2F, 0, -1.5F, 10).root(0, 1.8F, 0.4F))
            .key(1, p -> p.chest(14, -18, 0).lean(0, -8, 0).hand(0, 6.4F, -5.6F, -0.6F).blade(0, -14, 144, 0).hand(1, 7, -4, -3).root(0, -4.5F, 0.6F).foot(0, 1.4F, 3, 4, 18).foot(1, 1.2F, 4, 0, 10))
            .key(1.45F, p -> p.chest(0, 12, 0).lean(0, 4, 0).hand(0, 3, -1, -9).blade(0, 2, 50, 0).hand(1, 8, 4, -2).root(0, -0.5F, -1.5F).foot(0, 1.4F, 0.8F, 3, 18).foot(1, 1.2F, 0.6F, -3, 10))
            .key(2, p -> p.chest(-10, 40, 0).lean(-4, 12, 0).hand(0, 1, 9.2F, -7.4F).blade(0, -4, 22, 0).hand(1, 9.5F, 7, 3).root(0, 4.4F, -2.4F).foot(0, 1.6F, 0, 3.5F, 18).foot(1, 1.4F, 0, -4.5F, 10))
            .key(2.4F, p -> p.chest(-10, 42, 0).root(0, 4.8F, -2.4F))
            .key(3, p -> p.chest(-4, 16, 0).lean(0, 0, 0).hand(0, 3, 8.5F, -6).blade(0, -8, -10, -8).hand(1, 7.5F, 8, -2).root(0, 1.2F, -0.6F).foot(0, 1, 0, 2, 18).foot(1, 1, 0, -2, 10)).heavy(1.35F);

    /** Axe strikes: like cuts, with a longer pull and the whole back behind them. */
    public static final Move CHOP_RIGHT = new Move()
            .key(0, p -> p.chest(26, 0, 2).lean(10, 0, 0).hand(0, 9, -2, -1).blade(0, 40, 85, -40).hand(1, 5, 5, -6).foot(0, 1.4F, 0, 3.4F, 25).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.4F, 1))
            .key(1, p -> p.chest(46, -6, 6).lean(18, -2, 0).hand(0, 9.5F, -4.5F, 2.5F).blade(0, 60, 112, -40).hand(1, 2, 3.5F, -8).root(0, 0.4F, 2))
            .key(1.5F, p -> p.chest(0, 14, 0).lean(0, 4, 0).hand(0, 2.8F, 2.5F, -9).blade(0, 10, 22, -46).hand(1, 7, 8, -2).root(0, 1.4F, -1.4F))
            .key(2, p -> p.chest(-40, 24, -5).lean(-14, 6, 0).hand(0, -4.5F, 9.8F, -5).blade(0, -62, -48, -52).hand(1, 9.5F, 8, 4).root(0, 2.2F, -2.4F).foot(1, 0.8F, 0, -5, 5))
            .key(2.35F, p -> p.chest(-44, 26, -6).hand(0, -5.4F, 10, -4).blade(0, -76, -54, -54))
            .key(3, p -> p.chest(-24, 12, -2).lean(-4, 0, 0).hand(0, -2.5F, 9, -5.5F).blade(0, -60, -25, -50).root(0, 0.8F, -0.8F));

    public static final Move CHOP_LEFT = new Move()
            .key(0, p -> p.chest(-28, 8, -2).lean(-8, 0, 0).hand(0, -3.5F, 5, -6).blade(0, -75, 25, 60).hand(1, 7, 7, 1).foot(0, 1, 0, 2, 20).foot(1, 0.8F, 0, -3, 5).root(0, 0.7F, 0))
            .key(1, p -> p.chest(-44, 4, -4).lean(-16, 0, 0).hand(0, -5.6F, 1, -4).blade(0, -104, 50, 62).hand(1, 7.5F, 7, 3).root(0, 0.7F, 0.6F))
            .key(1.5F, p -> p.chest(2, 12, 0).lean(0, 3, 0).hand(0, 3.5F, 4, -8.8F).blade(0, -8, 4, 72).hand(1, 8, 6, 0).root(0, 1.3F, -1.6F))
            .key(2, p -> p.chest(42, 14, 5).lean(14, 3, 0).hand(0, 11, 6, -1).blade(0, 82, -18, 80).hand(1, 4, 6, -7).root(0, 1.6F, -1.4F))
            .key(2.35F, p -> p.chest(47, 14, 6).hand(0, 11, 6.4F, 0.5F).blade(0, 100, -20, 82))
            .key(3, p -> p.chest(26, 5, 2).lean(4, 0, 0).hand(0, 9.5F, 6, -1.5F).blade(0, 62, 20, 55).root(0, 0.6F, 0));

    public static final Move FLAT_RIGHT = new Move()
            .key(0, p -> p.chest(18, 2, 0).lean(6, 0, 0).hand(0, 8.5F, 4, -3).blade(0, 40, 30, -75).hand(1, 7, 7, -3).foot(0, 1, 0, 2, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.5F, 0.4F))
            .key(1, p -> p.chest(30, 1, 0).lean(10, 0, 0).hand(0, 10, 3, 0).blade(0, 72, 24, -84))
            .key(1.45F, p -> p.chest(0, 5, 0).lean(0, 0, 0).hand(0, 3, 3, -9).blade(0, 10, 4, -88).root(0, 0.8F, -0.8F))
            .key(2, p -> p.chest(-28, 7, 0).lean(-8, 0, 0).hand(0, -4, 5, -6).blade(0, -72, -6, -92).hand(1, 8.5F, 7, 1))
            .key(3, p -> p.chest(-16, 4, 0).lean(0, 0, 0).hand(0, -1, 6, -6.5F).blade(0, -50, 5, -70).root(0, 0.4F, 0));

    public static final Move FLAT_LEFT = new Move()
            .key(0, p -> p.chest(-20, 5, 0).lean(-6, 0, 0).hand(0, -2.5F, 5, -6.5F).blade(0, -65, 4, 80).hand(1, 8, 7, 0).foot(0, 1, 0, 2, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.5F, 0))
            .key(1, p -> p.chest(-32, 6, 0).lean(-10, 0, 0).hand(0, -4.8F, 4.5F, -5.4F).blade(0, -96, 6, 86))
            .key(1.45F, p -> p.chest(0, 5, 0).lean(0, 0, 0).hand(0, 3.5F, 3.2F, -8.9F).blade(0, -8, 3, 90).root(0, 0.8F, -0.8F))
            .key(2, p -> p.chest(28, 3, 0).lean(8, 0, 0).hand(0, 10.5F, 3, -3.5F).blade(0, 76, 4, 92).hand(1, 6, 7, -4))
            .key(3, p -> p.chest(14, 2, 0).lean(0, 0, 0).hand(0, 8, 5, -4).blade(0, 40, 25, 60).root(0, 0.4F, 0));

    /** Dagger from above into the chest. */
    public static final Move STAB = new Move()
            .key(0, p -> p.chest(20, 0, 0).lean(8, 0, 0).hand(0, 7, 1, -2).blade(0, -10, 20, 0).hand(1, 5, 5, -6.5F).foot(0, 1, 0, 2.5F, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.5F, 0.6F))
            .key(1, p -> p.chest(32, -2, 0).lean(12, 0, 0).hand(0, 8, 0, 2).blade(0, -30, 14, 0).hand(1, 3.5F, 4.4F, -8).root(0, 0.5F, 1.4F))
            .key(1.4F, p -> p.chest(-10, 10, 0).lean(-4, 3, 0).hand(0, 3.5F, 2.4F, -9.2F).blade(0, 12, -6, 0).hand(1, 7, 7, -2).root(0, 1.2F, -2).foot(1, 0.8F, 0, -4.5F, 5))
            .key(2, p -> p.chest(-22, 13, 0).lean(-8, 4, 0).hand(0, 3.4F, 3, -9.2F).blade(0, 24, -10, 0).hand(1, 8.5F, 7.5F, 2).root(0, 1.4F, -2.4F))
            .key(3, p -> p.chest(-4, 5, 0).lean(0, 0, 0).hand(0, 5.5F, 5, -5.5F).blade(0, 0, 25, 0).hand(1, 6.5F, 6, -4).root(0, 0.5F, -0.4F)).line();

    public static final Move DOUBLE_STAB = new Move()
            .key(0, p -> p.chest(22, 2, 0).lean(8, 0, 0).hand(0, 7, 5, -1).blade(0, -22, 8, -30).hand(1, 5, 5, -6.5F).foot(0, 1, 0, 2.5F, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.7F, 0.6F))
            .key(1, p -> p.chest(34, 1, 0).lean(12, 0, 0).hand(0, 7.4F, 4.8F, 2.6F).blade(0, -36, 6, -30).root(0, 0.9F, 1.4F))
            .key(1.25F, p -> p.chest(-10, 9, 0).lean(-4, 2, 0).hand(0, 3.6F, 1.5F, -9.2F).blade(0, 12, 6, -60).root(0, 1.2F, -1.6F).foot(1, 0.8F, 0, -4, 5))
            .key(1.6F, p -> p.chest(20, 5, 0).lean(6, 0, 0).hand(0, 6.6F, 4, -2).blade(0, -22, 2, -60).root(0, 1.2F, -1))
            .key(2, p -> p.chest(-26, 14, 0).lean(-10, 4, 0).hand(0, 4, 4, -9.2F).blade(0, 30, -6, -80).hand(1, 8.5F, 7, 2).root(0, 1.9F, -3).foot(1, 0.8F, 0, -5.5F, 5))
            .key(3, p -> p.chest(-4, 5, 0).lean(0, 0, 0).hand(0, 5.5F, 5.5F, -5.5F).blade(0, 0, 22, -30).hand(1, 6.5F, 6, -4).root(0, 0.6F, -0.5F)).line();

    /** Both blades cross in front of the chest and open. */
    public static final Move CROSS_CUT = new Move()
            .key(0, p -> p.chest(0, -4, 0).hand(0, 8.5F, -2, -2).blade(0, 30, 80, -40).hand(1, 8.5F, -2, -2).blade(1, 30, 80, -40).foot(0, 1.4F, 0, 2, 20).foot(1, 1.4F, 0, -2, 20).root(0, 0.8F, 0.6F))
            .key(1, p -> p.chest(0, -14, 0).lean(0, -4, 0).hand(0, 9.5F, -4, 1.4F).blade(0, 48, 96, -40).hand(1, 9.5F, -4, 1.4F).blade(1, 48, 96, -40).root(0, -0.4F, 1.6F))
            .key(1.45F, p -> p.chest(0, 14, 0).lean(0, 4, 0).hand(0, 1.5F, 2.6F, -8.6F).blade(0, 2, 16, -50).hand(1, 1.5F, 3.6F, -7.6F).blade(1, 2, 16, -50).root(0, 1.6F, -2).foot(1, 1.2F, 0, -5, 10))
            .key(2, p -> p.chest(0, 24, 0).lean(0, 8, 0).hand(0, -4, 8.4F, -5.6F).blade(0, -74, -34, -62).hand(1, -4, 9.6F, -4.4F).blade(1, -74, -34, -62).root(0, 2.6F, -2.8F))
            .key(2.35F, p -> p.chest(0, 25, 0).hand(0, -4.6F, 8.6F, -4.8F).blade(0, -86, -38, -62).hand(1, -4.6F, 9.8F, -3.6F).blade(1, -86, -38, -62))
            .key(3, p -> p.chest(0, 9, 0).lean(0, 0, 0).hand(0, 6, 7, -5).blade(0, 0, 15, -20).hand(1, 6, 7, -5).blade(1, 0, 15, -20).root(0, 0.8F, -0.6F)).heavy(1.2F);

    /** A whole turn with both arms stretched, one blade behind the other. */
    public static final Move WHIRL = new Move()
            .key(0, p -> p.chest(24, 6, 0).lean(14, 0, 0).hand(0, 9, 3.5F, -2).blade(0, 50, 20, -80).hand(1, 3, 4.5F, -7.6F).blade(1, -40, 10, 80).foot(0, 1.4F, 0, 2, 20).foot(1, 1.4F, 0, -2, 20).root(0, 1, 0.4F))
            .key(1, p -> p.chest(38, 9, 0).lean(34, 0, 0).hand(0, 10, 3.5F, 0).blade(0, 74, 10, -88).hand(1, -1, 4.6F, -7.6F).blade(1, -74, 8, 86).root(0, 2, 0.6F))
            .key(1.5F, p -> p.chest(-18, 8, 0).lean(-170, 3, 0).hand(0, 8.6F, 3, -7).blade(0, 26, 2, -90).hand(1, 9, 3.6F, -5).blade(1, 26, 2, 90).root(0, 1, 0).foot(0, 1.4F, 0.6F, 2, 20))
            .key(2, p -> p.chest(-30, 8, 0).lean(-360, 3, 0).hand(0, 6.5F, 4, -8).blade(0, -4, -2, -90).hand(1, 10.5F, 3, -1).blade(1, 74, 4, 92).root(0, 1.4F, -0.6F).foot(0, 1.4F, 0, 2, 20))
            .key(2.35F, p -> p.chest(-42, 9, 0).lean(-376, 3, 0).hand(0, 2, 5, -8.4F).blade(0, -46, -8, -88).hand(1, 11, 3, 0.5F).blade(1, 96, 8, 92))
            .key(3, p -> p.chest(-24, 6, 0).lean(-364, 0, 0).hand(0, 1, 6.5F, -7).blade(0, -50, 8, -60).hand(1, 8, 6, -2).blade(1, 40, 34, 50).root(0, 0.6F, -0.4F)).heavy(1.25F);

    /** From behind: a hand over the mouth, the other one low, and down with the weight. */
    public static final Move SILENT = new Move()
            .key(0, p -> p.chest(12, 6, 0).lean(4, 0, 0).hand(0, 6, 6.4F, -2).blade(0, -10, 0, 0).hand(1, 5, 2, -6.5F).blade(1, 10, 40, 0).foot(0, 1, 0, 2.5F, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.8F, 0.4F))
            .key(1, p -> p.chest(20, 4, 0).hand(0, 7, 6.2F, 1.4F).blade(0, -24, 4, 0).hand(1, 0.4F, -0.8F, -8.4F).root(0, 0.8F, 0.6F))
            .key(1.5F, p -> p.chest(-8, 8, 0).hand(0, 3, 5.6F, -8.8F).blade(0, 6, 6, 0).hand(1, 0.2F, -0.4F, -7.6F).root(0, 1, -1.4F))
            .key(2, p -> p.chest(-12, 14, 3).hand(0, 2.6F, 6.6F, -8.6F).blade(0, 10, 2, 0).hand(1, 0.2F, 1.4F, -7.4F).root(0, 2.4F, -1.4F))
            .key(3, p -> p.chest(-4, 10, 0).hand(0, 5, 7, -5).blade(0, 0, 20, 0).hand(1, 5, 7, -4.5F).root(0, 1, -0.4F)).line();

    static {
        SILENT.bothHands = true;
        WHIRL.bothHands = true;
        CROSS_CUT.bothHands = true;
    }

    // ---- fists

    public static final Move JAB = new Move()
            .key(0, p -> p.chest(8, 5, 0).lean(12, 0, 0).hand(0, 4, 2, -5).hand(1, 4, 1.5F, -6).foot(0, 1, 0, 3, 30).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.8F, 0.4F))
            .key(1, p -> p.chest(-4, 5, 0).hand(1, 4.6F, 2.4F, -3).root(0, 0.9F, 0.8F))
            .key(1.5F, p -> p.chest(28, 9, 0).lean(18, 2, 0).hand(1, 2.6F, 0.6F, -9.2F).hand(0, 3.6F, 1.4F, -5).root(0, 1.2F, -1.8F))
            .key(2, p -> p.chest(28, 9, 0))
            .key(3, p -> p.chest(8, 5, 0).lean(12, 0, 0).hand(1, 4, 1.5F, -6).root(0, 0.8F, 0));

    public static final Move CROSS = new Move()
            .key(0, p -> p.chest(12, 5, 0).lean(12, 0, 0).hand(0, 4, 2, -5).hand(1, 4, 1.5F, -6).foot(0, 1, 0, 3, 30).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.8F, 0.4F))
            .key(1, p -> p.chest(30, 3, 0).lean(18, 0, 0).hand(0, 5, 2.6F, -1.5F).root(0, 1, 1.4F))
            .key(1.45F, p -> p.chest(-24, 12, 0).lean(-8, 4, 0).hand(0, 2.6F, 0.4F, -9.3F).hand(1, 4, 1.6F, -4.5F).root(0, 1.4F, -2.8F).foot(1, 0.8F, 0, -5, 5))
            .key(2, p -> p.chest(-28, 13, 0).lean(-10, 4, 0))
            .key(3, p -> p.chest(10, 5, 0).lean(12, 0, 0).hand(0, 4, 2, -5).hand(1, 4, 1.5F, -6).root(0, 0.8F, 0));

    public static final Move HOOK = new Move()
            .key(0, p -> p.chest(20, 5, 0).lean(12, 0, 0).hand(0, 7, 2, -4).hand(1, 4, 1.5F, -6).foot(0, 1, 0, 3, 30).foot(1, 0.8F, 0, -2.5F, 5).root(0, 0.8F, 0.4F))
            .key(1, p -> p.chest(38, 5, 3).lean(20, 0, 0).hand(0, 10, 2, -1).root(0, 1.2F, 0.8F))
            .key(1.45F, p -> p.chest(-10, 8, 0).lean(-4, 2, 0).hand(0, 4, 0.8F, -8.4F).root(0, 1.2F, -1.8F))
            .key(2, p -> p.chest(-42, 9, -3).lean(-18, 2, 0).hand(0, -3.5F, 1, -6.4F).hand(1, 5, 2.6F, -3.5F))
            .key(3, p -> p.chest(4, 5, 0).lean(8, 0, 0).hand(0, 4, 2, -5).hand(1, 4, 1.5F, -6).root(0, 0.8F, 0));

    public static final Move UPPERCUT = new Move()
            .key(0, p -> p.chest(20, 10, 0).lean(12, 0, 0).hand(0, 6, 6, -4).hand(1, 4, 1.5F, -6).foot(0, 1, 0, 3, 30).foot(1, 0.8F, 0, -2.5F, 5).root(0, 1.8F, 0.4F))
            .key(1, p -> p.chest(30, 18, 5).lean(14, 0, 0).hand(0, 6, 9.4F, -2.5F).root(0, 3.4F, 0.4F))
            .key(1.5F, p -> p.chest(-10, 0, 0).lean(-4, -2, 0).hand(0, 2.8F, 1.6F, -8).root(0, 0.4F, -1.8F))
            .key(2, p -> p.chest(-22, -10, -4).lean(-8, -4, 0).hand(0, 2.4F, -5, -5.5F).hand(1, 6, 4, -3).root(0, -1, -2))
            .key(2.3F, p -> p.chest(-23, -11, -4).root(0, -1.2F, -2))
            .key(3, p -> p.chest(8, 5, 0).lean(12, 0, 0).hand(0, 4, 2, -5).hand(1, 4, 1.5F, -6).root(0, 0.8F, 0)).heavy(1.15F);

    /** Push with whatever is in the hand. */
    public static final Move BASH = new Move()
            .key(0, p -> p.chest(14, 3, 0).lean(6, 0, 0).hand(0, 6, 4, -4).blade(0, 0, 70, 0).hand(1, 7, 7, -3).foot(0, 1, 0, 2.5F, 20).foot(1, 0.8F, 0, -2, 5).root(0, 0.6F, 0.4F))
            .key(1, p -> p.chest(24, 2, 0).hand(0, 6.5F, 4, -1.5F).root(0, 0.8F, 1.4F))
            .key(1.5F, p -> p.chest(-14, 12, 0).lean(-6, 4, 0).hand(0, 2.6F, 2, -9.2F).blade(0, -10, 76, 0).root(0, 1.4F, -3).foot(1, 0.8F, 0, -5, 5))
            .key(2, p -> p.chest(-16, 12, 0))
            .key(3, p -> p.chest(0, 4, 0).lean(0, 0, 0).hand(0, 5.5F, 5, -5.5F).root(0, 0.5F, 0));

    // ---- both hands on one weapon: the other hand stands behind the main one

    private static final float POMMEL = -3.3F;

    public static final Move HEAVY_RIGHT = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(28, -2, 3).lean(12, 0, 0).hand(0, 4, 0, -5).blade(0, 40, 72, -45).foot(0, 1.4F, 0, 3.4F, 28).foot(1, 1, 0, -2.6F, 5).root(0, 0.6F, 1))
            .key(1, p -> p.chest(48, -8, 7).lean(20, -2, 0).hand(0, 4.4F, -3, -3.4F).blade(0, 62, 98, -45).root(0, 0.6F, 2.2F))
            .key(1.5F, p -> p.chest(4, 12, 0).lean(0, 4, 0).hand(0, 1.6F, 3, -8.6F).blade(0, 12, 14, -52).root(0, 1.6F, -1.4F))
            .key(2, p -> p.chest(-42, 20, -5).lean(-16, 5, 0).hand(0, -1.6F, 8, -6.2F).blade(0, -78, -34, -60).root(0, 2.4F, -2.6F).foot(1, 1, 0, -5.5F, 5))
            .key(2.35F, p -> p.chest(-47, 22, -6).hand(0, -2.2F, 8.4F, -5.6F).blade(0, -100, -40, -64))
            .key(3, p -> p.chest(-28, 10, -2).lean(-6, 0, 0).hand(0, 0, 7.5F, -6.4F).blade(0, -72, -14, -52).root(0, 0.9F, -0.8F));

    public static final Move HEAVY_LEFT = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(-30, 6, -2).lean(-10, 0, 0).hand(0, -0.5F, 6, -6.4F).blade(0, -76, 4, 74).foot(0, 1.2F, 0, 2.6F, 28).foot(1, 1, 0, -3, 5).root(0, 0.9F, 0.4F))
            .key(1, p -> p.chest(-48, 5, -5).lean(-18, 0, 0).hand(0, -2.2F, 4.6F, -5.6F).blade(0, -112, 16, 80).root(0, 1.2F, 1.4F))
            .key(1.5F, p -> p.chest(-2, 11, 0).lean(0, 3, 0).hand(0, 1.8F, 3.6F, -8.4F).blade(0, -10, 6, 84).root(0, 1.4F, -1.6F))
            .key(2, p -> p.chest(42, 9, 5).lean(16, 2, 0).hand(0, 4, 2.6F, -6).blade(0, 84, 14, 90).root(0, 1.6F, -1.8F))
            .key(2.35F, p -> p.chest(48, 8, 6).hand(0, 4.4F, 2, -5.4F).blade(0, 108, 24, 92))
            .key(3, p -> p.chest(28, 2, 2).lean(8, 0, 0).hand(0, 4, 2.4F, -5.4F).blade(0, 62, 48, 40).root(0, 0.7F, 0));

    public static final Move HEAVY_RISING = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(28, 12, 2).lean(12, 0, 0).hand(0, 3.6F, 7.6F, -4).blade(0, 48, -30, -120).foot(0, 1.4F, 0, 3.4F, 28).foot(1, 1, 0, -2.6F, 5).root(0, 1.6F, 0.8F))
            .key(1, p -> p.chest(44, 18, 6).lean(18, 0, 0).hand(0, 4, 8, -3).blade(0, 82, -42, -128).root(0, 2.6F, 1.2F))
            .key(1.5F, p -> p.chest(4, 6, 0).lean(0, 0, 0).hand(0, 1.6F, 3, -8.6F).blade(0, 10, -2, -130).root(0, 0.8F, -1.4F))
            .key(2, p -> p.chest(-34, -12, -5).lean(-12, -4, 0).hand(0, -1, -4, -5.4F).blade(0, -58, 66, -130).root(0, -0.4F, -1.6F))
            .key(2.35F, p -> p.chest(-38, -14, -6).hand(0, -1.4F, -4.6F, -4.6F).blade(0, -72, 84, -130))
            .key(3, p -> p.chest(-18, -2, -2).lean(-4, 0, 0).hand(0, 1, 1, -6.4F).blade(0, -40, 60, -70).root(0, 0.5F, -0.3F));

    public static final Move HEAVY_OVERHEAD = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(6, -6, 0).lean(4, 0, 0).hand(0, 2, -2.5F, -5.5F).blade(0, 0, 95, 0).foot(0, 1.4F, 0, 3.4F, 22).foot(1, 1, 0, -2.4F, 5).root(0, 0.4F, 1))
            .key(1, p -> p.chest(8, -19, 0).lean(4, -6, 0).hand(0, 1.6F, -5.6F, -5.6F).blade(0, 0, 112, 0).root(0, -0.8F, 2))
            .key(1.5F, p -> p.chest(0, 14, 0).lean(0, 4, 0).hand(0, 1.2F, 0, -8.8F).blade(0, 0, 44, 0).root(0, 1, -1.6F))
            .key(2, p -> p.chest(-6, 38, 0).lean(-2, 10, 0).hand(0, 0.8F, 8, -7.4F).blade(0, -2, 22, 0).root(0, 3.4F, -2.8F).foot(1, 1, 0, -6, 5))
            .key(2.35F, p -> p.chest(-6, 40, 0).hand(0, 0.8F, 8.6F, -6.8F).blade(0, -2, 19, 0).root(0, 3.6F, -2.8F))
            .key(3, p -> p.chest(-2, 18, 0).lean(0, 2, 0).hand(0, 1.6F, 7, -6.8F).blade(0, -6, 0, 0).root(0, 1.2F, -1));

    public static final Move HEAVY_THRUST = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(30, 4, 0).lean(16, 0, 0).hand(0, 4.2F, 4.5F, -4).blade(0, -34, 6, -20).foot(0, 1, 0, 3.6F, 34).foot(1, 0.8F, 0, -2.4F, 0).root(0, 0.9F, 1.2F))
            .key(1, p -> p.chest(42, 2, 0).lean(24, 0, 0).hand(0, 4.8F, 4, -2).blade(0, -58, 5, -30).root(0, 1.4F, 2.6F))
            .key(1.5F, p -> p.chest(-4, 14, 0).lean(-2, 6, 0).hand(0, 1.6F, 2.6F, -8.8F).blade(0, 6, 2, -60).root(0, 2.2F, -3).foot(1, 0.8F, 0, -7, 0))
            .key(2, p -> p.chest(-14, 18, 0).lean(-6, 7, 0).hand(0, 1.6F, 2.4F, -9).blade(0, 18, 0, -80).root(0, 2.6F, -3.8F))
            .key(2.3F, p -> p.chest(-15, 18, 0))
            .key(3, p -> p.chest(4, 7, 0).lean(4, 0, 0).hand(0, 2.6F, 5, -6.4F).blade(0, -8, 24, -20).root(0, 0.9F, -0.8F).foot(1, 0.8F, 0, -3, 0)).line();

    public static final Move HEAVY_SPIN = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(30, 5, 0).lean(18, 0, 0).hand(0, 3.6F, 4, -5.4F).blade(0, 50, 22, -80).foot(0, 1.8F, 0, 2, 25).foot(1, 1.8F, 0, -2, 20).root(0, 1.2F, 0.4F))
            .key(1, p -> p.chest(46, 8, 0).lean(40, 0, 0).hand(0, 4, 4, -4.6F).blade(0, 82, 14, -88).root(0, 2.6F, 0.6F))
            .key(1.5F, p -> p.chest(-6, 10, 0).lean(-160, 4, 0).hand(0, 2, 3.4F, -8.2F).blade(0, 14, 3, -90).root(0, 1.4F, 0).foot(0, 1.8F, 0.8F, 2, 25))
            .key(2, p -> p.chest(-28, 11, 0).lean(-360, 4, 0).hand(0, 1, 4, -8.4F).blade(0, -10, -4, -90).root(0, 1.8F, -0.8F).foot(0, 1.8F, 0, 2, 25))
            .key(2.4F, p -> p.chest(-46, 13, 0).lean(-382, 3, 0).hand(0, -1.4F, 5.4F, -7.4F).blade(0, -66, -14, -88))
            .key(3, p -> p.chest(-26, 7, 0).lean(-366, 0, 0).hand(0, 0.5F, 6.4F, -6.8F).blade(0, -60, 4, -60).root(0, 0.8F, -0.5F)).heavy(1.3F);

    public static final Move HEAVY_SLAM = new Move()
            .key(0, p -> p.grip(1, POMMEL).chest(6, 4, 0).hand(0, 2, 0, -6).blade(0, 0, 90, 0).foot(0, 1.4F, 0, 2, 20).foot(1, 1.4F, 0, -1.5F, 12).root(0, 2.8F, 0.4F))
            .key(1, p -> p.chest(8, -24, 0).lean(0, -10, 0).hand(0, 1.6F, -5.8F, -5.6F).blade(0, 0, 118, 0).root(0, -6, 0.4F).foot(0, 1.6F, 4, 5, 20).foot(1, 1.4F, 5.4F, 0.5F, 12))
            .key(1.5F, p -> p.chest(0, 14, 0).lean(0, 6, 0).hand(0, 1.2F, 0, -8.8F).blade(0, 0, 44, 0).root(0, -0.8F, -1.8F).foot(0, 1.6F, 1, 3.4F, 20).foot(1, 1.4F, 0.8F, -3.4F, 12))
            .key(2, p -> p.chest(-4, 44, 0).lean(-2, 16, 0).hand(0, 0.8F, 8.4F, -7.2F).blade(0, 0, 44, 0).root(0, 5, -3).foot(0, 1.8F, 0, 4, 20).foot(1, 1.6F, 0, -5.4F, 12))
            .key(2.45F, p -> p.chest(-4, 46, 0).root(0, 5.4F, -3))
            .key(3, p -> p.chest(0, 18, 0).lean(0, 2, 0).hand(0, 1.6F, 7.2F, -6.8F).blade(0, -4, -2, 0).root(0, 1.4F, -1).foot(0, 1.2F, 0, 2.6F, 20).foot(1, 1.2F, 0, -2.6F, 10)).heavy(1.4F);

    // ---- shafts: the other hand goes ahead

    public static final Move POLE_RIGHT = new Move()
            .key(0, p -> p.grip(1, 6.4F).chest(28, 2, 0).lean(14, 0, 0).hand(0, 6, 6, -2.4F).blade(0, -14, 22, -70).foot(0, 1.6F, 0, 3.4F, 30).foot(1, 1.2F, 0, -3, 5).root(0, 1, 1))
            .key(1, p -> p.chest(50, 0, 3).lean(26, 0, 0).hand(0, 6.4F, 5, -1.4F).blade(0, -8, 26, -80).root(0, 1.4F, 1.8F))
            .key(1.5F, p -> p.chest(0, 9, 0).lean(0, 3, 0).hand(0, 5, 5.4F, -3.6F).blade(0, -16, 2, -86).root(0, 1.8F, -1))
            .key(2, p -> p.chest(-50, 12, -3).lean(-24, 3, 0).hand(0, 3.4F, 6, -5).blade(0, -40, -8, -90).root(0, 2, -1.6F).foot(1, 1.2F, 0, -5, 5))
            .key(2.35F, p -> p.chest(-56, 12, -4).lean(-28, 3, 0).hand(0, 3, 6.2F, -5).blade(0, -48, -10, -90))
            .key(3, p -> p.chest(-28, 6, -1).lean(-10, 0, 0).hand(0, 4.6F, 6.4F, -3.4F).blade(0, -34, 6, -70).root(0, 0.9F, -0.6F));

    public static final Move POLE_LEFT = new Move()
            .key(0, p -> p.grip(1, 6.4F).chest(-30, 6, 0).lean(-10, 0, 0).hand(0, 3.6F, 6.4F, -4.6F).blade(0, -44, 0, 80).foot(0, 1.4F, 0, 3, 30).foot(1, 1.2F, 0, -3.4F, 5).root(0, 1, 0.4F))
            .key(1, p -> p.chest(-54, 6, -3).lean(-22, 0, 0).hand(0, 3, 6, -5).blade(0, -56, 4, 86).root(0, 1.4F, 1))
            .key(1.5F, p -> p.chest(-4, 9, 0).lean(0, 2, 0).hand(0, 4.4F, 5.4F, -4).blade(0, -16, 0, 90).root(0, 1.6F, -1.2F))
            .key(2, p -> p.chest(46, 7, 3).lean(24, 2, 0).hand(0, 6, 5.4F, -1.8F).blade(0, 4, 6, 92).root(0, 1.6F, -1))
            .key(2.35F, p -> p.chest(52, 6, 4).lean(28, 2, 0).hand(0, 6.4F, 5.2F, -1.4F).blade(0, 8, 10, 92))
            .key(3, p -> p.chest(28, 3, 1).lean(12, 0, 0).hand(0, 6, 6, -2.4F).blade(0, -12, 18, 40).root(0, 0.9F, 0));

    public static final Move REAP_RIGHT = new Move()
            .key(0, p -> p.grip(1, 5.6F).chest(34, 10, 2).lean(18, 0, 0).hand(0, 6, 6, -2.4F).blade(0, -4, 0, -80).foot(0, 2, 0, 3.2F, 35).foot(1, 1.8F, 0, -2.6F, 15).root(0, 2, 0.6F))
            .key(1, p -> p.chest(60, 10, 5).lean(34, 0, 0).hand(0, 6.4F, 5.4F, -1.4F).blade(0, 4, 4, -88).root(0, 2.6F, 1.2F))
            .key(1.5F, p -> p.chest(0, 18, 0).lean(0, 6, 0).hand(0, 4.8F, 6.6F, -4).blade(0, -16, -14, -88).root(0, 3, -0.8F))
            .key(2, p -> p.chest(-58, 16, -5).lean(-34, 5, 0).hand(0, 3, 6.4F, -5).blade(0, -44, -14, -90).root(0, 2.8F, -1.4F))
            .key(2.4F, p -> p.chest(-66, 15, -6).lean(-40, 4, 0).hand(0, 2.6F, 6, -5).blade(0, -54, -8, -90))
            .key(3, p -> p.chest(-32, 8, -1).lean(-14, 0, 0).hand(0, 4.4F, 6.6F, -3.6F).blade(0, -36, 0, -70).root(0, 1.2F, -0.4F));

    public static final Move REAP_LEFT = new Move()
            .key(0, p -> p.grip(1, 5.6F).chest(-36, 10, -2).lean(-16, 0, 0).hand(0, 3.4F, 6.6F, -4.8F).blade(0, -46, -6, 80).foot(0, 2, 0, 2.6F, 35).foot(1, 1.8F, 0, -3.2F, 15).root(0, 2, 0.4F))
            .key(1, p -> p.chest(-62, 9, -5).lean(-32, 0, 0).hand(0, 2.6F, 6, -5).blade(0, -60, 0, 86).root(0, 2.4F, 0.8F))
            .key(1.5F, p -> p.chest(-2, 17, 0).lean(0, 5, 0).hand(0, 4.6F, 6.4F, -4).blade(0, -16, -12, 90).root(0, 2.8F, -0.8F))
            .key(2, p -> p.chest(54, 12, 5).lean(32, 4, 0).hand(0, 6.2F, 5.6F, -1.8F).blade(0, 6, -4, 92).root(0, 2.4F, -0.8F))
            .key(2.4F, p -> p.chest(62, 10, 6).lean(38, 4, 0).hand(0, 6.4F, 5.2F, -1.4F).blade(0, 10, 4, 92))
            .key(3, p -> p.chest(32, 6, 2).lean(16, 0, 0).hand(0, 6, 6, -2.4F).blade(0, -10, 14, 40).root(0, 1.2F, 0));

    public static final Move POLE_OVERHEAD = new Move()
            .key(0, p -> p.grip(1, 6).chest(20, -4, 0).lean(10, 0, 0).hand(0, 5, 1, -3).blade(0, -14, 62, 0).foot(0, 1.4F, 0, 3.4F, 28).foot(1, 1, 0, -2.6F, 5).root(0, 0.6F, 1))
            .key(1, p -> p.chest(24, -14, 0).lean(12, -4, 0).hand(0, 4.4F, -2, -2.4F).blade(0, -14, 96, 0).root(0, -0.4F, 1.8F))
            .key(1.5F, p -> p.chest(2, 12, 0).lean(0, 4, 0).hand(0, 3.4F, 2, -5).blade(0, -8, 32, 0).root(0, 1.2F, -1.6F))
            .key(2, p -> p.chest(-12, 32, 0).lean(-4, 9, 0).hand(0, 2.8F, 5.6F, -4.6F).blade(0, -4, 11, 0).root(0, 3, -2.8F).foot(1, 1, 0, -6, 5))
            .key(2.35F, p -> p.chest(-12, 34, 0).hand(0, 2.8F, 6, -4.4F).blade(0, -4, 9, 0))
            .key(3, p -> p.chest(4, 12, 0).lean(4, 0, 0).hand(0, 4.6F, 6.4F, -3).blade(0, -18, 6, 0).root(0, 1.1F, -0.8F));

    public static final Move POLE_THRUST = new Move()
            .key(0, p -> p.grip(1, 7).chest(34, 4, 0).lean(20, 0, 0).hand(0, 6, 6, -2.8F).blade(0, -48, 6, 0).foot(0, 1.2F, 0, 3.8F, 36).foot(1, 0.8F, 0, -2.8F, 0).root(0, 1.2F, 1.2F))
            .key(1, p -> p.chest(46, 2, 0).lean(28, 0, 0).hand(0, 6.2F, 6, -1.8F).blade(0, -68, 5, 0).root(0, 1.6F, 2.8F))
            .key(1.5F, p -> p.chest(26, 9, 0).lean(14, 4, 0).grip(1, 4.6F).hand(0, 3.8F, 4.8F, -5.6F).blade(0, -46, -12, 0).root(0, 2.2F, -2.8F).foot(1, 0.8F, 0, -7, 0))
            .key(2, p -> p.chest(22, 13, 0).lean(10, 5, 0).grip(1, 4).hand(0, 2.8F, 4.4F, -6.4F).blade(0, -40, -12, 0).root(0, 2.6F, -3.6F))
            .key(2.3F, p -> p.chest(21, 13, 0))
            .key(3, p -> p.chest(26, 6, 0).lean(14, 0, 0).grip(1, 6.4F).hand(0, 5.6F, 6, -2.4F).blade(0, -38, 8, 0).root(0, 1.1F, -0.6F).foot(1, 0.8F, 0, -3.4F, 0)).line();

    public static final Move POLE_THRUST_LOW = new Move()
            .key(0, p -> p.grip(1, 7).chest(34, 10, 0).lean(20, 0, 0).hand(0, 6, 5.4F, -2.8F).blade(0, -46, -2, 0).foot(0, 1.2F, 0, 3.8F, 36).foot(1, 0.8F, 0, -2.8F, 0).root(0, 1.6F, 1.2F))
            .key(1, p -> p.chest(46, 6, 0).lean(28, 0, 0).hand(0, 6.2F, 5, -1.8F).blade(0, -62, -4, 0).root(0, 1.8F, 2.8F))
            .key(1.5F, p -> p.chest(26, 16, 0).lean(14, 6, 0).grip(1, 4.6F).hand(0, 3.8F, 5.4F, -5.4F).blade(0, -46, -12, 0).root(0, 3.2F, -2.8F).foot(1, 0.8F, 0, -7.4F, 0))
            .key(2, p -> p.chest(22, 21, 0).lean(10, 7, 0).grip(1, 4).hand(0, 2.8F, 5.2F, -6.2F).blade(0, -40, -12, 0).root(0, 3.8F, -3.6F))
            .key(2.3F, p -> p.chest(21, 21, 0))
            .key(3, p -> p.chest(26, 7, 0).lean(14, 0, 0).grip(1, 6.4F).hand(0, 5.6F, 6, -2.4F).blade(0, -38, 8, 0).root(0, 1.1F, -0.6F).foot(1, 0.8F, 0, -3.4F, 0)).line();

    /** The lower end of a staff comes up from below. */
    public static final Move POLE_BUTT = new Move()
            .key(0, p -> p.grip(1, 6).chest(-16, 6, 0).lean(-6, 0, 0).hand(0, 6, 6.4F, -2).blade(0, -24, 34, 0).foot(0, 1.2F, 0, 3, 28).foot(1, 1, 0, -2.6F, 5).root(0, 1.2F, 0.6F))
            .key(1, p -> p.chest(26, 12, 3).lean(14, 0, 0).hand(0, 6.6F, 8, 0).blade(0, -10, 60, 0).root(0, 1.8F, 1))
            .key(1.5F, p -> p.chest(-10, 6, 0).lean(-4, 2, 0).hand(0, 4.6F, 4, -7.4F).blade(0, 0, 108, 0).root(0, 1.2F, -1.8F).foot(0, 1.2F, 0, 0, 28))
            .key(2, p -> p.chest(-30, 0, -3).lean(-12, 0, 0).hand(0, 3.4F, 0, -8).blade(0, 0, 144, 0).root(0, 0.8F, -2.2F).foot(0, 1.2F, 0, -2, 28))
            .key(2.35F, p -> p.chest(-34, -2, -3).hand(0, 3.2F, -0.8F, -7.6F).blade(0, 0, 152, 0))
            .key(3, p -> p.chest(-6, 4, 0).lean(0, 0, 0).hand(0, 5, 5, -4).blade(0, -14, 60, 0).root(0, 0.9F, -0.4F).foot(0, 1.2F, 0, 2.6F, 28));

    public static final Move POLE_SPIN = new Move()
            .key(0, p -> p.grip(1, 5).chest(28, 0, 0).lean(20, 0, 0).hand(0, 5.6F, 4, -3.4F).blade(0, -10, 20, -80).foot(0, 2, 0, 2.4F, 30).foot(1, 1.8F, 0, -2.4F, 20).root(0, 1.4F, 0.6F))
            .key(1, p -> p.chest(48, -4, 0).lean(44, 0, 0).hand(0, 5, 0.6F, -4).blade(0, 6, 14, -88).root(0, 2.4F, 0.8F))
            .key(1.5F, p -> p.chest(-8, 7, 0).lean(-160, 3, 0).hand(0, 4.4F, 3.4F, -5).blade(0, -10, 2, -90).root(0, 1.4F, 0).foot(0, 2, 0.8F, 2.4F, 30))
            .key(2, p -> p.chest(-40, 14, 0).lean(-360, 4, 0).hand(0, 3.4F, 5.4F, -5).blade(0, -34, -8, -90).root(0, 2.2F, -1).foot(0, 2, 0, 2.4F, 30))
            .key(2.4F, p -> p.chest(-54, 14, 0).lean(-386, 3, 0).hand(0, 3, 6, -5).blade(0, -46, -10, -90))
            .key(3, p -> p.chest(-28, 6, 0).lean(-370, 0, 0).hand(0, 4.6F, 6.4F, -3.4F).blade(0, -34, 6, -70).root(0, 1, -0.5F)).heavy(1.3F);

    // ---- spears in one hand

    public static final Move SPEAR_THRUST = new Move()
            .key(0, p -> p.chest(22, 3, 0).lean(12, 0, 0).hand(0, 8, 5.4F, 0).blade(0, -26, 5, 0).hand(1, 4.6F, 4, -7.6F).foot(0, 1.2F, 0, 3.6F, 32).foot(1, 0.8F, 0, -2.6F, 0).root(0, 0.9F, 1.2F))
            .key(1, p -> p.chest(30, 0, 0).lean(16, 0, 0).hand(0, 9.4F, 5, 3.4F).blade(0, -34, 4, 0).hand(1, 3.4F, 3, -8.6F).root(0, 1.2F, 2.6F))
            .key(1.5F, p -> p.chest(-8, 12, 0).lean(-4, 5, 0).hand(0, 5, 6.2F, -7.8F).blade(0, 12, 17, 0).hand(1, 7.5F, 7, -1).root(0, 1.8F, -2.8F).foot(1, 0.8F, 0, -6.4F, 0))
            .key(2, p -> p.chest(-26, 15, 0).lean(-12, 6, 0).hand(0, 5.6F, 6, -8).blade(0, 37, 17, 0).hand(1, 8.6F, 7.4F, 3).root(0, 2.2F, -3.4F))
            .key(2.3F, p -> p.chest(-27, 15, 0))
            .key(3, p -> p.chest(14, 5, 0).lean(8, 0, 0).hand(0, 6.6F, 6, -2).blade(0, -20, 10, 0).hand(1, 6, 6, -5).root(0, 0.8F, -0.6F).foot(1, 0.8F, 0, -3, 0)).line();

    /** Over the shoulder, downwards. */
    public static final Move SPEAR_HIGH = new Move()
            .key(0, p -> p.chest(28, -4, 0).lean(14, 0, 0).hand(0, 7.4F, -2.6F, -1).blade(0, -32, -2, 0).hand(1, 4.6F, 2, -7.6F).foot(0, 1.2F, 0, 3.4F, 32).foot(1, 0.8F, 0, -2.4F, 0).root(0, 0.4F, 1))
            .key(1, p -> p.chest(34, -12, 4).lean(16, -4, 0).hand(0, 8.6F, -4, 2).blade(0, -36, -6, 0).hand(1, 3.4F, 0, -8.6F).root(0, -0.2F, 2.4F))
            .key(1.5F, p -> p.chest(-6, 14, 0).lean(-4, 5, 0).hand(0, 7.4F, -2.4F, -6.4F).blade(0, 8, -16, 0).hand(1, 7.5F, 7, -1).root(0, 1.4F, -2.4F).foot(1, 0.8F, 0, -6, 0))
            .key(2, p -> p.chest(-24, 24, -2).lean(-10, 7, 0).hand(0, 7.2F, 3.4F, -8.4F).blade(0, 34, -14, 0).hand(1, 8.6F, 7.4F, 3).root(0, 2.2F, -3))
            .key(2.3F, p -> p.chest(-25, 25, -2))
            .key(3, p -> p.chest(14, 6, 0).lean(8, 0, 0).hand(0, 6.6F, 5.4F, -2.4F).blade(0, -20, 8, 0).hand(1, 6, 6, -5).root(0, 0.8F, -0.6F).foot(1, 0.8F, 0, -3, 0)).line();

    public static final Move SPEAR_SWEEP = new Move()
            .key(0, p -> p.chest(28, 3, 0).lean(12, 0, 0).hand(0, 9, 4.4F, -1.4F).blade(0, 20, 12, -80).hand(1, 6, 6, -5).foot(0, 1.4F, 0, 3.2F, 30).foot(1, 1, 0, -2.6F, 5).root(0, 0.9F, 0.8F))
            .key(1, p -> p.chest(46, 1, 3).lean(20, 0, 0).hand(0, 10, 3.6F, 0.6F).blade(0, 46, 14, -86).hand(1, 3.6F, 5, -7.4F).root(0, 1.2F, 1.4F))
            .key(1.5F, p -> p.chest(0, 9, 0).lean(0, 3, 0).hand(0, 3.6F, 3.6F, -8.8F).blade(0, 6, 1, -90).hand(1, 7.5F, 7, -1).root(0, 1.4F, -1.4F))
            .key(2, p -> p.chest(-42, 12, -4).lean(-16, 3, 0).hand(0, -3, 6, -6.4F).blade(0, -64, -8, -92).hand(1, 9, 7, 3).root(0, 1.7F, -2))
            .key(2.35F, p -> p.chest(-47, 12, -5).hand(0, -3.8F, 6.2F, -5.6F).blade(0, -80, -10, -92))
            .key(3, p -> p.chest(-10, 5, 0).lean(0, 0, 0).hand(0, 4, 6.4F, -5).blade(0, -24, 8, -40).hand(1, 7, 7, -3).root(0, 0.8F, -0.5F));

    public static final Move SPEAR_LUNGE = new Move()
            .key(0, p -> p.chest(26, 0, 0).lean(16, 0, 0).hand(0, 8.2F, 5, 0.6F).blade(0, -30, 4, 0).hand(1, 4, 3, -8).foot(0, 1, 0, 3.4F, 44).foot(1, 0.6F, 0, -1.6F, 0).root(0, 1.6F, 1.8F))
            .key(1, p -> p.chest(32, -4, 0).lean(20, 0, 0).hand(0, 9.4F, 4.4F, 3.4F).blade(0, -38, 2, 0).hand(1, 2.4F, 2, -9).root(0, 2.6F, 3.4F))
            .key(1.5F, p -> p.chest(0, 16, 0).lean(0, 10, 0).hand(0, 4.8F, 5.6F, -8).blade(0, 0, 18, 0).hand(1, 8.6F, 5, 2).root(0, 3.4F, -4).foot(1, 0.6F, 0, -9, 0))
            .key(2, p -> p.chest(-14, 21, 0).lean(-8, 12, 0).hand(0, 5.2F, 5.2F, -8.4F).blade(0, 22, 20, 0).hand(1, 9.6F, 5, 4).root(0, 4, -5))
            .key(2.35F, p -> p.chest(-15, 21, 0))
            .key(3, p -> p.chest(16, 6, 0).lean(10, 0, 0).hand(0, 6.6F, 6, -2).blade(0, -24, 10, 0).hand(1, 6, 6, -5).root(0, 1, -0.8F).foot(1, 0.8F, 0, -3, 0)).line().heavy(1.2F);

    /** Everything above, for the gallery. */
    public static final java.util.Map<String, Move> ALL = new java.util.LinkedHashMap<>();

    static {
        for (var field : Move.class.getFields())
            if (field.getType() == Move.class) try {
                ALL.put(field.getName().toLowerCase(java.util.Locale.ROOT), (Move) field.get(null));
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
    }
}
