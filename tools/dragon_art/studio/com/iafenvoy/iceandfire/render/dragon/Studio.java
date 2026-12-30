package com.iafenvoy.iceandfire.render.dragon;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Plays scenes with a dragon without the game and writes the pose of chosen ticks, for studio.py to draw.
 * usage: Studio poses.txt out.txt scene size stage tick[,tick...] [key=value...]
 */
public final class Studio {
    public static void main(String[] args) throws Exception {
        Map<String, Map<String, float[]>> poses = new HashMap<>();
        Map<String, float[]> current = null;
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            String[] w = line.split("\t");
            if (w.length == 1) poses.put(w[0], current = new HashMap<>());
            else {
                float[] v = new float[6];
                for (int i = 0; i < 6; i++) v[i] = Float.parseFloat(w[i + 1]);
                current.put(w[0], v);
            }
        }
        Rig rig = new Rig(poses::get);
        Posture posture = new Posture(rig);
        if (CHECK) speed(rig, posture);
        StringBuilder out = new StringBuilder();
        for (String job : Files.readAllLines(Path.of(args[1]))) play(rig, posture, job.split(" "), out);
        Files.writeString(Path.of(args[2]), out);
    }

    private static void play(Rig rig, Posture posture, String[] a, StringBuilder out) {
        String scene = a[0];
        DragonMotion.Body b = new DragonMotion.Body();
        b.size = Float.parseFloat(a[1]);
        b.stage = b.size < 1 ? 1 : b.size < 2.3F ? 2 : b.size < 4.2F ? 3 : b.size < 6.7F ? 4 : 5;
        b.id = 4;
        b.onGround = true;
        String[] ticks = a[2].split(",");
        float value = a.length > 3 ? Float.parseFloat(a[3]) : 0;
        boolean stairs = scene.equals("stairs"), hill = scene.equals("slope") || scene.equals("dieslope");
        DragonMotion.Floor floor = (x, y, z, reach) -> {
            double h = hill ? Math.floor(z) * 0.4 : scene.equals("dieedge") ? (z < 4 ? 20 : 0) : stairs ? (z > 8 ? 1 : 0) : 0;
            return y - h > reach || h - y > reach ? Double.NaN : h;
        };
        int[] flaps = {0};
        DragonMotion m = new DragonMotion(b, floor, new DragonMotion.Sounds() {
            public void flap(float strength) {
                flaps[0]++;
            }

            public void step(double x, double y, double z, float weight) {
            }

            public void blast() {
            }

            public void crash(float force) {
                if (CHECK) System.out.printf(Locale.ROOT, "crash %.2f ", force);
            }

            public void thud(float force) {
            }

            public void scuff(float speed) {
            }

            public void splash(float force) {
            }

            public void rest() {
            }

            public void expire(float left) {
            }
        });
        int last = 0;
        for (String t : ticks) last = Math.max(last, (int) Float.parseFloat(t));
        for (int i = 0; i < 40; i++) m.tick();
        Check check = CHECK ? new Check(rig) : null;
        for (int t = 0; t <= last; t++) {
            step(scene, value, b, m, t, floor);
            m.tick();
            if (check != null) for (int i = 0; i < 4; i++) {
                posture.make(m, i / 4F);
                check.look(posture, m, t + i / 4F);
            }
            for (String w : ticks) {
                float at = Float.parseFloat(w);
                if ((int) at == t) write(posture, m, scene + "@" + w, at - t, out);
            }
        }
        if (check != null) System.out.println(String.format(Locale.ROOT, "%-14s %4.1f  ", scene, b.size) + check.verdict());
    }

    /** What one dragon costs: a pose per frame, and a tick. */
    private static void speed(Rig rig, Posture posture) {
        DragonMotion.Body b = new DragonMotion.Body();
        b.size = 3;
        b.onGround = true;
        DragonMotion m = new DragonMotion(b, (x, y, z, reach) -> 0, new DragonMotion.Sounds() {
            public void flap(float strength) {
            }

            public void step(double x, double y, double z, float weight) {
            }

            public void blast() {
            }

            public void crash(float force) {
                if (CHECK) System.out.printf(Locale.ROOT, "crash %.2f ", force);
            }

            public void thud(float force) {
            }

            public void scuff(float speed) {
            }

            public void splash(float force) {
            }

            public void rest() {
            }

            public void expire(float left) {
            }
        });
        for (int round = 0; round < 3; round++) {
            long poses = 0, ticks = 0;
            for (int i = 0; i < 4000; i++) {
                b.z += 0.2;
                long t = System.nanoTime();
                m.tick();
                long u = System.nanoTime();
                for (int k = 0; k < 5; k++) posture.make(m, k / 5F);
                ticks += u - t;
                poses += System.nanoTime() - u;
            }
            if (round == 2) System.out.printf(Locale.ROOT, "a pose takes %.1f microseconds, a tick %.1f%n", poses / 20000F / 1000, ticks / 4000F / 1000);
        }
    }

    private static final boolean CHECK = Boolean.getBoolean("check");

    /** Looks for what must not happen: feet that slide while they stand, and joints that snap. */
    private static final class Check {
        private final Rig.Solver solver;
        private final float[] was = new float[Rig.CORE * 3];
        private final double[][] foot = new double[4][];
        private float slide, slideAt, snap, snapAt, shift, shiftAt;
        private int snapper;
        private float y = Float.NaN;

        private Check(Rig rig) {
            this.solver = rig.new Solver();
        }

        private void look(Posture q, DragonMotion m, float t) {
            this.solver.body(q.r, q.y, q.z, q.x);
            float p = t - (int) t;
            double turn = Math.toRadians(180 - m.heading(p)), sin = Math.sin(turn), cos = Math.cos(turn);
            float[] e = new float[3];
            for (int i = 0; i < 4; i++) {
                DragonMotion.Foot f = m.feet[i];
                this.solver.effector(q.r, i, e);
                double x = -e[0] * m.unit, z = e[2] * m.unit;
                double[] at = {Ease.lerp(p, m.ox, m.x) + x * cos + z * sin, Ease.lerp(p, m.oz, m.z) - x * sin + z * cos};
                boolean stands = f.stands() && f.ox == f.x && f.oz == f.z && m.contact.x > 0.98F && m.act == DragonMotion.Act.NONE && m.idle == DragonMotion.Idle.NONE && m.sit.x < 0.02F && m.sleep.x < 0.02F;
                if (stands && this.foot[i] != null) {
                    float d = (float) (Math.hypot(at[0] - this.foot[i][0], at[1] - this.foot[i][1]) / m.unit);
                    if (d > this.slide) {
                        this.slide = d;
                        this.slideAt = t;
                    }
                }
                this.foot[i] = stands ? at : null;
            }
            float[] a = new float[9], b = new float[9];
            if (t > 0) for (int i = 0; i < Rig.CORE; i++) {
                Rig.euler(a, this.was[i * 3], this.was[i * 3 + 1], this.was[i * 3 + 2]);
                Rig.euler(b, q.r[i * 3], q.r[i * 3 + 1], q.r[i * 3 + 2]);
                double trace = 0;
                for (int k = 0; k < 9; k++) trace += a[k] * b[k];
                float angle = (float) Math.toDegrees(Math.acos(Math.clamp((trace - 1) / 2, -1, 1)));
                if (angle > this.snap) {
                    this.snap = angle;
                    this.snapAt = t;
                    this.snapper = i;
                }
            }
            if (t > 0 && Math.abs(q.y - this.y) > this.shift) {
                this.shift = Math.abs(q.y - this.y);
                this.shiftAt = t;
            }
            this.y = q.y;
            System.arraycopy(q.r, 0, this.was, 0, this.was.length);
        }

        private String verdict() {
            return String.format(Locale.ROOT, "slides %.2f at %.2f   turns %.1f degrees in a quarter of a tick: %s at %.2f   drops %.2f at %.2f", this.slide, this.slideAt, this.snap, Rig.names()[this.snapper], this.snapAt, this.shift, this.shiftAt);
        }
    }

    private static final double[] way = new double[3];

    private static void step(String scene, float v, DragonMotion.Body b, DragonMotion m, int t, DragonMotion.Floor floor) {
        double r = Math.toRadians(b.yaw);
        double fx = -Math.sin(r), fz = Math.cos(r);
        DragonMotion.Act act = null;
        for (DragonMotion.Act x : DragonMotion.Act.values()) if (x.name().toLowerCase(Locale.ROOT).equals(scene.replace("fly_", ""))) act = x;
        for (DragonMotion.Idle x : DragonMotion.Idle.values()) if (("idle_" + x.name().toLowerCase(Locale.ROOT)).equals(scene) && t == 0) m.play(x, 1);
        if (scene.startsWith("fly_")) {
            b.flying = true;
            b.onGround = false;
            b.y = 30;
            b.z += 0.3 * Math.sqrt(b.size);
        }
        if (act != null) {
            b.act = act;
            b.actTick = t + 1;
            m.variant = (int) v;
            int[] length = {0, 35, 65, 40, 30, 50, 40, 60, 20, 20, 50, 35, 46, 40, 48, 60, 60};
            if (t + 1 >= length[act.ordinal()]) {
                b.act = DragonMotion.Act.NONE;
                b.actTick = 0;
            }
            return;
        }
        switch (scene) {
            case "walk", "run", "slope", "stairs" -> {
                b.x += fx * v;
                b.z += fz * v;
                double h = floor.under(b.x, b.y, b.z, 5);
                b.y = h;
            }
            case "turnwalk" -> {
                b.yaw += 3;
                b.x += fx * v;
                b.z += fz * v;
            }
            case "spin" -> b.yaw += v;
            case "stop" -> {
                if (t < 40) b.z += v;
            }
            case "fly", "climb", "bank", "divedown", "glide", "hover" -> {
                b.onGround = false;
                b.flying = !scene.equals("hover");
                b.hovering = scene.equals("hover");
                if (t == 0) b.y = 80;
                double s = scene.equals("hover") ? 0 : v;
                if (scene.equals("bank")) b.yaw += 4;
                b.x += fx * s;
                b.z += fz * s;
                b.y += scene.equals("climb") ? 0.25 : scene.equals("divedown") ? -0.7 : scene.equals("glide") ? -0.08 : 0;
                b.pitch = scene.equals("climb") ? -20 : scene.equals("divedown") ? 35 : scene.equals("glide") ? 5 : 0;
            }
            case "takeoff" -> {
                b.hovering = true;
                b.onGround = false;
                b.y += Math.min(t * 0.012, 0.25);
                if (t > 40) {
                    b.flying = true;
                    b.hovering = false;
                    b.z += 0.4;
                }
            }
            case "land" -> {
                if (t == 0) b.y = v;
                if (b.y > 0) {
                    b.y = Math.max(0, b.y - 0.2);
                    b.flying = b.y > 2;
                    b.onGround = b.y <= 0;
                    b.z += 0.15;
                } else b.onGround = true;
            }
            case "sit" -> b.sitting = true;
            case "sleep" -> b.sleeping = true;
            case "wake" -> b.sleeping = t < 80;
            case "die" -> b.dead = t >= 0;
            case "dieedge" -> {
                // lies at an edge and slides over it at 100
                b.dead = true;
                if (t == 0) {
                    b.y = 20;
                    way[1] = 0;
                }
                if (t > 100) b.z = Math.min(b.z + 0.5, 12);
                if (b.z > 4) b.y = Math.max(0, b.y + (way[1] = Math.max(way[1] - 0.045, -1.2)));
                b.onGround = b.z <= 4 || b.y <= 0;
            }
            case "dieslope" -> {
                b.dead = true;
                if (t == 0) b.y = floor.under(b.x, b.y, b.z, 3);
            }
            case "diesleep", "diesit" -> {
                b.sleeping = scene.equals("diesleep") && t < 60;
                b.sitting = scene.equals("diesit") && t < 60;
                b.dead = t >= 60;
            }
            case "shot" -> {
                // flies along and is killed at 40; then the same laws as in DragonBaseEntity.fallDead
                b.dead = t >= 40;
                b.flying = !b.dead;
                if (t == 0) {
                    b.y = v;
                    way[0] = 0;
                    way[1] = 0;
                    way[2] = 0.5;
                }
                float old = Math.clamp((b.size - 0.3F) / 6, 0, 1);
                if (b.dead && b.y > 0) {
                    way[1] = Math.max(way[1] - 0.045, -(0.8 + 0.6 * old));
                    double turn = Math.toRadians(6.5 - 4 * old), nx = way[0] * Math.cos(turn) - way[2] * Math.sin(turn);
                    way[2] = way[0] * Math.sin(turn) + way[2] * Math.cos(turn);
                    way[0] = nx;
                    b.yaw += (float) Math.toDegrees(turn);
                } else if (b.dead) {
                    way[0] *= 0.80 + 0.07 * old;
                    way[2] *= 0.80 + 0.07 * old;
                    way[1] = 0;
                }
                b.x += way[0];
                b.y = Math.max(0, b.y + way[1]);
                b.z += way[2];
                b.onGround = b.y <= 0;
            }
            case "hurt" -> b.hurt = t == 2;
            case "swim" -> {
                b.swimming = true;
                b.onGround = false;
                b.z += v;
            }
            case "breath", "airbreath" -> {
                if (scene.startsWith("air")) {
                    b.hovering = true;
                    b.onGround = false;
                    b.y = 40;
                }
                b.breathing = t < 70;
                b.breathTicks = b.breathing ? t + 1 : 0;
            }
            case "look" -> {
                b.lookYaw = v;
                b.lookPitch = -20;
            }
            case "perch" -> b.shoulder = true;
            default -> {
            }
        }
    }

    private static void write(Posture q, DragonMotion m, String name, float p, StringBuilder out) {
        q.make(m, p);
        out.append("frame ").append(name).append('\n');
        out.append(String.format(Locale.ROOT, "root %.4f %.4f %.4f %.4f %.4f %.5f%n", m.heading(p), m.tip(p), Ease.lerp(p, m.ox, m.x), Ease.lerp(p, m.oy, m.y), Ease.lerp(p, m.oz, m.z), m.unit));
        out.append(String.format(Locale.ROOT, "body %.4f %.4f %.4f%n", q.x, q.y, q.z));
        out.append(String.format(Locale.ROOT, "swell %.4f %.4f %.4f %.4f%n", q.swell[0], q.swell[1], q.swell[2], q.swell[3]));
        out.append("light");
        for (int i = 0; i <= 20; i++) out.append(String.format(Locale.ROOT, " %.3f", m.light(i / 20F, p)));
        out.append('\n');
        String[] names = Rig.names();
        for (int i = 0; i < names.length; i++) out.append(String.format(Locale.ROOT, "b\t%s\t%.3f\t%.3f\t%.3f%n", names[i], q.r[i * 3], q.r[i * 3 + 1], q.r[i * 3 + 2]));
        for (int i = 0; i < q.extras().length; i++) out.append(String.format(Locale.ROOT, "e\t%s\t%.3f\t%.3f\t%.3f%n", q.extras()[i], q.extra[i * 3], q.extra[i * 3 + 1], q.extra[i * 3 + 2]));
    }
}
