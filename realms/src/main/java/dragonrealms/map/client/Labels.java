package dragonrealms.map.client;

import java.util.ArrayList;
import java.util.List;

/** Finds room for names on a map, so that none lies on another one or on a drawing. Who comes first chooses first. */
public final class Labels {
    private final float x0, x1, y0, y1;
    private final List<float[]> taken = new ArrayList<>();

    /** @param x0 where the paper begins and ends */
    public Labels(float x0, float y0, float x1, float y1) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
    }

    /** Something is drawn there. */
    public void block(float x, float y, float w, float h) {
        this.taken.add(new float[]{x, y, w, h});
    }

    /**
     * @param x    the middle of what is named, @param size how large its drawing is, @param w how wide the name is
     * @param must it is written in any case
     * @return its left upper corner, or null: there is no room
     */
    public float @org.jspecify.annotations.Nullable [] place(float x, float y, float size, float w, boolean must) {
        float n = size, least = Float.MAX_VALUE;
        float[] best = null;
        for (float[] at : new float[][]{{x - w / 2, y + n / 2}, {x - w / 2, y - n / 2 - 7}, {x + n / 2 + 1, y - 3}, {x - n / 2 - w - 1, y - 3}, {x - 4, y + n / 2}, {x - w + 4, y + n / 2}, {x - w / 2, y + n / 2 + 7}, {x - w / 2, y - n / 2 - 14}}) {
            at[0] = Math.clamp(at[0], this.x0, Math.max(this.x0, this.x1 - w));
            at[1] = Math.clamp(at[1], this.y0, Math.max(this.y0, this.y1 - 7));
            float over = 0;
            for (float[] t : this.taken) {
                float a = Math.min(at[0] + w, t[0] + t[2]) - Math.max(at[0], t[0]), b = Math.min(at[1] + 7, t[1] + t[3]) - Math.max(at[1], t[1]);
                if (a > 0 && b > 0) over += a * b;
            }
            if (over < least) {
                least = over;
                best = at;
            }
            if (over == 0) break;
        }
        if (best == null || least > w * 0.6F && !must) return null;
        this.taken.add(new float[]{best[0] - 1, best[1], w + 2, 7});
        return best;
    }
}
