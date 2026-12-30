package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Room.Slot;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.List;

/** What people have at home, and what one can tell of them by it. Everything goes where {@link Room} finds that it is not in the way. */
final class Comfort {
    /** what somebody does at home when the work is done, or instead of it */
    enum Trait {WEAVER, POTTER, COOK, READER, HUNTER, HERBALIST, CARPENTER, FISHER, MUSICIAN, CHANDLER, BREWER, DEVOUT, FARMER, TRAVELLER}

    private Comfort() {
    }

    static Trait any(RandomSource dice, Design design) {
        // often it is what the place lives from
        if (design != null && dice.nextInt(3) == 0) return switch (design.living()) {
            case FARMING -> Trait.FARMER;
            case HERDING -> Trait.WEAVER;
            case LUMBER -> Trait.CARPENTER;
            case CRAFT -> Trait.POTTER;
            case TRADE -> Trait.TRAVELLER;
            case HUNTING -> Trait.HUNTER;
            case HOLY -> Trait.DEVOUT;
            case ARCANE -> Trait.HERBALIST;
            default -> Trait.BREWER;
        };
        return Trait.values()[dice.nextInt(Trait.values().length)];
    }

    private static String wood(Room r) {
        return r.s.wood;
    }

    private static void set(Room r, Slot s, int side, int out, int up, String text) {
        r.b.set(s.x(side, out), r.y + up, s.z(side, out), text);
    }

    private static void face(Room r, Slot s, int side, int out, int up, String text) {
        r.b.set(s.x(side, out), r.y + up, s.z(side, out), Kit.facing(Kit.of(text), s.front()));
    }

    /** a shelf on the wall over something, where there is a wall */
    private static void shelf(Room r, Slot s, int side, int up) {
        int x = s.x(side, -1), z = s.z(side, -1);
        if (up < r.high && r.b.solid(x, r.y + up, z) && r.b.free(s.x(side, 0), r.y + up, s.z(side, 0))) face(r, s, side, 0, up, wood(r) + "_shelf");
    }

    /** two armchairs with a small table between them */
    static boolean chairs(Room r) {
        Slot s = r.wall(3, 1, false, true);
        if (s == null) return false;
        Direction side = s.front().getClockWise();
        r.b.stairs(s.x(0, 0), r.y, s.z(0, 0), r.s.dark + "_planks", s.front().getOpposite(), false);
        r.b.stairs(s.x(2, 0), r.y, s.z(2, 0), r.s.dark + "_planks", s.front().getOpposite(), false);
        set(r, s, 1, 0, 0, r.s.dark + "_fence");
        set(r, s, 1, 0, 1, r.site.any(r.s.rugs) + "_carpet");
        return side != null;
    }

    /** a long bench against the wall with cushions */
    static boolean settle(Room r) {
        Slot s = r.wall(3, 1, false, true);
        if (s == null) return false;
        for (int i = 0; i < 3; i++) r.b.stairs(s.x(i, 0), r.y, s.z(i, 0), r.s.wood + "_planks", s.front().getOpposite(), false);
        return true;
    }

    /** a sideboard with things on it and shelves over them */
    static boolean dresser(Room r, String loot) {
        Slot s = r.wall(3, 1, true, true);
        if (s == null) return false;
        for (int i = 0; i < 3; i++) {
            if (i == 1) r.b.store(s.x(i, 0), r.y, s.z(i, 0), "barrel", s.front(), loot);
            else set(r, s, i, 0, 0, r.s.dark + "_slab[type=top]");
            shelf(r, s, i, 2);
        }
        set(r, s, 0, 0, 1, "decorated_pot");
        set(r, s, 2, 0, 1, "candle[lit=true,candles=3]");
        return true;
    }

    /** a desk with something to write and a stool before it */
    static boolean desk(Room r) {
        Slot s = r.wall(2, 2, false, true);
        if (s == null) return false;
        set(r, s, 0, 0, 0, r.s.dark + "_slab[type=top]");
        face(r, s, 1, 0, 0, "lectern");
        set(r, s, 0, 0, 1, "candle[lit=true,candles=1]");
        r.b.stairs(s.x(0, 1), r.y, s.z(0, 1), r.s.wood + "_planks", s.front(), false);
        r.b.air(s.x(1, 1), r.y, s.z(1, 1));
        r.release(s.x(1, 1), s.z(1, 1));
        return true;
    }

    /** a tall clock of wood */
    static boolean clock(Room r) {
        Slot s = r.wall(1, 1, true, true);
        if (s == null) return false;
        set(r, s, 0, 0, 0, "stripped_" + r.s.dark + (r.s.dark.equals("crimson") || r.s.dark.equals("warped") ? "_stem" : "_log"));
        set(r, s, 0, 0, 1, "copper_bulb");
        return true;
    }

    private static boolean pots(Room r, int n) {
        Slot s = r.wall(n, 1, false, true);
        if (s == null) return false;
        for (int i = 0; i < n; i++) set(r, s, i, 0, 0, i % 2 == 0 ? "decorated_pot" : "flower_pot");
        return true;
    }

    /** A hearth and its chimney. Where the upper floors come out over the street it does not stand at the front, for its chimney would go through them. */
    static boolean hearth(House h, Room r) {
        r.shun = h.jetty > 0 ? Kit.N : null;
        Slot hearth = r.hearth(h.s.chimney);
        r.shun = null;
        if (hearth != null) h.chimney(hearth);
        return hearth != null;
    }

    static void fire(House h) {
        if (!hearth(h, h.rooms[0])) h.rooms[0].thing("furnace[lit=true]", false);
    }

    /** things that belong to a trait; as many as there is room for */
    static void trait(Room r, Trait t) {
        RandomSource dice = r.dice;
        switch (t) {
            case WEAVER -> {
                r.thing("loom", false);
                Slot s = r.wall(2, 1, false, true);
                if (s != null) for (int i = 0; i < 2; i++) for (int y = 0; y < 1 + dice.nextInt(2); y++) set(r, s, i, 0, y, r.site.any(r.s.rugs) + "_wool");
            }
            case POTTER -> {
                pots(r, 3);
                r.thing("furnace[lit=true]", false);
            }
            case COOK -> {
                r.kitchen();
                r.barrels("house_food");
                Slot s = r.wall(1, 1, false, true);
                if (s != null) {
                    set(r, s, 0, 0, 0, r.s.dark + "_slab[type=top]");
                    set(r, s, 0, 0, 1, "cake");
                }
            }
            case READER -> {
                r.shelves(2 + dice.nextInt(2));
                desk(r);
            }
            case HUNTER -> {
                r.thing("fletching_table", false);
                r.thing("target", false);
                r.barrels("house");
            }
            case HERBALIST -> {
                r.thing("brewing_stand", false);
                pots(r, 2);
                r.thing("water_cauldron[level=2]", false);
                r.plant();
            }
            case CARPENTER -> {
                r.thing("crafting_table", false);
                r.thing("stonecutter", false);
                Slot s = r.wall(2, 1, false, true);
                if (s != null) for (int i = 0; i < 2; i++) set(r, s, i, 0, 0, "stripped_oak_log[axis=" + (s.front().getAxis() == Direction.Axis.X ? "z" : "x") + "]");
            }
            case FISHER -> {
                r.thing("dried_kelp_block", false);
                r.barrels("house_food");
                r.thing("water_cauldron[level=3]", false);
            }
            case MUSICIAN -> {
                r.thing("jukebox", false);
                r.thing("note_block", false);
                settle(r);
            }
            case CHANDLER -> {
                Slot s = r.wall(3, 1, false, true);
                if (s != null) for (int i = 0; i < 3; i++) {
                    set(r, s, i, 0, 0, r.s.dark + "_slab[type=top]");
                    set(r, s, i, 0, 1, r.site.any(r.s.rugs) + "_candle[lit=true,candles=" + (1 + dice.nextInt(4)) + "]");
                }
                r.thing("honeycomb_block", false);
            }
            case BREWER -> {
                r.barrels("house_food");
                r.thing("water_cauldron[level=3]", false);
                r.barrels("house_food");
            }
            case DEVOUT -> {
                Slot s = r.wall(3, 1, true, true);
                if (s != null) for (int i = 0; i < 3; i++) {
                    set(r, s, i, 0, 0, i == 1 ? "chiseled_bookshelf[facing=" + s.front().getSerializedName() + ",slot_1_occupied=true]" : r.s.dark + "_slab[type=top]");
                    set(r, s, i, 0, 1, i == 1 ? "white_candle[lit=true,candles=3]" : r.pot());
                }
                r.shelves(1);
            }
            case FARMER -> {
                r.thing("composter[level=4]", false);
                Slot s = r.wall(2, 1, false, true);
                if (s != null) {
                    set(r, s, 0, 0, 0, "hay_block");
                    set(r, s, 1, 0, 0, dice.nextBoolean() ? "pumpkin" : "melon");
                }
                r.barrels("house_food");
            }
            default -> {
                r.thing("cartography_table", false);
                r.chest("house");
                clock(r);
            }
        }
    }

    /** The room where a family lives. */
    static void living(House h, Trait t) {
        Room r = h.rooms[0];
        if (r.dice.nextInt(5) > 0) fire(h);
        if (r.dice.nextInt(4) > 0 || t == Trait.COOK) r.kitchen();
        r.table(r.area() > 30);
        trait(r, t);
        if (r.area() > 22) switch (r.dice.nextInt(4)) {
            case 0 -> chairs(r);
            case 1 -> settle(r);
            case 2 -> dresser(r, "house");
            default -> r.plant();
        }
        if (r.area() > 40) trait(r, any(r.dice, null));
        if (r.dice.nextBoolean()) r.barrels("house_food");
        rug(r);
    }

    /** a rug that is not always the same square */
    static void rug(Room r) {
        int a = r.area();
        r.rug(a > 40 ? 2 : 1, a > 60 ? 3 : a > 24 ? 2 : 1);
    }

    /** @return how many beds fitted */
    static int bedroom(Room r, int beds) {
        int n = 0;
        while (n < beds) {
            boolean two = beds - n >= 2 && r.area() > 14 && r.dice.nextBoolean();
            if (r.bed(two, false)) n += two ? 2 : 1;
            else if (!two || !r.bed(false, false)) break;
            else n++;
        }
        r.chest("house");
        if (r.area() > 12) switch (r.dice.nextInt(6)) {
            case 0 -> r.shelves(1);
            case 1 -> r.wardrobe();
            case 2 -> desk(r);
            case 3 -> dresser(r, "house");
            case 4 -> clock(r);
            default -> r.plant();
        }
        if (r.area() > 26) switch (r.dice.nextInt(4)) {
            case 0 -> chairs(r);
            case 1 -> r.wardrobe();
            case 2 -> trait(r, any(r.dice, null));
            default -> r.plant();
        }
        rug(r);
        return n;
    }

    /** the banner or the beast's horns over the bed of somebody who has been somewhere */
    static void trophy(Room r) {
        Slot s = r.wall(1, 1, true, false);
        if (s == null) return;
        r.release(s.x(), s.z());
        if (r.high > 2 && r.b.solid(s.x(0, -1), r.y + 2, s.z(0, -1)) && r.b.free(s.x(), r.y + 1, s.z()) && r.b.free(s.x(), r.y + 2, s.z())) face(r, s, 0, 0, 2, r.site.any(r.s.rugs) + "_wall_banner");
    }

    /** rows of beds under one roof, for guards, pilgrims and those who are on their way */
    static int dormitory(Room r, int beds, boolean guards) {
        int n = 0;
        while (n < beds && r.bed(false, guards)) n++;
        return n;
    }

    /** hides on the walls of those who hunt, cloth on those of the others */
    static List<String> colours(Race race) {
        return switch (race) {
            case ORC, LYCAN -> List.of("brown", "gray", "white");
            default -> List.of("red", "blue", "yellow", "green", "orange", "purple");
        };
    }
}
