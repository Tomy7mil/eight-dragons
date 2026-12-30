package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * The blood of two lineages. With the same one twice it is pure; else it is that of a chimera, who has some traits of each.
 *
 * @param seed decides which ones, so that the same chimera always looks the same
 */
public record Mix(Race a, Race b, long seed) {
    public static final Codec<Mix> CODEC = RecordCodecBuilder.create(i -> i.group(Look.RACE.fieldOf("a").forGetter(Mix::a), Look.RACE.fieldOf("b").forGetter(Mix::b), Codec.LONG.optionalFieldOf("seed", 0L).forGetter(Mix::seed)).apply(i, Mix::new));
    public static final StreamCodec<ByteBuf, Mix> STREAM_CODEC = StreamCodec.composite(Look.RACE_STREAM, Mix::a, Look.RACE_STREAM, Mix::b, ByteBufCodecs.VAR_LONG, Mix::seed, Mix::new);

    /** What of a body may come from one lineage or the other. */
    public enum Trait {
        EARS, HEAD, BODY, WINGS, TAIL, ARMS,
        /** the hide itself: scales, fur, stone... */
        HIDE
    }

    public static Mix pure(Race race) {
        return new Mix(race, race, 0);
    }

    public boolean chimera() {
        return this.a != this.b;
    }

    public MutableComponent title() {
        return this.chimera() ? Component.translatable("race." + DragonHeroes.ID + ".chimera", this.a.title(), this.b.title()) : this.a.title();
    }

    /** From which of the two each trait comes: they take turns in an order of its own, so that both always show. */
    public Map<Trait, Race> parts() {
        Map<Trait, Race> parts = new EnumMap<>(Trait.class);
        Random dice = new Random(this.seed * 0x9E3779B97F4A7C15L + 41);
        boolean first = dice.nextBoolean();
        java.util.List<Trait> order = new java.util.ArrayList<>(java.util.List.of(Trait.values()));
        java.util.Collections.shuffle(order, dice);
        boolean human = this.a == Race.HUMAN || this.b == Race.HUMAN;
        int told = 0;
        for (Trait trait : order) {
            boolean ha = has(this.a, trait), hb = has(this.b, trait);
            // what only one of them has goes to it
            Race from = ha == hb ? first ? this.a : this.b : ha ? this.a : this.b;
            if (ha == hb && ha) first = !first;
            // humans have nothing of their own to show, so the other one shows less: its ears, its horns or its tail, but seldom its hide
            if (human && ha != hb) {
                boolean tells = trait == Trait.EARS || trait == Trait.HEAD || trait == Trait.WINGS || trait == Trait.TAIL;
                if (tells ? told++ > 1 : dice.nextInt(3) > 0) from = Race.HUMAN;
            }
            parts.put(trait, from);
        }
        return parts;
    }

    /** Whether something of that lineage can be told by this trait. */
    public static boolean has(Race race, Trait trait) {
        return switch (trait) {
            case EARS -> switch (race) {
                case ELF, ORC, FELINE, LYCAN, TIEFLING, TRITON, FAE -> true;
                default -> false;
            };
            case HEAD -> race != Race.HUMAN && race != Race.ELF && race != Race.FELINE && race != Race.LYCAN;
            case BODY -> race == Race.LYCAN || race == Race.REVENANT || race == Race.STONEKIN || race == Race.TRITON;
            case WINGS -> race == Race.FAE;
            case TAIL -> race == Race.DRAGONBORN || race == Race.FELINE || race == Race.LYCAN || race == Race.TIEFLING || race == Race.TRITON;
            case ARMS -> race == Race.STONEKIN || race == Race.TRITON || race == Race.LYCAN;
            case HIDE -> race != Race.HUMAN && race != Race.DWARF && race != Race.FAE;
        };
    }

    /** The colour of the skin: of one of them with a good part of the other, never a grey half and half. */
    public int blend(int ofA, int ofB) {
        float t = 0.22F + (new Random(this.seed * 31 + 7).nextInt(4)) * 0.07F;
        if (this.parts().get(Trait.HIDE) == this.b) t = 1 - t;
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((ofA >> s & 255) * (1 - t) + (ofB >> s & 255) * t) << s;
        return out;
    }

    /** What the second lineage would look like alone: its shape and colours come from the seed. */
    public Look second() {
        Random dice = new Random(this.seed * 17 + 5);
        return new Look(this.b, dice.nextInt(Race.SHAPES), dice.nextInt(this.b.mains.length), dice.nextInt(this.b.accents.length));
    }

    /**
     * The blood of a child: that of the mother, that of the father, or both.
     *
     * @param chimera how often it is both, from 0 to 1, when the parents are not of the same lineage
     */
    public static Mix child(Mix mother, Mix father, float chimera, RandomSource dice) {
        Race a = dice.nextBoolean() ? mother.a : mother.b, b = dice.nextBoolean() ? father.a : father.b;
        long seed = dice.nextLong() | 1;
        if (a == b) return new Mix(a, a, seed);
        if (dice.nextFloat() < chimera) return dice.nextBoolean() ? new Mix(a, b, seed) : new Mix(b, a, seed);
        Race one = dice.nextBoolean() ? a : b;
        return new Mix(one, one, seed);
    }

    public static Mix child(Mix mother, Mix father, RandomSource dice) {
        return child(mother, father, 0.5F, dice);
    }
}
