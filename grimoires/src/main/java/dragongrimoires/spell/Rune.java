package dragongrimoires.spell;

import com.mojang.serialization.Codec;
import dragongrimoires.DragonGrimoires;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** What makes a scroll different from the plain spell. */
public enum Rune implements StringRepresentable {
    /** the spell comes out twice, or three times, every copy a little weaker */
    TWIN(1.4F, 0x7FE8FF), TRIPLE(1.8F, 0x59B8FF),
    MIGHTY(1.15F, 0xFF6A4C), LASTING(1.25F, 0xB48CFF), VAST(1.2F, 0xFFC04C),
    SWIFT(1, 0xF4F07A), THRIFTY(0.6F, 0x5C9CFF), READY(1, 0x6CF0B4),
    /** comes back by itself a moment later */
    ECHO(1.25F, 0xE8E4FF),
    VAMPIRIC(1.1F, 0xD8284C);

    public static final Codec<Rune> CODEC = StringRepresentable.fromEnum(Rune::values);
    public static final StreamCodec<ByteBuf, Rune> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[i], Rune::ordinal);

    final float mana;
    public final int color;

    Rune(float mana, int color) {
        this.mana = mana;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("rune." + DragonGrimoires.ID + "." + this.getSerializedName()).withColor(this.color);
    }

    public MutableComponent description() {
        return Component.translatable("rune." + DragonGrimoires.ID + "." + this.getSerializedName() + ".desc");
    }

    boolean clashes(Rune other) {
        return this == other || this == TWIN && other == TRIPLE || this == TRIPLE && other == TWIN;
    }
}
