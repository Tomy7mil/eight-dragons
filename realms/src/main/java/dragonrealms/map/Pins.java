package dragonrealms.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What players have marked themselves, in all worlds. */
public final class Pins extends SavedData {
    /** @param icon its place in {@link #ICONS} @param shared whether the others see it too @param by the name of its owner */
    public record Pin(int id, UUID owner, String by, String world, BlockPos at, int icon, int color, String name, boolean shared) {
        static final Codec<Pin> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(Pin::id), UUIDUtil.CODEC.fieldOf("owner").forGetter(Pin::owner), Codec.STRING.fieldOf("by").forGetter(Pin::by), Codec.STRING.fieldOf("world").forGetter(Pin::world),
                BlockPos.CODEC.fieldOf("at").forGetter(Pin::at), Codec.INT.fieldOf("icon").forGetter(Pin::icon), Codec.INT.fieldOf("color").forGetter(Pin::color), Codec.STRING.fieldOf("name").forGetter(Pin::name), Codec.BOOL.fieldOf("shared").forGetter(Pin::shared)).apply(i, Pin::new));
        static final StreamCodec<ByteBuf, Pin> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.id);
            UUIDUtil.STREAM_CODEC.encode(buf, p.owner);
            ByteBufCodecs.stringUtf8(48).encode(buf, p.by);
            ByteBufCodecs.stringUtf8(128).encode(buf, p.world);
            BlockPos.STREAM_CODEC.encode(buf, p.at);
            buf.writeByte(p.icon).writeByte(p.color);
            ByteBufCodecs.stringUtf8(NAME).encode(buf, p.name);
            buf.writeBoolean(p.shared);
        }, buf -> new Pin(buf.readInt(), UUIDUtil.STREAM_CODEC.decode(buf), ByteBufCodecs.stringUtf8(48).decode(buf), ByteBufCodecs.stringUtf8(128).decode(buf), BlockPos.STREAM_CODEC.decode(buf), buf.readByte(), buf.readByte(), ByteBufCodecs.stringUtf8(NAME).decode(buf), buf.readBoolean()));
    }

    /** the drawings to choose from: map/pin/<name>.png */
    public static final List<String> ICONS = List.of("cross", "flag", "house", "chest", "skull", "dragon", "swords", "pick", "tree", "wheat", "anchor", "horse", "star", "heart", "eye", "question");
    public static final int[] COLORS = {0xC8382C, 0xE08A2A, 0xE8C840, 0x5EA848, 0x3E88C8, 0x8A58B8, 0xE8E0D0, 0x3A3028};
    public static final int NAME = 40;
    /** for each player */
    private static final int MOST = 200;

    /** Somebody shows all marks to somebody else. */
    private record Show(UUID from, UUID to) {
        static final Codec<Show> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("from").forGetter(Show::from), UUIDUtil.STRING_CODEC.fieldOf("to").forGetter(Show::to)).apply(i, Show::new));
    }

    private static final Codec<Pins> NOW = RecordCodecBuilder.create(i -> i.group(Pin.CODEC.listOf().fieldOf("pins").forGetter(p -> List.copyOf(p.all)), Show.CODEC.listOf().optionalFieldOf("shown", List.of()).forGetter(p -> List.copyOf(p.shown))).apply(i, Pins::new));
    /** worlds of before have only the list of marks */
    private static final Codec<Pins> CODEC = Codec.withAlternative(NOW, Pin.CODEC.listOf().xmap(all -> new Pins(all, List.of()), p -> List.copyOf(p.all)));
    private static final SavedDataType<Pins> TYPE = new SavedDataType<>(DragonRealms.id("pins"), Pins::new, CODEC, null);

    private final List<Pin> all = new ArrayList<>();
    private final java.util.Set<Show> shown = new java.util.LinkedHashSet<>();
    int edition = 1;

    private Pins() {
    }

    private Pins(List<Pin> pins, List<Show> shown) {
        this.all.addAll(pins);
        this.shown.addAll(shown);
    }

    boolean shows(UUID from, UUID to) {
        return this.shown.contains(new Show(from, to));
    }

    void show(UUID from, UUID to, boolean on) {
        if (on ? this.shown.add(new Show(from, to)) : this.shown.remove(new Show(from, to))) this.change();
    }

    int own(UUID player) {
        return (int) this.all.stream().filter(p -> p.owner.equals(player)).count();
    }

    static Pins of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    List<Pin> seenBy(ServerPlayer player) {
        return this.all.stream().filter(p -> p.shared || p.owner.equals(player.getUUID()) || this.shows(p.owner, player.getUUID())).toList();
    }

    /** A new one if it has no number, or else another version of an old one. What others have marked can only be changed by them. */
    void put(ServerPlayer player, Pin wish) {
        String name = net.minecraft.util.StringUtil.filterText(wish.name).strip();
        if (name.length() > NAME) name = name.substring(0, NAME);
        int icon = Math.clamp(wish.icon, 0, ICONS.size() - 1), color = Math.clamp(wish.color, 0, COLORS.length - 1), at = -1, id = 1;
        for (int i = 0; i < this.all.size(); i++) {
            if (this.all.get(i).id == wish.id) at = i;
            id = Math.max(id, this.all.get(i).id + 1);
        }
        if (at >= 0 && !this.all.get(at).owner.equals(player.getUUID())) return;
        if (at < 0 && this.all.stream().filter(p -> p.owner.equals(player.getUUID())).count() >= MOST) return;
        if (player.level().getServer().levelKeys().stream().noneMatch(k -> k.identifier().toString().equals(wish.world))) return;
        BlockPos where = new BlockPos(Math.clamp(wish.at.getX(), -29999000, 29999000), Math.clamp(wish.at.getY(), -512, 1024), Math.clamp(wish.at.getZ(), -29999000, 29999000));
        Pin pin = new Pin(at < 0 ? id : wish.id, player.getUUID(), player.getGameProfile().name(), wish.world, where, icon, color, name, wish.shared);
        if (at < 0) this.all.add(pin);
        else this.all.set(at, pin);
        this.change();
    }

    void drop(ServerPlayer player, int id) {
        if (this.all.removeIf(p -> p.id == id && p.owner.equals(player.getUUID()))) this.change();
    }

    private void change() {
        this.edition++;
        this.setDirty();
    }
}
