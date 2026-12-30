package dragonrealms.saga;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static dragonrealms.saga.Boon.*;

/**
 * What people learn: the tree of each craft, from the bottom up. Those with a boon count always; the others are feats, things that one sees them do ({@link Feats}).
 * Names are kept in the worlds; new ones wherever they fit, the order means nothing.
 */
public enum Knack {
    // ---- the blade
    SWORDPLAY(Craft.BLADE, 2, 0, 5, DAMAGE, 0.04F), HARDY(Craft.BLADE, 0, 1, 5, HEALTH, 0.05F, SWORDPLAY), CHARGE(Craft.BLADE, 2, 1, 3, SWORDPLAY), KEEN(Craft.BLADE, 4, 1, 4, CRIT, 0.03F, SWORDPLAY),
    BOLD(Craft.BLADE, 0, 2, 3, COURAGE, 0.15F, HARDY), SWEEP(Craft.BLADE, 2, 2, 3, CHARGE), FLURRY(Craft.BLADE, 3, 3, 3, SWEEP, KEEN),
    // ---- the shield
    WALL(Craft.SHIELD, 2, 0, 5, BLOCK, 0.04F), PLATED(Craft.SHIELD, 0, 1, 5, ARMOR, 0.05F, WALL), BASH(Craft.SHIELD, 2, 1, 3, WALL), STEADFAST(Craft.SHIELD, 4, 1, 4, HEALTH, 0.05F, WALL),
    TAUNT(Craft.SHIELD, 1, 2, 3, PLATED, BASH), BULWARK(Craft.SHIELD, 3, 3, 3, TAUNT, STEADFAST),
    // ---- the bow
    MARKSMAN(Craft.BOW, 2, 0, 5, SHOT, 0.05F), FLEET(Craft.BOW, 0, 1, 5, SPEED, 0.015F, MARKSMAN), DOUBLE_SHOT(Craft.BOW, 2, 1, 3, MARKSMAN), EAGLE(Craft.BOW, 4, 1, 4, CRIT, 0.03F, MARKSMAN),
    POWER_SHOT(Craft.BOW, 3, 2, 3, DOUBLE_SHOT, EAGLE), VOLLEY(Craft.BOW, 2, 3, 3, POWER_SHOT),
    // ---- magic
    ARCANE(Craft.MAGIC, 2, 0, 5, SPELL, 0.05F), FOCUS(Craft.MAGIC, 0, 1, 4, HASTE, 0.04F, ARCANE), NOVA(Craft.MAGIC, 2, 1, 3, ARCANE), ADEPT(Craft.MAGIC, 4, 1, 4, SPELL, 0.03F, ARCANE),
    WARD(Craft.MAGIC, 1, 2, 3, FOCUS, NOVA), STORM(Craft.MAGIC, 3, 3, 3, WARD, ADEPT),
    // ---- faith
    MENDING(Craft.FAITH, 2, 0, 5, HEAL, 0.06F), GRACE(Craft.FAITH, 0, 1, 4, MEND, 0.15F, MENDING), SMITE(Craft.FAITH, 2, 1, 3, MENDING), ZEAL(Craft.FAITH, 4, 1, 4, COURAGE, 0.1F, MENDING),
    BLESSING(Craft.FAITH, 3, 2, 3, SMITE, ZEAL), CIRCLE(Craft.FAITH, 1, 3, 3, GRACE, BLESSING),
    // ---- shadow
    QUIET(Craft.SHADOW, 2, 0, 5, STEALTH, 0.07F), NIMBLE(Craft.SHADOW, 0, 1, 4, EVADE, 0.03F, QUIET), THROW(Craft.SHADOW, 2, 1, 3, QUIET), POISONER(Craft.SHADOW, 4, 1, 3, VENOM, 0.12F, QUIET),
    STEP(Craft.SHADOW, 1, 2, 3, NIMBLE, THROW), SMOKE(Craft.SHADOW, 3, 3, 3, STEP, POISONER),
    // ---- mining
    DIGGER(Craft.MINING, 2, 0, 5, MINE, 0.08F), STOUT(Craft.MINING, 1, 1, 4, HEALTH, 0.04F, DIGGER), VEIN(Craft.MINING, 3, 1, 4, YIELD, 0.06F, DIGGER), DEEPBORN(Craft.MINING, 1, 2, 3, ARMOR, 0.05F, STOUT), GEMS(Craft.MINING, 3, 2, 3, PRICE, 0.06F, VEIN), SEAM(Craft.MINING, 2, 3, 3, DEEPBORN, GEMS),
    // ---- wood
    FELLER(Craft.WOOD, 2, 0, 5, CHOP, 0.08F), AXEHAND(Craft.WOOD, 1, 1, 4, DAMAGE, 0.03F, FELLER), CARPENTER(Craft.WOOD, 3, 1, 4, MAKE, 0.05F, FELLER), WOODSMAN(Craft.WOOD, 2, 2, 3, STEALTH, 0.05F, AXEHAND, CARPENTER), TIMBER(Craft.WOOD, 2, 3, 3, WOODSMAN),
    // ---- the land
    HARVEST(Craft.LAND, 2, 0, 5, YIELD, 0.07F), HEARTY(Craft.LAND, 0, 1, 4, HEALTH, 0.04F, HARVEST), HUSBANDRY(Craft.LAND, 2, 1, 4, CHARM, 0.05F, HARVEST), HERBS(Craft.LAND, 4, 1, 3, HEAL, 0.06F, HARVEST), LARDER(Craft.LAND, 2, 2, 3, CARRY, 0.08F, HEARTY, HUSBANDRY), PLENTY(Craft.LAND, 2, 3, 3, LARDER),
    // ---- the forge
    SMITHING(Craft.FORGE, 2, 0, 5, MAKE, 0.07F), HAMMERARM(Craft.FORGE, 0, 1, 4, DAMAGE, 0.03F, SMITHING), ARMOURER(Craft.FORGE, 2, 1, 4, ARMOR, 0.05F, SMITHING), GRINDSTONE(Craft.FORGE, 4, 1, 3, CRIT, 0.03F, SMITHING), MASTERWORK(Craft.FORGE, 2, 2, 3, MAKE, 0.1F, ARMOURER, GRINDSTONE), MENDER(Craft.FORGE, 2, 3, 3, MASTERWORK),
    // ---- trade
    HAGGLER(Craft.TRADE, 2, 0, 5, PRICE, 0.05F), TONGUE(Craft.TRADE, 1, 1, 4, CHARM, 0.07F, HAGGLER), PURSE(Craft.TRADE, 3, 1, 4, CARRY, 0.06F, HAGGLER), CONTACTS(Craft.TRADE, 1, 2, 3, LEARN, 0.05F, TONGUE), MAGNATE(Craft.TRADE, 3, 2, 3, PRICE, 0.08F, PURSE),
    // ---- the road
    WAYFARER(Craft.ROAD, 2, 0, 5, WALK, 0.06F), MULE(Craft.ROAD, 0, 1, 4, CARRY, 0.1F, WAYFARER), CAPTAIN(Craft.ROAD, 2, 1, 5, LEAD, 0.15F, WAYFARER), CAMPER(Craft.ROAD, 4, 1, 3, MEND, 0.1F, WAYFARER), VETERAN(Craft.ROAD, 2, 2, 3, LEARN, 0.06F, CAPTAIN, MULE);

    /** points spent in a craft before the last knack of it can be learnt */
    public static final int DEEP = 8;
    public static final List<Knack> FEATS = Arrays.stream(values()).filter(Knack::feat).toList();

    public final Craft craft;
    /** where it stands in the picture of its craft: five columns, four rows from the bottom */
    public final int column, row;
    public final int ranks;
    /** null for a feat */
    @org.jspecify.annotations.Nullable
    public final Boon boon;
    /** what each rank gives */
    public final float each;
    /** one of these has to be known first; none for the first one of a craft */
    public final List<Knack> needs;

    Knack(Craft craft, int column, int row, int ranks, @org.jspecify.annotations.Nullable Boon boon, float each, Knack... needs) {
        this.craft = craft;
        this.column = column;
        this.row = row;
        this.ranks = ranks;
        this.boon = boon;
        this.each = each;
        this.needs = List.of(needs);
    }

    Knack(Craft craft, int column, int row, int ranks, Knack... needs) {
        this(craft, column, row, ranks, null, 0, needs);
    }

    public boolean feat() {
        return this.boon == null;
    }

    /** What shows at work and not in a fight: see {@link dragonrealms.bond.Repertoire}. */
    public boolean works() {
        return this == SEAM || this == TIMBER || this == PLENTY || this == MENDER;
    }

    /** Seconds until it can be done again, for those that are done now and then. */
    public int rest() {
        return switch (this) {
            case CHARGE, THROW, DOUBLE_SHOT, BASH -> 9;
            case SWEEP, STEP, NOVA, FLURRY, POWER_SHOT -> 12;
            case SMITE, TAUNT -> 13;
            case VOLLEY, STORM, WARD, BLESSING -> 21;
            case SEAM, TIMBER, PLENTY -> 45;
            case MENDER -> 90;
            default -> 30;
        };
    }

    /** the last and greatest one of a craft */
    public boolean crown() {
        return this.row == 3;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static @org.jspecify.annotations.Nullable Knack byId(String id) {
        for (Knack k : values()) if (k.id().equals(id)) return k;
        return null;
    }

    public MutableComponent title() {
        return Component.translatable("knack.dragon_realms." + this.id());
    }

    /** What it does with so many ranks. */
    public MutableComponent describe(int rank) {
        String key = "knack.dragon_realms." + this.id() + ".what";
        return this.feat() ? Component.translatable(key, this.figure(rank)) : Component.translatable(key, Math.round(rank * this.each * 100));
    }

    /** The number that says how good a feat is with so many ranks: see {@link Feats} for what it is a number of. */
    private String figure(int r) {
        return switch (this) {
            case CHARGE, SMITE -> String.valueOf(115 + 15 * r - (this == SMITE ? 15 : 0));
            case SWEEP -> String.valueOf(85 + 12 * r);
            case FLURRY -> String.valueOf(50 + 8 * r);
            case BASH -> one(1 + 0.5 * r);
            case TAUNT, BULWARK -> String.valueOf(4 + 2 * r);
            case DOUBLE_SHOT -> String.valueOf(80 + 6 * r);
            case POWER_SHOT -> String.valueOf(155 + 15 * r);
            case VOLLEY -> String.valueOf(8 * r);
            case NOVA, THROW -> String.valueOf(55 + 10 * r);
            case WARD -> String.valueOf(2 * r);
            case STORM -> String.valueOf(25 + 12 * r);
            case BLESSING -> String.valueOf(6 + 3 * r);
            case CIRCLE -> one(1 + 0.6 * r);
            case STEP -> String.valueOf(110 + 15 * r);
            case SMOKE -> String.valueOf(8 * r);
            case SEAM -> String.valueOf(6 + 6 * r);
            case PLENTY -> String.valueOf(1 + r);
            case MENDER -> String.valueOf(2 * r);
            default -> String.valueOf(r);
        };
    }

    private static String one(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }
}
