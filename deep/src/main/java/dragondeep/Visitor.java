package dragondeep;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What is remembered of somebody who has been in the Echo.
 *
 * @param home   where the light is through which they came last
 * @param voices the shells that they have listened to
 * @param marks  what they have been told already or has happened to them once
 */
public record Visitor(Optional<BlockPos> home, List<Integer> voices, List<String> marks) {
    public static final Visitor NONE = new Visitor(Optional.empty(), List.of(), List.of());
    static final MapCodec<Visitor> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BlockPos.CODEC.optionalFieldOf("home").forGetter(Visitor::home), Codec.INT.listOf().optionalFieldOf("voices", List.of()).forGetter(Visitor::voices), Codec.STRING.listOf().optionalFieldOf("marks", List.of()).forGetter(Visitor::marks)).apply(i, Visitor::new));
    static final StreamCodec<ByteBuf, Visitor> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Visitor::home, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), Visitor::voices, ByteBufCodecs.stringUtf8(48).apply(ByteBufCodecs.list(64)), Visitor::marks, Visitor::new);

    public static Visitor of(Player player) {
        return player.getData(Content.VISITOR);
    }

    public boolean marked(String mark) {
        return this.marks.contains(mark);
    }

    /** @return whether it is the first time */
    public static boolean mark(Player player, String mark) {
        Visitor v = of(player);
        if (v.marked(mark)) return false;
        List<String> marks = new ArrayList<>(v.marks);
        marks.add(mark);
        player.setData(Content.VISITOR, new Visitor(v.home, v.voices, List.copyOf(marks)));
        return true;
    }

    /** @return whether it is the first time */
    static boolean heard(Player player, int voice) {
        Visitor v = of(player);
        if (v.voices.contains(voice)) return false;
        List<Integer> voices = new ArrayList<>(v.voices);
        voices.add(voice);
        player.setData(Content.VISITOR, new Visitor(v.home, List.copyOf(voices), v.marks));
        return true;
    }

    static void home(Player player, BlockPos at) {
        Visitor v = of(player);
        player.setData(Content.VISITOR, new Visitor(Optional.of(at.immutable()), v.voices, v.marks));
    }
}
