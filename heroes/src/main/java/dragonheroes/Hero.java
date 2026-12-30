package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Who a player is. Everybody around knows it.
 *
 * @param born     whether the lineage has been chosen; until then nothing of this counts
 * @param vocation name of a path of the skill tree, or empty
 * @param stats    points bought for every {@link Stat}, on top of what the vocation starts with
 * @param title    the one shown under the name, or empty
 */
public record Hero(boolean born, Look look, String vocation, List<Integer> stats, int runes, String title) {
    public static final Hero UNBORN = new Hero(false, Look.NONE, "", List.of(), 0, "");
    public static final MapCodec<Hero> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.fieldOf("born").forGetter(Hero::born), Look.CODEC.fieldOf("look").forGetter(Hero::look), Codec.STRING.optionalFieldOf("vocation", "").forGetter(Hero::vocation),
            Codec.INT.listOf().optionalFieldOf("stats", List.of()).forGetter(Hero::stats), Codec.INT.optionalFieldOf("runes", 0).forGetter(Hero::runes),
            Codec.STRING.optionalFieldOf("title", "").forGetter(Hero::title)).apply(i, Hero::new));
    public static final StreamCodec<ByteBuf, Hero> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Hero::born, Look.STREAM_CODEC, Hero::look, ByteBufCodecs.stringUtf8(64), Hero::vocation,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(32)), Hero::stats, ByteBufCodecs.VAR_INT, Hero::runes, ByteBufCodecs.stringUtf8(64), Hero::title, Hero::new);

    public static Hero of(Player player) {
        return player.getData(Content.HERO);
    }

    public int bought(int stat) {
        return stat < this.stats.size() ? this.stats.get(stat) : 0;
    }

    /** One more point of a stat. */
    public Hero with(int stat, int points) {
        List<Integer> stats = new ArrayList<>(this.stats);
        while (stats.size() <= stat) stats.add(0);
        stats.set(stat, points);
        return new Hero(this.born, this.look, this.vocation, List.copyOf(stats), this.runes, this.title);
    }

    public Hero withRunes(int runes) {
        return new Hero(this.born, this.look, this.vocation, this.stats, Math.max(0, runes), this.title);
    }

    public Hero withLook(Look look) {
        return new Hero(this.born, look, this.vocation, this.stats, this.runes, this.title);
    }

    public Hero withTitle(String title) {
        return new Hero(this.born, this.look, this.vocation, this.stats, this.runes, title);
    }
}
