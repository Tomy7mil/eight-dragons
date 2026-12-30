package dragonrelics.gear;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrelics.DragonRelics;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

/**
 * A property that runs through tempered gear like a vein through the steel.
 *
 * @param roll how good it came out, 0 to 1
 */
public record Vein(Kind kind, float roll) {
    /** what gear may carry it */
    public static final int WEAPON = 1, BOW = 2, ARMOR = 4, TOOL = 8, SHIELD = 16, FOCUS = 32;
    private static final int HIT = WEAPON | BOW;

    public enum Kind {
        SHARP(WEAPON, "attack_damage", 0.05F, 0.14F), SWIFT(WEAPON, "attack_speed", 0.04F, 0.10F), LONG(WEAPON, "entity_interaction_range", 0.2F, 0.6F), CRUEL(HIT, null, 0.05F, 0.12F), BRUTAL(HIT, null, 0.15F, 0.40F),
        VAMPIRE(HIT, null, 0.02F, 0.05F), HANGMAN(HIT, null, 0.10F, 0.25F), GIANTS(HIT, null, 0.08F, 0.20F), DRAGONS(HIT, null, 0.10F, 0.25F), GRAVES(HIT, null, 0.12F, 0.28F), BLEEDING(WEAPON, null, 0.10F, 0.22F), STAGGER(WEAPON, null, 0.08F, 0.18F),
        FIRE(HIT, null, 0.06F, 0.14F), ICE(HIT, null, 0.06F, 0.14F), LIGHTNING(HIT, null, 0.06F, 0.14F), WATER(HIT, null, 0.06F, 0.14F), PLANT(HIT, null, 0.06F, 0.14F), EARTH(HIT, null, 0.06F, 0.14F), WIND(HIT, null, 0.06F, 0.14F),
        TENSION(BOW, null, 0.06F, 0.16F), TWIN(BOW, null, 0.08F, 0.20F), SOULS(HIT | TOOL, null, 0.10F, 0.30F), LUCK(HIT | ARMOR | TOOL, "luck", 0.5F, 1.5F),
        VITALITY(ARMOR | SHIELD, "max_health", 1, 3), WARD(ARMOR, "armor", 0.5F, 1.5F), TOUGH(ARMOR, "armor_toughness", 0.5F, 1.5F), FLEET(ARMOR, "movement_speed", 0.01F, 0.03F), DODGE(ARMOR, null, 0.01F, 0.03F), THORNS(ARMOR | SHIELD, null, 0.05F, 0.15F),
        ELEMENTS(ARMOR | SHIELD, null, 0.03F, 0.07F), MENDING(ARMOR, null, 0.3F, 1), STEADY(ARMOR | SHIELD, "knockback_resistance", 0.03F, 0.08F), LIGHT(ARMOR, "safe_fall_distance", 1, 3),
        MANA(ARMOR | FOCUS, "dragon_grimoires:max_mana", 5, 15), FLOW(ARMOR | FOCUS, "dragon_grimoires:mana_regen", 0.2F, 0.6F), ARCANA(FOCUS, null, 0.05F, 0.14F), HASTE(FOCUS, null, 0.03F, 0.08F),
        DIGGING(TOOL, "block_break_speed", 0.08F, 0.20F), BOUNTY(TOOL, null, 0.05F, 0.12F), KEEPING(HIT | ARMOR | TOOL | SHIELD, null, 0.15F, 0.40F);

        public final int on;
        @Nullable
        final Identifier attribute;
        final float min, max;

        Kind(int on, @Nullable String attribute, float min, float max) {
            this.on = on;
            this.attribute = attribute == null ? null : Identifier.parse(attribute);
            this.min = min;
            this.max = max;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        Optional<? extends Holder<Attribute>> holder() {
            return this.attribute == null ? Optional.empty() : BuiltInRegistries.ATTRIBUTE.get(this.attribute);
        }

        boolean exists() {
            return this.attribute == null || this.holder().isPresent();
        }

        /** Whether it is told as a share of something. */
        boolean percent() {
            return this.max <= 0.4F;
        }

        Operation operation() {
            return this.percent() && this != STEADY ? Operation.ADD_MULTIPLIED_BASE : Operation.ADD_VALUE;
        }

        @Nullable
        public DragonElement element() {
            return this.ordinal() < FIRE.ordinal() || this.ordinal() > WIND.ordinal() ? null : DragonElement.values()[this.ordinal() - FIRE.ordinal()];
        }

        static Kind of(String id) {
            return valueOf(id.toUpperCase(Locale.ROOT));
        }
    }

    public static final Codec<Vein> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Kind::of, Kind::id).fieldOf("kind").forGetter(Vein::kind), Codec.floatRange(0, 1).fieldOf("roll").forGetter(Vein::roll)).apply(i, Vein::new));
    public static final StreamCodec<ByteBuf, Vein> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), Vein::kind, ByteBufCodecs.FLOAT, Vein::roll, Vein::new);

    /** @param strength of the temper it is in */
    public float amount(float strength) {
        return Mth.lerp(this.roll, this.kind.min, this.kind.max) * strength;
    }

    /** How the game itself would write it, if it is an attribute. */
    @Nullable
    public String plain(float strength) {
        return this.kind.holder().map(h -> h.value().toComponent(new net.minecraft.world.entity.ai.attributes.AttributeModifier(DragonRelics.id("plain"), this.amount(strength), this.kind.operation()), net.minecraft.world.item.TooltipFlag.NORMAL).getString().trim()).orElse(null);
    }

    public MutableComponent text(float strength) {
        float amount = this.amount(strength) * (this.kind.percent() ? 100 : 1);
        String number = String.format(Locale.ROOT, "%.1f", amount).replace(".0", "").replace('.', ',') + (this.kind.percent() ? " %" : "");
        ChatFormatting quality = this.roll > 0.9F ? ChatFormatting.GOLD : this.roll > 0.6F ? ChatFormatting.LIGHT_PURPLE : this.roll > 0.3F ? ChatFormatting.AQUA : ChatFormatting.GRAY;
        return Component.literal(this.roll > 0.9F ? "★ " : "◆ ").append(Component.translatable("vein." + DragonRelics.ID + "." + this.kind.id(), number)).withStyle(quality);
    }
}
