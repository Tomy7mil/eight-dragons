package dragonaether.world.draw;

import java.util.Locale;

/** The buildings of the Aether. Height 0 is the first air over the floor; the front looks to the south (positive z). */
public enum Places {
    /** @see Fortress */
    FORTRESS(60, 14, 36, 0, 0, 58, false) {
        @Override
        void draw(Sketch s) {
            Fortress.draw(s);
        }
    },
    /** @see Bastion */
    BASTION(30, 10, 30, 0, 22, 0, false) {
        @Override
        void draw(Sketch s) {
            Bastion.draw(s);
        }
    },
    /** @see Observatory */
    OBSERVATORY(24, 8, 34, 0, 28, 0, false) {
        @Override
        void draw(Sketch s) {
            Observatory.draw(s);
        }
    },
    /** only what was begun before version 27, and so it has to stay in its place here @see RuinedPortal */
    RUINED_PORTAL(8, 5, 11, 6, 0, 0, true) {
        @Override
        void draw(Sketch s) {
            RuinedPortal.draw(s);
        }
    };

    /** half of its side; how deep and how high it goes; how much the ground below may rise and fall; how much room a hall needs over its floor; a height that never changes, or 0 */
    public final int radius, down, up, slope, room, fixed;
    /** in the Overworld, on the surface */
    public final boolean above;

    Places(int radius, int down, int up, int slope, int room, int fixed, boolean above) {
        this.radius = radius;
        this.down = down;
        this.up = up;
        this.slope = slope;
        this.room = room;
        this.fixed = fixed;
        this.above = above;
    }

    abstract void draw(Sketch s);

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static Places byName(String id) {
        return valueOf(id.toUpperCase(Locale.ROOT));
    }

    public Sketch sketch(long seed) {
        Sketch s = new Sketch(this.radius, this.down, this.up, seed);
        this.draw(s);
        return s;
    }

    /** For looking at one without the game. */
    public static Sketch draw(String id, long seed) {
        return byName(id).sketch(seed);
    }

    // ---- what several of them need

    static String stairs(String of, String facing, boolean hanging) {
        return of + "_stairs[facing=" + facing + ",half=" + (hanging ? "top" : "bottom") + "]";
    }

    static String slab(String of, boolean high) {
        return of + "_slab[type=" + (high ? "top" : "bottom") + "]";
    }
}
