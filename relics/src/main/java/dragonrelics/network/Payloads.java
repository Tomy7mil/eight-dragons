package dragonrelics.network;

import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.effect.Actives;
import dragonrelics.effect.Movement;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = DragonRelics.ID)
public final class Payloads {
    private Payloads() {
    }

    /** The player wants to use an active relic; the server decides. */
    public record Use(String relic) implements CustomPacketPayload {
        public static final Type<Use> TYPE = new Type<>(DragonRelics.id("use"));
        static final StreamCodec<ByteBuf, Use> CODEC = ByteBufCodecs.stringUtf8(64).map(Use::new, Use::relic);

        @Override
        public Type<Use> type() {
            return TYPE;
        }
    }

    /** The client jumped in the air by itself; the server makes it count for falling. */
    public record AirJump() implements CustomPacketPayload {
        public static final Type<AirJump> TYPE = new Type<>(DragonRelics.id("air_jump"));
        static final StreamCodec<ByteBuf, AirJump> CODEC = StreamCodec.unit(new AirJump());

        @Override
        public Type<AirJump> type() {
            return TYPE;
        }
    }

    /** @param entity creature that the effect follows, -1 for none; color and core: 0xRRGGBB; flavor: element that gives it its shape, -1 for none */
    public record Effect(FxKind kind, int color, int core, int flavor, Vec3 a, Vec3 b, float scale, int life, int entity) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = new Type<>(DragonRelics.id("effect"));
        private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        static final StreamCodec<ByteBuf, Effect> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.map(i -> FxKind.values()[Math.floorMod(i, FxKind.values().length)], FxKind::ordinal), Effect::kind, ByteBufCodecs.INT, Effect::color, ByteBufCodecs.INT, Effect::core,
                ByteBufCodecs.INT, Effect::flavor, VEC, Effect::a, VEC, Effect::b, ByteBufCodecs.FLOAT, Effect::scale, ByteBufCodecs.VAR_INT, Effect::life, ByteBufCodecs.INT, Effect::entity, Effect::new);

        @Override
        public Type<Effect> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Use.TYPE, Use.CODEC, (payload, context) -> {
            Relic relic = Relic.get(payload.relic());
            if (relic != null && context.player() instanceof ServerPlayer player) Actives.use(player, relic);
        });
        registrar.playToServer(AirJump.TYPE, AirJump.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) Movement.airJump(player);
        });
        registrar.playToClient(Effect.TYPE, Effect.CODEC, ClientBridge::effect);
    }
}
