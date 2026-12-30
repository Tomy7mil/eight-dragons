package dragonvoid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * What The Void has to do with somebody.
 *
 * @param open  all three locks are broken, and that has been noticed
 * @param due   game time at which it comes for them, 0 if it does not
 * @param falls how often it has thrown them out
 * @param won   how often they have closed it
 * @param from  where they were before it took them
 */
public record Fate(boolean open, long due, int falls, int won, Optional<GlobalPos> from, float yaw) {
    public static final Fate NONE = new Fate(false, 0, 0, 0, Optional.empty(), 0);
    static final MapCodec<Fate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.BOOL.optionalFieldOf("open", false).forGetter(Fate::open), Codec.LONG.optionalFieldOf("due", 0L).forGetter(Fate::due),
            Codec.INT.optionalFieldOf("falls", 0).forGetter(Fate::falls), Codec.INT.optionalFieldOf("won", 0).forGetter(Fate::won), GlobalPos.CODEC.optionalFieldOf("from").forGetter(Fate::from),
            Codec.FLOAT.optionalFieldOf("yaw", 0F).forGetter(Fate::yaw)).apply(i, Fate::new));

    public static Fate of(Player player) {
        return player.getData(Content.FATE);
    }

    static void set(ServerPlayer player, Fate fate) {
        player.setData(Content.FATE, fate);
    }

    Fate opened(long due) {
        return new Fate(true, due, this.falls, this.won, this.from, this.yaw);
    }

    Fate due(long due) {
        return new Fate(this.open, due, this.falls, this.won, this.from, this.yaw);
    }

    Fate left(GlobalPos from, float yaw) {
        return new Fate(this.open, 0, this.falls, this.won, Optional.of(from), yaw);
    }

    Fate fell() {
        return new Fate(this.open, 0, this.falls + 1, this.won, this.from, this.yaw);
    }

    Fate closed() {
        return new Fate(this.open, 0, this.falls, this.won + 1, this.from, this.yaw);
    }

    /** The three that held it back: which of them somebody has seen fall. */
    public static int locks(ServerPlayer player) {
        var kills = dragonheroes.Chronicle.of(player).kills();
        return (kills.getOrDefault("boss.zeus", 0) > 0 ? 1 : 0) | (kills.getOrDefault("boss.odin", 0) > 0 ? 2 : 0) | (kills.getOrDefault("boss.hondura", 0) > 0 ? 4 : 0);
    }
}
