package olympus.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import olympus.Olympus;
import olympus.Theme;
import olympus.item.Boons;

@EventBusSubscriber(modid = Olympus.ID)
public final class Payloads {
    private Payloads() {
    }

    /** A visual effect; what the values mean depends on the kind. */
    public record Effect(FxKind kind, Theme theme, Vec3 a, Vec3 b, float scale, float extra, int life, int entity) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = new Type<>(Olympus.id("effect"));
        private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        static final StreamCodec<ByteBuf, Effect> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.map(i -> FxKind.values()[i], FxKind::ordinal), Effect::kind, ByteBufCodecs.VAR_INT.map(i -> Theme.values()[i], Theme::ordinal), Effect::theme, VEC, Effect::a, VEC, Effect::b,
                ByteBufCodecs.FLOAT, Effect::scale, ByteBufCodecs.FLOAT, Effect::extra, ByteBufCodecs.VAR_INT, Effect::life, ByteBufCodecs.VAR_INT, Effect::entity, Effect::new);

        @Override
        public Type<Effect> type() {
            return TYPE;
        }
    }

    /** the player leaps again in the air, with the sandals of Hermes */
    public record Leap() implements CustomPacketPayload {
        public static final Type<Leap> TYPE = new Type<>(Olympus.id("leap"));
        static final StreamCodec<ByteBuf, Leap> CODEC = StreamCodec.unit(new Leap());

        @Override
        public Type<Leap> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Effect.TYPE, Effect.CODEC, ClientBridge::effect).playToServer(Leap.TYPE, Leap.CODEC, (_, context) -> Boons.leap(context.player()));
    }

    /** Told about everything that is shown, also about the warnings on the floor: so that those who are clever get out of the way in time. */
    public interface Watcher {
        void seen(ServerLevel level, FxKind kind, Vec3 a, Vec3 b, float scale, float extra, int life);
    }

    /** Other mods put theirs here while the game starts. */
    public static final java.util.List<Watcher> WATCHERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void fx(ServerLevel level, FxKind kind, Theme theme, Vec3 a, Vec3 b, float scale, float extra, int life, int entity) {
        for (Watcher watcher : WATCHERS) watcher.seen(level, kind, a, b, scale, extra, life);
        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 128, new Effect(kind, theme, a, b, scale, extra, life, entity));
    }

    public static void fx(ServerLevel level, FxKind kind, Theme theme, Vec3 a, float scale, int life) {
        fx(level, kind, theme, a, Vec3.ZERO, scale, 0, life, -1);
    }
}
