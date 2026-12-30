package dragonrealms.bond;

import dragonheroes.Hero;
import dragonrealms.DragonRealms;
import dragonrealms.friends.Leads;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** What the page of the family in the sheet of the hero shows and does. */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class FamilyNet {
    public static final int PARTNER = 0, SIBLING = 1, KIN = 2, SPOUSE = 3, CHILD = 4, FAR = 5;

    private FamilyNet() {
    }

    /**
     * Somebody of the family.
     *
     * @param what   see above
     * @param id     of a player, or a number made of a soul
     * @param entity the body if it is near, or -1
     * @param guise  how somebody looks who is no player
     * @param here   a player who is in the world now
     */
    public record Member(int what, UUID id, int entity, int guise, String name, Component line, boolean here, boolean fallen) {
        static final StreamCodec<RegistryFriendlyByteBuf, Member> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Member::what, UUIDUtil.STREAM_CODEC, Member::id, ByteBufCodecs.INT, Member::entity, ByteBufCodecs.INT, Member::guise, ByteBufCodecs.STRING_UTF8, Member::name, ComponentSerialization.STREAM_CODEC, Member::line,
                ByteBufCodecs.BOOL, Member::here, ByteBufCodecs.BOOL, Member::fallen, Member::new);
    }

    public record Clan(List<Member> all, String house, int sign, int color, boolean shut) implements CustomPacketPayload {
        public static final Type<Clan> TYPE = new Type<>(DragonRealms.id("family_clan"));
        static final StreamCodec<RegistryFriendlyByteBuf, Clan> CODEC = StreamCodec.composite(Member.CODEC.apply(ByteBufCodecs.list(64)), Clan::all, ByteBufCodecs.STRING_UTF8, Clan::house, ByteBufCodecs.VAR_INT, Clan::sign, ByteBufCodecs.VAR_INT, Clan::color, ByteBufCodecs.BOOL, Clan::shut, Clan::new);

        @Override
        public Type<Clan> type() {
            return TYPE;
        }
    }

    public static final int LOOK = 0, CALL = 1, LEAVE = 2, OPEN = 3, SHUT = 4;

    public record Do(int what, UUID who) implements CustomPacketPayload {
        public static final Type<Do> TYPE = new Type<>(DragonRealms.id("family_do"));
        static final StreamCodec<ByteBuf, Do> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Do::what, UUIDUtil.STREAM_CODEC, Do::who, Do::new);

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    public record House(String name, int sign, int color) implements CustomPacketPayload {
        public static final Type<House> TYPE = new Type<>(DragonRealms.id("family_house"));
        static final StreamCodec<ByteBuf, House> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), House::name, ByteBufCodecs.VAR_INT, House::sign, ByteBufCodecs.VAR_INT, House::color, House::new);

        @Override
        public Type<House> type() {
            return TYPE;
        }
    }

    /** set by the client */
    public static Consumer<Clan> onClan = _ -> {
    };

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("family1");
        r.playToClient(Clan.TYPE, Clan.CODEC, (p, _) -> onClan.accept(p));
        r.playToServer(Do.TYPE, Do.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) act(player, p.what, p.who);
        });
        r.playToServer(House.TYPE, House.CODEC, (p, c) -> {
            if (!(c.player() instanceof ServerPlayer player)) return;
            Kinship.house(player, p.name, p.sign, p.color);
            show(player);
        });
    }

    static void act(ServerPlayer player, int what, UUID who) {
        switch (what) {
            case CALL -> {
                if (Bonds.of(player).family(player.getUUID(), who) && player.level().getServer().getPlayerList().getPlayer(who) instanceof ServerPlayer other) player.sendOverlayMessage(Leads.call(player, other).copy().withColor(0xE9D8B0));
            }
            case LEAVE -> Kinship.leave(player, who);
            case OPEN, SHUT -> Kinship.share(player, what == OPEN);
            default -> {
            }
        }
        show(player);
    }

    static void show(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, clan(player));
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    static Clan clan(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID();
        List<Member> all = new ArrayList<>();
        List<UUID> direct = bonds.family(me);
        for (UUID id : direct) all.add(of(player, bonds, id, id.equals(bonds.partner(me)) ? PARTNER : bonds.siblings(me, id) ? SIBLING : KIN));
        // those who belong to one's family without being it oneself
        for (UUID id : bonds.clan(me)) if (!id.equals(me) && !direct.contains(id)) all.add(of(player, bonds, id, FAR));
        for (var e : bonds.ties(me).entrySet()) if (e.getValue().couple() && bonds.soul(e.getKey()) instanceof Soul s && s.life != Soul.Life.DEAD) all.add(of(player, bonds, s, SPOUSE, Courtship.state(e.getValue())));
        bonds.souls().stream().filter(s -> s.birth != null && s.life != Soul.Life.DEAD && s.birth.parents.contains(me)).sorted(Comparator.comparingInt(s -> s.birth.day)).limit(24).forEach(s -> {
            MutableComponent line = s.birth.grown() ? Words.text("age.grown") : Words.text("age." + s.birth.age.id());
            List<String> others = new ArrayList<>();
            for (UUID p : s.birth.parents) if (!p.equals(me)) others.add(bonds.crest(p).called());
            for (long k : s.birth.kin) if (bonds.soul(k) instanceof Soul kin) others.add(kin.shortName());
            if (!others.isEmpty()) line.append(" · ").append(text("page.with", String.join(", ", others)));
            all.add(of(player, bonds, s, CHILD, line));
        });
        Bonds.Crest crest = bonds.crest(me);
        return new Clan(all.size() > 64 ? all.subList(0, 64) : all, crest.house(), crest.sign(), crest.color(), crest.shut());
    }

    private static Member of(ServerPlayer player, Bonds bonds, UUID id, int what) {
        Bonds.Crest crest = bonds.crest(id);
        ServerPlayer there = player.level().getServer().getPlayerList().getPlayer(id);
        String name = there != null ? there.getGameProfile().name() : crest.called().isEmpty() ? "?" : crest.called();
        MutableComponent line = text("relation." + (what == PARTNER ? "partner" : what == SIBLING ? "sibling" : what == KIN ? "kin" : "far")).append(" · ");
        if (crest.fallen()) line.append(text("page.fallen"));
        else if (there == null) line.append(text("page.away"));
        else if (there.level() != player.level()) line.append(Words.text("elsewhere"));
        else {
            double far = there.distanceTo(player);
            line.append(far < 10 ? Words.text("page.here") : Component.literal(there.getBlockX() + ", " + there.getBlockZ() + "  (" + Math.round(far) + " m)"));
        }
        Hero hero = there == null ? Hero.UNBORN : Hero.of(there);
        return new Member(what, id, there != null && there.level() == player.level() ? there.getId() : -1, hero.born() ? hero.look().race().ordinal() : -1, name, line, there != null, crest.fallen());
    }

    private static Member of(ServerPlayer player, Bonds bonds, Soul s, int what, Component line) {
        LivingEntity body = s.body == null ? null : s.body.entity();
        boolean child = s.birth != null && !s.birth.grown();
        return new Member(what, new UUID(0, s.id), body == null || body.level() != player.level() ? -1 : body.getId(), (child ? s.guise.aged(s.birth.age) : s.guise).pack(), s.name(), line, body != null, false);
    }
}
