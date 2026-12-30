package dragonpacks;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;

/**
 * A kind of pack.
 *
 * @param rows     of nine slots
 * @param upgrades slots for them
 * @param dye      colour of the leather that can be dyed, 0 if none can
 * @param element  whose scales it is made of, or null
 * @param special  found instead of crafted, with a trait of its own
 */
public record Pack(String id, int rows, int upgrades, Rarity rarity, boolean fireproof, int dye, String element, boolean special) {
    public static final List<Pack> ALL = new ArrayList<>();
    public static final List<String> ELEMENTS = List.of("fire", "ice", "lightning", "water", "plant", "earth", "wind", "arcane");
    /** what glows on the pack of the titans, by the element of the scales that it was made of */
    public static final int[] GLOWS = {0xFF7A1E, 0x7FE0FF, 0xB37CFF, 0x2FA8FF, 0x7FE048, 0xF0A03C, 0xBFF5E8, 0xD070FF};

    public static final Pack SATCHEL = tier("satchel", 2, 1, Rarity.COMMON, false, 0x9A4A2A),
            ADVENTURER = tier("adventurer_pack", 3, 2, Rarity.COMMON, false, 0x3F6E4A),
            EXPLORER = tier("explorer_pack", 4, 3, Rarity.UNCOMMON, false, 0x2F5D8C);
    public static final List<Pack> DRAGON = ELEMENTS.stream().map(e -> add(new Pack("dragon_pack_" + e, 5, 3, Rarity.RARE, true, 0, e, false))).toList();
    /** its colour is that of the runes, which come from the element */
    public static final Pack TITAN = tier("titan_pack", 6, 4, Rarity.EPIC, true, GLOWS[0]);
    public static final Pack MIMIC = special("mimic_pack", 4, 2, Rarity.RARE, false), DWARVEN = special("dwarven_pack", 5, 3, Rarity.RARE, true), HERBALIST = special("herbalist_basket", 3, 2, Rarity.UNCOMMON, false),
            QUIVER = special("quiver_pack", 4, 2, Rarity.RARE, false), ALCHEMIST = special("alchemist_rack", 4, 2, Rarity.RARE, false), VOID = special("void_pack", 6, 3, Rarity.EPIC, true);

    private static Pack add(Pack pack) {
        ALL.add(pack);
        return pack;
    }

    private static Pack tier(String id, int rows, int upgrades, Rarity rarity, boolean fireproof, int dye) {
        return add(new Pack(id, rows, upgrades, rarity, fireproof, dye, null, false));
    }

    private static Pack special(String id, int rows, int upgrades, Rarity rarity, boolean fireproof) {
        return add(new Pack(id, rows, upgrades, rarity, fireproof, 0, null, true));
    }

    public int slots() {
        return this.rows * 9;
    }

    /** Dyes only change the leather of the first ones. */
    public boolean dyeable() {
        return this.dye != 0 && this != TITAN;
    }

    public ChatFormatting color() {
        return this.special ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD;
    }
}
