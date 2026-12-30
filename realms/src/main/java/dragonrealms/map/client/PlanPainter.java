package dragonrealms.map.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Paints a place from above, as a bird would draw it: roofs with their ridges and shadows, walls with battlements, crowns of trees. Works on numbers only, in any thread. */
public final class PlanPainter {
    public static final int GREEN = 0, STREET = 1, WALL = 2, WATER = 3;

    /** A building; all counted from the middle of the place, in blocks. */
    public record House(int x, int z, int w, int d, String kind, int doorX, int doorZ) {
    }

    /** What the ground is, two blocks by two; the first one covers the blocks -radius and -radius + 1. */
    public interface Floor {
        int at(int i, int j);
    }

    /** nobody has any business there */
    public static final Set<String> CLOSED = Set.of("barracks", "guardhouse", "prison", "vault", "crypt", "wall", "tower", "palace", "keep", "watchtower");
    private static final Set<String> STONE = Set.of("tower", "keep", "watchtower", "wall", "mage_tower"), GARDEN = Set.of("orchard", "vineyard", "herb_garden"), WORK = Set.of("stables", "mill", "lumber", "mine", "granary", "caravan_yard", "sheepfold", "smelter", "charcoal", "pottery", "dyers", "smokehouse", "warehouse");

    private final int radius, side, grass;
    private final List<House> houses;
    private final Floor floor;
    /** by cell: how far the next house or street is, up to 6 */
    private final byte[] room;

    /** @param grass what grows around, as a colour */
    public PlanPainter(int radius, List<House> houses, Floor floor, int grass) {
        this.radius = radius;
        this.side = radius + 1;
        this.houses = houses.stream().sorted(Comparator.comparingInt(h -> h.z + h.d)).toList();
        this.floor = floor;
        this.grass = grass;
        this.room = new byte[this.side * this.side];
        for (int i = 0; i < this.side; i++) for (int j = 0; j < this.side; j++) this.room[i * this.side + j] = (byte) (floor.at(i, j) == GREEN ? 6 : 0);
        for (House h : houses) for (int x = h.x; x < h.x + h.w; x += 1) for (int z = h.z; z < h.z + h.d; z += 1) {
            int i = x + radius >> 1, j = z + radius >> 1;
            if (i >= 0 && j >= 0 && i < this.side && j < this.side) this.room[i * this.side + j] = 0;
        }
        for (int turn = 0; turn < 5; turn++) for (int i = 0; i < this.side; i++) for (int j = 0; j < this.side; j++) for (int k = 0; k < 4; k++) {
            int a = i + (k == 0 ? 1 : k == 1 ? -1 : 0), b = j + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (a >= 0 && b >= 0 && a < this.side && b < this.side) this.room[i * this.side + j] = (byte) Math.min(this.room[i * this.side + j], this.room[a * this.side + b] + 1);
        }
    }

    private int floor(int i, int j) {
        return i < 0 || j < 0 || i >= this.side || j >= this.side ? GREEN : this.floor.at(i, j);
    }

    /** as {@link WorldPainter#paint}, with the middle of the place at 0 */
    public int[] paint(int x0, int z0, int w, int h, double scale) {
        int n = w * h;
        int[] out = new int[n];
        double cell = 2 / scale;
        byte[] what = new byte[n];
        boolean[] water = new boolean[n], street = new boolean[n], wall = new boolean[n];
        float shake = (float) Math.min(cell * 0.4, 1.6);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int wx = x0 + x, wz = z0 + y, at = y * w + x;
            float sx = wx + (Ink.cloud(wx / 5F, wz / 5F, 11) - 0.5F) * 2 * shake, sz = wz + (Ink.cloud(wx / 5F, wz / 5F, 12) - 0.5F) * 2 * shake;
            double u = (sx * scale + this.radius) / 2 - 0.5, v = (sz * scale + this.radius) / 2 - 0.5;
            int i = (int) Math.floor(u), j = (int) Math.floor(v);
            float a = (float) (u - i), b = (float) (v - j);
            float[] much = new float[4];
            much[this.floor(i, j)] += (1 - a) * (1 - b);
            much[this.floor(i + 1, j)] += a * (1 - b);
            much[this.floor(i, j + 1)] += (1 - a) * b;
            much[this.floor(i + 1, j + 1)] += a * b;
            int best = GREEN;
            if (much[WALL] >= 0.42F) best = WALL;
            else if (much[WATER] > 0.5F) best = WATER;
            else if (much[STREET] >= 0.42F) best = STREET;
            what[at] = (byte) best;
            water[at] = best == WATER;
            street[at] = best == STREET;
            wall[at] = best == WALL;
        }
        int[] shore = distance(water, w, h), kerb = distance(street, w, h), stone = distance(wall, w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int at = y * w + x, wx = x0 + x, wz = z0 + y, paper = Ink.paper(wx, wz), color;
            float far = (float) (Math.hypot(wx, wz) * scale / this.radius), wash = 0.8F + (Ink.cloud(wx / 16F, wz / 16F, 31) - 0.5F) * 0.5F;
            switch (what[at]) {
                case WATER -> {
                    float d = shore[at] / 3F;
                    color = Ink.mix(paper, 0x6C9BAE, 0.6F * wash);
                    for (int k = 0; k < 2; k++) {
                        float off = Math.abs(d - 3.4F - k * 3.6F - (Ink.cloud(wx / 7F, wz / 7F, 41 + k) - 0.5F));
                        if (off < 0.7F) color = Ink.mix(color, 0x2E4E60, (0.36F - k * 0.14F) * (1 - off));
                    }
                    if (d < 1.2F) color = Ink.mix(color, 0x2E4E60, 0.6F);
                }
                case STREET -> {
                    color = Ink.mix(paper, 0xF6EACB, 0.72F);
                    // some of its stones
                    if (Ink.grain(Math.floorDiv(wx, 3), Math.floorDiv(wz, 2), 61) > 0.86F && Math.floorMod(wz, 2) == 0) color = Ink.mix(color, 0x9A7A4E, 0.26F);
                    if (kerb[at] <= 3) color = Ink.mix(color, 0x6E5030, 0.34F);
                }
                case WALL -> {
                    float d = stone[at] / 3F;
                    color = Ink.mix(0xB6A68A, 0x8E7E66, Ink.cloud(wx / 4F, wz / 4F, 71));
                    // battlements on both rims
                    if (d < 2.4F) color = Ink.mix(color, Math.floorMod(Math.floorDiv(wx, 2) + Math.floorDiv(wz, 2), 2) == 0 ? 0xE0D4BA : 0x6E5E48, 0.6F);
                    if (d <= 1) color = Ink.INK;
                }
                default -> {
                    color = Ink.mix(paper, this.grass, 0.42F * wash);
                    if (Ink.grain(wx, wz, 81) > 0.985F) color = Ink.mix(color, 0x5E6A34, 0.45F);
                    if (shore[at] / 3F < 3) color = Ink.mix(color, 0x8A6A3C, 0.25F);
                }
            }
            // walls throw their shadow to the southeast
            if (!wall[at]) for (int k = 1; k <= 3; k++) if (x >= k && y >= k && wall[at - k * w - k]) {
                color = Ink.mix(color, 0x3A2A18, 0.3F);
                break;
            }
            float much = Ink.clamp((1.0F + (Ink.cloud(wx / 14F, wz / 14F, 21) - 0.5F) * 0.12F - far) / 0.09F);
            if (much < 1) color = Ink.mix(Ink.mix(paper, 0xB89A66, 0.10F), color, much);
            out[at] = 0xFF000000 | color;
        }
        this.trees(out, w, h, x0, z0, scale);
        for (House house : this.houses) this.shadow(out, w, h, x0, z0, scale, house);
        for (House house : this.houses) this.roof(out, w, h, x0, z0, scale, house);
        return out;
    }

    static int[] distance(boolean[] of, int w, int h) {
        return WorldPainter.distance(of, w, h);
    }

    // ---- trees

    private void trees(int[] out, int w, int h, int x0, int z0, double scale) {
        double gap = 6;
        int most = (int) (this.radius / gap) + 1;
        List<double[]> all = new ArrayList<>();
        for (int i = -most; i <= most; i++) for (int j = -most; j <= most; j++) {
            int dice = Ink.hash(i, j, 300);
            double x = (i + 0.5 + ((dice & 255) / 255.0 - 0.5) * 0.9) * gap, z = (j + 0.5 + ((dice >> 8 & 255) / 255.0 - 0.5) * 0.9) * gap;
            if (Math.hypot(x, z) > this.radius * 0.95) continue;
            int a = (int) Math.floor((x + this.radius) / 2), b = (int) Math.floor((z + this.radius) / 2);
            if (a < 0 || b < 0 || a >= this.side || b >= this.side || this.room[a * this.side + b] < 2) continue;
            // in groves
            if (Ink.cloud((float) x / 26, (float) z / 26, 301) * 100 + (dice >>> 16) % 40 < 74) continue;
            all.add(new double[]{x, z, 1.9 + (dice >>> 20) % 100 / 80.0, dice >>> 24});
        }
        for (double[] t : all) this.crown(out, w, h, t[0] / scale - x0 + 1.5, t[1] / scale - z0 + 1.5, t[2] / scale, 0, true);
        for (double[] t : all) this.crown(out, w, h, t[0] / scale - x0, t[1] / scale - z0, t[2] / scale, (int) t[3], false);
    }

    private void crown(int[] out, int w, int h, double cx, double cy, double r, int dice, boolean shadow) {
        int color = Ink.mix(Ink.mix(this.grass, 0x5E7C38, 0.6F), dice % 2 == 0 ? 0x4E6C30 : 0x86A050, 0.35F);
        for (int y = (int) (cy - r - 2); y <= cy + r + 2; y++) for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) {
            if (x < 0 || y < 0 || x >= w || y >= h) continue;
            double dx = x - cx, dy = y - cy, rim = r * (1 + 0.13 * Math.sin(Math.atan2(dy, dx) * 6 + dice)), d = Math.hypot(dx, dy) - rim;
            int at = y * w + x;
            if (d > 0.5) continue;
            if (shadow) {
                out[at] = Ink.over(out[at], 0x3A2A18, 70);
                continue;
            }
            int c = dx + dy < -r * 0.35 ? Ink.mix(color, 0xFFF6D0, 0.3F) : dx + dy > r * 0.7 ? Ink.mix(color, 0x2A2A18, 0.24F) : color;
            out[at] = Ink.over(out[at], d > -0.8 ? Ink.mix(color, Ink.INK, 0.72F) : c, d > -0.8 ? 225 : 240);
        }
    }

    // ---- houses

    private static int base(House h) {
        int dice = Ink.hash(h.x, h.z, 401) >>> 8;
        return switch (h.kind) {
            case "house", "hut" -> new int[]{0xB4623E, 0xA8583A, 0xBE7046, 0x9E6240, 0xA87450}[dice % 5];
            case "temple", "cloister" -> 0x6E7F92;
            case "tavern" -> 0xD08A34;
            case "palace", "court", "town_hall", "university", "envoys" -> 0x5C7C96;
            case "ruin", "works" -> 0x9A9080;
            default -> STONE.contains(h.kind) ? 0xA49682 : WORK.contains(h.kind) ? 0xB79A5C : CLOSED.contains(h.kind) ? 0x8E4238 : new int[]{0x4F8A86, 0x5A8E7A, 0x4C7E8E}[dice % 3];
        };
    }

    private void shadow(int[] out, int w, int h, int x0, int z0, double scale, House house) {
        int ax = (int) Math.round(house.x / scale) - x0, ay = (int) Math.round(house.z / scale) - z0, bx = (int) Math.round((house.x + house.w) / scale) - x0, by = (int) Math.round((house.z + house.d) / scale) - z0;
        int k = (int) Math.clamp(Math.min(bx - ax, by - ay) * 0.2, 2, 6);
        if (GARDEN.contains(house.kind)) return;
        for (int y = Math.max(0, ay + k); y < Math.min(h, by + k); y++) for (int x = Math.max(0, ax + k); x < Math.min(w, bx + k); x++) {
            if (x < bx && y < by) continue;
            out[y * w + x] = Ink.over(out[y * w + x], 0x3A2A18, 96);
        }
    }

    private void roof(int[] out, int w, int h, int x0, int z0, double scale, House house) {
        int ax = (int) Math.round(house.x / scale) - x0, ay = (int) Math.round(house.z / scale) - z0, bx = (int) Math.round((house.x + house.w) / scale) - x0, by = (int) Math.round((house.z + house.d) / scale) - z0;
        if (bx < 0 || by < 0 || ax >= w || ay >= h) return;
        int wide = bx - ax, deep = by - ay, color = base(house);
        boolean across = wide >= deep, garden = GARDEN.contains(house.kind), round = STONE.contains(house.kind), hip = Math.min(wide, deep) > 14 && !garden;
        int tile = scale < 0.35 ? 4 : 3;
        for (int y = Math.max(0, ay); y < Math.min(h, by); y++) for (int x = Math.max(0, ax); x < Math.min(w, bx); x++) {
            int i = x - ax, j = y - ay, at = y * w + x, left = i, up = j, right = wide - 1 - i, down = deep - 1 - j, rim = Math.min(Math.min(left, right), Math.min(up, down));
            int c;
            if (garden) {
                // rows of green
                int row = across ? j : i, along = across ? i : j;
                c = Ink.mix(0xC2A872, house.kind.equals("vineyard") ? 0x7A5A86 : 0x6E9446, row % 4 < 2 && along % 4 != 3 ? 0.9F : 0.1F);
                if (rim == 0) c = Ink.mix(0x7A5A34, Ink.INK, 0.3F);
            } else if (round) {
                // towers: a crown of stone around a floor, or a pointed roof
                double cx = (wide - 1) / 2.0, cy = (deep - 1) / 2.0, r = Math.min(wide, deep) / 2.0, d = Math.hypot(i - cx, j - cy) * 1.0;
                boolean mage = house.kind.equals("mage_tower");
                if (mage && d > r) continue;
                if (mage) {
                    c = Ink.mix(0x6A4E92, i - cx + (j - cy) < 0 ? 0xF0E0FF : 0x1E1430, 0.22F);
                    if (d > r - 1.2) c = Ink.INK;
                    else if (Math.floorMod((int) (Math.atan2(j - cy, i - cx) * 2.55), 2) == 0) c = Ink.mix(c, Ink.INK, 0.14F);
                } else {
                    c = rim < 1 ? Ink.INK : rim < 3 && wide > 7 ? (i + j) / 2 % 2 == 0 ? 0xD8CCB2 : 0x7E705A : Ink.mix(color, 0x5E5040, 0.25F + 0.2F * Ink.grain(x + x0, y + z0, 402));
                }
            } else {
                // which slope: up, down, left or right of the ridge; big ones have four
                int side;
                if (hip) side = rim == up && up <= down && up <= left && up <= right ? 0 : rim == left && left <= right ? 1 : rim == right ? 2 : 3;
                else side = across ? j * 2 < deep ? 0 : 3 : i * 2 < wide ? 1 : 2;
                float light = side == 0 ? 0.2F : side == 1 ? 0.1F : side == 2 ? -0.16F : -0.3F;
                c = light > 0 ? Ink.mix(color, 0xFFF2D4, light) : Ink.mix(color, 0x2A180E, -light);
                int into = side == 0 ? up : side == 1 ? left : side == 2 ? right : down, along = side == 0 || side == 3 ? i : j;
                // tiles in rows that are shifted
                if (into % tile == tile - 1) c = Ink.mix(c, Ink.INK, 0.17F);
                else if ((along + into / tile * 2) % (tile + 1) == 0) c = Ink.mix(c, Ink.INK, 0.08F);
                c = Ink.mix(c, Ink.grain(x + x0, y + z0, 403) > 0.5F ? 0xFFF2D4 : Ink.INK, 0.05F);
                boolean ridge = hip ? Math.abs(across ? up - down : left - right) <= 1 && rim >= Math.min(wide, deep) / 2 - 1 || Math.abs(Math.min(left, right) - Math.min(up, down)) == 0 && rim > 0 : Math.abs(across ? up - down : left - right) <= 1;
                if (ridge) c = Ink.mix(c, 0xFFF2D4, 0.32F);
                if (house.kind.equals("ruin") && Ink.cloud((x + x0) / 4F, (y + z0) / 4F, 404) > 0.62F) continue;
            }
            if (rim == 0 && !house.kind.equals("mage_tower")) c = Ink.mix(c, Ink.INK, 0.86F);
            out[at] = 0xFF000000 | c;
        }
        // a chimney on houses that are large enough to see it
        if ((house.kind.equals("house") || house.kind.equals("tavern")) && Math.min(wide, deep) >= 12) {
            int dice = Ink.hash(house.x, house.z, 405) >>> 8, px = ax + wide / 4 + dice % 2 * wide / 2, py = ay + deep / 4 + dice / 2 % 2 * deep / 2;
            for (int y = py - 2; y <= py + 1; y++) for (int x = px - 2; x <= px + 1; x++) if (x >= 0 && y >= 0 && x < w && y < h) out[y * w + x] = 0xFF000000 | (y == py - 2 || x == px - 2 || y == py + 1 || x == px + 1 ? Ink.INK : 0x57483A);
        }
    }
}
