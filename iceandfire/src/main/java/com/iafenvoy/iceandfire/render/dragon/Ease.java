package com.iafenvoy.iceandfire.render.dragon;

/** Small curves for movement. No classes of the game here: tools/dragon_art/studio plays the same code without it. */
final class Ease {
    static final float TAU = (float) (Math.PI * 2);

    static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    static float clamp01(float v) {
        return clamp(v, 0, 1);
    }

    static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    static double lerp(float t, double a, double b) {
        return a + (b - a) * t;
    }

    /** 0 before a, 1 after b, soft at both ends. */
    static float ramp(float v, float a, float b) {
        float t = clamp01((v - a) / (b - a));
        return t * t * (3 - 2 * t);
    }

    /** Up between a and b, down between c and d. */
    static float bump(float v, float a, float b, float c, float d) {
        return ramp(v, a, b) * (1 - ramp(v, c, d));
    }

    /** Leaves slowly and arrives with force. */
    static float strike(float v, float a, float b) {
        float t = clamp01((v - a) / (b - a));
        return t * t * t;
    }

    /** Passes its goal a little and comes back. */
    static float over(float v, float a, float b) {
        float t = clamp01((v - a) / (b - a)) - 1;
        return 1 + t * t * (2.7F * t + 1.7F);
    }

    static float sin(float turns) {
        return (float) Math.sin(turns * TAU);
    }

    static float wrap(float degrees) {
        float d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    /** Slow noise between -1 and 1 that never repeats soon. */
    static float drift(float t) {
        return (sin(t) + sin(t * 0.618F + 0.3F) * 0.7F + sin(t * 1.71F + 0.7F) * 0.4F) / 2.1F;
    }

    static float hash(int a, int b) {
        int h = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return ((h ^ h >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }

    /** A value on a spring: it follows with weight and settles. */
    static final class Spring {
        float x, v, old;

        Spring(float x) {
            this.set(x);
        }

        Spring() {
        }

        void set(float x) {
            this.x = this.old = x;
            this.v = 0;
        }

        /** One tick; hertz is how quick it is, damping 1 does not swing. */
        void to(float goal, float hertz, float damping) {
            this.old = this.x;
            float w = Math.min(hertz * TAU / 20, 0.95F);
            this.v += (goal - this.x) * w * w - this.v * Math.min(2 * damping * w, 1);
            this.x += this.v;
        }

        /** The same for angles in degrees, by the short way. */
        void turn(float goal, float hertz, float damping) {
            this.to(this.x + wrap(goal - this.x), hertz, damping);
        }

        float at(float partial) {
            return this.old + (this.x - this.old) * partial;
        }
    }

    private Ease() {
    }
}
