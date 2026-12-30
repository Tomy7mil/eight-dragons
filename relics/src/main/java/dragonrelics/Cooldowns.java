package dragonrelics;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** When each relic of a player is ready again, in game time. Kept with the player, so leaving and coming back does not help. */
public record Cooldowns(Map<String, Timer> timers) {
    /** No matter what is worn, a relic takes at least this share of its time. */
    private static final float LEAST = 0.65F;

    public record Timer(long end, int total) {
        static final Codec<Timer> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("end").forGetter(Timer::end), Codec.INT.fieldOf("total").forGetter(Timer::total)).apply(i, Timer::new));
        static final StreamCodec<ByteBuf, Timer> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Timer::end, ByteBufCodecs.VAR_INT, Timer::total, Timer::new);
    }

    public static final Cooldowns NONE = new Cooldowns(Map.of());
    public static final MapCodec<Cooldowns> CODEC = Codec.unboundedMap(Codec.STRING, Timer.CODEC).fieldOf("timers").xmap(Cooldowns::new, Cooldowns::timers);
    public static final StreamCodec<ByteBuf, Cooldowns> STREAM_CODEC = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(64), Timer.STREAM_CODEC).map(m -> new Cooldowns(Map.copyOf(m)), c -> new HashMap<>(c.timers));

    /** Ticks until the relic is ready, 0 if it is. */
    public static int left(LivingEntity player, Relic relic) {
        Timer timer = player.getData(ModContent.COOLDOWNS).timers.get(relic.id);
        // the end can only be further away than the whole time if the clock of the world was set back
        return timer == null ? 0 : (int) Math.clamp(timer.end - player.level().getGameTime(), 0, timer.total);
    }

    /** The same for what is no relic but has to wait too. */
    public static int left(LivingEntity player, String id) {
        Timer timer = player.getData(ModContent.COOLDOWNS).timers.get(id);
        return timer == null ? 0 : (int) Math.clamp(timer.end - player.level().getGameTime(), 0, timer.total);
    }

    /** The part that is left, 1 to 0. */
    public static float share(LivingEntity player, Relic relic, float partial) {
        Timer timer = player.getData(ModContent.COOLDOWNS).timers.get(relic.id);
        int left = left(player, relic);
        return left == 0 ? 0 : Math.clamp((left - partial) / timer.total, 0F, 1F);
    }

    public static boolean ready(LivingEntity player, Relic relic) {
        return left(player, relic) == 0;
    }

    public static void start(LivingEntity player, Relic relic) {
        start(player, relic, Math.max(1, Math.round(seconds(player, relic, Math.max(1, relic.worn(player))) * 20)));
    }

    public static void start(LivingEntity player, Relic relic, int ticks) {
        start(player, relic.id, ticks);
    }

    public static void start(LivingEntity player, String id, int ticks) {
        long now = player.level().getGameTime();
        Map<String, Timer> timers = new HashMap<>(player.getData(ModContent.COOLDOWNS).timers);
        timers.values().removeIf(t -> t.end <= now);
        timers.put(id, new Timer(now + ticks, ticks));
        player.setData(ModContent.COOLDOWNS, new Cooldowns(Map.copyOf(timers)));
    }

    public static void clear(LivingEntity player) {
        player.setData(ModContent.COOLDOWNS, NONE);
    }

    /** What is left of a waiting time with the relics that shorten it; spells use it too. */
    public static float haste(LivingEntity player) {
        return Math.max(LEAST, 1 - Relic.RUNE_BRACELET.a(player) - Worn.of(player).affix(Affix.Kind.ALACRITY));
    }

    /** Whole cooldown of a relic for a player, in seconds with one decimal at most. */
    public static float seconds(@Nullable LivingEntity player, Relic relic, int level) {
        float seconds = relic.cooldown(level) * Config.COOLDOWN.get().floatValue() * (player == null ? 1 : haste(player) * dragonrelics.effect.Movement.relicTongue(player));
        return Math.round(seconds * 10) / 10F;
    }
}
