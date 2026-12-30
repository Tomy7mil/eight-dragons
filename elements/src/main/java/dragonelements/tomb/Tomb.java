package dragonelements.tomb;

import com.mojang.serialization.Codec;
import dragonelements.tomb.draw.Designs;
import dragonelements.tomb.draw.Dice;
import dragonelements.tomb.draw.Sketch;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.function.LongFunction;

/**
 * The mausoleum of an element: how it is drawn, what ground it needs, and who keeps it. The guards come out of cages, as the dread
 * does in the mausoleum of ice, and as strong on average (measured: life, blow and armour): weak ones, strong ones, and now and then somebody who leads them.
 */
public enum Tomb implements StringRepresentable {
    FIRE(Designs::fire, Place.LAND, 13, 0, 19, "minecraft:polished_blackstone_brick_stairs", "minecraft:blackstone",
            "dragon_dungeons:forge_imp", 20, "olympus_wrath:empusa", 25, "minecraft:magma_cube", 10, "dragon_dungeons:living_armor", 25, "dragon_dungeons:slag_golem", 15, "dragon_dungeons:rogue_mage", 5),
    LIGHTNING(Designs::lightning, Place.LAND, 10, 0, 17, "minecraft:tuff_brick_stairs", "minecraft:tuff_bricks",
            "dragon_dungeons:bone_guard", 30, "dragon_dungeons:watcher", 20, "dragon_dungeons:gargoyle", 20, "dragon_dungeons:living_armor", 15, "olympus_wrath:automaton", 10, "dragon_dungeons:rogue_mage", 5),
    WATER(Designs::water, Place.SEA, 0, 0, 0, "minecraft:dark_prismarine_stairs", "minecraft:prismarine_bricks",
            "minecraft:drowned", 15, "trident", 15, "dragon_dungeons:abyssal_guard", 35, "olympus_wrath:hel_draugr", 30, "dragon_dungeons:necromancer", 5),
    PLANT(Designs::plant, Place.LAND, 11, 0, 17, "minecraft:mossy_stone_brick_stairs", "minecraft:mossy_cobblestone",
            "dragon_dungeons:thornling", 10, "minecraft:bogged", 15, "olympus_wrath:spiderling", 5, "olympus_wrath:satyr", 25, "dragon_dungeons:gargoyle", 20, "dragon_dungeons:living_armor", 20, "dragon_dungeons:root_shaman", 5),
    EARTH(Designs::earth, Place.LAND, 10, 14, 16, "minecraft:mud_brick_stairs", "minecraft:mud_bricks",
            "minecraft:husk", 15, "dragon_dungeons:scorpion", 25, "dragon_dungeons:royal_mummy", 20, "dragon_dungeons:gargoyle", 15, "dragon_dungeons:living_armor", 20, "dragon_dungeons:necromancer", 5),
    WIND(Designs::wind, Place.LAND, 16, 0, 18, "minecraft:diorite_stairs", "minecraft:polished_diorite",
            "olympus_wrath:harpy", 30, "olympus_wrath:hoplite", 20, "dragon_dungeons:gargoyle", 20, "olympus_wrath:einheri", 15, "dragon_dungeons:living_armor", 10, "dragon_dungeons:rogue_mage", 5),
    ARCANE(Designs::arcane, Place.END, 14, 0, 18, "minecraft:purpur_stairs", "minecraft:end_stone_bricks",
            "olympus_wrath:shade", 20, "dragon_dungeons:watcher", 15, "dragon_dungeons:void_stalker", 25, "dragon_dungeons:living_armor", 30, "dragon_dungeons:rogue_mage", 10);

    /** somebody drowned who holds a trident */
    static final String TRIDENT = "trident";
    public static final Codec<Tomb> CODEC = StringRepresentable.fromEnum(Tomb::values);

    enum Place {
        LAND, SEA, END
    }

    private final LongFunction<Sketch> design;
    final Place place;
    /** how much higher the highest ground under it may be than the lowest */
    final int slope;
    /** where one comes in from: the middle of the way, and how far from the centre it begins. It looks to the south, but for the pit, whose steps begin in the east */
    final int side, front;
    final String stairs, step;
    private final Object[] guards;

    Tomb(LongFunction<Sketch> design, Place place, int slope, int side, int front, String stairs, String step, Object... guards) {
        this.design = design;
        this.place = place;
        this.slope = slope;
        this.side = side;
        this.front = front;
        this.stairs = stairs;
        this.step = step;
        this.guards = guards;
    }

    public Sketch draw(long seed) {
        return this.design.apply(seed);
    }

    /** as far as a drawing of it reaches: around, down and up */
    int radius() {
        return switch (this) {
            case WATER -> 17;
            case FIRE, ARCANE -> 19;
            default -> 18;
        };
    }

    int down() {
        return switch (this) {
            case FIRE -> 4;
            case WIND -> 5;
            case ARCANE -> 6;
            case EARTH -> 13;
            case WATER -> 21;
            default -> 11;
        };
    }

    int up() {
        return switch (this) {
            case EARTH -> 8;
            case WATER -> 11;
            case FIRE -> 20;
            case LIGHTNING -> 23;
            case PLANT -> 27;
            case ARCANE -> 31;
            case WIND -> 33;
        };
    }

    public String guard(Dice dice) {
        int all = 0;
        for (int i = 1; i < this.guards.length; i += 2) all += (Integer) this.guards[i];
        int at = dice.below(all);
        for (int i = 0; i < this.guards.length; i += 2) if ((at -= (Integer) this.guards[i + 1]) < 0) return (String) this.guards[i];
        throw new IllegalStateException();
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
