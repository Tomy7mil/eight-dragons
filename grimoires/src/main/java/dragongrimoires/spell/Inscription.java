package dragongrimoires.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A spell as it is written on a scroll or on a page of a grimoire: how well, and with which runes. */
public record Inscription(String id, int level, List<Rune> runes) {
    public static final int MAX_LEVEL = 5, MAX_RUNES = 4;
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};
    public static final Codec<Inscription> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("spell").forGetter(Inscription::id),
            Codec.intRange(1, MAX_LEVEL).optionalFieldOf("level", 1).forGetter(Inscription::level),
            Rune.CODEC.listOf().optionalFieldOf("runes", List.of()).forGetter(Inscription::runes)).apply(i, Inscription::new));
    public static final StreamCodec<ByteBuf, Inscription> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Inscription::id, ByteBufCodecs.VAR_INT, Inscription::level,
            Rune.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_RUNES)), Inscription::runes, Inscription::new);

    public static Inscription plain(String id) {
        return new Inscription(id, 1, List.of());
    }

    /** null only if it was written by another version of the mod */
    @Nullable
    public Spell spell() {
        return Spells.get(this.id);
    }

    public boolean has(Rune rune) {
        return this.runes.contains(rune);
    }

    // ---- what it changes

    public int copies() {
        return this.has(Rune.TRIPLE) ? 3 : this.has(Rune.TWIN) ? 2 : 1;
    }

    public int mana() {
        float cost = this.spell().mana * (1 + 0.1F * (this.level - 1));
        for (Rune rune : this.runes) cost *= rune.mana;
        return Math.max(1, Math.round(cost));
    }

    public int castTime() {
        return this.has(Rune.SWIFT) ? Math.max(2, this.spell().castTime / 2) : this.spell().castTime;
    }

    public int cooldown() {
        return Math.round(this.spell().cooldown * (this.has(Rune.READY) ? 0.55F : 1));
    }

    /** strength of each copy, 1 for the plain spell */
    public float strength() {
        return (1 + 0.15F * (this.level - 1)) * (this.has(Rune.MIGHTY) ? 1.35F : 1) * (this.copies() == 3 ? 0.65F : this.copies() == 2 ? 0.75F : 1);
    }

    How how(int index) {
        return new How(this.has(Rune.VAST) ? 1.4F : 1, this.has(Rune.LASTING) ? 1.6F : 1, this.has(Rune.VAMPIRIC) ? 0.12F : 0, index, this.copies());
    }

    // ---- worth

    /** 0 common, 1 rare, 2 epic, 3 legendary */
    public int tier() {
        int score = this.level - 1 + this.runes.size() * 2;
        return score < 1 ? 0 : score < 4 ? 1 : score < 7 ? 2 : 3;
    }

    /** Joins two scrolls of the same spell: equal levels make a better one, and the runes of both are kept while there is room. */
    @Nullable
    public Inscription fuse(Inscription other) {
        if (!this.id.equals(other.id) || this.spell() == null) return null;
        int best = Math.max(this.level, other.level);
        List<Rune> all = new ArrayList<>(this.runes);
        for (Rune rune : other.runes) {
            if (rune == Rune.TWIN && all.contains(Rune.TWIN)) all.set(all.indexOf(Rune.TWIN), Rune.TRIPLE);
            else if (rune == Rune.TRIPLE && all.contains(Rune.TWIN)) all.set(all.indexOf(Rune.TWIN), Rune.TRIPLE);
            else if (all.size() < MAX_RUNES && all.stream().noneMatch(rune::clashes)) all.add(rune);
        }
        Inscription result = new Inscription(this.id, this.level == other.level ? Math.min(MAX_LEVEL, best + 1) : best, List.copyOf(all));
        return result.equals(this) || result.equals(other) ? null : result;
    }

    /** @param tier 0 to 3: how good a find it is */
    public static Inscription random(RandomSource random, int tier, dragongrimoires.@Nullable School school) {
        int low = tier == 3 ? 2 : 1, high = Math.min(4, tier + 2);
        List<Spell> spells = Spells.all().stream().filter(s -> Spells.common(s) && (school == null || s.school == school) && s.rank() >= low && s.rank() <= high).toList();
        Spell spell = spells.get(random.nextInt(spells.size()));
        int level = Math.min(MAX_LEVEL, tier + 1 + (random.nextFloat() < (tier == 0 ? 0.25F : 0.4F) ? 1 : 0));
        int count = switch (tier) {
            case 0 -> random.nextFloat() < 0.25F ? 1 : 0;
            case 1 -> random.nextFloat() < 0.65F ? 1 : 0;
            case 2 -> random.nextFloat() < 0.5F ? 2 : 1;
            default -> random.nextFloat() < 0.4F ? 3 : 2;
        };
        List<Rune> runes = new ArrayList<>(), pool = new ArrayList<>(spell.runes());
        if (tier < 2) pool.remove(Rune.TRIPLE);
        while (runes.size() < count && !pool.isEmpty()) {
            Rune rune = pool.remove(random.nextInt(pool.size()));
            if (runes.stream().noneMatch(rune::clashes)) runes.add(rune);
        }
        return new Inscription(spell.id, level, List.copyOf(runes));
    }

    // ---- texts

    /** "Leviathan III" */
    public MutableComponent title() {
        Spell spell = this.spell();
        if (spell == null) return Component.literal(this.id);
        return Component.empty().withStyle(spell.school.format).append(spell.title()).append(this.level > 1 ? " " + ROMAN[Math.clamp(this.level, 1, MAX_LEVEL)] : "");
    }

    /** "Leviathan III (Triplets · Might)" */
    public MutableComponent fullTitle() {
        MutableComponent text = this.title();
        for (int i = 0; i < this.runes.size(); i++) text.append(Component.literal(i == 0 ? " (" : " · ").withStyle(ChatFormatting.GRAY)).append(this.runes.get(i).title());
        return this.runes.isEmpty() ? text : text.append(Component.literal(")").withStyle(ChatFormatting.GRAY));
    }

    public void describe(Consumer<Component> tooltip) {
        Spell spell = this.spell();
        if (spell == null) return;
        tooltip.accept(spell.description().copy().withStyle(ChatFormatting.GRAY));
        for (Rune rune : this.runes) tooltip.accept(Component.literal(" ◆ ").withColor(rune.color).append(rune.title()).append(Component.literal(": ").append(rune.description()).withStyle(ChatFormatting.GRAY)));
        String t = "tooltip." + dragongrimoires.DragonGrimoires.ID + ".";
        tooltip.accept(Component.translatable(t + "numbers", this.mana(), String.format(java.util.Locale.ROOT, "%.1f", this.cooldown() / 20F), Math.round(this.strength() * 100)).withStyle(ChatFormatting.BLUE));
    }
}
