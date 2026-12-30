package dragondungeons.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The dungeons. All of them are rooms one over another, with a ramp that winds around them; some climb and some go down. */
public enum Dungeon implements StringRepresentable {
    COLOSSUS_TOWER(20, true, Shape.ROUND, 13, 0, Place.LAND, Style.TOWER, Style.CRYPT, Style.FROST, Style.FORGE, Style.VOID),
    CATACOMBS(12, false, Shape.SQUARE, 12, 0, Place.LAND, Style.CRYPT, Style.CRYPT, Style.ROOTS, Style.VOID),
    FROZEN_KEEP(8, true, Shape.OCTAGON, 12, 3, Place.LAND, Style.FROST),
    ROOT_WARREN(8, false, Shape.ROUND, 12, 1, Place.LAND, Style.ROOTS),
    BURIED_PYRAMID(8, false, Shape.SQUARE, 12, 2, Place.LAND, Style.SAND),
    CINDER_FORGE(8, false, Shape.OCTAGON, 12, 5, Place.LAND, Style.FORGE),
    ABYSSAL_SANCTUARY(8, false, Shape.ROUND, 12, 4, Place.SEA, Style.ABYSS),
    VOID_SPIRE(12, true, Shape.OCTAGON, 12, 9, Place.END, Style.VOID),
    /** in the Echo, the world of the mod "deep"; without it nobody ever finds it */
    SUNKEN_BELFRY(10, true, Shape.OCTAGON, 12, 8, Place.HOLLOW, Style.ECHO);

    enum Shape {
        ROUND, SQUARE, OCTAGON;

        double far(double x, double z) {
            double ax = Math.abs(x), az = Math.abs(z);
            return switch (this) {
                case ROUND -> Math.hypot(ax, az);
                case SQUARE -> Math.max(ax, az);
                case OCTAGON -> Math.max(Math.max(ax, az), (ax + az) * 0.72);
            };
        }
    }

    /** hollow: the floor of a world that has a vault instead of a sky */
    enum Place {LAND, SEA, END, HOLLOW}

    public static final Codec<Dungeon> CODEC = StringRepresentable.fromEnum(Dungeon::values);
    /** from one floor to the next */
    public static final int STEP = 9;

    public final int floors;
    public final boolean climbs;
    final Shape shape;
    /** of the rooms, without their wall */
    public final int room;
    /** how many floors harder it starts than the easiest one */
    public final int base;
    final Place place;
    private final Style[] styles;

    Dungeon(int floors, boolean climbs, Shape shape, int room, int base, Place place, Style... styles) {
        this.floors = floors;
        this.climbs = climbs;
        this.shape = shape;
        this.room = room;
        this.base = base;
        this.place = place;
        this.styles = styles;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** its wall, the ramp around it and the wall outside */
    public int outer() {
        return this.room + 6;
    }

    public Style style(int floor) {
        return this.styles[Math.min(this.styles.length - 1, floor * this.styles.length / this.floors)];
    }

    /** the height of the floor of a room over the entrance */
    public int height(int floor) {
        return (this.climbs ? floor : -floor) * STEP;
    }

    public Task task(int floor) {
        if (floor == this.floors - 1) return Task.CHAMPION;
        int n = floor + 1;
        if (floor == 0) return Task.WAVES;
        if (n % 5 == 0) return Task.CHAMPION;
        if (n % 5 == 1) return Task.REST;
        // the three in the middle of every five, in another order each time
        Task[] order = {Task.CRYSTALS, Task.WAVES, Task.SIEGE};
        return order[(n + n / 5 + this.ordinal()) % 3];
    }

    /** the floor that a height over the entrance belongs to */
    public int at(int y) {
        return Math.clamp(this.climbs ? Math.floorDiv(y, STEP) : -Math.floorDiv(y, STEP), 0, this.floors - 1);
    }

    public double far(double x, double z) {
        return this.shape.far(x, z);
    }

    /** the side where the ramp that leaves a floor winds */
    public static int side(int floor) {
        return (floor & 1) == 0 ? 1 : -1;
    }

    /** the blocks of a door, from the floor of its room: the way in or the way out */
    public List<BlockPos> gate(int floor, boolean out) {
        List<BlockPos> gate = new ArrayList<>();
        int middle = side(floor) * (out ? 3 : -3);
        for (int x = middle - 1; x <= middle + 1; x++) for (int z = 1; z <= this.outer(); z++) if (Math.round(this.shape.far(x, z)) == this.room + 1) for (int y = 1; y < 5; y++) gate.add(new BlockPos(x, y, out ? -z : z));
        return gate;
    }

    /** what has to be done to go on */
    public enum Task {
        /** kill all that come */
        WAVES,
        /** stay alive for a time */
        SIEGE,
        /** break the crystals; until then they never stop coming */
        CRYSTALS,
        /** one that is worth many, with its company */
        CHAMPION,
        /** nobody lives here: water, light and a way back */
        REST;

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
