package dragonrelics;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;

/**
 * What the relics of a player show to everybody around besides the relics themselves.
 *
 * @param souls  caught by the lantern
 * @param swords called by the crown of dread
 * @param flags  see the constants
 */
public record Aura(int souls, int swords, int flags) {
    public static final int BUBBLE = 1, CHARGED = 2, FRENZY = 4, STONE = 8, BREATHING = 16, SHADOW = 32;
    public static final Aura NONE = new Aura(0, 0, 0);
    public static final StreamCodec<ByteBuf, Aura> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aura::souls, ByteBufCodecs.VAR_INT, Aura::swords, ByteBufCodecs.VAR_INT, Aura::flags, Aura::new);

    public boolean has(int flag) {
        return (this.flags & flag) != 0;
    }

    public static void show(LivingEntity player, Aura aura) {
        if (!player.getData(ModContent.AURA).equals(aura)) player.setData(ModContent.AURA, aura);
    }
}
