package dragonheroes;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Where runes come from, and where they go when their owner dies: they wait at that place until somebody else's death takes them, once. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Runes {
    /** The runes left behind. Only their owner sees them. */
    public record Mark(String dimension, BlockPos pos, int runes) {
        public static final Mark NONE = new Mark("", BlockPos.ZERO, 0);
        public static final MapCodec<Mark> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("dimension").forGetter(Mark::dimension), BlockPos.CODEC.fieldOf("pos").forGetter(Mark::pos),
                Codec.INT.fieldOf("runes").forGetter(Mark::runes)).apply(i, Mark::new));
        static final StreamCodec<ByteBuf, Mark> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(256), Mark::dimension, BlockPos.STREAM_CODEC, Mark::pos, ByteBufCodecs.VAR_INT, Mark::runes, Mark::new);

        public boolean in(net.minecraft.world.level.Level level) {
            return this.runes > 0 && level.dimension().identifier().toString().equals(this.dimension);
        }
    }

    /** the same creature over and over is worth little: after this many of one kind in ten minutes, a fifth */
    private static final float ENOUGH = 400, TIRED = 0.2F, SHARED = 0.6F;
    private static final int WINDOW = 12000, FAR = 28;

    private static final class Memory {
        final Map<String, float[]> kinds = new HashMap<>();
        BlockPos ground;
        float rest;
    }

    private static final Map<UUID, Memory> MEMORY = new HashMap<>();

    private Runes() {
    }

    private static Memory memory(ServerPlayer player) {
        return MEMORY.computeIfAbsent(player.getUUID(), _ -> new Memory());
    }

    /** Halves are kept until they are a whole. */
    public static void gain(ServerPlayer player, float amount) {
        Hero hero = Hero.of(player);
        if (!hero.born() || amount <= 0 || player.isCreative() || player.isSpectator()) return;
        float more = 1 + Math.max(0, Stat.ARCANE.worth(hero)) * Stat.FORTUNE;
        if (hero.look().race() == Race.HUMAN) more += Blood.HUMAN_RUNES;
        if (Traits.vocation(player) == Vocation.WANDERER) more += Vocation.WANDER;
        more += Talents.runes(player) + Rest.runes(player);
        Memory memory = memory(player);
        memory.rest += amount * more * Config.RUNES.get().floatValue();
        int whole = (int) memory.rest;
        if (whole == 0) return;
        memory.rest -= whole;
        player.setData(Content.HERO, hero.withRunes(hero.runes() + whole));
    }

    private static float worth(LivingEntity dead) {
        float health = dead.getMaxHealth();
        if (!(dead instanceof Enemy) && health < 100) return health * 0.12F;
        return Math.min(6000, health * (dead.is(Tags.EntityTypes.BOSSES) ? 1.8F : 0.6F) * Levels.worth(dead));
    }

    private static float tire(ServerPlayer player, String kind, float amount) {
        long now = player.level().getGameTime();
        float[] seen = memory(player).kinds.computeIfAbsent(kind, _ -> new float[]{0, now});
        if (now - (long) seen[1] > WINDOW || now < (long) seen[1]) {
            seen[0] = 0;
            seen[1] = now;
        }
        float fresh = Math.clamp(ENOUGH - seen[0], 0, amount);
        seen[0] += amount;
        return fresh + (amount - fresh) * TIRED;
    }

    /** Whoever fights close by gets a share. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || dead instanceof Player || !(dead instanceof Mob)) return;
        ServerPlayer killer = event.getSource().getEntity() instanceof ServerPlayer p ? p : event.getSource().getEntity() instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer p ? p : dead.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (killer == null) return;
        float worth = worth(dead);
        String kind = dead.getType().getDescriptionId();
        for (ServerPlayer player : level.players()) {
            if (player != killer && (player.distanceToSqr(dead) > FAR * FAR || !player.isAlive())) continue;
            float own = player == killer ? worth : worth * SHARED;
            // what tires is the creature and not its level
            float hard = Levels.worth(dead);
            gain(player, worth >= 60 * hard ? own : tire(player, kind, own / hard) * hard);
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(killer, new Payloads.Gained(dead.getX(), dead.getY() + dead.getBbHeight() * 0.6, dead.getZ(), Math.round(worth)));
    }

    /** The last ground under the feet of somebody. */
    @org.jspecify.annotations.Nullable
    public static BlockPos ground(ServerPlayer player) {
        return memory(player).ground;
    }

    /** For what others kill in the name of a player: a share, as for those who fight close by. */
    public static void share(ServerPlayer player, LivingEntity dead) {
        float own = worth(dead) * SHARED;
        float level = Levels.worth(dead);
        gain(player, own >= 36 * level ? own : tire(player, dead.getType().getDescriptionId(), own / level) * level);
    }

    /** A prize that is not tired by anything. */
    public static void prize(ServerPlayer player, int runes) {
        Hero hero = Hero.of(player);
        if (runes > 0) player.setData(Content.HERO, hero.withRunes(hero.runes() + runes));
    }

    // ---- lost and found

    /** Times are those of one world, and so is the ground. */
    @SubscribeEvent
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        MEMORY.clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Config.LOSE_RUNES.get() || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) return;
        Hero hero = Hero.of(player);
        if (hero.runes() <= 0) return;
        BlockPos pos = player.blockPosition(), ground = memory(player).ground;
        if (ground != null && (pos.getY() < player.level().getMinY() + 2 || player.isInLava())) pos = ground;
        player.setData(Content.MARK, new Mark(player.level().dimension().identifier().toString(), pos, hero.runes()));
        player.setData(Content.HERO, hero.withRunes(0));
        player.sendSystemMessage(Component.translatable("message." + DragonHeroes.ID + ".lost", hero.runes(), pos.getX(), pos.getY(), pos.getZ()).withColor(0xE8C860));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0 || !player.isAlive() || player.isSpectator()) return;
        if (player.onGround()) memory(player).ground = player.blockPosition();
        Mark mark = player.getData(Content.MARK);
        if (!mark.in(player.level()) || mark.pos.distToCenterSqr(player.position()) > 6) return;
        player.setData(Content.MARK, Mark.NONE);
        Hero hero = Hero.of(player);
        player.setData(Content.HERO, hero.withRunes(hero.runes() + mark.runes));
        player.sendOverlayMessage(Component.translatable("message." + DragonHeroes.ID + ".found", mark.runes).withColor(0xFFE08A));
        player.level().playSound(null, player, Chimes.RUNE, SoundSource.PLAYERS, 1, 1);
        Fx.level(player);
    }
}
