package dragonaether;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What is remembered of somebody who has been in the Aether.
 *
 * @param home  where the light is through which they came last
 * @param marks what they have been told already or has happened to them once
 */
public record Traveller(Optional<BlockPos> home, List<String> marks) {
    public static final Traveller NONE = new Traveller(Optional.empty(), List.of());
    static final MapCodec<Traveller> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BlockPos.CODEC.optionalFieldOf("home").forGetter(Traveller::home), Codec.STRING.listOf().optionalFieldOf("marks", List.of()).forGetter(Traveller::marks)).apply(i, Traveller::new));

    public static Traveller of(Player player) {
        return player.getData(Content.TRAVELLER);
    }

    public boolean marked(String mark) {
        return this.marks.contains(mark);
    }

    /** @return whether it is the first time */
    public static boolean mark(Player player, String mark) {
        Traveller t = of(player);
        if (t.marked(mark)) return false;
        List<String> marks = new ArrayList<>(t.marks);
        marks.add(mark);
        player.setData(Content.TRAVELLER, new Traveller(t.home, List.copyOf(marks)));
        return true;
    }

    public static void home(Player player, BlockPos at) {
        player.setData(Content.TRAVELLER, new Traveller(Optional.of(at.immutable()), of(player).marks));
    }
}
