package dragongrimoires.client;

import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The things made of water: blades, the wave, the whirlpool and its serpent. */
final class WaterFx {
    private static final int DEEP = 0x0C3CA8, BLUE = 0x1E7CF0, LIGHT = 0x5CD0FF, FOAM = 0xF0FFFF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private WaterFx() {
    }

    // ---- blade

    static void blade(Painter p, Vec3 at, Vec3 direction, float size, float age, float roll) {
        Vec3 x = Painter.side(direction), y = direction.cross(x), side = x.scale(Mth.cos(roll)).add(y.scale(Mth.sin(roll)));
        Vec3 normal = direction.cross(side);
        float grow = Fx.easeOut(age / 4), radius = size * 1.45F * grow;
        for (int echo = 2; echo >= 0; echo--) {
            int steps = 18;
            // edge, upper face, back, lower face and the edge again: thick enough to be seen from any side
            Vec3[][] points = new Vec3[5][steps + 1];
            int[][] colors = new int[5][steps + 1];
            float alpha = echo == 0 ? 1 : 0.42F / echo;
            Vec3 centre = at.subtract(direction.scale(radius * 0.7 + echo * 0.6));
            for (int j = 0; j <= steps; j++) {
                double a = (j - steps / 2.0) / (steps / 2.0) * 1.4;
                double thick = Math.max(0, Math.cos(a * 1.12)) * size;
                Vec3 edge = centre.add(direction.scale(Math.cos(a) * radius)).add(side.scale(Math.sin(a) * radius * 1.05));
                points[0][j] = points[4][j] = edge;
                points[1][j] = edge.subtract(direction.scale(0.42 * thick)).add(normal.scale(0.24 * thick));
                points[2][j] = edge.subtract(direction.scale(0.75 * thick));
                points[3][j] = edge.subtract(direction.scale(0.42 * thick)).subtract(normal.scale(0.24 * thick));
                for (int i = 0; i < 5; i++) colors[i][j] = Painter.argb(i % 4 == 0 ? FOAM : i == 2 ? BLUE : LIGHT, alpha * (i == 2 ? 0.45F : 0.95F));
            }
            p.sheet(points, colors, age * 0.15F);
            if (echo == 0) for (int j = 0; j < steps; j++) p.beam(points[0][j], points[0][j + 1], 0.07F, 0.07F, 0xC8FFFF, 0.9F, 0.9F);
        }
        p.sprite(Tex.GLOW, at, 1.3F * size, 0, 0x2C8CFF, 0.5F);
    }

    // ---- wave

    /** cross section from the back of the wave to the tip of its curl: forward, up */
    private static final double[][] PROFILE = {{-3.4, -0.1}, {-2.5, 0.45}, {-1.6, 1.15}, {-0.8, 1.95}, {0, 2.65}, {0.75, 3.0}, {1.4, 2.95}, {1.85, 2.6}, {2.0, 2.15}, {1.85, 1.85}};
    private static final double[][] INNER = {{1.85, 1.85}, {1.3, 2.15}, {0.85, 1.9}, {0.6, 1.3}, {0.65, 0.6}, {1.0, -0.1}};

    static void wave(Painter p, Vec3 at, Vec3 forward, float age, int life) {
        float grow = Fx.easeOut(age / 7) * Math.clamp((life - age) / 7, 0F, 1F);
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        surface(p, at, forward, side, PROFILE, grow, age, false);
        surface(p, at, forward, side, INNER, grow, age, true);
    }

    private static void surface(Painter p, Vec3 at, Vec3 forward, Vec3 side, double[][] profile, float grow, float age, boolean inner) {
        int columns = 20;
        Vec3[][] points = new Vec3[profile.length][columns + 1];
        int[][] colors = new int[profile.length][columns + 1];
        for (int j = 0; j <= columns; j++) {
            double s = (j - columns / 2.0) / (columns / 2.0), h = height(s, age) * grow;
            for (int i = 0; i < profile.length; i++) {
                double up = profile[i][1] * h, out = profile[i][0] * (0.45 + 0.55 * h) - s * s * 1.3;
                points[i][j] = at.add(forward.scale(out)).add(side.scale(s * 5)).add(0, up, 0);
                float k = (float) Math.clamp(profile[i][1] / 3, 0, 1);
                int color = inner ? Painter.mix(DEEP, BLUE, k) : Painter.mix(Painter.mix(DEEP, BLUE, k * 2), LIGHT, k * 1.4F - 0.5F);
                boolean lip = !inner && i >= profile.length - 3 || inner && i == 0;
                colors[i][j] = Painter.argb(lip ? Painter.mix(color, FOAM, 0.85F) : color, grow * (inner ? 0.95F : i == 0 ? 0 : 0.86F));
            }
        }
        p.sheet(points, colors, age * 0.09F);
    }

    private static double height(double s, float age) {
        return Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(s), 3))) * (0.93 + 0.07 * Math.sin(s * 9 + age * 0.5));
    }

    static void tickWave(SpellEntity spell, Vec3 at, Vec3 motion) {
        if (spell.tickCount > spell.life() - 4) return;
        Vec3 forward = motion.normalize(), side = new Vec3(-forward.z, 0, forward.x);
        float grow = Fx.easeOut(spell.tickCount / 7F);
        for (int i = 0; i < 16; i++) {
            double s = Fx.RANDOM.nextFloat() * 2 - 1, h = height(s, spell.tickCount) * grow;
            Vec3 lip = at.add(side.scale(s * 5)).add(forward.scale(1.7 * h - s * s * 1.3)).add(0, 2.5 * h, 0);
            Fx.foam(lip, motion.scale(0.85).add(Fx.randomDirection().scale(0.05)), 9 + Fx.RANDOM.nextInt(6), 0.22F, 0.55F, 0.7F);
            if (i % 2 == 0) Fx.drop(lip, motion.scale(1.05).add(Fx.randomDirection().scale(0.09)).add(0, 0.1, 0), 18, 0.06F + Fx.RANDOM.nextFloat() * 0.07F);
            // foam where it meets the ground
            Fx.foam(at.add(side.scale(s * 5)).add(forward.scale(1.2 - s * s * 1.3)).add(0, 0.15, 0), motion.scale(0.6).add(0, 0.04, 0), 12, 0.35F, 0.8F, 0.55F);
        }
        Fx.shake(at, 0.7F, 20);
    }

    // ---- whirlpool

    static void maelstrom(Painter p, Vec3 at, float size, float age, int life) {
        float grow = Fx.easeOut(age / 16) * Math.clamp((life - age) / 16, 0F, 1F);
        Fx.drawSigil(p, Tex.SIGIL_WATER, dragongrimoires.School.WATER, at.add(0, 0.06, 0), UP, size * 1.12F * grow, age, 0.8F * grow);
        int rings = 9, columns = 32;
        Vec3[][] points = new Vec3[rings + 1][columns + 1];
        int[][] colors = new int[rings + 1][columns + 1];
        for (int i = 0; i <= rings; i++) {
            float t = i / (float) rings;        // 0 rim, 1 centre
            double r = size * (1 - t * 0.93) * grow;
            for (int j = 0; j <= columns; j++) {
                double a = j * Math.PI * 2 / columns + t * 3.2 - age * 0.16;
                double wave = Math.sin(a * 3 + age * 0.3 + t * 5) * 0.12 * (1 - t);
                points[i][j] = at.add(Math.cos(a) * r, 0.12 + (1.55 * Math.pow(1 - t, 1.6) * Math.min(1, t * 6 + 0.25) + wave) * grow, Math.sin(a) * r);
                boolean arm = j % 8 < 2;
                int color = Painter.mix(Painter.mix(LIGHT, BLUE, t * 2), DEEP, t * 1.5F - 0.5F);
                colors[i][j] = Painter.argb(arm ? Painter.mix(color, FOAM, 0.75F) : color, grow * (i == 0 ? 0 : 0.88F));
            }
        }
        p.sheet(points, colors, -age * 0.05F);
        float s = (age - SpellEntity.SERPENT_START) / (SpellEntity.SERPENT_FALL - SpellEntity.SERPENT_START);
        if (s > 0 && s < 1.6F) serpent(p, at, s, age);
    }

    static void tickMaelstrom(SpellEntity spell, Vec3 at) {
        if (spell.tickCount > spell.life() - 12) return;
        float size = spell.size() * Fx.easeOut(spell.tickCount / 16F);
        for (int i = 0; i < 9; i++) {
            double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * Math.sqrt(0.15 + 0.85 * Fx.RANDOM.nextFloat());
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), around = new Vec3(out.z, 0, -out.x);
            Vec3 from = at.add(out.scale(r)).add(0, 0.3 + r / spell.size() * 1.4, 0);
            Fx.foam(from, around.scale(0.35).subtract(out.scale(0.1)), 14, 0.2F, 0.6F, 0.5F);
            if (i % 3 == 0) Fx.drop(from, around.scale(0.22).add(0, 0.2 + Fx.RANDOM.nextFloat() * 0.12, 0), 20, 0.09F);
        }
        float s = (spell.tickCount - SpellEntity.SERPENT_START) / (float) (SpellEntity.SERPENT_FALL - SpellEntity.SERPENT_START);
        if (s < 0 || s > 1) return;
        Vec3 head = at.add(path(s));
        for (int i = 0; i < 6; i++) {
            Fx.drop(head.add(Fx.randomDirection().scale(0.8)), Fx.randomDirection().scale(0.08), 18, 0.12F);
            Vec3 body = at.add(path(Math.max(0, s - Fx.RANDOM.nextFloat() * 0.35F)));
            Fx.drop(body.add(Fx.randomDirection().scale(0.7)), Fx.randomDirection().scale(0.03), 16, 0.08F);
        }
        if (s < 0.08F) for (int i = 0; i < 20; i++) Fx.drop(at, Fx.randomDirection().scale(0.2).add(0, 0.45, 0), 26, 0.15F);
        Fx.shake(at, 0.6F, 40);
    }

    // ---- serpent

    /** Up in a spiral around the whirlpool and down again on its centre. */
    private static Vec3 path(double s) {
        double open = Math.sin(Math.PI * Math.clamp(s, 0, 1)), a = s * 6.6;
        double y = s < 0 ? -1.5 + s * 20 : s > 1 ? -1.5 - (s - 1) * 30 : -1.5 + 11.5 * Math.pow(Math.sin(Math.PI * Math.pow(s, 1.25)), 0.9);
        return new Vec3(Math.cos(a) * 3.6 * open, y, Math.sin(a) * 3.6 * open);
    }

    private static void serpent(Painter p, Vec3 at, float s, float age) {
        int length = 40, sides = 10;
        Vec3[] spine = new Vec3[length + 1];
        for (int i = 0; i <= length; i++) spine[i] = at.add(path(s - i * 0.0145));
        Vec3[][] points = new Vec3[length + 1][sides + 1];
        int[][] colors = new int[length + 1][sides + 1];
        Vec3 headX = null, headY = null, headZ = null;
        for (int i = 0; i <= length; i++) {
            Vec3 along = spine[Math.max(0, i - 1)].subtract(spine[Math.min(length, i + 1)]).normalize();
            Vec3 x = Math.abs(along.y) > 0.97 ? new Vec3(1, 0, 0) : along.cross(UP).normalize(), y = x.cross(along);
            float t = i / (float) length;
            // snout, cheeks, neck, and a body that gets thinner towards the tail
            double r = i == 0 ? 0.16 : i == 1 ? 0.4 : i == 2 ? 0.55 : i == 3 ? 0.82 : i == 4 ? 0.88 : i == 5 ? 0.66 : (0.62 + 0.22 * Math.sin(Math.min(1, t * 3) * Math.PI / 2)) * Math.pow(1 - t, 0.65) + 0.03;
            r *= 1 + 0.05 * Math.sin(age * 0.6 - i * 0.7);
            for (int j = 0; j <= sides; j++) {
                double a = j * Math.PI * 2 / sides;
                double flat = i < 5 ? 0.78 : 1;
                points[i][j] = spine[i].add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r * flat));
                float light = (float) (Math.sin(a) * 0.5 + 0.5);
                int color = Math.sin(a) < -0.55 ? 0xA8F4F0 : Painter.mix(BLUE, DEEP, light);     // pale belly
                colors[i][j] = Painter.argb(i % 4 == 3 && light > 0.4F ? Painter.mix(color, LIGHT, 0.6F) : color, 0.94F);
            }
            if (i == 4) {
                headX = x;
                headY = y;
                headZ = along;
            }
            if (i > 5 && i < length - 1) {      // fin along the back
                Vec3 next = spine[i + 1];
                double tall = (0.55 + 0.45 * Math.abs(Math.sin(i * 0.8))) * r * 1.5;
                Vec3 root = spine[i].add(y.scale(r * 0.8)), tip = root.add(y.scale(tall)).subtract(along.scale(tall * 0.7));
                p.sweep(Tex.WING, root, next.add(y.scale(r * 0.75)), next.add(y.scale(r * 0.75)), tip, 0.1F, 0.4F, Painter.argb(0x4CF0E0, 0.9F), Painter.argb(LIGHT, 0.8F));
            }
        }
        p.sheet(points, colors, age * 0.06F);
        if (headX == null) return;
        Vec3 skull = spine[4];
        for (int side = -1; side <= 1; side += 2) {
            // fins like ears, horns and burning eyes
            Vec3 root = skull.add(headX.scale(side * 0.7)), out = headX.scale(side).subtract(headZ.scale(0.75)).add(headY.scale(0.35)).normalize();
            for (int k = 0; k < 2; k++) {
                Vec3 tall = headY.scale(0.95 - k * 0.35), end = root.add(out.scale(2.3 - k * 0.7));
                p.sweep(Tex.WING, root.add(tall), end.add(tall), end.subtract(tall), root.subtract(tall), 0, 1, Painter.argb(k == 0 ? BLUE : 0x7CFFF0, 0.95F), Painter.argb(k == 0 ? 0x3CE0E0 : FOAM, 0.8F));
            }
            Vec3 horn = skull.add(headY.scale(0.5)).add(headX.scale(side * 0.4));
            p.crystal(horn, headY.scale(0.7).subtract(headZ).add(headX.scale(side * 0.3)).normalize(), 1.7F, 0.17F, 0, 0xD8FFF8, 0.95F);
            Vec3 eye = spine[3].add(headX.scale(side * 0.68)).add(headY.scale(0.38));
            p.sprite(Tex.GLOW, eye, 0.55F, 0, 0x4CFFE0, 0.9F);
            p.sprite(Tex.GLOW, eye, 0.22F, 0, 0xFFFFFF, 1);
            // whiskers
            Vec3 lip = spine[1].add(headX.scale(side * 0.35)), last = lip;
            for (int k = 1; k <= 6; k++) {
                Vec3 next = lip.add(headX.scale(side * (0.25 + k * 0.17))).subtract(headZ.scale(k * 0.42)).add(headY.scale(Math.sin(age * 0.35 - k * 0.8) * 0.12 * k));
                p.beam(last, next, 0.07F - k * 0.008F, 0.07F - (k + 1) * 0.008F, 0x8CFFF0, 0.95F, 0.95F);
                last = next;
            }
        }
        p.sprite(Tex.GLOW, skull, 2.4F, 0, 0x1C78F0, 0.3F);
    }
}
