package dragongrimoires.network;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.spell.CastManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = DragonGrimoires.ID)
public final class Payloads {
    private Payloads() {
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(DragonGrimoires.id(name));
    }

    /** Casting key pressed (start) or released. */
    public record Cast(boolean start) implements CustomPacketPayload {
        public static final Type<Cast> TYPE = Payloads.type("cast");
        static final StreamCodec<ByteBuf, Cast> CODEC = ByteBufCodecs.BOOL.map(Cast::new, Cast::start);

        @Override
        public Type<Cast> type() {
            return TYPE;
        }
    }

    /** Spell chosen in the wheel; also sent back by the server when a player joins. */
    public record Select(String spell) implements CustomPacketPayload {
        public static final Type<Select> TYPE = Payloads.type("select");
        static final StreamCodec<ByteBuf, Select> CODEC = ByteBufCodecs.stringUtf8(64).map(Select::new, Select::spell);

        @Override
        public Type<Select> type() {
            return TYPE;
        }
    }

    public record Mana(float mana, float max) implements CustomPacketPayload {
        public static final Type<Mana> TYPE = Payloads.type("mana");
        static final StreamCodec<ByteBuf, Mana> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Mana::mana, ByteBufCodecs.FLOAT, Mana::max, Mana::new);

        @Override
        public Type<Mana> type() {
            return TYPE;
        }
    }

    public record Cooldown(String spell, int ticks) implements CustomPacketPayload {
        public static final Type<Cooldown> TYPE = Payloads.type("cooldown");
        static final StreamCodec<ByteBuf, Cooldown> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), Cooldown::spell, ByteBufCodecs.VAR_INT, Cooldown::ticks, Cooldown::new);

        @Override
        public Type<Cooldown> type() {
            return TYPE;
        }
    }

    /** Someone started (with the ticks it will take), finished (phase 1) or stopped (phase 2) casting. */
    public record Casting(int entity, String spell, int time, int phase) implements CustomPacketPayload {
        public static final Type<Casting> TYPE = Payloads.type("casting");
        static final StreamCodec<ByteBuf, Casting> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Casting::entity, ByteBufCodecs.stringUtf8(64), Casting::spell,
                ByteBufCodecs.VAR_INT, Casting::time, ByteBufCodecs.VAR_INT, Casting::phase, Casting::new);

        @Override
        public Type<Casting> type() {
            return TYPE;
        }
    }

    /** A visual effect; what a, b, scale and life mean depends on the kind (see client.Fx). */
    public record Effect(FxKind kind, int school, Vec3 a, Vec3 b, float scale, int life, int entity) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = Payloads.type("effect");
        private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
        static final StreamCodec<ByteBuf, Effect> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.map(i -> FxKind.values()[i], FxKind::ordinal), Effect::kind, ByteBufCodecs.VAR_INT, Effect::school, VEC, Effect::a, VEC, Effect::b,
                ByteBufCodecs.FLOAT, Effect::scale, ByteBufCodecs.VAR_INT, Effect::life, ByteBufCodecs.VAR_INT, Effect::entity, Effect::new);

        @Override
        public Type<Effect> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Cast.TYPE, Cast.CODEC, Payloads::onCast);
        registrar.playBidirectional(Select.TYPE, Select.CODEC, Payloads::onSelect, ClientBridge::select);
        registrar.playToClient(Mana.TYPE, Mana.CODEC, ClientBridge::mana);
        registrar.playToClient(Cooldown.TYPE, Cooldown.CODEC, ClientBridge::cooldown);
        registrar.playToClient(Casting.TYPE, Casting.CODEC, ClientBridge::casting);
        registrar.playToClient(Effect.TYPE, Effect.CODEC, ClientBridge::effect);
    }

    private static void onCast(Cast payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        if (payload.start()) CastManager.start(player, player.getData(ModContent.SELECTED));
        else CastManager.release(player);
    }

    private static void onSelect(Select payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && GrimoireItem.knownSpells(player).stream().anyMatch(s -> s.id().equals(payload.spell())))
            player.setData(ModContent.SELECTED, payload.spell());
    }
}
