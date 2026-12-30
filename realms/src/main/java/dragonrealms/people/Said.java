package dragonrealms.people;

import dragonrealms.DragonRealms;
import net.minecraft.locale.Language;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** A line over the head of somebody, seen by who is close. */
public record Said(int who, Component line) implements CustomPacketPayload {
    public static final Type<Said> TYPE = new Type<>(DragonRealms.id("said"));
    static final StreamCodec<RegistryFriendlyByteBuf, Said> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Said::who, ComponentSerialization.STREAM_CODEC, Said::line, Said::new);

    @Override
    public Type<Said> type() {
        return TYPE;
    }

    public static void tell(LivingEntity who, Component line) {
        if (!(who.level() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(who) < 26 * 26) PacketDistributor.sendToPlayer(player, new Said(who.getId(), line));
    }

    /** How many texts there are of a list: key.0, key.1... The English ones are always there, on the server too. */
    public static int count(String key) {
        int n = 0;
        while (Language.getInstance().has(key + "." + n)) n++;
        return n;
    }

    /** the last ones of every list that have been said: they wait until most of the others have had their turn */
    private static final java.util.Map<String, java.util.ArrayDeque<Integer>> LATELY = new java.util.concurrent.ConcurrentHashMap<>();

    public static Component pick(String key, RandomSource dice, Object... with) {
        int n = count(key);
        if (n == 0) return Component.translatable(key, with);
        java.util.ArrayDeque<Integer> had = LATELY.computeIfAbsent(key, _ -> new java.util.ArrayDeque<>());
        int one;
        synchronized (had) {
            do one = dice.nextInt(n); while (had.contains(one));
            had.add(one);
            while (had.size() > Math.min(n - 1, n * 2 / 3)) had.poll();
        }
        return Component.translatable(key + "." + one, with);
    }
}
