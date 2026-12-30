package dragonrelics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * A random bonus of one relic.
 *
 * @param roll how good it came out, 0 to 1
 */
public record Affix(Kind kind, float roll) {
    public enum Kind {
        VITALITY("max_health", 1, 4), WARD("armor", 0.5F, 2), MIGHT("attack_damage", 0.5F, 1.5F), FRENZY("attack_speed", 0.02F, 0.06F), SWIFTNESS("movement_speed", 0.01F, 0.04F),
        FORTUNE("luck", 0.5F, 1.5F), STEADINESS("knockback_resistance", 0.03F, 0.10F), DIGGING("block_break_speed", 0.04F, 0.12F), REACH("block_interaction_range", 0.2F, 0.6F),
        LIGHTNESS("safe_fall_distance", 1, 3), MANA("dragon_grimoires:max_mana", 10, 30), FLOW("dragon_grimoires:mana_regen", 0.4F, 1.2F),
        /** without an attribute: {@link Worn} adds them up */
        ALACRITY(null, 0.02F, 0.05F), LEECH(null, 0.005F, 0.015F), DRAGONBANE(null, 0.02F, 0.06F), ELEMENTS(null, 0.02F, 0.05F);

        @Nullable
        final Identifier attribute;
        final float min, max;

        Kind(@Nullable String attribute, float min, float max) {
            this.attribute = attribute == null ? null : Identifier.parse(attribute);
            this.min = min;
            this.max = max;
        }

        public String id() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }

        public Optional<? extends Holder<Attribute>> holder() {
            return this.attribute == null ? Optional.empty() : BuiltInRegistries.ATTRIBUTE.get(this.attribute);
        }

        /** Bonuses for mana only come up when there is magic. */
        boolean exists() {
            return this.attribute == null || this.holder().isPresent();
        }

        Operation operation() {
            return this.max < 0.2F && this != STEADINESS ? Operation.ADD_MULTIPLIED_BASE : Operation.ADD_VALUE;
        }

        boolean percent() {
            return this.max < 0.2F;
        }
    }

    public static final Codec<Affix> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.xmap(s -> Kind.valueOf(s.toUpperCase(java.util.Locale.ROOT)), Kind::id).fieldOf("kind").forGetter(Affix::kind),
            Codec.floatRange(0, 1).fieldOf("roll").forGetter(Affix::roll)).apply(i, Affix::new));
    public static final StreamCodec<ByteBuf, Affix> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), Affix::kind, ByteBufCodecs.FLOAT, Affix::roll, Affix::new);

    /** What it gives; each level of the relic adds a tenth. */
    public float amount(int level) {
        return Mth.lerp(this.roll, this.kind.min, this.kind.max) * (1 + 0.1F * (level - 1));
    }

    public static List<Affix> roll(Relic relic, RandomSource random) {
        List<Kind> kinds = new ArrayList<>(Arrays.stream(Kind.values()).filter(Kind::exists).toList());
        List<Affix> affixes = new ArrayList<>();
        for (int i = 0; i < relic.tier.affixes; i++) affixes.add(new Affix(kinds.remove(random.nextInt(kinds.size())), random.nextFloat()));
        return List.copyOf(affixes);
    }

    public MutableComponent text(int level) {
        float amount = this.amount(level);
        String number = this.kind.percent() ? String.format(java.util.Locale.ROOT, "%.1f", amount * 100).replace(".0", "").replace('.', ',') + " %"
                : String.format(java.util.Locale.ROOT, "%.1f", amount).replace(".0", "").replace('.', ',');
        ChatFormatting quality = this.roll > 0.9F ? ChatFormatting.GOLD : this.roll > 0.6F ? ChatFormatting.LIGHT_PURPLE : this.roll > 0.3F ? ChatFormatting.AQUA : ChatFormatting.GRAY;
        return Component.literal(this.roll > 0.9F ? "★ " : "◆ ").append(Component.translatable("affix." + DragonRelics.ID + "." + this.kind.id(), number)).withStyle(quality);
    }
}
