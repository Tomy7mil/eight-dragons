package dragonskills;

import dragonskills.effect.RogueSkills;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;


/** What the client asks for; the answer is the synced {@link SkillData}. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class Payloads {
    private Payloads() {
    }

    public record Buy(String skill) implements CustomPacketPayload {
        public static final Type<Buy> TYPE = new Type<>(DragonSkills.id("buy"));
        static final StreamCodec<ByteBuf, Buy> CODEC = ByteBufCodecs.stringUtf8(64).map(Buy::new, Buy::skill);

        @Override
        public Type<Buy> type() {
            return TYPE;
        }
    }

    public record Forget() implements CustomPacketPayload {
        public static final Type<Forget> TYPE = new Type<>(DragonSkills.id("forget"));
        static final StreamCodec<ByteBuf, Forget> CODEC = StreamCodec.unit(new Forget());

        @Override
        public Type<Forget> type() {
            return TYPE;
        }
    }

    public record DoubleJump() implements CustomPacketPayload {
        public static final Type<DoubleJump> TYPE = new Type<>(DragonSkills.id("double_jump"));
        static final StreamCodec<ByteBuf, DoubleJump> CODEC = StreamCodec.unit(new DoubleJump());

        @Override
        public Type<DoubleJump> type() {
            return TYPE;
        }
    }

    public record WallJump() implements CustomPacketPayload {
        public static final Type<WallJump> TYPE = new Type<>(DragonSkills.id("wall_jump"));
        static final StreamCodec<ByteBuf, WallJump> CODEC = StreamCodec.unit(new WallJump());

        @Override
        public Type<WallJump> type() {
            return TYPE;
        }
    }

    /** Off it goes, in that direction. */
    public record Dash(float yaw) implements CustomPacketPayload {
        public static final Type<Dash> TYPE = new Type<>(DragonSkills.id("dash"));
        static final StreamCodec<ByteBuf, Dash> CODEC = ByteBufCodecs.FLOAT.map(Dash::new, Dash::yaw);

        @Override
        public Type<Dash> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("4");
        registrar.playToServer(Buy.TYPE, Buy.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Progress.buy(player, payload.skill());
        });
        registrar.playToServer(Forget.TYPE, Forget.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Progress.forget(player);
        });
        registrar.playToServer(DoubleJump.TYPE, DoubleJump.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) RogueSkills.doubleJump(player);
        });
        registrar.playToServer(WallJump.TYPE, WallJump.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) dragonskills.effect.RogueWay.wallJump(player);
        });
        registrar.playToServer(Dash.TYPE, Dash.CODEC, (dash, context) -> {
            if (context.player() instanceof ServerPlayer player) dragonskills.effect.RogueWay.dash(player, dash.yaw);
        });
    }
}
