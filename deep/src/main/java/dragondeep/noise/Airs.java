package dragondeep.noise;

import dragondeep.DragonDeep;
import dragondeep.portal.Gates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** What only the server knows about the air that somebody breathes: whether a bell of calm covers it, whether it is that of a dungeon, whether a door to the Echo stands open close by; and now and then something that two who stand together both hear. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Airs {
    public enum Kind {
        OPEN, CALM, HALL, DOOR
    }

    /** a door is felt from so far away */
    public static final int DOOR = 44;
    /** two who are not further apart than this hear the same */
    private static final double TOGETHER = 14;
    /** set by the client: what the air is like, and where the door is */
    public static BiConsumer<Kind, BlockPos> air = (_, _) -> {
    };
    /** set by the client: something that is heard by all who stand here; a number, that the client gives a meaning, and the place */
    public static BiConsumer<Integer, Vec3> together = (_, _) -> {
    };

    private static final TagKey<Structure> DUNGEONS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("dragon_dungeons", "dungeons"));
    private static final Map<UUID, Air> LAST = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private Airs() {
    }

    public record Air(byte kind, BlockPos at) implements CustomPacketPayload {
        public static final Type<Air> TYPE = new Type<>(DragonDeep.id("air"));
        static final StreamCodec<RegistryFriendlyByteBuf, Air> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE, Air::kind, BlockPos.STREAM_CODEC, Air::at, Air::new);

        @Override
        public Type<Air> type() {
            return TYPE;
        }
    }

    public record Heard(byte what, Vec3 at) implements CustomPacketPayload {
        public static final Type<Heard> TYPE = new Type<>(DragonDeep.id("heard_together"));
        static final StreamCodec<RegistryFriendlyByteBuf, Heard> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE, Heard::what, Vec3.STREAM_CODEC, Heard::at, Heard::new);

        @Override
        public Type<Heard> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Air.TYPE, Air.CODEC, (a, _) -> air.accept(Kind.values()[Math.floorMod(a.kind, Kind.values().length)], a.at)).playToClient(Heard.TYPE, Heard.CODEC, (h, _) -> together.accept((int) h.what, h.at));
    }

    /** Whether a place lies in a dungeon. */
    static boolean hall(ServerLevel level, BlockPos at) {
        return level.structureManager().getStructureWithPieceAt(at, DUNGEONS) != null;
    }

    private static Air around(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos at = player.blockPosition();
        if (DragonDeep.here(level)) {
            if (Noise.calm(level, at)) return new Air((byte) Kind.CALM.ordinal(), BlockPos.ZERO);
            boolean hall = hall(level, at);
            return new Air((byte) (hall ? Kind.HALL : Kind.OPEN).ordinal(), BlockPos.ZERO);
        }
        Gates.@Nullable Gate door = Gates.of(level.getServer()).all().isEmpty() ? null : Gates.of(level.getServer()).above(level.dimension().identifier().toString(), at);
        return door != null && door.open() && door.above.middle().closerThan(at, DOOR) ? new Air((byte) Kind.DOOR.ordinal(), door.above.middle()) : new Air((byte) Kind.OPEN.ordinal(), BlockPos.ZERO);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 11) return;
        Air now = around(player);
        if (!now.equals(LAST.put(player.getUUID(), now))) PacketDistributor.sendToPlayer(player, now);
        if (now.kind == Kind.OPEN.ordinal() && DragonDeep.here(player.level())) share(player);
    }

    /** Whoever is alone hears what nobody else hears; what two hear is worse. */
    private static void share(ServerPlayer player) {
        ServerLevel level = player.level();
        if (player.isSpectator() || level.players().size() < 2) return;
        List<ServerPlayer> near = level.getPlayers(p -> !p.isSpectator() && p.distanceTo(player) < TOGETHER);
        RandomSource dice = level.getRandom();
        long now = level.getGameTime();
        if (near.size() < 2) return;
        boolean early = false;
        for (ServerPlayer p : near) early |= NEXT.computeIfAbsent(p.getUUID(), _ -> now + 1200 + dice.nextInt(1200)) > now;
        if (early) return;
        double a = dice.nextDouble() * Math.PI * 2, r = 13 + dice.nextInt(8);
        Vec3 at = player.position().add(Math.cos(a) * r, 2 + dice.nextInt(8), Math.sin(a) * r);
        Heard what = new Heard((byte) dice.nextInt(100), at);
        for (ServerPlayer p : near) {
            NEXT.put(p.getUUID(), now + 2400 + dice.nextInt(3000));
            PacketDistributor.sendToPlayer(p, what);
        }
    }

    /** the client begins anew with each world */
    private static void forget(PlayerEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        forget(event);
    }

    @SubscribeEvent
    public static void onChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        forget(event);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event);
        NEXT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        LAST.clear();
        NEXT.clear();
    }
}
