package dragonrelics.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrelics.Tier;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What makes a piece of gear one of its kind; it stays with it when the smith gives it a better metal.
 *
 * @param legend only when legendary
 * @param house  armour, from epic on
 * @param name   which of the proper names it has, from epic on
 */
public record Temper(Tier tier, List<Vein> veins, Optional<Legend> legend, Optional<House> house, int name) {
    private static final float[] STRENGTH = {0.85F, 1, 1.15F, 1.3F};

    private static <T extends Enum<T>> Codec<T> named(Class<T> type) {
        return Codec.STRING.xmap(s -> Enum.valueOf(type, s.toUpperCase(Locale.ROOT)), e -> e.name().toLowerCase(Locale.ROOT));
    }

    private static <T extends Enum<T>> StreamCodec<ByteBuf, T> numbered(T[] values) {
        return ByteBufCodecs.VAR_INT.map(i -> values[Math.floorMod(i, values.length)], Enum::ordinal);
    }

    public static final Codec<Temper> CODEC = RecordCodecBuilder.create(i -> i.group(named(Tier.class).fieldOf("tier").forGetter(Temper::tier), Vein.CODEC.listOf().fieldOf("veins").forGetter(Temper::veins), named(Legend.class).optionalFieldOf("legend").forGetter(Temper::legend),
            named(House.class).optionalFieldOf("house").forGetter(Temper::house), Codec.INT.optionalFieldOf("name", 0).forGetter(Temper::name)).apply(i, Temper::new));
    public static final StreamCodec<ByteBuf, Temper> STREAM_CODEC = StreamCodec.composite(numbered(Tier.values()), Temper::tier, Vein.STREAM_CODEC.apply(ByteBufCodecs.list(16)), Temper::veins, ByteBufCodecs.optional(numbered(Legend.values())), Temper::legend,
            ByteBufCodecs.optional(numbered(House.values())), Temper::house, ByteBufCodecs.VAR_INT, Temper::name, Temper::new);

    public float strength() {
        return STRENGTH[this.tier.ordinal()];
    }

    public float sum(Vein.Kind kind) {
        float sum = 0;
        for (Vein vein : this.veins) if (vein.kind() == kind) sum += vein.amount(this.strength());
        return sum;
    }
}
