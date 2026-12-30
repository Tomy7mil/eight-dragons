package dragonheroes.tale;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Content;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How far a player is in the {@link Story}.
 *
 * @param state    see the constants
 * @param done     missions
 * @param aside    those left for later: they still count when they are done
 * @param told     chapters whose beginning has been told, and "end.x" for those whose end has
 * @param counts   of what is counted, by kind, from the first day on; and what was answered in some scenes
 * @param follow   what the player has chosen to do instead of the next thing of the story, or empty
 * @param together whether what the others achieve far away counts too
 * @param last     what was announced last
 * @param seen     places that have been visited: the kind of structure
 */
public record Tale(int state, List<String> done, List<String> aside, List<String> told, Map<String, Integer> counts, String follow, boolean together, String last, List<String> seen) {
    /** nobody has looked yet; it has been offered to somebody who was here before it; it goes on; it rests */
    public static final int NEW = 0, OFFERED = 1, ON = 2, RESTS = 3;
    public static final Tale NONE = new Tale(NEW, List.of(), List.of(), List.of(), Map.of(), "", true, "", List.of());

    private static final Codec<List<String>> STRINGS = Codec.STRING.listOf();
    public static final MapCodec<Tale> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("state").forGetter(Tale::state), STRINGS.optionalFieldOf("done", List.of()).forGetter(Tale::done), STRINGS.optionalFieldOf("aside", List.of()).forGetter(Tale::aside),
            STRINGS.optionalFieldOf("told", List.of()).forGetter(Tale::told), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counts", Map.of()).forGetter(Tale::counts), Codec.STRING.optionalFieldOf("follow", "").forGetter(Tale::follow),
            Codec.BOOL.optionalFieldOf("together", true).forGetter(Tale::together), Codec.STRING.optionalFieldOf("last", "").forGetter(Tale::last), STRINGS.optionalFieldOf("seen", List.of()).forGetter(Tale::seen)).apply(i, Tale::new));
    private static final StreamCodec<ByteBuf, List<String>> MANY = ByteBufCodecs.stringUtf8(96).apply(ByteBufCodecs.list(256));
    public static final StreamCodec<ByteBuf, Tale> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Tale::state, MANY, Tale::done, MANY, Tale::aside, MANY, Tale::told, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(96), ByteBufCodecs.VAR_INT, 256), Tale::counts,
            ByteBufCodecs.stringUtf8(96), Tale::follow, ByteBufCodecs.BOOL, Tale::together, ByteBufCodecs.stringUtf8(96), Tale::last, MANY, Tale::seen, Tale::new);

    public static Tale of(Player player) {
        return player.getData(Content.TALE);
    }

    static List<String> with(List<String> all, String one) {
        if (all.contains(one)) return all;
        List<String> more = new ArrayList<>(all);
        more.add(one);
        return List.copyOf(more);
    }

    static List<String> without(List<String> all, String one) {
        return all.contains(one) ? all.stream().filter(s -> !s.equals(one)).toList() : all;
    }

    Tale state(int state) {
        return new Tale(state, this.done, this.aside, this.told, this.counts, this.follow, this.together, this.last, this.seen);
    }

    Tale finished(String id) {
        return new Tale(this.state, with(this.done, id), without(this.aside, id), this.told, this.counts, this.follow.equals(id) ? "" : this.follow, this.together, this.last, this.seen);
    }

    Tale aside(List<String> aside) {
        return new Tale(this.state, this.done, List.copyOf(aside), this.told, this.counts, this.follow, this.together, this.last, this.seen);
    }

    Tale telling(String chapter) {
        return new Tale(this.state, this.done, this.aside, with(this.told, chapter), this.counts, this.follow, this.together, this.last, this.seen);
    }

    Tale count(String kind, int now) {
        Map<String, Integer> counts = new HashMap<>(this.counts);
        counts.put(kind, now);
        return new Tale(this.state, this.done, this.aside, this.told, Map.copyOf(counts), this.follow, this.together, this.last, this.seen);
    }

    Tale follow(String id) {
        return new Tale(this.state, this.done, id.isEmpty() ? this.aside : without(this.aside, id), this.told, this.counts, id, this.together, this.last, this.seen);
    }

    Tale together(boolean together) {
        return new Tale(this.state, this.done, this.aside, this.told, this.counts, this.follow, together, this.last, this.seen);
    }

    Tale last(String last) {
        return new Tale(this.state, this.done, this.aside, this.told, this.counts, this.follow, this.together, last, this.seen);
    }

    Tale been(String place) {
        return new Tale(this.state, this.done, this.aside, this.told, this.counts, this.follow, this.together, this.last, with(this.seen, place));
    }

    public int count(String kind) {
        return this.counts.getOrDefault(kind, 0);
    }
}
