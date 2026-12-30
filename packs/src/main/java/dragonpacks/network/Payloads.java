package dragonpacks.network;

import dragonpacks.DragonPacks;
import dragonpacks.PackEvents;
import dragonpacks.menu.PackMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = DragonPacks.ID)
public final class Payloads {
    private Payloads() {
    }

    /** The player wants to look into the pack on their back. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(DragonPacks.id("open"));
        static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** The player wants order in all their packs. */
    public record TidyAll() implements CustomPacketPayload {
        public static final Type<TidyAll> TYPE = new Type<>(DragonPacks.id("tidy_all"));
        static final StreamCodec<ByteBuf, TidyAll> CODEC = StreamCodec.unit(new TidyAll());

        @Override
        public Type<TidyAll> type() {
            return TYPE;
        }
    }

    /** The player wants order in the open chest, or in all that are close. */
    public record TidyChests(boolean near) implements CustomPacketPayload {
        public static final Type<TidyChests> TYPE = new Type<>(DragonPacks.id("tidy_chests"));
        static final StreamCodec<ByteBuf, TidyChests> CODEC = ByteBufCodecs.BOOL.map(TidyChests::new, TidyChests::near);

        @Override
        public Type<TidyChests> type() {
            return TYPE;
        }
    }

    /** The player wants order in the bag alone. */
    public record TidyOwn() implements CustomPacketPayload {
        public static final Type<TidyOwn> TYPE = new Type<>(DragonPacks.id("tidy_own"));
        static final StreamCodec<ByteBuf, TidyOwn> CODEC = StreamCodec.unit(new TidyOwn());

        @Override
        public Type<TidyOwn> type() {
            return TYPE;
        }
    }

    /** Everything at once into what is open, or out of it. */
    public record Move(boolean in, boolean bar) implements CustomPacketPayload {
        public static final Type<Move> TYPE = new Type<>(DragonPacks.id("move"));
        static final StreamCodec<ByteBuf, Move> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Move::in, ByteBufCodecs.BOOL, Move::bar, Move::new);

        @Override
        public Type<Move> type() {
            return TYPE;
        }
    }

    /** Into the bin of the inventory or out of it: see {@link dragonpacks.Trash}. */
    public record Throw(int window, int what) implements CustomPacketPayload {
        public static final Type<Throw> TYPE = new Type<>(DragonPacks.id("throw"));
        static final StreamCodec<ByteBuf, Throw> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Throw::window, ByteBufCodecs.VAR_INT, Throw::what, Throw::new);

        @Override
        public Type<Throw> type() {
            return TYPE;
        }
    }

    /** What lies in it now. */
    public record Bin(net.minecraft.world.item.ItemStack stack) implements CustomPacketPayload {
        public static final Type<Bin> TYPE = new Type<>(DragonPacks.id("bin"));
        static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, Bin> CODEC = net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.map(Bin::new, Bin::stack);

        @Override
        public Type<Bin> type() {
            return TYPE;
        }
    }

    /** The player wants to drink something out of the pack; the server chooses what. */
    public record Drink() implements CustomPacketPayload {
        public static final Type<Drink> TYPE = new Type<>(DragonPacks.id("drink"));
        static final StreamCodec<ByteBuf, Drink> CODEC = StreamCodec.unit(new Drink());

        @Override
        public Type<Drink> type() {
            return TYPE;
        }
    }

    /** The mimic on the back of somebody bites. */
    public record Bite(int entity) implements CustomPacketPayload {
        public static final Type<Bite> TYPE = new Type<>(DragonPacks.id("bite"));
        static final StreamCodec<ByteBuf, Bite> CODEC = ByteBufCodecs.VAR_INT.map(Bite::new, Bite::entity);

        @Override
        public Type<Bite> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playToServer(Open.TYPE, Open.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) PackMenu.openWorn(player);
        });
        registrar.playToServer(TidyAll.TYPE, TidyAll.CODEC, (_, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            dragonpacks.Tidy.all(player);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new dragonpacks.TidyEvent(player));
        });
        registrar.playToServer(TidyOwn.TYPE, TidyOwn.CODEC, (_, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            dragonpacks.Tidy.own(player);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new dragonpacks.TidyEvent(player));
        });
        registrar.playToServer(Move.TYPE, Move.CODEC, (move, context) -> {
            if (context.player() instanceof ServerPlayer player) dragonpacks.Chests.move(player, move.in, move.bar);
        });
        registrar.playToServer(TidyChests.TYPE, TidyChests.CODEC, (tidy, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (tidy.near) dragonpacks.Chests.near(player);
            else dragonpacks.Chests.one(player);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new dragonpacks.TidyEvent(player));
        });
        registrar.playToServer(Drink.TYPE, Drink.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) PackEvents.drink(player);
        });
        registrar.playToServer(Throw.TYPE, Throw.CODEC, (thrown, context) -> {
            if (context.player() instanceof ServerPlayer player) dragonpacks.Trash.take(player, thrown.window, thrown.what);
        });
        registrar.playToClient(Bin.TYPE, Bin.CODEC, ClientBridge::bin);
        registrar.playToClient(Bite.TYPE, Bite.CODEC, ClientBridge::bite);
    }
}
