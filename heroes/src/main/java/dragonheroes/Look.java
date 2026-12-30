package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * What a lineage looks like on one player.
 *
 * @param main   and accent: places in the palettes of the race
 * @param mix    the blood of a chimera, whose first lineage is the race, or null for a pure one
 * @param figure the shape of the body under the skin: one of dragonheroes.client.body.Figures, 0 for that of the game
 */
public record Look(Race race, int shape, int main, int accent, @Nullable Mix mix, int figure) {
    public static final Codec<Race> RACE = Codec.STRING.xmap(s -> Race.byId(s) == null ? Race.HUMAN : Race.byId(s), Race::id);
    public static final StreamCodec<ByteBuf, Race> RACE_STREAM = ByteBufCodecs.VAR_INT.map(i -> Race.values()[Math.floorMod(i, Race.values().length)], Race::ordinal);
    public static final Look NONE = new Look(Race.HUMAN, 0, 0, 0);
    /** how many shapes of the body there are to choose from */
    public static final int FIGURES = 5;
    public static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(
            RACE.fieldOf("race").forGetter(Look::race),
            Codec.INT.optionalFieldOf("shape", 0).forGetter(Look::shape),
            Codec.INT.optionalFieldOf("main", 0).forGetter(Look::main),
            Codec.INT.optionalFieldOf("accent", 0).forGetter(Look::accent),
            Mix.CODEC.optionalFieldOf("mix").forGetter(l -> Optional.ofNullable(l.mix)),
            Codec.INT.optionalFieldOf("figure", 0).forGetter(Look::figure)).apply(i, (race, shape, main, accent, mix, figure) -> new Look(race, shape, main, accent, mix.orElse(null), figure)));
    public static final StreamCodec<ByteBuf, Look> STREAM_CODEC = StreamCodec.composite(RACE_STREAM, Look::race, ByteBufCodecs.VAR_INT, Look::shape, ByteBufCodecs.VAR_INT, Look::main, ByteBufCodecs.VAR_INT, Look::accent,
            ByteBufCodecs.optional(Mix.STREAM_CODEC), l -> Optional.ofNullable(l.mix), ByteBufCodecs.VAR_INT, Look::figure, (race, shape, main, accent, mix, figure) -> new Look(race, shape, main, accent, mix.orElse(null), figure));

    public Look(Race race, int shape, int main, int accent) {
        this(race, shape, main, accent, null, 0);
    }

    public Look {
        shape = Math.floorMod(shape, Race.SHAPES);
        main = Math.floorMod(main, race.mains.length);
        accent = Math.floorMod(accent, race.accents.length);
        if (mix != null && (mix.a() != race || !mix.chimera())) mix = null;
        figure = Math.floorMod(figure, FIGURES);
    }

    /** The same body and blood with other details. */
    public Look with(int shape, int main, int accent) {
        return new Look(this.race, shape, main, accent, this.mix, this.figure);
    }

    public Look with(@Nullable Mix mix) {
        return new Look(this.race, this.shape, this.main, this.accent, mix, this.figure);
    }

    public Look withFigure(int figure) {
        return new Look(this.race, this.shape, this.main, this.accent, this.mix, figure);
    }

    /** The blood, pure or not. */
    public Mix blood() {
        return this.mix == null ? Mix.pure(this.race) : this.mix;
    }

    public int mainColor() {
        int own = this.race.mains[this.main];
        if (this.mix == null || !Mix.has(this.mix.b(), Mix.Trait.HIDE)) return own;
        int other = this.mix.second().mainColor();
        // the main colour of humans, dwarves and the small folk is that of their cloaks, beards and wings: it does not mix with a skin
        return Mix.has(this.race, Mix.Trait.HIDE) ? this.mix.blend(own, other) : other;
    }

    /** That of its own lineage alone. */
    public int ownColor() {
        return this.race.mains[this.main];
    }

    public int accentColor() {
        return this.race.accents[this.accent];
    }
}
