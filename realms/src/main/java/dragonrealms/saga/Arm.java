package dragonrealms.saga;

import dragonrealms.faith.item.Symbol;
import dragonrealms.faith.item.Tome;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The ways of fighting that weapons have in the hands of people. What a blow does fits how often it falls, so that no arm is better than the others: they are only different,
 * and two guards of the same rank stay equals whatever each of them carries.
 */
public enum Arm {
    FISTS(null, 17, 0.5F, 0, 0), TOOL(null, 24, 0.9F, 0, 0),
    SWORD("sword", 20, 1, 0, 0), SABER("saber", 18, 0.92F, 0, Arm.DANCES), RAPIER("rapier", 17, 0.84F, 0.35F, Arm.PIERCES | Arm.SHY),
    KATANA("katana", 20, 1.02F, 0.1F, Arm.TWO | Arm.DANCES), LONGSWORD("longsword", 23, 1.16F, 0.2F, Arm.TWO), GREATSWORD("greatsword", 28, 1.32F, 0.4F, Arm.TWO | Arm.CLEAVES),
    AXE("axe", 24, 1.18F, 0, 0), BATTLEAXE("battleaxe", 29, 1.38F, 0.2F, Arm.TWO | Arm.CLEAVES), MACE("flanged_mace", 23, 1.08F, 0, Arm.STUNS), HAMMER("battle_hammer", 25, 1.17F, 0, Arm.STUNS), WARHAMMER("warhammer", 30, 1.42F, 0.1F, Arm.TWO | Arm.STUNS),
    DAGGER("dagger", 13, 0.62F, -0.2F, Arm.SNEAKS | Arm.DANCES),
    SPEAR("spear", 22, 0.96F, 0.9F, Arm.SHY), PIKE("pike", 26, 1.08F, 1.3F, Arm.TWO | Arm.SHY), HALBERD("halberd", 26, 1.16F, 0.9F, Arm.TWO | Arm.CLEAVES), GLAIVE("glaive", 23, 1.04F, 0.8F, Arm.TWO | Arm.CLEAVES),
    SCYTHE("scythe", 25, 1.12F, 0.6F, Arm.TWO | Arm.CLEAVES), STAFF("quarterstaff", 18, 0.86F, 0.5F, Arm.TWO | Arm.DANCES),
    // ---- from afar
    BOW("bow", 26, 1, 0, Arm.SHOOTS), LONGBOW("longbow", 30, 1.12F, 0, Arm.SHOOTS), CROSSBOW("heavy_crossbow", 42, 1.45F, 0, Arm.SHOOTS),
    KNIFE("throwing_knife", 24, 0.8F, 0, Arm.THROWN), TOMAHAWK("tomahawk", 30, 1.05F, 0, Arm.THROWN), JAVELIN("javelin", 34, 1.2F, 0, Arm.THROWN),
    WAND(null, 26, 1, 0, Arm.CASTS), HOLY(null, 26, 0.8F, 0, Arm.CASTS);

    private static final int TWO = 1, CLEAVES = 2, STUNS = 4, PIERCES = 8, SNEAKS = 16, SHY = 32, DANCES = 64, SHOOTS = 128, THROWN = 256, CASTS = 512;

    /** as Spartan Weaponry calls it */
    @Nullable
    final String id;
    /** ticks from one blow to the next */
    public final int ticks;
    /** what one blow is worth beside one of a sword */
    public final float force;
    /** how much further than an arm with a sword it gets, in blocks */
    public final float reach;
    private final int ways;

    Arm(@Nullable String id, int ticks, float force, float reach, int ways) {
        this.id = id;
        this.ticks = ticks;
        this.force = force;
        this.reach = reach;
        this.ways = ways;
    }

    /** takes both hands: no shield, no torch */
    public boolean two() {
        return (this.ways & (TWO | SHOOTS)) != 0;
    }

    /** also hits whoever stands beside the one that it is meant for */
    public boolean cleaves() {
        return (this.ways & CLEAVES) != 0;
    }

    /** now and then leaves them dazed */
    public boolean stuns() {
        return (this.ways & STUNS) != 0;
    }

    /** finds the gap in the armour */
    public boolean pierces() {
        return (this.ways & PIERCES) != 0;
    }

    /** worth much more from behind */
    public boolean sneaks() {
        return (this.ways & SNEAKS) != 0;
    }

    /** steps back after the blow, to where only the own arm reaches */
    public boolean shy() {
        return (this.ways & SHY) != 0;
    }

    /** goes round the enemy between two blows */
    public boolean dances() {
        return (this.ways & DANCES) != 0;
    }

    public boolean shoots() {
        return (this.ways & SHOOTS) != 0;
    }

    public boolean thrown() {
        return (this.ways & THROWN) != 0;
    }

    public boolean casts() {
        return (this.ways & CASTS) != 0;
    }

    /** From some steps away, whatever it is. */
    public boolean far() {
        return (this.ways & (SHOOTS | THROWN | CASTS)) != 0;
    }

    private static final Map<Item, Arm> KNOWN = new ConcurrentHashMap<>();
    /** the first one that the name contains; in this order, as "sword" is in "longsword" */
    private static final Object[][] NAMES = {{"throwing_knife", KNIFE}, {"tomahawk", TOMAHAWK}, {"boomerang", TOMAHAWK}, {"javelin", JAVELIN}, {"dagger", DAGGER}, {"knife", DAGGER}, {"claw", DAGGER}, {"longsword", LONGSWORD}, {"greatsword", GREATSWORD},
            {"katana", KATANA}, {"saber", SABER}, {"rapier", RAPIER}, {"battle_hammer", HAMMER}, {"warhammer", WARHAMMER}, {"halberd", HALBERD}, {"pike", PIKE}, {"lance", PIKE}, {"battleaxe", BATTLEAXE}, {"mace", MACE}, {"club", MACE}, {"glaive", GLAIVE},
            {"quarterstaff", STAFF}, {"scythe", SCYTHE}, {"spear", SPEAR}, {"trident", SPEAR}, {"crossbow", CROSSBOW}, {"longbow", LONGBOW}, {"wand", WAND}, {"grimoire", WAND}, {"codex", WAND}, {"cestus", FISTS}, {"pickaxe", TOOL}, {"shovel", TOOL}, {"_hoe", TOOL}, {"_axe", AXE}, {"sword", SWORD},
            {"blade", SWORD}, {"hammer", HAMMER}, {"harpe", SABER}, {"axe", AXE}};

    public static Arm of(ItemStack stack) {
        return stack.isEmpty() ? FISTS : KNOWN.computeIfAbsent(stack.getItem(), Arm::find);
    }

    private static Arm find(Item item) {
        if (item instanceof Symbol || item instanceof Tome) return HOLY;
        if (item instanceof CrossbowItem) return CROSSBOW;
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (item instanceof BowItem) return path.contains("longbow") ? LONGBOW : BOW;
        if (item instanceof ShieldItem) return FISTS;
        for (Object[] name : NAMES) if (path.contains((String) name[0])) return (Arm) name[1];
        return FISTS;
    }

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
