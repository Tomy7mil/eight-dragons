package dragonheroes;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Payloads {
    /** set by the client: what it does with news */
    public static Consumer<Gained> onGained = _ -> {
    };
    public static Consumer<Party> onParty = _ -> {
    };

    public static Consumer<Learned> onLearned = _ -> {
    };

    public static Consumer<dragonheroes.tale.News> onTale = _ -> {
    };
    public static Consumer<dragonheroes.tale.Aim> onAim = _ -> {
    };
    public static Consumer<dragonheroes.tale.News.Page> onPage = _ -> {
    };

    private Payloads() {
    }

    /** The end of the first screen, or of the one of the mirror. */
    public record Choose(Look look, int vocation) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(DragonHeroes.id("choose"));
        static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(Look.STREAM_CODEC, Choose::look, ByteBufCodecs.VAR_INT, Choose::vocation, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    public record Restyle(Look look) implements CustomPacketPayload {
        public static final Type<Restyle> TYPE = new Type<>(DragonHeroes.id("restyle"));
        static final StreamCodec<ByteBuf, Restyle> CODEC = Look.STREAM_CODEC.map(Restyle::new, Restyle::look);

        @Override
        public Type<Restyle> type() {
            return TYPE;
        }
    }

    /** Points for every stat, in their order. */
    public record Buy(List<Integer> more) implements CustomPacketPayload {
        public static final Type<Buy> TYPE = new Type<>(DragonHeroes.id("buy"));
        static final StreamCodec<ByteBuf, Buy> CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16)).map(Buy::new, Buy::more);

        @Override
        public Type<Buy> type() {
            return TYPE;
        }
    }

    public record Gift() implements CustomPacketPayload {
        public static final Type<Gift> TYPE = new Type<>(DragonHeroes.id("gift"));
        static final StreamCodec<ByteBuf, Gift> CODEC = StreamCodec.unit(new Gift());

        @Override
        public Type<Gift> type() {
            return TYPE;
        }
    }

    public record Wear(String title) implements CustomPacketPayload {
        public static final Type<Wear> TYPE = new Type<>(DragonHeroes.id("wear_title"));
        static final StreamCodec<ByteBuf, Wear> CODEC = ByteBufCodecs.stringUtf8(64).map(Wear::new, Wear::title);

        @Override
        public Type<Wear> type() {
            return TYPE;
        }
    }

    /** An entry of the Chronicle is open now. */
    public record Learned(String entry) implements CustomPacketPayload {
        public static final Type<Learned> TYPE = new Type<>(DragonHeroes.id("learned"));
        static final StreamCodec<ByteBuf, Learned> CODEC = ByteBufCodecs.stringUtf8(64).map(Learned::new, Learned::entry);

        @Override
        public Type<Learned> type() {
            return TYPE;
        }
    }

    public record Craft() implements CustomPacketPayload {
        public static final Type<Craft> TYPE = new Type<>(DragonHeroes.id("craft"));
        static final StreamCodec<ByteBuf, Craft> CODEC = StreamCodec.unit(new Craft());

        @Override
        public Type<Craft> type() {
            return TYPE;
        }
    }

    /** A choice on the sheet. @param kind talent or way */
    public record Pick(String kind, String what) implements CustomPacketPayload {
        public static final Type<Pick> TYPE = new Type<>(DragonHeroes.id("pick"));
        static final StreamCodec<ByteBuf, Pick> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Pick::kind, ByteBufCodecs.stringUtf8(64), Pick::what, Pick::new);

        @Override
        public Type<Pick> type() {
            return TYPE;
        }
    }

    /** Asks for the nemeses that are alive; the answer is {@link Feuds}. */
    public record AskFeuds() implements CustomPacketPayload {
        public static final Type<AskFeuds> TYPE = new Type<>(DragonHeroes.id("ask_feuds"));
        static final StreamCodec<ByteBuf, AskFeuds> CODEC = StreamCodec.unit(new AskFeuds());

        @Override
        public Type<AskFeuds> type() {
            return TYPE;
        }
    }

    public record Feuds(List<Nemesis.Grudge> all) implements CustomPacketPayload {
        public static final Type<Feuds> TYPE = new Type<>(DragonHeroes.id("feuds"));
        static final StreamCodec<RegistryFriendlyByteBuf, Feuds> CODEC = ByteBufCodecs.fromCodecWithRegistries(Nemesis.Grudge.CODEC).apply(ByteBufCodecs.list(64)).map(Feuds::new, Feuds::all);

        @Override
        public Type<Feuds> type() {
            return TYPE;
        }
    }

    /** Something good, shown for a moment. @param kind of gui.dragon_heroes.head.&lt;kind&gt;; icon: an item, alternatives apart by | */
    public record News(String kind, Component text, String icon, String sound) implements CustomPacketPayload {
        public static final Type<News> TYPE = new Type<>(DragonHeroes.id("news"));
        static final StreamCodec<RegistryFriendlyByteBuf, News> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), News::kind, ComponentSerialization.STREAM_CODEC, News::text, ByteBufCodecs.stringUtf8(256), News::icon, ByteBufCodecs.stringUtf8(64), News::sound, News::new);

        @Override
        public Type<News> type() {
            return TYPE;
        }
    }

    static void news(ServerPlayer player, String kind, Component text, String icon, SoundEvent sound) {
        PacketDistributor.sendToPlayer(player, new News(kind, text, icon, sound.location().toString()));
    }

    /** The ores around are heard for a while. */
    public record Sense(int radius, int ticks) implements CustomPacketPayload {
        public static final Type<Sense> TYPE = new Type<>(DragonHeroes.id("sense"));
        static final StreamCodec<ByteBuf, Sense> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sense::radius, ByteBufCodecs.VAR_INT, Sense::ticks, Sense::new);

        @Override
        public Type<Sense> type() {
            return TYPE;
        }
    }

    static void sense(ServerPlayer player, int radius, int ticks) {
        PacketDistributor.sendToPlayer(player, new Sense(radius, ticks));
    }

    public static Consumer<News> onNews = _ -> {
    };
    public static Consumer<Sense> onSense = _ -> {
    };
    public static Consumer<Feuds> onFeuds = _ -> {
    };

    /** Runes fly from there to whoever killed it. */
    public record Gained(double x, double y, double z, int runes) implements CustomPacketPayload {
        public static final Type<Gained> TYPE = new Type<>(DragonHeroes.id("gained"));
        static final StreamCodec<ByteBuf, Gained> CODEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Gained::x, ByteBufCodecs.DOUBLE, Gained::y, ByteBufCodecs.DOUBLE, Gained::z, ByteBufCodecs.VAR_INT, Gained::runes, Gained::new);

        @Override
        public Type<Gained> type() {
            return TYPE;
        }
    }

    /** @param level of the hero, or 0 before there is one */
    public record Member(UUID id, String name, float health, float most, int level, String place, int x, int z) {
        static final StreamCodec<ByteBuf, UUID> UUID_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, UUID::getMostSignificantBits, ByteBufCodecs.VAR_LONG, UUID::getLeastSignificantBits, UUID::new);
        static final StreamCodec<ByteBuf, Member> CODEC = StreamCodec.composite(UUID_CODEC, Member::id, ByteBufCodecs.stringUtf8(64), Member::name, ByteBufCodecs.FLOAT, Member::health, ByteBufCodecs.FLOAT, Member::most, ByteBufCodecs.VAR_INT, Member::level,
                ByteBufCodecs.stringUtf8(256), Member::place, ByteBufCodecs.VAR_INT, Member::x, ByteBufCodecs.VAR_INT, Member::z, Member::new);
    }

    /** The other players, wherever they are. */
    public record Party(List<Member> members) implements CustomPacketPayload {
        public static final Type<Party> TYPE = new Type<>(DragonHeroes.id("party"));
        static final StreamCodec<ByteBuf, Party> CODEC = Member.CODEC.apply(ByteBufCodecs.list(16)).map(Party::new, Party::members);

        @Override
        public Type<Party> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("4");
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Growth.choose(player, payload.look(), Vocation.values()[Math.floorMod(payload.vocation(), Vocation.values().length)]);
        });
        registrar.playToServer(Restyle.TYPE, Restyle.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Growth.restyle(player, payload.look());
        });
        registrar.playToServer(Buy.TYPE, Buy.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Growth.buy(player, payload.more());
        });
        registrar.playToServer(Gift.TYPE, Gift.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) Gifts.use(player);
        });
        registrar.playToServer(Wear.TYPE, Wear.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Title.wear(player, payload.title());
        });
        registrar.playToServer(Craft.TYPE, Craft.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) Crafts.use(player);
        });
        registrar.playToServer(Pick.TYPE, Pick.CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (payload.kind().equals("talent")) Talents.choose(player, payload.what());
            else if (payload.kind().equals("way")) Crafts.choose(player, payload.what().equals("1") ? 1 : 2);
        });
        registrar.playToServer(AskFeuds.TYPE, AskFeuds.CODEC, (_, context) -> {
            if (context.player() instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, new Feuds(Nemesis.all(player.level().getServer())));
        });
        registrar.playToServer(dragonheroes.tale.News.Act.TYPE, dragonheroes.tale.News.Act.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) dragonheroes.tale.Tales.act(player, payload.what(), payload.id());
        });
        registrar.playToClient(dragonheroes.tale.News.TYPE, dragonheroes.tale.News.CODEC, (payload, _) -> onTale.accept(payload));
        registrar.playToClient(dragonheroes.tale.Aim.TYPE, dragonheroes.tale.Aim.CODEC, (payload, _) -> onAim.accept(payload));
        registrar.playToClient(dragonheroes.tale.News.Page.TYPE, dragonheroes.tale.News.Page.CODEC, (payload, _) -> onPage.accept(payload));
        registrar.playToClient(News.TYPE, News.CODEC, (payload, _) -> onNews.accept(payload));
        registrar.playToClient(Sense.TYPE, Sense.CODEC, (payload, _) -> onSense.accept(payload));
        registrar.playToClient(Feuds.TYPE, Feuds.CODEC, (payload, _) -> onFeuds.accept(payload));
        registrar.playToClient(Learned.TYPE, Learned.CODEC, (payload, _) -> onLearned.accept(payload));
        registrar.playToClient(Gained.TYPE, Gained.CODEC, (payload, _) -> onGained.accept(payload));
        registrar.playToClient(Party.TYPE, Party.CODEC, (payload, _) -> onParty.accept(payload));
    }
}
