package dragonmotion.combat;

import dragonmotion.DragonMotion;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = DragonMotion.ID)
public final class Net {
    private Net() {
    }

    /** A strike began: tells the others what to draw, and the server whose turn it is. The blows come after it. The entity is filled in by the server. @param at nothing, a block or somebody, as in Motion */
    public record Strike(int entity, int step, boolean off, boolean dual, float delay, int at) implements CustomPacketPayload {
        public static final Type<Strike> TYPE = new Type<>(DragonMotion.id("strike"));
        static final StreamCodec<ByteBuf, Strike> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Strike::entity, ByteBufCodecs.VAR_INT, Strike::step, ByteBufCodecs.BOOL, Strike::off,
                ByteBufCodecs.BOOL, Strike::dual, ByteBufCodecs.FLOAT, Strike::delay, ByteBufCodecs.VAR_INT, Strike::at, Strike::new);

        @Override
        public Type<Strike> type() {
            return TYPE;
        }
    }

    /** Blow with the weapon of the other hand. @param target -1 when it goes to the air */
    public record OffAttack(int target) implements CustomPacketPayload {
        public static final Type<OffAttack> TYPE = new Type<>(DragonMotion.id("off_attack"));
        static final StreamCodec<ByteBuf, OffAttack> CODEC = ByteBufCodecs.VAR_INT.map(OffAttack::new, OffAttack::target);

        @Override
        public Type<OffAttack> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playBidirectional(Strike.TYPE, Strike.CODEC, (strike, context) -> {
            if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) return;
            int step = Math.floorMod(strike.step, 64);
            if (strike.dual) Dual.begin(player, step, strike.off);
            PacketDistributor.sendToPlayersTrackingEntity(player, new Strike(player.getId(), step, strike.off, strike.dual, strike.delay > 1 ? Math.min(strike.delay, 100) : 1, strike.at));   // also for NaN
            if (strike.off) player.swing(InteractionHand.OFF_HAND, player.getOffhandItem().getAttackAnimation(), false);
        }, (strike, context) -> dragonmotion.client.Combat.receive(strike));
        registrar.playToServer(OffAttack.TYPE, OffAttack.CODEC, (attack, context) -> {
            if (context.player() instanceof ServerPlayer player) Dual.attack(player, attack.target);
        });
    }
}
