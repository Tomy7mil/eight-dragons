package dragonrealms.realm;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** What a place lives from: it shows in what is built there, in what its people are good at, and in what they sell and need. It comes out of the seed and never changes. */
public enum Livelihood {
    FARMING, HERDING, LUMBER, MINING, CRAFT, TRADE, HUNTING, HOLY, ARMS, ARCANE;

    public static Livelihood of(Realm realm) {
        // since version 20 the land has a say in it, and it is written in the seed
        if (realm.seed() >>> 44 == 0xD20A5L) return values()[(int) (realm.seed() >>> 32 & 15) % values().length];
        Livelihood[] fit = fit(realm.race());
        return fit[(int) Math.floorMod(realm.seed() * 0x9E3779B97F4A7C15L >>> 33, (long) fit.length)];
    }

    /** what a lineage is good at; what it likes most may be there twice */
    public static Livelihood[] fit(dragonheroes.Race race) {
        return switch (race) {
            case HUMAN -> new Livelihood[]{FARMING, HERDING, TRADE, CRAFT, LUMBER, ARMS};
            case ELF -> new Livelihood[]{HUNTING, ARCANE, LUMBER, HOLY};
            case DWARF -> new Livelihood[]{MINING, MINING, CRAFT, ARMS};
            case ORC -> new Livelihood[]{ARMS, HUNTING, HERDING, LUMBER};
            case FELINE -> new Livelihood[]{TRADE, TRADE, CRAFT, HERDING};
            case TIEFLING -> new Livelihood[]{ARCANE, TRADE, CRAFT, HOLY};
            case FAE -> new Livelihood[]{ARCANE, FARMING, HOLY};
            case LYCAN -> new Livelihood[]{HUNTING, LUMBER, HERDING};
            case DRAGONBORN -> new Livelihood[]{ARMS, HOLY, MINING, CRAFT};
            case STONEKIN -> new Livelihood[]{MINING, CRAFT, HOLY};
            case REVENANT -> new Livelihood[]{HOLY, ARCANE, MINING};
            default -> new Livelihood[]{TRADE, HUNTING};
        };
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** What others buy from there: "iron and coal". */
    public MutableComponent goods() {
        return Component.translatable("livelihood.dragon_realms." + this.id() + ".goods");
    }

    public MutableComponent title() {
        return Component.translatable("livelihood.dragon_realms." + this.id());
    }
}
