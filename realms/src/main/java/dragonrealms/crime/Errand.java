package dragonrealms.crime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Something that a place asks of whoever reads its board.
 *
 * @param id    tells it from all the others, of every place and day
 * @param kind  {@link #SLAY}, {@link #CLEAR}, {@link #BRING} or {@link #VISIT}
 * @param what  a tag of creatures below {@code errand/}, a dungeon, an item, or the name of a place
 * @param tier  1 to 3
 * @param place the centre of who asks: it is paid at a board there
 * @param where the centre of the place to be visited, or where something waits, or zero
 * @param until game time at which it is too late, or 0
 * @param tag   {@link #PENANCE}, or the story that it belongs to and the step in it, or nothing
 */
public record Errand(long id, String kind, String what, int need, int done, int tier, BlockPos place, String name, BlockPos where, long until, String tag) {
    public static final String SLAY = "slay", CLEAR = "clear", BRING = "bring", VISIT = "visit", MEND = "mend", ESCORT = "escort", RESCUE = "rescue", CASE = "case", RUSH = "rush", GUARD = "guard", HUNT = "hunt", LIFT = "lift";
    /** done to be forgiven, not to be paid */
    public static final String PENANCE = "penance";
    /** by tier */
    private static final int[] EMERALDS = {6, 16, 45}, RUNES = {150, 600, 2200}, REGARD = {5, 9, 16};

    static final Codec<Errand> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("id").forGetter(Errand::id), Codec.STRING.fieldOf("kind").forGetter(Errand::kind), Codec.STRING.fieldOf("what").forGetter(Errand::what),
            Codec.INT.fieldOf("need").forGetter(Errand::need), Codec.INT.fieldOf("done").forGetter(Errand::done), Codec.INT.fieldOf("tier").forGetter(Errand::tier), BlockPos.CODEC.fieldOf("place").forGetter(Errand::place),
            Codec.STRING.fieldOf("name").forGetter(Errand::name), BlockPos.CODEC.fieldOf("where").forGetter(Errand::where), Codec.LONG.optionalFieldOf("until", 0L).forGetter(Errand::until), Codec.STRING.optionalFieldOf("tag", "").forGetter(Errand::tag)).apply(i, Errand::new));
    static final StreamCodec<ByteBuf, Errand> STREAM_CODEC = StreamCodec.of((buf, e) -> {
        buf.writeLong(e.id);
        ByteBufCodecs.stringUtf8(16).encode(buf, e.kind);
        ByteBufCodecs.stringUtf8(128).encode(buf, e.what);
        buf.writeShort(e.need).writeShort(e.done).writeByte(e.tier);
        BlockPos.STREAM_CODEC.encode(buf, e.place);
        ByteBufCodecs.stringUtf8(128).encode(buf, e.name);
        BlockPos.STREAM_CODEC.encode(buf, e.where);
        buf.writeLong(e.until);
        ByteBufCodecs.stringUtf8(64).encode(buf, e.tag);
    }, buf -> new Errand(buf.readLong(), ByteBufCodecs.stringUtf8(16).decode(buf), ByteBufCodecs.stringUtf8(128).decode(buf), buf.readShort(), buf.readShort(), buf.readByte(), BlockPos.STREAM_CODEC.decode(buf),
            ByteBufCodecs.stringUtf8(128).decode(buf), BlockPos.STREAM_CODEC.decode(buf), buf.readLong(), ByteBufCodecs.stringUtf8(64).decode(buf)));

    public Errand(long id, String kind, String what, int need, int done, int tier, BlockPos place, String name, BlockPos where) {
        this(id, kind, what, need, done, tier, place, name, where, 0, "");
    }

    /** the kind, for who has no other word for it in this language */
    private static final java.util.Set<String> THINGS = java.util.Set.of(BRING, MEND);

    /** The fields of one part of the tag, its name first: parts are separated by a bar. Null if it is not there. */
    public String @org.jspecify.annotations.Nullable [] part(String name) {
        for (String part : this.tag.split("\\|")) if (part.startsWith(name + ":")) return part.split(":");
        return null;
    }

    Errand retag(String name, String value) {
        StringBuilder tag = new StringBuilder();
        for (String part : this.tag.split("\\|")) if (!part.isEmpty() && !part.startsWith(name + ":")) tag.append(part).append('|');
        return this.with(this.where, this.until, tag + name + ":" + value);
    }

    Errand with(int done) {
        return this.more(done - this.done);
    }

    /** Whether it asks for things that are handed over at the board. */
    public boolean things() {
        return THINGS.contains(this.kind);
    }

    public boolean penance() {
        return this.tag.equals(PENANCE);
    }

    public Errand with(BlockPos where, long until, String tag) {
        return new Errand(this.id, this.kind, this.what, this.need, this.done, this.tier, this.place, this.name, where, until, tag);
    }

    public boolean over() {
        return this.done >= this.need;
    }

    Errand more(int by) {
        return new Errand(this.id, this.kind, this.what, this.need, Math.min(this.need, this.done + by), this.tier, this.place, this.name, this.where, this.until, this.tag);
    }

    public int emeralds() {
        // more trouble, and more pay
        int more = switch (this.kind) {
            case ESCORT, RESCUE, GUARD, HUNT, CASE -> 6 + 3 * this.tier;
            case RUSH -> 4;
            default -> 0;
        };
        return more + EMERALDS[this.tier - 1] + (int) Math.floorMod(this.id, 4L) * this.tier;
    }

    public int runes() {
        return RUNES[this.tier - 1];
    }

    public int regard() {
        return this.penance() ? 14 : REGARD[this.tier - 1];
    }

    /** what a debt of so many emeralds loses with it */
    public static int relief(int bounty) {
        return Math.min(bounty, 12 + bounty * 3 / 10);
    }

    public Item item() {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(this.what));
    }

    /** what is to be done, with its number */
    public MutableComponent text() {
        String key = "errand." + DragonRealms.ID + "." + this.kind;
        return switch (this.kind) {
            case SLAY -> Component.translatable(key + "." + this.what, this.need);
            case CLEAR -> Component.translatable(key, Component.translatable("structure.dragon_dungeons." + this.what));
            case RESCUE -> Component.translatable(key, Component.translatable("quest." + DragonRealms.ID + ".captive." + this.what));
            case HUNT -> Component.translatable(key, Quests.beastName(this));
            case CASE -> Component.translatable(key, this.item().getDefaultInstance().getHoverName());
            case ESCORT -> this.what.isEmpty() ? Component.translatable(key + ".away") : Component.translatable(key, this.what);
            case GUARD -> Component.translatable(key);
            case LIFT -> Component.translatable(key, this.need);
            case BRING, MEND -> Component.translatable(key, this.need, this.item().getDefaultInstance().getHoverName());
            default -> Component.translatable(key, this.what);
        };
    }

    /** who asks and why */
    public MutableComponent story() {
        String[] chain = this.part("chain");
        if (chain != null) return Component.translatable("errand." + DragonRealms.ID + ".chain." + chain[1] + "." + chain[2]);
        String[] accord = this.part("accord");
        if (accord != null) return Component.translatable("errand." + DragonRealms.ID + ".accord." + accord[1], this.name, accord.length > 2 && accord[1].equals("war") ? accord[2] : this.what);
        return Component.translatable("errand." + DragonRealms.ID + "." + this.kind + (this.kind.equals(SLAY) ? "." + this.what : "") + ".story");
    }
}
