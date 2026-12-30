package dragonmotion.anim;

import static dragonmotion.anim.Move.*;

/** How a thing is held and used to fight. */
public enum WeaponKind {
    NONE(Hold.EMPTY, 0, JAB, CROSS, HOOK, UPPERCUT),
    /** Food, ingots, blocks... */
    ITEM(Hold.ITEM, 0, FLAT_RIGHT, FLAT_LEFT),
    /** A solid book that is read in the hands. */
    BOOK(Hold.BOOK, 0, FLAT_RIGHT, FLAT_LEFT),
    /** Sticks, bones, arrows: held by one end as a wand, but no weapons. */
    ROD(Hold.LIGHT, 0, CUT_RIGHT, CUT_LEFT),
    BLOCK(Hold.PALM, 0, FLAT_RIGHT, FLAT_LEFT),
    TORCH(Hold.TORCH, 0, CUT_RIGHT, CUT_LEFT),
    LANTERN(Hold.LANTERN, 0, FLAT_RIGHT, FLAT_LEFT),
    MAP(Hold.MAP, 0, FLAT_RIGHT, FLAT_LEFT),
    SHIELD(Hold.SHIELD, 0, BASH),
    WAND(Hold.LIGHT, 11, CUT_RIGHT, CUT_LEFT),
    BOW(Hold.BOW, 0, BASH),
    CROSSBOW(Hold.CROSSBOW, 0, BASH),

    SWORD(Hold.SWORD, 15, CUT_RIGHT, CUT_LEFT, OVERHEAD, THRUST, SPIN),
    SABER(Hold.SWORD, 16, CUT_RIGHT, RISING, CUT_LEFT, SPIN),
    RAPIER(Hold.SWORD, 16, THRUST, LUNGE, FLICK, LUNGE),
    DAGGER(Hold.LIGHT, 9, STAB, FLICK, CUT_LEFT, DOUBLE_STAB),
    AXE(Hold.SWORD, 14, CHOP_RIGHT, CHOP_LEFT, OVERHEAD, SPIN),
    MACE(Hold.SWORD, 13, OVERHEAD, CHOP_LEFT, CHOP_RIGHT, SLAM),
    HAMMER(Hold.SWORD, 14, CHOP_RIGHT, CHOP_LEFT, SLAM),
    TOOL(Hold.SWORD, 13, OVERHEAD, CHOP_RIGHT, CHOP_LEFT),
    THROWN(Hold.LIGHT, 10, CUT_RIGHT, FLICK, STAB),
    FIST_WEAPON(Hold.EMPTY, 3, JAB, CROSS, HOOK, UPPERCUT),

    LONGSWORD(Hold.TWO_HANDS, 19, HEAVY_RIGHT, HEAVY_LEFT, HEAVY_OVERHEAD, HEAVY_THRUST, HEAVY_SPIN),
    KATANA(Hold.TWO_HANDS, 18, HEAVY_RIGHT, HEAVY_RISING, HEAVY_LEFT, HEAVY_THRUST, HEAVY_OVERHEAD),
    GREATSWORD(Hold.TWO_HANDS, 25, HEAVY_RIGHT, HEAVY_LEFT, HEAVY_SPIN, HEAVY_SLAM),
    WARHAMMER(Hold.TWO_HANDS, 18, HEAVY_OVERHEAD, HEAVY_LEFT, HEAVY_RIGHT, HEAVY_SLAM),
    BATTLEAXE(Hold.TWO_HANDS, 19, HEAVY_RIGHT, HEAVY_LEFT, HEAVY_SLAM),
    SCYTHE(Hold.POLE, 20, REAP_RIGHT, REAP_LEFT, REAP_RIGHT, POLE_SPIN),
    HALBERD(Hold.POLE, 24, POLE_RIGHT, POLE_LEFT, POLE_OVERHEAD, POLE_THRUST),
    GLAIVE(Hold.POLE, 24, POLE_RIGHT, POLE_LEFT, POLE_SPIN, POLE_OVERHEAD),
    PIKE(Hold.POLE, 28, POLE_THRUST, POLE_THRUST_LOW, POLE_THRUST, POLE_RIGHT),
    QUARTERSTAFF(Hold.POLE, 20, POLE_RIGHT, POLE_BUTT, POLE_LEFT, POLE_SPIN),
    SPEAR(Hold.SPEAR, 20, SPEAR_THRUST, SPEAR_HIGH, SPEAR_SWEEP, SPEAR_LUNGE),
    LANCE(Hold.SPEAR, 24, SPEAR_THRUST, SPEAR_THRUST, SPEAR_LUNGE);

    public enum Hold {EMPTY, ITEM, BOOK, PALM, TORCH, LANTERN, MAP, SHIELD, LIGHT, SWORD, TWO_HANDS, POLE, SPEAR, BOW, CROSSBOW}

    /** Two weapons: the hands take turns, and now and then both strike together. */
    private static final Move[] DUAL = {CUT_RIGHT, CUT_RIGHT, RISING, RISING, CROSS_CUT, FLAT_LEFT, FLAT_LEFT, WHIRL};
    private static final Move[] DUAL_LIGHT = {STAB, STAB, CUT_RIGHT, CUT_RIGHT, CROSS_CUT, FLICK, FLICK, WHIRL};
    /** Whose turn each of them is: r the main hand, l the other one, b both. */
    private static final String TURNS = "rlrlbrlb";

    public final Hold hold;
    /** Pixels from the fist to the point, for the trail; 0 is no weapon. */
    public final float reach;
    private final Move[] chain;

    WeaponKind(Hold hold, float reach, Move... chain) {
        this.hold = hold;
        this.reach = reach;
        this.chain = chain;
    }

    public Move move(int step) {
        return this.chain[Math.floorMod(step, this.chain.length)];
    }

    public Move dualMove(int step) {
        Move[] moves = this.hold == Hold.LIGHT ? DUAL_LIGHT : DUAL;
        return moves[Math.floorMod(step, moves.length)];
    }

    /** Whether a strike of two weapons is made with both of them. */
    public static boolean both(int step) {
        return TURNS.charAt(Math.floorMod(step, TURNS.length())) == 'b';
    }

    /** The next strike of two weapons from this one on that is of that hand. One with both begins with the main hand. */
    public static int turn(int step, boolean off) {
        while (TURNS.charAt(Math.floorMod(step, TURNS.length())) == 'l' != off) step++;
        return step;
    }

    public int length(boolean dual) {
        return dual ? DUAL.length : this.chain.length;
    }

    public boolean weapon() {
        return this.reach > 0;
    }

    public boolean twoHanded() {
        return this.hold == Hold.TWO_HANDS || this.hold == Hold.POLE;
    }

    /** How far a wrist can straighten with it, see {@link Pose#FIRM}: a blade that cuts stands across the forearm, one that stabs may go on from it. */
    public float firm() {
        if (!this.weapon() && this != TOOL && this != ROD) return 0;
        return this.hold == Hold.SPEAR || this.hold == Hold.POLE ? 30 : this == RAPIER ? 12 : 42;
    }

    /** Pixels behind the fist. */
    public float tail() {
        return this.hold == Hold.POLE || this.hold == Hold.SPEAR ? 9 : 2.5F;
    }

    /** @param hit how much the arm is stretched into the strike */
    public float firm(Move move, float hit) {
        if (this.hold == Hold.SPEAR || this.hold == Hold.POLE) return this.firm();      // the shaft would run through the forearm
        return move.trail == Move.Trail.LINE ? Math.min(this.firm(), 12) : this.firm() * (1 - 0.4F * hit);
    }

    /**
     * Where the main hand holds it along the diagonal of its picture, when the picture shows no guard.
     *
     * @param usual where the game would hold it
     */
    public float gripWish(float usual) {
        return switch (this) {
            case SWORD, SABER, RAPIER, DAGGER, THROWN, KATANA, LONGSWORD, GREATSWORD -> 0.2F;
            default -> this.hold == Hold.POLE ? 0.4F : this.hold == Hold.SPEAR ? 0.5F : usual;
        };
    }

    /** Can fight in either hand together with another one. */
    public boolean oneHanded() {
        return this.weapon() && !this.twoHanded() && this.hold != Hold.SPEAR && this != WAND && this != TOOL;
    }

    /**
     * Weapon type from the name of the item, the only thing that Spartan Weaponry, its materials and Ice and Fire have in common.
     *
     * @return null when the name says nothing
     */
    public static WeaponKind byName(String name) {
        for (Object[] rule : NAMES) if (name.contains((String) rule[0])) return (WeaponKind) rule[1];
        return null;
    }

    private static final Object[][] NAMES = {
            {"parrying_dagger", DAGGER}, {"throwing_knife", THROWN}, {"dagger", DAGGER}, {"knife", DAGGER}, {"longsword", LONGSWORD}, {"greatsword", GREATSWORD}, {"claymore", GREATSWORD},
            {"katana", KATANA}, {"saber", SABER}, {"rapier", RAPIER}, {"battle_hammer", HAMMER}, {"warhammer", WARHAMMER}, {"war_hammer", WARHAMMER}, {"halberd", HALBERD}, {"pike", PIKE},
            {"lance", LANCE}, {"battleaxe", BATTLEAXE}, {"flanged_mace", MACE}, {"glaive", GLAIVE}, {"quarterstaff", QUARTERSTAFF}, {"scythe", SCYTHE}, {"tomahawk", THROWN},
            {"boomerang", THROWN}, {"javelin", SPEAR}, {"spear", SPEAR}, {"trident", SPEAR}, {"bident", SPEAR}, {"cestus", FIST_WEAPON}, {"gauntlet", FIST_WEAPON}, {"club", MACE}, {"mace", MACE},
            {"macuahuitl", SWORD}, {"troll_weapon", MACE}, {"_axe", AXE}, {"sword", SWORD}, {"blade", SWORD}, {"pickaxe", TOOL}, {"shovel", TOOL}, {"hoe", TOOL}, {"hammer", HAMMER}, {"harpe", SABER},
            // of the gods, whose weapons have names of their own
            {"gungnir", SPEAR}, {"mjolnir", MACE}, {"gleipnir", MACE}};
}
