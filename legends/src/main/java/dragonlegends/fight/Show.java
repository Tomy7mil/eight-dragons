package dragonlegends.fight;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What the clients have to know: the phase, the pose and since when, in the time of the world. */
public record Show(int phase, Pose pose, int since, int length) {
    public static final Show CALM = new Show(1, Pose.NONE, 0, 0);
    public static final StreamCodec<ByteBuf, Show> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Show::phase, ByteBufCodecs.VAR_INT.map(i -> Pose.values()[i], Pose::ordinal), Show::pose, ByteBufCodecs.INT, Show::since, ByteBufCodecs.VAR_INT, Show::length, Show::new);
}
