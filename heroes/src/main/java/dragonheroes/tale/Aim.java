package dragonheroes.tale;

import dragonheroes.DragonHeroes;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Where the mission of now leads to, for the arrow of the player.
 *
 * @param mission whose it is
 * @param place   the world in which it is; its name, if it has one of its own
 */
public record Aim(String mission, int state, BlockPos at, String place, String name) implements CustomPacketPayload {
    /** there is nowhere to go; it is being looked for; there it is; nobody knows of one; it is in another world; somebody is on the way; or will be when it is day */
    public static final int NONE = 0, LOOKING = 1, FOUND = 2, NOWHERE = 3, ELSEWHERE = 4, COMING = 5, BY_DAY = 6, OFF = 7;
    public static final Aim NOTHING = new Aim("", NONE, BlockPos.ZERO, "", "");
    public static final Type<Aim> TYPE = new Type<>(DragonHeroes.id("tale_aim"));
    public static final StreamCodec<ByteBuf, Aim> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(96), Aim::mission, ByteBufCodecs.VAR_INT, Aim::state, BlockPos.STREAM_CODEC, Aim::at, ByteBufCodecs.stringUtf8(128), Aim::place, ByteBufCodecs.stringUtf8(256), Aim::name, Aim::new);

    @Override
    public Type<Aim> type() {
        return TYPE;
    }
}
