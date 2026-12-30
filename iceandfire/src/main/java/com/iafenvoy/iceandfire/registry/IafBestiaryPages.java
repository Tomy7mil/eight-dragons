package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.BestiaryPage;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

/**
 * The chapters, in the order of the index: two in a row, ten on each of its pages, so that every dragon has its eggs beside it.
 * Those that are open are in every bestiary from the beginning, also in those of old worlds; the others have to be found.
 */
public final class IafBestiaryPages {
    public static final BestiaryPage INTRODUCTION = open("introduction", 2);
    /** where every egg hatches, at one look */
    public static final BestiaryPage DRAGON_EGGS = open("dragoneggs", 2);
    public static final BestiaryPage FIRE_DRAGON = register("firedragon", 5);
    public static final BestiaryPage FIRE_DRAGON_EGG = open("firedragonegg", 1);
    public static final BestiaryPage ICE_DRAGON = register("icedragon", 5);
    public static final BestiaryPage ICE_DRAGON_EGG = open("icedragonegg", 1);
    public static final BestiaryPage LIGHTNING_DRAGON = register("lightningdragon", 6);
    public static final BestiaryPage LIGHTNING_DRAGON_EGG = open("lightningdragonegg", 1);
    public static final BestiaryPage WATER_DRAGON = register("waterdragon", 3);
    public static final BestiaryPage WATER_DRAGON_EGG = open("waterdragonegg", 1);
    public static final BestiaryPage PLANT_DRAGON = register("plantdragon", 3);
    public static final BestiaryPage PLANT_DRAGON_EGG = open("plantdragonegg", 1);
    public static final BestiaryPage EARTH_DRAGON = register("earthdragon", 3);
    public static final BestiaryPage EARTH_DRAGON_EGG = open("earthdragonegg", 1);
    public static final BestiaryPage WIND_DRAGON = register("winddragon", 3);
    public static final BestiaryPage WIND_DRAGON_EGG = open("winddragonegg", 1);
    /** what no cave tells: these dragons live nowhere in the wild */
    public static final BestiaryPage ARCANE_DRAGON = register("arcanedragon", 3);
    public static final BestiaryPage ARCANE_DRAGON_EGG = open("arcanedragonegg", 1);
    public static final BestiaryPage TAMED_DRAGONS = open("tameddragons", 3);
    public static final BestiaryPage MATERIALS = register("materials", 2);
    public static final BestiaryPage ELEMENTS = register("elements", 1);
    public static final BestiaryPage MAUSOLEUMS = register("mausoleums", 2);
    public static final BestiaryPage ALCHEMY = register("alchemy", 1);
    public static final BestiaryPage DRAGON_FORGE = register("dragonforge", 3);
    public static final BestiaryPage HIPPOGRYPH = register("hippogryph", 1);
    public static final BestiaryPage GORGON = register("gorgon", 1);
    public static final BestiaryPage PIXIE = register("pixie", 1);
    public static final BestiaryPage CYCLOPS = register("cyclops", 2);
    public static final BestiaryPage SIREN = register("siren", 2);
    public static final BestiaryPage HIPPOCAMPUS = register("hippocampus", 2);
    public static final BestiaryPage DEATHWORM = register("deathworm", 3);
    public static final BestiaryPage COCKATRICE = register("cockatrice", 2);
    public static final BestiaryPage STYMPHALIAN_BIRD = register("stymphalianbird", 1);
    public static final BestiaryPage TROLL = register("troll", 2);
    public static final BestiaryPage AMPHITHERE = register("amphithere", 2);
    public static final BestiaryPage SEA_SERPENT = register("seaserpent", 2);
    public static final BestiaryPage DREAD_MOBS = register("dread_mobs", 1);
    public static final BestiaryPage GHOST = register("ghost", 1);

    private static BestiaryPage register(String name, int page) {
        return register(new BestiaryPage(name, page));
    }

    private static BestiaryPage open(String name, int page) {
        return register(new BestiaryPage(name, page, true));
    }

    private static BestiaryPage register(BestiaryPage page) {
        return Registry.register(IafRegistries.BESTIARY_PAGE, Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, page.name()), page);
    }

    public static void init() {
    }
}
