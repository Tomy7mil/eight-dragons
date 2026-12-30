package dragonarsenal;

import com.iafenvoy.iceandfire.element.DragonElement;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A set of clothes. The light ones give less protection than the plate of their time, and make whoever wears them quicker; those of the archers protect as much as the light ones,
 * and are good for the bow instead; those of mages are of the same worth, but full of mana.
 *
 * @param line     which way of fighting it is made for
 * @param tier     1 as good as leather, 2 as iron, 3 as diamond, 4 out of the scales of a dragon, 5 out of dragonsteel: the light one of each is about two thirds of the heavy one
 * @param material the material of the game that it is made of, or null
 * @param element  of the dragon that it was, or null
 * @param armor    boots, leggings, chestplate, helmet
 * @param quick    what one piece adds: on foot for the light ones, to the drawing of a bow for the archers
 * @param strong   what one piece adds: to the pace of the blows for the light ones, to the arrows for the archers
 */
public record Suit(String id, Line line, int tier, @Nullable String material, @Nullable DragonElement element, int[] armor, float toughness, float knockback, int durability, int enchanting, double quick, double strong) {
    public enum Line {
        LIGHT, ARCHER, MAGE
    }

    /** what the materials of the game are worth, for the light armour and for that of the archers */
    private record Matter(String id, int tier, int[] armor, float toughness, float knockback, int durability, int enchanting, double pace, double haste, double draw, double power) {
    }

    private static final List<Matter> MATTERS = List.of(new Matter("leather", 1, new int[]{1, 2, 2, 1}, 0, 0, 7, 18, 0.0125, 0.015, 0.02, 0.015),
            new Matter("copper", 1, new int[]{1, 2, 3, 2}, 0, 0, 11, 12, 0.0125, 0.0175, 0.02, 0.02), new Matter("iron", 2, new int[]{1, 4, 5, 2}, 0, 0, 15, 15, 0.015, 0.02, 0.025, 0.025),
            new Matter("gold", 2, new int[]{1, 3, 3, 2}, 0, 0, 9, 27, 0.02, 0.035, 0.045, 0.02), new Matter("diamond", 3, new int[]{2, 5, 6, 3}, 1, 0, 28, 14, 0.02, 0.03, 0.035, 0.035),
            new Matter("netherite", 3, new int[]{3, 5, 6, 3}, 2, 0.05F, 34, 17, 0.0225, 0.035, 0.04, 0.04), new Matter("aetherite", 3, new int[]{3, 5, 6, 3}, 2, 0.05F, 34, 17, 0.0225, 0.035, 0.04, 0.04));
    public static final List<Suit> ALL = new ArrayList<>();
    public static final Suit SORCERER;

    static {
        // the light ones of iron and of diamond keep the names that they were born with, so that nobody loses theirs
        for (Matter m : MATTERS) add(new Suit(m.id.equals("iron") ? "scout" : m.id.equals("diamond") ? "shade" : m.id + "_light", Line.LIGHT, m.tier, m.id, null, m.armor, m.toughness, m.knockback, m.durability, m.enchanting, m.pace, m.haste));
        for (DragonElement e : DragonElement.values()) add(new Suit(e.id() + "_hide", Line.LIGHT, 4, null, e, new int[]{3, 6, 7, 3}, 1.5F, 0, 36, 16, 0.025, 0.04));
        for (DragonElement e : DragonElement.values()) add(new Suit(e.id() + "_mail", Line.LIGHT, 5, null, e, new int[]{4, 7, 9, 5}, 3, 0, 52, 18, 0.03, 0.05));
        for (Matter m : MATTERS) add(new Suit(m.id + "_archer", Line.ARCHER, m.tier, m.id, null, m.armor, m.toughness, m.knockback, m.durability, m.enchanting, m.draw, m.power));
        for (DragonElement e : DragonElement.values()) add(new Suit(e.id() + "_archer_hide", Line.ARCHER, 4, null, e, new int[]{3, 6, 7, 3}, 1.5F, 0, 36, 16, 0.045, 0.045));
        for (DragonElement e : DragonElement.values()) add(new Suit(e.id() + "_archer_mail", Line.ARCHER, 5, null, e, new int[]{4, 7, 9, 5}, 3, 0, 52, 18, 0.055, 0.055));
        SORCERER = add(new Suit("sorcerer", Line.MAGE, 3, null, null, new int[]{2, 4, 6, 2}, 0.5F, 0, 24, 25, 0, 0));
        for (DragonElement e : DragonElement.values()) add(new Suit(e.id() + "_archmage", Line.MAGE, 5, null, e, new int[]{4, 7, 8, 4}, 2.5F, 0, 48, 28, 0, 0));
    }

    private static Suit add(Suit suit) {
        ALL.add(suit);
        return suit;
    }

    public static Suit of(String id) {
        return ALL.stream().filter(s -> s.id.equals(id)).findFirst().orElseThrow();
    }

    /** the name of the model and of its picture: those of one kind have the same shape */
    public String look() {
        if (this.material != null) return "suit_" + this.line.name().toLowerCase(java.util.Locale.ROOT) + "_" + this.material;
        return "suit_" + (this.element == null ? this.id : this.id.substring(this.element.id().length() + 1) + "_" + this.element.id());
    }

    public boolean steel() {
        return this.tier == 5;
    }

    /** neither fire nor lava takes it away when it falls */
    public boolean fireproof() {
        return this.steel() || "netherite".equals(this.material) || "aetherite".equals(this.material);
    }
}
