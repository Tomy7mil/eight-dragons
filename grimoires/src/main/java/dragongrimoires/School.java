package dragongrimoires;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attribute;

public enum School implements StringRepresentable {
    FIRE("fire", 0xFF6212, 0xFFD27A, ChatFormatting.GOLD),
    ICE("ice", 0x4CBCFF, 0xE0F8FF, ChatFormatting.AQUA),
    LIGHTNING("lightning", 0x9A48FF, 0xEBD8FF, ChatFormatting.LIGHT_PURPLE),
    WATER("water", 0x1C78F0, 0x9CFFF0, ChatFormatting.BLUE),
    PLANT("plant", 0x46B81C, 0xE4FF8C, ChatFormatting.GREEN),
    EARTH("earth", 0xC8782A, 0xFFE0A0, ChatFormatting.YELLOW),
    WIND("wind", 0x7CD4DC, 0xF4FFFF, ChatFormatting.WHITE),
    /** pure magic: nothing is weak to it, and nothing resists it */
    ARCANE("arcane", 0xF040C0, 0xFFE0F8, ChatFormatting.DARK_PURPLE);

    public static final Codec<School> CODEC = StringRepresentable.fromEnum(School::values);
    public static final StreamCodec<ByteBuf, School> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> values()[i], School::ordinal);
    public final String id;
    /** main colour of the visual effects and its hot core, 0xRRGGBB */
    public final int color, core;
    public final ChatFormatting format;
    public final ResourceKey<DamageType> damage;

    School(String id, int color, int core, ChatFormatting format) {
        this.id = id;
        this.color = color;
        this.core = core;
        this.format = format;
        this.damage = ResourceKey.create(Registries.DAMAGE_TYPE, DragonGrimoires.id(id + "_magic"));
    }

    @Override
    public String getSerializedName() {
        return this.id;
    }

    public Holder<Attribute> power() {
        return switch (this) {
            case FIRE -> ModContent.FIRE_POWER;
            case ICE -> ModContent.ICE_POWER;
            case LIGHTNING -> ModContent.LIGHTNING_POWER;
            case WATER -> ModContent.WATER_POWER;
            case PLANT -> ModContent.PLANT_POWER;
            case EARTH -> ModContent.EARTH_POWER;
            case WIND -> ModContent.WIND_POWER;
            case ARCANE -> ModContent.ARCANE_POWER;
        };
    }

    public Component title() {
        return Component.translatable("school." + DragonGrimoires.ID + "." + this.id).withStyle(this.format);
    }
}
